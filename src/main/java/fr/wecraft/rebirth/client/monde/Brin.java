package fr.wecraft.rebirth.client.monde;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;

/** Un brin de l'air d'un monde : grain, flocon, pétale, éclat, étincelle, bulle, spore, volute ou filet de vent. */
final class Brin extends TextureSheetParticle {
    static SpriteSet sprites;
    private final boolean luit, doux;
    private final float a0, tour;

    /** @param forme numéro de l'image (0 à 8) */
    Brin(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, int forme, int couleur, float taille, int vie, boolean luit, float alpha) {
        super(l, x, y, z);
        xd = vx; yd = vy; zd = vz; hasPhysics = false; gravity = 0; friction = 1;
        rCol = (couleur >> 16 & 255) / 255f; gCol = (couleur >> 8 & 255) / 255f; bCol = (couleur & 255) / 255f;
        quadSize = taille; lifetime = vie; this.luit = luit; doux = forme == 7; a0 = alpha; this.alpha = 0;
        tour = forme == 8 || forme == 4 ? 0 : (random.nextFloat() - 0.5f) * 0.12f; roll = oRoll = forme == 8 || forme == 4 ? 0 : random.nextFloat() * 6.28f;
        setSprite(sprites.get(forme, 8));
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z; oRoll = roll;
        if (age++ >= lifetime) { remove(); return; }
        roll += tour;
        xd += (random.nextFloat() - 0.5f) * 0.002; zd += (random.nextFloat() - 0.5f) * 0.002;
        setPos(x + xd, y + yd, z + zd);
        float t = age / (float) lifetime;
        alpha = a0 * Math.min(1, Math.min(t * 5, (1 - t) * 4)) * (luit ? 0.75f + 0.25f * (float) Math.sin(age * 0.35 + lifetime) : 1);
        if (!doux && !level.getBlockState(net.minecraft.core.BlockPos.containing(x, y, z)).getCollisionShape(level, net.minecraft.core.BlockPos.containing(x, y, z)).isEmpty()) remove();
    }

    @Override protected int getLightColor(float pt) { return luit ? LightTexture.FULL_BRIGHT : super.getLightColor(pt); }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
}
