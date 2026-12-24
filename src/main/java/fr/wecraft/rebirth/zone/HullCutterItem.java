package fr.wecraft.rebirth.zone;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.state.BlockState;

/** Découpeur d'ingénieur : seul outil qui entame les zones incassables. Remis par le staff aux ingénieurs du bâtiment. */
public class HullCutterItem extends Item {
    public HullCutterItem(Properties p) { super(p); }

    /** Hors des zones incassables, il ne vaut pas mieux que la main (l'efficacité est donnée par {@link Protected}, qui connaît l'endroit). */
    @Override public float getDestroySpeed(ItemStack s, BlockState b) { return 1f; }
    @Override public boolean isCorrectToolForDrops(ItemStack s, BlockState b) { return false; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Ingénieurs du bâtiment").withStyle(ChatFormatting.GOLD));
        l.add(Component.literal("Taille les zones incassables du vaisseau comme une pioche en diamant.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Sans effet ailleurs.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Gardé sur soi, ce que l'on pose dans une zone fait partie de la structure.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
