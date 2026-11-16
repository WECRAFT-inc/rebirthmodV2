package fr.wecraft.rebirth.client;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Optional;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.space.ClientHyperspace;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/**
 * Lecture de la vidéo du saut : images JPEG (assets/rebirth/hyperspace) décodées à la volée avec stb_image
 * dans une texture dynamique unique. 20 images/s.
 */
public final class HyperspaceVideo {
    public static final ResourceLocation TEXTURE = RebirthMod.id("dynamic/hyperspace_video");
    private static final int FPS = 20, INTRO_FRAMES = 100, LOOP_FRAMES = 160;

    private static byte[][] intro, loop;
    private static DynamicTexture texture;
    private static String shownKey = "";
    private static boolean failed;

    /** Met à jour la texture pour le temps courant ; renvoie false s'il n'y a rien à afficher. */
    public static boolean update(long t) {
        ClientHyperspace.Phase phase = ClientHyperspace.phase(t);
        if (phase == ClientHyperspace.Phase.NONE || failed) return false;
        if (!ensureLoaded()) return false;
        long arrivalStart = Hyperspace.TIMER_DELAY_MS + ClientHyperspace.durationMillis();
        String key;
        byte[] data;
        switch (phase) {
            case INTRO -> {
                int i = (int) Math.min(INTRO_FRAMES - 1, t * FPS / 1000);
                key = "i" + i;
                data = intro[i];
            }
            case LOOP -> {
                int i = (int) (((t - Hyperspace.INTRO_MS) * FPS / 1000) % LOOP_FRAMES);
                key = "l" + i;
                data = loop[i];
            }
            default -> { // ARRIVAL : les 5 premières secondes à l'envers
                int i = (int) Math.max(0, INTRO_FRAMES - 1 - (t - arrivalStart) * FPS / 1000);
                key = "i" + i;
                data = intro[i];
            }
        }
        if (!key.equals(shownKey)) {
            if (!decodeInto(data)) return false;
            shownKey = key;
        }
        return true;
    }

    private static boolean ensureLoaded() {
        if (intro != null) return true;
        try {
            intro = load("intro", INTRO_FRAMES);
            loop = load("loop", LOOP_FRAMES);
            return true;
        } catch (Exception e) {
            RebirthMod.LOGGER.error("Vidéo du saut hyperespace introuvable", e);
            failed = true;
            return false;
        }
    }

    private static byte[][] load(String folder, int count) throws Exception {
        byte[][] out = new byte[count][];
        for (int i = 0; i < count; i++) {
            ResourceLocation rl = RebirthMod.id(String.format("hyperspace/%s/%03d.jpg", folder, i + 1));
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
            if (res.isEmpty()) throw new IllegalStateException("Image manquante : " + rl);
            try (InputStream in = res.get().open()) {
                out[i] = in.readAllBytes();
            }
        }
        return out;
    }

    private static boolean decodeInto(byte[] jpeg) {
        ByteBuffer src = MemoryUtil.memAlloc(jpeg.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            src.put(jpeg).flip();
            IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), c = stack.mallocInt(1);
            ByteBuffer rgba = STBImage.stbi_load_from_memory(src, w, h, c, 4);
            if (rgba == null) {
                RebirthMod.LOGGER.error("Décodage impossible : {}", STBImage.stbi_failure_reason());
                failed = true;
                return false;
            }
            try {
                int width = w.get(0), height = h.get(0);
                if (texture == null || texture.getPixels() == null
                        || texture.getPixels().getWidth() != width || texture.getPixels().getHeight() != height) {
                    if (texture != null) texture.close();
                    texture = new DynamicTexture(width, height, false);
                    Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
                }
                NativeImage img = texture.getPixels();
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int o = (y * width + x) * 4;
                        int r = rgba.get(o) & 0xFF, g = rgba.get(o + 1) & 0xFF, b = rgba.get(o + 2) & 0xFF;
                        img.setPixelRGBA(x, y, 0xFF000000 | (b << 16) | (g << 8) | r); // format ABGR
                    }
                }
                texture.upload();
                return true;
            } finally {
                STBImage.stbi_image_free(rgba);
            }
        } finally {
            MemoryUtil.memFree(src);
        }
    }

    private HyperspaceVideo() {}
}
