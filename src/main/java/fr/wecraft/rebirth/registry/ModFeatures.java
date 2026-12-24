package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Génération du terrain : décor des trente mondes. */
public final class ModFeatures {
    private ModFeatures() {}
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, RebirthMod.MODID);
    static { FEATURES.register("monde", fr.wecraft.rebirth.monde.MondeFeature::new); }
}
