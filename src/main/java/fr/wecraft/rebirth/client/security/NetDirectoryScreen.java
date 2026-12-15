package fr.wecraft.rebirth.client.security;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

/** Annuaire réseau (techniciens réseau) : comptes du serveur du vaisseau et leurs mots de passe. */
public class NetDirectoryScreen extends MeridianPanel {
    private final JsonObject s;
    private int scroll;
    private boolean reveal;

    public NetDirectoryScreen(BlockPos pos, JsonObject s) {
        super("Annuaire réseau");
        this.s = s;
        pw = 380; ph = 260;
        tag = "Technicien réseau";
    }

    @Override
    protected void init() {
        super.init();
        button(reveal ? "Masquer" : "Afficher les mots de passe", px + 14, py + ph - 28, 170, Style.WARN, () -> { reveal = !reveal; rebuildWidgets(); });
        button("Fermer", px + pw - 76, py + ph - 28, 64, Style.GHOST, this::onClose);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = px + 14, y = py + 32;
        label(g, "Compte", x, y);
        label(g, "Mot de passe", x + 160, y);
        label(g, "Depuis", x + 280, y);
        y += 14;
        int i = 0;
        for (JsonElement e : s.getAsJsonArray("accounts")) {
            if (i++ < scroll) continue;
            if (y > py + ph - 44) break;
            JsonObject a = e.getAsJsonObject();
            String pass = a.get("pw").getAsString();
            g.drawString(font, fit(a.get("name").getAsString(), 150), x, y, TX, false);
            g.drawString(font, pass.isEmpty() ? "— (pas encore choisi)" : reveal ? pass : "•".repeat(pass.length()), x + 160, y, pass.isEmpty() ? DIM : AMB, false);
            g.drawString(font, a.get("since").getAsString(), x + 280, y, MU, false);
            y += 12;
        }
    }
}
