package fr.wecraft.rebirth.nav;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.bridge.Bridge;
import fr.wecraft.rebirth.monde.MondePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Le départ manqué. Le plan tenait en un saut : du Soleil à Alpha du Centaure, par le dernier passage libre. Mais la charge en Rethium du
 * système solaire s'emballe : il faut partir avant qu'elle ne ferme tout, sans vérifications, et le saut est dévié. Le vaisseau ressort
 * très loin de là, le passage direct s'est refermé, et le voyage commence.
 * Tant que le vaisseau est dans le système de départ, rien n'est joué ; dès qu'il en est sorti, il n'y revient plus.
 */
public final class Depart {
    private Depart() {}
    /** Durée de la montée si l'organisateur n'en donne pas (minutes). */
    public static final int MINUTES = 12;
    private static final double REPOS = 0.02;
    private static final double[] PALIERS = {0.04, 0.15, 0.35, 0.60, 0.85};
    private static final String[] DIT = {
            "Charge en Rethium du système solaire : %d %%, en hausse. Cause inconnue. Je surveille.",
            "Charge : %d %%. Elle s'emballe. Le passage vers Alpha du Centaure se referme. Que tout le monde regagne le bord.",
            "Charge : %d %%. Moteur de saut en préchauffe d'urgence. Je suspends toutes les vérifications avant saut.",
            "Charge : %d %%. À cent, plus aucun saut ne sera possible d'ici. Préparez un départ précipité.",
            "Charge : %d %%. Départ dans %s, avec ou sans ordre."};
    private static int palier, dit;

    private static NavState st() { return Navigation.stateOrNull(); }
    private static List<String> prevu() { List<String> l = Navigation.catalog().prevu; return l == null || l.size() != 2 ? List.of() : l; }
    /** Vrai pour le système d'où part le voyage. */
    static boolean origine(@Nullable String id) { return !prevu().isEmpty() && prevu().get(0).equals(id); }
    /** Vrai si ce saut est celui du plan de vol. */
    static boolean prevu(@Nullable NavCatalog.StarSystem a, @Nullable NavCatalog.StarSystem b) { return a != null && b != null && origine(a.id) && prevu().get(1).equals(b.id); }
    static boolean ici() { NavCatalog.StarSystem s = Navigation.currentSystem(); return st() != null && s != null && origine(s.id); }
    static boolean monte() { return ici() && st().chargeAt > 0; }

    /** Part de la montée déjà écoulée, 0 à 1. */
    private static double part() { NavState s = st(); MinecraftServer m = Navigation.server(); return s == null || m == null || s.chargeAt <= 0 ? 0 : Math.min(1, (m.overworld().getGameTime() - s.chargeAt) / (double) Math.max(1, s.chargeTicks)); }
    /** Charge en Rethium du système de départ, 0 à 1 : longtemps presque rien, puis tout à la fin. */
    public static double charge() { return REPOS + (1 - REPOS) * (Math.exp(4 * part()) - 1) / (Math.exp(4) - 1); }
    /** Secondes avant le départ forcé. */
    static int reste() { NavState s = st(); return s == null || s.chargeAt <= 0 ? 0 : (int) Math.ceil((1 - part()) * s.chargeTicks / 20.0); }

    /** Fait monter la charge ; minutes : temps laissé à l'équipage. */
    @Nullable
    public static String monter(double minutes, String by) {
        if (st() == null || Navigation.server() == null) return "Navigation non initialisée."; if (!ici()) return "Le vaisseau a déjà quitté le système de départ."; if (Navigation.jumping()) return "Un saut est déjà en cours.";
        NavState s = st(); s.chargeAt = Navigation.server().overworld().getGameTime(); s.chargeTicks = (int) Math.max(200, minutes * 1200); s.setDirty(); palier = 0; dit = 0;
        RebirthMod.LOGGER.info("Charge en Rethium du système de départ : montée en {} min, par {}", minutes, by); MeridianNav.changed(); return null;
    }
    /** La charge retombe : rien ne s'est passé. */
    @Nullable
    public static String calmer(String by) {
        if (!monte()) return "La charge en Rethium est stable."; st().chargeAt = 0; st().setDirty(); palier = 0; Bridge.setAlert(Navigation.server(), "verte", "A.T.L.A.S.");
        parler(Navigation.server(), "La charge en Rethium retombe. Le passage tient."); for (ServerPlayer p : Navigation.server().getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(p, MondePayloads.Jauge.VIDE); MeridianNav.changed(); return null;
    }
    /** Départ précipité, tout de suite. */
    @Nullable
    public static String partir(String by) {
        if (!ici()) return "Le vaisseau a déjà quitté le système de départ."; if (!monte()) monter(0.5, by); return Navigation.jump(prevu().get(1), by);
    }
    /** Système où le saut dévié ressortira ; vide : au hasard. */
    @Nullable
    public static String viser(String id) {
        if (st() == null) return "Navigation non initialisée."; if (!id.isEmpty() && (Navigation.catalog().system(id) == null || origine(id))) return "Système inconnu : " + id; st().egare = id; st().setDirty(); MeridianNav.changed(); return null;
    }
    /** Où l'on ressort vraiment. */
    @Nullable
    static NavCatalog.StarSystem deviation() {
        NavCatalog c = Navigation.catalog(); NavCatalog.StarSystem s = c.system(st().egare); if (s != null) return s;
        List<String> l = c.egares == null ? List.of() : c.egares.stream().filter(q -> c.system(q) != null).toList(); return l.isEmpty() ? null : c.system(l.get(new java.util.Random().nextInt(l.size())));
    }

    /** Nombre de sauts d'un système à un autre, le long des couloirs ; −1 : aucun chemin. */
    public static int sauts(String a, String b) {
        NavCatalog c = Navigation.catalog(); java.util.Map<String, Integer> vu = new java.util.HashMap<>(); vu.put(a, 0); java.util.ArrayDeque<String> f = new java.util.ArrayDeque<>(List.of(a));
        while (!f.isEmpty()) { String q = f.poll(); if (q.equals(b)) return vu.get(q); for (String n : c.neighbours(q)) if (vu.putIfAbsent(n, vu.get(q) + 1) == null) f.add(n); } return -1;
    }
    private static final String[] NB = {"zéro", "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf", "dix"};
    static String nombre(int n) { return n >= 0 && n < NB.length ? NB[n] : "" + n; }
    private static String duree(int s) { return s < 60 ? s + " secondes" : (s + 30) / 60 == 1 ? "une minute" : (s + 30) / 60 + " minutes"; }

    private static void parler(MinecraftServer s, String t) {
        Component c = Component.literal("A.T.L.A.S. ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD).append(Component.literal(t).withStyle(st -> st.withColor(0xD6E4E9).withBold(false)));
        s.getPlayerList().broadcastSystemMessage(c, false); for (ServerPlayer p : s.getPlayerList().getPlayers()) p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.6f, 0.7f); MeridianNav.event("A.T.L.A.S.", t);
    }

    /** Chaque seconde. */
    static void tick(MinecraftServer s) {
        if (st() == null) return;
        if (Navigation.jumping()) { enSaut(s); return; }
        if (!ici()) { if (st().chargeAt > 0) { st().chargeAt = 0; st().setDirty(); } return; }
        if (!monte()) return;
        double c = charge(); int pc = (int) Math.round(c * 100), r = reste();
        while (palier < PALIERS.length && c >= PALIERS[palier]) {   // après un redémarrage, les paliers déjà passés se taisent
            boolean neuf = palier + 1 >= PALIERS.length || c < PALIERS[palier + 1]; if (neuf) parler(s, palier == 4 ? String.format(Locale.ROOT, DIT[4], pc, duree(r)) : String.format(Locale.ROOT, DIT[palier], pc));
            palier++; if (neuf && palier == 2) Bridge.setAlert(s, "jaune", "A.T.L.A.S."); if (neuf && palier == 4) Bridge.setAlert(s, "rouge", "A.T.L.A.S.");
        }
        MondePayloads.Jauge j = new MondePayloads.Jauge("CHARGE EN RETHIUM  " + pc + " %", (float) c, r > 0 ? "Le passage se ferme dans " + (r >= 60 ? r / 60 + " min " : "") + r % 60 + " s" : JumpCall.pending() ? "Départ imminent" : "Départ", c > 0.6 ? 0xFFFF5B5B : c > 0.15 ? 0xFFFFB648 : 0xFFE58BFF, c > 0.6 ? 2 : c > 0.15 ? 1 : 0);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (fr.wecraft.rebirth.monde.Mondes.de(p.level()) == null) PacketDistributor.sendToPlayer(p, j);
            if (c > 0.35 && p.getRandom().nextInt(14) < 1 + c * 5) p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, (float) (0.25 + 0.6 * c), (float) (0.5 + 0.25 * c));
        }
        if (s.getTickCount() % 100 < 20) MeridianNav.changed();
        if (r <= 0 && !JumpCall.pending()) { String e = Navigation.jump(prevu().get(1), "A.T.L.A.S."); if (e != null) RebirthMod.LOGGER.warn("Départ précipité impossible : {}", e); }
    }
    /** Pendant le saut dévié : on comprend peu à peu que rien ne va. */
    private static void enSaut(MinecraftServer s) {
        NavState n = st(); if (n.jumpFrom == null || !origine(n.jumpFrom) || n.jumpTo == null || n.jumpTo.equals(n.jumpAnnounced)) return;
        double k = n.jumpElapsedMs / (1000.0 * Math.max(1, n.jumpSeconds)); if (n.jumpElapsedMs < 2000) { dit = 0; return; }
        if (dit == 0 && k > 0.35) { dit = 1; parler(s, "Trajectoire perdue. Le Rethium a dévié le tunnel. Point de sortie inconnu."); Bridge.setAlert(s, "rouge", "A.T.L.A.S."); }
        else if (dit == 1 && k > 0.8) { dit = 2; parler(s, "Sortie imminente. Ce ne sera pas Alpha du Centaure."); }
    }
    /** Le vaisseau vient de ressortir d'un saut dévié. */
    static void egare(MinecraftServer s, NavCatalog.StarSystem to) {
        NavCatalog.StarSystem but = Navigation.catalog().system(Navigation.catalog().goal); int n = but == null ? -1 : sauts(to.id, but.id); if (st() != null) { st().chargeAt = 0; st().setDirty(); } palier = 0; dit = 0;
        parler(s, "Recalage sur les étoiles… Nous sommes dans le système " + to.name + ", à " + String.format(Locale.FRANCE, "%.1f", to.real) + " années-lumière du Soleil." + (but == null ? "" : " " + but.name + " est à " + nombre(n) + " sauts d'ici, par les couloirs que le Rethium n'a pas pris.") + " Le système solaire ne répond plus.");
        for (ServerPlayer p : s.getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(p, MondePayloads.Jauge.VIDE);
    }

    /** Pour la console : { charge, reste, total, vers }. */
    static JsonObject etat() {
        JsonObject o = new JsonObject(); o.addProperty("charge", Math.round((ici() ? charge() : 1) * 1000) / 1000.0); o.addProperty("reste", monte() ? reste() : 0); o.addProperty("total", monte() ? st().chargeTicks / 20 : 0); o.addProperty("vers", st() == null ? "" : st().egare); return o;
    }
    @Nullable
    static String commande(String op, double minutes, String vers, String by) {
        return switch (op) { case "monter" -> monter(minutes > 0 ? minutes : MINUTES, by); case "calmer" -> calmer(by); case "partir" -> partir(by); case "viser" -> viser(vers == null ? "" : vers); default -> "Ordre inconnu : " + op; };
    }
}
