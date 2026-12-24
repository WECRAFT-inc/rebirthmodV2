package fr.wecraft.rebirth.client.monde;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Ciel d'une planète : celui du jeu, sans ses nuages (ceux d'un monde étranger n'ont pas à ressembler aux nôtres). */
public class PlaneteEffects extends DimensionSpecialEffects {
    public static final ResourceLocation ID = RebirthMod.id("planete");
    public PlaneteEffects() { super(Float.NaN, true, SkyType.NORMAL, false, false); }
    @Override public Vec3 getBrightnessDependentFogColor(Vec3 c, float b) { return c.multiply(b * 0.92 + 0.08, b * 0.92 + 0.08, b * 0.90 + 0.10); }
    @Override public boolean isFoggyAt(int x, int y) { return false; }
}
