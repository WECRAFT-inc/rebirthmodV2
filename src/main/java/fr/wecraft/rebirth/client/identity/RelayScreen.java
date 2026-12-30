package fr.wecraft.rebirth.client.identity;

import fr.wecraft.rebirth.screen.ScreenPayloads;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.neoforged.neoforge.network.PacketDistributor;

/** Réglage d'un relais d'écran, sur le relais lui-même : ce que montrent les écrans qui lui sont reliés. */
public class RelayScreen extends MeridianPanel {
    /** Ce qu'un écran mural peut montrer (mêmes clés que SCREEN_PAGES dans meridian/shared/core.js). */
    static final String[][] PAGES = {
        {"overview", "Vue d'ensemble"}, {"alerts", "Alertes"}, {"plan", "Plan du vaisseau"}, {"atmos", "Air des pièces"}, {"energy", "Machines"}, {"avaries", "Pannes"},
        {"stocks", "Réserves"}, {"crew", "Équipage"}, {"bord", "Horloge et canal"}, {"galaxy", "Interstellaire"}, {"starmap", "Carte du système"}, {"log", "Journal"}
    };
    private final ScreenPayloads.OpenRelay data;
    private String mode, page, text;
    private EditBox box;

    public RelayScreen(ScreenPayloads.OpenRelay d) { super("Relais d'écran"); data = d; mode = d.mode(); page = d.page(); text = d.text(); pw = 360; ph = 236; }

    void send(String m) { mode = m; if (box != null) text = box.getValue(); PacketDistributor.sendToServer(new ScreenPayloads.SetRelay(data.pos(), mode, page, text)); rebuildWidgets(); }

    @Override
    protected void init() {
        super.init();
        tag = data.id();
        int x = px + 12, y = py + 52, w = 106;
        button("Par défaut", x, y, w, mode.equals("default") ? Style.PRIMARY : Style.GHOST, () -> send("default"));
        button("Recopie", x + w + 6, y, w, mode.equals("mirror") ? Style.PRIMARY : Style.GHOST, () -> send("mirror"));
        button("Texte", x + 2 * (w + 6), y, w, mode.equals("text") ? Style.PRIMARY : Style.GHOST, () -> send("text"));
        int cw = (pw - 24 - 12) / 3;
        for (int i = 0; i < PAGES.length; i++) {
            final String k = PAGES[i][0];
            button(PAGES[i][1], x + (i % 3) * (cw + 6), y + 46 + (i / 3) * 22, cw, mode.equals("page") && page.equals(k) ? Style.PRIMARY : Style.GHOST, () -> { page = k; send("page"); });
        }
        box = field(x, py + ph - 52, pw - 24 - 76, "Message à afficher", 600);
        box.setValue(text);
        button("Afficher", px + pw - 82, py + ph - 53, 70, Style.PRIMARY, () -> send("text"));
        button("Fermer", px + pw - 70, py + ph - 28, 60, Style.GHOST, this::onClose);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        label(g, data.screens() + " écran(s) relié(s) · ordinateur " + (data.computer().isEmpty() ? "aucun" : data.computer()), px + 12, py + 30);
        String cur = switch (mode) { case "mirror" -> "Recopie la page ouverte sur l'ordinateur relié."; case "page" -> "Affiche toujours la page choisie."; case "text" -> "Affiche le texte ci-dessous."; default -> "Suit le réglage du Meridian (page Écrans)."; };
        g.drawString(font, cur, px + 12, py + 40, AMB, false);
        g.drawString(font, "Page précise :", px + 12, py + 86, MU, false);
        g.drawString(font, "Texte :", px + 12, py + ph - 63, MU, false);
    }
}
