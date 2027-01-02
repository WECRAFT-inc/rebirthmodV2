package fr.wecraft.rebirth.client.ascenseur;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.ascenseur.Ascenseur;
import fr.wecraft.rebirth.client.giant.GiantMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public class AscenseurRenderer extends EntityRenderer<Ascenseur> {
    public AscenseurRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public ResourceLocation getTextureLocation(Ascenseur e) { return RebirthMod.id("textures/giant/kit.png"); }
    @Override public void render(Ascenseur e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        GiantMesh m = GiantMesh.get("cabine_ascenseur"); if (m == null) return; ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(-e.getYRot())); ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        m.render(ps, buf, LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX(), e.getY() + 1.5, e.getZ())), 1, 0, e.tickCount + pt, (float) Math.sqrt(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(e.position()))); ps.popPose();
    }
    /** Après tous les déplacements du tick : le joueur suit le plancher, et l'image entre deux ticks suit les deux à la fois. */
    public static void apresTick(ClientTickEvent.Post ev) {
        LocalPlayer p = Minecraft.getInstance().player; if (p == null || p.level() == null || p.isPassenger() || p.isSpectator() || p.getAbilities().flying) return;
        for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(0.5, 2, 0.5), q -> q instanceof Ascenseur)) { Ascenseur a = (Ascenseur) e; if (a.dedans().contains(p)) { a.porter(p); return; } }
    }
}
