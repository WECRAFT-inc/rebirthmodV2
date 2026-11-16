package com.wecraft.rebirth.meridian;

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
        if (!running) return;
        String wsUrl = baseUrl.replaceFirst("^http", "ws") + "/api/mod/ws";
        http.newWebSocketBuilder().header("Authorization", "Bearer " + token).connectTimeout(Duration.ofSeconds(8))
            .buildAsync(URI.create(wsUrl), this)
            .whenComplete((socket, err) -> {
                if (err != null) { LOG.warn("Ordinateur de bord injoignable : {}", err.getMessage()); reconnectLater(); return; }
                ws = socket; retry = 0;
                JsonObject hello = new JsonObject(); hello.addProperty("type", "hello"); hello.addProperty("protocol", 1);
                send(hello);
                String m; while ((m = pending.poll()) != null) socket.sendText(m, true);
                LOG.info("Liaison avec l'ordinateur de bord établie.");
            });
    }
    private void reconnectLater() {
        ws = null;
        long delay = Math.min(30_000L, 1000L << Math.min(retry++, 5));
        CompletableFuture.delayedExecutor(delay, java.util.concurrent.TimeUnit.MILLISECONDS).execute(this::connect);
    }

    /* ------------------------------ Envoi ------------------------------ */
    public synchronized void send(JsonObject msg) {
        String s = msg.toString();
        WebSocket w = ws;
        if (w == null) { if (pending.size() < 200) pending.add(s); return; }
        w.sendText(s, true);
    }
    public void sendStructure(JsonObject structure) { structure.addProperty("type", "structure"); send(structure); }
    public void sendTelemetry(JsonObject telemetry) { telemetry.addProperty("type", "telemetry"); send(telemetry); }
    public void registerPlayer(UUID uuid, String chosenName) {
        JsonObject o = new JsonObject(); o.addProperty("type", "player.register"); o.addProperty("uuid", uuid.toString()); o.addProperty("name", chosenName); send(o);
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

    /* ----------------------------- Réception ---------------------------- */
    @Override public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
        partial.append(data);
        if (last) { String msg = partial.toString(); partial.setLength(0); handle(msg); }
        socket.request(1);
        return null;
    }
    @Override public CompletionStage<?> onClose(WebSocket socket, int code, String reason) {
        LOG.warn("Liaison fermée ({} {}).", code, reason); reconnectLater(); return null;
    }
    @Override public void onError(WebSocket socket, Throwable error) { LOG.warn("Erreur de liaison : {}", error.getMessage()); reconnectLater(); }

    private void handle(String raw) {
        JsonObject m = JsonParser.parseString(raw).getAsJsonObject();
        switch (m.get("type").getAsString()) {
            case "acl" -> acl.update(m);
            case "cmd" -> serverThread.execute(() -> runCommand(m.get("id").getAsString(), m.getAsJsonObject("cmd")));
            case "welcome" -> LOG.info("Ordinateur de bord : vaisseau {}, {} commande(s) en attente.", m.get("ship").getAsString(), m.get("pending").getAsInt());
            default -> { /* reply, door.decision : rien à faire par défaut */ }
        }
    }

    private void runCommand(String id, JsonObject c) {
        String err;
        try {
            err = switch (c.get("type").getAsString()) {
                case "door.set" -> control.setDoor(str(c, "door"), bool(c, "open"), bool(c, "locked"), bool(c, "lockdown"));
                case "valve.set" -> control.setValve(str(c, "valve"), c.get("open").getAsBoolean());
                case "room.pressurize" -> control.pressurize(str(c, "room"));
                case "room.vent" -> control.vent(str(c, "room"));
                case "room.stop" -> control.stopCycle(str(c, "room"));
                case "alarm.set" -> control.setAlarm(str(c, "room"), c.get("on").getAsBoolean(), str(c, "level"));
                case "announce" -> control.announce(str(c, "text"), str(c, "from"));
                case "countdown" -> control.countdown(str(c, "target"), c.get("ms").getAsLong(), false);
                case "countdown.cancel" -> control.countdown(str(c, "target"), 0, true);
                case "section.eject" -> control.ejectSection(str(c, "section"));
                case "fault" -> control.fault(str(c, "id"), str(c, "key"), c.getAsJsonObject("target"), c.get("on").getAsBoolean(), c.has("silent") && c.get("silent").getAsBoolean());
                case "env.set" -> control.forceEnv(str(c, "room"), c.getAsJsonObject("env"));
                case "stocks.set" -> control.setStocks(c.getAsJsonObject("stocks"));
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
