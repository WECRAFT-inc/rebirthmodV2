package fr.wecraft.rebirth.client.damage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Panneaux de coque avariés : n'importe quel bloc peut s'ouvrir. Le revêtement (la face du bloc lui-même) pivote sur
 * sa charnière et découvre la baie technique (cartes, câbles, composant grillé) le temps de la réparation.
 */
public final class ClientPanels {
    private ClientPanels() {}

    private static final ResourceLocation INSIDE = RebirthMod.id("textures/misc/panel_inside.png");
    private static final ResourceLocation HOLE = RebirthMod.id("textures/misc/hull_hole.png");
    /** Fuites de coque : trou dessiné sur la face intérieure de la paroi (position → face). */
    private static final Map<BlockPos, Integer> HOLES = new HashMap<>();
    private static final int ANIM = 16;

    private static final class Panel {
        BlockPos pos; int face; boolean open; long changed = Long.MIN_VALUE / 2; boolean gone;
    }

    private static final Map<BlockPos, Panel> PANELS = new HashMap<>();

    public static void init() { NeoForge.EVENT_BUS.addListener(ClientPanels::onRender); }

    private static long now() { ClientLevel l = Minecraft.getInstance().level; return l == null ? 0 : l.getGameTime(); }

    public static void onSync(String json) {
        long t = now();
        Map<BlockPos, Boolean> seen = new HashMap<>();
        HOLES.clear();
        try {
            for (JsonElement e : JsonParser.parseString(json).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                BlockPos p = new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
                if (o.has("k") && "crack".equals(o.get("k").getAsString())) { if (o.get("f").getAsInt() >= 0) HOLES.put(p, o.get("f").getAsInt()); continue; }
                boolean open = o.get("o").getAsBoolean();
                Panel pn = PANELS.computeIfAbsent(p, k -> new Panel());
                pn.pos = p; pn.face = o.get("f").getAsInt(); pn.gone = false;
                if (pn.open != open) { pn.open = open; pn.changed = t; }
                seen.put(p, true);
            }
        } catch (RuntimeException ignored) {}
        // Panneau réparé : il se referme puis disparaît
        for (Panel pn : PANELS.values()) if (!seen.containsKey(pn.pos) && !pn.gone) { pn.gone = true; if (pn.open) { pn.open = false; pn.changed = t; } }
    }

    public static void clear() { PANELS.clear(); HOLES.clear(); }

    private static float progress(Panel p, float partial) {
        float k = (now() + partial - p.changed) / ANIM;
        float v = p.open ? Math.min(1, k) : Math.max(0, 1 - k);
        return v * v * (3 - 2 * v);
    }

    private static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || (PANELS.isEmpty() && HOLES.isEmpty())) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PANELS.values().removeIf(p -> p.gone && progress(p, 0) <= 0);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Panel p : PANELS.values()) {
            float k = progress(p, partial);
            if (k <= 0.001f || p.face < 0 || p.pos.distToCenterSqr(cam) > 128 * 128) continue;
            Direction f = Direction.from3DDataValue(p.face);
            BlockState st = level.getBlockState(p.pos);
            if (st.isAir()) continue;
            int light = LevelRenderer.getLightColor(level, p.pos.relative(f));
            Quaternionf q = f.getRotation();             // repère local : la face ouverte regarde +Y
            pose.pushPose();
            pose.translate(p.pos.getX() - cam.x + .5, p.pos.getY() - cam.y + .5, p.pos.getZ() - cam.z + .5);
            pose.mulPose(q);
            // baie technique (fond)
            inside(pose, buffers.getBuffer(RenderType.entityCutout(INSIDE)), light);
            // revêtement : la face du bloc lui-même, sur sa charnière
            pose.translate(0, .5, -.5);
            pose.mulPose(Axis.XP.rotationDegrees(-112 * k));
            pose.translate(0, -.5 + 0.004, .5);
            pose.mulPose(new Quaternionf(q).conjugate());
            pose.translate(-.5, -.5, -.5);
            cover(pose, buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS)), st, f, light, mc);
            pose.popPose();
        }
        for (var h : HOLES.entrySet()) {
            BlockPos hp = h.getKey();
            if (hp.distToCenterSqr(cam) > 96 * 96 || level.getBlockState(hp).isAir()) continue;
            Direction f = Direction.from3DDataValue(h.getValue());
            int light = LevelRenderer.getLightColor(level, hp.relative(f));
            pose.pushPose();
            pose.translate(hp.getX() - cam.x + .5, hp.getY() - cam.y + .5, hp.getZ() - cam.z + .5);
            pose.mulPose(f.getRotation());
            hole(pose, buffers.getBuffer(RenderType.entityCutout(HOLE)), light);
            pose.popPose();
        }
        buffers.endBatch(RenderType.entityCutout(HOLE));
        buffers.endBatch(RenderType.entityCutout(INSIDE));
        buffers.endBatch(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
    }

    private static void inside(PoseStack pose, VertexConsumer vc, int light) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float y = .5f + 0.002f, a = -.5f, b = .5f;
        float[][] v = {{a, a, 0, 0}, {a, b, 0, 1}, {b, b, 1, 1}, {b, a, 1, 0}};
        for (int i = 0; i < 4; i++) vc.addVertex(m, v[i][0], y, v[i][1]).setColor(255, 255, 255, 255).setUv(v[i][2], v[i][3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0, 1, 0);
        for (int i = 3; i >= 0; i--) vc.addVertex(m, v[i][0], y, v[i][1]).setColor(255, 255, 255, 255).setUv(v[i][2], v[i][3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0, -1, 0);
    }

    /** Trou de fuite : un seul côté, posé juste devant la face. */
    private static void hole(PoseStack pose, VertexConsumer vc, int light) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float y = .5f + 0.004f, a = -.5f, b = .5f;
        float[][] v = {{a, a, 0, 0}, {a, b, 0, 1}, {b, b, 1, 1}, {b, a, 1, 0}};
        for (int i = 0; i < 4; i++) vc.addVertex(m, v[i][0], y, v[i][1]).setColor(255, 255, 255, 255).setUv(v[i][2], v[i][3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0, 1, 0);
    }

    private static void cover(PoseStack pose, VertexConsumer vc, BlockState st, Direction f, int light, Minecraft mc) {
        BakedModel model = mc.getBlockRenderer().getBlockModel(st);
        RandomSource r = RandomSource.create(42);
        List<BakedQuad> quads = model.getQuads(st, f, r, ModelData.EMPTY, null);
        if (quads.isEmpty()) quads = model.getQuads(st, null, r, ModelData.EMPTY, null).stream().filter(b -> b.getDirection() == f).toList();
        for (BakedQuad bq : quads) vc.putBulkData(pose.last(), bq, 1f, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY);
    }
}
