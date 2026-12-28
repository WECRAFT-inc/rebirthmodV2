package fr.wecraft.rebirth.comms;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import fr.wecraft.rebirth.damage.Damage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Boîtier d'intrusion utilisé en l'air : il étouffe les communications autour de son porteur, quelques minutes, et finit par se faire repérer. */
public final class Brouilleurs {
    private Brouilleurs() {}
    private static final long DUREE = 3 * 60_000L, REPERE = 60_000L;
    private static final double PRES = 40, LOIN = 120;
    private static final class B { long debut, fin; boolean repere; ServerLevel l; Vec3 at; }
    private static final Map<UUID, B> ACTIFS = new ConcurrentHashMap<>();

    public static boolean actif() { return !ACTIFS.isEmpty(); }
    static void oublier(UUID u) { ACTIFS.remove(u); }
    static void vider() { ACTIFS.clear(); }

    /** Ce qui reste du signal à cet endroit : 1 loin de tout brouilleur, presque rien à côté. */
    static double facteur(ServerLevel l, Vec3 p) {
        double f = 1;
        for (B b : ACTIFS.values()) if (b.l == l) { double d = b.at.distanceTo(p); f = Math.min(f, d <= PRES ? 0.1 : d >= LOIN ? 1 : 0.1 + 0.9 * (d - PRES) / (LOIN - PRES)); }
        return f;
    }

    public static void basculer(ServerPlayer p) {
        if (ACTIFS.remove(p.getUUID()) != null) { p.displayClientMessage(Component.literal("Brouilleur coupé.").withStyle(ChatFormatting.GRAY), true); return; }
        B b = new B(); b.debut = System.currentTimeMillis(); b.fin = b.debut + DUREE; b.l = p.serverLevel(); b.at = p.position(); ACTIFS.put(p.getUUID(), b);
        p.displayClientMessage(Component.literal("Brouilleur actif : autour de vous, les communications sont étouffées 3 minutes. Restez discret.").withStyle(ChatFormatting.DARK_PURPLE), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4f, 2f);
    }

    static void seconde(MinecraftServer s) {
        long now = System.currentTimeMillis();
        ACTIFS.entrySet().removeIf(en -> en.getValue().fin < now || s.getPlayerList().getPlayer(en.getKey()) == null);
        for (Map.Entry<UUID, B> en : ACTIFS.entrySet()) {
            B b = en.getValue(); ServerPlayer p = s.getPlayerList().getPlayer(en.getKey()); if (p == null) continue;
            b.l = p.serverLevel(); b.at = p.position();
            b.l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 1, .2, .2, .2, .02);
            if (b.repere || now - b.debut < REPERE) continue;
            b.repere = true; String ou;
            try { ou = fr.wecraft.rebirth.power.ShipPlace.of(b.l, p.blockPosition()).room(); } catch (RuntimeException ex) { ou = "?"; }
            Damage.event(s, "Brouillage des communications détecté · source localisée : " + ou + ".", "crit");
        }
    }
}
