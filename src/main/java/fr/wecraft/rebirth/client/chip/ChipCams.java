package fr.wecraft.rebirth.client.chip;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.camera.CameraHack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Flux de caméras détournés vers la puce : liste, image courante, caméra épinglée à la surimpression. */
public final class ChipCams {
    private ChipCams() {}

    public record Cam(String id, String name, boolean ok) {}
    public static final List<Cam> CAMS = new ArrayList<>();
    public static String selected = "", pinned = "";
    private static String watching = "";
    private static String frameId = "";
    private static long frameAt;
    private static DynamicTexture tex;
    private static final ResourceLocation LOC = RebirthMod.id("dynamic/chip_cam");

    public static void onList(String json) {
        CAMS.clear();
        try {
            for (JsonElement e : JsonParser.parseString(json).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                CAMS.add(new Cam(o.get("id").getAsString(), o.get("name").getAsString(), o.get("ok").getAsBoolean()));
            }
        } catch (RuntimeException ignored) {}
        if (selected.isEmpty() && !CAMS.isEmpty()) selected = CAMS.get(0).id();
    }

    public static void onFrame(String id, int w, int h, byte[] px) {
        if (tex == null || tex.getPixels() == null || tex.getPixels().getWidth() != w || tex.getPixels().getHeight() != h) {
            if (tex != null) tex.close();
            tex = new DynamicTexture(w, h, false);
            Minecraft.getInstance().getTextureManager().register(LOC, tex);
        }
        NativeImage img = tex.getPixels();
        for (int i = 0; i < Math.min(px.length / 2, w * h); i++) {
            int v = (px[2 * i] & 0xFF) << 8 | (px[2 * i + 1] & 0xFF);
            int r = ((v >> 11) & 31) * 255 / 31, g = ((v >> 5) & 63) * 255 / 63, b = (v & 31) * 255 / 31;
            img.setPixelRGBA(i % w, i / w, 0xFF000000 | (b << 16) | (g << 8) | r);
        }
        tex.upload();
        frameId = id;
        frameAt = System.currentTimeMillis();
    }

    /** Caméra à regarder maintenant : celle de l'écran ouvert, sinon celle épinglée si la surimpression est active. */
    public static void tick(boolean screenOpen) {
        String want = screenOpen ? selected : ClientChip.overlay() ? pinned : "";
        if (!want.equals(watching)) {
            watching = want;
            if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new CameraHack.Watch(want));
        }
    }

    public static String name(String id) { for (Cam c : CAMS) if (c.id().equals(id)) return c.name(); return id; }

    /** Dessine le flux (avec bandeau) ; renvoie faux s'il n'y a pas encore d'image. */
    public static boolean draw(GuiGraphics g, String id, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        boolean have = tex != null && id.equals(frameId);
        if (have) g.blit(LOC, x, y, w, h, 0, 0, 96, 54, 96, 54);
        for (int yy = y; yy < y + h; yy += 3) g.fill(x, yy, x + w, yy + 1, 0x30000000);
        var font = Minecraft.getInstance().font;
        boolean blink = (System.currentTimeMillis() / 800) % 2 == 0;
        if (blink) g.fill(x + 4, y + 4, x + 8, y + 8, 0xFFFF4040);
        g.drawString(font, name(id), x + 11, y + 3, 0xFFD9F3F6, true);
        if (!have) g.drawString(font, "Signal en attente…", x + 6, y + h - 12, 0xFF8FA3AD, true);
        else if (System.currentTimeMillis() - frameAt > 6000) g.drawString(font, "Signal perdu", x + 6, y + h - 12, 0xFFFF6B5E, true);
        return have;
    }
}
