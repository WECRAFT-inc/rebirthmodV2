package fr.wecraft.rebirth.coroner;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Housse mortuaire. Vide : clic droit sur un corps pour l'y placer. Pleine : se range dans un tiroir de morgue ;
 * clic droit en l'air : le coroner établit le rapport (identité, heure, cause, pathologies) ; accroupi sur le sol :
 * sortir le corps (autopsie, restitution des affaires). Éjectée par un sas, c'est une sépulture spatiale.
 */
public class BodyBagItem extends Item {
    public BodyBagItem(Properties p) { super(p); }

    public static boolean full(ItemStack s) { return s.has(DataComponents.CUSTOM_DATA) && s.get(DataComponents.CUSTOM_DATA).copyTag().contains("name"); }
    static CompoundTag data(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    static ItemStack pack(CorpseEntity c) {
        ItemStack bag = new ItemStack(fr.wecraft.rebirth.registry.ModItems.BODY_BAG.get());
        CompoundTag t = new CompoundTag();
        t.putString("name", c.name());
        c.skin().ifPresent(u -> t.putUUID("skin", u));
        t.putString("cause", c.cause); t.putString("diseases", c.diseases); t.putLong("t", c.diedAt);
        t.put("autopsy", c.autopsy);
        bag.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < c.items.getContainerSize(); i++) if (!c.items.getItem(i).isEmpty()) l.add(c.items.getItem(i).copy());
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(l));
        bag.set(DataComponents.CUSTOM_NAME, Component.literal("Housse mortuaire · " + c.name()).withStyle(s -> s.withItalic(false)));
        return bag;
    }

    public static String name(ItemStack s) { return data(s).getString("name"); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!full(s)) return InteractionResultHolder.pass(s);
        if (!level.isClientSide) {
            CompoundTag t = data(s);
            if (!t.getBoolean("report")) {
                ItemStack rep = Coroner.report(t, fr.wecraft.rebirth.identity.Identity.shipName((net.minecraft.server.level.ServerPlayer) player));
                if (!player.getInventory().add(rep)) player.drop(rep, false);
                t.putBoolean("report", true);
                s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                player.displayClientMessage(Component.literal("Rapport du coroner établi.").withStyle(ChatFormatting.AQUA), true);
            } else player.displayClientMessage(Component.literal("Rapport déjà établi pour ce corps.").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        ItemStack s = ctx.getItemInHand();
        Player p = ctx.getPlayer();
        if (!full(s) || p == null || !p.isShiftKeyDown()) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        CompoundTag t = data(s);
        CorpseEntity c = new CorpseEntity(fr.wecraft.rebirth.registry.ModEntities.CORPSE.get(), sl);
        var at = ctx.getClickLocation();
        c.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        c.setIdentity(t.getString("name"), t.hasUUID("skin") ? t.getUUID("skin") : null);
        c.cause = t.getString("cause"); c.diseases = t.getString("diseases"); c.diedAt = t.getLong("t");
        c.autopsy = t.getCompound("autopsy");
        ItemContainerContents cont = s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        int i = 0;
        for (ItemStack it : cont.nonEmptyItems()) if (i < c.items.getContainerSize()) c.items.setItem(i++, it.copy());
        sl.addFreshEntity(c);
        s.shrink(1);
        ItemStack empty = new ItemStack(fr.wecraft.rebirth.registry.ModItems.BODY_BAG.get());
        if (!p.getInventory().add(empty)) p.drop(empty, false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        if (!full(s)) { lines.add(Component.literal("Clic droit sur un corps pour l'y placer.").withStyle(ChatFormatting.GRAY)); return; }
        CompoundTag t = data(s);
        lines.add(Component.literal("Défunt : " + t.getString("name")).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal("Clic droit : rapport du coroner · accroupi au sol : sortir le corps").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("À ranger dans un tiroir de morgue, ou à éjecter par un sas.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
