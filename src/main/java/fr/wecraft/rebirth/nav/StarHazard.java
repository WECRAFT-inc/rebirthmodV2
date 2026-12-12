package fr.wecraft.rebirth.nav;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Proximité d'une étoile : alerte à 4 rayons, alerte rouge à 2,5 rayons, zone mortelle à 1,6 rayon
 * (feu, puis explosion au bout de 5 s, navette comprise). Les positions sont celles du vaisseau / de la navette
 * dans le monde (les sous-niveaux Sable sont reprojetés).
 */
public final class StarHazard {
    public static final double WARN = 4.0, ALERT = 2.5, LETHAL = 1.6;
    private static final Map<UUID, Integer> burning = new HashMap<>();

    /** Distance à l'étoile la plus proche, en rayons d'étoile (∞ s'il n'y en a pas). */
    public static double ratio(Vec3 p) {
        return ratio(p, Navigation.placedSuns(), true);
    }

    /** framed : étoiles du système actuel, placées autour du Meridian mobile. */
    public static double ratio(Vec3 p, java.util.List<NavCatalog.Sun> suns, boolean framed) {
        double best = Double.MAX_VALUE;
        for (NavCatalog.Sun s : suns) {
            double r = Math.max(50, s.size / 2);
            Vec3 c = framed ? ShipMotion.world(s.pos) : new Vec3(s.x(), s.y(), s.z());
            best = Math.min(best, Math.sqrt(p.distanceToSqr(c)) / r);
        }
        return best;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (e.getServer().getTickCount() % 10 != 3) return;
        ServerLevel deep = Navigation.deepLevel(e.getServer());
        for (ServerLevel space : deep == null ? java.util.List.of(Navigation.spaceLevel(e.getServer())) : java.util.List.of(Navigation.spaceLevel(e.getServer()), deep))
        for (ServerPlayer p : space.players()) {
            if (p.isSpectator() || p.isCreative()) {
                burning.remove(p.getUUID());
                continue;
            }
            Vec3 pos = SableCompat.projectOut(space, p.position());
            double q = ratio(pos, Navigation.sunsFor(p), !Navigation.isDeepSpace(space));
            if (q >= LETHAL) burning.remove(p.getUUID());
            if (q < LETHAL) {
                int t = burning.merge(p.getUUID(), 10, Integer::sum);
                p.igniteForSeconds(4);
                p.hurt(p.damageSources().inFire(), 2f);
                int left = Math.max(0, 5 - t / 20);
                p.displayClientMessage(Component.translatable("star.rebirth.burning", left).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                if (t >= 100) {
                    burning.remove(p.getUUID());
                    RebirthMod.LOGGER.info("Étoile : {} désintégré à {}", p.getName().getString(), pos);
                    space.explode(null, p.getX(), p.getY(), p.getZ(), 30f, true, Level.ExplosionInteraction.TNT);
                    p.kill();
                }
            } else if (q < ALERT) {
                p.displayClientMessage(Component.translatable("star.rebirth.alert", Math.round((q - 1) * 100)).withStyle(ChatFormatting.RED), true);
                if (e.getServer().getTickCount() % 20 == 3) p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.MASTER, 1f, 1.8f);
            } else if (q < WARN) {
                p.displayClientMessage(Component.translatable("star.rebirth.warn").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    private StarHazard() {}
}
