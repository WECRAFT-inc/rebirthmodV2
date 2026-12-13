package fr.wecraft.rebirth.suit;

import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;
import java.util.Locale;

/**
 * Jetpack Rebirth : se porte dans l'emplacement « dos » de l'inventaire (à la place du LIFEPACK). Espace (maintenu)
 * en l'air pour pousser ; en apesanteur, la poussée suit le regard et Maj freine. Brûle de l'ergol : clic sur une cuve
 * ou un appareil qui en contient pour faire le plein.
 */
public class JetpackItem extends Item {
    public static final double CAPACITY = 8000;

    public JetpackItem(Properties p) { super(p); }

    public static double fuel(ItemStack s) {
        Double d = s.get(ModDataComponents.JET_FUEL.get());
        return d == null ? 0 : d;
    }

    public static void setFuel(ItemStack s, double mb) { s.set(ModDataComponents.JET_FUEL.get(), Math.max(0, Math.min(CAPACITY, mb))); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        IFluidHandler h = ctx.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, ctx.getClickedPos(), ctx.getClickedFace());
        if (h == null) return InteractionResult.PASS;
        ItemStack st = ctx.getItemInHand();
        int room = (int) Math.floor(CAPACITY - fuel(st));
        if (room <= 0) { msg(ctx, "Réservoir plein."); return InteractionResult.CONSUME; }
        FluidStack got = h.drain(new FluidStack(ModFluids.ERGOL.source.get(), room), IFluidHandler.FluidAction.EXECUTE);
        if (got.isEmpty()) { msg(ctx, "Pas d'ergol ici."); return InteractionResult.CONSUME; }
        setFuel(st, fuel(st) + got.getAmount());
        msg(ctx, String.format(Locale.ROOT, "Jetpack : +%d mB d'ergol (%.0f %%).", got.getAmount(), 100 * fuel(st) / CAPACITY));
        return InteractionResult.CONSUME;
    }

    private static void msg(UseOnContext ctx, String s) {
        if (ctx.getPlayer() != null) ctx.getPlayer().displayClientMessage(Component.literal(s).withStyle(ChatFormatting.AQUA), true);
    }

    @Override public boolean isBarVisible(ItemStack s) { return true; }
    @Override public int getBarWidth(ItemStack s) { return (int) Math.round(13.0 * fuel(s) / CAPACITY); }
    @Override public int getBarColor(ItemStack s) { return 0xFFB347; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal(String.format(Locale.ROOT, "Ergol : %.0f / %.0f mB (≈ %d s de poussée)", fuel(s), CAPACITY, (int) (fuel(s) / Jetpack.BURN / 20))).withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Se porte au dos (emplacement du LIFEPACK).").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Espace en l'air : poussée · Maj : frein en apesanteur.").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Plein : clic sur une cuve d'ergol.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
