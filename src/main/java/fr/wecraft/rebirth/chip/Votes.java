package fr.wecraft.rebirth.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import fr.wecraft.rebirth.identity.ChatTags;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.identity.ShipAi;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.staff.Staff;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Votes et sondages de bord. Un scrutin est ouvert par quelqu'un d'assez accrédité (droit « vote.create » de la console),
 * s'adresse à tout l'équipage, à un niveau minimum ou à un service, et se compte par puce : une identité, une voix.
 * Les inscrits sont les personnes concernées vues à bord pendant le vote ; la participation et le quorum se calculent sur elles.
 *
 * <p>Scrutin : {id, by, n, job, q, d, k (pc | on | libre), o:[choix], max, secret, live, aud, av, quorum, t, end (0 : sans limite),
 * el:{identité:1}, v:{identité:[choix]}, w:{identité:nom}} ; clos : + closed, res:[voix], nv (votants), ne (inscrits), verdict, win, ok.</p>
 */
public final class Votes {
    private Votes() {}

    static final int KEPT = 60, OPTIONS = 6, OPEN_EACH = 5;

    /* ============================================================ droits et inscrits */

    static JsonArray all(SocialData d) {
        if (!d.root.has("votes")) d.root.add("votes", new JsonArray());
        return d.root.getAsJsonArray("votes");
    }

    static boolean canCreate(ServerPlayer p, String id) { return p.hasPermissions(2) || ShipAi.is(p) || ChipData.bool(ChipData.person(id), "vote"); }

    static int level(ServerPlayer p, String id) {
        if (ShipAi.is(p)) return 99;
        JsonObject me = ChipData.person(id);
        return me != null && me.has("level") ? me.get("level").getAsInt() : 0;
    }

    private static int dept(String id) { return ChatTags.dept(ChipData.str(ChipData.person(id), "job", "")); }

    static boolean concerns(JsonObject v, int level, int dept) {
        return switch (str(v, "aud")) { case "lvl" -> level >= num(v, "av"); case "dept" -> dept == num(v, "av"); default -> true; };
    }
    private static boolean concerns(JsonObject v, ServerPlayer p, String id) { return concerns(v, level(p, id), dept(id)); }

    static String audience(JsonObject v) {
        return switch (str(v, "aud")) { case "lvl" -> "Niveau " + num(v, "av") + " et plus"; case "dept" -> ChatTags.DEPTS[Math.max(0, Math.min(ChatTags.DEPTS.length - 1, num(v, "av")))]; default -> "Tout l'équipage"; };
    }

    private static boolean closed(JsonObject v) { return v.has("closed"); }

    /* ============================================================ dépouillement */

    static int[] count(JsonObject v) {
        int[] c = new int[v.getAsJsonArray("o").size()];
        for (var e : v.getAsJsonObject("v").entrySet()) for (JsonElement i : e.getValue().getAsJsonArray()) if (i.getAsInt() >= 0 && i.getAsInt() < c.length) c[i.getAsInt()]++;
        return c;
    }

    /** Clôt le scrutin et proclame le résultat : verdict, choix gagnant (-1 : aucun), ok (1 favorable, 0 défavorable, 2 sans objet). */
    static void settle(JsonObject v, long now) {
        int[] c = count(v);
        int nv = v.getAsJsonObject("v").size(), ne = Math.max(nv, v.getAsJsonObject("el").size()), quorum = num(v, "quorum"), best = 0, win = -1, ties = 0;
        for (int n : c) best = Math.max(best, n);
        for (int i = 0; i < c.length; i++) if (c[i] == best && best > 0) { ties++; win = i; }
        String verdict; int ok = 2;
        if (nv == 0) { verdict = "Aucun vote"; win = -1; }
        else if (quorum > 0 && nv * 100 < quorum * ne) { verdict = "Quorum non atteint"; win = -1; ok = 0; }
        else if (str(v, "k").equals("pc")) {        // l'abstention compte dans la participation, pas dans la décision
            win = c[0] > c[1] ? 0 : c[1] > c[0] ? 1 : -1; ok = win == 0 ? 1 : 0;
            verdict = win == 0 ? "Adopté" : win == 1 ? "Rejeté" : "Égalité, non adopté";
        }
        else if (ties > 1) { verdict = "Égalité"; win = -1; }
        else verdict = v.getAsJsonArray("o").get(win).getAsString();
        JsonArray r = new JsonArray();
        for (int n : c) r.add(n);
        v.add("res", r); v.addProperty("nv", nv); v.addProperty("ne", ne); v.addProperty("verdict", verdict); v.addProperty("win", win); v.addProperty("ok", ok); v.addProperty("closed", now);
        if (ChipData.bool(v, "secret")) {           // l'urne est vidée : plus personne ne peut retrouver un bulletin
            for (var e : v.getAsJsonObject("v").entrySet()) e.setValue(new JsonArray());
            v.add("w", new JsonObject());
        }
    }

    static String summary(JsonObject v) {
        JsonArray o = v.getAsJsonArray("o"), r = v.getAsJsonArray("res");
        List<String> l = new ArrayList<>();
        for (int i = 0; i < o.size(); i++) l.add(o.get(i).getAsString() + " " + r.get(i).getAsInt());
        return str(v, "verdict") + " (" + String.join(", ", l) + " · " + num(v, "nv") + " votant" + (num(v, "nv") > 1 ? "s" : "") + " sur " + num(v, "ne") + ")";
    }

    private static void close(MinecraftServer s, SocialData d, JsonObject v) {
        settle(v, System.currentTimeMillis());
        d.setDirty();
        log("Vote clos : « " + str(v, "q") + " » · " + summary(v) + ".");
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            String id = ChipService.pid(p);
            if (id == null || !concerns(v, p, id) && !str(v, "by").equals(id)) continue;
            p.sendSystemMessage(Component.literal("Vote clos · " + str(v, "q") + "\n").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(summary(v)).withStyle(num(v, "ok") == 1 ? ChatFormatting.GREEN : num(v, "ok") == 0 ? ChatFormatting.RED : ChatFormatting.AQUA)));
            if (!ChipApps.dnd(p)) p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6f, 1.2f);
        }
    }

    private static void log(String text) {
        MeridianService svc = MeridianService.get();
        if (svc != null && svc.link() != null && svc.link().online()) svc.link().event("VOTES", text, "info");
    }

    /* ============================================================ chaque seconde */

    static void tick(MinecraftServer s) {
        SocialData d = SocialData.get(s);
        long now = System.currentTimeMillis();
        for (JsonElement e : all(d)) {
            JsonObject v = e.getAsJsonObject();
            if (closed(v)) continue;
            long end = v.get("end").getAsLong();
            if (end > 0 && now >= end) { close(s, d, v); continue; }
            boolean last = end > 0 && end - now < 60_000 && end - v.get("t").getAsLong() >= 240_000 && !v.has("warned");
            JsonObject el = v.getAsJsonObject("el");
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                String id = ChipService.pid(p);
                if (id == null || p.isSpectator() || !concerns(v, p, id)) continue;
                if (!el.has(id)) {                  // découvre le scrutin : inscrit, et prévenu
                    el.addProperty(id, 1);
                    d.setDirty();
                    if (!str(v, "by").equals(id)) ring(p, (str(v, "k").equals("pc") ? "Nouveau vote : " : "Nouveau sondage : ") + str(v, "q") + " (puce, appli Votes)");
                } else if (last && !v.getAsJsonObject("v").has(id)) ring(p, "Dernière minute pour voter : " + str(v, "q"));
            }
            if (last) { v.addProperty("warned", true); d.setDirty(); }
        }
    }

    private static void ring(ServerPlayer p, String text) {
        if (ChipApps.dnd(p)) return;
        p.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.AQUA), true);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6f, 1.5f);
    }

    /** Scrutins ouverts où cette personne n'a pas encore voté (pastille de l'accueil). */
    static int waiting(ServerPlayer p, String id) {
        int n = 0;
        for (JsonElement e : all(SocialData.get(p.server))) { JsonObject v = e.getAsJsonObject(); if (!closed(v) && !v.getAsJsonObject("v").has(id) && concerns(v, p, id)) n++; }
        return n;
    }

    /* ============================================================ ce que voit un joueur */

    static JsonObject view(ServerPlayer p, String id) {
        JsonObject o = new JsonObject();
        JsonArray out = new JsonArray();
        boolean mod = Staff.can(p, "messages");
        int level = level(p, id), dept = dept(id);
        JsonArray l = all(SocialData.get(p.server));
        for (int i = l.size() - 1; i >= 0; i--) {
            JsonObject v = l.get(i).getAsJsonObject();
            boolean own = str(v, "by").equals(id), in = concerns(v, level, dept);
            if (in || own || mod) out.add(view(v, id, own || mod, in));
        }
        o.add("list", out);
        o.addProperty("can", canCreate(p, id));
        o.addProperty("min", ChipData.get().has("voteLevel") ? ChipData.get().get("voteLevel").getAsInt() : 4);
        o.addProperty("dept", dept);
        o.addProperty("deptN", ChatTags.DEPTS[Math.max(0, dept)]);
        return o;
    }

    static JsonObject view(JsonObject v, String id, boolean own, boolean in) {
        JsonObject x = new JsonObject();
        boolean done = closed(v), shown = done || ChipData.bool(v, "live");
        for (String k : new String[]{"id", "n", "job", "q", "d", "k", "o", "max", "secret", "live", "quorum", "t", "end", "closed", "verdict", "win", "ok"}) if (v.has(k)) x.add(k, v.get(k));
        x.addProperty("aud", audience(v));
        x.addProperty("own", own); x.addProperty("in", in);
        JsonObject b = v.getAsJsonObject("v");
        if (b.has(id)) { x.add("mine", b.get(id)); x.addProperty("voted", true); }
        x.addProperty("nv", done ? num(v, "nv") : b.size());
        x.addProperty("ne", done ? num(v, "ne") : Math.max(b.size(), v.getAsJsonObject("el").size()));
        if (!shown) return x;
        if (done) x.add("res", v.get("res"));
        else { JsonArray r = new JsonArray(); for (int n : count(v)) r.add(n); x.add("res", r); }
        if (!ChipData.bool(v, "secret")) {
            JsonArray who = new JsonArray();
            for (int i = 0; i < v.getAsJsonArray("o").size(); i++) {
                List<String> names = new ArrayList<>();
                for (var e : b.entrySet()) if (e.getValue().getAsJsonArray().contains(new JsonPrimitive(i))) names.add(ChipData.str(v.getAsJsonObject("w"), e.getKey(), "?"));
                int more = names.size() - 30;
                who.add(more > 0 ? String.join(", ", names.subList(0, 30)) + " et " + more + " autres" : String.join(", ", names));
            }
            x.add("who", who);
        }
        return x;
    }

    /* ============================================================ actions */

    static String onAction(ServerPlayer p, String id, String op, JsonObject a) {
        SocialData d = SocialData.get(p.server);
        if (op.equals("vote.new")) {
            if (!canCreate(p, id)) return "Votre niveau d'accréditation ne permet pas d'ouvrir un vote.";
            int mine = 0;
            for (JsonElement e : all(d)) if (!closed(e.getAsJsonObject()) && str(e.getAsJsonObject(), "by").equals(id)) mine++;
            if (mine >= OPEN_EACH) return "Vous avez déjà " + OPEN_EACH + " votes ouverts.";
            JsonObject v = new JsonObject();
            String err = fill(v, a, dept(id));
            if (err != null) return err;
            v.addProperty("id", d.nextId("V")); v.addProperty("by", id); v.addProperty("n", Identity.shipName(p)); v.addProperty("job", ChipData.str(ChipData.person(id), "job", ""));
            JsonArray l = all(d);
            l.add(v);
            for (int i = 0; l.size() > KEPT && i < l.size(); ) if (closed(l.get(i).getAsJsonObject())) l.remove(i); else i++;
            d.setDirty();
            fr.wecraft.rebirth.staff.Moderation.check(p, "vote", "votes", str(v, "id"), str(v, "q") + " · " + str(v, "d") + " · " + v.get("o"));
            log((str(v, "k").equals("pc") ? "Vote ouvert" : "Sondage ouvert") + " par " + str(v, "n") + " : « " + str(v, "q") + " » · " + audience(v).toLowerCase(java.util.Locale.ROOT) + ".");
            tick(p.server);
            return null;
        }
        JsonObject v = null;
        for (JsonElement e : all(d)) if (str(e.getAsJsonObject(), "id").equals(str(a, "id"))) v = e.getAsJsonObject();
        if (v == null) return "Ce vote n'existe plus.";
        boolean own = str(v, "by").equals(id) || Staff.can(p, "messages");
        switch (op) {
            case "vote.cast" -> {
                if (closed(v)) return "Ce vote est clos.";
                if (!concerns(v, p, id)) return "Ce vote ne vous concerne pas.";
                String err = cast(v, id, Identity.shipName(p), ChipData.arr(a, "c"));
                if (err != null) return err;
            }
            case "vote.close" -> { if (!own) return "Seul son auteur peut clore ce vote."; if (!closed(v)) close(p.server, d, v); }
            case "vote.del" -> { if (!own) return "Seul son auteur peut supprimer ce vote."; all(d).remove(v); log("Vote supprimé par " + Identity.shipName(p) + " : « " + str(v, "q") + " »."); }
            default -> { return "Action inconnue."; }
        }
        d.setDirty();
        return null;
    }

    /** Dépose, change ou retire (liste vide) un bulletin. */
    static String cast(JsonObject v, String id, String name, JsonArray c) {
        java.util.TreeSet<Integer> set = new java.util.TreeSet<>();
        try { for (JsonElement e : c) set.add(e.getAsInt()); } catch (RuntimeException e) { return "Bulletin illisible."; }
        int n = v.getAsJsonArray("o").size();
        if (!set.isEmpty() && (set.first() < 0 || set.last() >= n) || set.size() > num(v, "max")) return "Bulletin non valable.";
        JsonObject b = v.getAsJsonObject("v"), w = v.getAsJsonObject("w");
        if (set.isEmpty()) { b.remove(id); w.remove(id); return null; }
        JsonArray l = new JsonArray();
        set.forEach(l::add);
        b.add(id, l);
        v.getAsJsonObject("el").addProperty(id, 1);
        if (!ChipData.bool(v, "secret")) w.addProperty(id, name);
        return null;
    }

    private static String tidy(String s, int max) { s = s.replaceAll("[\\p{Cntrl}§]", " ").replaceAll(" +", " ").trim(); return s.length() > max ? s.substring(0, max).trim() : s; }

    /** Relit le formulaire ; rien de ce qu'envoie le client n'est cru sur parole. */
    static String fill(JsonObject v, JsonObject a, int dept) {
        String q = tidy(str(a, "q"), 120), k = str(a, "k");
        if (q.length() < 4) return "Écrivez la question (4 caractères au moins).";
        JsonArray o = new JsonArray();
        if (k.equals("pc")) { o.add("Pour"); o.add("Contre"); o.add("Abstention"); }
        else if (k.equals("on")) { o.add("Oui"); o.add("Non"); }
        else {
            k = "libre";
            for (JsonElement e : ChipData.arr(a, "o")) { if (!e.isJsonPrimitive()) continue; String x = tidy(e.getAsString(), 40); if (!x.isEmpty() && !o.contains(new JsonPrimitive(x)) && o.size() < OPTIONS) o.add(x); }
            if (o.size() < 2) return "Donnez au moins deux choix différents.";
        }
        long now = System.currentTimeMillis();
        int min = Math.max(0, Math.min(10_080, num(a, "min"))), quorum = Math.max(0, Math.min(100, num(a, "quorum")));
        String aud = str(a, "aud");
        v.addProperty("q", q); v.addProperty("d", tidy(str(a, "d"), 200)); v.addProperty("k", k); v.add("o", o);
        v.addProperty("max", k.equals("libre") && ChipData.bool(a, "multi") ? o.size() : 1);
        v.addProperty("secret", ChipData.bool(a, "secret")); v.addProperty("live", ChipData.bool(a, "live"));
        v.addProperty("aud", aud.equals("lvl") || aud.equals("dept") ? aud : "all");
        v.addProperty("av", aud.equals("lvl") ? Math.max(1, Math.min(7, num(a, "av"))) : aud.equals("dept") ? Math.max(0, dept) : 0);
        v.addProperty("quorum", quorum); v.addProperty("t", now); v.addProperty("end", min == 0 ? 0 : now + min * 60_000L);
        v.add("el", new JsonObject()); v.add("v", new JsonObject()); v.add("w", new JsonObject());
        return null;
    }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private static int num(JsonObject o, String k) { try { return o != null && o.has(k) ? o.get(k).getAsInt() : 0; } catch (RuntimeException e) { return 0; } }

    /* ============================================================ auto-test */

    public static String selfTest() {
        JsonObject a = new JsonObject(), v = new JsonObject();
        a.addProperty("q", "Dérouter le vaisseau ?"); a.addProperty("k", "pc"); a.addProperty("quorum", 50); a.addProperty("secret", true); a.addProperty("aud", "lvl"); a.addProperty("av", 3);
        if (fill(v, a, 2) != null) return "formulaire";
        if (concerns(v, 2, 0) || !concerns(v, 3, 0)) return "niveau requis";
        for (int i = 0; i < 10; i++) v.getAsJsonObject("el").addProperty("p" + i, 1);
        JsonArray pour = new JsonArray(), contre = new JsonArray(), deux = new JsonArray(), hors = new JsonArray();
        pour.add(0); contre.add(1); deux.add(0); deux.add(1); hors.add(7);
        if (cast(v, "p0", "A", deux) == null || cast(v, "p0", "A", hors) == null) return "bulletin non valable accepté";
        for (int i = 0; i < 4; i++) cast(v, "p" + i, "N" + i, i < 3 ? pour : contre);
        cast(v, "p0", "A", contre); cast(v, "p0", "A", pour);
        JsonObject x = view(v, "p0", false, true);
        if (x.has("res") || x.has("who") || !x.has("mine") || x.get("nv").getAsInt() != 4) return "résultats visibles avant la fin";
        JsonObject court = v.deepCopy();
        settle(court, 1);
        if (!str(court, "verdict").equals("Quorum non atteint")) return "quorum";
        cast(v, "p5", "E", contre);
        settle(v, 1);
        if (!str(v, "verdict").equals("Adopté") || num(v, "nv") != 5 || num(v, "ne") != 10 || v.getAsJsonArray("res").get(0).getAsInt() != 3) return "dépouillement";
        if (!v.getAsJsonObject("v").getAsJsonArray("p1").isEmpty() || v.getAsJsonObject("w").size() > 0) return "secret du vote";
        a.addProperty("k", "libre");
        JsonArray o = new JsonArray(); o.add("Un"); o.add(" Un "); a.add("o", o);
        return fill(new JsonObject(), a, 0) == null ? "choix en double accepté" : null;
    }
}
