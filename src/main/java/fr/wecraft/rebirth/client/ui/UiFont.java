package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * Police des écrans de bord : un {@link Font} ordinaire dont la police par défaut est celle de l'interface, au corps
 * exact de l'échelle d'affichage (un pixel de lettre = un pixel d'écran). Les écrans qui dessinent avec leur champ
 * {@code font}, les champs de saisie et le découpage en lignes en profitent sans autre changement.
 */
public final class UiFont {
    private UiFont() {}

    private static final int[] BODY = {6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 36, 40, 44, 48, 56, 64};
    private static Font font, base;
    private static ResourceLocation body, bold;
    private static final ResourceLocation BOLD = RebirthMod.id("hud_bold");

    /** Sans ombre portée, et le gras prend la vraie police grasse (le jeu, lui, dessine deux fois la lettre décalée). */
    private static final class Clean extends Font {
        Clean(Function<ResourceLocation, FontSet> f) { super(f, false); }

        @Override
        public int drawInBatch(String s, float x, float y, int c, boolean shadow, org.joml.Matrix4f m, net.minecraft.client.renderer.MultiBufferSource b, DisplayMode d, int bg, int light, boolean bidi) {
            return super.drawInBatch(s, x, y, c, false, m, b, d, bg, light, bidi);
        }

        @Override
        public int drawInBatch(net.minecraft.util.FormattedCharSequence s, float x, float y, int c, boolean shadow, org.joml.Matrix4f m, net.minecraft.client.renderer.MultiBufferSource b, DisplayMode d, int bg, int light) {
            return super.drawInBatch((net.minecraft.util.FormattedCharSequence) sink -> s.accept((i, st, cp) -> sink.accept(i, st.isBold() ? st.withBold(false).withFont(st.getFont().equals(Style.DEFAULT_FONT) ? BOLD : st.getFont()) : st, cp)), x, y, c, false, m, b, d, bg, light);
        }
    }

    public static Font get() {
        Font mcf = Minecraft.getInstance().font;
        int want = Math.round(10 * Gfx.scale()), k = 0;
        for (int i = 1; i < BODY.length; i++) if (Math.abs(BODY[i] - want) < Math.abs(BODY[k] - want)) k = i;
        body = RebirthMod.id("hud/r" + BODY[k]); bold = RebirthMod.id("hud/b" + BODY[k]);
        if (font != null && base == mcf) return font;
        try {
            var f = Font.class.getDeclaredField("fonts");
            f.setAccessible(true);
            @SuppressWarnings("unchecked") Function<ResourceLocation, FontSet> src = (Function<ResourceLocation, FontSet>) f.get(mcf);
            font = new Clean(id -> src.apply(id.equals(Style.DEFAULT_FONT) ? body : id.equals(BOLD) ? bold : id));
            base = mcf;
            return font;
        } catch (ReflectiveOperationException | RuntimeException e) {
            RebirthMod.LOGGER.warn("Police d'interface indisponible : {}", e.toString());
            base = mcf;
            return font = mcf;
        }
    }
}
