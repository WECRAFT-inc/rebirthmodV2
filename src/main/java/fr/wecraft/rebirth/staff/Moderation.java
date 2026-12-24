package fr.wecraft.rebirth.staff;

import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.brigadier.arguments.StringArgumentType;

import fr.wecraft.rebirth.chip.ChipApps;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.chip.SocialData;
import fr.wecraft.rebirth.identity.IdPayloads;
import fr.wecraft.rebirth.identity.Identity;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Modération : lecture des conversations de la puce (privées et de groupe), suppression, export, mots surveillés qui
 * préviennent le staff sans bloquer le message, et gestion des grades. Écran : F9 › Modération, ou /moderation.
 */
public final class Moderation {
    private Moderation() {}

    private static final int FLAGS = 300, PAGE = 120;
    /** Dernier signalement par joueur et mot : un même mot répété ne sonne pas à chaque phrase. */
    private static final Map<String, Long> LAST = new HashMap<>();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private static Component msg(String s, ChatFormatting c) { return Component.literal(s).withStyle(c); }

    /* ============================================================ mots surveillés */

    /** Texte ramené à des mots simples : sans accents, lettres doublées réduites à une, chiffres-lettres lus comme des lettres. */
    static String plain(String s, boolean leet) {
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        if (leet) s = s.replace('0', 'o').replace('1', 'i').replace('3', 'e').replace('4', 'a').replace('5', 's').replace('@', 'a').replace('$', 's');
        return " " + s.replaceAll("[^a-z0-9]+", " ").replaceAll("([a-z])\\1+", "$1").trim() + " ";
    }

    /** Premier mot surveillé trouvé : {catégorie, mot}, ou null. */
    static String[] find(JsonObject words, String text) {
        String a = plain(text, false), b = plain(text, true);
        for (String cat : Staff.CATS) for (JsonElement e : ChipData.arr(words, cat)) {
            String w = plain(e.getAsString(), false).trim();
            if (w.isEmpty()) continue;
            for (String end : new String[]{" ", "s ", "e ", "es ", "x "}) if (a.contains(" " + w + end) || b.contains(" " + w + end)) return new String[]{cat, e.getAsString()};
        }
        return null;
    }

    /**
     * Passe un texte écrit par un joueur au filtre. Rien n'est bloqué : le staff reçoit une notification et le
     * signalement reste dans le panneau. {@code conv} et {@code msg} permettent de retrouver le message.
     */
    public static void check(ServerPlayer p, String where, String conv, String msg, String text) {
        if (text == null || text.isBlank()) return;
        Staff d = Staff.get(p.server);
        String[] hit = find(d.words(), text);
        if (hit == null) return;
        long now = System.currentTimeMillis();
        JsonObject f = new JsonObject();
        int id = d.root.get("next").getAsInt();
        d.root.addProperty("next", id + 1);
        f.addProperty("id", id); f.addProperty("t", now); f.addProperty("cat", hit[0]); f.addProperty("w", hit[1]); f.addProperty("src", where);
        f.addProperty("u", p.getUUID().toString()); f.addProperty("mc", p.getGameProfile().getName()); f.addProperty("n", Identity.shipName(p));
        f.addProperty("x", text.length() > 240 ? text.substring(0, 240) : text); f.addProperty("k", conv); f.addProperty("i", msg); f.addProperty("done", "");
        d.flags().add(f);
        while (d.flags().size() > FLAGS) d.flags().remove(0);
        d.setDirty();
        Long l = LAST.put(p.getUUID() + hit[1], now);
        if (l != null && now - l < 60_000) return;
        for (ServerPlayer s : Staff.online(p.server, "messages")) {
            if (s == p) continue;
            MutableComponent m = Component.literal("[Modération] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(msg(p.getGameProfile().getName() + " (" + Identity.shipName(p) + ") · " + where + " · « " + hit[1] + " » ", ChatFormatting.WHITE))
                    .append(Component.literal("[Voir]").withStyle(st -> st.withColor(ChatFormatting.GREEN).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/moderation"))));
            s.sendSystemMessage(m);
            s.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 0.6f, 1.5f);
        }
    }

    static int open(Staff d) { int n = 0; for (JsonElement e : d.flags()) if (str(e.getAsJsonObject(), "done").isEmpty()) n++; return n; }
    public static int open(MinecraftServer s) { return open(Staff.get(s)); }

    /* ============================================================ données du panneau */

    private static String who(MinecraftServer s, String id) {
        try {
            UUID u = UUID.fromString(id);
            String rp = Identity.rpName(s, u), mc = s.getProfileCache() == null ? "" : s.getProfileCache().get(u).map(g -> g.getName()).orElse("");
            return rp.equals("Inconnu") && !mc.isEmpty() ? mc : rp;
        } catch (Exception e) { return "Inconnu"; }
    }

    private static String mc(MinecraftServer s, String id) {
        try { return s.getProfileCache().get(UUID.fromString(id)).map(g -> g.getName()).orElse(""); } catch (Exception e) { return ""; }
    }

    static String title(MinecraftServer s, SocialData d, String k) {
        if (k.startsWith("#")) { String n = ChipApps.groupName(s, d, k); return n == null ? "Groupe dissous" : n; }
        String[] p = k.split("\\|");
        return p.length == 2 ? who(s, p[0]) + " et " + who(s, p[1]) : k;
    }

    static JsonObject data(ServerPlayer p, String view, String k, int n, String q) {
        MinecraftServer s = p.server;
        Staff d = Staff.get(s);
        JsonObject o = new JsonObject();
        o.addProperty("view", view); o.add("perms", Staff.perms(p)); o.addProperty("open", open(d));
        if (view.equals("flags")) {
            JsonArray a = new JsonArray();
            for (int i = d.flags().size() - 1; i >= 0 && a.size() < 100; i--) a.add(d.flags().get(i));
            o.add("flags", a);
        }
        if (view.equals("words")) o.add("words", d.words());
        if (view.equals("staff")) {
            o.add("grades", d.grades()); o.add("members", d.members());
            JsonArray on = new JsonArray();
            for (ServerPlayer x : s.getPlayerList().getPlayers()) { JsonObject j = new JsonObject(); j.addProperty("u", x.getUUID().toString()); j.addProperty("n", x.getGameProfile().getName()); j.addProperty("op", x.hasPermissions(2)); on.add(j); }
            o.add("online", on);
        }
        if (view.equals("convs") && Staff.can(p, "messages")) {
            SocialData sd = SocialData.get(s);
            String f = plain(q, false).trim();
            List<JsonObject> l = new ArrayList<>();
            for (String key : sd.conv().keySet()) {
                JsonArray m = sd.conv().getAsJsonArray(key);
                if (m.isEmpty()) continue;
                JsonObject last = m.get(m.size() - 1).getAsJsonObject(), x = new JsonObject();
                x.addProperty("k", key); x.addProperty("n", title(s, sd, key)); x.addProperty("c", m.size()); x.addProperty("t", last.get("t").getAsLong());
                x.addProperty("g", key.startsWith("#")); x.addProperty("x", str(last, "x").isEmpty() ? "Photo" : str(last, "x"));
                if (!f.isEmpty() && !plain(str(x, "n") + " " + (key.startsWith("#") ? "" : mc(s, key.split("\\|")[0]) + " " + mc(s, key.split("\\|")[1])), false).contains(f)) continue;
                l.add(x);
            }
            l.sort((a, b) -> Long.compare(b.get("t").getAsLong(), a.get("t").getAsLong()));
            JsonArray a = new JsonArray();
            for (int i = 0; i < Math.min(200, l.size()); i++) a.add(l.get(i));
            o.add("convs", a);
            if (!k.isEmpty() && sd.conv().has(k)) {
                JsonArray m = sd.conv().getAsJsonArray(k), out = new JsonArray();
                for (int i = Math.max(0, m.size() - Math.max(PAGE, Math.min(600, n))); i < m.size(); i++) {
                    JsonObject x = m.get(i).getAsJsonObject().deepCopy();
                    if (!str(x, "f").isEmpty()) x.addProperty("n", who(s, str(x, "f")));
                    x.addProperty("i", ref(x));
                    out.add(x);
                }
                o.addProperty("k", k); o.addProperty("kn", title(s, sd, k)); o.addProperty("total", m.size()); o.add("conv", out);
            }
        }
        return o;
    }

    /** Repère d'un message : son numéro, ou pour les plus anciens (sans numéro) l'instant et l'auteur. */
    static String ref(JsonObject m) { return m.has("i") ? str(m, "i") : m.get("t").getAsLong() + ":" + str(m, "f"); }

    /* ============================================================ actions */

    public static void onAction(ServerPlayer p, JsonObject a) {
        String op = str(a, "a"), err = null;
        if (!Staff.is(p)) return;
        MinecraftServer s = p.server;
        Staff d = Staff.get(s);
        SocialData sd = SocialData.get(s);
        boolean mod = Staff.can(p, "messages"), filter = Staff.can(p, "filtre"), chief = Staff.can(p, "staff");
        switch (op) {
            case "mod.open" -> {}
            case "mod.del" -> {
                if (!mod) return;
                if (str(a, "k").equals("feed")) ChipApps.deletePost(s, str(a, "i"));
                else {
                    JsonArray m = ChipData.arr(sd.conv(), str(a, "k"));
                    for (int i = 0; i < m.size(); i++) if (ref(m.get(i).getAsJsonObject()).equals(str(a, "i"))) { sd.dropPhoto(str(m.get(i).getAsJsonObject(), "p")); m.remove(i); break; }
                }
                sd.setDirty();
                log(p, "message supprimé (" + (str(a, "k").equals("feed") ? "Fil" : title(s, sd, str(a, "k"))) + ")");
            }
            case "mod.delconv" -> {
                if (!mod) return;
                String t = title(s, sd, str(a, "k"));
                for (JsonElement e : ChipData.arr(sd.conv(), str(a, "k"))) sd.dropPhoto(str(e.getAsJsonObject(), "p"));
                sd.conv().remove(str(a, "k"));
                if (str(a, "k").startsWith("#G")) sd.groups().remove(str(a, "k"));
                sd.setDirty();
                log(p, "conversation supprimée (" + t + ")");
            }
            case "mod.export" -> {
                if (!mod) return;
                JsonObject o = new JsonObject();
                o.addProperty("name", title(s, sd, str(a, "k"))); o.addProperty("text", export(s, sd, str(a, "k"), a.has("n") ? a.get("n").getAsInt() : 200));
                PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("mod-export", o.toString()));
                log(p, "conversation exportée (" + str(o, "name") + ")");
                return;
            }
            case "mod.flag" -> {
                if (!mod) return;
                for (JsonElement e : d.flags()) if (e.getAsJsonObject().get("id").getAsInt() == a.get("id").getAsInt()) e.getAsJsonObject().addProperty("done", ChipData.bool(a, "done") ? p.getGameProfile().getName() : "");
                d.setDirty();
            }
            case "mod.word" -> {
                if (!filter) return;
                String cat = str(a, "cat"), w = str(a, "w").trim();
                JsonArray l = ChipData.arr(d.words(), cat);
                if (!d.words().has(cat) || plain(w, false).isBlank() || w.length() > 40) err = "Mot illisible.";
                else if (ChipData.bool(a, "del")) l.remove(new JsonPrimitive(w));
                else if (l.size() >= 200) err = "Liste pleine.";
                else if (!l.contains(new JsonPrimitive(w))) l.add(w);
                d.setDirty();
            }
            case "mod.member" -> {
                if (!chief) return;
                String u = str(a, "u"), n = str(a, "n").trim();
                try {
                    UUID id = u.isEmpty() ? s.getProfileCache().get(n).map(g -> g.getId()).orElse(null) : UUID.fromString(u);
                    if (id == null) err = "Joueur inconnu : " + n + ".";
                    else if (id.equals(p.getUUID()) && !p.hasPermissions(2)) err = "Vous ne pouvez pas changer votre propre grade.";
                    else {
                        String name = s.getProfileCache().get(id).map(g -> g.getName()).orElse(n);
                        err = d.set(id, name, str(a, "g"));
                        if (err == null) log(p, name + (str(a, "g").isEmpty() ? " retiré du staff" : " : grade " + str(d.grade(str(a, "g")), "n")));
                    }
                } catch (IllegalArgumentException e) { err = "Joueur inconnu."; }
            }
            case "mod.grade" -> {
                if (!chief) return;
                String n = str(a, "n").trim();
                JsonObject g = d.grade(str(a, "id"));
                if (ChipData.bool(a, "del")) {
                    if (g == null) return;
                    for (String m : d.members().keySet()) if (str(d.members().getAsJsonObject(m), "g").equals(str(a, "id"))) err = "Des membres ont encore ce grade.";
                    if (err == null) d.grades().remove(g);
                } else if (n.length() < 2 || n.length() > 24) err = "Nom de grade de 2 à 24 caractères.";
                else {
                    if (g == null) {
                        if (d.grades().size() >= 12) { err = "Douze grades au plus."; break; }
                        g = new JsonObject(); g.addProperty("id", "g" + d.root.get("next").getAsInt()); d.root.addProperty("next", d.root.get("next").getAsInt() + 1);
                        d.grades().add(g);
                    }
                    JsonArray perms = new JsonArray();
                    for (String[] k : Staff.PERMS) if (ChipData.arr(a, "p").contains(new JsonPrimitive(k[0])) && Staff.can(p, k[0])) perms.add(k[0]);
                    g.addProperty("n", n); g.addProperty("c", a.has("c") ? a.get("c").getAsInt() & 0xFFFFFF : 0x3E8EF0); g.add("p", perms);
                }
                d.setDirty();
            }
            default -> { return; }
        }
        if (err != null) p.sendSystemMessage(msg(err, ChatFormatting.RED));
        String js = data(p, str(a, "view").isEmpty() ? "flags" : str(a, "view"), str(a, "ck").isEmpty() ? str(a, "k") : str(a, "ck"), a.has("cn") ? a.get("cn").getAsInt() : PAGE, str(a, "q")).toString();
        PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("mod", js));
    }

    private static void log(ServerPlayer p, String what) { fr.wecraft.rebirth.RebirthMod.LOGGER.info("[modération] {} : {}", p.getGameProfile().getName(), what); }

    /** Conversation en texte : les {@code n} derniers messages, nom à bord et pseudo Minecraft. */
    static String export(MinecraftServer s, SocialData sd, String k, int n) {
        JsonArray m = ChipData.arr(sd.conv(), k);
        n = Math.max(1, Math.min(1000, n));
        StringBuilder b = new StringBuilder("Conversation : ").append(title(s, sd, k)).append('\n');
        int from = Math.max(0, m.size() - n);
        b.append("Messages ").append(from + 1).append(" à ").append(m.size()).append(" sur ").append(m.size()).append(", exportés le ").append(STAMP.format(Instant.now().atZone(ZoneId.systemDefault()))).append("\n\n");
        for (int i = from; i < m.size(); i++) {
            JsonObject x = m.get(i).getAsJsonObject();
            String f = str(x, "f"), mc = f.isEmpty() ? "" : mc(s, f);
            b.append('[').append(STAMP.format(Instant.ofEpochMilli(x.get("t").getAsLong()).atZone(ZoneId.systemDefault()))).append("] ")
                    .append(f.isEmpty() ? "*" : who(s, f) + (mc.isEmpty() ? "" : " (" + mc + ")") + " :").append(' ').append(x.has("p") ? "[photo] " : "").append(str(x, "x")).append('\n');
        }
        return b.toString();
    }

    /* ============================================================ commandes et chat */

    public static void init() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> {
            // racine à part : « /rebirth » est réservé aux opérateurs, un modérateur ne l'est pas forcément
            e.getDispatcher().register(Commands.literal("moderation").requires(c -> c.getEntity() instanceof ServerPlayer q && Staff.is(q)).executes(c -> {
                    ServerPlayer q = c.getSource().getPlayerOrException();
                    PacketDistributor.sendToPlayer(q, new IdPayloads.Panel("mod-show", data(q, "flags", "", PAGE, "").toString()));
                    return 1;
                }).then(Commands.literal("ticket").then(Commands.argument("id", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1)).executes(c -> {
                    ServerPlayer q = c.getSource().getPlayerOrException();
                    if (!Staff.can(q, "tickets")) return 0;
                    String err = Identity.ticketAct(q, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "id"), "claim");
                    if (err != null) c.getSource().sendFailure(msg(err, ChatFormatting.RED));
                    return err == null ? 1 : 0;
                }))));
            e.getDispatcher().register(Commands.literal("rebirth").then(Commands.literal("staff").requires(c -> c.hasPermission(2) || c.getEntity() instanceof ServerPlayer q && Staff.can(q, "staff"))
                        .then(Commands.literal("ajouter").then(Commands.argument("joueur", GameProfileArgument.gameProfile()).then(Commands.argument("grade", StringArgumentType.greedyString())
                                .suggests((c, b) -> { for (JsonElement g : Staff.get(c.getSource().getServer()).grades()) b.suggest(str(g.getAsJsonObject(), "n")); return b.buildFuture(); })
                                .executes(c -> {
                                    Staff d = Staff.get(c.getSource().getServer());
                                    String want = plain(StringArgumentType.getString(c, "grade"), false), id = "?";
                                    for (JsonElement g : d.grades()) if (plain(str(g.getAsJsonObject(), "n"), false).equals(want)) id = str(g.getAsJsonObject(), "id");
                                    int k = 0;
                                    for (var g : GameProfileArgument.getGameProfiles(c, "joueur")) {
                                        String err = d.set(g.getId(), g.getName(), id);
                                        if (err != null) { c.getSource().sendFailure(msg(err, ChatFormatting.RED)); return 0; }
                                        c.getSource().sendSuccess(() -> msg(g.getName() + " rejoint le staff.", ChatFormatting.GREEN), true);
                                        k++;
                                    }
                                    return k;
                                }))))
                        .then(Commands.literal("retirer").then(Commands.argument("joueur", GameProfileArgument.gameProfile()).executes(c -> {
                            for (var g : GameProfileArgument.getGameProfiles(c, "joueur")) {
                                String err = Staff.get(c.getSource().getServer()).set(g.getId(), g.getName(), "");
                                if (err != null) { c.getSource().sendFailure(msg(err, ChatFormatting.RED)); return 0; }
                                c.getSource().sendSuccess(() -> msg(g.getName() + " quitte le staff.", ChatFormatting.GREEN), true);
                            }
                            return 1;
                        })))
                        .then(Commands.literal("liste").executes(c -> {
                            Staff d = Staff.get(c.getSource().getServer());
                            StringBuilder b = new StringBuilder(d.members().size() == 0 ? "Aucun membre du staff inscrit (les opérateurs ont tous les droits)." : "Staff :");
                            for (String u : d.members().keySet()) { JsonObject m = d.members().getAsJsonObject(u); b.append("\n· ").append(str(m, "n")).append(" : ").append(str(d.grade(str(m, "g")), "n")); }
                            c.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
                            return 1;
                        }))));
        });
    }

    /** Auto-test : détection des mots (accents, répétitions, chiffres), sans faux positif dans un mot plus long. */
    public static String selfTest() {
        JsonObject w = Staff.fresh().getAsJsonObject("words");
        for (String t : new String[]{"Espèce de CONNARD !", "c'est du hrp ça", "un staffff svp", "enculés", "conn4rd"}) if (find(w, t) == null) return "non détecté : " + t;
        for (String t : new String[]{"Rendez-vous au laboratoire", "la dispute est réglée", "un bagage"}) if (find(w, t) != null) return "faux positif : " + t;
        return null;
    }
}
