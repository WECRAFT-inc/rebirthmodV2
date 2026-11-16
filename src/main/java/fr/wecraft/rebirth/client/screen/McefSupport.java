package fr.wecraft.rebirth.client.screen;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Tout ce qui touche à MCEF (navigateur Chromium intégré). Cette classe n'est chargée que si MCEF est installé.
 * Les écrans du monde ont chacun leur navigateur, fermé dès qu'il n'est plus affiché.
 */
public final class McefSupport {
    private static final int MAX_WORLD_BROWSERS = 12;
    private static final long IDLE_MS = 5000;

    private static final class Entry {
        MCEFBrowser browser;
        ResourceLocation texture;
        String url;
        int w, h;
        long lastUsed;
    }

    private static final Map<String, Entry> WORLD = new HashMap<>();
    private static int seq;

    public static boolean ready() {
        return MCEF.isInitialized();
    }

    /** Texture d'un écran du monde (créée au besoin), ou null si le navigateur n'est pas encore prêt. */
    public static ResourceLocation screenTexture(String key, String url, boolean transparent, int pw, int ph) {
        if (!MCEF.isInitialized()) return null;
        Entry e = WORLD.get(key);
        if (e != null && !e.url.equals(url)) {
            close(e);
            WORLD.remove(key);
            e = null;
        }
        if (e == null) {
            if (WORLD.size() >= MAX_WORLD_BROWSERS) return null;
            e = new Entry();
            e.url = url;
            e.browser = MCEF.createBrowser(url, transparent, pw, ph);
            e.w = pw;
            e.h = ph;
            final MCEFBrowser b = e.browser;
            e.texture = RebirthMod.id("screen_browser/" + (seq++));
            Minecraft.getInstance().getTextureManager().register(e.texture, new BrowserTexture(b));
            WORLD.put(key, e);
        } else if (e.w != pw || e.h != ph) {
            e.browser.resize(pw, ph);
            e.w = pw;
            e.h = ph;
        }
        e.lastUsed = System.currentTimeMillis();
        return e.browser.getRenderer().getTextureID() == 0 ? null : e.texture;
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        for (Iterator<Entry> it = WORLD.values().iterator(); it.hasNext();) {
            Entry e = it.next();
            if (now - e.lastUsed > IDLE_MS) {
                close(e);
                it.remove();
            }
        }
    }

    public static void closeAll() {
        WORLD.values().forEach(McefSupport::close);
        WORLD.clear();
    }

    private static void close(Entry e) {
        try {
            Minecraft.getInstance().getTextureManager().release(e.texture);
        } catch (Exception ignored) {
        }
        try {
            e.browser.close();
        } catch (Exception ignored) {
        }
    }

    /** Texture vanilla qui pointe sur la texture OpenGL du navigateur (pour les RenderType habituels). */
    private static final class BrowserTexture extends AbstractTexture {
        private final MCEFBrowser browser;

        BrowserTexture(MCEFBrowser browser) {
            this.browser = browser;
        }

        @Override
        public void load(ResourceManager manager) {
        }

        @Override
        public int getId() {
            return browser.getRenderer().getTextureID();
        }

        @Override
        public void releaseId() {
            // La texture appartient à MCEF.
        }
    }

    /* ------------------------------------------------------- navigateur d'interface */

    public static BrowserView createView(String url, int pw, int ph) {
        if (!MCEF.isInitialized()) return null;
        MCEFBrowser b = MCEF.createBrowser(url, false, Math.max(64, pw), Math.max(64, ph));
        b.setFocus(true);
        return new View(b);
    }

    private static final class View implements BrowserView {
        private final MCEFBrowser b;
        private int pw = -1, ph = -1, x, y, w, h;

        View(MCEFBrowser b) {
            this.b = b;
        }

        private double scale() {
            return Minecraft.getInstance().getWindow().getGuiScale();
        }

        private int bx(double mx) {
            return (int) ((mx - x) * scale());
        }

        private int by(double my) {
            return (int) ((my - y) * scale());
        }

        @Override
        public void render(GuiGraphics g, int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            int npw = (int) (w * scale()), nph = (int) (h * scale());
            if (npw != pw || nph != ph) {
                pw = npw;
                ph = nph;
                b.resize(Math.max(64, pw), Math.max(64, ph));
            }
            int tex = b.getRenderer().getTextureID();
            if (tex == 0) return;
            g.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, tex);
            BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            var m = g.pose().last().pose();
            buf.addVertex(m, x, y + h, 0).setUv(0, 1).setColor(255, 255, 255, 255);
            buf.addVertex(m, x + w, y + h, 0).setUv(1, 1).setColor(255, 255, 255, 255);
            buf.addVertex(m, x + w, y, 0).setUv(1, 0).setColor(255, 255, 255, 255);
            buf.addVertex(m, x, y, 0).setUv(0, 0).setColor(255, 255, 255, 255);
            BufferUploader.drawWithShader(buf.buildOrThrow());
            RenderSystem.setShaderTexture(0, 0);
            RenderSystem.enableDepthTest();
        }

        @Override
        public void mouseMove(double mx, double my) {
            b.sendMouseMove(bx(mx), by(my));
        }

        @Override
        public void mouseButton(double mx, double my, int button, boolean pressed) {
            if (pressed) b.sendMousePress(bx(mx), by(my), button);
            else b.sendMouseRelease(bx(mx), by(my), button);
            b.setFocus(true);
        }

        @Override
        public void scroll(double mx, double my, double delta) {
            b.sendMouseWheel(bx(mx), by(my), delta, 0);
        }

        @Override
        public void key(int keyCode, int scanCode, int modifiers, boolean pressed) {
            if (pressed) b.sendKeyPress(keyCode, scanCode, modifiers);
            else b.sendKeyRelease(keyCode, scanCode, modifiers);
        }

        @Override
        public void typed(char c, int modifiers) {
            b.sendKeyTyped(c, modifiers);
        }

        @Override
        public String url() {
            String u = b.getURL();
            return u == null ? "" : u;
        }

        @Override
        public void close() {
            b.close();
        }
    }

    private McefSupport() {}
}
