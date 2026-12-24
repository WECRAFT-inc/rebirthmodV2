package fr.wecraft.rebirth.client.giant;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Quaternionf;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.block.VivantBlockEntity;
import fr.wecraft.rebirth.blockentity.PoweredMachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Pièces mobiles des petits blocs : ventilateurs, rotors, pistons, paraboles, lignes de balayage des écrans.
 * Le bloc garde son modèle fixe ; giant/anims.json dit quel maillage « anim_… » s'ajoute pour quel état.
 */
public final class AnimatedBlocks<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private record Pose(String mesh, int x, int y) {}
    private static final Map<BlockState, Pose> POSES = new HashMap<>();
    private static final class Marche { float on, spin, last = -1; }
    private static final Map<BlockEntity, Marche> MARCHES = new WeakHashMap<>();

    private AnimatedBlocks() {}

    private static void lire() {
        try (var in = AnimatedBlocks.class.getResourceAsStream("/assets/rebirth/giant/anims.json")) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : o.entrySet()) {
                Block b = BuiltInRegistries.BLOCK.get(RebirthMod.id(e.getKey()));
                for (var v : e.getValue().getAsJsonArray()) {
                    JsonObject p = v.getAsJsonObject();
                    Pose pose = new Pose("anim_" + p.get("m").getAsString(), p.get("x").getAsInt(), p.get("y").getAsInt());
                    for (BlockState s : b.getStateDefinition().getPossibleStates()) if (va(s, p.get("si").getAsString())) POSES.put(s, pose);
                }
            }
        } catch (Exception ex) { RebirthMod.LOGGER.error("Animations de blocs illisibles : {}", ex.toString()); }
    }

    /** L'état répond-il à « facing=north,lit=true » ? */
    private static boolean va(BlockState s, String si) {
        if (si.isEmpty()) return true;
        for (String c : si.split(",")) {
            String[] kv = c.split("=");
            Property<?> p = s.getBlock().getStateDefinition().getProperty(kv[0]);
            if (p == null || !nom(s, p).equals(kv[1])) return false;
        }
        return true;
    }
    private static <V extends Comparable<V>> String nom(BlockState s, Property<V> p) { return p.getName(s.getValue(p)); }

    /** Un rendu par type d'entité de bloc concerné. */
    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        lire();
        List<BlockEntityType<?>> types = new ArrayList<>();
        for (BlockState s : POSES.keySet())
            for (BlockEntityType<?> t : BuiltInRegistries.BLOCK_ENTITY_TYPE)
                if (!types.contains(t) && t.isValid(s)) types.add(t);
        for (BlockEntityType<?> t : types) poser(e, t);
    }
    private static <B extends BlockEntity> void poser(EntityRenderersEvent.RegisterRenderers e, BlockEntityType<B> t) {
        e.registerBlockEntityRenderer(t, (BlockEntityRendererProvider.Context c) -> new AnimatedBlocks<B>());
    }

    /** Les pupitres et cuves posés avant cette version n'ont pas d'entité de bloc : elle naît ici, côté client, au chargement. */
    public static void onChunk(ChunkEvent.Load e) {
        if (!(e.getChunk() instanceof LevelChunk c) || !c.getLevel().isClientSide()) return;
        var sections = c.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(s -> s.getBlock() instanceof VivantBlockEntity.Porteur)) continue;
            int y0 = c.getMinBuildHeight() + i * 16;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                if (sections[i].getBlockState(x, y, z).getBlock() instanceof VivantBlockEntity.Porteur)
                    c.getBlockEntity(new BlockPos(c.getPos().getMinBlockX() + x, y0 + y, c.getPos().getMinBlockZ() + z), LevelChunk.EntityCreationType.IMMEDIATE);
        }
    }

    /** 1 : en marche. Sans interrupteur ni machine, l'appareil vit en permanence. */
    private static float marche(BlockEntity be, BlockState s) {
        if (be instanceof PoweredMachineBlockEntity m) return m.marche() ? 1 : 0;
        for (Property<?> p : s.getProperties())
            if (p instanceof BooleanProperty b && (p.getName().equals("lit") || p.getName().equals("powered") || p.getName().equals("active") || p.getName().equals("open")))
                return s.getValue(b) ? 1 : 0.12f;
        return 1;
    }

    @Override
    public void render(T be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState s = be.getBlockState();
        Pose q = POSES.get(s);
        GiantMesh mesh = q == null || be.getLevel() == null ? null : GiantMesh.get(q.mesh);
        if (mesh == null) return;
        float now = (be.getLevel().getGameTime() % 1_000_000L) + partial;
        Marche m = MARCHES.computeIfAbsent(be, k -> new Marche());
        float dt = m.last < 0 ? 0 : Math.max(0, Math.min(20, now - m.last)), but = marche(be, s);
        if (m.last < 0) m.on = but;
        m.last = now;
        m.on += (but - m.on) * Math.min(1, dt * 0.05f);                     // les rotors prennent leur tour, et le perdent
        m.spin = (m.spin + dt * 7.5f * m.on) % 36000f;
        BlockPos p = be.getBlockPos();
        double d = Math.sqrt(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(p.getX() + .5, p.getY() + .5, p.getZ() + .5));
        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.mulPose(new Quaternionf().rotateYXZ((float) Math.toRadians(-q.y), (float) Math.toRadians(-q.x), 0));
        pose.translate(0, -.5, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180));                         // le kit dessine la façade vers +z, le bloc vers le nord
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        // chaque bloc a sa propre phase : deux caméras voisines ne balaient pas ensemble
        mesh.render(pose, buffers, light, m.on, m.spin, now + (p.asLong() * 31 & 1023), (float) d);
        pose.popPose();
    }

    @Override public int getViewDistance() { return 56; }
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(T be) { return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(1); }

    /** Contrôle : chaque état animé doit avoir une entité de bloc et un maillage lisible. */
    public static String selfTest() {
        for (var e : POSES.entrySet()) {
            if (!e.getKey().hasBlockEntity()) return "sans entité de bloc : " + e.getKey();
            if (GiantMesh.get(e.getValue().mesh) == null) return "maillage absent : " + e.getValue().mesh;
        }
        return POSES.isEmpty() ? "aucune animation" : null;
    }
    public static int size() { return POSES.size(); }
}
