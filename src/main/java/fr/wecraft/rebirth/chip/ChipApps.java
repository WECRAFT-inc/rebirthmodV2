package fr.wecraft.rebirth.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.wecraft.rebirth.damage.SystemFaults;
import fr.wecraft.rebirth.eco.Eco;
import fr.wecraft.rebirth.identity.ChatTags;
import fr.wecraft.rebirth.identity.Identity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Applis de la puce côté serveur : messages privés, fil (publications et photos), banque et store. Les données d'une
 * appli ne partent qu'aux joueurs qui l'ont ouverte, et seulement quand elles changent.
 */
public final class ChipApps {
    private ChipApps() {}

    static final int CONV = 100, FEED = 120, TEXT = 240, JPEG = 30_000;

    private static final class Open { String app = "", with = "", last = ""; long shot; }
    private static final Map<UUID, Open> OPEN = new HashMap<>();
    /** Identités qui ne veulent pas être dérangées (réglage de la puce, renvoyé à la connexion). */
    private static final Set<UUID> DND = new HashSet<>();

    static boolean dnd(ServerPlayer p) { return DND.contains(p.getUUID()); }
    static void forget(UUID u) { OPEN.remove(u); DND.remove(u); }
    private static Open open(ServerPlayer p) { return OPEN.computeIfAbsent(p.getUUID(), k -> new Open()); }

    static String key(String a, String b) { return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a; }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }

    /* ============================================================ état permanent (accueil) */

    static void summary(ServerPlayer p, String id, JsonObject o) {
        Eco.summary(p, id, o);
        SocialData d = SocialData.get(p.server);
        JsonObject last = null;
        int unread = 0;
        for (Map.Entry<String, String> c : Identity.knownContacts(p).entrySet()) {
            JsonArray l = ChipData.arr(d.conv(), key(id, c.getKey()));
            if (l.isEmpty()) continue;
            unread += unread(d, id, c.getKey(), l);
            JsonObject m = l.get(l.size() - 1).getAsJsonObject();
            if (last == null || m.get("t").getAsLong() > last.get("t").getAsLong()) {
                last = new JsonObject();
                last.addProperty("n", c.getValue()); last.addProperty("x", preview(m)); last.addProperty("t", m.get("t").getAsLong()); last.addProperty("me", str(m, "f").equals(id));
            }
        }
        o.addProperty("unread", unread);
        if (last != null) o.add("lastMsg", last);
        if (!d.feed().isEmpty()) {
            JsonObject f = d.feed().get(d.feed().size() - 1).getAsJsonObject(), x = new JsonObject();
            x.addProperty("n", str(f, "n")); x.addProperty("x", preview(f)); x.addProperty("t", f.get("t").getAsLong());
            o.add("lastPost", x);
        }
    }

    private static String preview(JsonObject m) { String x = str(m, "x"); return x.isEmpty() && m.has("p") ? "Photo" : x; }

    private static int unread(SocialData d, String me, String other, JsonArray l) {
        JsonObject r = d.root.getAsJsonObject("read").has(me) ? d.read(me) : null;
        long seen = r != null && r.has(other) ? r.get(other).getAsLong() : 0;
        int n = 0;
        for (int i = l.size() - 1; i >= 0; i--) {
            JsonObject m = l.get(i).getAsJsonObject();
            if (m.get("t").getAsLong() <= seen) break;
            if (!str(m, "f").equals(me)) n++;
        }
        return n;
    }

    /* ============================================================ données d'une appli ouverte */

    /** Chaque seconde : renvoie l'appli ouverte si elle a changé. */
    static void push(ServerPlayer p, String id) {
        Open o = OPEN.get(p.getUUID());
        if (o == null || o.app.isEmpty() || id == null) return;
        JsonObject d = switch (o.app) {
            case "bank" -> Eco.bank(p, id);
            case "store" -> Eco.store(p, id);
            case "msg" -> messages(p, id, o.with);
            case "feed" -> feed(p, id);
            default -> null;
        };
        if (d == null) return;
        String js = d.toString();
        if (js.equals(o.last)) return;
        o.last = js;
        PacketDistributor.sendToPlayer(p, new ChipPayloads.App(o.app, js));
    }

    static void toast(ServerPlayer p, String text, boolean ok) {
        JsonObject o = new JsonObject();
        o.addProperty("x", text); o.addProperty("ok", ok);
        PacketDistributor.sendToPlayer(p, new ChipPayloads.App("toast", o.toString()));
    }

    private static JsonObject messages(ServerPlayer p, String id, String with) {
        SocialData d = SocialData.get(p.server);
        JsonObject o = new JsonObject();
        JsonArray list = new JsonArray();
        for (Map.Entry<String, String> c : Identity.knownContacts(p).entrySet()) {
            if (c.getKey().equals(id)) continue;
            JsonArray l = ChipData.arr(d.conv(), key(id, c.getKey()));
            JsonObject x = new JsonObject();
            x.addProperty("id", c.getKey()); x.addProperty("n", c.getValue());
            x.addProperty("on", ChipService.byPerson(p.server, c.getKey()) != null);
            if (!l.isEmpty()) {
                JsonObject m = l.get(l.size() - 1).getAsJsonObject();
                x.addProperty("last", preview(m)); x.addProperty("t", m.get("t").getAsLong());
                x.addProperty("new", c.getKey().equals(with) ? 0 : unread(d, id, c.getKey(), l));
            }
            list.add(x);
        }
        o.add("list", list);
        o.addProperty("with", with);
        if (!with.isEmpty() && Identity.knownContacts(p).containsKey(with)) {
            JsonArray l = ChipData.arr(d.conv(), key(id, with));
            o.add("conv", l);
            if (unread(d, id, with, l) > 0) { d.read(id).addProperty(with, System.currentTimeMillis()); d.setDirty(); }
        }
        return o;
    }

    private static JsonObject feed(ServerPlayer p, String id) {
        JsonObject o = new JsonObject();
        JsonArray out = new JsonArray();
        JsonArray f = SocialData.get(p.server).feed();
        for (int i = f.size() - 1; i >= 0 && out.size() < 60; i--) {
            JsonObject x = f.get(i).getAsJsonObject().deepCopy();
            JsonArray likes = ChipData.arr(x, "likes");
            boolean mine = false;
            for (JsonElement e : likes) if (e.getAsString().equals(id)) mine = true;
            x.addProperty("nl", likes.size()); x.addProperty("liked", mine); x.addProperty("own", str(x, "by").equals(id) || p.hasPermissions(2));
            x.remove("likes"); x.remove("by");
            out.add(x);
        }
        o.add("posts", out);
        return o;
    }

    /* ============================================================ actions */

    /** Vrai si l'action est une action d'appli (traitée ici). */
    static boolean onAction(ServerPlayer p, String id, String op, JsonObject a, String photo) {
        MinecraftServer s = p.server;
        String err = null, done = null;
        switch (op) {
            case "app.open" -> {
                Open o = open(p);
                o.app = str(a, "app"); o.with = str(a, "with"); o.last = "";
                push(p, id);
                return true;
            }
            case "dnd" -> { if (ChipData.bool(a, "on")) DND.add(p.getUUID()); else DND.remove(p.getUUID()); return true; }
            case "msg.send" -> { err = send(p, id, str(a, "to"), str(a, "x"), photo); if (err == null && photo != null) done = "Photo envoyée."; }
            case "feed.post" -> { err = post(p, id, str(a, "x"), photo); if (err == null) done = "Publié sur le fil."; }
            case "feed.like", "feed.del" -> {
                SocialData d = SocialData.get(s);
                for (int i = 0; i < d.feed().size(); i++) {
                    JsonObject x = d.feed().get(i).getAsJsonObject();
                    if (!str(x, "id").equals(str(a, "id"))) continue;
                    if (op.equals("feed.del")) {
                        if (!str(x, "by").equals(id) && !p.hasPermissions(2)) { err = "Cette publication n'est pas la vôtre."; break; }
                        d.photos.remove(str(x, "p"));
                        d.feed().remove(i);
                    } else {
                        JsonArray l = x.getAsJsonArray("likes");
                        com.google.gson.JsonPrimitive me = new com.google.gson.JsonPrimitive(id);
                        if (l.contains(me)) l.remove(me); else l.add(me);
                    }
                    d.setDirty();
                    break;
                }
            }
            case "photo.get" -> {
                SocialData.Photo ph = SocialData.get(s).photos.get(str(a, "id"));
                boolean ok = ph != null && (ph.scope().equals("feed") || ph.scope().contains(id));
                PacketDistributor.sendToPlayer(p, new ChipPayloads.Photo(str(a, "id"), ok ? ph.jpeg() : new byte[0]));
                return true;
            }
            default -> {
                if (!op.startsWith("bank.") && !op.startsWith("shop.")) return false;
                err = Eco.onAction(p, id, op, a);
                if (err == null) done = switch (op) {
                    case "bank.pay" -> "Virement effectué."; case "bank.ask" -> "Demande envoyée."; case "bank.bill" -> ChipData.bool(a, "ok") ? "Demande réglée." : "Demande refusée.";
                    case "bank.group" -> "Caisse mise à jour."; case "shop.buy", "shop.ad" -> "C'est dans votre inventaire."; case "shop.sell" -> "Annonce publiée."; default -> null; };
            }
        }
        if (err != null) toast(p, err, false); else if (done != null) toast(p, done, true);
        push(p, id);
        return true;
    }

    /** Photo envoyée par le client, avec l'action qui l'accompagne (message ou publication). */
    public static void onPhoto(ServerPlayer p, ChipPayloads.PhotoUp up) {
        String id = ChipService.pid(p);
        byte[] b = up.jpeg();
        Open o = open(p);
        long now = System.currentTimeMillis();
        if (id == null) return;
        if (now - o.shot < 1500) { toast(p, "Attendez un instant avant la photo suivante.", false); return; }
        if (b.length < 100 || b.length > JPEG || (b[0] & 0xFF) != 0xFF || (b[1] & 0xFF) != 0xD8) { toast(p, "Photo illisible.", false); return; }
        JsonObject a;
        try { a = JsonParser.parseString(up.json()).getAsJsonObject(); } catch (Exception e) { return; }
        String op = str(a, "op"), scope;
        if (op.equals("feed.post")) scope = "feed";
        else if (op.equals("msg.send") && Identity.knownContacts(p).containsKey(str(a, "to"))) scope = key(id, str(a, "to"));
        else return;
        String net = network(p);
        if (net != null) { toast(p, net, false); return; }
        o.shot = now;
        onAction(p, id, op, a, SocialData.get(p.server).addPhoto(scope, b));
    }

    /** Raison pour laquelle le réseau de bord ne transmet rien, ou null. */
    private static String network(ServerPlayer p) {
        if (SystemFaults.down()) return "Réseau de communication hors service.";
        if (SystemFaults.cutOff(p.getUUID())) return "Liaison avec le vaisseau perdue.";
        if (fr.wecraft.rebirth.suit.Suit.commsDown(p.getUUID())) return "Combinaison sans batterie : communications coupées.";
        return null;
    }

    private static String send(ServerPlayer p, String id, String to, String x, String photo) {
        String net = network(p);
        if (net != null) return net;
        if (to.equals(id) || !Identity.knownContacts(p).containsKey(to)) return "Destinataire inconnu.";
        x = clean(p, x);
        if (x.isEmpty() && photo == null) return "Message vide.";
        SocialData d = SocialData.get(p.server);
        String k = key(id, to);
        if (!d.conv().has(k)) d.conv().add(k, new JsonArray());
        JsonArray l = d.conv().getAsJsonArray(k);
        JsonObject m = new JsonObject();
        m.addProperty("f", id); m.addProperty("x", x); m.addProperty("t", System.currentTimeMillis());
        if (photo != null) m.addProperty("p", photo);
        l.add(m);
        while (l.size() > CONV) l.remove(0);
        d.setDirty();
        ServerPlayer q = ChipService.byPerson(p.server, to);
        if (q != null) {
            Open o = OPEN.get(q.getUUID());
            if (o != null && o.app.equals("msg") && o.with.equals(id)) push(q, to);
            else if (!dnd(q)) {
                String n = Identity.knownContacts(q).getOrDefault(id, "Numéro inconnu");
                q.displayClientMessage(Component.literal(n + " : " + preview(m)).withStyle(ChatFormatting.AQUA), true);
                q.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.5f, 1.8f);
            }
        }
        return null;
    }

    private static String clean(ServerPlayer p, String x) {
        x = x.replaceAll("[\\p{Cntrl}§]", " ").trim();
        if (x.length() > TEXT) x = x.substring(0, TEXT);
        return SystemFaults.garble(x, p.getRandom());
    }

    private static String post(ServerPlayer p, String id, String x, String photo) {
        String net = network(p);
        if (net != null) return net;
        x = clean(p, x);
        if (x.isEmpty() && photo == null) return "Publication vide.";
        SocialData d = SocialData.get(p.server);
        JsonObject m = new JsonObject();
        m.addProperty("id", d.nextId("M")); m.addProperty("by", id); m.addProperty("n", Identity.shipName(p));
        String job = ChipData.str(ChipData.person(id), "job", "");
        m.addProperty("job", job); m.addProperty("dept", ChatTags.dept(job));
        m.addProperty("x", x); m.addProperty("t", System.currentTimeMillis());
        if (photo != null) m.addProperty("p", photo);
        m.add("likes", new JsonArray());
        d.feed().add(m);
        while (d.feed().size() > FEED) { d.photos.remove(str(d.feed().get(0).getAsJsonObject(), "p")); d.feed().remove(0); }
        d.setDirty();
        return null;
    }

    /** Auto-test : comptage des non lus et aller-retour de sauvegarde, sans toucher aux données du monde. */
    public static String selfTest(MinecraftServer s) {
        SocialData d = new SocialData();
        JsonArray l = new JsonArray();
        for (int i = 1; i <= 3; i++) { JsonObject m = new JsonObject(); m.addProperty("f", i == 2 ? "a" : "b"); m.addProperty("x", "t"); m.addProperty("t", i); l.add(m); }
        d.conv().add(key("b", "a"), l);
        if (!d.conv().has(key("a", "b"))) return "clé de conversation";
        if (unread(d, "a", "b", l) != 2) return "non lus";
        d.read("a").addProperty("b", 1L);
        if (unread(d, "a", "b", l) != 1) return "lecture";
        for (int i = 0; i < SocialData.PHOTOS + 5; i++) d.addPhoto("feed", new byte[]{1, 2});
        if (d.photos.size() != SocialData.PHOTOS) return "plafond des photos";
        SocialData r = SocialData.load(d.save(new net.minecraft.nbt.CompoundTag(), s.registryAccess()), s.registryAccess());
        return r.photos.size() == SocialData.PHOTOS && r.conv().size() == 1 ? null : "sauvegarde";
    }
}
