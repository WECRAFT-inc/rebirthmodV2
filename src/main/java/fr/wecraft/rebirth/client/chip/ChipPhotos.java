package fr.wecraft.rebirth.client.chip;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.chip.ChipPayloads;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Appareil photo et galerie de la puce. Les photos restent sur l'ordinateur du joueur ({@code rebirth-photos/}) tant
 * qu'il ne les partage pas ; une version réduite part alors au serveur. En mode photo, l'interface du jeu est masquée :
 * clic gauche pour photographier, molette pour zoomer, clic du milieu pour se prendre soi-même, clic droit pour fermer.
 */
public final class ChipPhotos {
    private ChipPhotos() {}

    static final int W = 960, H = 540, SW = 480, SH = 270, MAX = 29_000;
    static boolean shooting;
    static void snapNow() { snap = true; }
    public static boolean shooting() { return shooting; }
    private static boolean snap;
    private static float zoom = 1;
    private static long flash;
    private static CameraType before = CameraType.FIRST_PERSON;

    /* ============================================================ textures */

    /** Texture d'une photo ; {@code ok} faux : illisible ou introuvable. */
    private record Tex(ResourceLocation loc, DynamicTexture tex, int w, int h, boolean ok) {}
    private static final Map<String, Tex> CACHE = new LinkedHashMap<>(32, 0.75f, true);
    private static final java.util.Set<String> ASKED = new java.util.HashSet<>();
    private static int seq;
    private static long lastDecode;

    private static void store(String key, byte[] jpeg) {
        Tex t = null;
        try (var in = ImageIO.createImageInputStream(new ByteArrayInputStream(jpeg))) {
            var rs = ImageIO.getImageReadersByFormatName("jpeg");
            ImageReader r = rs.next();
            r.setInput(in, true, true);
            int w = r.getWidth(0), h = r.getHeight(0);
            if (w > 0 && h > 0 && w <= 1024 && h <= 1024) {   // une image reçue ne peut pas réserver une mémoire énorme
                BufferedImage b = r.read(0);
                NativeImage n = new NativeImage(w, h, false);
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                    int c = b.getRGB(x, y);
                    n.setPixelRGBA(x, y, 0xFF000000 | (c & 0xFF) << 16 | (c & 0xFF00) | (c >> 16 & 0xFF));
                }
                DynamicTexture d = new DynamicTexture(n);
                d.setFilter(true, false);
                ResourceLocation loc = RebirthMod.id("dynamic/chip_photo_" + seq++);
                Minecraft.getInstance().getTextureManager().register(loc, d);
                t = new Tex(loc, d, w, h, true);
            }
            r.dispose();
        } catch (Exception ignored) {}
        CACHE.put(key, t == null ? new Tex(null, null, 1, 1, false) : t);
        while (CACHE.size() > 40) {
            var it = CACHE.entrySet().iterator();
            var e = it.next();
            it.remove();
            ASKED.remove(e.getKey());
            if (e.getValue().ok()) Minecraft.getInstance().getTextureManager().release(e.getValue().loc());
        }
    }

    public static void onRemote(String id, byte[] jpeg) { store("s:" + id, jpeg); }

    /** Photo partagée (demandée au serveur à la première apparition). */
    static boolean drawShared(GuiGraphics g, String id, float x, float y, float w, float h) {
        String k = "s:" + id;
        if (!CACHE.containsKey(k) && ASKED.add(k)) { JsonObject a = new JsonObject(); a.addProperty("op", "photo.get"); a.addProperty("id", id); ClientChip.send(a); }
        return draw(g, k, x, y, w, h);
    }

    static boolean drawLocal(GuiGraphics g, Path f, float x, float y, float w, float h) {
        String k = "f:" + f.getFileName();
        if (!CACHE.containsKey(k) && System.currentTimeMillis() - lastDecode > 30) {   // une lecture par image affichée, au plus
            lastDecode = System.currentTimeMillis();
            try { store(k, Files.readAllBytes(f)); } catch (Exception e) { store(k, new byte[0]); }
        }
        return draw(g, k, x, y, w, h);
    }

    /** Photo partagée ou locale qui remplit le cadre (le trop-plein est coupé), pour le fil vertical. */
    static boolean cover(GuiGraphics g, String id, Path f, float x, float y, float w, float h) {
        if (f != null) drawLocal(g, f, x, y, 0, 0); else drawShared(g, id, x, y, 0, 0);   // charge la texture, ne dessine rien de visible
        Gfx.roundRect(g, x, y, w, h, 3, 0x90060A0E, 0x90060A0E);
        Tex t = CACHE.get(f != null ? "f:" + f.getFileName() : "s:" + id);
        if (t == null) { ChipUi.small(g, "Chargement…", Math.round(x + w / 2 - 20), Math.round(y + h / 2 - 3), ChipUi.FAINT); return false; }
        if (!t.ok()) { ChipUi.small(g, "Photo indisponible", Math.round(x + w / 2 - 30), Math.round(y + h / 2 - 3), ChipUi.FAINT); return false; }
        float k = Math.max(w / t.w(), h / t.h()), rw = w / k, rh = h / k;
        g.flush();
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1);
        g.blit(t.loc(), 0, 0, (t.w() - rw) / 2, (t.h() - rh) / 2, Math.round(rw), Math.round(rh), t.w(), t.h());
        g.pose().popPose();
        return true;
    }

    /** Photo partagée dans un rond ; faux tant qu'elle n'est pas arrivée. */
    static boolean round(GuiGraphics g, String id, float x, float y, float s) {
        if (!CACHE.containsKey("s:" + id)) { drawShared(g, id, x, y, 0, 0); return false; }
        Tex t = CACHE.get("s:" + id);
        if (t == null || !t.ok()) return false;
        Gfx.disc(g, t.loc(), x + s / 2, y + s / 2, s / 2);
        return true;
    }

    private static boolean draw(GuiGraphics g, String key, float x, float y, float w, float h) {
        Tex t = CACHE.get(key);
        if (w <= 0) return t != null && t.ok();
        Gfx.roundRect(g, x, y, w, h, 3, 0x90060A0E, 0x90060A0E);
        if (t != null && t.ok()) {
            g.flush();
            g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(w / t.w(), h / t.h(), 1);
            g.blit(t.loc(), 0, 0, 0, 0, t.w(), t.h(), t.w(), t.h());
            g.pose().popPose();
        } else if (t != null) ChipUi.small(g, "Photo indisponible", Math.round(x + 5), Math.round(y + h / 2 - 3), ChipUi.FAINT);
        Gfx.roundStroke(g, x, y, w, h, 2, ChipUi.hair(), 0x50BFE4EC);
        return t != null && t.ok();
    }

    /* ============================================================ galerie */

    static Path dir() { return Minecraft.getInstance().gameDirectory.toPath().resolve("rebirth-photos"); }
    private static List<Path> list;

    static List<Path> gallery() {
        if (list != null) return list;
        List<Path> l = new ArrayList<>();
        if (Files.isDirectory(dir())) try (var s = Files.list(dir())) {
            s.filter(f -> f.getFileName().toString().endsWith(".jpg")).sorted(Comparator.comparing((Path f) -> f.getFileName().toString()).reversed()).limit(500).forEach(l::add);
        } catch (Exception ignored) {}
        return list = l;
    }

    static void delete(Path f) {
        try { Files.deleteIfExists(f); } catch (Exception ignored) {}
        list = null;
    }

    /** Partage : réduit la photo sous la limite réseau et l'envoie avec son action (msg.send ou feed.post). */
    static void share(Path f, JsonObject action) { share(f, action, false); }

    /** {@code tall} : recadrée au centre en 4:5, le format du fil. */
    static void share(Path f, JsonObject action, boolean tall) {
        try {
            BufferedImage src = ImageIO.read(f.toFile());
            if (tall) { int cw = Math.min(src.getWidth(), src.getHeight() * 4 / 5); src = src.getSubimage((src.getWidth() - cw) / 2, 0, cw, src.getHeight()); }
            BufferedImage b = tall ? resize(src, 384, 480) : resize(src, SW, SH);
            byte[] out = null;
            for (float q = 0.82f; q > 0.15f; q -= 0.12f) { out = jpeg(b, q); if (out.length <= MAX) break; }
            if (out == null || out.length > MAX) out = jpeg(tall ? resize(b, 256, 320) : resize(b, 320, 180), 0.5f);
            PacketDistributor.sendToServer(new ChipPayloads.PhotoUp(action.toString(), out));
        } catch (Exception e) { ClientChip.toast("Photo illisible.", false); }
    }

    /** Photo de profil : carré pris au centre, 128 pixels de côté. */
    static void shareFace(Path f) {
        try {
            BufferedImage src = ImageIO.read(f.toFile());
            int c = Math.min(src.getWidth(), src.getHeight());
            byte[] out = jpeg(resize(src.getSubimage((src.getWidth() - c) / 2, (src.getHeight() - c) / 2, c, c), 128, 128), 0.86f);
            JsonObject a = new JsonObject(); a.addProperty("op", "face.set");
            PacketDistributor.sendToServer(new ChipPayloads.PhotoUp(a.toString(), out));
        } catch (Exception e) { ClientChip.toast("Photo illisible.", false); }
    }

    private static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return o;
    }

    private static byte[] jpeg(BufferedImage b, float q) throws java.io.IOException {
        ImageWriter wr = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam p = wr.getDefaultWriteParam();
        p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(q);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (var os = ImageIO.createImageOutputStream(bo)) { wr.setOutput(os); wr.write(null, new IIOImage(b, null, null), p); }
        wr.dispose();
        return bo.toByteArray();
    }

    /* ============================================================ mode photo */

    static void start() {
        Minecraft mc = Minecraft.getInstance();
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        zoom = 1; shooting = true;
        if (fr.wecraft.rebirth.monde.Mondes.de(mc.level) != null) { JsonObject a = new JsonObject(); a.addProperty("op", "app.open"); a.addProperty("app", "bestiaire"); a.addProperty("with", ""); ClientChip.send(a); }
        mc.setScreen(null);
    }

    static void stop(boolean reopen) {
        if (!shooting) return;
        shooting = false;
        Minecraft mc = Minecraft.getInstance();
        mc.options.setCameraType(before);
        if (reopen && mc.screen == null) mc.setScreen(new ChipScreen(ChipScreen.App.GALLERY));
    }

    static void init() {
        ImageIO.setUseCache(false);
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseButton.Pre e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!shooting || mc.screen != null) return;
            e.setCanceled(true);
            if (e.getAction() != 1) return;
            if (e.getButton() == 0) snap = true;
            else if (e.getButton() == 1) stop(true);
            else if (e.getButton() == 2) mc.options.setCameraType(mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_FRONT);
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> {
            if (!shooting || Minecraft.getInstance().screen != null) return;
            zoom = Math.max(1, Math.min(6, zoom * (e.getScrollDeltaY() > 0 ? 1.15f : 1 / 1.15f)));
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderHandEvent e) -> { if (shooting) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> { if (shooting && e.usedConfiguredFov()) e.setFOV(e.getFOV() / zoom); });
        // La photo est prise juste après le rendu du monde : ni main, ni interface dessus.
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (snap && e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) { snap = false; if (shooting) take(); }
        });
    }

    private static void take() {
        Minecraft mc = Minecraft.getInstance();
        try (NativeImage n = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = n.getWidth(), h = n.getHeight(), cw = Math.min(w, h * 16 / 9), ch = Math.min(h, cw * 9 / 16), x0 = (w - cw) / 2, y0 = (h - ch) / 2;
            BufferedImage b = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < ch; y++) for (int x = 0; x < cw; x++) {
                int c = n.getPixelRGBA(x0 + x, y0 + y);
                b.setRGB(x, y, (c & 0xFF) << 16 | (c & 0xFF00) | (c >> 16 & 0xFF));
            }
            while (b.getWidth() > 2 * W) b = resize(b, b.getWidth() / 2, b.getHeight() / 2);
            Files.createDirectories(dir());
            Path f = dir().resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss.SSS")) + ".jpg");
            Files.write(f, jpeg(resize(b, W, H), 0.9f));
            var sj = mc.options.getCameraType() == CameraType.FIRST_PERSON ? fr.wecraft.rebirth.client.monde.MondeClient.sujet(zoom) : null;
            if (sj != null) {   // une espèce est dans le cadre : elle entre au bestiaire
                JsonObject a = new JsonObject(); a.addProperty("op", "espece"); a.addProperty("id", sj.id()); a.addProperty("e", sj.entite()); if (sj.pos() != null) a.addProperty("pos", sj.pos().asLong());
                share(f, a);
            }
            list = null;
            flash = System.currentTimeMillis();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SPYGLASS_USE, 1.6f, 0.8f));
        } catch (Exception ex) { RebirthMod.LOGGER.warn("Photo impossible : {}", ex.toString()); }
    }

    /** Viseur : cadre 16/9, tiers, zoom et commandes. */
    public static void finder(GuiGraphics g) {
        float W0 = g.guiWidth(), H0 = g.guiHeight(), w = Math.min(W0, H0 * 16 / 9), h = Math.min(H0, w * 9 / 16), x = (W0 - w) / 2, y = (H0 - h) / 2, m = 14, px = ChipUi.hair();
        if (y > 0.5f) { g.fill(0, 0, (int) W0, Math.round(y), 0xB0000000); g.fill(0, Math.round(y + h), (int) W0, (int) H0, 0xB0000000); }
        for (int i = 1; i < 3; i++) {
            Gfx.line(g, x + w * i / 3, y + m, x + w * i / 3, y + h - m, px, 0x30FFFFFF, 0x30FFFFFF);
            Gfx.line(g, x + m, y + h * i / 3, x + w - m, y + h * i / 3, px, 0x30FFFFFF, 0x30FFFFFF);
        }
        float x1 = x + m, y1 = y + m, x2 = x + w - m, y2 = y + h - m, l = 16, t = px * 2;
        for (int k = 0; k < 4; k++) {
            float cx = k % 2 == 0 ? x1 : x2, cy = k < 2 ? y1 : y2, dx = k % 2 == 0 ? l : -l, dy = k < 2 ? l : -l;
            Gfx.line(g, cx, cy, cx + dx, cy, t, 0xE0FFFFFF, 0xE0FFFFFF); Gfx.line(g, cx, cy, cx, cy + dy, t, 0xE0FFFFFF, 0xE0FFFFFF);
        }
        String s = "Clic gauche : photo     Molette : zoom     Clic molette : selfie     Clic droit : fermer";
        int sw = ChipUi.smallWidth(s);
        Gfx.roundRect(g, (W0 - sw) / 2 - 10, y + h - 34, sw + 20, 14, 7, 0x90060A0E, 0x90060A0E);
        ChipUi.small(g, s, Math.round((W0 - sw) / 2), Math.round(y + h - 30), 0xFFEAF4F7);
        var sj = Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON ? fr.wecraft.rebirth.client.monde.MondeClient.sujet(zoom) : null;
        if (sj != null) {
            boolean vu = ChipData.obj(ClientChip.app("bestiaire"), "especes") != null && ChipData.obj(ClientChip.app("bestiaire"), "especes").has(sj.id());
            String nm = vu ? sj.nom() : sj.entite() >= 0 ? "Espèce inconnue : photographiez-la" : "Plante ou roche inconnue"; int tw = ChipUi.smallWidth(nm), c = vu ? 0xFF9FC4CE : 0xFF5CE69A; float tx = (W0 - tw) / 2 - 16;
            Gfx.roundRect(g, tx, y + 30, tw + 32, 15, 7.5f, 0xA0060A0E, 0xA0060A0E); Gfx.roundStroke(g, tx, y + 30, tw + 32, 15, 7.5f, px, c); ChipUi.icon(g, ChipUi.Icon.PAW, tx + 7, y + 32.5f, 10, c); ChipUi.small(g, nm, Math.round(tx + 22), Math.round(y + 35), 0xFFFFFFFF);
            float r = 7; for (int k = 0; k < 4; k++) { float dx = k % 2 == 0 ? -1 : 1, dy = k < 2 ? -1 : 1, cx = W0 / 2 + dx * r, cy = H0 / 2 + dy * r; Gfx.line(g, cx, cy, cx - dx * 4, cy, px * 1.6f, c, c); Gfx.line(g, cx, cy, cx, cy - dy * 4, px * 1.6f, c, c); }
        }
        if (zoom > 1.05f) ChipUi.text(g, String.format(java.util.Locale.FRANCE, "× %.1f", zoom), Math.round(W0 / 2 - 10), Math.round(y + 18), 0xFFFFFFFF);
        float f = 1 - (System.currentTimeMillis() - flash) / 260f;
        if (f > 0 && f <= 1) g.fill(0, 0, (int) W0, (int) H0, (int) (f * 200) << 24 | 0xFFFFFF);
    }
}
