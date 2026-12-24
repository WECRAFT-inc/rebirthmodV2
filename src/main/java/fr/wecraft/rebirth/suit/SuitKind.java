package fr.wecraft.rebirth.suit;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.health.HazmatSuitItem;
import fr.wecraft.rebirth.item.EvaSuitItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Les trois combinaisons et ce qu'elles valent. Une combinaison ne protège que complète (quatre pièces) ; son étanchéité
 * est l'état moyen de ses pièces : usée, elle laisse passer les microbes, et percée elle ne retient plus rien.
 */
public enum SuitKind {
    /** Scaphandre de sortie : tient le vide sans s'user, dix minutes d'air partout. */
    EVA("Combinaison EVA", 10, 0, 0.70, 1200),
    /** Exploration de Terrain : vingt minutes d'air au sol, mais le vide spatial la ronge en cinq minutes. */
    ET("Combinaison E.T", 20, 300, 0.50, 600),
    /** Protection sanitaire : la meilleure contre les maladies, aucune réserve d'air, quatre minutes dans le vide. */
    HAZMAT("Combinaison Hazmat", 0, 240, 0.90, 480);

    public final String label;
    /** Minutes d'air de la réserve du torse. */
    public final int minutes;
    /** Secondes avant la perforation dans le vide spatial (0 : ne s'y use pas). */
    public final int vacuum;
    /** Part des contaminations arrêtées par une combinaison en parfait état. */
    public final double shield;
    /** Usure que supporte chaque pièce. */
    public final int durability;

    SuitKind(String l, int m, int v, double s, int d) { label = l; minutes = m; vacuum = v; shield = s; durability = d; }

    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @Nullable
    public static SuitKind of(ItemStack s) {
        return s.getItem() instanceof EvaSuitItem e ? e.kind : s.getItem() instanceof HazmatSuitItem ? HAZMAT : null;
    }

    /** Combinaison complète portée ; pièces EVA et E.T mélangées : elle ne vaut que la moins bonne. Null si incomplète. */
    @Nullable
    public static SuitKind worn(LivingEntity e) {
        SuitKind k = null;
        for (EquipmentSlot s : SLOTS) {
            SuitKind q = of(e.getItemBySlot(s));
            if (q == null || k != null && (q == HAZMAT) != (k == HAZMAT)) return null;
            k = k == null || q == ET ? q : k;
        }
        return k;
    }

    /** État d'une pièce : 1 neuve, 0 hors d'usage. */
    public static double condition(ItemStack s) { return s.isDamageableItem() ? 1 - s.getDamageValue() / (double) Math.max(1, s.getMaxDamage() - 1) : 1; }

    /** État de la combinaison portée : moyenne des pièces, mais zéro dès que l'une d'elles est percée. */
    public static double integrity(LivingEntity e) {
        double t = 0;
        for (EquipmentSlot s : SLOTS) {
            double c = condition(e.getItemBySlot(s));
            if (c <= 0) return 0;
            t += c;
        }
        return t / SLOTS.length;
    }

    /** Combinaison complète et encore étanche. */
    public static boolean sealed(LivingEntity e) { return worn(e) != null && integrity(e) > 0; }

    /** Use chaque pièce d'une part de sa vie (0..1), sans jamais la détruire : à bout, elle est percée et se répare. */
    public static void wear(LivingEntity e, double part) {
        for (EquipmentSlot s : SLOTS) {
            ItemStack st = e.getItemBySlot(s);
            if (of(st) == null || !st.isDamageableItem()) continue;
            double d = part * (st.getMaxDamage() - 1);
            int n = (int) d + (e.getRandom().nextDouble() < d - Math.floor(d) ? 1 : 0);
            st.setDamageValue(Math.max(0, Math.min(st.getMaxDamage() - 1, st.getDamageValue() + n)));
        }
    }

    /** Part des contaminations arrêtées (0..1) par ce que porte cette personne. {@code air} : la cagoule Hazmat seule filtre déjà. */
    public static double protection(LivingEntity e, boolean air) {
        SuitKind k = worn(e);
        double p = k == null ? 0 : k.shield * integrity(e);
        ItemStack head = e.getItemBySlot(EquipmentSlot.HEAD);
        if (air && of(head) == HAZMAT) p = Math.max(p, 0.6 * condition(head));
        return p;
    }

    /** Coup reçu : les combinaisons s'abîment vite, mais ne disparaissent jamais. */
    public static int hurt(ItemStack s, int amount) { return Math.max(0, Math.min(amount * 4, s.getMaxDamage() - 1 - s.getDamageValue())); }

    public String conditionText(ItemStack s) {
        double c = condition(s);
        return c <= 0 ? "Percée : à réparer avec une rustine" : "Étanchéité : " + Math.round(c * 100) + " %";
    }

    /** Auto-test : protection, usure dans le vide, rustine. */
    public static String selfTest(net.minecraft.server.level.ServerLevel l) {
        var z = new net.minecraft.world.entity.decoration.ArmorStand(l, 0, 0, 0);
        for (SuitKind k : values()) {
            net.minecraft.world.item.Item[] set = switch (k) {
                case EVA -> new net.minecraft.world.item.Item[]{fr.wecraft.rebirth.registry.ModItems.EVA_HELMET.get(), fr.wecraft.rebirth.registry.ModItems.EVA_SUIT.get(), fr.wecraft.rebirth.registry.ModItems.EVA_LEGGINGS.get(), fr.wecraft.rebirth.registry.ModItems.EVA_BOOTS.get()};
                case ET -> new net.minecraft.world.item.Item[]{fr.wecraft.rebirth.registry.ModItems.ET_HELMET.get(), fr.wecraft.rebirth.registry.ModItems.ET_SUIT.get(), fr.wecraft.rebirth.registry.ModItems.ET_LEGGINGS.get(), fr.wecraft.rebirth.registry.ModItems.ET_BOOTS.get()};
                case HAZMAT -> new net.minecraft.world.item.Item[]{fr.wecraft.rebirth.registry.ModItems.HAZMAT_HOOD.get(), fr.wecraft.rebirth.registry.ModItems.HAZMAT_SUIT.get(), fr.wecraft.rebirth.registry.ModItems.HAZMAT_LEGGINGS.get(), fr.wecraft.rebirth.registry.ModItems.HAZMAT_BOOTS.get()};
            };
            for (int i = 0; i < 4; i++) z.setItemSlot(SLOTS[i], new ItemStack(set[i]));
            if (worn(z) != k || Math.abs(protection(z, false) - k.shield) > 1e-6) return "protection " + k;
            if (k.vacuum == 0) continue;
            for (int i = 0; i < k.vacuum / 2; i++) wear(z, 1.0 / k.vacuum);
            if (Math.abs(integrity(z) - 0.5) > 0.08) return "usure " + k + " à mi-course : " + integrity(z);
            if (protection(z, false) > k.shield * 0.6) return "protection usée " + k;
            for (int i = 0; i < k.vacuum; i++) wear(z, 1.0 / k.vacuum);
            if (sealed(z) || z.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return "perforation " + k;
            wear(z, -0.34);
            if (!sealed(z)) return "rustine " + k;
        }
        if (Math.round(fr.wecraft.rebirth.item.EvaSuitItem.capacity(new ItemStack(fr.wecraft.rebirth.registry.ModItems.EVA_SUIT.get())) / fr.wecraft.rebirth.RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get()) != 600) return "réserve EVA";
        return null;
    }
}
