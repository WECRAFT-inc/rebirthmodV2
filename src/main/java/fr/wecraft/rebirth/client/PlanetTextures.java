package fr.wecraft.rebirth.client;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Textures procédurales des planètes (style « gros pixels », comme des blocs géants).
 * Une texture = 6 faces de 32×32 empilées (haut, bas, nord, sud, est, ouest). Le motif est calculé sur la sphère
 * qui passe par le cube, donc continu d'une face à l'autre.
 */
public final class PlanetTextures {
    public static final int RES = 32;
    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
    private static ResourceLocation white;

    public static ResourceLocation white() {
        if (white == null) {
            NativeImage img = new NativeImage(1, 1, false);
            img.setPixelRGBA(0, 0, 0xFFFFFFFF);
            white = RebirthMod.id("planet/white");
            Minecraft.getInstance().getTextureManager().register(white, new DynamicTexture(img));
        }
        return white;
    }

    public static ResourceLocation get(String id, String style, int atmosphere) {
        String key = id + "|" + style;
        ResourceLocation rl = CACHE.get(key);
        if (rl != null) return rl;
        NativeImage img = new NativeImage(RES, RES * 6, false);
        long seed = id.hashCode() * 0x9E3779B97F4A7C15L;
        var monde = fr.wecraft.rebirth.monde.Mondes.MONDES.get(id);
        for (int f = 0; f < 6; f++) {
            for (int v = 0; v < RES; v++) {
                for (int u = 0; u < RES; u++) {
                    double a = (u + 0.5) / RES * 2 - 1, b = (v + 0.5) / RES * 2 - 1;
                    double x, y, z;
                    switch (f) {
                        case 0 -> { x = a; y = 1; z = b; }      // haut
                        case 1 -> { x = a; y = -1; z = -b; }    // bas
                        case 2 -> { x = -a; y = -b; z = -1; }   // nord
                        case 3 -> { x = a; y = -b; z = 1; }     // sud
                        case 4 -> { x = 1; y = -b; z = -a; }    // est
                        default -> { x = -1; y = -b; z = a; }   // ouest
                    }
                    double len = Math.sqrt(x * x + y * y + z * z);
                    x /= len; y /= len; z /= len;
                    int rgb = monde != null ? monde(monde, seed, x, y, z) : color(style, atmosphere, seed, x, y, z);
                    img.setPixelRGBA(u, f * RES + v, abgr(rgb));
                }
            }
        }
        rl = RebirthMod.id("planet/" + Integer.toHexString(key.hashCode()));
        Minecraft.getInstance().getTextureManager().register(rl, new DynamicTexture(img));
        CACHE.put(key, rl);
        return rl;
    }

    /** Les pixels de cette texture, pour la peindre ailleurs que dans l'espace. */
    @javax.annotation.Nullable
    public static NativeImage pixels(String id, String style, int atmosphere) { return Minecraft.getInstance().getTextureManager().getTexture(get(id, style, atmosphere)) instanceof DynamicTexture t ? t.getPixels() : null; }

    public static void clear() {
        for (ResourceLocation rl : CACHE.values()) Minecraft.getInstance().getTextureManager().release(rl);
        CACHE.clear();
    }

    private static int abgr(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return 0xFF000000 | (b << 16) | (g << 8) | r;
    }

    // ------------------------------------------------------------------ bruit

    private static double hash(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x632BE59BD9B4E019L) ^ (y * 0x85157AF5L) ^ (z * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    private static double valueNoise(long seed, double x, double y, double z) {
        int x0 = Mth.floor(x), y0 = Mth.floor(y), z0 = Mth.floor(z);
        double fx = x - x0, fy = y - y0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz);
        double r = 0;
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) for (int k = 0; k < 2; k++) {
            double w = (i == 0 ? 1 - fx : fx) * (j == 0 ? 1 - fy : fy) * (k == 0 ? 1 - fz : fz);
            r += w * hash(seed, x0 + i, y0 + j, z0 + k);
        }
        return r;
    }

    private static double fbm(long seed, double x, double y, double z) {
        double sum = 0, amp = 0.55, freq = 2.2, norm = 0;
        for (int o = 0; o < 4; o++) {
            sum += amp * valueNoise(seed + o * 1013, x * freq, y * freq, z * freq);
            norm += amp;
            amp *= 0.5;
            freq *= 2.1;
        }
        return sum / norm;
    }

    // ------------------------------------------------------------------ palettes

    private static int mix(int a, int b, double t) {
        t = Mth.clamp(t, 0, 1);
        int r = (int) Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int g = (int) Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return (r << 16) | (g << 8) | bl;
    }

    private static int shade(int c, double k) {
        int r = (int) Mth.clamp(((c >> 16) & 255) * k, 0, 255), g = (int) Mth.clamp(((c >> 8) & 255) * k, 0, 255), b = (int) Mth.clamp((c & 255) * k, 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    /** Un monde à lui : vu de l'espace, il a les couleurs de son sol, de sa roche et de sa mer. */
    private static int monde(fr.wecraft.rebirth.monde.Mondes.Monde m, long seed, double x, double y, double z) {
        double n = fbm(seed, x, y, z), n2 = fbm(seed + 77, x * 2.3, y * 2.3, z * 2.3), j = 0.92 + 0.16 * hash(seed + 7, (int) (x * 64), (int) (y * 64), (int) (z * 64));
        var b = m.blocs;
        int s1 = hex(b.get(0).c1), s2 = hex(b.get(0).c2), r1 = hex(b.get(1).c1), r2 = hex(b.get(1).c2), t = hex(b.get(Math.min(2, b.size() - 1)).c2), c;
        if (m.mer > 0 && !m.loi.equals("croute") && n < (m.mer > 82 ? 0.55 : 0.42)) c = mix(0x16324A, m.loi.equals("radiation") ? 0x2A8AFF : 0x3A8098, n * 1.8);
        else if (n > 0.64) c = mix(r1, r2, (n - 0.64) * 5);
        else c = mix(s1, s2, (n - 0.3) * 2.2);
        if (n2 > 0.71) c = mix(c, t, 0.75);
        return shade(c, j);
    }
    private static int hex(String s) { return Integer.parseInt(s.substring(1), 16); }

    static int color(String style, int atmo, long seed, double x, double y, double z) {
        double n = fbm(seed, x, y, z);
        double lat = Math.abs(y);
        double j = 0.9 + 0.2 * hash(seed + 7, (int) (x * 64), (int) (y * 64), (int) (z * 64)); // grain « pixel »
        int c;
        switch (style) {
            case "star" -> {
                // Granulation : cellules brillantes, bords plus sombres, taches rares
                int hot = mix(atmo, 0xFFFFFF, 0.55), cool = mix(atmo, 0x802000, 0.25);
                c = n > 0.70 ? mix(cool, 0x401000, 0.4) : mix(cool, hot, Math.min(1, n * 1.6));
            }
            case "earth" -> {
                if (lat > 0.88) c = 0xF2F6FA;
                else if (n > 0.53) c = n > 0.66 ? 0x8A7A55 : mix(0x4E8A3A, 0x6E9A48, (n - 0.53) * 8);
                else c = mix(0x1E4E9A, 0x3A78C8, n * 2);
            }
            case "titan" -> c = (lat > 0.72 && n > 0.47) ? 0x3A2A18 : mix(0xB07838, 0xE0A858, n);
            case "io" -> c = n > 0.70 ? 0x3A2818 : n > 0.62 ? 0xD06A20 : n < 0.33 ? 0xF4F0D0 : mix(0xE0C050, 0xF0E070, n);
            case "lava" -> c = Math.abs(n - 0.5) < 0.025 || n > 0.72 ? 0xFF7A20 : mix(0x2A2220, 0x4A3A34, n);
            case "lava_methane" -> c = n > 0.68 ? 0xF0C040 : Math.abs(n - 0.48) < 0.02 ? 0xFF5010 : mix(0x501810, 0x7A3020, n);
            case "ocean" -> c = n > 0.70 ? 0x8A9A60 : mix(0x1A3E8A, 0x3A70C0, n * 1.5);
            case "ocean_ice" -> c = n > 0.55 || lat > 0.8 ? mix(0xDCEAF4, 0xFFFFFF, n) : mix(0x2A5A9A, 0x4A88C8, n);
            case "ocean_cold" -> c = lat > 0.78 ? 0xE8F2FA : n > 0.66 ? 0x6A6A70 : mix(0x163A6A, 0x2A6A8A, n * 1.4);
            case "tidal" -> {
                if (x > 0.35) c = mix(0xC0602A, 0xE09040, n);
                else if (x < -0.35) c = mix(0xDCEAF4, 0xFFFFFF, n);
                else c = n > 0.5 ? mix(0x4E8A3A, 0x7AA050, n) : mix(0x2A6AB0, 0x4A88C8, n);
            }
            case "ice_white" -> c = mix(0xC8D8E4, 0xFFFFFF, n);
            case "ice_blue" -> c = mix(0x3A5AC0, 0x7A9AE8, n);
            case "ice_cyan" -> c = mix(0x6AC8D0, 0xB0F0F0, n);
            case "ice_grey" -> c = mix(0x8A98A4, 0xD0D8E0, n);
            case "rocky_grey" -> c = n > 0.68 ? 0x5A5A5A : mix(0x8A8A8A, 0xB8B8B8, n);
            case "rocky_dark" -> c = n > 0.66 ? 0x2A2C30 : mix(0x4A4E56, 0x7A808A, n);
            case "desert_red" -> c = lat > 0.9 ? 0xF0E8E0 : mix(0x9A4A28, 0xD07A48, n);
            case "toxic_yellow" -> c = mix(0xC8A040, 0xF0D890, 0.5 + 0.5 * Math.sin(y * 9 + n * 6));
            case "gas_orange", "gas_pale", "gas_purple", "gas_blue" -> {
                int a, b;
                switch (style) {
                    case "gas_orange" -> { a = 0xB0703A; b = 0xF0D8B0; }
                    case "gas_purple" -> { a = 0x5A3A9A; b = 0xD0B8F8; }
                    case "gas_blue" -> { a = 0x2A4A9A; b = 0xA8C8F8; }
                    default -> { a = 0xC8B080; b = 0xF8F0D8; }
                }
                c = mix(a, b, 0.5 + 0.5 * Math.sin(y * 14 + (n - 0.5) * 7));
            }
            default -> c = mix(shade(atmo, 0.5), atmo, n);
        }
        return shade(c, j);
    }

    private PlanetTextures() {}
}
