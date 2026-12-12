package fr.wecraft.rebirth.airlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Géométrie d'un sas : une boîte de (w+2)×(h+2)×(d+2) cases, repérée par un coin {@code base} et trois directions :
 * {@code across} (largeur, indice i), {@code rise} (hauteur, j) et {@code depth} (profondeur, k). L'intérieur va de 1
 * à w / h / d ; la couche k = 0 est la paroi d'entrée, posée à la place du mur cliqué.
 */
public record AirlockGeo(BlockPos base, Direction across, Direction rise, Direction depth, int w, int h, int d, AirlockShape shape) {

    public int W() { return w + 2; }
    public int H() { return h + 2; }
    public int D() { return d + 2; }

    public BlockPos cell(int i, int j, int k) {
        return base.relative(across, i).relative(rise, j).relative(depth, k);
    }

    /** Coordonnées (i, j, k) d'une position, ou null si hors de la boîte. */
    public int[] local(BlockPos p) {
        BlockPos q = p.subtract(base);
        int i = dot(q, across), j = dot(q, rise), k = dot(q, depth);
        if (i < 0 || j < 0 || k < 0 || i >= W() || j >= H() || k >= D()) return null;
        return new int[]{i, j, k};
    }

    private static int dot(BlockPos q, Direction d) {
        return q.getX() * d.getStepX() + q.getY() * d.getStepY() + q.getZ() * d.getStepZ();
    }

    public boolean interior(int i, int j, int k) {
        return i >= 1 && i <= w && j >= 1 && j <= h && k >= 1 && k <= d && !shape.solid(i, j, w, h);
    }

    public AABB box() {
        return new AABB(cell(0, 0, 0)).minmax(new AABB(cell(W() - 1, H() - 1, D() - 1)));
    }

    public AABB interiorBox() {
        return new AABB(cell(1, 1, 1)).minmax(new AABB(cell(w, h, d)));
    }

    public List<BlockPos> interiorCells() {
        List<BlockPos> l = new ArrayList<>();
        for (int k = 1; k <= d; k++) for (int j = 1; j <= h; j++) for (int i = 1; i <= w; i++) if (interior(i, j, k)) l.add(cell(i, j, k));
        return l;
    }

    /* ------------------------------------------------------------ faces */

    /** Les six faces : 0 entrée (k=0), 1 fond (k=D-1), 2 gauche (i=0), 3 droite (i=W-1), 4 bas (j=0), 5 haut (j=H-1). */
    public Direction normal(int face) {
        return switch (face) {
            case 0 -> depth.getOpposite();
            case 1 -> depth;
            case 2 -> across.getOpposite();
            case 3 -> across;
            case 4 -> rise.getOpposite();
            default -> rise;
        };
    }

    /** Faces qui contiennent la case (i, j, k). */
    public List<Integer> facesOf(int i, int j, int k) {
        List<Integer> f = new ArrayList<>();
        if (k == 0) f.add(0);
        if (k == D() - 1) f.add(1);
        if (i == 0) f.add(2);
        if (i == W() - 1) f.add(3);
        if (j == 0) f.add(4);
        if (j == H() - 1) f.add(5);
        return f;
    }

    /** Cases d'ouverture d'une face : le rectangle intérieur (sans le cadre). */
    public List<BlockPos> faceRect(int face) {
        List<BlockPos> l = new ArrayList<>();
        switch (face) {
            case 0, 1 -> { int k = face == 0 ? 0 : D() - 1; for (int i = 1; i <= w; i++) for (int j = 1; j <= h; j++) l.add(cell(i, j, k)); }
            case 2, 3 -> { int i = face == 2 ? 0 : W() - 1; for (int j = 1; j <= h; j++) for (int k = 1; k <= d; k++) l.add(cell(i, j, k)); }
            default -> { int j = face == 4 ? 0 : H() - 1; for (int i = 1; i <= w; i++) for (int k = 1; k <= d; k++) l.add(cell(i, j, k)); }
        }
        return l;
    }

    /** Cases intérieures collées à une face (le plancher d'un ascenseur). */
    public List<BlockPos> layerAgainst(int face) {
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos p : faceRect(face)) {
            BlockPos q = p.relative(normal(face).getOpposite());
            int[] c = local(q);
            if (c != null && interior(c[0], c[1], c[2])) l.add(q);
        }
        return l;
    }

    /** Nombre de couches intérieures entre une face et la face opposée. */
    public int span(int face) {
        return face <= 1 ? d : face <= 3 ? w : h;
    }

    /* ------------------------------------------------------------ pose */

    /**
     * Sas posé depuis un clic : il s'enfonce derrière la face cliquée (la couche cliquée devient la paroi d'entrée),
     * centré sur le bloc visé. Contre un mur, le plancher intérieur est au niveau des pieds du joueur.
     */
    public static AirlockGeo place(BlockPos clicked, Direction face, Player p, int w, int h, int d, AirlockShape shape) {
        Direction depth = face.getOpposite();
        Direction across, rise;
        BlockPos base;
        if (depth.getAxis().isHorizontal()) {
            across = depth.getClockWise();
            rise = Direction.UP;
            int feet = p.blockPosition().getY();
            int floor = Math.abs(clicked.getY() - feet) <= 2 ? feet : clicked.getY();
            base = new BlockPos(clicked.getX(), floor - 1, clicked.getZ()).relative(across, -((w + 1) / 2));
        } else {
            Direction look = p.getDirection();
            across = look.getClockWise();
            rise = look;
            base = clicked.relative(across, -((w + 1) / 2)).relative(rise, -((h + 1) / 2));
        }
        return new AirlockGeo(base, across, rise, depth, w, h, d, shape);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.put("base", NbtUtils.writeBlockPos(base));
        t.putString("across", across.getName());
        t.putString("rise", rise.getName());
        t.putString("depth", depth.getName());
        t.putInt("w", w); t.putInt("h", h); t.putInt("d", d);
        t.putInt("shape", shape.ordinal());
        return t;
    }

    public static AirlockGeo load(CompoundTag t) {
        if (!t.contains("w")) return null;
        Direction a = Direction.byName(t.getString("across")), r = Direction.byName(t.getString("rise")), dp = Direction.byName(t.getString("depth"));
        if (a == null || r == null || dp == null) return null;
        return new AirlockGeo(NbtUtils.readBlockPos(t, "base").orElse(BlockPos.ZERO), a, r, dp, t.getInt("w"), t.getInt("h"), t.getInt("d"), AirlockShape.byIndex(t.getInt("shape")));
    }
}
