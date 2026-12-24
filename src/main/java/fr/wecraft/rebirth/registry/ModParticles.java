package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particules des armes : éclair de bouche, douille éjectée, traçante. */
public final class ModParticles {
    private ModParticles() {}
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, RebirthMod.MODID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MUZZLE_FLASH = PARTICLES.register("muzzle_flash", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHELL_CASING = PARTICLES.register("shell_casing", () -> new SimpleParticleType(false));
    /** Tout ce qui flotte dans l'air des mondes : pollen, cendre, spores, limaille… (dessiné par client.monde.Brin). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BRIN = PARTICLES.register("brin", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TRACER = PARTICLES.register("tracer", () -> new SimpleParticleType(true));
}
