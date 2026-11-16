package fr.wecraft.rebirth.weapon;

import java.util.LinkedHashMap;
import java.util.Map;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Objets de l'armurerie : armes, munitions, pièces, portique de sécurité. */
public final class WeaponItems {
    private WeaponItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RebirthMod.MODID);
    public static final Map<String, DeferredItem<GunItem>> GUNS = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<AmmoItem>> AMMO = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<Item>> PARTS = new LinkedHashMap<>();
    /** Pièces d'armurerie (identifiant, nom affiché dans les langues). */
    public static final String[] PART_IDS = {"gun_barrel", "gun_barrel_long", "gun_action", "gun_frame", "gun_stock", "gun_scope"};

    static {
        for (Guns.Gun g : Guns.GUNS) GUNS.put(g.id(), ITEMS.registerItem(g.id(), p -> new GunItem(g, p.stacksTo(1))));
        for (Guns.Ammo a : Guns.AMMO) AMMO.put(a.id(), ITEMS.registerItem(a.id(), p -> new AmmoItem(a, p.stacksTo(64))));
        for (String id : PART_IDS) PARTS.put(id, ITEMS.registerSimpleItem(id));
    }

    public static final DeferredItem<BlockItem> SECURITY_GATE = ITEMS.registerSimpleBlockItem("security_gate", ModBlocks.SECURITY_GATE);
}
