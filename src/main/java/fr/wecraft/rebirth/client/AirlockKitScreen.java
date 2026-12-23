package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.airlock.AirlockKitItem;
import fr.wecraft.rebirth.airlock.AirlockKitPayload;
import fr.wecraft.rebirth.airlock.AirlockShape;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Réglage d'un kit de sas : modèles (humain, drone, vaisseau), dimensions intérieures, forme de la section. */
public class AirlockKitScreen extends Screen {
    private static final int W = 300, H = 250;
    private final InteractionHand hand;
    private int w, h, d, shape, x0, y0;

    public AirlockKitScreen(InteractionHand hand, ItemStack st) {
        super(Component.literal("Sas préfabriqué"));
        this.hand = hand;
        int[] v = AirlockKitItem.dims(st);
        w = v[0]; h = v[1]; d = v[2]; shape = v[3];
    }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        int bw = 90, gap = 6, bx = x0 + (W - 3 * bw - 2 * gap) / 2;
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Humain"), b -> preset(AirlockKitItem.Preset.HUMAN)).bounds(bx, y0 + 30, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Drone"), b -> preset(AirlockKitItem.Preset.DRONE)).bounds(bx + bw + gap, y0 + 30, bw, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Vaisseau"), b -> preset(AirlockKitItem.Preset.SHIP)).bounds(bx + 2 * (bw + gap), y0 + 30, bw, 20).build());
        row(0, "Largeur", () -> w, v -> w = clamp(v, 1, AirlockKitItem.MAX_W));
        row(1, "Hauteur", () -> h, v -> h = clamp(v, 2, AirlockKitItem.MAX_H));
        row(2, "Profondeur", () -> d, v -> d = clamp(v, 1, AirlockKitItem.MAX_D));
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Changer de section"), b -> { shape = (shape + 1) % AirlockShape.values().length; send(); })
                .bounds(x0 + 170, y0 + 140, 110, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Terminé").withStyle(ChatFormatting.AQUA), b -> onClose()).bounds(x0 + W / 2 - 50, y0 + H - 28, 100, 20).build());
    }

    private void row(int i, String label, java.util.function.IntSupplier get, java.util.function.IntConsumer set) {
        int y = y0 + 62 + i * 24;
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("−5"), b -> { set.accept(get.getAsInt() - 5); send(); }).bounds(x0 + 120, y, 30, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("−"), b -> { set.accept(get.getAsInt() - 1); send(); }).bounds(x0 + 152, y, 24, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("+"), b -> { set.accept(get.getAsInt() + 1); send(); }).bounds(x0 + 214, y, 24, 20).build());
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("+5"), b -> { set.accept(get.getAsInt() + 5); send(); }).bounds(x0 + 240, y, 30, 20).build());
    }

    private static int clamp(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }

    private void preset(AirlockKitItem.Preset p) {
        w = p.w; h = p.h; d = p.d;
        send();
    }

    private void send() {
        PacketDistributor.sendToServer(new AirlockKitPayload(hand == InteractionHand.MAIN_HAND, w, h, d, shape));
        if (minecraft != null && minecraft.player != null) AirlockKitItem.setDims(minecraft.player.getItemInHand(hand), w, h, d, shape);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x20000000, 0x50000000);
        fr.wecraft.rebirth.client.ui.Hud.window(g, x0, y0, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        fr.wecraft.rebirth.client.ui.Hud.title(g, minecraft.font, "SAS PRÉFABRIQUÉ", x0 + 14, y0 + 11, fr.wecraft.rebirth.client.ui.Hud.CY);
        String[] lab = {"Largeur", "Hauteur", "Profondeur"};
        int[] val = {w, h, d};
        for (int i = 0; i < 3; i++) {
            int y = y0 + 62 + i * 24;
            g.drawString(font, lab[i], x0 + 14, y + 6, 0xC8D0DA);
            g.drawCenteredString(font, Integer.toString(val[i]), x0 + 195, y + 6, 0xFFFFFF);
        }
        g.drawString(font, "Section : " + AirlockShape.byIndex(shape).label, x0 + 14, y0 + 146, 0xC8D0DA);
        int vol = w * h * d;
        g.drawString(font, "Intérieur " + w + "×" + h + "×" + d + " · " + vol + " m³ · extérieur " + (w + 2) + "×" + (h + 2) + "×" + (d + 2), x0 + 14, y0 + 166, 0x8FA8B0);
        // petite section dessinée
        int cs = Math.max(1, Math.min(5, 36 / (Math.max(w, h) + 2))), sx = x0 + W / 2 - (w + 2) * cs / 2, sy = y0 + 182;
        AirlockShape sh = AirlockShape.byIndex(shape);
        for (int j = 0; j < h + 2; j++) for (int i = 0; i < w + 2; i++) {
            boolean in = i >= 1 && i <= w && j >= 1 && j <= h && !sh.solid(i, j, w, h);
            int px = sx + i * cs, py = sy + (h + 1 - j) * cs;
            g.fill(px, py, px + cs, py + cs, in ? 0x60142832 : 0xFF7FB8C4);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
