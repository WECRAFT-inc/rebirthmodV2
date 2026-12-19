package fr.wecraft.rebirth.ship;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Forme du Meridian tirée de son schematic (meridian-v4) : volume intérieur (coque + tout ce qu'elle enferme) en
 * cases de 4 blocs, et blocs de coque témoins pour caler le schematic sur le monde. Sert à savoir qui est « à bord »,
 * quel que soit l'aménagement des pièces. Chargé depuis le .jar, donc identique côté serveur et côté client.
 */
public final class ShipHull {
    public static final int C = 4;
    public final int w, h, l, cw, ch, cl, minX, minY, minZ;
    /** Blocs de coque (x, y, z dans le schematic). */
    public final short[] samples;
    private final byte[] bits;

    private static ShipHull meridian;
    private static boolean tried;

    private ShipHull(int w, int h, int l, int cw, int ch, int cl, int minX, int minY, int minZ, short[] samples, byte[] bits) {
        this.w = w; this.h = h; this.l = l; this.cw = cw; this.ch = ch; this.cl = cl;
        this.minX = minX; this.minY = minY; this.minZ = minZ; this.samples = samples; this.bits = bits;
    }

    @Nullable
    public static synchronized ShipHull meridian() {
        if (tried) return meridian;
        tried = true;
        try (InputStream raw = ShipHull.class.getResourceAsStream("/data/rebirth/ship/meridian_hull.bin")) {
            if (raw == null) return null;
            DataInputStream in = new DataInputStream(new GZIPInputStream(raw));
            byte[] magic = new byte[8];
            in.readFully(magic);
            int c = in.readInt(), w = in.readInt(), h = in.readInt(), l = in.readInt(), cw = in.readInt(), ch = in.readInt(), cl = in.readInt();
            if (c != C) throw new IllegalStateException("résolution " + c);
            int mx = in.readInt(), my = in.readInt(), mz = in.readInt();
            int n = in.readInt();
            short[] s = new short[n * 3];
            for (int i = 0; i < s.length; i++) s[i] = in.readShort();
            byte[] bits = new byte[(cw * ch * cl + 7) / 8];
            in.readFully(bits);
            meridian = new ShipHull(w, h, l, cw, ch, cl, mx, my, mz, s, bits);
        } catch (Exception e) {
            RebirthMod.LOGGER.warn("Forme du Meridian illisible : {}", e.toString());
        }
        return meridian;
    }

    /** Case (cx, cy, cz) du volume intérieur. */
    public boolean cell(int cx, int cy, int cz) {
        if (cx < 0 || cy < 0 || cz < 0 || cx >= cw || cy >= ch || cz >= cl) return false;
        int i = (cy * cl + cz) * cw + cx;
        return (bits[i >> 3] >> (7 - (i & 7)) & 1) != 0;
    }

    /** Point (coordonnées du schematic, en blocs) à bord, avec une marge d'une case (on est à bord sur la coque). */
    public boolean inside(double x, double y, double z, int margin) {
        int cx = Math.floorDiv((int) Math.floor(x), C), cy = Math.floorDiv((int) Math.floor(y), C), cz = Math.floorDiv((int) Math.floor(z), C);
        for (int dy = -margin; dy <= margin; dy++) for (int dz = -margin; dz <= margin; dz++) for (int dx = -margin; dx <= margin; dx++)
            if (cell(cx + dx, cy + dy, cz + dz)) return true;
        return false;
    }

    /** À bord, origine du schematic posée en (ox, oy, oz) du monde. */
    public boolean aboard(Vec3 p, int ox, int oy, int oz) {
        return inside(p.x - ox, p.y - oy, p.z - oz, 1);
    }

    public AABB box(int ox, int oy, int oz) {
        return new AABB(ox, oy, oz, ox + w, oy + h, oz + l);
    }
}
