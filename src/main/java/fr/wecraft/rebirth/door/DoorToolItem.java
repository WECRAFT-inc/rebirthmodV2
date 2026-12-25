package fr.wecraft.rebirth.door;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Tournevis de configuration (repris de NTM Doors) : clic sur une porte → style suivant parmi ceux de sa taille (les
 * nôtres puis les modèles 3D) ; accroupi → habillage suivant (couleurs des modèles 3D), ou style précédent.
 */
public class DoorToolItem extends Item {
    public DoorToolItem(Properties p) { super(p.stacksTo(1)); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof fr.wecraft.rebirth.salle.Habillage.Plaque) return fr.wecraft.rebirth.salle.Habillage.decaler(ctx);
        if (ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof fr.wecraft.rebirth.window.WindowBlockEntity wb) {
            if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
            var c = wb.controller();
            if (c != null && ctx.getPlayer() != null) {
                String label = c.cycleStyle(ctx.getPlayer().isShiftKeyDown() ? -1 : 1);
                ctx.getPlayer().displayClientMessage(Component.literal("Fenêtre — " + label).withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.CONSUME;
        }
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof PressureDoorBlockEntity be)) return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        PressureDoorBlockEntity c = be.controller();
        if (c == null || !(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (!c.gate().isEmpty()) {
            sp.displayClientMessage(Component.literal("Porte de sas : son style suit le sas.").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        String label;
        // Clic : variante de couleur du même modèle. Accroupi : changer de modèle (chaque modèle a aussi son objet).
        if (sp.isShiftKeyDown()) label = c.cycleStyle(1);
        else if (c.ntm() != null && c.ntm().skins().size() > 1) label = c.cycleSkin();
        else label = c.styleLabel() + " — pas d'autre couleur (accroupi : autre modèle)";
        int n = c.styleChoices().size();
        sp.displayClientMessage(Component.literal("Porte " + c.doorId() + " — " + label + "  (" + (c.styleChoices().indexOf(c.styleKey()) + 1) + "/" + n + ")")
                .withStyle(ChatFormatting.AQUA), true);
        ctx.getLevel().playSound(null, ctx.getClickedPos(), net.minecraft.sounds.SoundEvents.ITEM_FRAME_ROTATE_ITEM, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.4f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Clic sur une porte : variante de couleur du même modèle.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Accroupi : autre modèle de la même taille. Fenêtre : finition du cadre.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Paroi, plancher, plafond de bord : décale les plaques d'un bloc (accroupi : l'autre sens).").withStyle(ChatFormatting.GRAY));
    }
}
