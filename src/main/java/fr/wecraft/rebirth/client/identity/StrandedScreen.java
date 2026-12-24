package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.StarWatch;
import fr.wecraft.rebirth.client.chip.ChipUi;
import fr.wecraft.rebirth.client.chip.ChipUi.Icon;
import fr.wecraft.rebirth.client.chip.GlassScreen;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

/** Le vaisseau est parti sans vous : trois façons de poursuivre. L'écran reste ouvert tant qu'aucune n'est choisie. */
public class StrandedScreen extends GlassScreen {
    private final JsonObject data;
    private boolean sure;

    public StrandedScreen(JsonObject d) { super("Resté en arrière"); data = d; }

    @Override protected void init() { size(440, 236); }
    @Override protected void back() {}

    private void choose(String what) {
        JsonObject a = ClientIdentity.act("stranded");
        a.addProperty("what", what);
        ClientIdentity.send(a);
        onClose();
        if (what.equals("etoiles")) StarWatch.start();
    }

    private void card(GuiGraphics g, int x, int y, int w, int h, Icon i, int c, String title, String text, Runnable r) {
        boolean hot = over(x, y, w, h);
        if (hot) Gfx.glow(g, x, y, w, h, 7, (c & 0xFFFFFF) | 0x40000000, 6);
        Gfx.roundRect(g, x, y, w, h, 7, hot ? 0x50BFE4EC : 0x28BFE4EC, hot ? 0x34BFE4EC : 0x16BFE4EC);
        Gfx.roundStroke(g, x, y, w, h, 7, Math.max(1f, Gfx.scale() * 0.4f), hot ? c : 0x50BFE4EC);
        ChipUi.icon(g, i, x + 12, y + h / 2 - 4, c);
        ChipUi.text(g, title, x + 32, y + 7, 0xFFFFFFFF);
        int ty = y + 20;
        for (String s : text.split("\n")) { ChipUi.small(g, s, x + 32, ty, 0xFFB9CBD2); ty += 9; }
        hit(x, y, w, h, r);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        beginFrame(g, mouseX, mouseY, pt);
        int x = px + 16, w = pw - 32, y = py + 14;
        String place = ChipData.str(data, "place", ""), sys = ChipData.str(data, "system", "");
        ChipUi.caps(g, "Le Meridian a sauté sans vous", x, y, ChipUi.AMB);
        ChipUi.text(g, "Vous êtes resté" + (place.isEmpty() ? " dans l'espace" : " sur " + place) + (sys.isEmpty() ? "." : ", système " + sys + "."), x, y + 13, ChipUi.TXT);
        ChipUi.small(g, "Que devient votre personnage ?", x, y + 28, ChipUi.MUTED);
        y += 44;
        card(g, x, y, w, 42, Icon.FEED, ChipUi.GREEN, "Fabriquer une balise et tenir bon", "Débloque la balise de détresse. Survivez en attendant les secours, s'ils viennent.", () -> choose("balise"));
        card(g, x, y + 48, w, 42, Icon.PIN, ChipUi.CY, "Fabriquer une balise et regarder les étoiles", "Débloque la balise de détresse, puis laisse place au ciel : plus d'interface, juste la nuit.\nUne touche pour reprendre la main.", () -> choose("etoiles"));
        card(g, x, y + 96, w, 42, Icon.CHIP, ChipUi.MUTED, sure ? "Confirmer : nouveau départ à bord" : "Reprendre à bord avec un nouveau départ", "Ce personnage est porté disparu, ses affaires restent ici.\nVous reprenez la partie dans le vaisseau.", () -> { if (sure) choose("retour"); else sure = true; });
        endFrame(g, mouseX, mouseY, pt);
    }
}
