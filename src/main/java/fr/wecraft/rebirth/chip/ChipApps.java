package fr.wecraft.rebirth.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.wecraft.rebirth.comms.Comms;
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
 * Applis de la puce côté serveur : messages privés et de groupe, fil (publications, commentaires, suivis), banque et store. Les données d'une
 * appli ne partent qu'aux joueurs qui l'ont ouverte, et seulement quand elles changent.
 */
public final class ChipApps {
    private ChipApps() {}

    static final int CONV = 1000, SHOWN = 120, FEED = 200, COMMENTS = 80, MEMBERS = 24, TEXT = 240, JPEG = 30_000;

    private static final class Open { String app = "", with = "", last = ""; long shot; }
    private static final Map<UUID, Open> OPEN = new HashMap<>();
    /** Identités qui ne veulent pas être dérangées (réglage de la puce, renvoyé à la connexion). */
    private static final Set<UUID> DND = new HashSet<>();

    static boolean dnd(ServerPlayer p) { return DND.contains(p.getUUID()); }
    static void forget(UUID u) { OPEN.remove(u); DND.remove(u); }
    private static Open open(ServerPlayer p) { return OPEN.computeIfAbsent(p.getUUID(), k -> new Open()); }

    static String key(String a, String b) { return b.startsWith("#") ? b : a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a; }

    /* ============================================================ groupes de discussion */

    /** Nom d'une conversation de groupe (Messages ou groupe de travail), null si elle n'existe plus. */
    @javax.annotation.Nullable
    public static String groupName(MinecraftServer s, SocialData d, String k) {
        if (k.startsWith("#W")) return fr.wecraft.rebirth.work.Work.groupName(s, k.substring(2));
        JsonObject g = ChipData.obj(d.groups(), k);
        return g == null ? null : str(g, "n");
    }

    private static boolean member(ServerPlayer p, String id, String k) {
        if (k.startsWith("#W")) return fr.wecraft.rebirth.work.Work.rankIn(p, k.substring(2)) != null;
        return ChipData.arr(ChipData.obj(SocialData.get(p.server).groups(), k), "m").contains(new com.google.gson.JsonPrimitive(id));
    }

    /** Conversations du joueur : contacts puis groupes, clé vers nom affiché. */
    private static Map<String, String> talks(ServerPlayer p, String id) {
        Map<String, String> m = new java.util.LinkedHashMap<>(Identity.knownContacts(p));
        m.remove(id);
        SocialData d = SocialData.get(p.server);
        for (String k : d.groups().keySet()) if (member(p, id, k)) m.put(k, str(d.groups().getAsJsonObject(k), "n"));
        for (String[] g : fr.wecraft.rebirth.work.Work.groupsOf(p)) m.put("#W" + g[0], g[1]);
        return m;
    }

    private static JsonObject line(SocialData d, String k, String f, String n, String x) {
        JsonObject m = new JsonObject();
        m.addProperty("i", d.nextId("m")); m.addProperty("f", f); m.addProperty("n", n); m.addProperty("x", x); m.addProperty("t", System.currentTimeMillis());
        if (!d.conv().has(k)) d.conv().add(k, new JsonArray());
        JsonArray l = d.conv().getAsJsonArray(k);
        l.add(m);
        while (l.size() > CONV) { d.dropPhoto(str(l.get(0).getAsJsonObject(), "p")); l.remove(0); }
        d.setDirty();
        return m;
    }

    /** Parti d'un endroit mal couvert : le message garde la qualité et le retard de son départ, jusqu'à ce que son auteur retrouve le signal. */
    private static void trajet(JsonObject m, ServerPlayer de) {
        Comms.Lien l = Comms.lien(de); if (l.q() >= Comms.NET && l.retard() == 0) return;
        m.addProperty("q", Math.round(l.q() * 100) / 100.0); m.addProperty("d", l.retard());
    }
    /** De retour à portée : la puce renvoie proprement tout ce qui était parti abîmé. */
    public static void retransmettre(ServerPlayer p) {
        String id = ChipService.pid(p); if (id == null) return;
        SocialData d = SocialData.get(p.server); boolean ch = false;
        for (Map.Entry<String, String> c : talks(p, id).entrySet()) for (JsonElement e : ChipData.arr(d.conv(), key(id, c.getKey()))) { JsonObject m = e.getAsJsonObject(); if (m.has("q") && str(m, "f").equals(id)) { m.remove("q"); m.remove("d"); ch = true; } }
        if (ch) d.setDirty();
    }
    /** Ce message, tel que cette personne le reçoit ; null : pas encore arrivé. */
    @javax.annotation.Nullable
    private static JsonObject vu(ServerPlayer p, String id, JsonObject m) {
        if (str(m, "f").equals(id)) return m;
        Comms.Lien l = Comms.lien(p); double q = Math.min(l.q(), m.has("q") ? m.get("q").getAsDouble() : 1); long t = m.get("t").getAsLong();
        long retard = Math.max(l.retard(), m.has("d") ? m.get("d").getAsLong() : 0);
        if (q <= 0.005 || retard > 0 && System.currentTimeMillis() < t + retard) return null;
        if (q >= Comms.NET) return m;
        JsonObject c = m.deepCopy(); String x = Comms.brouiller(str(m, "x"), q, t);
        if (q < 0.4 && c.has("p")) { c.remove("p"); x = (x.isEmpty() ? "" : x + " ") + "[image illisible]"; }
        c.addProperty("x", x); return c;
    }

    /** Message d'un groupe de travail (/groupe ou écran Travail), repris dans la conversation de la puce. */
    public static void workLine(MinecraftServer s, String group, @javax.annotation.Nullable ServerPlayer from, String name, String text) {
        String id = from == null ? "" : ChipService.pid(from);
        JsonObject m = line(SocialData.get(s), "#W" + group, id == null ? "" : id, name == null ? "" : name, text);
        if (from != null) trajet(m, from);
        if (from != null) fr.wecraft.rebirth.staff.Moderation.check(from, "groupe " + groupName(s, SocialData.get(s), "#W" + group), "#W" + group, str(m, "i"), text);
    }

    private static String group(ServerPlayer p, String id, String op, JsonObject a) {
        SocialData d = SocialData.get(p.server);
        Map<String, String> known = Identity.knownContacts(p);
        String k = str(a, "k"), me = Identity.shipName(p);
        if (op.equals("msg.group")) {
            String n = clean(p, str(a, "n"));
            JsonArray m = new JsonArray();
            m.add(id);
            for (JsonElement e : ChipData.arr(a, "m")) if (known.containsKey(e.getAsString()) && !e.getAsString().equals(id) && m.size() < MEMBERS) m.add(e.getAsString());
            if (n.length() < 2 || n.length() > 32) return "Nom du groupe de 2 à 32 caractères.";
            if (m.size() < 2) return "Choisissez au moins une personne.";
            k = d.nextId("#G");
            JsonObject g = new JsonObject();
            g.addProperty("n", n); g.addProperty("by", id); g.add("m", m);
            d.groups().add(k, g);
            line(d, k, "", "", me + " a créé le groupe.");
            fr.wecraft.rebirth.staff.Moderation.check(p, "nom de groupe", k, "", n);
            open(p).with = k;
            return null;
        }
        JsonObject g = ChipData.obj(d.groups(), k);
        if (g == null || !member(p, id, k)) return "Groupe introuvable.";
        JsonArray m = g.getAsJsonArray("m");
        if (op.equals("msg.add")) {
            String to = str(a, "to");
            if (!known.containsKey(to)) return "Personne inconnue.";
            if (m.contains(new com.google.gson.JsonPrimitive(to))) return "Cette personne est déjà dans le groupe.";
            if (m.size() >= MEMBERS) return "Le groupe est complet.";
            m.add(to);
            line(d, k, "", "", me + " a ajouté " + known.get(to) + ".");
        } else {
            m.remove(new com.google.gson.JsonPrimitive(id));
            line(d, k, "", "", me + " a quitté le groupe.");
            if (m.isEmpty()) d.groups().remove(k);   // la conversation reste lisible par la modération
            open(p).with = "";
        }
        d.setDirty();
        return null;
    }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }

    /* ============================================================ état permanent (accueil) */

    static void summary(ServerPlayer p, String id, JsonObject o) {
        Eco.summary(p, id, o);
        SocialData d = SocialData.get(p.server);
        JsonObject fc = new JsonObject();
        for (Map.Entry<String, String> c : Identity.knownContacts(p).entrySet()) if (d.faces().has(c.getKey())) fc.add(c.getValue(), d.faces().get(c.getKey()));
        if (d.faces().has(id)) fc.add(Identity.shipName(p), d.faces().get(id));
        o.add("faces", fc);
        JsonObject last = null;
        int unread = 0;
        for (Map.Entry<String, String> c : talks(p, id).entrySet()) {
            JsonArray l = ChipData.arr(d.conv(), key(id, c.getKey()));
            if (l.isEmpty()) continue;
            unread += unread(p, d, id, c.getKey(), l);
            JsonObject m = dernier(p, id, l); if (m == null) continue;
            if (last == null || m.get("t").getAsLong() > last.get("t").getAsLong()) {
                last = new JsonObject();
                last.addProperty("n", c.getValue()); last.addProperty("x", preview(m)); last.addProperty("t", m.get("t").getAsLong()); last.addProperty("me", str(m, "f").equals(id));
            }
        }
        o.addProperty("unread", unread);
        o.addProperty("votes", Votes.waiting(p, id));
        if (last != null) o.add("lastMsg", last);
        if (!d.feed().isEmpty()) {
            JsonObject f = d.feed().get(d.feed().size() - 1).getAsJsonObject(), x = new JsonObject();
            x.addProperty("n", str(f, "n")); x.addProperty("x", preview(f)); x.addProperty("t", f.get("t").getAsLong());
            o.add("lastPost", x);
        }
    }

    private static String preview(JsonObject m) { String x = str(m, "x"); return x.isEmpty() && m.has("p") ? "Photo" : x; }

    /** Le dernier message arrivé jusqu'à cette personne. */
    @javax.annotation.Nullable
    private static JsonObject dernier(ServerPlayer p, String id, JsonArray l) { for (int i = l.size() - 1; i >= Math.max(0, l.size() - 20); i--) { JsonObject m = vu(p, id, l.get(i).getAsJsonObject()); if (m != null) return m; } return null; }

    private static int unread(@javax.annotation.Nullable ServerPlayer p, SocialData d, String me, String other, JsonArray l) {
        JsonObject r = d.root.getAsJsonObject("read").has(me) ? d.read(me) : null;
        long seen = r != null && r.has(other) ? r.get(other).getAsLong() : 0;
        int n = 0;
        for (int i = l.size() - 1; i >= 0; i--) {
            JsonObject m = l.get(i).getAsJsonObject();
            if (m.get("t").getAsLong() <= seen) break;
            if (!str(m, "f").equals(me) && (p == null || vu(p, me, m) != null)) n++;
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
            case "feed" -> feed(p, id, o.with);
            case "votes" -> Votes.view(p, id);
            case "bestiaire" -> fr.wecraft.rebirth.monde.Bestiaire.pour(p.server);
            default -> null;
        };
        if (d == null) return;
        String js = d.toString();
        if (js.equals(o.last)) return;
        o.last = js;
        if (o.app.equals("votes")) { d.addProperty("now", System.currentTimeMillis()); js = d.toString(); }   // l'heure du serveur, pour des comptes à rebours justes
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
        for (Map.Entry<String, String> c : talks(p, id).entrySet()) {
            JsonArray l = ChipData.arr(d.conv(), key(id, c.getKey()));
            JsonObject x = new JsonObject();
            x.addProperty("id", c.getKey()); x.addProperty("n", c.getValue());
            boolean grp = c.getKey().startsWith("#");
            x.addProperty("on", !grp && ChipService.byPerson(p.server, c.getKey()) != null);
            if (grp) x.addProperty("g", true);
            JsonObject m = dernier(p, id, l);
            if (m != null) {
                x.addProperty("last", preview(m)); x.addProperty("t", m.get("t").getAsLong());
                x.addProperty("new", c.getKey().equals(with) ? 0 : unread(p, d, id, c.getKey(), l));
            }
            list.add(x);
        }
        o.add("list", list);
        o.addProperty("with", with);
        if (!with.isEmpty() && talks(p, id).containsKey(with)) {
            JsonArray l = ChipData.arr(d.conv(), key(id, with)), out = new JsonArray();
            for (int i = Math.max(0, l.size() - SHOWN); i < l.size(); i++) { JsonObject m = vu(p, id, l.get(i).getAsJsonObject()); if (m != null) out.add(m); }
            o.add("conv", out);
            if (with.startsWith("#")) {
                Map<String, String> known = Identity.knownContacts(p);
                JsonArray who = new JsonArray();
                for (JsonElement e : ChipData.arr(ChipData.obj(d.groups(), with), "m")) who.add(e.getAsString().equals(id) ? "Vous" : known.getOrDefault(e.getAsString(), Identity.rpName(p.server, UUID.fromString(e.getAsString()))));
                o.add("who", who);
            }
            if (unread(p, d, id, with, l) > 0) { d.read(id).addProperty(with, System.currentTimeMillis()); d.setDirty(); }
        }
        return o;
    }

    /** Fil : {@code with} est la publication dont on lit les commentaires. */
    private static JsonObject feed(ServerPlayer p, String id, String with) {
        JsonObject o = new JsonObject();
        JsonArray out = new JsonArray();
        SocialData d = SocialData.get(p.server);
        JsonArray f = d.feed();
        boolean mod = fr.wecraft.rebirth.staff.Staff.can(p, "messages");
        JsonObject follow = d.root.getAsJsonObject("follow").has(id) ? d.follow(id) : new JsonObject(), saved = d.root.getAsJsonObject("saved").has(id) ? d.saved(id) : new JsonObject();
        int recent = 0;
        JsonObject fc = new JsonObject();
        for (int i = f.size() - 1; i >= 0; i--) {
            JsonObject src = f.get(i).getAsJsonObject();
            String by = str(src, "by"), pid = str(src, "id");
            // les 60 dernières, et plus loin seulement ce qu'on suit ou qu'on a enregistré
            if (recent++ >= 60 && !follow.has(by) && !saved.has(pid)) continue;
            JsonObject x = src.deepCopy();
            JsonArray likes = ChipData.arr(x, "likes"), com = ChipData.arr(x, "c");
            x.addProperty("nl", likes.size()); x.addProperty("liked", likes.contains(new com.google.gson.JsonPrimitive(id)));
            x.addProperty("nc", com.size()); x.addProperty("own", by.equals(id) || mod); x.addProperty("me", by.equals(id));
            x.addProperty("fol", follow.has(by)); x.addProperty("sav", saved.has(pid));
            x.remove("likes"); x.remove("by"); x.remove("c");
            if (d.faces().has(by)) fc.add(str(x, "n"), d.faces().get(by));
            if (pid.equals(with)) {
                JsonArray cs = new JsonArray();
                for (JsonElement e : com) {
                    JsonObject c = e.getAsJsonObject().deepCopy();
                    c.addProperty("own", str(c, "by").equals(id) || by.equals(id) || mod);
                    if (d.faces().has(str(c, "by"))) fc.add(str(c, "n"), d.faces().get(str(c, "by")));
                    c.remove("by");
                    cs.add(c);
                }
                o.add("com", cs); o.addProperty("comOf", with);
            }
            out.add(x);
        }
        o.add("posts", out);
        o.add("faces", fc);
        JsonArray fl = new JsonArray();
        for (String k : follow.keySet()) { JsonObject x = new JsonObject(); x.addProperty("n", follow.get(k).getAsString()); fl.add(x); }
        o.add("follow", fl);
        // abonnés de chaque auteur (et de soi-même), pour les profils
        Map<String, Integer> fans = new java.util.HashMap<>();
        for (var e : d.root.getAsJsonObject("follow").entrySet()) for (String who : e.getValue().getAsJsonObject().keySet()) fans.merge(who, 1, Integer::sum);
        JsonObject fo = new JsonObject();
        for (JsonElement e : f) { JsonObject x = e.getAsJsonObject(); Integer n = fans.get(str(x, "by")); if (n != null) fo.addProperty(str(x, "n"), n); }
        for (Map.Entry<String, String> c : fr.wecraft.rebirth.identity.Identity.knownContacts(p).entrySet()) { Integer n = fans.get(c.getKey()); if (n != null) fo.addProperty(c.getValue(), n); if (d.faces().has(c.getKey())) fc.add(c.getValue(), d.faces().get(c.getKey())); }
        o.add("fans", fo);
        o.addProperty("mine", fans.getOrDefault(id, 0));
        return o;
    }

    /** Identité derrière un nom affiché : auteur du fil ou contact connu ; vide si personne. */
    private static String named(ServerPlayer p, SocialData d, String n) {
        for (int i = d.feed().size() - 1; i >= 0; i--) if (str(d.feed().get(i).getAsJsonObject(), "n").equals(n)) return str(d.feed().get(i).getAsJsonObject(), "by");
        for (Map.Entry<String, String> c : fr.wecraft.rebirth.identity.Identity.knownContacts(p).entrySet()) if (c.getValue().equals(n)) return c.getKey();
        return "";
    }

    private static int at(SocialData d, String post) {
        for (int i = 0; i < d.feed().size(); i++) if (str(d.feed().get(i).getAsJsonObject(), "id").equals(post)) return i;
        return -1;
    }

    /** Suppression par la modération : « M12 » (publication) ou « M12/C3 » (commentaire). */
    public static void deletePost(MinecraftServer s, String ref) {
        SocialData d = SocialData.get(s);
        String[] r = ref.split("/");
        int i = at(d, r[0]);
        if (i < 0) return;
        JsonObject x = d.feed().get(i).getAsJsonObject();
        if (r.length == 1) { d.dropPhoto(str(x, "p")); d.feed().remove(i); }
        else { JsonArray c = ChipData.arr(x, "c"); for (int k = 0; k < c.size(); k++) if (str(c.get(k).getAsJsonObject(), "id").equals(r[1])) { c.remove(k); break; } }
        d.setDirty();
    }

    private static String comment(ServerPlayer p, String id, String post, String x) {
        String net = reseau(p);
        if (net != null) return net;
        SocialData d = SocialData.get(p.server);
        int i = at(d, post);
        if (i < 0) return "Cette publication n'existe plus.";
        x = clean(p, x);
        if (x.isEmpty()) return "Commentaire vide.";
        JsonObject o = d.feed().get(i).getAsJsonObject(), c = new JsonObject();
        if (!o.has("c")) o.add("c", new JsonArray());
        c.addProperty("id", d.nextId("C")); c.addProperty("by", id); c.addProperty("n", Identity.shipName(p)); c.addProperty("x", x); c.addProperty("t", System.currentTimeMillis());
        o.getAsJsonArray("c").add(c);
        while (o.getAsJsonArray("c").size() > COMMENTS) o.getAsJsonArray("c").remove(0);
        d.setDirty();
        ServerPlayer q = str(o, "by").equals(id) ? null : ChipService.byPerson(p.server, str(o, "by"));
        if (q != null && !dnd(q)) q.displayClientMessage(Component.literal(Identity.shipName(p) + " a commenté votre publication : " + x).withStyle(ChatFormatting.AQUA), true);
        fr.wecraft.rebirth.staff.Moderation.check(p, "commentaire", "feed", post + "/" + str(c, "id"), x);
        return null;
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
            case "feed.post" -> { err = post(p, id, str(a, "x"), photo, str(a, "s"), a.has("r") ? a.get("r").getAsInt() : 178); if (err == null) done = "Publié sur le fil."; }
            case "face.set" -> { if (photo == null) return true; SocialData.get(s).face(id, photo); done = "Photo de profil changée."; }
            case "face.clear" -> {   // la sienne, ou celle de l'auteur d'une publication pour un modérateur
                SocialData d = SocialData.get(s);
                String who = id;
                if (a.has("id")) {
                    int i = at(d, str(a, "id"));
                    if (i < 0 || !fr.wecraft.rebirth.staff.Staff.can(p, "messages")) return true;
                    who = str(d.feed().get(i).getAsJsonObject(), "by");
                }
                d.face(who, ""); done = "Photo de profil retirée.";
            }
            case "parcel.mode" -> { boolean m = ChipData.bool(a, "on"); fr.wecraft.rebirth.parcel.Parcels.hand(s, id, m); done = m ? "Vos achats vous seront remis en main propre." : "Vos achats iront au point relais le plus proche."; }
            case "parcel.take" -> err = fr.wecraft.rebirth.parcel.Parcels.take(p, id, a);
            case "msg.group", "msg.add", "msg.leave" -> { err = group(p, id, op, a); if (err == null && op.equals("msg.group")) done = "Groupe créé."; }
            case "vote.new", "vote.cast", "vote.close", "vote.del" -> {
                err = reseau(p);
                if (err == null) err = Votes.onAction(p, id, op, a);
                if (err == null) done = switch (op) { case "vote.new" -> "Vote ouvert."; case "vote.cast" -> ChipData.arr(a, "c").isEmpty() ? "Vote retiré." : "Vote enregistré."; case "vote.close" -> "Vote clos."; default -> "Vote supprimé."; };
            }
            case "feed.com" -> err = comment(p, id, str(a, "id"), str(a, "x"));
            case "feed.like", "feed.del", "feed.save", "feed.follow", "feed.comdel" -> {
                SocialData d = SocialData.get(s);
                int i = at(d, str(a, "id"));
                if (i < 0) break;
                JsonObject x = d.feed().get(i).getAsJsonObject();
                boolean mine = str(x, "by").equals(id), mod = fr.wecraft.rebirth.staff.Staff.can(p, "messages");
                com.google.gson.JsonPrimitive me = new com.google.gson.JsonPrimitive(id);
                switch (op) {
                    case "feed.del" -> { if (mine || mod) deletePost(s, str(a, "id")); else err = "Cette publication n'est pas la vôtre."; }
                    case "feed.comdel" -> {
                        for (JsonElement e : ChipData.arr(x, "c")) if (str(e.getAsJsonObject(), "id").equals(str(a, "c")) && (mine || mod || str(e.getAsJsonObject(), "by").equals(id))) { deletePost(s, str(a, "id") + "/" + str(a, "c")); break; }
                    }
                    case "feed.save" -> { JsonObject v = d.saved(id); if (v.has(str(a, "id"))) v.remove(str(a, "id")); else v.addProperty(str(a, "id"), System.currentTimeMillis()); }
                    case "feed.follow" -> { JsonObject v = d.follow(id); if (mine) break; if (v.has(str(x, "by"))) v.remove(str(x, "by")); else v.addProperty(str(x, "by"), str(x, "n")); }
                    default -> { JsonArray l = x.getAsJsonArray("likes"); if (l.contains(me)) l.remove(me); else l.add(me); }
                }
                d.setDirty();
            }
            case "feed.who" -> {   // suivre (ou ne plus suivre) depuis un profil ou la liste des personnes
                SocialData d = SocialData.get(s);
                String who = named(p, d, str(a, "n"));
                if (who.isEmpty() || who.equals(id)) break;
                JsonObject v = d.follow(id);
                if (v.has(who)) { v.remove(who); done = "Vous ne suivez plus " + str(a, "n") + "."; } else { v.addProperty(who, str(a, "n")); done = "Vous suivez " + str(a, "n") + "."; }
                d.setDirty();
            }
            case "feed.unfollow" -> {
                JsonObject v = SocialData.get(s).follow(id);
                for (String k : new java.util.ArrayList<>(v.keySet())) if (v.get(k).getAsString().equals(str(a, "n"))) v.remove(k);
                SocialData.get(s).setDirty();
            }
            case "photo.get" -> {
                SocialData.Photo ph = SocialData.get(s).photos.get(str(a, "id"));
                boolean ok = ph != null && (ph.scope().equals("feed") || ph.scope().equals("face") || ph.scope().equals("espece") || ph.scope().startsWith("#") && id != null && member(p, id, ph.scope()) || id != null && ph.scope().contains(id) || fr.wecraft.rebirth.staff.Staff.can(p, "messages"));
                PacketDistributor.sendToPlayer(p, new ChipPayloads.Photo(str(a, "id"), ok ? ph.jpeg() : new byte[0]));
                return true;
            }
            default -> {
                if (!op.startsWith("bank.") && !op.startsWith("shop.")) return false;
                err = reseau(p);
                if (err == null) err = Eco.onAction(p, id, op, a);
                if (err == null) done = switch (op) {
                    case "bank.pay" -> "Virement effectué."; case "bank.ask" -> "Demande envoyée."; case "bank.bill" -> ChipData.bool(a, "ok") ? "Demande réglée." : "Demande refusée.";
                    case "bank.group" -> "Caisse mise à jour."; case "shop.buy", "shop.ad", "shop.sell" -> Eco.note; default -> null; };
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
        else if (op.equals("face.set")) scope = "face";
        else if (op.equals("espece")) {   // observation : l'appareil enregistre sur place, le réseau n'est pas nécessaire
            String e = str(a, "id");
            net.minecraft.core.BlockPos at = a.has("pos") ? net.minecraft.core.BlockPos.of(a.get("pos").getAsLong()) : null;
            if (!fr.wecraft.rebirth.monde.Bestiaire.verifier(p, e, a.has("e") ? a.get("e").getAsInt() : -1, at)) return;
            o.shot = now;
            toast(p, fr.wecraft.rebirth.monde.Bestiaire.get(p.server).photo(p, e, SocialData.get(p.server).addPhoto("espece", b)), true);
            push(p, id);
            return;
        }
        else if (op.equals("msg.send") && talks(p, id).containsKey(str(a, "to"))) scope = key(id, str(a, "to"));
        else return;
        String net = network(p);
        if (net != null) { toast(p, net, false); return; }
        o.shot = now;
        onAction(p, id, op, a, SocialData.get(p.server).addPhoto(scope, b));
    }

    /** Raison pour laquelle le réseau de bord ne transmet rien, ou null. */
    private static String network(ServerPlayer p) {
        if (fr.wecraft.rebirth.suit.Suit.commsDown(p.getUUID())) return "Combinaison sans batterie : communications coupées.";
        return Comms.qualite(p) <= 0.005 ? Comms.horsReseau(p) : null;
    }
    /** Fil, banque, votes, achats : il faut un signal correct, pas seulement un filet de voix. */
    private static String reseau(ServerPlayer p) { String n = network(p); return n != null ? n : Comms.horsReseau(p); }

    private static String send(ServerPlayer p, String id, String to, String x, String photo) {
        String net = network(p);
        if (net != null) return net;
        if (to.equals(id) || !talks(p, id).containsKey(to)) return "Destinataire inconnu.";
        x = clean(p, x);
        if (x.isEmpty() && photo == null) return "Message vide.";
        SocialData d = SocialData.get(p.server);
        String k = key(id, to), me = Identity.shipName(p);
        if (to.startsWith("#W") && photo == null) return fr.wecraft.rebirth.work.Work.say(p, to.substring(2), x);
        JsonObject m = line(d, k, id, me, x);
        if (photo != null) m.addProperty("p", photo);
        trajet(m, p);
        if (!to.startsWith("#")) { ServerPlayer q = ChipService.byPerson(p.server, to); if (q != null) ring(q, id, Identity.knownContacts(q).getOrDefault(id, "Numéro inconnu"), m); }
        else if (to.startsWith("#G")) for (JsonElement e : ChipData.arr(ChipData.obj(d.groups(), to), "m")) {
            ServerPlayer q = e.getAsString().equals(id) ? null : ChipService.byPerson(p.server, e.getAsString());
            if (q != null) ring(q, to, groupName(p.server, d, to) + " · " + Identity.knownContacts(q).getOrDefault(id, me), m);
        }
        fr.wecraft.rebirth.staff.Moderation.check(p, to.startsWith("#") ? "groupe " + groupName(p.server, d, to) : "message privé", k, str(m, "i"), x);
        return null;
    }

    /** Message reçu : rafraîchit la conversation si elle est ouverte, sinon bannière et carillon. */
    private static void ring(ServerPlayer q, String conv, String from, JsonObject m) {
        long retard = Math.max(Comms.lien(q).retard(), m.has("d") ? m.get("d").getAsLong() : 0);
        if (retard <= 0) { sonner(q, conv, from, m); return; }
        UUID u = q.getUUID(); MinecraftServer s = q.server;
        Comms.plusTard(retard + 50, () -> { ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null) sonner(p, conv, from, m); });
    }
    private static void sonner(ServerPlayer q, String conv, String from, JsonObject brut) {
        Open o = OPEN.get(q.getUUID());
        String id = ChipService.pid(q);
        JsonObject m = id == null ? null : vu(q, id, brut); if (m == null) return;
        if (o != null && o.app.equals("msg") && o.with.equals(conv)) push(q, id);
        else if (!dnd(q)) {
            q.displayClientMessage(Component.literal(from + " : " + preview(m)).withStyle(ChatFormatting.AQUA), true);
            q.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.5f, 1.8f);
        }
    }

    private static String clean(ServerPlayer p, String x) {
        x = x.replaceAll("[\\p{Cntrl}§]", " ").trim();
        if (x.length() > TEXT) x = x.substring(0, TEXT);
        return x;
    }

    private static String post(ServerPlayer p, String id, String x, String photo, String song, int ratio) {
        String down = reseau(p);
        if (down != null) return down;
        x = clean(p, x);
        if (x.isEmpty() && photo == null) return "Publication vide.";
        SocialData d = SocialData.get(p.server);
        JsonObject m = new JsonObject();
        m.addProperty("id", d.nextId("M")); m.addProperty("by", id); m.addProperty("n", Identity.shipName(p));
        String job = ChipData.str(ChipData.person(id), "job", "");
        m.addProperty("job", job); m.addProperty("dept", ChatTags.dept(job));
        m.addProperty("x", x); m.addProperty("t", System.currentTimeMillis());
        if (photo != null) { m.addProperty("p", photo); m.addProperty("r", Math.max(50, Math.min(200, ratio))); }
        net.minecraft.resources.ResourceLocation sl = net.minecraft.resources.ResourceLocation.tryParse(song);
        if (!song.isEmpty() && sl != null && p.server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.JUKEBOX_SONG).containsKey(sl)) m.addProperty("s", song);
        m.add("likes", new JsonArray()); m.add("c", new JsonArray());
        d.feed().add(m);
        fr.wecraft.rebirth.staff.Moderation.check(p, "publication", "feed", str(m, "id"), x);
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
        if (unread(null, d, "a", "b", l) != 2) return "non lus";
        d.read("a").addProperty("b", 1L);
        if (unread(null, d, "a", "b", l) != 1) return "lecture";
        for (int i = 0; i < SocialData.PHOTOS + 5; i++) d.addPhoto("feed", new byte[]{1, 2});
        if (d.photos.size() != SocialData.PHOTOS) return "plafond des photos";
        SocialData r = SocialData.load(d.save(new net.minecraft.nbt.CompoundTag(), s.registryAccess()), s.registryAccess());
        return r.photos.size() == SocialData.PHOTOS && r.conv().size() == 1 ? null : "sauvegarde";
    }
}
