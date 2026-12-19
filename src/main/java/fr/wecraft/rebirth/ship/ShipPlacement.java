package fr.wecraft.rebirth.ship;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.nav.Navigation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Où le schematic du Meridian est posé dans l'espace : origine (coin 0,0,0 du schematic) en coordonnées monde.
 * Calée automatiquement (enveloppe apprise + comparaison des blocs de coque chargés) ou à la main.
 */
public final class ShipPlacement extends SavedData {
    private static final String ID = "rebirth_ship_placement";
    public boolean set;
    public int x, y, z;
    /** Part des blocs de coque témoins retrouvés lors du calage (0..1). */
    public float score;

    private static ShipPlacement cached;

    public static ShipPlacement get(MinecraftServer srv) {
        ShipPlacement p = srv.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ShipPlacement::new, ShipPlacement::load, null), ID);
        cached = p;
        return p;
    }

    /** Dernier calage connu côté serveur (sans accès au serveur). */
    @Nullable public static ShipPlacement cached() { return cached; }

    public void place(int x, int y, int z, float score) {
        this.x = x; this.y = y; this.z = z; this.score = score; this.set = true;
        setDirty();
    }

    public void clear() { set = false; setDirty(); }

    /** À bord du Meridian (dans l'espace du vaisseau), selon la forme du schematic. Null si le calage n'est pas fait. */
    @Nullable
    public static Boolean aboard(MinecraftServer srv, ServerLevel level, Vec3 p) {
        ShipHull hull = ShipHull.meridian();
        ShipPlacement pl = get(srv);
        if (hull == null || !pl.set) return null;
        if (level != Navigation.spaceLevel(srv)) return false;
        return hull.aboard(p, pl.x, pl.y, pl.z);
    }

    @Nullable
    public static AABB box(MinecraftServer srv) {
        ShipHull hull = ShipHull.meridian();
        ShipPlacement pl = get(srv);
        return hull == null || !pl.set ? null : hull.box(pl.x, pl.y, pl.z);
    }

    /** Part des témoins de coque présents (blocs non vides) pour l'origine donnée, parmi ceux des tronçons chargés. -1 : rien de chargé. */
    static float match(ServerLevel sl, ShipHull hull, int ox, int oy, int oz, int stride) {
        int seen = 0, hit = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < hull.samples.length / 3; i += stride) {
            m.set(ox + hull.samples[i * 3], oy + hull.samples[i * 3 + 1], oz + hull.samples[i * 3 + 2]);
            if (!sl.isLoaded(m)) continue;
            seen++;
            if (!sl.getBlockState(m).isAir()) hit++;
        }
        return seen < 12 ? -1 : (float) hit / seen;
    }

    /**
     * Calage automatique : part de l'enveloppe apprise (ou du point donné) et cherche autour l'origine qui retrouve
     * le plus de blocs de coque. Renvoie le score (0..1) ou -1 si trop peu du vaisseau est chargé.
     */
    public static float calibrate(MinecraftServer srv, @Nullable BlockPos guess) {
        ShipHull hull = ShipHull.meridian();
        ServerLevel sl = Navigation.spaceLevel(srv);
        if (hull == null || sl == null) return -1;
        int gx, gy, gz;
        if (guess != null) { gx = guess.getX(); gy = guess.getY(); gz = guess.getZ(); }
        else {
            AABB env = fr.wecraft.rebirth.shield.ShipEnvelope.get(srv).box();
            if (env == null) return -1;
            gx = (int) env.minX - hull.minX; gy = (int) env.minY - hull.minY; gz = (int) env.minZ - hull.minZ;
        }
        float best = -1; int bx = gx, by = gy, bz = gz;
        // grossier puis fin
        int[][] passes = guess != null ? new int[][]{{24, 4, 8}, {4, 1, 2}, {1, 1, 1}} : new int[][]{{64, 8, 16}, {8, 2, 4}, {2, 1, 1}};
        for (int[] ps : passes) {
            int r = ps[0], step = ps[1], stride = ps[2];
            int cx = bx, cy = by, cz = bz;
            for (int dx = -r; dx <= r; dx += step) for (int dy = -r; dy <= r; dy += step) for (int dz = -r; dz <= r; dz += step) {
                float s = match(sl, hull, cx + dx, cy + dy, cz + dz, stride);
                if (s > best) { best = s; bx = cx + dx; by = cy + dy; bz = cz + dz; }
            }
        }
        if (best >= 0.6f) get(srv).place(bx, by, bz, best);
        return best;
    }

    public static ShipPlacement load(CompoundTag t, HolderLookup.Provider r) {
        ShipPlacement p = new ShipPlacement();
        p.set = t.getBoolean("set"); p.x = t.getInt("x"); p.y = t.getInt("y"); p.z = t.getInt("z"); p.score = t.getFloat("score");
        return p;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putBoolean("set", set); t.putInt("x", x); t.putInt("y", y); t.putInt("z", z); t.putFloat("score", score);
        return t;
    }
}
