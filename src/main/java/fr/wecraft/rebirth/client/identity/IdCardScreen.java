package fr.wecraft.rebirth.client.identity;

import java.util.Locale;
import java.util.UUID;

import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Carte d'identité du registre de bord, façon carte plastifiée : bandeau marine avec le logo du Meridian, fond clair à
 * filigrane concentrique, photo du titulaire tamponnée « EMBARQUÉ » par le contrôle d'embarquement, nom, numéro, signalement, fonction, statut, code-barres
 * et ligne lisible par machine.
 */
public class IdCardScreen extends Screen {
    private static final int W = 344, H = 216, HEAD = 46;
    private static final int NAVY = 0xFF0C1E33, NAVY2 = 0xFF132A44, TEAL = 0xFF3FB6C8, PAPER = 0xFFEDF1F5, PAPER2 = 0xFFE2E8EE,
            INK = 0xFF13212F, LBL = 0xFF5D7487, BLUE = 0xFF2F64C8, GREEN = 0xFF2E8B57;
    private final CompoundTag t;

    public IdCardScreen(CompoundTag t) { super(Component.literal("Carte d'identité")); this.t = t; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x90050A12, 0xC0020408);
        float s = Math.min(2.2f, Math.min((width - 24f) / W, (height - 24f) / H));
        g.pose().pushPose();
        g.pose().translate((width - W * s) / 2f, (height - H * s) / 2f, 0);
        g.pose().scale(s, s, 1);
        card(g);
        g.pose().popPose();
        super.render(g, mx, my, pt);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    private void card(GuiGraphics g) {
        Ui.rrect(g, 3, 5, W + 3, H + 5, 12, 0x60000000);
        Ui.rrect(g, 0, 0, W, H, 12, PAPER);
        // filigrane concentrique
        int[] clip = {0, HEAD, W - 4, H - 24};
        for (int r = 16; r < 140; r += 11) Ui.ring(g, W - 70, 128, r, 1, 0x0F0C1E33, clip);
        // bandeau
        Ui.rrect(g, 0, 0, W, HEAD + 10, 12, NAVY);
        g.fill(0, HEAD, W, HEAD + 10, PAPER);
        g.fillGradient(0, 0, W, HEAD, 0x00000000, 0x30000000);
        g.fill(0, HEAD - 2, W, HEAD, TEAL);
        // emblème du Meridian : le globe et son méridien, percé par la flèche du vaisseau
        logo(g, 9, 6, 34, TEAL);
        Ui.text(g, "MERIDIAN · REGISTRE DE BORD", 48, 11, 0xFFE4EEF6, Ui.BIG, 0.8f);
        Ui.text(g, "CARTE D'IDENTITÉ — REGISTRE NOMINATIF DE BORD", 48, 28, TEAL, Ui.LABEL, 0.9f);
        Ui.right(g, "RNB", W - 14, 13, 0xFFB7C6D4, Ui.TITLE, 1.5f);
        // photo
        int fx = 18, fy = HEAD + 12, fw = 82, fh = 102;
        Ui.rbox(g, fx - 3, fy - 3, fx + fw + 3, fy + fh + 3, 3, 0xFFCAD7E3, 0xFF9DB0C2);
        g.fill(fx, fy, fx + fw, fy + fh, 0xFFB9CCDD);
        ResourceLocation skin = skin();
        int hs = 56, hx = fx + (fw - hs) / 2, hy = fy + 12;
        // épaules (buste) puis visage
        g.blit(skin, fx + 6, hy + hs - 4, fw - 12, fh - hs - 8 + 4, 20, 20, 8, 6, 64, 64);
        g.blit(skin, hx, hy, hs, hs, 8, 8, 8, 8, 64, 64);
        g.blit(skin, hx, hy, hs, hs, 40, 8, 8, 8, 64, 64);
        g.fill(fx, fy + fh - 16, fx + fw, fy + fh, 0xEE13263E);
        Ui.centered(g, number(), fx + fw / 2f, fy + fh - 11, 0xFFE4EEF6, Ui.MONO, 1.5f);
        // pastille verte (puce vérifiée)
        Ui.disc(g, fx + fw - 6, fy + 7, 8, 0xAA9BE3A0);
        Ui.disc(g, fx + fw - 6, fy + 7, 4.5f, 0xFF3E9BD8);
        stamp(g, fx + 19, fy + fh - 25);
        // texte
        int tx = 116, ty = HEAD + 12;
        lbl(g, "NOM", tx, ty);
        String name = (t.getString("first") + " " + t.getString("last")).trim();
        Ui.text(g, name, tx, ty + 11, INK, Ui.width(name, Ui.TITLE, 0.2f) > W - tx - 14 ? Ui.BIG : Ui.TITLE, 0.2f);
        int r2 = ty + 34;
        lbl(g, "N° RNB", tx, r2); val(g, number(), tx, r2 + 9, Ui.BIG);
        // sexe précisé en toutes lettres : il prend la place de l'âge, qui descend à côté du lieu de naissance
        boolean other = "A".equals(t.getString("sex"));
        lbl(g, "SEXE", tx + (other ? 62 : 74), r2);
        if (other) fit(g, fr.wecraft.rebirth.identity.IdentitySheet.sexLabel(t), tx + 62, r2 + 9, 84);
        else val(g, fr.wecraft.rebirth.identity.IdentitySheet.sexLabel(t), tx + 74, r2 + 9, Ui.BIG);
        lbl(g, "TAILLE", tx + 154, r2); val(g, String.format(Locale.FRANCE, "%.2f m", t.getInt("height") / 100.0), tx + 154, r2 + 9, Ui.BIG);
        int r3 = r2 + 28;
        lbl(g, "ÂGE", tx + 108, other ? r3 : r2); val(g, t.getInt("age") + " ans", tx + 108, (other ? r3 : r2) + 9, other ? Ui.SEMI : Ui.BIG);
        lbl(g, "NÉ(E) À", tx, r3); fit(g, t.getString("place").isEmpty() ? "—" : t.getString("place"), tx, r3 + 9, other ? 100 : 146);
        lbl(g, "CORPULENCE", tx + 154, r3); val(g, new String[]{"Mince", "Moyenne", "Forte"}[Math.max(0, Math.min(2, t.getInt("build")))], tx + 154, r3 + 9, Ui.SEMI);
        int r4 = r3 + 24;
        lbl(g, "FONCTION", tx, r4);
        String job = t.getString("job");
        fit(g, job.isEmpty() ? "Membre d'équipage" : cap(job), tx, r4 + 9, 146);
        lbl(g, "DÉLIVRÉE LE", tx + 154, r4); val(g, t.getString("issued"), tx + 154, r4 + 9, Ui.SEMI);
        int r5 = r4 + 24;
        lbl(g, "STATUT DE BORD", tx, r5);
        String st = t.getString("status").isEmpty() ? "En service" : t.getString("status");
        int pw = (int) Ui.width(st, Ui.SEMI, 0) + 14;
        Ui.rrect(g, tx, r5 + 8, tx + pw, r5 + 22, 4, GREEN);
        Ui.text(g, st, tx + 7, r5 + 11, 0xFFEFFAF2, Ui.SEMI);
        barcode(g, W - 128, r5 + 2, 112, 22);
        // ligne lisible par machine
        g.fill(0, H - 24, W, H - 23, 0xFFC9D3DD);
        Ui.rrect(g, 0, H - 23, W, H, 12, PAPER2);
        g.fill(0, H - 23, W, H - 12, PAPER2);
        Ui.text(g, mrz(), 14, H - 16, 0xFF2D3B48, Ui.MONO, 1.6f);
    }

    private void lbl(GuiGraphics g, String s, int x, int y) { Ui.text(g, s, x, y, LBL, Ui.LABEL, 1f); }
    private void val(GuiGraphics g, String s, int x, int y, ResourceLocation f) { Ui.text(g, s, x, y, INK, f); }

    /** Valeur ramenée à la largeur disponible (lieux et métiers longs). */
    private void fit(GuiGraphics g, String s, int x, int y, float max) {
        float k = Math.min(1, max / Math.max(1, Ui.width(s, Ui.SEMI, 0)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - k) * 4, 0);
        g.pose().scale(k, k, 1);
        Ui.text(g, s, 0, 0, INK, Ui.SEMI);
        g.pose().popPose();
    }

    private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private String number() { return String.format(Locale.ROOT, "%06d", t.getInt("number")); }

    public static final ResourceLocation LOGO = ResourceLocation.fromNamespaceAndPath("rebirth", "textures/gui/meridian_logo.png");

    /** Logo du Meridian (blanc sur transparent) teinté de la couleur voulue. */
    public static void logo(GuiGraphics g, int x, int y, int size, int argb) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        g.blit(LOGO, x, y, size, size, 0, 0, 256, 256, 256, 256);
        g.setColor(1, 1, 1, 1);
    }

    /** Tampon du contrôle d'embarquement, penché, à moitié sur la photo. */
    private void stamp(GuiGraphics g, int cx, int cy) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-12));
        g.pose().scale(0.72f, 0.72f, 1);
        int c = 0xC02F64C8, w = 0xFFE9EEF5;
        Ui.rrect(g, -33, -15, 33, 15, 3, c);
        Ui.rrect(g, -32, -14, 32, 14, 2, w);
        Ui.rrect(g, -31, -13, 31, 13, 2, c);
        String d = t.getString("issued");
        inked(g, "CONTRÔLE DE BORD", -8.5f, 0.6f, w, Ui.LABEL, 0.3f);
        inked(g, "EMBARQUÉ", 0.3f, 1f, 0xFFF2F6FF, Ui.SEMI, 0.8f);
        inked(g, d.isEmpty() ? "PASSERELLE A" : "LE " + d, 9f, 0.6f, w, Ui.MONO, 0.4f);
        g.pose().popPose();
    }

    /** Ligne du tampon : centrée sur y, jamais plus large que le cadre (56 px utiles). */
    private static void inked(GuiGraphics g, String s, float y, float k, int col, ResourceLocation f, float sp) {
        k = Math.min(k, 56f / Math.max(1, Ui.width(s, f, sp)));
        g.pose().pushPose();
        g.pose().translate(0, y, 0);
        g.pose().scale(k, k, 1);
        Ui.centered(g, s, 0, -4.5f, col, f, sp);
        g.pose().popPose();
    }

    private void barcode(GuiGraphics g, int x, int y, int w, int h) {
        long seed = t.getInt("number") * 2654435761L + 97;
        int cx = x;
        while (cx < x + w) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int bw = 1 + (int) ((seed >>> 33) % 3), gap = 1 + (int) ((seed >>> 40) % 2);
            if (cx + bw > x + w) break;
            g.fill(cx, y, cx + bw, y + h, 0xFF101820);
            cx += bw + gap;
        }
    }

    private String mrz() {
        String n = ("IDM<" + t.getString("first") + "<" + t.getString("last")).toUpperCase(Locale.ROOT)
                .replaceAll("[ÀÂÄ]", "A").replaceAll("[ÉÈÊË]", "E").replaceAll("[ÎÏ]", "I").replaceAll("[ÔÖ]", "O").replaceAll("[ÙÛÜ]", "U").replace("Ç", "C")
                .replaceAll("[^A-Z<]", "<");
        StringBuilder b = new StringBuilder(n);
        while (b.length() < 30) b.append('<');
        String num = number();
        int check = 0;
        for (int i = 0; i < num.length(); i++) check += (num.charAt(i) - '0') * new int[]{7, 3, 1}[i % 3];
        return b.substring(0, 30) + num + "<" + (check % 10);
    }

    private ResourceLocation skin() {
        if (minecraft != null && minecraft.getConnection() != null && t.hasUUID("owner")) {
            UUID id = t.getUUID("owner");
            PlayerInfo info = minecraft.getConnection().getPlayerInfo(id);
            if (info != null) return info.getSkin().texture();
            return net.minecraft.client.resources.DefaultPlayerSkin.get(id).texture();
        }
        return net.minecraft.client.resources.DefaultPlayerSkin.getDefaultTexture();
    }

    @Override public boolean isPauseScreen() { return false; }
}
