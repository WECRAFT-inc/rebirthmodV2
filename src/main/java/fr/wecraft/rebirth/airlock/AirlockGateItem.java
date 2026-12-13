package fr.wecraft.rebirth.airlock;

import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import javax.annotation.Nullable;
import java.util.List;

/** Porte de sas : cliquée sur une paroi d'un sas préfabriqué, elle en occupe toute l'ouverture. */
public class AirlockGateItem extends Item {
    public final GateType type;

    public AirlockGateItem(GateType type, Properties p) {
        super(p);
        this.type = type;
    }

    @Nullable
    public static Item itemFor(String gate) {
        try {
            return switch (GateType.valueOf(gate)) {
                case LATERAL -> ModItems.AIRLOCK_GATE_LATERAL.get();
                case RAMP -> ModItems.AIRLOCK_GATE_RAMP.get();
                case LIFT_UP -> ModItems.AIRLOCK_GATE_LIFT_UP.get();
                case LIFT_DOWN -> ModItems.AIRLOCK_GATE_LIFT_DOWN.get();
            };
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel l) || !(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        AirlockCoreBlockEntity core = AirlockCoreBlockEntity.owning(l, ctx.getClickedPos());
        if (core == null) {
            // Clic sur une porte de sas déjà posée : la structure est à côté.
            if (l.getBlockEntity(ctx.getClickedPos()) instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity d && d.controller() != null)
                core = AirlockCoreBlockEntity.owning(l, d.controller().getBlockPos());
        }
        if (core == null && AirlockKitItem.isStructure(l.getBlockState(ctx.getClickedPos()))) {
            // Sas construit à la main : volume fermé de blocs de sas autour de la paroi cliquée
            AirlockScan.Result r = AirlockScan.fromWall(l, ctx.getClickedPos(), ctx.getClickedFace());
            if (r.geo() == null) {
                p.displayClientMessage(Component.literal(r.error() != null ? r.error() : "Ce n'est pas un sas fermé : entourez un volume en pavé de blocs de sas (cadre, coque, plancher, lumière, plateforme).").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            core = AirlockScan.create(l, r.geo());
            if (core == null) {
                p.displayClientMessage(Component.literal("Il faut au moins un bloc de cadre de sas dans un coin du sas.").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            AirlockScan.autoLift(l, core);
            p.displayClientMessage(Component.literal("Sas reconnu : " + r.geo().w() + "×" + r.geo().h() + "×" + r.geo().d() + ".").withStyle(ChatFormatting.AQUA), false);
        }
        if (core == null) {
            p.displayClientMessage(Component.literal("Cliquez sur une paroi de sas (sas préfabriqué ou volume fermé de blocs de sas).").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        int before = core.gates().size();
        String err = core.installGate(l, ctx.getClickedPos(), ctx.getClickedFace(), type, p);
        if (err != null) {
            p.displayClientMessage(Component.literal(err).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (core.gates().size() > before && !p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("À poser sur " + type.where() + " : clic sur la paroi.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Marche aussi sur un sas construit à la main (pavé fermé de blocs de sas) : la porte prend toute la paroi.").withStyle(ChatFormatting.DARK_GRAY));
        if (type.lift()) {
            tip.add(Component.literal("Ajoute une plateforme qui emporte joueurs et véhicules.").withStyle(ChatFormatting.DARK_GRAY));
            tip.add(Component.literal("Cliquez n'importe quelle paroi : la plateforme part du plancher, la trappe s'ouvre en " + (type == GateType.LIFT_UP ? "haut" : "bas") + ".").withStyle(ChatFormatting.DARK_GRAY));
            tip.add(Component.literal("Recliquez le sas avec une porte d'ascenseur pour changer de sens (montant ↔ descendant).").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
