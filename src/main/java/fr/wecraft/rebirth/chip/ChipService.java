package fr.wecraft.rebirth.chip;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Interface de puce, côté serveur : état envoyé à chaque joueur (horloge et quarts, canaux, mobilisations, contacts,
 * appels), appels de puce à puce et standard, GPS. La voix des appels passe par Simple Voice Chat s'il est installé
 * (voir RebirthVoicePlugin), sinon les appels se font par messages.
 */
public final class ChipService {
    private ChipService() {}

    static final class PS {
        String last = "";
        int model = -1;
        boolean duty;
        final Set<String> seenMob = new HashSet<>();
        String gpsKind, gpsTarget, gpsLabel, gpsStatus = "";
        List<BlockPos> path = List.of();
        long gpsAt, arrivedAt, gpsCost;
    }

    static final class Call {
        final int id; final UUID a; UUID b; final String service; UUID op; String state; long t;
        final List<String> log = new ArrayList<>();
        Call(int id, UUID a, UUID b, String service) { this.id = id; this.a = a; this.b = b; this.service = service; this.t = System.currentTimeMillis(); }
    }

    private static final Map<UUID, PS> ST = new HashMap<>();
    private static final Map<Integer, Call> CALLS = new LinkedHashMap<>();
    /** joueur → interlocuteur d'un appel en cours (lu par le pont vocal, sur un autre fil). */
    private static final Map<UUID, UUID> PEERS = new ConcurrentHashMap<>();
    private static int seq = 1, ticks;

    private static PS ps(ServerPlayer p) { return ST.computeIfAbsent(p.getUUID(), k -> new PS()); }

    /** Interlocuteur d'un appel actif (null sinon). */
    public static UUID peerOf(UUID player) { return PEERS.get(player); }

    static String pid(ServerPlayer p) { UUID u = Identity.shipIdentity(p); return u == null ? null : u.toString(); }

    static ServerPlayer byPerson(MinecraftServer s, String personId) {
        if (personId == null) return null;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (personId.equals(pid(p))) return p;
        return null;
    }

    private static String nameOf(MinecraftServer s, UUID player) {
        ServerPlayer p = player == null ? null : s.getPlayerList().getPlayer(player);
        return p == null ? "?" : Identity.shipName(p);
    }

    private static boolean canOperate(ServerPlayer p) {
        if (p.hasPermissions(2)) return true;
        JsonObject me = ChipData.person(pid(p));
        return ChipData.bool(me, "op");
    }

    /* ------------------------------------------------------------ boucle */
    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        long now = System.currentTimeMillis();
        if (++ticks % 5 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) { PS st = ST.get(p.getUUID()); if (st != null) gpsTick(p, st, now); }
        if (ticks % 20 != 0) return;
        // appels : sonnerie, délais
        for (Iterator<Call> it = CALLS.values().iterator(); it.hasNext(); ) {
            Call c = it.next();
            ServerPlayer a = s.getPlayerList().getPlayer(c.a), b = c.b == null ? null : s.getPlayerList().getPlayer(c.b);
            if (a == null || ("active".equals(c.state) && b == null)) { end(s, c, "Communication coupée."); it.remove(); continue; }
            if ("ring".equals(c.state)) {
                if (b == null || now - c.t > 40_000) { note(a, "Pas de réponse."); end(s, c, null); it.remove(); continue; }
                if (!ChipApps.dnd(b)) b.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
                b.displayClientMessage(Component.literal("Appel de " + Identity.shipName(a) + " · ouvrez la puce pour répondre").withStyle(ChatFormatting.AQUA), true);
            } else if ("queue".equals(c.state)) {
                if (now - c.t > 45_000) { note(a, "Le standard ne répond pas."); end(s, c, null); it.remove(); continue; }
                for (ServerPlayer op : s.getPlayerList().getPlayers()) if (ST.containsKey(op.getUUID()) && ST.get(op.getUUID()).duty) {
                    op.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.7f, 1.2f);
                    op.displayClientMessage(Component.literal("☎ Standard : appel pour " + serviceName(c.service) + " de " + Identity.shipName(a)).withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
        Votes.tick(s);
        // mobilisations, état
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            PS st = ps(p);
            mobAlerts(p, st);
            if (st.model != ChipData.modelVersion()) { st.model = ChipData.modelVersion(); PacketDistributor.sendToPlayer(p, new ChipPayloads.Model(ChipData.modelJson())); }
            String json = build(s, p, st).toString();
            if (!json.equals(st.last)) { st.last = json; PacketDistributor.sendToPlayer(p, new ChipPayloads.Sync(json)); }
            ChipApps.push(p, pid(p));
        }
        ST.keySet().removeIf(u -> s.getPlayerList().getPlayer(u) == null);
    }

    private static void note(ServerPlayer p, String msg) { if (p != null) p.displayClientMessage(Component.literal("[PUCE] " + msg).withStyle(ChatFormatting.GRAY), true); }

    private static void end(MinecraftServer s, Call c, String why) {
        PEERS.remove(c.a); if (c.b != null) PEERS.remove(c.b);
        if (why != null) { note(s.getPlayerList().getPlayer(c.a), why); if (c.b != null) note(s.getPlayerList().getPlayer(c.b), why); }
        c.state = "ended";
    }

    /* Avaries de communication (SystemFaults) */
    public static void dropAllCalls(MinecraftServer s, String why) {
        for (Iterator<Call> it = CALLS.values().iterator(); it.hasNext(); ) { end(s, it.next(), why); it.remove(); }
    }
    public static void dropCallsOf(MinecraftServer s, UUID player, String why) {
        for (Iterator<Call> it = CALLS.values().iterator(); it.hasNext(); ) {
            Call c = it.next();
            if (player.equals(c.a) || player.equals(c.b)) { end(s, c, why); it.remove(); }
        }
    }
    public static void dropRandomCall(MinecraftServer s, String why) {
        List<Call> act = new ArrayList<>();
        for (Call c : CALLS.values()) if ("active".equals(c.state)) act.add(c);
        if (act.isEmpty()) return;
        Call c = act.get(s.overworld().random.nextInt(act.size()));
        end(s, c, why); CALLS.remove(c.id);
    }

    private static void activate(Call c) { c.state = "active"; c.t = System.currentTimeMillis(); PEERS.put(c.a, c.b); PEERS.put(c.b, c.a); }

    static String serviceName(String k) {
        JsonObject sv = ChipData.obj(ChipData.get(), "services");
        return ChipData.str(sv, k, k == null ? "?" : k);
    }

    /* ------------------------------------------------------------ mobilisation */
    private static boolean concerned(JsonObject me, JsonObject mob) {
        if (me == null) return false;
        String grp = ChipData.str(me, "grp", "");
        for (JsonElement g : ChipData.arr(mob, "groups")) {
            String k = g.getAsString();
            if (k.equals("Colons") ? grp.equals("Colons") && ChipData.bool(me, "vol") : k.equals(grp)) return true;
        }
        return false;
    }

    private static void mobAlerts(ServerPlayer p, PS st) {
        String id = pid(p);
        JsonObject me = ChipData.person(id);
        for (JsonElement e : ChipData.arr(ChipData.get(), "mob")) {
            JsonObject m = e.getAsJsonObject();
            String mid = ChipData.str(m, "id", "");
            if (st.seenMob.contains(mid) || !concerned(me, m)) continue;
            st.seenMob.add(mid);
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 0.7f);
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 1.0f);
            p.sendSystemMessage(Component.literal("⚠ MOBILISATION · " + ChipData.str(m, "text", "") + " (puce, touche O : « J'arrive »)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
    }

    /* ------------------------------------------------------------ état envoyé au client */
    private static JsonObject build(MinecraftServer s, ServerPlayer p, PS st) {
        JsonObject o = new JsonObject(), D = ChipData.get();
        String id = pid(p);
        o.addProperty("chip", id != null);
        o.add("sched", D.has("sched") ? D.get("sched") : new JsonObject());
        o.add("services", D.has("services") ? D.get("services") : new JsonObject());
        if (id == null) return o;
        JsonObject me = ChipData.person(id);
        JsonObject m = new JsonObject();
        m.addProperty("id", id);
        m.addProperty("n", Identity.shipName(p));
        m.addProperty("job", ChipData.str(me, "job", ""));
        m.addProperty("team", ChipData.str(me, "team", "aucune"));
        m.addProperty("only", ChipData.str(me, "only", ""));
        m.addProperty("grp", ChipData.str(me, "grp", ""));
        boolean crew = ChipData.bool(me, "crew") || p.hasPermissions(2);
        m.addProperty("crew", crew);
        m.addProperty("op", canOperate(p));
        m.addProperty("duty", st.duty);
        m.addProperty("vol", ChipData.bool(me, "vol"));
        o.add("me", m);
        o.add("general", ChipData.arr(D, "general"));
        o.add("crew", crew ? ChipData.arr(D, "crew") : new JsonArray());
        JsonArray mob = new JsonArray();
        for (JsonElement e : ChipData.arr(D, "mob")) {
            JsonObject x = e.getAsJsonObject();
            if (!concerned(me, x) && !p.hasPermissions(2)) continue;
            JsonObject y = x.deepCopy();
            boolean acked = false;
            for (JsonElement a : ChipData.arr(x, "acks")) if (a.getAsString().equals(id)) acked = true;
            y.addProperty("acked", acked);
            y.remove("acks");
            mob.add(y);
        }
        o.add("mob", mob);
        JsonArray contacts = new JsonArray();
        for (Map.Entry<String, String> c : Identity.knownContacts(p).entrySet()) {
            if (c.getKey().equals(id)) continue;
            JsonObject x = new JsonObject();
            x.addProperty("id", c.getKey()); x.addProperty("n", c.getValue()); x.addProperty("on", byPerson(s, c.getKey()) != null);
            contacts.add(x);
        }
        o.add("contacts", contacts);
        o.add("tk", Identity.ticketsOf(p));
        JsonArray calls = new JsonArray(), board = new JsonArray();
        for (Call c : CALLS.values()) {
            if ("ended".equals(c.state)) continue;
            boolean mine = p.getUUID().equals(c.a) || p.getUUID().equals(c.b);
            if (mine) {
                JsonObject x = new JsonObject();
                x.addProperty("id", c.id);
                boolean out = p.getUUID().equals(c.a);
                UUID other = out ? c.b : c.a;
                x.addProperty("peer", other == null ? serviceName(c.service) : nameOf(s, other) + (c.service != null && !out ? "" : c.service != null && other != null ? " (" + serviceName(c.service) + ")" : ""));
                x.addProperty("state", "active".equals(c.state) ? "active" : out ? ("queue".equals(c.state) ? "queue" : "out") : "in");
                x.addProperty("t", c.t);
                JsonArray log = new JsonArray(); for (String l : c.log) log.add(l); x.add("log", log);
                calls.add(x);
            } else if (st.duty && "queue".equals(c.state)) {
                JsonObject x = new JsonObject();
                x.addProperty("id", c.id); x.addProperty("from", nameOf(s, c.a)); x.addProperty("service", serviceName(c.service)); x.addProperty("t", c.t);
                board.add(x);
            }
        }
        o.add("calls", calls);
        o.add("board", board);
        ChipApps.summary(p, id, o);
        if (st.gpsKind != null) {
            JsonObject g = new JsonObject();
            g.addProperty("label", st.gpsLabel == null ? "" : st.gpsLabel);
            g.addProperty("status", st.gpsStatus == null ? "" : st.gpsStatus);
            o.add("gps", g);
        }
        return o;
    }

    /* ------------------------------------------------------------ actions du client */
    public static void onAction(ServerPlayer p, String json) {
        JsonObject a;
        try { a = JsonParser.parseString(json).getAsJsonObject(); } catch (Exception e) { return; }
        MinecraftServer s = p.server;
        PS st = ps(p);
        String op = ChipData.str(a, "op", ""), id = pid(p);
        if (id == null && op.equals("photo.get") && fr.wecraft.rebirth.staff.Staff.can(p, "messages")) { ChipApps.onAction(p, null, op, a, null); return; }   // panneau de modération, sans puce
        if (id == null && !op.equals("gps.stop")) { note(p, "Aucune puce valide sur vous."); return; }
        if (id != null && ChipApps.onAction(p, id, op, a, null)) { st.last = ""; return; }
        switch (op) {
            case "call" -> {
                {
                    String why = fr.wecraft.rebirth.damage.SystemFaults.callBlocked(p.getUUID(), null, p.getRandom());
                    if (why != null) { note(p, why); return; }
                }
                for (Call c : CALLS.values()) if (!"ended".equals(c.state) && (p.getUUID().equals(c.a) || p.getUUID().equals(c.b))) { note(p, "Raccrochez d'abord l'appel en cours."); return; }
                if (a.has("service")) {
                    Call c = new Call(seq++, p.getUUID(), null, ChipData.str(a, "service", ""));
                    c.state = "queue"; CALLS.put(c.id, c);
                    note(p, "Appel du standard · " + serviceName(c.service) + "…");
                } else {
                    ServerPlayer b = byPerson(s, ChipData.str(a, "to", ""));
                    if (b == null || b == p) { note(p, "Correspondant injoignable (puce hors réseau)."); return; }
                    if (fr.wecraft.rebirth.damage.SystemFaults.cutOff(b.getUUID())) { note(p, "Liaison avec le vaisseau perdue : correspondant injoignable."); return; }
                    // Anomalie du réseau : l'appel peut tomber chez quelqu'un d'autre.
                    if (fr.wecraft.rebirth.damage.SystemFaults.anomaly() && p.getRandom().nextInt(3) == 0) {
                        List<ServerPlayer> others = new ArrayList<>(s.getPlayerList().getPlayers());
                        final ServerPlayer b0 = b;
                        others.removeIf(x -> x == p || x == b0);
                        if (!others.isEmpty()) b = others.get(p.getRandom().nextInt(others.size()));
                    }
                    for (Call c : CALLS.values()) if (!"ended".equals(c.state) && (b.getUUID().equals(c.a) || b.getUUID().equals(c.b))) { note(p, "Ligne occupée."); return; }
                    Call c = new Call(seq++, p.getUUID(), b.getUUID(), null);
                    c.state = "ring"; CALLS.put(c.id, c);
                    note(p, "Appel de " + Identity.shipName(b) + "…");
                }
            }
            case "answer" -> {
                Call c = CALLS.get(a.has("id") ? a.get("id").getAsInt() : -1);
                if (c == null) return;
                if ("ring".equals(c.state) && p.getUUID().equals(c.b)) { activate(c); note(s.getPlayerList().getPlayer(c.a), "Communication établie."); }
                else if ("queue".equals(c.state) && st.duty) { c.b = p.getUUID(); c.op = p.getUUID(); activate(c); c.log.add("Standard : " + Identity.shipName(p)); }
            }
            case "transfer" -> {
                Call c = CALLS.get(a.has("id") ? a.get("id").getAsInt() : -1);
                if (c == null || !p.getUUID().equals(c.op) || !"active".equals(c.state)) return;
                ServerPlayer t = byPerson(s, ChipData.str(a, "to", ""));
                if (t == null) { note(p, "Correspondant injoignable."); return; }
                PEERS.remove(c.a); PEERS.remove(c.b);
                c.b = t.getUUID(); c.op = null; c.state = "ring"; c.t = System.currentTimeMillis();
                c.log.add("Transféré à " + Identity.shipName(t));
                note(p, "Appel transféré à " + Identity.shipName(t) + ".");
                journal(Identity.shipName(p) + " transfère l'appel de " + nameOf(s, c.a) + " (" + serviceName(c.service) + ") à " + Identity.shipName(t) + ".");
            }
            case "hangup" -> {
                Call c = CALLS.get(a.has("id") ? a.get("id").getAsInt() : -1);
                if (c == null || !(p.getUUID().equals(c.a) || p.getUUID().equals(c.b))) return;
                end(s, c, "Fin de communication."); CALLS.remove(c.id);
            }
            case "say" -> {
                Call c = CALLS.get(a.has("id") ? a.get("id").getAsInt() : -1);
                if (c == null || !"active".equals(c.state) || !(p.getUUID().equals(c.a) || p.getUUID().equals(c.b))) return;
                String t = ChipData.str(a, "text", "").trim();
                if (t.isEmpty()) return;
                if (t.length() > 200) t = t.substring(0, 200);
                t = fr.wecraft.rebirth.damage.SystemFaults.garble(t, p.getRandom());
                c.log.add(Identity.shipName(p) + " : " + t);
                fr.wecraft.rebirth.staff.Moderation.check(p, "appel", "", "", t);
                UUID ear = fr.wecraft.rebirth.damage.SystemFaults.crosstalk(p.getUUID());
                ServerPlayer eav = ear == null ? null : s.getPlayerList().getPlayer(ear);
                if (eav != null) eav.displayClientMessage(Component.literal("[interférence] " + Identity.shipName(p) + " : " + t).withStyle(ChatFormatting.DARK_GRAY), false);
                while (c.log.size() > 12) c.log.remove(0);
            }
            case "duty" -> {
                if (!canOperate(p)) { note(p, "Standard réservé aux opérateurs."); return; }
                st.duty = ChipData.bool(a, "on");
                note(p, st.duty ? "Vous tenez le standard." : "Standard quitté.");
            }
            case "gps" -> {
                if (a.has("room")) { st.gpsKind = "room"; st.gpsTarget = a.get("room").getAsString(); st.gpsLabel = roomName(st.gpsTarget); }
                else if (a.has("person")) { st.gpsKind = "person"; st.gpsTarget = a.get("person").getAsString(); st.gpsLabel = ChipData.str(a, "label", "Contact"); }
                else if (ChipData.bool(a, "relay")) { st.gpsKind = "relay"; st.gpsTarget = ""; st.gpsLabel = "Point relais"; }
                else return;
                st.gpsAt = 0; st.arrivedAt = 0;
                gpsTick(p, st, System.currentTimeMillis());
            }
            case "gps.stop" -> stopGps(p, st);
            case "ack" -> {
                worker("ack", id, a.has("id") ? a.get("id").getAsString() : "", null);
                note(p, "Réponse envoyée à la passerelle.");
            }
            case "vol" -> worker("volunteer", id, null, ChipData.bool(a, "on"));
            default -> {}
        }
        PS ps = ps(p); ps.last = "";
    }

    private static void worker(String op, String uuid, String id, Boolean on) {
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null || !svc.link().online()) return;
        JsonObject o = new JsonObject();
        o.addProperty("type", "chip"); o.addProperty("op", op); o.addProperty("uuid", uuid);
        if (id != null) o.addProperty("id", id);
        if (on != null) o.addProperty("on", on);
        svc.link().send(o);
    }

    private static void journal(String text) {
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null || !svc.link().online()) return;
        JsonObject o = new JsonObject();
        o.addProperty("type", "chip"); o.addProperty("op", "call"); o.addProperty("uuid", ""); o.addProperty("text", text);
        svc.link().send(o);
    }

    private static String roomName(String id) {
        for (JsonElement e : ChipData.arr(ChipData.get(), "rooms")) {
            JsonObject r = e.getAsJsonObject();
            if (id.equals(ChipData.str(r, "id", ""))) return ChipData.str(r, "n", id);
        }
        return id;
    }

    /* ------------------------------------------------------------ GPS */
    private static void stopGps(ServerPlayer p, PS st) {
        st.gpsKind = null; st.gpsTarget = null; st.path = List.of(); st.gpsStatus = "";
        PacketDistributor.sendToPlayer(p, new ChipPayloads.Path("", "", new float[0]));
    }

    private static void gpsTick(ServerPlayer p, PS st, long now) {
        if (st.gpsKind == null) return;
        if (st.arrivedAt > 0) { if (now - st.arrivedAt > 6000) stopGps(p, st); return; }
        BlockPos at = p.blockPosition();
        boolean lost = st.path.isEmpty(), refresh = now - st.gpsAt > ("person".equals(st.gpsKind) ? 2000 : 6000);   // portes ouvertes ou fermées entre-temps, contact qui bouge
        if (!lost) {
            BlockPos last = st.path.get(st.path.size() - 1);
            if (!"person".equals(st.gpsKind) && at.distManhattan(last) <= 2) { arrived(p, st, now); return; }
            double best = Double.MAX_VALUE;
            for (BlockPos b : st.path) best = Math.min(best, b.distSqr(at));
            lost = best > 5;   // sorti de la bande de plus de deux blocs : nouvel itinéraire tout de suite
        }
        // au plus quatre calculs par seconde, et moins si le calcul est long (vaisseau entier)
        if (!lost && !refresh || now - st.gpsAt < Math.max(st.path.isEmpty() ? 1500 : 250, st.gpsCost * 15)) return;
        st.gpsAt = now;
        long t0 = System.nanoTime();
        ChipGps.Result r;
        if ("room".equals(st.gpsKind)) r = ChipGps.toRoom(p, st.gpsTarget);
        else if ("relay".equals(st.gpsKind)) {
            Object[] g = fr.wecraft.rebirth.parcel.Parcels.guide(p);
            if (g == null) r = new ChipGps.Result(List.of(), "Aucun point relais dans ce lieu.");
            else { st.gpsLabel = (String) g[1]; r = ChipGps.toPoint(p, (BlockPos) g[0]); }
        }
        else {
            ServerPlayer t = byPerson(p.server, st.gpsTarget);
            if (t == null) r = new ChipGps.Result(List.of(), "Puce du contact hors réseau.");
            else if (t.level() != p.level()) r = new ChipGps.Result(List.of(), "Le contact n'est pas à bord.");
            else r = ChipGps.toPoint(p, t.blockPosition());
        }
        st.gpsCost = (System.nanoTime() - t0) / 1_000_000;
        if (!lost && r.path().isEmpty() && !st.path.isEmpty()) return;   // simple rafraîchissement sans résultat : on garde la bande
        st.path = r.path(); st.gpsStatus = r.status();
        if (r.path().size() <= 1 && r.status().startsWith("Vous")) { arrived(p, st, now); return; }
        PacketDistributor.sendToPlayer(p, new ChipPayloads.Path(st.gpsLabel == null ? "" : st.gpsLabel, st.gpsStatus, encode(p, r.path())));
    }

    private static void arrived(ServerPlayer p, PS st, long now) {
        st.arrivedAt = now; st.gpsStatus = "Vous êtes arrivé.";
        p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.6f, 1.6f);
        PacketDistributor.sendToPlayer(p, new ChipPayloads.Path(st.gpsLabel == null ? "" : st.gpsLabel, st.gpsStatus, new float[0]));
    }

    /** Points du sol, en gardant seulement les changements de direction ou de hauteur. */
    private static float[] encode(ServerPlayer p, List<BlockPos> path) {
        if (path.isEmpty()) return new float[0];
        List<float[]> pts = new ArrayList<>();
        for (BlockPos b : path) pts.add(new float[]{b.getX() + .5f, ChipGps.floorY(p.serverLevel(), b), b.getZ() + .5f});
        List<float[]> keep = new ArrayList<>();
        keep.add(pts.get(0));
        for (int i = 1; i < pts.size() - 1; i++) {
            float[] a = keep.get(keep.size() - 1), b = pts.get(i), c = pts.get(i + 1);
            float dx1 = b[0] - a[0], dz1 = b[2] - a[2], dx2 = c[0] - b[0], dz2 = c[2] - b[2];
            boolean straight = Math.abs(dx1 * dz2 - dz1 * dx2) < 1e-3 && Math.abs(b[1] - a[1]) < 1e-3 && Math.abs(c[1] - b[1]) < 1e-3;
            if (!straight) keep.add(b);
        }
        if (pts.size() > 1) keep.add(pts.get(pts.size() - 1));
        float[] out = new float[keep.size() * 3];
        for (int i = 0; i < keep.size(); i++) System.arraycopy(keep.get(i), 0, out, i * 3, 3);
        return out;
    }

    public static void onLogout(ServerPlayer p) {
        PS st = ST.remove(p.getUUID());
        ChipApps.forget(p.getUUID());
        for (Iterator<Call> it = CALLS.values().iterator(); it.hasNext(); ) {
            Call c = it.next();
            if (p.getUUID().equals(c.a) || p.getUUID().equals(c.b)) { end(p.server, c, "Communication coupée."); it.remove(); }
        }
    }
}
