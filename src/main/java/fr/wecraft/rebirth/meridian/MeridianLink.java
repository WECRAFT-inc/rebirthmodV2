package fr.wecraft.rebirth.meridian;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Liaison serveur Minecraft ↔ ordinateur de bord (Worker Cloudflare).
 * Une seule instance côté serveur. Démarrer au ServerStartedEvent, arrêter au ServerStoppingEvent.
 *
 *   link = new MeridianLink("https://meridian-console.<compte>.workers.dev", MOD_TOKEN, control, server::execute);
 *   link.start();
 *   link.sendStructure(scanner.buildStructureJson());   // au démarrage et après chaque modif de coque
 *   // chaque seconde (ServerTickEvent, tous les 20 ticks) :
 *   link.sendTelemetry(sensors.buildTelemetryJson());
 */
public final class MeridianLink implements WebSocket.Listener {
    private static final Logger LOG = LoggerFactory.getLogger("Meridian");

    private final String baseUrl, token;
    private final ShipControl control;
    private final Executor serverThread;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final MeridianAcl acl = new MeridianAcl();
    private final ConcurrentLinkedQueue<String> pending = new ConcurrentLinkedQueue<>();
    private final AtomicInteger reqId = new AtomicInteger(1);
    private final StringBuilder partial = new StringBuilder();
    private volatile WebSocket ws;
    /** java.net.http.WebSocket n'accepte qu'un envoi à la fois : les envois sont chaînés. */
    private CompletableFuture<?> chain = CompletableFuture.completedFuture(null);
    private final AtomicBoolean reconnecting = new AtomicBoolean(false);
    private volatile boolean running;
    private int retry;

    public MeridianLink(String baseUrl, String modToken, ShipControl control, Executor serverThread) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.token = modToken;
        this.control = control;
        this.serverThread = serverThread;
    }

    public MeridianAcl acl() { return acl; }
    public boolean online() { return ws != null; }

    public void start() { running = true; connect(); }
    public void stop() { running = false; if (ws != null) ws.sendClose(WebSocket.NORMAL_CLOSURE, "arrêt"); }

    private void connect() {
        reconnecting.set(false);
        if (!running) return;
        String wsUrl = baseUrl.replaceFirst("^http", "ws") + "/api/mod/ws";
        http.newWebSocketBuilder().header("Authorization", "Bearer " + token).connectTimeout(Duration.ofSeconds(8))
            .buildAsync(URI.create(wsUrl), this)
            .whenComplete((socket, err) -> {
                if (err != null) { LOG.warn("Ordinateur de bord injoignable : {}", err.getMessage()); reconnectLater(); return; }
                synchronized (this) { ws = socket; chain = CompletableFuture.completedFuture(null); }
                retry = 0;
                JsonObject hello = new JsonObject(); hello.addProperty("type", "hello"); hello.addProperty("protocol", 1);
                send(hello);
                fr.wecraft.rebirth.nav.MeridianNav.changed();
                serverThread.execute(fr.wecraft.rebirth.screen.Screens::onLinkConnected);
                serverThread.execute(fr.wecraft.rebirth.pa.PublicAddress::markDirty);
                String m; while ((m = pending.poll()) != null) sendRaw(socket, m);
                LOG.info("Liaison avec l'ordinateur de bord établie.");
            });
    }
    private void reconnectLater() {
        ws = null;
        if (!running || !reconnecting.compareAndSet(false, true)) return;
        long delay = Math.min(30_000L, 1000L << Math.min(retry++, 5));
        CompletableFuture.delayedExecutor(delay, java.util.concurrent.TimeUnit.MILLISECONDS).execute(this::connect);
    }

    /* ------------------------------ Envoi ------------------------------ */
    public synchronized void send(JsonObject msg) {
        String s = msg.toString();
        WebSocket w = ws;
        if (w == null) { if (pending.size() < 200) pending.add(s); return; }
        sendRaw(w, s);
    }
    private synchronized void sendRaw(WebSocket w, String s) {
        chain = chain.handle((a, b) -> null).thenCompose(x -> w.sendText(s, true))
            .exceptionally(e -> { LOG.warn("Envoi impossible : {}", e.getMessage()); return null; });
    }
    public void sendStructure(JsonObject structure) { structure.addProperty("type", "structure"); send(structure); }
    public void sendTelemetry(JsonObject telemetry) { telemetry.addProperty("type", "telemetry"); send(telemetry); }
    /** chosenName : nom à bord choisi par le joueur (null si pas encore choisi). mcName : pseudo Minecraft, utilisé par défaut. */
    public void registerPlayer(UUID uuid, String chosenName, String mcName) {
        JsonObject o = new JsonObject(); o.addProperty("type", "player.register"); o.addProperty("uuid", uuid.toString());
        if (chosenName != null) o.addProperty("name", chosenName);
        o.addProperty("mcName", mcName); send(o);
    }
    public void event(String who, String text, String kind) {
        JsonObject o = new JsonObject(); o.addProperty("type", "event"); o.addProperty("who", who); o.addProperty("text", text); o.addProperty("kind", kind); send(o);
    }
    /** Journalise un passage de badge (le contrôle lui-même se fait avec acl().canOpen). */
    public void logBadge(UUID uuid, String doorId) {
        JsonObject o = new JsonObject(); o.addProperty("type", "door.check"); o.addProperty("reqId", reqId.getAndIncrement());
        o.addProperty("uuid", uuid.toString()); o.addProperty("door", doorId); send(o);
    }

    /** URL à ouvrir dans le navigateur intégré (MCEF) quand un joueur utilise un bloc terminal. */
    public CompletableFuture<String> requestConsoleUrl(UUID uuid, String name, String terminalId, boolean admin) {
        JsonObject b = new JsonObject();
        b.addProperty("uuid", uuid.toString()); b.addProperty("name", name); b.addProperty("terminal", terminalId); b.addProperty("admin", admin);
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/mod/session"))
            .header("Authorization", "Bearer " + token).header("content-type", "application/json")
            .timeout(Duration.ofSeconds(8)).POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Session refusée : " + r.body());
            return JsonParser.parseString(r.body()).getAsJsonObject().get("url").getAsString();
        });
    }

    /** Intrusion informatique : début, abandon ou fin (renvoie la réponse de l'ordinateur de bord). */
    public CompletableFuture<JsonObject> hack(JsonObject body) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/mod/hack"))
            .header("Authorization", "Bearer " + token).header("content-type", "application/json")
            .timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Intrusion refusée : " + r.statusCode());
            return JsonParser.parseString(r.body()).getAsJsonObject();
        });
    }

    /** Liste des objets du serveur (identifiant, nom) pour la page « Fabrication » du site. */
    private void sendCraftItems() {
        serverThread.execute(() -> {
            String body;
            try {
                body = fr.wecraft.rebirth.craft.CraftRules.itemsMessage().toString();
            } catch (Exception ex) {
                LOG.warn("Liste d'objets non envoyée : {}", ex.toString());
                return;
            }
            HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/mod/craft-items"))
                .header("Authorization", "Bearer " + token).header("content-type", "application/json")
                .timeout(Duration.ofSeconds(30)).POST(HttpRequest.BodyPublishers.ofString(body)).build();
            http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((r, err) -> {
                if (err != null) LOG.warn("Liste d'objets non envoyée : {}", err.toString());
                else if (r.statusCode() != 200) LOG.warn("Liste d'objets refusée : {}", r.statusCode());
            });
        });
    }

    /** Message enregistré par l'admin (PCM 16 bits mono 16 kHz, base64). */
    public CompletableFuture<String> requestAudio(String id) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/mod/audio?id=" + java.net.URLEncoder.encode(id, java.nio.charset.StandardCharsets.UTF_8)))
            .header("Authorization", "Bearer " + token).timeout(Duration.ofSeconds(20)).GET().build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Audio refusé : " + r.statusCode());
            return JsonParser.parseString(r.body()).getAsJsonObject().get("pcm").getAsString();
        });
    }

    /** Adresse de lecture seule des écrans en jeu (jeton commun, valable 30 jours). */
    public CompletableFuture<String> requestDisplayUrl() {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/mod/display"))
            .header("Authorization", "Bearer " + token).header("content-type", "application/json")
            .timeout(Duration.ofSeconds(8)).POST(HttpRequest.BodyPublishers.ofString("{}")).build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Jeton d'écran refusé : " + r.statusCode());
            return JsonParser.parseString(r.body()).getAsJsonObject().get("url").getAsString();
        });
    }

    /* ----------------------------- Réception ---------------------------- */
    @Override public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
        partial.append(data);
        if (last) { String msg = partial.toString(); partial.setLength(0); handle(msg); }
        socket.request(1);
        return null;
    }
    @Override public void onOpen(WebSocket socket) { socket.request(1); }
    @Override public CompletionStage<?> onClose(WebSocket socket, int code, String reason) {
        LOG.warn("Liaison fermée ({} {}).", code, reason); reconnectLater(); return null;
    }
    @Override public void onError(WebSocket socket, Throwable error) { LOG.warn("Erreur de liaison : {}", error.getMessage()); reconnectLater(); }

    private void handle(String raw) {
        JsonObject m = JsonParser.parseString(raw).getAsJsonObject();
        switch (m.get("type").getAsString()) {
            case "acl" -> acl.update(m);
            case "cams.want" -> fr.wecraft.rebirth.camera.Cameras.want(m);
            case "cmd" -> serverThread.execute(() -> runCommand(m.get("id").getAsString(), m.getAsJsonObject("cmd")));
            case "welcome" -> { sendCraftItems(); LOG.info("Ordinateur de bord : vaisseau {}, {} commande(s) en attente.", m.get("ship").getAsString(), m.get("pending").getAsInt()); }
            default -> { /* reply, door.decision : rien à faire par défaut */ }
        }
    }

    private void runCommand(String id, JsonObject c) {
        String err;
        try {
            err = switch (c.get("type").getAsString()) {
                case "door.set" -> control.setDoor(str(c, "door"), bool(c, "open"), bool(c, "locked"), bool(c, "lockdown"));
                case "room.pressurize" -> control.pressurize(str(c, "room"), c.has("force") && c.get("force").getAsBoolean());
                case "room.vent" -> control.vent(str(c, "room"));
                case "room.suppress" -> control.suppressFire(str(c, "room"));
                case "room.stop" -> control.stopCycle(str(c, "room"));
                case "alarm.set" -> control.setAlarm(str(c, "room"), c.get("on").getAsBoolean(), str(c, "level"));
                case "announce" -> control.announce(str(c, "text"), str(c, "from"));
                case "countdown" -> control.countdown(str(c, "target"), c.get("ms").getAsLong(), false);
                case "countdown.cancel" -> control.countdown(str(c, "target"), 0, true);
                case "section.eject" -> control.ejectSection(str(c, "section"));
                case "fault" -> control.fault(str(c, "id"), str(c, "key"), c.getAsJsonObject("target"), c.get("on").getAsBoolean(), c.has("silent") && c.get("silent").getAsBoolean());
                case "env.set" -> control.forceEnv(str(c, "room"), c.getAsJsonObject("env"));
                case "stocks.set" -> control.setStocks(c.getAsJsonObject("stocks"));
                case "cam.set" -> fr.wecraft.rebirth.camera.Cameras.command(c);
                case "damage.clear" -> fr.wecraft.rebirth.damage.Damage.get(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer()).command(null, c);
                case "nav.jump", "nav.call.now", "nav.call.cancel", "nav.force", "nav.set", "nav.fuel", "nav.depart", "nav.analyse", "nav.decret", "nav.catalog", "comlink.rename", "comlink.delete" -> fr.wecraft.rebirth.nav.MeridianNav.command(c);
                case "base.set", "base.annonce", "base.demonter" -> fr.wecraft.rebirth.monde.Bases.commande(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer(), c);
                case "pa.state", "pa.play" -> fr.wecraft.rebirth.pa.PublicAddress.command(c);
                case "player.reset" -> fr.wecraft.rebirth.identity.Identity.resetPlayer(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer(), java.util.UUID.fromString(str(c, "uuid")), false);
                case "chip.reissue" -> fr.wecraft.rebirth.identity.Identity.reissue(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer(), java.util.UUID.fromString(str(c, "person")));
                case "power.breaker", "power.device", "power.room", "air.room", "air.mode", "ship.hatch", "ship.fuses", "ship.freeze", "ship.set", "pipe.block", "airlock.set" -> fr.wecraft.rebirth.netview.NetCommands.command(c);
                case "staff.notify" -> fr.wecraft.rebirth.identity.StaffNotify.notify(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer(), c);
                default -> "Commande inconnue : " + c.get("type").getAsString();
            };
        } catch (Exception e) { err = e.getMessage() == null ? e.toString() : e.getMessage(); }
        JsonObject ack = new JsonObject();
        ack.addProperty("type", "ack"); ack.addProperty("id", id); ack.addProperty("ok", err == null);
        if (err != null) ack.addProperty("msg", err);
        send(ack);
    }

    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null; }
    private static Boolean bool(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsBoolean() : null; }
}
