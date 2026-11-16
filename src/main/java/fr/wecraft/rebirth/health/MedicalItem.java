package fr.wecraft.rebirth.health;

import java.util.List;

import fr.wecraft.rebirth.identity.Identity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Matériel médical : soins localisés (choix de la partie dans la fiche), prélèvements, traitements. */
public class MedicalItem extends Item {
    public enum Kind { BANDAGE, SPLINT, MEDKIT, MORPHINE, BLOOD_BAG, SYRINGE, BLOOD_SAMPLE, MEDICINE, REPORT }
    public final Kind kind;

    public MedicalItem(Properties p, Kind kind) { super(p); this.kind = kind; }

    /** Objets qui se posent sur une partie du corps : la fiche s'ouvre pour la choisir. */
    public boolean targetsPart() { return kind == Kind.BANDAGE || kind == Kind.SPLINT || kind == Kind.MEDKIT; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (targetsPart()) {
            if (level.isClientSide) fr.wecraft.rebirth.client.health.ClientHealthHooks.openBody(player.getId(), hand == InteractionHand.OFF_HAND);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        String msg = switch (kind) {
            case MORPHINE, BLOOD_BAG, SYRINGE -> treat(sp, sp, BodyPart.LEFT_ARM, st);
            case MEDICINE -> medicine(sp, sp, st);
            case REPORT, BLOOD_SAMPLE -> { describe(sp, st); yield null; }
            default -> null;
        };
        if (msg != null) sp.displayClientMessage(Component.literal(msg), true);
        Health.sync(sp);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack st, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player tp)) return InteractionResult.PASS;
        if (targetsPart()) {
            if (player.level().isClientSide) fr.wecraft.rebirth.client.health.ClientHealthHooks.openBody(tp.getId(), hand == InteractionHand.OFF_HAND);
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (player.level().isClientSide || !(player instanceof ServerPlayer sp) || !(tp instanceof ServerPlayer t)) return InteractionResult.sidedSuccess(player.level().isClientSide);
        String msg = kind == Kind.MEDICINE ? medicine(sp, t, st) : treat(sp, t, BodyPart.LEFT_ARM, st);
        if (msg != null) sp.displayClientMessage(Component.literal(msg), true);
        Health.sync(t);
        return InteractionResult.CONSUME;
    }

    /** Applique le soin ; renvoie le message pour le soignant. */
    public String treat(ServerPlayer doc, ServerPlayer t, BodyPart part, ItemStack st) {
        BodyState b = Health.body(t);
        int i = part.ordinal();
        boolean self = doc == t;
        String who = self ? "" : " (" + Identity.shipName(t) + ")";
        switch (kind) {
            case BANDAGE -> {
                if (b.bleed[i] == 0 && b.hp[i] >= part.max) return "Rien à panser ici.";
                b.bleed[i] = 0; Health.healPart(t, part, 1);
                use(doc, st, SoundEvents.WOOL_PLACE);
                return part.label + " pansé(e)" + who + ".";
            }
            case SPLINT -> {
                if (!b.fracture[i]) return "Pas de fracture à cet endroit.";
                if (b.splint[i]) return "Déjà immobilisé(e).";
                b.splint[i] = true; b.heal[i] = 6 * 60;
                use(doc, st, SoundEvents.LADDER_PLACE);
                return part.label + " immobilisé(e)" + who + " : consolidation en 6 minutes.";
            }
            case MEDKIT -> {
                b.bleed[i] = 0; Health.healPart(t, part, 5);
                use(doc, st, SoundEvents.ARMOR_EQUIP_LEATHER.value());
                return "Soins sur " + part.label.toLowerCase() + who + ".";
            }
            case MORPHINE -> {
                b.morphine = 180; use(doc, st, SoundEvents.BOTTLE_EMPTY);
                return "Morphine administrée" + who + " : douleur masquée 3 minutes.";
            }
            case BLOOD_BAG -> {
                if (b.blood >= BodyState.BLOOD_MAX - 50) return "Volume sanguin normal.";
                b.blood = Math.min(BodyState.BLOOD_MAX, b.blood + 1500);
                use(doc, st, SoundEvents.BOTTLE_EMPTY);
                return "Transfusion" + who + " : +1 500 mL.";
            }
            case SYRINGE -> {
                ItemStack sample = new ItemStack(fr.wecraft.rebirth.registry.ModItems.BLOOD_SAMPLE.get());
                CompoundTag tag = new CompoundTag();
                tag.putString("who", Identity.shipName(t)); tag.putString("uuid", t.getUUID().toString()); tag.putLong("t", doc.level().getGameTime());
                ListTag inf = new ListTag();
                for (var e : b.infections.entrySet()) inf.add(StringTag.valueOf(e.getKey() + ":" + e.getValue().stage));
                tag.put("inf", inf); tag.putInt("blood", Math.round(b.blood));
                sample.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                st.shrink(1);
                if (!doc.getInventory().add(sample)) doc.drop(sample, false);
                Health.hit(b, BodyPart.LEFT_ARM, 0); b.blood -= 10;
                doc.level().playSound(null, t.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.6f, 1.6f);
                return "Prélèvement sanguin" + who + " : à analyser au labo.";
            }
            default -> { return null; }
        }
    }

    static void use(ServerPlayer doc, ItemStack st, net.minecraft.sounds.SoundEvent s) {
        doc.level().playSound(null, doc.blockPosition(), s, SoundSource.PLAYERS, 0.8f, 1.1f);
        if (!doc.isCreative()) st.shrink(1);
    }

    String medicine(ServerPlayer doc, ServerPlayer t, ItemStack st) {
        CompoundTag tag = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String id = tag.getString("disease");
        BodyState b = Health.body(t);
        use(doc, st, SoundEvents.HONEY_DRINK);
        BodyState.Infection inf = b.infections.get(id);
        if (inf == null) return "Traitement pris" + (doc == t ? "" : " (" + Identity.shipName(t) + ")") + "… sans effet notable.";
        inf.treated += 600; b.dirty = true;
        return "Traitement en cours" + (doc == t ? "" : " (" + Identity.shipName(t) + ")") + " : les symptômes vont s'atténuer.";
    }

    void describe(ServerPlayer p, ItemStack st) {
        CompoundTag tag = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (kind == Kind.BLOOD_SAMPLE) { p.displayClientMessage(Component.literal("Prélèvement de " + tag.getString("who") + " : à placer dans l'analyseur ou sous le microscope."), false); return; }
        p.sendSystemMessage(Component.literal("── Rapport d'analyse : " + tag.getString("who") + " ──").withStyle(ChatFormatting.AQUA));
        for (String line : tag.getString("text").split("\n")) p.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        CompoundTag tag = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        switch (kind) {
            case BANDAGE -> l.add(gray("Arrête un saignement, petit soin. Clic : choisir la partie (sur soi ou un autre joueur)."));
            case SPLINT -> l.add(gray("Immobilise une fracture : consolidation en 6 minutes."));
            case MEDKIT -> l.add(gray("Soigne une partie du corps (+5) et arrête le saignement."));
            case MORPHINE -> l.add(gray("Masque la douleur 3 minutes (ne soigne pas)."));
            case BLOOD_BAG -> l.add(gray("Transfusion : +1 500 mL de sang."));
            case SYRINGE -> l.add(gray("Prélèvement sanguin, sur soi ou sur un autre joueur."));
            case BLOOD_SAMPLE -> { l.add(gray("Patient : " + tag.getString("who"))); l.add(gray("Analyseur sanguin ou microscope.")); }
            case MEDICINE -> { l.add(Component.literal(tag.contains("name") ? "Contre : " + tag.getString("name") : "Traitement non identifié").withStyle(ChatFormatting.AQUA)); l.add(gray("Clic : prendre ; sur un patient : administrer.")); }
            case REPORT -> { l.add(gray("Patient : " + tag.getString("who"))); l.add(gray("Clic : lire. À placer dans le synthétiseur pour un traitement.")); }
        }
    }

    static Component gray(String s) { return Component.literal(s).withStyle(ChatFormatting.GRAY); }
}
