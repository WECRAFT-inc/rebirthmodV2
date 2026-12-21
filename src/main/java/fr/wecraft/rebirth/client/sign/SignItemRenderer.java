package fr.wecraft.rebirth.client.sign;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.sign.SignData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Icônes des panneaux, plaques de porte et plaques mémorielles : un exemplaire dessiné comme en jeu. */
public class SignItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static SignItemRenderer instance;
    private static final SignData SIGN = sample(SignData.Kind.DIRECTION, "Passerelle", "", 5, 2, 0);
    private static final SignData PLATE = sample(SignData.Kind.NOM, "Pièce", "Fonction", 0, 0, 1);
    private static final SignData MEMO = sample(SignData.Kind.MEMORIAL, "Nom", "Dates", 1, 0, 5);

    private SignItemRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    public static SignItemRenderer get() {
        if (instance == null) instance = new SignItemRenderer();
        return instance;
    }

    private static SignData sample(SignData.Kind k, String t, String s, int icon, int arrow, int theme) {
        SignData d = new SignData();
        d.kind = k; d.title = t; d.sub = s; d.icon = icon; d.arrow = arrow; d.theme = theme;
        return d;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        SignData d = stack.is(ModItems.MEMORIAL_PLAQUE.get()) ? MEMO : stack.is(ModItems.DOOR_PLATE.get()) ? PLATE : SIGN;
        float W = d.kind == SignData.Kind.MEMORIAL ? 0.92f : 1f, H = d.kind == SignData.Kind.MEMORIAL ? 0.72f : d.kind == SignData.Kind.NOM ? 0.4f : 0.46f;
        pose.pushPose();
        pose.translate(0.5 - W / 2, 0.5 - H / 2, 0.5);
        SignPainter.draw(pose, buffers, d, W, H, ctx == ItemDisplayContext.GUI ? LightTexture.FULL_BRIGHT : light);
        pose.popPose();
    }
}
