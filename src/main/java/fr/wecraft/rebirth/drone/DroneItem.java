package fr.wecraft.rebirth.drone;

import java.util.List;

import fr.wecraft.rebirth.camera.PortableCameraItem;
import fr.wecraft.rebirth.registry.ModEntities;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** Drone rangé : se pose au sol d'un clic. Garde sa batterie et le code de sa caméra. */
public class DroneItem extends Item {
    public DroneItem(Properties p) { super(p); }

    static CompoundTag tag(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
    public static float battery(ItemStack s) { CompoundTag t = tag(s); return t.contains("battery") ? t.getFloat("battery") : 1f; }

    static ItemStack of(DroneEntity d) {
        ItemStack s = new ItemStack(ModItems.DRONE.get());
        CompoundTag t = new CompoundTag();
        t.putFloat("battery", d.battery()); t.putString("camCode", d.code());
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    /** Recharge complète (borne d'un point relais). */
    public static boolean recharge(ItemStack s) {
        if (!(s.getItem() instanceof DroneItem) || battery(s) >= 0.999f) return false;
        CompoundTag t = tag(s);
        t.putFloat("battery", 1f);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getLevel().isClientSide) return InteractionResult.SUCCESS;
        ItemStack s = c.getItemInHand();
        String code = PortableCameraItem.ensureCode(s, c.getLevel().getRandom());
        DroneEntity d = new DroneEntity(ModEntities.DRONE.get(), c.getLevel());
        Vec3 at = c.getClickLocation().add(Vec3.atLowerCornerOf(c.getClickedFace().getNormal()).scale(c.getClickedFace().getAxis().isHorizontal() ? 0.5 : c.getClickedFace().getStepY() < 0 ? 0.6 : 0.01));
        d.setPos(at);
        if (!c.getLevel().noCollision(d, d.getBoundingBox())) return InteractionResult.FAIL;
        d.setYRot(c.getRotation());
        d.battery(battery(s)); d.code(code);
        c.getLevel().addFreshEntity(d);
        s.shrink(1);
        if (c.getPlayer() != null) c.getPlayer().displayClientMessage(Component.literal("Drone posé · code caméra " + code + " · clic avec la télécommande pour le lier").withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }

    @Override public boolean isBarVisible(ItemStack s) { return battery(s) < 0.999f; }
    @Override public int getBarWidth(ItemStack s) { return Math.round(13 * battery(s)); }
    @Override public int getBarColor(ItemStack s) { return battery(s) < 0.2f ? 0xFF5B5B : 0x5FD6E6; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        String code = PortableCameraItem.code(s);
        l.add(Component.literal("Batterie : " + Math.round(battery(s) * 100) + " %").withStyle(ChatFormatting.AQUA));
        l.add(Component.literal("Code caméra : " + (code.isEmpty() ? "attribué à la première pose" : code)).withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("À poser au sol, puis à piloter avec une télécommande de drone.").withStyle(ChatFormatting.DARK_GRAY));
        l.add(Component.literal("Recharge : posé près d'un point relais, ou clic sur sa borne avec le drone en main.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
