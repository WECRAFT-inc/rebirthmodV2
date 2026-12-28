package fr.wecraft.rebirth.client.atlas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.client.giant.GiantRenderer;
import fr.wecraft.rebirth.giant.Machines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Réacteur à fusion : la machine, et les quatre vannes de sa dalle. */
public final class ReactorHud {
    private ReactorHud() {}

    public static class Renderer extends GiantRenderer<Machines.Fusion> {
        public Renderer(BlockEntityRendererProvider.Context c) { super(c); }

        @Override
        public void render(Machines.Fusion be, float pt, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
            super.render(be, pt, pose, buf, light, overlay);
            GiantMesh body = GiantMesh.get("reactor_valve"), wheel = GiantMesh.get("reactor_wheel");
            if (be.getLevel() == null || body == null || wheel == null) return;
            var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            if (be.renderBox().distanceToSqr(cam) > 48 * 48) return;
            int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(be.facing()));
            pose.pushPose();
            pose.translate(0.5, 0, 0.5); pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot())); pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            for (int i = 0; i < 4; i++) {
                int[] v = Machines.Fusion.VALVES[i];
                pose.pushPose();
                pose.translate(v[0], 5.2f, v[1]); pose.mulPose(Axis.YP.rotationDegrees(v[2]));
                body.part(pose.last(), buf, lit, 0, -1);
                pose.translate(0, 14.6f, 0);
                wheel.part(pose.last(), buf, lit, 0, -1);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    public static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.FUSION_REACTOR.get(), Renderer::new));
    }
}
