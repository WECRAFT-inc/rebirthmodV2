package fr.wecraft.rebirth.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.compat.sable.SableEject;
import fr.wecraft.rebirth.registry.ModFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Carburant des navettes (Create Aeronautics, moteur Sable). Une navette posée ne décolle qu'avec du méthane liquide ou de l'ergol dans un
 * réservoir à bord ; le décollage en brûle une quantité fixe. En vol, elle ne consomme plus rien : on ne tombe jamais en panne sèche dans l'espace.
 *
 * Posée : quelque chose de solide sous elle, et immobile trois secondes. Décoller : ne plus rien avoir sous elle sans être en train de tomber.
 */
public final class Navettes {
    private Navettes() {}
    private static final AABB PARTOUT = new AABB(-3.0e7, -2048, -3.0e7, 3.0e7, 4096, 3.0e7);
    private static final int PAS = 2;

    private static final class Etat { boolean posee; int calme; long dit, vu; }
    private static final Map<UUID, Etat> ETATS = new HashMap<>();

    public static void onTick(ServerTickEvent.Post e) {
        var s = e.getServer(); int t = s.getTickCount();
        if (t % PAS != 0 || !RebirthConfig.NAVETTE_CARBURANT.get() || !SableCompat.available() || !SableEject.lisible()) return;
        for (ServerLevel l : s.getAllLevels()) {
            if (l.players().isEmpty()) continue;
            for (Object n : SableCompat.intersecting(l, PARTOUT)) suivre(l, n, t);
        }
        if (t % 1200 == 0) ETATS.values().removeIf(x -> t - x.vu > 1200);
    }

    private static void suivre(ServerLevel l, Object n, int t) {
        UUID id = SableCompat.id(n); AABB b = SableCompat.bounds(n); Vec3 v = SableEject.velocityOf(n);
        if (id == null || b == null || v == null || SableEject.ejected(id)) return;   // une pièce éjectée n'est pas une navette
        Etat x = ETATS.computeIfAbsent(id, k -> new Etat()); x.vu = t;
        boolean sol = sol(l, b);
        if (!x.posee) {
            x.calme = sol && v.lengthSqr() < 0.16 ? x.calme + PAS : 0;
            if (x.calme >= 60) { x.posee = true; x.calme = 0; }
            return;
        }
        if (sol) return;
        boolean pesanteur = gravite(l, b);
        if (pesanteur && v.y < -0.5) { x.posee = false; return; }   // elle tombe : ce n'est pas un décollage
        int faut = RebirthConfig.NAVETTE_DECOLLAGE_MB.get();
        if (faut <= 0 || pomper(l, n, faut, true) >= faut) {
            if (faut > 0) pomper(l, n, faut, false);
            x.posee = false;
            dire(l, b, Component.literal("Décollage : " + seaux(faut) + " de carburant brûlés, " + seaux(pomper(l, n, Integer.MAX_VALUE / 4, true)) + " à bord.").withStyle(ChatFormatting.AQUA));
            return;
        }
        SableEject.pushSub(n, new Vec3(-v.x * 0.9, -v.y - 1.5, -v.z * 0.9), Vec3.ZERO);   // les moteurs calent, elle se repose
        if (t - x.dit > 50) {
            x.dit = t; Vec3 c = b.getCenter(); l.playSound(null, c.x, c.y, c.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.2f, .5f);
            dire(l, b, Component.literal("Pas assez de carburant : il faut " + seaux(faut) + " de méthane liquide ou d'ergol dans un réservoir de la navette pour décoller.").withStyle(ChatFormatting.RED));
        }
    }

    private static String seaux(int mb) { double n = mb / 1000.0; return n == Math.rint(n) ? (int) n + (n > 1 ? " seaux" : " seau") : String.format(java.util.Locale.FRANCE, "%.1f seaux", n); }
    private static void dire(ServerLevel l, AABB b, Component c) { for (ServerPlayer p : l.getEntitiesOfClass(ServerPlayer.class, b.inflate(4))) p.displayClientMessage(c, true); }
    private static boolean gravite(ServerLevel l, AABB b) { double g = fr.wecraft.rebirth.compat.sable.SableGravity.baseGravity(l); return Double.isNaN(g) || g > 0.05 || fr.wecraft.rebirth.compat.sable.SableGravity.pull(l, b.getCenter()) > 0.05; }

    /** Quelque chose de solide sous la navette, à moins d'un bloc ? */
    static boolean sol(ServerLevel l, AABB b) {
        int x0 = (int) Math.floor(b.minX), x1 = (int) Math.floor(b.maxX), z0 = (int) Math.floor(b.minZ), z1 = (int) Math.floor(b.maxZ), y1 = (int) Math.floor(b.minY + 0.3), y0 = (int) Math.floor(b.minY - 1);
        if (x1 - x0 > 160 || z1 - z0 > 160) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = y1; y >= y0; y--) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            p.set(x, y, z); if (!l.isLoaded(p)) continue;
            var f = l.getBlockState(p).getCollisionShape(l, p);
            if (!f.isEmpty() && y + f.max(Direction.Axis.Y) > b.minY - 1) return true;
        }
        return false;
    }

    /** Prend jusqu'à {@code mb} de carburant dans les réservoirs de la navette ({@code sim} : compte seulement). */
    public static int pomper(ServerLevel l, Object navette, int mb, boolean sim) {
        int reste = mb; Set<IFluidHandler> vus = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Direction> cotes = new ArrayList<>(List.of(Direction.values())); cotes.add(0, null);
        for (BlockEntity be : SableEject.blockEntities(navette)) for (Direction d : cotes) {
            IFluidHandler h = l.getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), be.getBlockState(), be, d);
            if (h == null || !vus.add(h)) continue;
            for (ModFluids.Entry f : new ModFluids.Entry[]{ModFluids.ERGOL, ModFluids.LIQUID_METHANE}) {
                FluidStack got = h.drain(f.stack(reste), sim ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE); reste -= got.getAmount();
                if (reste <= 0) return mb;
            }
        }
        return mb - reste;
    }
}
