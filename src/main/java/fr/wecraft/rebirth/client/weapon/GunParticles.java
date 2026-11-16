package fr.wecraft.rebirth.client.weapon;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Particules des armes côté client. */
public final class GunParticles {
    private GunParticles() {}

    /** Éclair de bouche : 2 images, très lumineux, taille aléatoire et rotation pour casser la répétition. */
    public static class Flash extends TextureSheetParticle {
        Flash(ClientLevel l, double x, double y, double z, SpriteSet s) {
            super(l, x, y, z);
            lifetime = 2; quadSize = 0.22f + random.nextFloat() * 0.18f; roll = oRoll = random.nextFloat() * Mth.TWO_PI; gravity = 0; hasPhysics = false;
            setSprite(s.get(random)); rCol = 1f; gCol = 0.92f; bCol = 0.75f; alpha = 1f;
        }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
        @Override protected int getLightColor(float pt) { return 0xF000F0; }
        @Override public void tick() { super.tick(); quadSize *= 0.6f; alpha *= 0.55f; }
    }

    /** Douille : éjectée sur le côté, tombe, rebondit en tintant, puis reste un instant au sol. */
    public static class Shell extends TextureSheetParticle {
        private boolean tinkled;
        Shell(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, SpriteSet s) {
            super(l, x, y, z, vx, vy, vz);
            xd = vx; yd = vy; zd = vz; lifetime = 60 + random.nextInt(30); quadSize = 0.035f; gravity = 1.1f; hasPhysics = true; friction = 0.96f;
            setSprite(s.get(random)); roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_OPAQUE; }
        @Override public void tick() {
            super.tick();
            if (onGround && !tinkled) {
                tinkled = true; yd = 0.12; xd *= 0.4; zd *= 0.4;
                level.playLocalSound(x, y, z, fr.wecraft.rebirth.registry.ModSounds.GUN_CASING.get(), SoundSource.PLAYERS, 0.35f, 0.9f + random.nextFloat() * 0.2f, false);
            }
            if (!onGround) { oRoll = roll; roll += 0.6f; }
        }
    }

    /** Traçante : courte lueur sur la trajectoire. */
    public static class Tracer extends TextureSheetParticle {
        Tracer(ClientLevel l, double x, double y, double z, SpriteSet s) {
            super(l, x, y, z); lifetime = 3; quadSize = 0.05f; gravity = 0; hasPhysics = false; setSprite(s.get(random)); rCol = 1f; gCol = 0.85f; bCol = 0.5f;
        }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
        @Override protected int getLightColor(float pt) { return 0xF000F0; }
        @Override public void tick() { super.tick(); alpha *= 0.5f; }
    }

    public record FlashProvider(SpriteSet s) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) { return new Flash(l, x, y, z, s); }
    }
    public record ShellProvider(SpriteSet s) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) { return new Shell(l, x, y, z, vx, vy, vz, s); }
    }
    public record TracerProvider(SpriteSet s) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) { return new Tracer(l, x, y, z, s); }
    }
}
