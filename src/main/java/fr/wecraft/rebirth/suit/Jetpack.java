package fr.wecraft.rebirth.suit;

import fr.wecraft.rebirth.health.Gear;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Jetpack porté dans l'emplacement « dos » (avec le LIFEPACK) : poussée commandée par le client, carburant côté serveur. */
public final class Jetpack {
    private Jetpack() {}

    /** Ergol brûlé par tick de poussée (mB). */
    public static final double BURN = 4.0;

    public static ItemStack stack(Player p) {
        ItemStack s = Gear.lifepack(p);
        return s.getItem() instanceof JetpackItem ? s : ItemStack.EMPTY;
    }

    public static boolean worn(Player p) { return !stack(p).isEmpty(); }

    /** Le client annonce qu'il pousse (un paquet par tick de poussée). */
    public static void thrust(ServerPlayer p, Vec3 dir) {
        ItemStack s = stack(p);
        if (s.isEmpty()) return;
        double fuel = JetpackItem.fuel(s);
        if (fuel <= 0) return;
        JetpackItem.setFuel(s, fuel - BURN);
        p.fallDistance = 0;
        boolean was = Suit.thrusting(p);
        Suit.THRUST_UNTIL.put(p.getUUID(), p.level().getGameTime() + 4);
        if (!was) Suit.broadcast(p);
        if (p.tickCount % 6 == 0) p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25f, 1.6f);
        Vec3 back = Vec3.directionFromRotation(0, p.yBodyRot).scale(-0.35);
        // la flamme est dessinée par le rendu du joueur ; ici, la traînée chaude et un peu de fumée
        if (p.tickCount % 2 == 0) p.serverLevel().sendParticles(ParticleTypes.SMALL_FLAME, p.getX() + back.x, p.getY() + 0.35, p.getZ() + back.z, 1, 0.08, 0.02, 0.08, 0.0);
        p.serverLevel().sendParticles(ParticleTypes.SMOKE, p.getX() + back.x, p.getY() + 0.2, p.getZ() + back.z, 1, 0.1, 0.05, 0.1, 0.005);
    }
}
