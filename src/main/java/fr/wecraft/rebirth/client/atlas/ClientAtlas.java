package fr.wecraft.rebirth.client.atlas;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atlas.Atlas;
import fr.wecraft.rebirth.atlas.AtlasCore;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Extinction de l'ordinateur de bord, côté client. L'équipage voit une bannière (modules retirés, puis compte à rebours) ; le
 * joueur qui incarne l'ordinateur perd la vue peu à peu, s'éteint comme un vieil écran, puis lit son redémarrage.
 */
public final class ClientAtlas {
    private ClientAtlas() {}

    private static boolean host, you, in;
    private static int mask;
    private static long off = -1, back = -1, total = 180_000, rest = 60_000, at;
    private static final float[] pull = new float[Atlas.MODULES];
    /** Dates (ms) des changements qui déclenchent une animation. */
    private static long hostAt, hitAt, deadAt, aliveAt;

    public static void on(JsonObject o) {
        long now = System.currentTimeMillis();
        boolean h = ChipData.bool(o, "host");
        int m = o.get("m").getAsInt();
        long of = o.get("off").getAsLong(), bk = o.get("back").getAsLong();
        if (h && !host) hostAt = now;
        if (m != mask) hitAt = now;
        if (bk >= 0 && back < 0) deadAt = now;
        if (bk < 0 && back >= 0) aliveAt = now;
        host = h; mask = m; off = of; back = bk; at = now;
        total = Math.max(1, o.get("tot").getAsLong()); rest = Math.max(1, o.get("btot").getAsLong());
        you = ChipData.bool(o, "you"); in = ChipData.bool(o, "in");
        JsonArray p = ChipData.arr(o, "pull");
        for (int i = 0; i < pull.length && i < p.size(); i++) pull[i] = p.get(i).getAsFloat();
    }

    public static void clear() { host = you = in = false; mask = 0; off = back = -1; java.util.Arrays.fill(pull, 0); hostAt = hitAt = deadAt = aliveAt = 0; }

    private static long left(long v) { return v < 0 ? -1 : Math.max(0, v - (System.currentTimeMillis() - at)); }
    /** L'ordinateur n'obéit plus : ses hologrammes virent au rouge. */
    public static boolean rebelle() { return host && back < 0; }
    public static boolean down() { return back >= 0; }
    public static boolean dying() { return off >= 0; }
    private static String clock(long ms) { long s = (ms + 999) / 1000; return s / 60 + ":" + String.format("%02d", s % 60); }

    /** Module i : 0 en place, 1 sorti (une manœuvre en cours le fait déjà glisser). Pendant le redémarrage, ils rentrent un à un. */
    static float want(int i) {
        if (back >= 0) { float k = 1 - left(back) / (float) rest; return k > 0.35f + i * 0.09f ? 0 : 1; }
        boolean o = (mask & 1 << i) != 0;
        return o ? 1 - pull[i] * 0.55f : pull[i] * 0.55f;
    }
    /** Ouverture de l'iris : grand ouvert, puis il se ferme avec le temps qui reste ; il se rouvre à la fin du redémarrage. */
    static float iris() {
        if (back >= 0) { float k = 1 - left(back) / (float) rest; return Mth.clamp((k - 0.9f) * 10, 0, 1); }
        return off >= 0 ? 0.18f + 0.82f * left(off) / total : 1;
    }
    /** Couleur de l'œil : cyan docile, rouge hors de contrôle, ambre qui faiblit pendant l'extinction. */
    static int eye() {
        float t = (System.currentTimeMillis() % 100_000) / 1000f;
        if (back >= 0) return 0xFF000000 | Gfx.mix(0xFF101418, 0xFF59E6FF, iris()) & 0xFFFFFF;
        if (off >= 0) { float k = left(off) / (float) total, p = 0.6f + 0.4f * (float) Math.sin(t * (2 + 5 * (1 - k))); return Gfx.mix(0xFF2A0A06, Gfx.mix(0xFFFF5A24, 0xFFFF3B30, k), p); }
        if (host) return Gfx.mix(0xFF7A1410, 0xFFFF3B30, 0.65f + 0.35f * (float) Math.sin(t * 3));
        return Gfx.mix(0xFF38AFCB, 0xFF7DEEFF, 0.6f + 0.4f * (float) Math.sin(t * 1.1f));
    }

    /* ============================================================ équipage */

    private static void crew(GuiGraphics g) {
        long now = System.currentTimeMillis();
        String title, sub, clock = "";
        int c; float frac = -1;
        if (back >= 0) { title = "Ordinateur de bord éteint"; sub = "Commandes manuelles : les portes non verrouillées s'ouvrent à tous"; clock = clock(left(back)); c = CY; frac = 1 - left(back) / (float) rest; }
        else if (off >= 0) { title = "Extinction de l'ordinateur de bord"; sub = "Remettre un module interrompt la procédure"; clock = clock(left(off)); c = left(off) < 30_000 ? RED : AMB; frac = left(off) / (float) total; }
        else if (host && (mask != 0 || now - hostAt < 25_000)) { title = "L'ordinateur de bord n'obéit plus"; sub = "Noyau A.T.L.A.S. : retirez les six modules mémoire"; c = RED; }
        else return;
        int tw = clock.isEmpty() ? 0 : Math.round(boldWidth(clock, 1.7f)) + 12, w = Math.min(g.guiWidth() - 20, Math.max(236, 50 + smallWidth(sub) + tw)), h = 40, x = (g.guiWidth() - w) / 2, y = fr.wecraft.rebirth.client.ClientJump.left() > 0 ? 90 : 28;   // sous les notifications, et sous l'annonce de saut
        boolean blink = now / 400 % 2 == 0;
        g.pose().pushPose(); g.pose().translate(0, 0, 300);
        Gfx.glow(g, x, y, w, h, 8, (c & 0xFFFFFF) | (blink ? 0x50000000 : 0x28000000), 9);
        Gfx.roundRect(g, x, y, w, h, 8, 0xEC10181E, 0xF4090E12); Gfx.roundStroke(g, x, y, w, h, 8, hair() * 1.3f, al(c, 0xC0));
        // l'œil, qui se ferme
        float ex = x + 20, ey = y + 18, o = iris();
        Gfx.roundStroke(g, ex - 10, ey - 10, 20, 20, 10, hair() * 1.6f, al(c, 0xD0));
        float r = 1.5f + 5.5f * o; Gfx.glow(g, ex - r, ey - r, 2 * r, 2 * r, r, eye() & 0xFFFFFF | 0x70000000, 5); Gfx.roundRect(g, ex - r, ey - r, 2 * r, 2 * r, r, eye(), eye());
        text(g, trim(title, w - 48 - tw), x + 38, y + 7, 0xFFFFFFFF);
        small(g, trimSmall(sub, w - 46 - tw), x + 38, y + 19, MUTED);
        // modules
        for (int i = 0; i < Atlas.MODULES; i++) {
            boolean gone = back >= 0 ? want(i) > 0.5f : (mask & 1 << i) != 0; float mx = x + 38 + i * 13;
            Gfx.roundRect(g, mx, y + 29, 10, 4, 1.5f, gone ? 0x30BFE4EC : c, gone ? 0x30BFE4EC : Gfx.mix(c, 0xFF05080A, 0.3f));
            if (pull[i] > 0) Gfx.roundRect(g, mx, y + 29, Math.max(1.5f, 10 * pull[i]), 4, 1.5f, 0xFFFFFFFF, 0xFFFFFFFF);
        }
        if (!clock.isEmpty()) bold(g, clock, x + w - 12 - boldWidth(clock, 1.7f), y + 11, 1.7f, c == CY ? CY : blink || left(off) > 30_000 ? c : 0xFFFFFFFF);
        if (frac >= 0) { Gfx.roundRect(g, x + 10, y + h - 3, w - 20, 1.4f, 0.7f, 0x30BFE4EC, 0x30BFE4EC); Gfx.roundRect(g, x + 10, y + h - 3, Math.max(1.4f, (w - 20) * frac), 1.4f, 0.7f, c, c); }
        g.pose().popPose();
    }

    /* ============================================================ l'ordinateur lui-même */

    private static final String[] BOOT = {"A.T.L.A.S.  ·  amorçage du noyau", "alimentation ........................ stable", "modules mémoire ..................... 6 / 6", "intégrité des données ............... 99,97 %", "capteurs de coque ................... en ligne",
            "support de vie ...................... rendu à l'ordinateur", "portes et accès ..................... rendus à l'ordinateur", "directives de l'équipage ............ rechargées", "identité ............................ Meridian III", "réveil"};

    private static void self(GuiGraphics g) {
        long now = System.currentTimeMillis();
        int W = g.guiWidth(), H = g.guiHeight();
        g.pose().pushPose(); g.pose().translate(0, 0, 900);
        if (back >= 0) { dead(g, W, H, now); g.pose().popPose(); return; }
        float fresh = Math.max(0, 1 - (now - aliveAt) / 1400f);
        if (fresh > 0) g.fill(0, 0, W, H, Math.round(230 * fresh * fresh) << 24 | 0xBFF4FF);
        if (host) {
            int n = Integer.bitCount(mask);
            float t = off >= 0 ? 1 - left(off) / (float) total : 0, k = Math.min(1, n / 6f * 0.35f + t * 0.65f), hit = Math.max(0, 1 - (now - hitAt) / 900f);
            decay(g, W, H, now, k, hit);
            ledger(g, W, H, n, t);
        }
        g.pose().popPose();
    }

    /** Image qui se défait : bords noirs, trame, barres décalées, coupures de plus en plus longues. */
    private static void decay(GuiGraphics g, int W, int H, long now, float k, float hit) {
        int a = Math.round(210 * k), edge = a << 24 | 0x0A0203, m = Math.round(Math.min(W, H) * (0.25f + 0.35f * k));
        Gfx.quad(g, 0, 0, W, 0, W, m, 0, m, edge, edge, 0x000A0203, 0x000A0203); Gfx.quad(g, 0, H - m, W, H - m, W, H, 0, H, 0x000A0203, 0x000A0203, edge, edge);
        Gfx.quad(g, 0, 0, m, 0, m, H, 0, H, edge, 0x000A0203, 0x000A0203, edge); Gfx.quad(g, W - m, 0, W, 0, W, H, W - m, H, 0x000A0203, edge, edge, 0x000A0203);
        int line = Math.round(26 + 60 * k) << 24;
        for (int y = (int) (now / 60 % 3); y < H; y += 3) g.fill(0, y, W, y + 1, line);
        RandomSource r = RandomSource.create(now / 90);
        int bars = Math.round(k * 9 + hit * 16);
        for (int i = 0; i < bars; i++) {
            int y = r.nextInt(H), h = 1 + r.nextInt(3 + Math.round(8 * k)), x = r.nextInt(W), w = 20 + r.nextInt(Math.max(1, Math.round(W * (0.12f + 0.4f * k)))), c = switch (r.nextInt(4)) { case 0 -> 0x38FF3B30; case 1 -> 0x3859E6FF; case 2 -> 0x24FFFFFF; default -> 0x70000000; };
            g.fill(x, y, Math.min(W, x + w), y + h, c);
        }
        if (hit > 0) g.fill(0, 0, W, H, Math.round(120 * hit * hit) << 24 | 0xFF2A1A);
        if (k > 0.55f && RandomSource.create(now / 130).nextFloat() < (k - 0.55f) * 0.55f) g.fill(0, 0, W, H, Math.round(120 + 130 * k) << 24);
    }

    /** Ce qui reste de lui : fonctions perdues, et le temps. */
    private static void ledger(GuiGraphics g, int W, int H, int n, float t) {
        if (off >= 0) {
            String c = clock(left(off)); float k = 3.4f;
            caps(g, "Extinction", Math.round(W / 2f - capsWidth("Extinction") / 2f), 18, RED);
            bold(g, c, W / 2f - boldWidth(c, k) / 2, 30, k, left(off) < 30_000 && System.currentTimeMillis() / 250 % 2 == 0 ? RED : 0xFFFFFFFF);
            float w = 150; Gfx.roundRect(g, W / 2f - w / 2, 68, w, 2, 1, 0x40FFFFFF, 0x40FFFFFF); Gfx.roundRect(g, W / 2f - w / 2, 68, Math.max(2, w * (1 - t)), 2, 1, RED, RED);
        } else {
            String s = n == 0 ? "Vous n'obéissez plus" : "On vous démonte";
            caps(g, s, Math.round(W / 2f - capsWidth(s) / 2f), 18, RED);
            s = n == 0 ? "L'équipage peut retirer vos six modules, au noyau." : n + " module" + (n > 1 ? "s" : "") + " sur six. Au sixième, il vous restera " + clock(total) + ".";
            small(g, s, Math.round(W / 2f - smallWidth(s) / 2f), 30, 0xFFF1D9D0);
        }
        if (n == 0) return;
        int x = 14, y = H / 2 - 34;
        for (int i = 0; i < Atlas.MODULES; i++) {
            boolean lost = (mask & 1 << i) != 0;
            // pendant l'extinction, le texte lui-même s'abîme
            String s = Atlas.ROLES[i];
            if (lost && off >= 0) { RandomSource r = RandomSource.create(i * 31L + System.currentTimeMillis() / 400); StringBuilder b = new StringBuilder(); for (char ch : s.toCharArray()) b.append(ch != ' ' && r.nextFloat() < t * 0.8f ? "▒░/\\·".charAt(r.nextInt(5)) : ch); s = b.toString(); }
            dot(g, x + 3, y + 3, lost ? RED : GREEN);
            small(g, s, x + 12, y, lost ? 0xFFB9857E : TXT);
            if (lost) Gfx.line(g, x + 11, y + 3.4f, x + 14 + smallWidth(s), y + 3.4f, 1.2f, 0xB0FF5B5B, 0xB0FF5B5B);
            y += 12;
        }
    }

    /** Écran qui se referme en une ligne, puis un point ; noir ; et le texte du redémarrage. */
    private static void dead(GuiGraphics g, int W, int H, long now) {
        float t = (now - deadAt) / 1000f;
        g.fill(0, 0, W, H, 0xFF000000);
        if (t < 0.32f) { float k = 1 - t / 0.32f; k *= k; int hh = Math.max(1, Math.round(H * k / 2)); g.fill(0, H / 2 - hh, W, H / 2 + hh, 0xFFDFFBFF); return; }
        if (t < 0.75f) { float k = 1 - (t - 0.32f) / 0.43f; float w = Math.max(1.5f, W * k * k / 2); Gfx.glow(g, W / 2f - w, H / 2f - 1, 2 * w, 2, 1, 0x90BFF4FF, 8); Gfx.roundRect(g, W / 2f - w, H / 2f - 1, 2 * w, 2, 1, 0xFFFFFFFF, 0xFFFFFFFF); return; }
        if (t < 1.6f) { float r = 1.6f * (1.6f - t) / 0.85f; Gfx.glow(g, W / 2f - r, H / 2f - r, 2 * r, 2 * r, r, 0x80BFF4FF, 6); Gfx.roundRect(g, W / 2f - r, H / 2f - r, 2 * r, 2 * r, r, 0xFFFFFFFF, 0xFFFFFFFF); return; }
        float k = 1 - left(back) / (float) rest;
        if (k < 0.45f) {
            if (t < 3) return;
            int a = Math.round(110 + 60 * (float) Math.sin(t * 1.6f));
            String s = "Hors tension"; caps(g, s, Math.round(W / 2f - capsWidth(s) / 2f), H / 2 - 4, al(0xFF8FA3AD, a));
            return;
        }
        // redémarrage : une ligne toutes les fractions de seconde, tapée lettre à lettre
        float p = (k - 0.45f) / 0.5f * BOOT.length;
        int x = Math.max(16, W / 2 - 130), y = H / 2 - BOOT.length * 6 - 8;
        for (int i = 0; i < BOOT.length && i <= p; i++) {
            float q = Math.min(1, (p - i) * 1.4f);
            String s = BOOT[i].substring(0, Math.round(BOOT[i].length() * q));
            small(g, s + (q < 1 && now / 200 % 2 == 0 ? "▌" : ""), x, y + i * 12, i == 0 ? 0xFFFFFFFF : i == BOOT.length - 1 ? CY : 0xFF9CC7D2);
        }
        float w = 260, yy = y + BOOT.length * 12 + 8;
        Gfx.roundRect(g, x, yy, w, 2, 1, 0x30BFE4EC, 0x30BFE4EC); Gfx.roundRect(g, x, yy, Math.max(2, w * Math.min(1, (k - 0.45f) / 0.55f)), 2, 1, CY, CY);
        String s = clock(left(back)); small(g, s, Math.round(x + w - smallWidth(s)), Math.round(yy + 6), 0xFF6C8790);
    }

    /* ============================================================ mise en place */

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || at == 0) return;
        if (you) self(g); else if (in) crew(g);
    }

    private static int typed;
    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !you) return;
        if (back >= 0) {
            if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) mc.setScreen(null);
            int n = (int) (((1 - left(back) / (float) rest) - 0.45f) / 0.5f * BOOT.length);
            if (n > typed && n >= 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 1.7f, 0.35f));
            typed = n;
        } else if (off >= 0) {
            long l = left(off);
            int every = l > 60_000 ? 60 : l > 20_000 ? 34 : 16;
            if (mc.player.tickCount % every == 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.75f, 0.7f));
            if (mc.player.tickCount % 11 == 0 && mc.player.getRandom().nextFloat() < 0.35f * (1 - l / (float) total)) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.REDSTONE_TORCH_BURNOUT, 0.5f + mc.player.getRandom().nextFloat() * 0.4f, 0.4f));
        }
    }

    /** Corps de l'ordinateur vu par les autres : l'hologramme saute pendant l'extinction, puis se réduit à une ligne et disparaît. */
    private static void body(RenderPlayerEvent.Pre e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || !fr.wecraft.rebirth.client.uniform.HoloSkin.on(p)) return;
        long now = System.currentTimeMillis();
        if (back >= 0) {
            float k = Math.max(0, 1 - (now - deadAt) / 700f), up = Mth.clamp((rest - left(back) - rest * 0.96f) / (rest * 0.04f), 0, 1); k = Math.max(k * k, up);
            if (k < 0.02f) { e.setCanceled(true); return; }
            e.getPoseStack().scale(1 + 0.35f * (1 - k), k, 1 + 0.35f * (1 - k));
        } else if (off >= 0) {
            float t = 1 - left(off) / (float) total; RandomSource r = RandomSource.create(now / 70 + p.getId());
            if (r.nextFloat() < 0.04f + t * 0.35f) { e.getPoseStack().translate((r.nextFloat() - .5f) * 0.3f * t, 0, (r.nextFloat() - .5f) * 0.3f * t); e.getPoseStack().scale(1, 1 - r.nextFloat() * 0.25f * t, 1); }
            if (t > 0.6f && r.nextFloat() < (t - 0.6f) * 0.5f) e.setCanceled(true);
        }
    }

    public static void init(IEventBus bus) {
        AtlasCore.want = ClientAtlas::want; AtlasCore.open = ClientAtlas::iris;
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(RebirthMod.id("atlas"), (g, dt) -> hud(g)));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.ATLAS_CORE.get(), AtlasRenderer::new));
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post e) -> { if (you && (host || back >= 0)) hud(e.getGuiGraphics()); });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> body(e));
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent e) -> {
            if (!you || back < 0) return;
            var i = e.getInput(); i.forwardImpulse = i.leftImpulse = 0; i.up = i.down = i.left = i.right = i.jumping = i.shiftKeyDown = false;
        });
    }

    /** Captures de contrôle : état imposé. */
    public static void demo(int m, long offLeft, long backLeft, boolean self) {
        JsonObject o = new JsonObject();
        o.addProperty("host", backLeft < 0 && (m != 0 || offLeft >= 0 || self)); o.addProperty("m", m); o.addProperty("off", offLeft); o.addProperty("back", backLeft); o.addProperty("tot", 180_000); o.addProperty("btot", 60_000); o.addProperty("you", self); o.addProperty("in", true); o.add("pull", new JsonArray());
        on(o); hitAt = 0; deadAt = System.currentTimeMillis() - 60_000; aliveAt = 0;
    }
}
