package fr.wecraft.rebirth.work;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.identity.IdPayloads;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/**
 * Travail et groupes, côté serveur.
 * <ul>
 *   <li><b>Fiche de poste</b> : le métier attribué par le staff ({@link Jobs}), à consulter seulement : mission, tâches, lieu, quart, chefs et collègues.</li>
 *   <li><b>Groupes</b> : tout joueur crée un groupe ou une entreprise ; chef, adjoints, membres ; invitations aux
 *       personnes proches ; discussion du groupe ; caisse commune (dépôts par tous, retraits par le chef et les adjoints, depuis la banque de la puce).</li>
 * </ul>
 * Le métier attribué est envoyé à l'ordinateur de bord (message {@code job.set}), qui en tire le niveau d'accès et les étiquettes de porte.
 */
public final class Work {
    private Work() {}

    static final int GROUP_CHAT = 40, NEAR = 8;
    static final String[] RANKS = {"membre", "adjoint", "chef"};

    /* ============================================================ outils */

    static MutableComponent msg(String text, ChatFormatting color) { return Component.literal(text).withStyle(color); }

    static String s(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : ""; }

    /** Identité à bord (puce portée) : c'est elle qui a un métier dans l'ordinateur de bord. */
    static UUID ident(ServerPlayer p) { return Identity.shipIdentity(p); }

    static JsonObject person(UUID id) { return id == null ? null : ChipData.person(id.toString()); }

    static String jobOf(UUID id) { return ChipData.str(person(id), "job", ""); }

    static String nameOf(MinecraftServer srv, UUID id) {
        String n = ChipData.str(person(id), "n", "");
        return n.isEmpty() ? Identity.rpName(srv, id) : n;
    }

    static JsonObject people() {
        JsonObject o = ChipData.obj(ChipData.get(), "people");
        return o == null ? new JsonObject() : o;
    }

    static boolean online(MinecraftServer srv, UUID identity) {
        for (ServerPlayer q : srv.getPlayerList().getPlayers()) if (identity.equals(ident(q))) return true;
        return false;
    }

    static boolean staff(ServerPlayer p) { return p.hasPermissions(2); }

    /** Métier de ce joueur : celui du fichier d'attributions, sinon celui que porte sa fiche dans l'ordinateur de bord. */
    static String jobName(ServerPlayer p) { String a = Jobs.assigned(p.getGameProfile().getName()); return a != null ? a : jobOf(ident(p)); }

    /** L'ordinateur de bord suit le fichier : dès qu'une fiche ne porte pas le métier attribué, on la corrige. */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 300 != 90) return;
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            String a = Jobs.assigned(p.getGameProfile().getName()); if (a == null || person(p.getUUID()) == null) continue;
            String cur = jobOf(p.getUUID()); if (Jobs.norm(cur).equals(Jobs.norm(a))) continue;
            if (send(e.getServer(), p.getUUID(), Jobs.byName(a), Jobs.byName(cur)) == null) p.sendSystemMessage(msg("Votre poste à bord : " + a + ". Fiche de poste dans le menu N.", ChatFormatting.AQUA));
        }
    }

    static void send(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("work", data(p).toString()));
    }

    /** Rafraîchit l'écran de tous les joueurs connectés qui l'ont ouvert (simple : on renvoie à ceux concernés). */
    static void refresh(MinecraftServer srv, Collection<UUID> players) {
        for (UUID u : players) { ServerPlayer q = srv.getPlayerList().getPlayer(u); if (q != null) PacketDistributor.sendToPlayer(q, new IdPayloads.Panel("work-refresh", data(q).toString())); }
    }

    /* ============================================================ données de l'écran */

    static JsonObject data(ServerPlayer p) {
        MinecraftServer srv = p.server;
        WorkData d = WorkData.get(srv);
        UUID id = ident(p);
        JsonObject o = new JsonObject();
        o.addProperty("chip", id != null);
        o.addProperty("staff", staff(p));
        MeridianService svc = MeridianService.get();
        o.addProperty("link", svc != null && svc.link() != null && svc.link().online());
        String jobName = jobName(p);
        Jobs.Job job = Jobs.byName(jobName);
        JsonObject me = new JsonObject();
        me.addProperty("job", jobName);
        me.addProperty("team", ChipData.str(person(id), "team", "aucune"));
        if (job != null) {
            me.addProperty("service", job.service()); me.addProperty("category", job.category());
            me.addProperty("level", job.level()); me.addProperty("chief", job.chief()); me.addProperty("shift", job.shift());
            me.addProperty("desc", job.description()); me.addProperty("place", job.place());
            JsonArray ta = new JsonArray(); job.tasks().forEach(ta::add); me.add("tasks", ta);
            JsonArray t = new JsonArray(); job.tags().forEach(t::add); me.add("tags", t);
        }
        o.add("me", me);
        // chefs et collègues du service
        JsonArray chiefs = new JsonArray(), mates = new JsonArray();
        if (job != null) for (Map.Entry<String, JsonElement> e : people().entrySet()) {
            JsonObject q = e.getValue().getAsJsonObject();
            Jobs.Job qj = Jobs.byName(ChipData.str(q, "job", ""));
            if (qj == null || !Jobs.norm(qj.service()).equals(Jobs.norm(job.service())) || (id != null && e.getKey().equals(id.toString()))) continue;
            JsonObject m = new JsonObject();
            m.addProperty("n", ChipData.str(q, "n", "?")); m.addProperty("job", qj.name());
            m.addProperty("on", online(srv, UUID.fromString(e.getKey())));
            (qj.chief() ? chiefs : mates).add(m);
        }
        o.add("chiefs", chiefs); o.add("mates", mates);
        // groupes
        JsonArray groups = new JsonArray(), invites = new JsonArray();
        for (Map.Entry<String, JsonElement> e : d.groups().entrySet()) {
            JsonObject g = e.getValue().getAsJsonObject();
            JsonObject mem = g.getAsJsonObject("members");
            String rank = mem.has(p.getUUID().toString()) ? mem.get(p.getUUID().toString()).getAsString() : null;
            boolean invited = false;
            for (JsonElement i : g.getAsJsonArray("invites")) if (i.getAsString().equals(p.getUUID().toString())) invited = true;
            if (invited) { JsonObject iv = new JsonObject(); iv.addProperty("id", e.getKey()); iv.addProperty("name", s(g, "name")); iv.addProperty("sigle", s(g, "sigle")); invites.add(iv); }
            if (rank == null) continue;
            JsonObject gg = new JsonObject();
            gg.addProperty("id", e.getKey()); gg.addProperty("name", s(g, "name")); gg.addProperty("sigle", s(g, "sigle"));
            gg.addProperty("kind", s(g, "kind")); gg.addProperty("color", g.get("color").getAsInt()); gg.addProperty("rank", rank);
            gg.addProperty("caisse", g.get("caisse").getAsLong());
            JsonArray members = new JsonArray();
            List<Map.Entry<String, JsonElement>> ms = new ArrayList<>(mem.entrySet());
            ms.sort(Comparator.comparingInt((Map.Entry<String, JsonElement> m) -> -rankIdx(m.getValue().getAsString())));
            for (Map.Entry<String, JsonElement> m : ms) {
                JsonObject mm = new JsonObject();
                UUID mu = UUID.fromString(m.getKey());
                mm.addProperty("uuid", m.getKey()); mm.addProperty("n", Identity.rpName(srv, mu)); mm.addProperty("rank", m.getValue().getAsString());
                mm.addProperty("on", srv.getPlayerList().getPlayer(mu) != null);
                members.add(mm);
            }
            gg.add("members", members);
            gg.add("chat", g.getAsJsonArray("chat"));
            groups.add(gg);
        }
        o.add("groups", groups); o.add("invites", invites);
        JsonArray near = new JsonArray();
        for (ServerPlayer q : srv.getPlayerList().getPlayers()) {
            if (q == p || q.level() != p.level() || q.distanceTo(p) > NEAR || q.isSpectator()) continue;
            JsonObject n = new JsonObject();
            n.addProperty("uuid", q.getUUID().toString()); n.addProperty("name", Identity.rpName(srv, q.getUUID()));
            near.add(n);
        }
        o.add("near", near);
        return o;
    }

    static int rankIdx(String r) { return Math.max(0, Arrays.asList(RANKS).indexOf(r)); }

    /* ============================================================ actions */

    /** Actions de l'écran Travail (préfixes « work » et « grp »). Renvoie un message d'erreur ou null. */
    public static void onAction(ServerPlayer p, JsonObject a) {
        String op = s(a, "a"), err;
        try {
            err = switch (op) {
                case "work" -> { send(p); yield null; }
                case "grp.create" -> create(p, s(a, "name"), s(a, "sigle"), s(a, "kind"));
                case "grp.invite" -> invite(p, s(a, "id"), s(a, "target"));
                case "grp.join" -> join(p, s(a, "id"), true);
                case "grp.decline" -> join(p, s(a, "id"), false);
                case "grp.kick" -> kick(p, s(a, "id"), s(a, "target"));
                case "grp.rank" -> rank(p, s(a, "id"), s(a, "target"), s(a, "rank"));
                case "grp.leave" -> leave(p, s(a, "id"));
                case "grp.disband" -> disband(p, s(a, "id"));
                case "grp.say" -> say(p, s(a, "id"), s(a, "text"));
                default -> "Action inconnue.";
            };
        } catch (Exception ex) {
            err = "Action impossible : " + ex.getMessage();
        }
        if (err != null) p.sendSystemMessage(msg(err, ChatFormatting.RED));
        if (!op.equals("work")) PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("work-refresh", data(p).toString()));
    }

    /** Envoie le poste à l'ordinateur de bord, avec son niveau d'accès et ses étiquettes. */
    static String send(MinecraftServer srv, UUID who, Jobs.Job to, Jobs.Job from) {
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null || !svc.link().online()) return "Liaison avec l'ordinateur de bord coupée : réessayez plus tard.";
        JsonObject m = new JsonObject();
        m.addProperty("type", "job.set");
        m.addProperty("uuid", who.toString());
        m.addProperty("job", to == null ? "" : to.name());
        m.addProperty("level", to == null ? 1 : to.level());
        JsonArray add = new JsonArray(), rem = new JsonArray();
        if (to != null) to.tags().forEach(add::add);
        if (from != null) for (String t : from.tags()) if (to == null || !to.tags().contains(t)) rem.add(t);
        m.add("tags", add); m.add("untag", rem);
        m.addProperty("team", to == null ? "" : to.shift());
        m.addProperty("by", "SYSTÈME");
        svc.link().send(m);
        return null;
    }

    /* ----- groupes */

    static JsonObject group(MinecraftServer srv, String id) {
        JsonObject g = WorkData.get(srv).groups().has(id) ? WorkData.get(srv).groups().getAsJsonObject(id) : null;
        return g;
    }

    static String rankOf(JsonObject g, UUID u) {
        JsonObject m = g.getAsJsonObject("members");
        return m.has(u.toString()) ? m.get(u.toString()).getAsString() : null;
    }

    static final int[] COLORS = {0x62E6F2, 0xF5A83A, 0x43D9A8, 0xFF5266, 0xA88DFF, 0xE8D25A, 0x5A9BFF, 0xFF8AD0};

    static String create(ServerPlayer p, String name, String sigle, String kind) {
        name = name.trim(); sigle = sigle.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (name.length() < 3 || name.length() > 32) return "Nom de 3 à 32 caractères.";
        if (sigle.length() < 2 || sigle.length() > 5) return "Sigle de 2 à 5 lettres ou chiffres.";
        WorkData d = WorkData.get(p.server);
        for (Map.Entry<String, JsonElement> e : d.groups().entrySet()) {
            JsonObject g = e.getValue().getAsJsonObject();
            if (s(g, "sigle").equals(sigle)) return "Ce sigle est déjà pris.";
            if (Jobs.norm(s(g, "name")).equals(Jobs.norm(name))) return "Ce nom est déjà pris.";
        }
        String id = d.nextId("G");
        JsonObject g = new JsonObject();
        g.addProperty("name", name); g.addProperty("sigle", sigle);
        g.addProperty("kind", kind.equals("entreprise") ? "entreprise" : "groupe");
        g.addProperty("color", COLORS[Math.floorMod(sigle.hashCode(), COLORS.length)]);
        g.addProperty("created", System.currentTimeMillis()); g.addProperty("caisse", 0L);
        JsonObject m = new JsonObject(); m.addProperty(p.getUUID().toString(), "chef");
        g.add("members", m); g.add("invites", new JsonArray()); g.add("chat", new JsonArray());
        d.groups().add(id, g);
        d.setDirty();
        p.sendSystemMessage(msg((kind.equals("entreprise") ? "Entreprise" : "Groupe") + " « " + name + " » [" + sigle + "] créé(e). Vous en êtes le chef.", ChatFormatting.GREEN));
        return null;
    }

    static String invite(ServerPlayer p, String id, String target) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        String r = rankOf(g, p.getUUID());
        if (r == null || rankIdx(r) < 1) return "Seuls le chef et les adjoints invitent.";
        ServerPlayer t;
        try { t = p.server.getPlayerList().getPlayer(UUID.fromString(target)); } catch (Exception e) { t = null; }
        if (t == null || t.distanceTo(p) > NEAR * 2) return "Personne introuvable ou trop loin.";
        if (rankOf(g, t.getUUID()) != null) return "Cette personne est déjà membre.";
        JsonArray inv = g.getAsJsonArray("invites");
        for (JsonElement e : inv) if (e.getAsString().equals(t.getUUID().toString())) return "Invitation déjà envoyée.";
        inv.add(t.getUUID().toString());
        WorkData.get(p.server).setDirty();
        t.sendSystemMessage(msg("Invitation à rejoindre « " + s(g, "name") + " » [" + s(g, "sigle") + "]. Menu N › Travail › Groupes.", ChatFormatting.AQUA));
        p.sendSystemMessage(msg("Invitation envoyée.", ChatFormatting.GREEN));
        return null;
    }

    static String join(ServerPlayer p, String id, boolean yes) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        JsonArray inv = g.getAsJsonArray("invites");
        boolean found = false;
        for (int i = 0; i < inv.size(); i++) if (inv.get(i).getAsString().equals(p.getUUID().toString())) { inv.remove(i); found = true; break; }
        if (!found) return "Aucune invitation.";
        if (yes) {
            g.getAsJsonObject("members").addProperty(p.getUUID().toString(), "membre");
            post(p.server, g, null, Identity.rpName(p.server, p.getUUID()) + " rejoint le groupe.");
        }
        WorkData.get(p.server).setDirty();
        return null;
    }

    static String kick(ServerPlayer p, String id, String target) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        UUID t = UUID.fromString(target);
        String r = rankOf(g, p.getUUID()), tr = rankOf(g, t);
        if (r == null || tr == null) return "Personne introuvable dans le groupe.";
        if (rankIdx(r) <= rankIdx(tr)) return "Vous ne pouvez exclure qu'un rang inférieur au vôtre.";
        g.getAsJsonObject("members").remove(target);
        post(p.server, g, null, Identity.rpName(p.server, t) + " a été exclu(e).");
        WorkData.get(p.server).setDirty();
        return null;
    }

    static String rank(ServerPlayer p, String id, String target, String rank) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        if (!"chef".equals(rankOf(g, p.getUUID()))) return "Seul le chef change les rangs.";
        UUID t = UUID.fromString(target);
        if (rankOf(g, t) == null || t.equals(p.getUUID())) return "Personne introuvable dans le groupe.";
        if (!Arrays.asList(RANKS).contains(rank)) return "Rang inconnu.";
        if (rank.equals("chef")) g.getAsJsonObject("members").addProperty(p.getUUID().toString(), "adjoint");   // passation
        g.getAsJsonObject("members").addProperty(target, rank);
        post(p.server, g, null, Identity.rpName(p.server, t) + " devient " + rank + ".");
        WorkData.get(p.server).setDirty();
        return null;
    }

    static String leave(ServerPlayer p, String id) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        String r = rankOf(g, p.getUUID());
        if (r == null) return "Vous n'êtes pas membre.";
        JsonObject m = g.getAsJsonObject("members");
        if (m.size() == 1 && g.get("caisse").getAsLong() > 0 && ident(p) == null) return "Portez votre puce : le reste de la caisse va sur votre compte.";
        m.remove(p.getUUID().toString());
        if (m.size() == 0) { refund(p, g); WorkData.get(p.server).groups().remove(id); WorkData.get(p.server).setDirty(); return null; }
        if (r.equals("chef")) {   // le plus haut rang restant reprend le groupe
            String best = null;
            for (Map.Entry<String, JsonElement> e : m.entrySet()) if (best == null || rankIdx(e.getValue().getAsString()) > rankIdx(m.get(best).getAsString())) best = e.getKey();
            m.addProperty(best, "chef");
        }
        post(p.server, g, null, Identity.rpName(p.server, p.getUUID()) + " quitte le groupe.");
        WorkData.get(p.server).setDirty();
        return null;
    }

    /* ----- caisse (appli Banque de la puce) */

    /** Groupes dont le joueur est membre : {id, nom}. */
    public static List<String[]> groupsOf(ServerPlayer p) {
        List<String[]> l = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : WorkData.get(p.server).groups().entrySet()) if (rankOf(e.getValue().getAsJsonObject(), p.getUUID()) != null) l.add(new String[]{e.getKey(), s(e.getValue().getAsJsonObject(), "name")});
        return l;
    }

    public static String groupName(MinecraftServer srv, String id) { JsonObject g = group(srv, id); return g == null ? null : s(g, "name"); }

    public static String rankIn(ServerPlayer p, String id) { JsonObject g = group(p.server, id); return g == null ? null : rankOf(g, p.getUUID()); }

    /** Groupes du joueur avec leur caisse. */
    public static JsonArray treasuries(ServerPlayer p) {
        JsonArray out = new JsonArray();
        for (Map.Entry<String, JsonElement> e : WorkData.get(p.server).groups().entrySet()) {
            JsonObject g = e.getValue().getAsJsonObject();
            String r = rankOf(g, p.getUUID());
            if (r == null) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", e.getKey()); o.addProperty("n", s(g, "name")); o.addProperty("sigle", s(g, "sigle")); o.addProperty("color", g.get("color").getAsInt());
            o.addProperty("caisse", g.get("caisse").getAsLong()); o.addProperty("out", rankIdx(r) >= 1);
            out.add(o);
        }
        return out;
    }

    /** Dépôt (positif) ou retrait (négatif, chef et adjoints) par un membre ; null si fait. */
    public static String treasury(ServerPlayer p, String id, long amount) {
        String r = rankIn(p, id);
        if (r == null) return "Vous n'êtes pas membre de ce groupe.";
        if (amount < 0 && rankIdx(r) < 1) return "Seuls le chef et les adjoints retirent de la caisse.";
        return treasuryAdd(p.server, id, amount, (amount < 0 ? "Retrait par " : "Dépôt de ") + Identity.rpName(p.server, p.getUUID()));
    }

    public static String treasuryAdd(MinecraftServer srv, String id, long amount, String why) {
        JsonObject g = group(srv, id);
        if (g == null) return "Groupe introuvable.";
        long v = g.get("caisse").getAsLong() + amount;
        if (v < 0) return "La caisse ne contient pas assez.";
        if (v > fr.wecraft.rebirth.eco.Eco.MAX) return "Plafond de la caisse atteint.";
        g.addProperty("caisse", v);
        post(srv, g, null, why + " : " + (amount >= 0 ? "+" : "−") + fr.wecraft.rebirth.eco.Eco.fmt(Math.abs(amount)) + " (caisse " + fr.wecraft.rebirth.eco.Eco.fmt(v) + ")");
        WorkData.get(srv).setDirty();
        return null;
    }

    /** Groupe qui disparaît : ce qui reste en caisse va au compte de celui qui le ferme. */
    private static void refund(ServerPlayer p, JsonObject g) {
        long v = g.get("caisse").getAsLong();
        UUID me = ident(p);
        if (v > 0 && me != null && fr.wecraft.rebirth.eco.Eco.add(p.server, me.toString(), v, "Fermeture de la caisse " + s(g, "name"))) g.addProperty("caisse", 0L);
    }

    static String disband(ServerPlayer p, String id) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        if (!"chef".equals(rankOf(g, p.getUUID())) && !staff(p)) return "Seul le chef dissout le groupe.";
        if (g.get("caisse").getAsLong() > 0 && ident(p) == null) return "Portez votre puce : le reste de la caisse va sur votre compte.";
        refund(p, g);
        post(p.server, g, null, "Le groupe est dissous.");
        WorkData.get(p.server).groups().remove(id);
        WorkData.get(p.server).setDirty();
        return null;
    }

    public static String say(ServerPlayer p, String id, String text) {
        JsonObject g = group(p.server, id);
        if (g == null) return "Groupe introuvable.";
        if (rankOf(g, p.getUUID()) == null) return "Vous n'êtes pas membre.";
        text = text.trim();
        if (text.isEmpty()) return null;
        if (text.length() > 200) text = text.substring(0, 200);
        post(p.server, g, p, Identity.rpName(p.server, p.getUUID()), text);
        WorkData.get(p.server).setDirty();
        return null;
    }

    /** Message dans la discussion du groupe (from null : message système), envoyé aux membres connectés. */
    static void post(MinecraftServer srv, JsonObject g, String from, String text) { post(srv, g, null, from, text); }

    static void post(MinecraftServer srv, JsonObject g, ServerPlayer who, String from, String text) {
        for (Map.Entry<String, JsonElement> e : WorkData.get(srv).groups().entrySet()) if (e.getValue() == g) { fr.wecraft.rebirth.chip.ChipApps.workLine(srv, e.getKey(), who, from, text); break; }
        JsonArray chat = g.getAsJsonArray("chat");
        JsonObject m = new JsonObject();
        m.addProperty("n", from == null ? "" : from); m.addProperty("x", text); m.addProperty("t", System.currentTimeMillis());
        chat.add(m);
        while (chat.size() > GROUP_CHAT) chat.remove(0);
        int col = g.get("color").getAsInt();
        MutableComponent line = Component.literal("[" + s(g, "sigle") + "] ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(col)).withBold(true))
                .append(Component.literal(from == null ? text : from + " : " + text).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(from == null ? 0x9AA8B6 : 0xE8EEF2)).withBold(false)));
        for (String u : g.getAsJsonObject("members").keySet()) {
            ServerPlayer q = srv.getPlayerList().getPlayer(UUID.fromString(u));
            if (q == null) continue;
            if (who == null) q.sendSystemMessage(line); else fr.wecraft.rebirth.comms.Comms.envoyer(who, q, line);
        }
    }

    /* ============================================================ commandes */

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent e) { Jobs.onServerStarting(e.getServer()); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("travail").executes(c -> { send(c.getSource().getPlayerOrException()); return 1; }));
        e.getDispatcher().register(Commands.literal("groupe")
                .then(Commands.argument("sigle", StringArgumentType.word()).then(Commands.argument("message", StringArgumentType.greedyString()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String sig = StringArgumentType.getString(c, "sigle").toUpperCase(Locale.ROOT);
                    for (Map.Entry<String, JsonElement> g : WorkData.get(p.server).groups().entrySet())
                        if (s(g.getValue().getAsJsonObject(), "sigle").equals(sig)) {
                            String err = say(p, g.getKey(), StringArgumentType.getString(c, "message"));
                            if (err != null) { c.getSource().sendFailure(msg(err, ChatFormatting.RED)); return 0; }
                            return 1;
                        }
                    c.getSource().sendFailure(msg("Aucun groupe « " + sig + " ».", ChatFormatting.RED));
                    return 0;
                }))));
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("metiers").then(Commands.literal("recharger").executes(c -> {
                    String r = Jobs.load();
                    c.getSource().sendSuccess(() -> msg(r, ChatFormatting.GREEN), true);
                    return 1;
                })).then(Commands.literal("attribuer").then(Commands.argument("pseudo", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b))
                        .then(Commands.argument("metier", StringArgumentType.greedyString()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Jobs.all().stream().map(Jobs.Job::name), b))
                                .executes(c -> attribuer(c.getSource(), StringArgumentType.getString(c, "pseudo"), StringArgumentType.getString(c, "metier"))))))
                .then(Commands.literal("retirer").then(Commands.argument("pseudo", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b))
                        .executes(c -> attribuer(c.getSource(), StringArgumentType.getString(c, "pseudo"), "")))))
                .then(Commands.literal("groupe").then(Commands.literal("caisse").then(Commands.argument("sigle", StringArgumentType.word())
                        .then(Commands.argument("montant", IntegerArgumentType.integer()).executes(c -> {
                            String sig = StringArgumentType.getString(c, "sigle").toUpperCase(Locale.ROOT);
                            int amount = IntegerArgumentType.getInteger(c, "montant");
                            MinecraftServer srv = c.getSource().getServer();
                            for (Map.Entry<String, JsonElement> g : WorkData.get(srv).groups().entrySet()) {
                                JsonObject gg = g.getValue().getAsJsonObject();
                                if (!s(gg, "sigle").equals(sig)) continue;
                                long v = gg.get("caisse").getAsLong() + amount;
                                gg.addProperty("caisse", v);
                                post(srv, gg, null, "Caisse : " + (amount >= 0 ? "+" : "") + amount + " (solde " + v + ").");
                                WorkData.get(srv).setDirty();
                                c.getSource().sendSuccess(() -> msg("Caisse de " + sig + " : " + v, ChatFormatting.GREEN), true);
                                return 1;
                            }
                            c.getSource().sendFailure(msg("Aucun groupe « " + sig + " ».", ChatFormatting.RED));
                            return 0;
                        }))))));
    }

    private static int attribuer(net.minecraft.commands.CommandSourceStack c, String pseudo, String metier) {
        Jobs.Job j = Jobs.byName(metier); if (j == null && !metier.isEmpty()) { c.sendFailure(msg("Métier inconnu : « " + metier + " ». La liste est dans config/rebirth/metiers.json.", ChatFormatting.RED)); return 0; }
        try { Jobs.assign(pseudo, j == null ? "" : j.name()); } catch (Exception e) { c.sendFailure(msg("attributions.json ne s'écrit pas : " + e.getMessage(), ChatFormatting.RED)); return 0; }
        ServerPlayer p = c.getServer().getPlayerList().getPlayerByName(pseudo);
        if (j == null && p != null && person(p.getUUID()) != null) send(c.getServer(), p.getUUID(), null, Jobs.byName(jobOf(p.getUUID())));
        c.sendSuccess(() -> msg(pseudo + (j == null ? " n'a plus de métier attribué." : " : " + j.name() + "."), ChatFormatting.GREEN), true); return 1;
    }
}
