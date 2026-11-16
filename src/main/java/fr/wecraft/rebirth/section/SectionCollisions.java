package fr.wecraft.rebirth.section;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Formes de collision projetées des sections : pour une boîte du monde, renvoie les formes des blocs de stockage
 * correspondants, pivotées et replacées dans le vaisseau. Ajoutées aux collisions vanilla par mixin sur Level.
 */
public final class SectionCollisions {

    /** Une section vue depuis un côté (serveur : niveau de stockage ; client : copie synchronisée). */
    private record View(Section section, BlockGetter getter) {}

    private static List<View> views(Level level) {
        List<View> out = new ArrayList<>();
        if (level.isClientSide()) {
            for (ClientSections.Entry e : ClientSections.all()) {
                if (e.section.dimension.equals(level.dimension())) out.add(new View(e.section, new SectionBlockGetter(e)));
            }
        } else {
            SectionManager m = SectionManager.current();
            MinecraftServer server = level.getServer();
            if (m == null || server == null) return out;
            ServerLevel storage = server.getLevel(SectionManager.STORAGE);
            if (storage == null) return out;
            for (Section s : m.all()) if (s.dimension.equals(level.dimension())) out.add(new View(s, storage));
        }
        return out;
    }

    public static boolean any(Level level) {
        if (level.isClientSide()) return !ClientSections.all().isEmpty();
        SectionManager m = SectionManager.current();
        return m != null && !m.all().isEmpty();
    }

    public static List<VoxelShape> shapes(Level level, @Nullable Entity entity, AABB box) {
        if (!any(level)) return List.of();
        List<VoxelShape> out = null;
        for (View v : views(level)) {
            Section s = v.section();
            if (!s.worldBox().intersects(box)) continue;
            int x0 = Math.max(s.worldMin.getX(), Mth.floor(box.minX - 1.0E-7) - 1);
            int y0 = Math.max(s.worldMin.getY(), Mth.floor(box.minY - 1.0E-7) - 1);
            int z0 = Math.max(s.worldMin.getZ(), Mth.floor(box.minZ - 1.0E-7) - 1);
            int x1 = Math.min(s.worldMax.getX(), Mth.floor(box.maxX + 1.0E-7) + 1);
            int y1 = Math.min(s.worldMax.getY(), Mth.floor(box.maxY + 1.0E-7) + 1);
            int z1 = Math.min(s.worldMax.getZ(), Mth.floor(box.maxZ + 1.0E-7) + 1);
            BlockPos.MutableBlockPos wp = new BlockPos.MutableBlockPos();
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        wp.set(x, y, z);
                        BlockPos sp = s.worldToStorage(wp);
                        BlockState state = v.getter().getBlockState(sp);
                        if (state.isAir()) continue;
                        VoxelShape shape = state.getCollisionShape(v.getter(), sp, CollisionContext.empty());
                        if (shape.isEmpty()) continue;
                        VoxelShape placed = s.transform.rotateShapeCached(shape).move(x, y, z);
                        if (!placed.bounds().intersects(box)) continue;
                        if (out == null) out = new ArrayList<>();
                        out.add(placed);
                    }
                }
            }
        }
        return out == null ? List.of() : out;
    }

    /** Vrai si la boîte touche au moins un bloc projeté (anti-« vol » du serveur). */
    public static boolean touchesProjectedBlock(Level level, AABB box) {
        return !shapes(level, null, box).isEmpty();
    }

    /** Section dont le volume monde contient la position, ou null. */
    @Nullable
    public static Section sectionAt(Level level, BlockPos worldPos) {
        if (level.isClientSide()) {
            for (ClientSections.Entry e : ClientSections.all()) {
                if (e.section.dimension.equals(level.dimension()) && e.section.containsWorld(worldPos)) return e.section;
            }
            return null;
        }
        SectionManager m = SectionManager.current();
        if (m == null) return null;
        for (Section s : m.all()) if (s.dimension.equals(level.dimension()) && s.containsWorld(worldPos)) return s;
        return null;
    }

    private SectionCollisions() {}
}
