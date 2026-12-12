package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity;
import fr.wecraft.rebirth.airlock.AirlockGeo;
import fr.wecraft.rebirth.airlock.AirlockKitItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Côté client du sas préfabriqué : écran de réglage, aperçu filaire avant la pose, plateforme d'ascenseur. */
public final class ClientAirlock {
    private ClientAirlock() {}

    public static void openKit(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.setScreen(new AirlockKitScreen(hand, mc.player.getItemInHand(hand)));
    }

    /** Le joueur local suit la plateforme en mouvement (le serveur fait de même pour les autres entités). */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || p.isSpectator() || p.getAbilities().flying) return;
        for (AirlockCoreBlockEntity c : AirlockCoreBlockEntity.LOADED) {
            if (c.getLevel() != mc.level || !c.liftMoving()) continue;
            double y = c.top(c.liftAt(0));
            AABB f = c.footprint();
            AABB b = p.getBoundingBox();
            if (b.maxX <= f.minX || b.minX >= f.maxX || b.maxZ <= f.minZ || b.minZ >= f.maxZ) continue;
            if (b.minY < y - 0.7 || b.minY > y + 1.1) continue;
            if (b.minY < y + 0.05 || p.getDeltaMovement().y <= 0) {
                p.setPos(p.getX(), y, p.getZ());
                p.setDeltaMovement(p.getDeltaMovement().x, 0, p.getDeltaMovement().z);
                p.setOnGround(true);
                p.fallDistance = 0;
            }
        }
    }

    /** Aperçu filaire du sas que le kit en main construirait. */
    public static void preview(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        ItemStack st = p.getMainHandItem();
        if (!(st.getItem() instanceof AirlockKitItem)) st = p.getOffhandItem();
        if (!(st.getItem() instanceof AirlockKitItem)) return;
        HitResult hr = mc.hitResult;
        if (!(hr instanceof BlockHitResult bh) || hr.getType() != HitResult.Type.BLOCK) return;
        AirlockGeo g = AirlockKitItem.geo(st, bh.getBlockPos(), bh.getDirection(), p);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, vc, g.box().inflate(0.02), 1f, 0.8f, 0.2f, 1f);
        LevelRenderer.renderLineBox(pose, vc, g.interiorBox().deflate(0.02), 0.3f, 0.9f, 1f, 0.8f);
        pose.popPose();
        buf.endBatch(RenderType.lines());
    }
}
