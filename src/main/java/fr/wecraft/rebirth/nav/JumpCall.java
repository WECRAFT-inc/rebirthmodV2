package fr.wecraft.rebirth.nav;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipPayloads;
import fr.wecraft.rebirth.identity.IdPayloads;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Rappel avant un saut. Si des personnes sont hors du vaisseau (planète, sortie lointaine), le départ attend cinq
 * minutes : tous les écrans annoncent le saut, et la puce des absents affiche un rappel que « ne pas déranger » ne coupe
 * pas. Tout le monde rentré : départ dans dix secondes. À l'heure dite, le vaisseau part, et ceux qui restent choisissent
 * la suite de leur histoire (balise de détresse, ou retour à bord avec un nouveau départ).
 */
public final class JumpCall {
    private JumpCall() {}

    public static final int WAIT = 300, READY = 10;
    @Nullable private static String to;
    private static String by = "";
    private static int left;
    private static boolean shown;

    public static boolean pending() { return to != null; }
    public static int left() { return left; }
    @Nullable public static String target() { return to; }
    public static void reset() { to = null; left = 0; }

    /** Personnes que le saut laisserait derrière lui. */
    public static List<ServerPlayer> outside(MinecraftServer s) {
        List<ServerPlayer> l = new ArrayList<>();
        ServerLevel space = Navigation.spaceLevel(s);
        AABB carry = ShipMotion.zone(s).inflate(Navigation.CARRY_RADIUS);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive() || Navigation.isDeepSpace(p.level())) continue;   // déjà resté dans un autre système
            boolean planet = Navigation.isPlanetDimension(p.serverLevel()) && Navigation.inCurrentSystem(p);
            if (planet || p.level() == space && !carry.contains(p.position())) l.add(p);
        }
        return l;
    }

    /** Demande de saut : vrai si le départ attend (rappel lancé ou déjà en cours). */
    static boolean hold(MinecraftServer s, NavCatalog.StarSystem sys, String who) {
        if (to != null) return true;
        List<ServerPlayer> out = outside(s);
        if (out.isEmpty()) return false;
        to = sys.id; by = who; left = WAIT;
        MeridianNav.event("NAVIGATION", "Saut vers " + sys.name + " annoncé : départ dans 5 min, " + out.size() + " personne(s) hors du vaisseau (" + names(out) + ").");
        for (ServerPlayer p : s.getPlayerList().getPlayers()) p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.7f, 0.8f);
        send(s, out);
        MeridianNav.changed();
        return true;
    }

    private static String names(List<ServerPlayer> l) { StringBuilder b = new StringBuilder(); for (ServerPlayer p : l) b.append(b.length() == 0 ? "" : ", ").append(Identity.shipName(p)); return b.toString(); }

    /** Annule le départ annoncé. */
    @Nullable
    public static String cancel(MinecraftServer s, String who) {
        if (to == null) return "Aucun départ annoncé.";
        reset();
        MeridianNav.event("NAVIGATION", "Départ annulé par " + who + ".");
        clear(s);
        MeridianNav.changed();
        return null;
    }

    /** Part tout de suite, sans attendre les absents. */
    @Nullable
    public static String now(MinecraftServer s, String who) {
        if (to == null) return "Aucun départ annoncé.";
        by = who;
        return leave(s);
    }

    private static String leave(MinecraftServer s) {
        String dest = to;
        reset();
        clear(s);
        String err = Navigation.depart(dest, by);
        if (err != null) MeridianNav.event("NAVIGATION", "Départ impossible : " + err);
        MeridianNav.changed();
        return err;
    }

    /** Chaque seconde. */
    public static void tick(MinecraftServer s) {
        if (to == null) return;
        List<ServerPlayer> out = outside(s);
        if (out.isEmpty() && left > READY) { left = READY; MeridianNav.event("NAVIGATION", "Tout le monde est à bord : départ dans " + READY + " s."); }
        if (--left <= 0) { leave(s); return; }
        send(s, out);
        if (left % 60 == 0 || left == 30 || left <= 5) for (ServerPlayer p : out) p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 1f, left <= 30 ? 1.2f : 0.9f);
    }

    private static void send(MinecraftServer s, List<ServerPlayer> out) {
        NavCatalog.StarSystem sys = Navigation.catalog().system(to);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            JsonObject o = new JsonObject();
            o.addProperty("left", left); o.addProperty("to", sys == null ? to : sys.name); o.addProperty("out", out.contains(p)); o.addProperty("n", out.size());
            PacketDistributor.sendToPlayer(p, new ChipPayloads.App("jump", o.toString()));
        }
        shown = true;
    }

    private static void clear(MinecraftServer s) {
        if (!shown) return;
        shown = false;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(p, new ChipPayloads.App("jump", "{\"left\":0}"));
    }

    /** État pour la console : { to, left, out:[noms] }. */
    @Nullable
    static JsonObject state(MinecraftServer s) {
        if (to == null || s == null) return null;
        JsonObject o = new JsonObject();
        o.addProperty("to", to); o.addProperty("left", left);
        JsonArray a = new JsonArray();
        for (ServerPlayer p : outside(s)) a.add(Identity.shipName(p));
        o.add("out", a);
        return o;
    }

    /* ============================================================ ceux qui restent */

    /** Le vaisseau est parti sans cette personne : son écran lui propose la suite. */
    static void leftBehind(ServerPlayer p, String system) {
        JsonObject o = new JsonObject();
        o.addProperty("system", system);
        o.addProperty("place", Navigation.planetName(p.serverLevel()));
        PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("stranded", o.toString()));
        CHOICE.add(p.getUUID());
    }

    /** Personnes à qui le choix est ouvert (il ne se prend qu'une fois par départ manqué). */
    private static final java.util.Set<UUID> CHOICE = new java.util.HashSet<>();

    public static void choose(ServerPlayer p, String what) {
        if (!CHOICE.remove(p.getUUID())) return;
        if (what.equals("retour")) {
            // Ce personnage reste là-bas ; le joueur reprend à bord, sans ses affaires (elles restent sur place).
            MeridianNav.event("REGISTRE", Identity.shipName(p) + " est porté(e) disparu(e) : resté(e) hors du vaisseau au moment du saut.");
            p.getInventory().dropAll();
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            p.clearFire();
            Navigation.forgetStranded(p.getUUID());
            var t = p.findRespawnPositionAndUseSpawnBlock(true, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING);
            p.teleportTo(t.newLevel(), t.pos().x, t.pos().y, t.pos().z, t.yRot(), t.xRot());
            p.displayClientMessage(Component.literal("Nouveau départ à bord. Votre ancien personnage est porté disparu.").withStyle(ChatFormatting.AQUA), false);
            return;
        }
        ItemStack plan = new ItemStack(ModItems.BEACON_PLAN.get());
        if (!p.getInventory().add(plan)) p.drop(plan, false);
        p.awardRecipesByKey(List.of(fr.wecraft.rebirth.RebirthMod.id("distress_beacon")));
        p.displayClientMessage(Component.literal("Plan de balise de détresse reçu : fabriquez-la et posez-la à découvert, le vaisseau captera son signal.").withStyle(ChatFormatting.AQUA), false);
        MeridianNav.event("REGISTRE", Identity.shipName(p) + " est resté(e) hors du vaisseau au moment du saut.");
    }
}
