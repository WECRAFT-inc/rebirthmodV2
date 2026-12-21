package fr.wecraft.rebirth.weapon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Catalogue des armes à feu et des munitions. Inspiré des fiches d'armes de TACZ : calibre, cadence, chargeur, recul. */
public final class Guns {
    private Guns() {}

    /**
     * Munition. dmgMul : multiplicateur de dégâts ; pellets/pelletDamage : nombre de projectiles et dégâts de chacun
     * (0 = ceux de l'arme) ; spreadMul : dispersion ; frangible : se brise à l'impact, ne perce ni verre ni coque ;
     * pierce : perfore (casse le verre, traverse une première cible).
     */
    public record Ammo(String id, String caliber, String label, float dmgMul, int pellets, float pelletDamage, float spreadMul, boolean frangible, boolean pierce, int craftCount) {}

    /**
     * Arme. interval : ticks entre deux tirs ; spread : dispersion en degrés ; range : portée (blocs) ; reload : ticks ;
     * recoil : relèvement (degrés) ; zoom : facteur de champ de vision quand on vise (accroupi) ; sound : son de tir.
     */
    public record Gun(String id, String name, String role, String caliber, int mag, float damage, int interval, boolean auto, int pellets,
                      float spread, double range, int reload, float recoil, float zoom, String sound, boolean twoHanded) {}

    public static final List<Ammo> AMMO = List.of(
            new Ammo("ammo_9mm", "9mm", "9 mm Parabellum", 1f, 0, 0, 1f, false, false, 16),
            new Ammo("ammo_9mm_frangible", "9mm", "9 mm frangible (sécurité vaisseau)", 0.85f, 0, 0, 1f, true, false, 16),
            new Ammo("ammo_45acp", "45acp", ".45 ACP", 1f, 0, 0, 1f, false, false, 12),
            new Ammo("ammo_45acp_frangible", "45acp", ".45 ACP frangible (sécurité vaisseau)", 0.85f, 0, 0, 1f, true, false, 12),
            new Ammo("ammo_556", "556", "5,56 × 45 mm", 1f, 0, 0, 1f, false, false, 16),
            new Ammo("ammo_556_ap", "556", "5,56 × 45 mm perforante", 1.2f, 0, 0, 1f, false, true, 12),
            new Ammo("ammo_12_buckshot", "12ga", "Calibre 12 chevrotine", 1f, 8, 3.5f, 1f, false, false, 6),
            new Ammo("ammo_12_slug", "12ga", "Calibre 12 balle (slug)", 1f, 1, 15f, 0.15f, false, false, 6),
            new Ammo("ammo_338", "338", ".338 Lapua Magnum", 1f, 0, 0, 1f, false, true, 5),
            new Ammo("ammo_taser", "taser", "Cartouche de taser (dards)", 1f, 0, 0, 1f, true, false, 4));

    public static final List<Gun> GUNS = List.of(
            new Gun("p9", "Pistolet P-9 « Alterra »", "Arme de service de la sécurité", "9mm", 15, 6f, 4, false, 1, 1.2f, 48, 30, 2.5f, 0.9f, "pistol", false),
            new Gun("vigile", "Pistolet-mitrailleur « Vigile »", "Intervention à bord, tir automatique", "45acp", 30, 5f, 2, true, 1, 3.0f, 40, 40, 1.3f, 0.9f, "smg", true),
            new Gun("ar7", "Fusil d'assaut AR-7 « Meridian »", "Armée : fusil polyvalent, automatique", "556", 30, 7f, 3, true, 1, 1.5f, 96, 50, 1.7f, 0.75f, "rifle", true),
            new Gun("breacher", "Fusil à pompe « Breacher 12 »", "Ouverture de passage, combat rapproché", "12ga", 6, 15f, 18, false, 8, 7f, 24, 60, 6f, 0.9f, "shotgun", true),
            new Gun("horizon", "Fusil de précision LR-338 « Horizon »", "Tireur d'élite, lunette ×4", "338", 5, 22f, 30, false, 1, 0.1f, 160, 70, 8f, 0.25f, "sniper", true),
            new Gun("taser", "Taser T-4 « Torpeur »", "Met au sol et paralyse quelques secondes, sans tuer", "taser", 1, 1f, 10, false, 1, 0.6f, 9, 40, 0.8f, 0.95f, "blaster", false));

    private static final Map<String, Ammo> AMMO_BY_ID = new LinkedHashMap<>();
    private static final Map<String, Gun> GUN_BY_ID = new LinkedHashMap<>();
    static {
        for (Ammo a : AMMO) AMMO_BY_ID.put(a.id(), a);
        for (Gun g : GUNS) GUN_BY_ID.put(g.id(), g);
    }

    public static Ammo ammo(String id) { return AMMO_BY_ID.get(id); }
    public static Gun gun(String id) { return GUN_BY_ID.get(id); }

    public static List<Ammo> ammoFor(String caliber) {
        List<Ammo> out = new ArrayList<>();
        for (Ammo a : AMMO) if (a.caliber().equals(caliber)) out.add(a);
        return out;
    }

    public static String caliberLabel(String c) {
        return switch (c) { case "9mm" -> "9 mm"; case "45acp" -> ".45 ACP"; case "556" -> "5,56 mm"; case "12ga" -> "calibre 12"; case "338" -> ".338"; case "cell" -> "cellule d'énergie"; default -> c; };
    }
}
