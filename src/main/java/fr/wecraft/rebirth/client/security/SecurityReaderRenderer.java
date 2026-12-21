package fr.wecraft.rebirth.client.security;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.ntm.ObjModel;
import fr.wecraft.rebirth.security.SecurityReaderBlock;
import fr.wecraft.rebirth.security.SecurityReaderBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/**
 * Pavé à code et lecteurs (modèles de NTM Doors) posés au mur : le pavé s'éclaire en vert ou en rouge après une
 * saisie, le lecteur allume son voyant ; les voyants restent éclairés dans le noir.
 */
public class SecurityReaderRenderer implements BlockEntityRenderer<SecurityReaderBlockEntity> {
    public SecurityReaderRenderer(BlockEntityRendererProvider.Context c) {}

    /** Chiffres gravés sur les touches (centres des touches du modèle NTM, face avant vers -Z). */
    private static final String[] LABELS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK"};
    private static final float[] KX = {0.234f, 0f, -0.234f};
    private static final float[] KY = {0.629f, 0.453f, 0.277f, 0.101f};

    private static void drawKeyLabels(PoseStack pose, MultiBufferSource buffers, int light) {
        net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
        for (int i = 0; i < LABELS.length; i++) {
            String t = LABELS[i];
            pose.pushPose();
            pose.translate(KX[i % 3], KY[i / 3], -0.0635);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            float k = t.length() > 1 ? 0.0075f : 0.0095f;
            pose.scale(k, -k, k);
            font.drawInBatch(t, -font.width(t) / 2f, -3.5f, 0xFFF2F4F6, false, pose.last().pose(), buffers,
                    net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    @Override
    public void render(SecurityReaderBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction f = be.getBlockState().getValue(SecurityReaderBlock.FACING);
        boolean keypad = be.kind() == SecurityReaderBlock.Kind.KEYPAD;
        int fb = be.getLevel() == null ? 0 : be.feedback(be.getLevel().getGameTime());
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // le modèle regarde vers +Z : on l'oriente vers la face sur laquelle il est posé
        switch (f) {
            case NORTH -> pose.mulPose(Axis.YP.rotationDegrees(180));
            case EAST -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case WEST -> pose.mulPose(Axis.YP.rotationDegrees(-90));
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(90));
            default -> { }
        }
        float s = keypad ? 0.62f : 0.66f;
        pose.translate(0, -0.5 * s - 0.02, -0.5 + (keypad ? 0.0625 * s : 0));
        // le pavé NTM a ses touches vers -Z : on le retourne pour qu'elles regardent la pièce (dos contre le mur)
        if (keypad) pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(s, s, s);
        if (keypad) {
            ObjModel m = ObjModel.get("keypad.obj");
            String tex = fb > 0 ? "keypad_success.png" : fb < 0 ? "keypad_error.png" : "keypad.png";
            var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(RebirthMod.id("textures/ntm/doors/" + tex)));
            for (String g : m.groups.keySet()) m.draw(g, pose, vc, g.equals("Display") ? LightTexture.FULL_BRIGHT : light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            drawKeyLabels(pose, buffers, light);
        } else {
            ObjModel m = ObjModel.get("keycard_scanner.obj");
            var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(RebirthMod.id("textures/ntm/doors/keycard_scanner.png")));
            for (String g : m.groups.keySet()) {
                boolean lamp = g.startsWith("Light") || g.equals("Screen") || g.equals("SecurityLine");
                if (g.equals("LightGreen") && fb <= 0) continue;
                if (g.equals("LightRed") && fb >= 0) continue;
                if (g.equals("LightYellow") && fb != 0) continue;
                m.draw(g, pose, vc, lamp ? LightTexture.FULL_BRIGHT : light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
    }
}
