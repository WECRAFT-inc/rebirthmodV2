package fr.wecraft.rebirth.health;

import java.util.List;

import fr.wecraft.rebirth.identity.Identity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Matériel de soin : on choisit la partie du corps à soigner, sur soi ou sur quelqu'un d'autre. */
public class MedicalItem extends Item {
    public enum Kind { BANDAGE, SPLINT, MEDKIT, MORPHINE }
    public final Kind kind;

    public MedicalItem(Properties p, Kind kind) { super(p); this.kind = kind; }

    /** Objets qui se posent sur une partie du corps : la fiche s'ouvre pour la choisir. */
    public boolean targetsPart() { return kind != Kind.MORPHINE; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (targetsPart()) { if (level.isClientSide) fr.wecraft.rebirth.client.health.ClientHealthHooks.openBody(player.getId(), kind.ordinal()); }
        else if (player instanceof ServerPlayer sp) { sp.displayClientMessage(Component.literal(treat(sp, sp, BodyPart.LEFT_ARM, st)), true); Health.sync(sp); }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack st, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player tp)) return InteractionResult.PASS;
        if (targetsPart()) { if (player.level().isClientSide) fr.wecraft.rebirth.client.health.ClientHealthHooks.openBody(tp.getId(), kind.ordinal()); }
        else if (player instanceof ServerPlayer doc && tp instanceof ServerPlayer t) { doc.displayClientMessage(Component.literal(treat(doc, t, BodyPart.LEFT_ARM, player.getItemInHand(hand))), true); Health.sync(t); }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** Applique le soin ; renvoie ce qu'on dit au soignant. */
    String treat(ServerPlayer doc, ServerPlayer t, BodyPart part, ItemStack st) {
        BodyState b = Health.body(t); int i = part.ordinal(); String qui = doc == t ? "" : " de " + Identity.shipName(t), ou = part.label;
        boolean plein = b.hp[i] >= (b.fracture[i] ? part.max * 0.5f : part.max) - 0.05f;
        switch (kind) {
            case BANDAGE -> {
                if (!b.bleed[i] && plein) return ou + qui + " : rien à bander.";
                Health.panser(t, part, 0.5f, 4); use(doc, st, SoundEvents.ARMOR_EQUIP_LEATHER.value()); return ou + qui + " : bandage posé, la plaie se referme.";
            }
            case SPLINT -> {
                if (!b.fracture[i]) return ou + qui + " : pas de fracture.";
                if (b.splint[i]) return ou + qui + " : attelle déjà posée.";
                b.splint[i] = true; b.heal[i] = 360; b.dirty = true; use(doc, st, SoundEvents.ARMOR_EQUIP_CHAIN.value()); return ou + qui + " : attelle posée, consolidée dans 6 minutes.";
            }
            case MEDKIT -> {
                boolean crit = part == BodyPart.TORSO && b.asphyxie > 0.05f || part == BodyPart.HEAD && b.pression > 0.05f;
                if (!b.bleed[i] && plein && !crit) return ou + qui + " : rien à soigner.";
                if (part == BodyPart.TORSO) b.asphyxie = Math.max(0, b.asphyxie - 0.6f);
                if (part == BodyPart.HEAD) b.pression = Math.max(0, b.pression - 0.6f);
                Health.panser(t, part, 6, 4); use(doc, st, SoundEvents.ARMOR_EQUIP_LEATHER.value()); return ou + qui + (crit ? part == BodyPart.TORSO ? " : oxygène donné, respiration rétablie." : " : pression soulagée." : " : soins donnés.");
            }
            default -> { b.morphine = 180; b.dirty = true; use(doc, st, SoundEvents.BOTTLE_EMPTY); return "Morphine" + (doc == t ? "" : " donnée à " + Identity.shipName(t)) + " : la douleur ne gêne plus pendant 3 minutes."; }
        }
    }

    private void use(ServerPlayer doc, ItemStack st, SoundEvent s) {
        doc.level().playSound(null, doc.blockPosition(), s, SoundSource.PLAYERS, 0.8f, 1.1f);
        doc.getCooldowns().addCooldown(this, 20);
        if (!doc.isCreative()) st.shrink(1);
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal(switch (kind) {
            case BANDAGE -> "Arrête un saignement et referme la plaie.";
            case SPLINT -> "Tient une fracture : consolidée en 6 minutes.";
            case MEDKIT -> "Soigne une partie du corps. Au torse, soulage l'asphyxie ; à la tête, la surpression.";
            case MORPHINE -> "Masque la douleur 3 minutes. Ne soigne pas.";
        }).withStyle(ChatFormatting.GRAY));
        l.add(Component.literal(targetsPart() ? "Clic droit, sur soi ou sur quelqu'un, puis choisir la partie." : "Clic droit, sur soi ou sur quelqu'un.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
