package fr.wecraft.rebirth.weapon;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class AmmoItem extends Item {
    public final Guns.Ammo ammo;

    public AmmoItem(Guns.Ammo ammo, Properties p) { super(p); this.ammo = ammo; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Calibre " + Guns.caliberLabel(ammo.caliber())).withStyle(ChatFormatting.GRAY));
        if (ammo.frangible()) lines.add(Component.literal("Se fragmente à l'impact : ne perce ni le verre ni la coque.").withStyle(ChatFormatting.AQUA));
        if (ammo.pierce()) lines.add(Component.literal("Perforante : brise le verre, traverse une première cible.").withStyle(ChatFormatting.GOLD));
        if (ammo.pellets() > 1) lines.add(Component.literal(ammo.pellets() + " plombs par cartouche.").withStyle(ChatFormatting.GRAY));
    }
}
