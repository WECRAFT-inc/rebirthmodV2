package fr.wecraft.rebirth.client;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.section.ClientSections;
import fr.wecraft.rebirth.section.Section;
import fr.wecraft.rebirth.section.SectionBlockGetter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Rendu des sections pivotées : le contenu (synchronisé) est compilé en maillages statiques dans le repère local,
 * puis dessiné avec la rotation de la section, au bon endroit du vaisseau.
 * La lumière est lue dans le vaisseau, à la position monde de chaque bloc.
 */
public final class SectionRenderer {
    private static final int REBUILD_LIGHT_TICKS = 100;

    private static final class Mesh {
        final Map<RenderType, VertexBuffer> buffers = new IdentityHashMap<>();
        int version = -1;
        long builtAt;

        void close() {
            buffers.values().forEach(VertexBuffer::close);
            buffers.clear();
        }
    }

    private static final Map<Integer, Mesh> MESHES = new HashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SectionRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ClientSections.clear();
            MESHES.values().forEach(Mesh::close);
            MESHES.clear();
        });
    }

    private static void onRenderStage(RenderLevelStageEvent event) {
        RenderType layer = layerFor(event.getStage());
        if (layer == null) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        if (layer == RenderType.solid()) rebuildIfNeeded(level);
        if (layer == RenderType.translucent()) renderOutline(event, level);

        Vec3 cam = event.getCamera().getPosition();
        for (ClientSections.Entry entry : ClientSections.inDimension(level.dimension())) {
            Mesh mesh = MESHES.get(entry.section.id);
            if (mesh == null) continue;
            VertexBuffer vb = mesh.buffers.get(layer);
            if (vb == null) continue;
            Matrix4f mv = new Matrix4f(event.getModelViewMatrix()).mul(sectionMatrix(entry.section, cam));
            layer.setupRenderState();
            vb.bind();
            vb.drawWithShader(mv, event.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            layer.clearRenderState();
        }
    }

    private static VertexBuffer outlineBuffer;

    /** Contour de sélection du bloc projeté visé (forme pivotée). */
    private static void renderOutline(RenderLevelStageEvent event, ClientLevel level) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
                || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        ClientSections.Entry entry = ClientProjection.entryAt(hit.getBlockPos());
        if (entry == null) return;
        Section s = entry.section;
        BlockPos sp = s.worldToStorage(hit.getBlockPos());
        BlockState state = entry.stateAtStorage(sp);
        if (state.isAir()) return;
        net.minecraft.world.phys.shapes.VoxelShape shape = s.transform.rotateShape(
                state.getShape(new SectionBlockGetter(entry), sp, net.minecraft.world.phys.shapes.CollisionContext.of(mc.player)));
        if (shape.isEmpty()) return;

        Vec3 cam = event.getCamera().getPosition();
        BlockPos wp = hit.getBlockPos();
        float ox = (float) (wp.getX() - cam.x), oy = (float) (wp.getY() - cam.y), oz = (float) (wp.getZ() - cam.z);
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(4096)) {
            BufferBuilder lines = new BufferBuilder(bytes, VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
            shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
                float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
                float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 1.0E-6F) return;
                dx /= len; dy /= len; dz /= len;
                lines.addVertex(ox + (float) x1, oy + (float) y1, oz + (float) z1).setColor(0, 0, 0, 0.4F).setNormal(dx, dy, dz);
                lines.addVertex(ox + (float) x2, oy + (float) y2, oz + (float) z2).setColor(0, 0, 0, 0.4F).setNormal(dx, dy, dz);
            });
            MeshData data = lines.build();
            if (data == null) return;
            if (outlineBuffer == null) outlineBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            RenderType type = RenderType.lines();
            type.setupRenderState();
            outlineBuffer.bind();
            outlineBuffer.upload(data);
            outlineBuffer.drawWithShader(new Matrix4f(event.getModelViewMatrix()), event.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            type.clearRenderState();
        }
    }

    @Nullable
    private static RenderType layerFor(RenderLevelStageEvent.Stage stage) {
        if (stage == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) return RenderType.solid();
        if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS) return RenderType.cutoutMipped();
        if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return RenderType.cutout();
        if (stage == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return RenderType.translucent();
        if (stage == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) return RenderType.tripwire();
        return null;
    }

    /** Repère local (coin du volume de stockage) → monde, relatif à la caméra. */
    private static Matrix4f sectionMatrix(Section s, Vec3 cam) {
        Vec3 c = s.storageToWorld(new Vec3(s.storageOrigin.getX() + s.sx / 2.0, s.storageOrigin.getY() + s.sy / 2.0,
                s.storageOrigin.getZ() + s.sz / 2.0));
        Matrix4f m = new Matrix4f().translation((float) (c.x - cam.x), (float) (c.y - cam.y), (float) (c.z - cam.z));
        m.mul(new Matrix4f(s.transform.matrix()));
        m.translate(-s.sx / 2.0f, -s.sy / 2.0f, -s.sz / 2.0f);
        return m;
    }

    private static void rebuildIfNeeded(ClientLevel level) {
        // Libère les maillages des sections disparues
        Iterator<Map.Entry<Integer, Mesh>> it = MESHES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Mesh> e = it.next();
            ClientSections.Entry entry = ClientSections.get(e.getKey());
            if (entry == null || !entry.section.dimension.equals(level.dimension())) {
                e.getValue().close();
                it.remove();
            }
        }
        long now = level.getGameTime();
        for (ClientSections.Entry entry : ClientSections.inDimension(level.dimension())) {
            Mesh mesh = MESHES.computeIfAbsent(entry.section.id, k -> new Mesh());
            if (mesh.version != entry.version || now - mesh.builtAt > REBUILD_LIGHT_TICKS) {
                build(mesh, entry, level);
                mesh.version = entry.version;
                mesh.builtAt = now;
            }
        }
    }

    private static void build(Mesh mesh, ClientSections.Entry entry, ClientLevel level) {
        mesh.close();
        Section s = entry.section;
        RenderGetter getter = new RenderGetter(entry, level);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create();
        Map<RenderType, ByteBufferBuilder> memory = new IdentityHashMap<>();
        Map<RenderType, BufferBuilder> builders = new IdentityHashMap<>();
        PoseStack pose = new PoseStack();

        for (int y = 0; y < s.sy; y++) {
            for (int z = 0; z < s.sz; z++) {
                for (int x = 0; x < s.sx; x++) {
                    BlockState state = entry.states[s.index(x, y, z)];
                    if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) continue;
                    BlockPos sp = s.storageOrigin.offset(x, y, z);
                    try {
                        BakedModel model = dispatcher.getBlockModel(state);
                        ModelData data = model.getModelData(getter, sp, state, ModelData.EMPTY);
                        random.setSeed(state.getSeed(sp));
                        for (RenderType type : model.getRenderTypes(state, random, data)) {
                            BufferBuilder builder = builders.computeIfAbsent(type, t -> {
                                ByteBufferBuilder bytes = new ByteBufferBuilder(t.bufferSize());
                                memory.put(t, bytes);
                                return new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
                            });
                            pose.pushPose();
                            pose.translate(x, y, z);
                            dispatcher.renderBatched(state, sp, getter, pose, builder, true, random, data, type);
                            pose.popPose();
                        }
                    } catch (Throwable t) {
                        RebirthMod.LOGGER.debug("Rendu impossible pour {} dans la section {}", state, s.name, t);
                    }
                }
            }
        }

        for (Map.Entry<RenderType, BufferBuilder> e : builders.entrySet()) {
            MeshData data = e.getValue().build();
            if (data != null) {
                VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
                vb.bind();
                vb.upload(data);
                VertexBuffer.unbind();
                mesh.buffers.put(e.getKey(), vb);
            }
        }
        memory.values().forEach(ByteBufferBuilder::close);
    }

    /** Vue de rendu : blocs de la section, lumière et teintes lues dans le vaisseau à la position monde. */
    private static final class RenderGetter extends SectionBlockGetter implements BlockAndTintGetter {
        private final ClientLevel level;

        RenderGetter(ClientSections.Entry entry, ClientLevel level) {
            super(entry);
            this.level = level;
        }

        private BlockPos world(BlockPos storagePos) {
            return entry.section.storageToWorld(storagePos);
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return level.getBrightness(layer, world(pos));
        }

        @Override
        public int getRawBrightness(BlockPos pos, int amount) {
            return level.getRawBrightness(world(pos), amount);
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return level.getBlockTint(world(pos), resolver);
        }
    }

    private SectionRenderer() {}
}
