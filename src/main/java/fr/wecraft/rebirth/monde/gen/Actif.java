package fr.wecraft.rebirth.monde.gen;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.TreeMap;

/**
 * Une grande forme toute faite (arbre, corail, cristal, arche, ruine) : colonnes de blocs codées par suites. Écrite par tools/mondes/actifs.py.
 * Elle se pose par morceaux, tronçon par tronçon : sa taille n'a pas de limite.
 */
public final class Actif {
    final String nom; final String[] palette; final int ox, oy, oz, dx, dy, dz, rayon;
    private final int[] debut; private final short[] y0; private final short[] pal; private final byte[] lon;

    Actif(String nom, byte[] b) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b)); this.nom = nom;
        if (in.readInt() != 0x41435431) throw new IOException("actif illisible : " + nom);
        palette = new String[in.readUnsignedShort()]; for (int i = 0; i < palette.length; i++) palette[i] = in.readUTF();
        ox = in.readShort(); oy = in.readShort(); oz = in.readShort(); dx = in.readUnsignedShort(); dy = in.readUnsignedShort(); dz = in.readUnsignedShort();
        int n = in.readInt(); debut = new int[dx * dz + 1]; y0 = new short[n]; pal = new short[n]; lon = new byte[n];
        for (int i = 0; i < dx * dz; i++) debut[i + 1] = debut[i] + in.readUnsignedByte();
        for (int i = 0; i < n; i++) y0[i] = (short) in.readUnsignedByte();
        for (int i = 0; i < n; i++) lon[i] = in.readByte();
        boolean large = palette.length > 255; for (int i = 0; i < n; i++) pal[i] = (short) (large ? in.readUnsignedShort() : in.readUnsignedByte());
        rayon = Math.max(Math.max(-ox, ox + dx - 1), Math.max(-oz, oz + dz - 1)) + 1;
    }

    interface Pose { void bloc(int x, int y, int z, int etat); }

    /** Blocs de la forme posée en (ax, ay, az), tournée de t quarts de tour (miroir si m), dans le carré de seize cases du tronçon. */
    void poser(int ax, int ay, int az, int t, boolean m, int[] etats, int x0, int z0, Pose p) {
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = x - ax, v = z - az, lx, lz;
            switch (t) { case 1 -> { lx = v; lz = -u; } case 2 -> { lx = -u; lz = -v; } case 3 -> { lx = -v; lz = u; } default -> { lx = u; lz = v; } }
            if (m) lx = -lx;
            lx -= ox; lz -= oz; if (lx < 0 || lz < 0 || lx >= dx || lz >= dz) continue;
            int c = lx * dz + lz;
            for (int i = debut[c]; i < debut[c + 1]; i++) { int e = etats[pal[i]], y = ay + oy + y0[i], n = lon[i] & 255; for (int k = 0; k < n; k++) p.bloc(x, y + k, z, e); }
        }
    }

    /** Colonnes de la forme qui touchent terre : pour chacune, sa case la plus basse. Sert à prolonger les pieds d'un géant posé dans une pente. */
    void pieds(int ax, int ay, int az, int t, boolean m, int[] etats, int x0, int z0, Pose p) {
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int u = x - ax, v = z - az, lx, lz;
            switch (t) { case 1 -> { lx = v; lz = -u; } case 2 -> { lx = -u; lz = -v; } case 3 -> { lx = -v; lz = u; } default -> { lx = u; lz = v; } }
            if (m) lx = -lx;
            lx -= ox; lz -= oz; if (lx < 0 || lz < 0 || lx >= dx || lz >= dz) continue; int i = debut[lx * dz + lz]; if (i < debut[lx * dz + lz + 1] && oy + y0[i] <= 0) p.bloc(x, ay + oy + y0[i], z, etats[pal[i]]);
        }
    }

    /* ---------------- états tournés */
    private static final String[] COTES = {"north", "east", "south", "west"};
    private static String cote(String s, int t, boolean m) { for (int i = 0; i < 4; i++) if (COTES[i].equals(s)) { int k = m && i % 2 == 1 ? 4 - i : i; return COTES[(k + t) % 4]; } return s; }
    /** L'état après miroir (est et ouest échangés) puis t quarts de tour dans le sens des aiguilles. */
    static String tourner(String e, int t, boolean m) {
        int c = e.indexOf('['); if (c < 0 || t == 0 && !m) return e;
        TreeMap<String, String> r = new TreeMap<>();
        for (String kv : e.substring(c + 1, e.length() - 1).split(",")) {
            int q = kv.indexOf('='); String k = kv.substring(0, q), v = kv.substring(q + 1);
            switch (k) {
                case "facing" -> v = cote(v, t, m);
                case "vers" -> { StringBuilder w = new StringBuilder(); int x = 0, z = 0; if (!v.equals("rien")) for (char q1 : v.toCharArray()) switch (q1) { case 'n' -> z = -1; case 's' -> z = 1; case 'e' -> x = 1; case 'o' -> x = -1; default -> w.append(q1); } if (m) x = -x; for (int i = 0; i < t; i++) { int k1 = x; x = -z; z = k1; } if (z != 0) w.append(z < 0 ? 'n' : 's'); if (x != 0) w.append(x < 0 ? 'o' : 'e'); if (w.length() > 0) v = w.toString(); }
                case "axis" -> { if (t % 2 == 1) v = v.equals("x") ? "z" : v.equals("z") ? "x" : v; }
                case "north", "east", "south", "west" -> k = cote(k, t, m);
                case "rotation" -> { int n = Integer.parseInt(v); if (m) n = (16 - n) % 16; v = String.valueOf((n + 4 * t) % 16); }
                case "shape" -> { if (m) v = v.endsWith("left") ? v.replace("left", "right") : v.replace("right", "left"); }
                default -> {}
            }
            r.put(k, v);
        }
        StringBuilder b = new StringBuilder(e.substring(0, c)).append('['); boolean f = true;
        for (var x : r.entrySet()) { if (!f) b.append(','); f = false; b.append(x.getKey()).append('=').append(x.getValue()); }
        return b.append(']').toString();
    }
}
