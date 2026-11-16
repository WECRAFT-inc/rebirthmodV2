package fr.wecraft.rebirth.client.identity;

import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.uniform.UniformPainter;
import fr.wecraft.rebirth.identity.UnitPatchItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Atelier de l'écusson d'unité : forme, couleurs, motif et sigle, avec aperçu brodé. */
public class UnitPatchScreen extends MeridianPanel {
    private static final String[] PALETTE = {"13233b", "0b1320", "1f4e8c", "2fb3c2", "62e6f2", "3d4a35", "8a9a6a", "c9b48a",
            "7a1f2b", "c8333f", "e07a2a", "e0b94a", "f3efe4", "e8eef0", "2b2b2b", "a88dff"};
    private static final String[] SHAPE_NAMES = {"Bouclier", "Rond", "Carré", "Losange"};
    private static final String[] ICON_NAMES = {"Étoile", "Engrenage", "Croix", "Ailes", "Boussole", "Pousse", "Atome", "Crâne",
            "Ancre", "Éclair", "Œil", "Planète", "Épée", "Clé", "Flamme"};
    private static final ResourceLocation PREVIEW = RebirthMod.id("dynamic/unit_patch_editor");
    private static final int PW = 104, PH = 120;
    private static DynamicTexture tex;

    private final boolean offhand;
    private int shape, icon, bg = 0, bd = 11, fg = 11;
    private String sigle = "";
    private EditBox field;
    private String shown = null;

    public static void open(boolean offhand, String design) { Minecraft.getInstance().setScreen(new UnitPatchScreen(offhand, design)); }

    UnitPatchScreen(boolean offhand, String design) {
        super("Écusson d'unité");
        this.offhand = offhand; pw = 420; ph = 262; tag = "Atelier de broderie";
        String[] p = UniformPainter.cleanPatch(design).split(";", -1);
        if (p.length >= 6) {
            shape = Math.max(0, java.util.Arrays.asList(UniformPainter.SHAPES).indexOf(p[0]));
            icon = Math.max(0, java.util.Arrays.asList(UniformPainter.ICONS).indexOf(p[3]));
            bg = idx(p[1], 0); bd = idx(p[2], 11); fg = idx(p[4], 11); sigle = p[5];
        }
    }

    private static int idx(String hex, int def) { for (int i = 0; i < PALETTE.length; i++) if (PALETTE[i].equals(hex)) return i; return def; }

    String design() {
        return UniformPainter.SHAPES[shape] + ";" + PALETTE[bg] + ";" + PALETTE[bd] + ";" + UniformPainter.ICONS[icon] + ";" + PALETTE[fg] + ";" + (field != null ? field.getValue() : sigle);
    }

    private void keep() { if (field != null) sigle = field.getValue(); }

    @Override
    protected void init() {
        super.init();
        int x = px + 22, y = py + 50, cw = 250;
        int tw = (cw - 3 * 4) / 4;
        for (int i = 0; i < 4; i++) { int k = i; button(SHAPE_NAMES[i], x + i * (tw + 4), y, tw, Style.TAB, () -> { keep(); shape = k; rebuildWidgets(); }).selected(shape == i); }
        y += 34;
        button("◀", x, y, 22, Style.GHOST, () -> { keep(); icon = Math.floorMod(icon - 1, UniformPainter.ICONS.length); rebuildWidgets(); });
        button("Motif : " + ICON_NAMES[icon], x + 26, y, cw - 52, Style.GHOST, () -> { keep(); icon = (icon + 1) % UniformPainter.ICONS.length; rebuildWidgets(); });
        button("▶", x + cw - 22, y, 22, Style.GHOST, () -> { keep(); icon = (icon + 1) % UniformPainter.ICONS.length; rebuildWidgets(); });
        y += 28;
        button("Fond ▶", x + 20, y, 70, Style.GHOST, () -> { keep(); bg = (bg + 1) % PALETTE.length; rebuildWidgets(); });
        button("Bordure ▶", x + 110, y, 70, Style.GHOST, () -> { keep(); bd = (bd + 1) % PALETTE.length; rebuildWidgets(); });
        button("Motif ▶", x + 200, y, 50, Style.GHOST, () -> { keep(); fg = (fg + 1) % PALETTE.length; rebuildWidgets(); });
        y += 34;
        field = field(x, y, cw, "Sigle (4 lettres ou chiffres, facultatif)", 4);
        field.setValue(sigle);
        button("Broder", px + pw - 14 - 8 - 110 - 6 - 90, py + ph - 32, 110, Style.SOLID, () -> {
            PacketDistributor.sendToServer(new UnitPatchItem.Edit(offhand, design()));
            onClose();
        });
        button("Annuler", px + pw - 14 - 8 - 90, py + ph - 32, 90, Style.GHOST, this::onClose);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = px + 14, cw = 266;
        card(g, x, py + 30, cw, 172, "Dessin");
        int sy = py + 112 + 4;
        g.fill(x + 8, sy, x + 26, sy + 12, 0xFF000000 | Integer.parseInt(PALETTE[bg], 16));
        g.fill(x + 98, sy, x + 116, sy + 12, 0xFF000000 | Integer.parseInt(PALETTE[bd], 16));
        g.fill(x + 188, sy, x + 206, sy + 12, 0xFF000000 | Integer.parseInt(PALETTE[fg], 16));
        int cx = x + cw + 8, w = pw - 28 - cw - 8;
        card(g, cx, py + 30, w, 172, "Aperçu");
        updatePreview();
        g.blit(PREVIEW, cx + (w - PW) / 2, py + 52, 0, 0, PW, PH, PW, PH);
        text(g, "Accroupi + clic droit avec l'écusson en main : le coudre sur la manche gauche de l'uniforme, ou le retirer.", x, py + 208, pw - 28, MU);
    }

    private void updatePreview() {
        String d = design();
        if (d.equals(shown) && tex != null) return;
        shown = d;
        if (tex == null) {
            tex = new DynamicTexture(PW, PH, true);
            Minecraft.getInstance().getTextureManager().register(PREVIEW, tex);
        }
        UniformPainter.Img im = UniformPainter.unitPatch(d, PW, PH);
        NativeImage n = tex.getPixels();
        if (n == null) return;
        for (int y = 0; y < PH; y++) for (int x = 0; x < PW; x++) {
            int c = im.get(x, y);
            n.setPixelRGBA(x, y, (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16));
        }
        tex.upload();
    }

    @Override public boolean isPauseScreen() { return false; }
}
