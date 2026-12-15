package fr.wecraft.rebirth.client.identity;

import java.util.UUID;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Carte d'identité du registre : bandeau, photo (visage du titulaire), nom, numéro, signalement, ligne lisible. */
public class IdCardScreen extends Screen {
    private final CompoundTag t;

    public IdCardScreen(CompoundTag t) { super(Component.literal("Carte d'identité")); this.t = t; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int w = 300, h = 180, x = (width - w) / 2, y = (height - h) / 2;
        g.fill(x + 4, y + 4, x + w + 4, y + h + 4, 0x66000000);
        g.fill(x, y, x + w, y + h, 0xFFE9EEF2);
        g.fill(x, y, x + w, y + 34, 0xFF0B2235);
        g.fill(x, y + 34, x + w, y + 36, 0xFF2FB3C2);
        g.drawString(font, "MERIDIAN · REGISTRE DE BORD", x + 12, y + 8, 0xFFD3EBEF, false);
        g.drawString(font, "CARTE D'IDENTITÉ — ÉQUIPAGE", x + 12, y + 20, 0xFF62E6F2, false);
        g.drawString(font, "RNB", x + w - 34, y + 13, 0xFFD3EBEF, false);
        // photo : visage du titulaire
        int fx = x + 14, fy = y + 46, fs = 72;
        g.fill(fx - 2, fy - 2, fx + fs + 2, fy + fs + 2, 0xFF9DB3C2);
        ResourceLocation skin = skin();
        g.blit(skin, fx, fy, fs, fs, 8, 8, 8, 8, 64, 64);
        g.blit(skin, fx, fy, fs, fs, 40, 8, 8, 8, 64, 64);
        g.drawCenteredString(font, String.valueOf(t.getInt("number")), fx + fs / 2, fy + fs + 6, 0xFF0B2235);
        int tx = x + 102, ty = y + 46;
        lbl(g, "NOM", tx, ty);
        g.drawString(font, t.getString("first") + " " + t.getString("last"), tx, ty + 9, 0xFF0B1A26, false);
        lbl(g, "N° RNB", tx, ty + 26);
        g.drawString(font, String.valueOf(t.getInt("number")), tx, ty + 35, 0xFF0B1A26, false);
        lbl(g, "SEXE", tx + 70, ty + 26); g.drawString(font, t.getString("sex"), tx + 70, ty + 35, 0xFF0B1A26, false);
        lbl(g, "ÂGE", tx + 108, ty + 26); g.drawString(font, t.getInt("age") + " ans", tx + 108, ty + 35, 0xFF0B1A26, false);
        lbl(g, "TAILLE", tx + 150, ty + 26); g.drawString(font, String.format(java.util.Locale.FRANCE, "%.2f m", t.getInt("height") / 100.0), tx + 150, ty + 35, 0xFF0B1A26, false);
        lbl(g, "NÉ(E) À", tx, ty + 52);
        g.drawString(font, t.getString("place").isEmpty() ? "—" : t.getString("place"), tx, ty + 61, 0xFF0B1A26, false);
        lbl(g, "CORPULENCE", tx + 108, ty + 52);
        g.drawString(font, new String[]{"Mince", "Moyenne", "Forte"}[Math.max(0, Math.min(2, t.getInt("build")))], tx + 108, ty + 61, 0xFF0B1A26, false);
        lbl(g, "DÉLIVRÉE LE", tx, ty + 78);
        g.drawString(font, t.getString("issued"), tx, ty + 87, 0xFF0B1A26, false);
        // ligne lisible par machine
        String mrz = ("IDM<" + t.getString("first") + "<" + t.getString("last") + "<<<<<<<<<<<<<<<<<<<<").toUpperCase().replace(' ', '<');
        mrz = mrz.substring(0, Math.min(30, mrz.length())) + t.getInt("number");
        g.fill(x, y + h - 18, x + w, y + h, 0xFFD5DEE6);
        g.drawString(font, mrz, x + 10, y + h - 13, 0xFF33414D, false);
    }

    private void lbl(GuiGraphics g, String s, int x, int y) { g.drawString(font, s, x, y, 0xFF2F8FA0, false); }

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
