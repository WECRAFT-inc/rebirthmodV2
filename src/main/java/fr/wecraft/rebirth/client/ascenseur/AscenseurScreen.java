package fr.wecraft.rebirth.client.ascenseur;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.ascenseur.AscenseurPayloads;
import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.network.PacketDistributor;

/** Choix de l'étage : le plus haut en haut, celui où l'on est marqué ; molette s'il y en a beaucoup. */
public class AscenseurScreen extends MeridianPanel {
    private static final int VUS = 9;
    private final int id; private final float y; private final List<String> noms = new ArrayList<>(); private final List<Double> hauts = new ArrayList<>(); private int haut;
    public AscenseurScreen(AscenseurPayloads.Etages e) {
        super("Ascenseur"); id = e.id(); y = e.y(); for (String s : e.l().split("\n")) { String[] q = s.split("\t", 2); hauts.add(Double.parseDouble(q[0])); noms.add(q.length > 1 ? q[1] : ""); } tag = noms.size() + " étages"; pw = 210; ph = 34 + Math.min(VUS, noms.size()) * 24 + 8;
    }
    public static void ouvrir(AscenseurPayloads.Etages e) { Minecraft.getInstance().setScreen(new AscenseurScreen(e)); }
    private boolean ici(int i) { return Math.abs(hauts.get(i) - y) < 0.6; }
    @Override protected void init() {
        super.init(); int n = noms.size();
        for (int k = 0; k < Math.min(VUS, n); k++) { int i = n - 1 - haut - k; if (i < 0) break; var b = button(noms.get(i), px + 14, py + 32 + k * 24, pw - 28, ici(i) ? Style.TAB : Style.GHOST, () -> { PacketDistributor.sendToServer(new AscenseurPayloads.Choix(id, i)); onClose(); }); b.active = !ici(i); if (ici(i)) b.selected(true); }
    }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) { int v = Math.max(0, Math.min(noms.size() - VUS, haut - (int) Math.signum(sy))); if (v != haut) { haut = v; rebuildWidgets(); } return true; }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) { super.render(g, mx, my, pt); }
    @Override public boolean isPauseScreen() { return false; }
}
