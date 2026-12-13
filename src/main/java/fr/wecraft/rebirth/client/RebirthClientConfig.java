package fr.wecraft.rebirth.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Réglages propres au joueur (client) : volumes des sons du mod, effets visuels. */
public final class RebirthClientConfig {
    private RebirthClientConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue SFX_VOLUME;
    public static final ModConfigSpec.IntValue ALARM_VOLUME;
    public static final ModConfigSpec.IntValue VISUALS, PLANET_QUALITY, ASTEROIDS;
    public static final ModConfigSpec.BooleanValue HUD_REBIRTH, HOTBAR_AUTOHIDE, REBIRTH_INVENTORIES;
    public static final ModConfigSpec.DoubleValue GAUGES_X, GAUGES_Y, ALERTS_X, ALERTS_Y;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("sons");
        SFX_VOLUME = b.comment("Volume des effets du vaisseau (hyperespace, portes, machines…), en %.")
                .translation("rebirth.configuration.sfxVolume").defineInRange("sfxVolume", 80, 0, 100);
        ALARM_VOLUME = b.comment("Volume des alarmes, signaux et annonces des haut-parleurs, en %.")
                .translation("rebirth.configuration.alarmVolume").defineInRange("alarmVolume", 100, 0, 100);
        b.pop();
        b.push("interface");
        HUD_REBIRTH = b.comment("Jauges Rebirth (faim, O₂, batterie, ergol, armure) à la place des jauges classiques.").define("rebirthGauges", true);
        REBIRTH_INVENTORIES = b.comment("Inventaires, établi et coffres aux couleurs du vaisseau.").define("rebirthInventories", true);
        HOTBAR_AUTOHIDE = b.comment("La barre d'outils se cache au bout de quelques secondes sans s'en servir.").define("hotbarAutohide", true);
        GAUGES_X = b.comment("Position des jauges (0..1, -1 = à droite de la barre d'outils).").defineInRange("gaugesX", -1.0, -1.0, 1.0);
        GAUGES_Y = b.defineInRange("gaugesY", -1.0, -1.0, 1.0);
        ALERTS_X = b.comment("Position du panneau d'environnement et des alertes (0..1).").defineInRange("alertsX", 0.0, 0.0, 1.0);
        ALERTS_Y = b.defineInRange("alertsY", 0.0, 0.0, 1.0);
        b.pop();
        b.push("espace");
        PLANET_QUALITY = b.comment("Qualité des planètes : 0 basse (sans atmosphère), 1 normale, 2 haute (atmosphère épaisse, halo, anneaux détaillés).")
                .defineInRange("planetQuality", 1, 0, 2);
        ASTEROIDS = b.comment("Astéroïdes des ceintures autour du joueur : 0 aucun, 1 peu, 2 beaucoup.").defineInRange("asteroids", 1, 0, 2);
        b.pop();
        b.push("image");
        VISUALS = b.comment("Effets visuels Rebirth (post-traitement) : 0 désactivés, 1 légers (étalonnage, vignette), 2 complets (halo lumineux). Désactivés d'office avec Iris / Oculus.")
                .translation("rebirth.configuration.visuals").defineInRange("visuals", 0, 0, 2);
        b.pop();
        SPEC = b.build();
    }

    /** Multiplicateur de volume pour un son du mod (1 pour les autres). */
    public static float factor(ResourceLocation sound) {
        if (sound == null || !"rebirth".equals(sound.getNamespace()) || !SPEC.isLoaded()) return 1f;
        String p = sound.getPath();
        boolean alarm = p.startsWith("alarm") || p.startsWith("pa.") || p.startsWith("pa/");
        return (alarm ? ALARM_VOLUME.get() : SFX_VOLUME.get()) / 100f;
    }
}
