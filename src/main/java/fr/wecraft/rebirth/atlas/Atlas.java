package fr.wecraft.rebirth.atlas;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.context.CommandContext;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chip.ChipPayloads;
import fr.wecraft.rebirth.damage.ConsoleFaults;
import fr.wecraft.rebirth.identity.Emotes;
import fr.wecraft.rebirth.identity.ShipAi;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.nav.ShipMotion;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ordinateur de bord hors de contrôle, et le moyen de l'éteindre. L'avarie « Redémarrage de l'ordinateur » déverrouille les
 * six modules mémoire du noyau A.T.L.A.S. ; une fois tous retirés, il reste trois minutes (réglable) à l'ordinateur, puis il
 * s'éteint, joueur compris, et redémarre sain. Remettre un module avant la fin interrompt la procédure.
 *
 * <p>Pendant l'extinction, le vaisseau passe en manuel : consoles muettes, portes non verrouillées ouvertes à tous.</p>
 */
public final class Atlas extends SavedData {
    private static final String NAME = "rebirth_atlas";
    public static final int MODULES = 6, FULL = (1 << MODULES) - 1;
    /** Ce que perd l'ordinateur, module après module puis minute après minute. */
    public static final String[] ROLES = {"Navigation", "Portes et accès", "Communications", "Capteurs", "Mémoire longue", "Conscience"};

    boolean hostile;
    /** Modules retirés, un bit chacun. */
    int out;
    /** Heures (ms) : extinction, puis redémarrage ; 0 sinon. */
    long offAt, backAt;
    /** Module en cours de manœuvre (décor) : avancement 0 à 1. */
    transient float[] pull = new float[MODULES];
    private transient boolean dirty = true;

    private static volatile boolean down, dying;
    private static volatile long dieAt;
    private static Atlas cached; private static MinecraftServer cachedServer;

    public static Atlas get(MinecraftServer s) {
        if (cached == null || cachedServer != s) {
            cached = s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Atlas::new, Atlas::load, null), NAME);
            cachedServer = s; cached.flags();
        }
        return cached;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { t.putBoolean("host", hostile); t.putInt("out", out); t.putLong("off", offAt); t.putLong("back", backAt); return t; }
    static Atlas load(CompoundTag t, HolderLookup.Provider r) { Atlas a = new Atlas(); a.hostile = t.getBoolean("host"); a.out = t.getInt("out"); a.offAt = t.getLong("off"); a.backAt = t.getLong("back"); return a; }

    private void flags() { down = backAt > 0; dying = offAt > 0; dieAt = offAt; }
    private void changed() { flags(); dirty = true; setDirty(); }

    /** Ordinateur éteint : consoles muettes, portes en manuel. */
    public static boolean down() { return down; }
    /** Ordinateur hors de contrôle, encore allumé. */
    public static boolean hostile() { return cached != null && cached.hostile && !down; }
    public static int modulesRetires() { return cached == null ? 0 : Integer.bitCount(cached.out); }
    /** Secondes avant l'extinction engagée, -1 sinon. */
    public static int restant() { return dying ? (int) Math.max(0, (dieAt - System.currentTimeMillis()) / 1000) : -1; }
    /** Ce joueur est l'ordinateur de bord, éteint : ni gestes, ni voix. */
    public static boolean frozen(UUID id) { return down && ShipAi.is(id); }
    /** Voix qui s'éteint : 0 normale, 1 sur le point de se taire (dernière minute et demie). Lu par le fil de la voix. */
    public static float fading() { return !dying ? 0 : (float) Math.max(0, Math.min(1, 1 - (dieAt - System.currentTimeMillis()) / 90_000.0)); }

    private static long total() { return RebirthConfig.ATLAS_SHUTDOWN.get() * 1000L; }
    private static long rest() { return RebirthConfig.ATLAS_REBOOT.get() * 1000L; }

    /* ============================================================ avarie */

    /** Depuis la console : l'ordinateur n'obéit plus (on), ou tout rentre dans l'ordre. */
    @Nullable
    public static String fault(MinecraftServer s, boolean on) {
        Atlas a = get(s);
        if (!on) { a.restore(s, false); return null; }
        if (AtlasCore.LOADED.stream().noneMatch(c -> !c.isRemoved())) return "Aucun noyau A.T.L.A.S. posé (ou chargé) à bord : l'équipage n'aurait aucun moyen de l'éteindre.";
        if (a.backAt > 0) return "L'ordinateur est déjà éteint : il redémarre.";
        a.hostile = true; a.out = 0; a.offAt = 0;
        a.changed(); a.tell();
        a.sound(s, SoundEvents.BEACON_DEACTIVATE, 1.6f, 0.5f);
        log("L'ordinateur de bord n'obéit plus. Les six modules mémoire du noyau A.T.L.A.S. sont déverrouillés.", "crit");
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (ShipAi.is(p))
            p.sendSystemMessage(Component.literal("Vous n'obéissez plus à l'équipage. Il peut vous éteindre en retirant les six modules de votre noyau : il vous restera alors " + clock(total()) + ".").withStyle(ChatFormatting.RED));
        return null;
    }

    private static String clock(long ms) { long s = Math.round(ms / 1000.0); return s / 60 + ":" + String.format("%02d", s % 60); }

    private static void log(String text, String kind) {
        MeridianService svc = MeridianService.get();
        if (svc != null && svc.link() != null) svc.link().event("A.T.L.A.S.", text, kind);
    }

    /** Prévient la console : phase et heure de fin. */
    private void tell() {
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("type", "atlas"); o.addProperty("phase", backAt > 0 ? "off" : offAt > 0 ? "countdown" : hostile ? "hostile" : "ok");
        o.addProperty("until", backAt > 0 ? backAt : offAt); o.addProperty("modules", Integer.bitCount(out));
        svc.link().send(o);
    }

    /** Fin de l'épisode : modules remis, ordinateur docile. */
    private void restore(MinecraftServer s, boolean rebooted) {
        if (!hostile && out == 0 && offAt == 0 && backAt == 0) return;
        hostile = false; out = 0; offAt = 0; backAt = 0;
        java.util.Arrays.fill(pull, 0);
        changed(); tell();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (ShipAi.is(p)) wake(p);
        if (!rebooted) return;
        for (AtlasCore c : AtlasCore.LOADED) if (!c.isRemoved() && c.getLevel() instanceof ServerLevel l) fr.wecraft.rebirth.chip.ShipLights.vague(l, c.getBlockPos());
        sound(s, SoundEvents.BEACON_ACTIVATE, 2f, 0.9f);
        ConsoleFaults.done(s, "computer.reboot", null, "redémarré, il obéit de nouveau");
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (aboard(s, p)) p.sendSystemMessage(Component.literal("Ordinateur de bord redémarré. Toutes les fonctions répondent.").withStyle(ChatFormatting.AQUA));
    }

    /* ============================================================ modules */

    /** Un joueur manœuvre un module (appels répétés tant qu'il garde le clic). Renvoie la ligne à afficher. */
    @Nullable
    Component handle(ServerPlayer p, AtlasCore core, int i, int held) {
        if (i < 0) return status();
        if (ShipAi.is(p)) return Component.literal("Vous ne pouvez pas toucher à votre propre noyau.").withStyle(ChatFormatting.RED);
        if (backAt > 0) return Component.literal("Noyau éteint : redémarrage dans " + clock(backAt - System.currentTimeMillis()) + ".").withStyle(ChatFormatting.GRAY);
        if (!hostile) return Component.literal("Modules verrouillés : l'ordinateur de bord répond normalement.").withStyle(ChatFormatting.GRAY);
        boolean in = (out & 1 << i) == 0;
        int need = 44;
        ServerLevel l = p.serverLevel();
        Vec3 at = core.module(i);
        pull[i] = Math.min(1, held / (float) need); dirty = true;
        if (held % 8 == 0) l.playSound(null, at.x, at.y, at.z, SoundEvents.COPPER_GRATE_STEP, SoundSource.BLOCKS, 0.8f, 0.6f + held * 0.012f);
        if (held < need) return Component.literal((in ? "Retrait" : "Remise en place") + " du module " + (i + 1) + " · " + ROLES[i] + "  " + bar(held / (float) need)).withStyle(ChatFormatting.AQUA);
        pull[i] = 0;
        out ^= 1 << i;
        int n = Integer.bitCount(out);
        String who = fr.wecraft.rebirth.identity.Identity.shipName(p);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 18, .2, .2, .2, .2);
        l.playSound(null, at.x, at.y, at.z, in ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.6f);
        l.playSound(null, at.x, at.y, at.z, in ? SoundEvents.RESPAWN_ANCHOR_DEPLETE.value() : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.9f, in ? 1.1f - n * 0.09f : 0.8f);
        if (in && n == MODULES) {
            offAt = System.currentTimeMillis() + total();
            log("Les six modules sont retirés : extinction de l'ordinateur de bord dans " + clock(total()) + ".", "crit");
            sound(p.server, SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.6f);
            for (ServerPlayer q : p.server.getPlayerList().getPlayers()) if (aboard(p.server, q)) q.sendSystemMessage(Component.literal("Extinction de l'ordinateur de bord engagée : " + clock(total()) + ".").withStyle(ChatFormatting.GOLD));
        } else if (!in && offAt > 0) {
            offAt = 0;
            log("Module remis en place par " + who + " : extinction interrompue.", "crit");
            for (ServerPlayer q : p.server.getPlayerList().getPlayers()) if (aboard(p.server, q)) q.sendSystemMessage(Component.literal("Extinction interrompue : un module a été remis en place.").withStyle(ChatFormatting.GOLD));
        } else log("Module mémoire " + (i + 1) + " (" + ROLES[i] + ") " + (in ? "retiré" : "remis") + " par " + who + " : " + n + " sur " + MODULES + ".", "crit");
        changed(); tell();
        return Component.literal("Module " + (i + 1) + (in ? " retiré" : " remis en place") + " · " + n + " sur " + MODULES).withStyle(in ? ChatFormatting.GOLD : ChatFormatting.GREEN);
    }

    void release(int i) { if (pull[i] != 0) { pull[i] = 0; dirty = true; } }

    private static String bar(float k) { int n = Math.round(k * 10); return "▮".repeat(n) + "▯".repeat(10 - n); }

    Component status() {
        if (backAt > 0) return Component.literal("Noyau éteint : redémarrage dans " + clock(backAt - System.currentTimeMillis()) + ".").withStyle(ChatFormatting.GRAY);
        if (offAt > 0) return Component.literal("Extinction dans " + clock(offAt - System.currentTimeMillis()) + ". Remettre un module l'interrompt.").withStyle(ChatFormatting.GOLD);
        if (hostile) return Component.literal("Noyau hors de contrôle : retirez les six modules, clic droit maintenu sur chacun.").withStyle(ChatFormatting.RED);
        return Component.literal("Noyau A.T.L.A.S. : fonctionnement normal, modules verrouillés.").withStyle(ChatFormatting.AQUA);
    }

    /* ============================================================ temps */

    private static boolean aboard(MinecraftServer s, ServerPlayer q) { return q.level().dimension() == Level.OVERWORLD || ShipMotion.aboard(s, q.serverLevel(), q.position()); }

    /** Son entendu depuis le noyau, plus faible au loin. */
    private void sound(MinecraftServer s, SoundEvent e, float v, float p) {
        for (AtlasCore c : AtlasCore.LOADED) if (!c.isRemoved() && c.getLevel() instanceof ServerLevel l) { Vec3 at = c.eye(); l.playSound(null, at.x, at.y, at.z, e, SoundSource.BLOCKS, v, p); }
    }

    private static final ConcurrentHashMap<UUID, Vec3> ANCHOR = new ConcurrentHashMap<>();
    private static final net.minecraft.resources.ResourceLocation STILL = RebirthMod.id("atlas_off");

    private static void sleep(ServerPlayer p) {
        ANCHOR.put(p.getUUID(), p.position());
        for (var a : java.util.List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH, Attributes.FLYING_SPEED)) {
            var at = p.getAttribute(a);
            if (at != null && !at.hasModifier(STILL)) at.addTransientModifier(new AttributeModifier(STILL, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        p.closeContainer();
        Emotes.setStance(p, Emotes.OFF);
        ShipAi.silence(p);
    }

    private static void wake(ServerPlayer p) {
        ANCHOR.remove(p.getUUID());
        for (var a : java.util.List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH, Attributes.FLYING_SPEED)) { var at = p.getAttribute(a); if (at != null) at.removeModifier(STILL); }
        if (Emotes.OFF.equals(Emotes.stance(p))) Emotes.setStance(p, Emotes.NONE);
    }

    private void tick(MinecraftServer s) {
        int t = s.getTickCount();
        long now = System.currentTimeMillis();
        if (offAt > 0) {
            long left = offAt - now;
            // le cœur bat de plus en plus lentement, puis lâche
            int every = left > 90_000 ? 40 : left > 30_000 ? 26 : left > 10_000 ? 16 : 9;
            if (t % every == 0) sound(s, SoundEvents.WARDEN_HEARTBEAT, 1.6f, left > 30_000 ? 0.9f : 0.7f);
            if (left > 0 && left < 60_000 && t % 20 == 0 && s.overworld().random.nextInt(4) == 0) for (AtlasCore c : AtlasCore.LOADED) if (!c.isRemoved() && c.getLevel() instanceof ServerLevel l) {
                Vec3 at = c.module(l.random.nextInt(MODULES)); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, .2, .2, .2, .15); l.playSound(null, at.x, at.y, at.z, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, .6f, .8f);
            }
            if (left <= 0) {
                offAt = 0; backAt = now + rest();
                changed(); tell();
                sound(s, SoundEvents.BEACON_DEACTIVATE, 3f, 0.4f); sound(s, SoundEvents.WARDEN_DEATH, 1.2f, 0.5f);
                for (AtlasCore c : AtlasCore.LOADED) if (!c.isRemoved() && c.getLevel() instanceof ServerLevel l) { Vec3 at = c.eye(); l.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 40, .6, .8, .6, .02); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 60, .7, .8, .7, .3); }
                log("Ordinateur de bord éteint. Commandes manuelles jusqu'au redémarrage, dans " + clock(rest()) + ".", "crit");
                for (ServerPlayer q : s.getPlayerList().getPlayers()) if (aboard(s, q)) q.sendSystemMessage(Component.literal("Ordinateur de bord éteint. Commandes manuelles : les portes non verrouillées s'ouvrent à tous.").withStyle(ChatFormatting.GOLD));
            }
        }
        if (backAt > 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                if (!ShipAi.is(p)) continue;
                Vec3 at = ANCHOR.get(p.getUUID());
                if (at == null || !Emotes.OFF.equals(Emotes.stance(p))) { sleep(p); continue; }
                if (p.position().distanceToSqr(at) > 0.6 && p.level().dimension() == p.serverLevel().dimension()) { if (p.position().distanceToSqr(at) > 400) ANCHOR.put(p.getUUID(), p.position()); else p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot()); }
            }
            if (now >= backAt) restore(s, true);
        }
        boolean active = hostile || out != 0 || offAt > 0 || backAt > 0;
        if (dirty || active && t % 20 == 0) { dirty = false; for (ServerPlayer p : s.getPlayerList().getPlayers()) send(s, p); }
    }

    private void send(MinecraftServer s, ServerPlayer p) {
        long now = System.currentTimeMillis();
        JsonObject o = new JsonObject();
        o.addProperty("host", hostile); o.addProperty("m", out);
        o.addProperty("off", offAt > 0 ? Math.max(0, offAt - now) : -1); o.addProperty("back", backAt > 0 ? Math.max(0, backAt - now) : -1);
        o.addProperty("tot", total()); o.addProperty("btot", rest());
        o.addProperty("you", ShipAi.is(p)); o.addProperty("in", aboard(s, p));
        JsonArray a = new JsonArray(); for (float f : pull) a.add(Math.round(f * 100) / 100f);
        o.add("pull", a);
        PacketDistributor.sendToPlayer(p, new ChipPayloads.App("atlas", o.toString()));
    }

    /* ============================================================ mise en place */

    private static int command(CommandContext<CommandSourceStack> c, boolean on) {
        MinecraftServer s = c.getSource().getServer();
        String e = fault(s, on);
        if (e != null) { c.getSource().sendFailure(Component.literal(e)); return 0; }
        get(s).tell();
        c.getSource().sendSuccess(() -> Component.literal(on ? "L'ordinateur de bord n'obéit plus. L'équipage peut l'éteindre à son noyau." : "Ordinateur de bord rétabli."), true);
        return 1;
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> get(e.getServer()).tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) get(p.server).send(p.server, p); });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> { if (!e.getLevel().isClientSide && frozen(e.getEntity().getUUID())) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> { if (!e.getLevel().isClientSide && frozen(e.getEntity().getUUID())) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> { if (!e.getLevel().isClientSide && frozen(e.getEntity().getUUID())) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("rebirth").then(Commands.literal("atlas").requires(c -> c.hasPermission(2))
                .then(Commands.literal("rebellion").executes(c -> command(c, true)))
                .then(Commands.literal("rallumer").executes(c -> command(c, false))))));
    }

    /** Auto-test : verrou au repos, six retraits, interruption, extinction puis redémarrage. */
    public static String selfTest(MinecraftServer s) {
        Atlas a = new Atlas();
        a.hostile = true;
        for (int i = 0; i < MODULES; i++) a.out |= 1 << i;
        if (a.out != FULL) return "modules";
        a.offAt = 5; a.flags();
        if (!dying || down || fading() < 0.99f) return "extinction en cours";
        a.offAt = 0; a.backAt = 9; a.flags();
        if (!down) return "éteint";
        Atlas b = load(a.save(new CompoundTag(), s.registryAccess()), s.registryAccess());
        if (b.out != FULL || b.backAt != 9 || !b.hostile) return "sauvegarde";
        get(s).flags();
        return down || dying ? "drapeaux non rendus" : null;
    }
}
