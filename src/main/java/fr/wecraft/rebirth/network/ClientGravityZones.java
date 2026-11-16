package fr.wecraft.rebirth.network;

import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.gravity.GravityZone;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Copie côté client des zones de gravité de la dimension courante (classe commune, sans code client). */
public final class ClientGravityZones {
    @Nullable
    private static volatile ResourceLocation dimension;
    private static volatile List<GravityZone> zones = List.of();

    static void update(GravityZonesPayload payload) {
        List<GravityZone> old = zones;
        dimension = payload.dimension();
        zones = List.copyOf(payload.zones());
        // Les blocs des zones ajoutées, retirées ou modifiées sont redessinés (rotation d'affichage).
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ClientHook.redraw(old, zones);
    }

    /** Isolé pour ne jamais charger de classe client sur un serveur dédié. */
    private static final class ClientHook {
        static void redraw(List<GravityZone> a, List<GravityZone> b) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.levelRenderer == null) return;
            for (List<GravityZone> l : List.of(a, b))
                for (GravityZone z : l) if (!a.contains(z) || !b.contains(z))
                    mc.levelRenderer.setBlocksDirty(z.min().getX() - 1, z.min().getY() - 1, z.min().getZ() - 1, z.max().getX() + 1, z.max().getY() + 1, z.max().getZ() + 1);
        }
    }

    @Nullable
    public static GravityZone zoneAt(ResourceLocation currentDimension, Vec3 pos) {
        if (!currentDimension.equals(dimension)) return null;
        GravityZone found = null;
        for (GravityZone z : zones) if (z.contains(pos)) found = z;
        return found;
    }

    private ClientGravityZones() {}
}
