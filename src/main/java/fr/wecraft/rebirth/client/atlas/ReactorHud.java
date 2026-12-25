package fr.wecraft.rebirth.client.atlas;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.giant.GiantMesh;
import fr.wecraft.rebirth.client.giant.GiantRenderer;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.giant.Machines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Réacteur en surchauffe : tableau des vannes affiché à ceux qui sont autour, et les vannes elles-mêmes sur la dalle. */
public final class ReactorHud {
    private ReactorHud() {}

    private static boolean on;
    private static float heat, shown, k;
    private static final int[] valve = new int[4];
    private static int full = 1000, hand = -1;
    private static long at, since;

    public static void on(JsonObject o) {
        long now = System.currentTimeMillis();
        boolean was = on && now - at < 4000;
        on = ChipData.bool(o, "on"); heat = o.get("heat").getAsFloat(); full = Math.max(1, o.get("full").getAsInt());
        hand = o.get("hand").getAsInt(); k = o.get("k").getAsFloat(); at = now;
        if (!was) { since = now; shown = heat; }
        JsonArray v = ChipData.arr(o, "v");
        for (int i = 0; i < 4 && i < v.size(); i++) valve[i] = v.get(i).getAsInt();
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (!on || mc.player == null || mc.options.hideGui || now - at > 3000) return;
        shown += (heat - shown) * 0.08f;
        float in = Math.min(1, (now - since) / 260f); in = 1 - (1 - in) * (1 - in);
        int w = 138, h = 118, x = Math.round(g.guiWidth() - (w + 10) * in), y = Math.max(8, g.guiHeight() / 2 - h / 2);
        int c = shown > .75f ? RED : AMB;
        boolean blink = shown > .75f && now / 300 % 2 == 0;
        g.pose().pushPose(); g.pose().translate(0, 0, 200);
        Gfx.glow(g, x, y, w, h, 8, c & 0xFFFFFF | (blink ? 0x48000000 : 0x20000000), 8);
        Gfx.roundRect(g, x, y, w, h, 8, 0xE80F171C, 0xF0080D11); Gfx.roundStroke(g, x, y, w, h, 8, hair() * 1.2f, al(c, 0xB0));
        text(g, "Surchauffe", x + 10, y + 8, 0xFFFFFFFF);
        String t = Math.round(150 + shown * 130) + " M°C"; bold(g, t, x + w - 10 - boldWidth(t, 1f), y + 8, 1f, c);
        // colonne de température
        int bx = x + 10, by = y + 24, bh = h - 34;
        Gfx.roundRect(g, bx, by, 9, bh, 3, 0x40BFE4EC, 0x28BFE4EC);
        float fh = Math.max(4, bh * Mth.clamp(shown, 0, 1)); Gfx.roundRect(g, bx, by + bh - fh, 9, fh, 3, Gfx.mix(0xFFFFB02E, 0xFFFF3B30, Mth.clamp(shown, 0, 1)), 0xFFE07A1C);
        Gfx.line(g, bx - 1, by + bh * .25f, bx + 12, by + bh * .25f, 1.4f, RED, RED);
        // quatre vannes autour de la dalle, vues de dessus
        float cx = x + 78, cy = y + 61;
        float[][] p = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        Gfx.roundStroke(g, cx - 13, cy - 13, 26, 26, 13, hair() * 1.6f, al(c, 0x90)); Gfx.roundStroke(g, cx - 7, cy - 7, 14, 14, 7, hair() * 1.6f, al(c, blink ? 0xFF : 0x70));
        int open = 0;
        for (int i = 0; i < 4; i++) {
            float vx = cx + p[i][0] * 32, vy = cy + p[i][1] * 28, r = 8; boolean o = valve[i] > 0; if (o) open++;
            int vc = o ? CY : c;
            Gfx.line(g, cx + p[i][0] * 14, cy + p[i][1] * 14, vx - p[i][0] * r, vy - p[i][1] * r, 1.6f, al(vc, 0x90), al(vc, 0x90));
            Gfx.roundRect(g, vx - r, vy - r, 2 * r, 2 * r, r, o ? 0xE0123038 : 0xE0261A10, o ? 0xE00C2027 : 0xE01B120B); Gfx.roundStroke(g, vx - r, vy - r, 2 * r, 2 * r, r, hair() * 1.4f, vc);
            if (o) { String s = String.valueOf(Math.max(1, (valve[i] - (int) ((now - at) / 50)) / 20)); small(g, s, Math.round(vx - smallWidth(s) / 2f), Math.round(vy - 3), 0xFFFFFFFF); }
            else { // volant fermé ; la manœuvre en cours le remplit
                if (hand == i) ring(g, vx, vy, r - 2.4f, k, 0xFFFFFFFF); Gfx.line(g, vx - 3, vy - 3, vx + 3, vy + 3, 1.6f, vc, vc); Gfx.line(g, vx - 3, vy + 3, vx + 3, vy - 3, 1.6f, vc, vc);
            }
        }
        String s = open == 0 ? "Ouvrir les vannes" : open == 1 ? "Une seule ne suffit pas" : "Refroidissement";
        small(g, s, Math.round(cx - smallWidth(s) / 2f), y + h - 13, open >= 2 ? CY : MUTED);
        g.pose().popPose();
    }

    private static void ring(GuiGraphics g, float x, float y, float r, float k, int c) {
        int n = Math.max(1, Math.round(20 * k));
        for (int i = 0; i < n; i++) { double a = -Math.PI / 2 + i * Math.PI / 10, b = a + Math.PI / 10; Gfx.line(g, x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, x + (float) Math.cos(b) * r, y + (float) Math.sin(b) * r, 2f, c, c); }
    }

    /** Réacteur : la machine, puis ses quatre vannes, dont le volant tourne à l'ouverture. */
    public static class Renderer extends GiantRenderer<Machines.Fusion> {
        public Renderer(BlockEntityRendererProvider.Context c) { super(c); }

        @Override
        public void render(Machines.Fusion be, float pt, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
            super.render(be, pt, pose, buf, light, overlay);
            GiantMesh body = GiantMesh.get("reactor_valve"), wheel = GiantMesh.get("reactor_wheel");
            if (be.getLevel() == null || body == null || wheel == null) return;
            var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            if (be.renderBox().distanceToSqr(cam) > 48 * 48) return;
            int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(be.facing()));
            pose.pushPose();
            pose.translate(0.5, 0, 0.5); pose.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot())); pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            for (int i = 0; i < 4; i++) {
                int[] v = Machines.Fusion.VALVES[i];
                pose.pushPose();
                pose.translate(v[0], 5.2f, v[1]); pose.mulPose(Axis.YP.rotationDegrees(v[2]));
                body.part(pose.last(), buf, lit, 0, -1);
                pose.translate(0, 14.6f, 0); pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, be.wheelO[i], be.wheel[i]) * 540));
                wheel.part(pose.last(), buf, lit, 0, -1);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    public static void init(IEventBus bus) {
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(RebirthMod.id("reactor"), (g, dt) -> hud(g)));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(fr.wecraft.rebirth.registry.ModBlockEntities.FUSION_REACTOR.get(), Renderer::new));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> on = false);
    }

    /** Captures de contrôle. */
    public static void demo(float h, int a, int b, int c, int d, int turning, float part) {
        on = true; heat = shown = h; valve[0] = a; valve[1] = b; valve[2] = c; valve[3] = d; hand = turning; k = part; at = System.currentTimeMillis() + 60_000; since = 0;
    }
    public static void hide() { on = false; }
}
