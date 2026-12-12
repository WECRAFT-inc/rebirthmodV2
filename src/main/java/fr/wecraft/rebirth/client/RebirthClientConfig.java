package fr.wecraft.rebirth.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Réglages propres au joueur (client) : volumes des sons du mod, effets visuels. */
public final class RebirthClientConfig {
    private RebirthClientConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue SFX_VOLUME;
    public static final ModConfigSpec.IntValue ALARM_VOLUME;
    public static final ModConfigSpec.IntValue VISUALS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("sons");
        SFX_VOLUME = b.comment("Volume des effets du vaisseau (hyperespace, portes, machines…), en %.")
                .translation("rebirth.configuration.sfxVolume").defineInRange("sfxVolume", 80, 0, 100);
        ALARM_VOLUME = b.comment("Volume des alarmes, signaux et annonces des haut-parleurs, en %.")
                .translation("rebirth.configuration.alarmVolume").defineInRange("alarmVolume", 100, 0, 100);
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
