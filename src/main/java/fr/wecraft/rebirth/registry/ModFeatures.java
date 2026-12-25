package fr.wecraft.rebirth.registry;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.monde.terrain.MondeBiomes;
import fr.wecraft.rebirth.monde.terrain.MondeGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Génération du terrain : générateur des planètes, leurs biomes, leurs lieux particuliers. */
public final class ModFeatures {
    private ModFeatures() {}
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, RebirthMod.MODID);
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATEURS = DeferredRegister.create(Registries.CHUNK_GENERATOR, RebirthMod.MODID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOMES = DeferredRegister.create(Registries.BIOME_SOURCE, RebirthMod.MODID);
    static {
        FEATURES.register("monde", fr.wecraft.rebirth.monde.MondeFeature::new);
        GENERATEURS.register("genese", () -> MondeGenerator.CODEC);
        BIOMES.register("genese", () -> MondeBiomes.CODEC);
    }
    public static void register(IEventBus b) { FEATURES.register(b); GENERATEURS.register(b); BIOMES.register(b); }
}
