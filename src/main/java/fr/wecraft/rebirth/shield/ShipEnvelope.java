package fr.wecraft.rebirth.shield;

import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.ShipMotion;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.ChunkEvent;

import javax.annotation.Nullable;

/**
 * Enveloppe du Meridian : boîte qui englobe tous les blocs posés dans l'espace autour du point d'ancrage, apprise au
 * fil des chargements de chunks et gardée dans la sauvegarde. Le vaisseau étant très grand, ses chunks ne sont jamais
 * tous chargés en même temps : on cumule. C'est elle qui donne la forme du bouclier.
 */
public final class ShipEnvelope extends SavedData {
    private static final String ID = "rebirth_ship_envelope";
    /** Au-delà, ce n'est plus le vaisseau (navettes Sable rangées au loin, constructions isolées). */
    private static final double MAX_DIST = 1500;

    boolean set;
    int x0, y0, z0, x1, y1, z1;

    public static ShipEnvelope get(MinecraftServer srv) {
        return srv.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ShipEnvelope::new, ShipEnvelope::load, null), ID);
    }

    @Nullable
    public AABB box() { return set ? new AABB(x0, y0, z0, x1, y1, z1) : null; }

    public void clear() { set = false; setDirty(); }

    void grow(int ax, int ay, int az, int bx, int by, int bz) {
        if (!set) { x0 = ax; y0 = ay; z0 = az; x1 = bx; y1 = by; z1 = bz; set = true; setDirty(); return; }
        int nx0 = Math.min(x0, ax), ny0 = Math.min(y0, ay), nz0 = Math.min(z0, az), nx1 = Math.max(x1, bx), ny1 = Math.max(y1, by), nz1 = Math.max(z1, bz);
        if (nx0 != x0 || ny0 != y0 || nz0 != z0 || nx1 != x1 || ny1 != y1 || nz1 != z1) {
            x0 = nx0; y0 = ny0; z0 = nz0; x1 = nx1; y1 = ny1; z1 = nz1;
            setDirty();
        }
    }

    /** Chunk chargé dans l'espace près de l'ancrage : ses sections non vides agrandissent l'enveloppe. */
    public static void onChunk(ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || !(e.getChunk() instanceof LevelChunk ch)) return;
        if (sl != Navigation.spaceLevel(sl.getServer())) return;
        scan(sl, ch);
    }

    static void scan(ServerLevel sl, LevelChunk ch) {
        Vec3 a = ShipMotion.anchor();
        int cx = ch.getPos().getMinBlockX(), cz = ch.getPos().getMinBlockZ();
        if (Math.abs(cx + 8 - a.x) > MAX_DIST || Math.abs(cz + 8 - a.z) > MAX_DIST) return;
        LevelChunkSection[] secs = ch.getSections();
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int i = 0; i < secs.length; i++) {
            if (secs[i] == null || secs[i].hasOnlyAir()) continue;
            int y = sl.getSectionYFromSectionIndex(i) << 4;
            lo = Math.min(lo, y);
            hi = Math.max(hi, y + 16);
        }
        if (lo == Integer.MAX_VALUE) return;
        get(sl.getServer()).grow(cx, lo, cz, cx + 16, hi, cz + 16);
    }

    /** Relevé immédiat de tous les chunks chargés de l'espace (à la mise en marche d'un générateur). */
    public static void scanLoaded(ServerLevel sl) {
        Vec3 a = ShipMotion.anchor();
        int r = (int) (MAX_DIST / 16), ax = (int) Math.floor(a.x) >> 4, az = (int) Math.floor(a.z) >> 4;
        for (int x = ax - r; x <= ax + r; x++) for (int z = az - r; z <= az + r; z++) {
            LevelChunk ch = sl.getChunkSource().getChunkNow(x, z);
            if (ch != null) scan(sl, ch);
        }
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putBoolean("set", set);
        t.putIntArray("box", new int[]{x0, y0, z0, x1, y1, z1});
        return t;
    }

    static ShipEnvelope load(CompoundTag t, HolderLookup.Provider r) {
        ShipEnvelope e = new ShipEnvelope();
        e.set = t.getBoolean("set");
        int[] b = t.getIntArray("box");
        if (b.length == 6) { e.x0 = b[0]; e.y0 = b[1]; e.z0 = b[2]; e.x1 = b[3]; e.y1 = b[4]; e.z1 = b[5]; }
        return e;
    }
}
