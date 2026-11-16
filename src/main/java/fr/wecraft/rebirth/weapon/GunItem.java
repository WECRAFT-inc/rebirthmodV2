package fr.wecraft.rebirth.weapon;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Arme à feu. Le tir passe par le client (clic droit maintenu) puis le serveur (voir {@link Weapons}). */
public class GunItem extends Item {
    public final Guns.Gun gun;

    public GunItem(Guns.Gun gun, Properties p) { super(p); this.gun = gun; }

    public static int mag(ItemStack s) { return s.getOrDefault(ModDataComponents.GUN_MAG.get(), 0); }
    public static String loaded(ItemStack s) { return s.getOrDefault(ModDataComponents.GUN_AMMO.get(), ""); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.fail(player.getItemInHand(hand)); // le tir est géré à part
    }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }
    @Override public boolean isBarVisible(ItemStack s) { return true; }
    @Override public int getBarWidth(ItemStack s) { return Math.round(13f * mag(s) / gun.mag()); }
    @Override public int getBarColor(ItemStack s) { return mag(s) == 0 ? 0xFF5555 : 0xE0B94A; }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        Guns.Ammo a = Guns.ammo(loaded(s));
        lines.add(Component.literal(gun.role()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Chargeur : " + mag(s) + " / " + gun.mag() + (a != null ? " · " + a.label() : " · " + Guns.caliberLabel(gun.caliber()))).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(String.format(Locale.ROOT, "Dégâts %.0f%s · %d coups/min · portée %.0f blocs", gun.damage(),
                gun.pellets() > 1 ? " (chevrotine 8 × 3,5)" : "", 1200 / gun.interval(), gun.range())).withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("Clic droit : tirer" + (gun.auto() ? " (maintenu : rafale)" : "") + " · accroupi : viser").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("R : recharger · accroupi + R : changer de munition").withStyle(ChatFormatting.DARK_GRAY));
    }
}
