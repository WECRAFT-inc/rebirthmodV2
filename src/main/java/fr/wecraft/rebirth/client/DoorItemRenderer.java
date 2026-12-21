package fr.wecraft.rebirth.client;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.door.PressureDoorItem;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Icône des portes : le vrai modèle 3D de la porte (style, taille, modèle NTM), fermé, réduit pour tenir dans une case
 * d'inventaire, en main ou posé au sol.
 */
public class DoorItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static DoorItemRenderer instance;
    private final Map<String, PressureDoorBlockEntity> previews = new HashMap<>();
    private PressureDoorRenderer doors;

    private DoorItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static DoorItemRenderer get() {
        if (instance == null) instance = new DoorItemRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof PressureDoorItem item)) return;
        String preset = stack.get(ModDataComponents.DOOR_STYLE.get());
        int w = item.w, h = item.h;
        PressureDoorBlockEntity be = previews.computeIfAbsent(w + "x" + h + "|" + preset, k -> PressureDoorBlockEntity.preview(w, h, preset));
        if (doors == null) doors = new PressureDoorRenderer(null);
        float k = 0.96f / Math.max(w, h);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(k, k, k);
        pose.translate(-w / 2f, -h / 2f, -0.5f);
        doors.render(be, 0f, pose, buffers, light, overlay);
        pose.popPose();
    }
}
