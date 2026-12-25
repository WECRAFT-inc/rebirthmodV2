package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.chip.ChipUi;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Vignette d'une planète dans une interface : le même cube que par les hublots, qui tourne sur un coin de ciel. */
public final class AstreCube {
    private AstreCube() {}
    private static final int SZ = 160;
    private static final ResourceLocation TEX = RebirthMod.id("dynamic/astre_cube");
    private static final double[] SOLEIL = {-0.45, 0.42, 0.79};
    private static DynamicTexture tex;
    private static final int[] PIX = new int[SZ * SZ];
    private static String montre = "";
    private static long at;

    private static int abgr(int c) { return c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255; }

    /** Dessine l'astre dans le carré (x, y, d), sur un ciel étoilé ; alpha : fondu de l'ensemble. */
    public static void vignette(GuiGraphics g, String id, String style, int atmo, boolean anneau, int x, int y, int d, boolean cadre, float alpha) {
        long now = System.currentTimeMillis(); String cle = id + style + anneau;
        if (tex == null) { tex = new DynamicTexture(new NativeImage(SZ, SZ, false)); tex.setFilter(true, false); Minecraft.getInstance().getTextureManager().register(TEX, tex); montre = ""; }
        if (!cle.equals(montre) || now - at > 50) {
            NativeImage peau = PlanetTextures.pixels(id, style, atmo), im = tex.getPixels(); if (peau == null || im == null) return; montre = cle; at = now; int R = PlanetTextures.RES, voile = atmo;
            CubePeint.peindre(PIX, SZ, SZ * (anneau ? 0.20 : 0.275), CubePeint.pose((now % 72000) / 200.0, 24, anneau ? -10 : 0), SOLEIL, R, (f, u, v) -> { int c = peau.getPixelRGBA(u, f * R + v); return (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255; }, atmo, 0.15,
                anneau ? q -> (Math.abs(q - 1.6) < 0.04 ? 0x18 : 0xB0) << 24 | voile & 0xFFFFFF : null, 1.35, 1.95, 1);
            for (int j = 0; j < SZ; j++) for (int i = 0; i < SZ; i++) im.setPixelRGBA(i, j, abgr(PIX[j * SZ + i]));
            tex.upload();
        }
        if (cadre) { Gfx.roundRect(g, x, y, d, d, 8, 0x90030609, 0x900A1218); Gfx.roundStroke(g, x, y, d, d, 8, ChipUi.hair(), 0x4062E6F2); }
        for (int i = 0; i < d / 5; i++) { long hs = (i + 1) * 0x9E3779B97F4A7C15L; int sx = x + 4 + (int) ((hs >>> 40) % (d - 8)), sy = y + 4 + (int) ((hs >>> 12 & 0xFFFFFF) % (d - 8)); g.fill(sx, sy, sx + 1, sy + 1, Gfx.a(i % 4 == 0 ? 0xB0FFFFFF : 0x50C8D8E8, alpha)); }
        g.flush(); RenderSystem.enableBlend(); RenderSystem.setShaderColor(1, 1, 1, alpha);
        g.blit(TEX, x + 2, y + 2, d - 4, d - 4, 0, 0, SZ, SZ, SZ, SZ); RenderSystem.setShaderColor(1, 1, 1, 1);
    }
    /** Un monde du carnet : son air prend la teinte de sa brume. */
    public static void monde(GuiGraphics g, fr.wecraft.rebirth.monde.Mondes.Monde m, int x, int y, int d, float alpha) {
        int air = 0xAACCFF; try { air = Integer.parseInt(m.brume.replace("#", ""), 16); } catch (NumberFormatException ignored) {}
        vignette(g, m.id, "", Gfx.mix(0xFF000000 | air, 0xFFFFFFFF, 0.35f) & 0xFFFFFF, false, x, y, d, false, alpha);
    }
}
