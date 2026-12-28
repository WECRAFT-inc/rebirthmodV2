package fr.wecraft.rebirth.client.identity;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.health.ClientHealth;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.health.MedicalItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fiche du corps (touche K, ou matériel de soin en main) : la silhouette, l'état de chaque partie, les deux atteintes critiques. On choisit un soin
 * de son sac, puis on clique la partie à soigner.
 */
public class BodyScreen extends MeridianPanel {
    private static final String[] NOMS = {"Tête", "Torse", "Bras gauche", "Bras droit", "Jambe gauche", "Jambe droite"};
    private static final String[] LES = {"la tête", "le torse", "le bras gauche", "le bras droit", "la jambe gauche", "la jambe droite"};
    private static final String[] SOINS = {"Bandage", "Attelle", "Trousse", "Morphine"};
    private final int entity;
    private int soin, vise = -1, refresh;
    /** Écart entre deux parties dans la liste. */
    private static final int PAS = 15;

    public BodyScreen(int entity, int soin) { super("État de santé"); this.entity = entity; this.soin = soin; pw = 376; ph = 248; }

    private boolean moi() { var p = Minecraft.getInstance().player; return p != null && entity == p.getId(); }
    private static int compte(int k) {
        var p = Minecraft.getInstance().player; int n = 0; if (p == null) return 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.getItem() instanceof MedicalItem m && m.kind.ordinal() == k) n += s.getCount(); }
        return n;
    }

    @Override
    protected void init() {
        super.init();
        tag = moi() ? "vous" : "blessé";
        int x = px + 12, w = (pw - 24 - 12) / 4;
        for (int k = 0; k < 4; k++) {
            int q = k, n = compte(k);
            var b = button(SOINS[k] + (n > 0 ? "  ×" + n : ""), x + k * (w + 4), py + ph - 28, w, soin == k ? Style.SOLID : Style.GHOST, () -> { if (q == 3) { envoyer(2, 3); } else { soin = soin == q ? -1 : q; } rebuildWidgets(); });
            b.active = n > 0;
        }
        if (soin >= 0 && compte(soin) == 0) soin = -1;
    }
    private void envoyer(int part, int k) { PacketDistributor.sendToServer(new fr.wecraft.rebirth.health.Health.Treat(entity, part, k)); refresh = 8; }

    @Override
    public void tick() {
        super.tick();
        if (refresh > 0 && --refresh == 0) rebuildWidgets();
        if (!moi() && minecraft.player != null && minecraft.player.tickCount % 30 == 0) PacketDistributor.sendToServer(new fr.wecraft.rebirth.health.Health.Examine(entity));
    }

    /** Échelle de la silhouette : elle tient au-dessus de la ligne d'aide, quelle que soit la fenêtre. */
    private float u() { return (ph - 88) / ClientHealth.H; }
    private float bx() { return px + 66 - 4 * u(); }
    private float by() { return py + 32; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        JsonObject d = ClientHealth.get(entity);
        if (d == null) { text(g, "Examen en cours…", px + 20, py + 40, 200, MU); return; }
        JsonArray parts = d.getAsJsonArray("parts"); var p = Minecraft.getInstance().player;
        vise = ClientHealth.hit(bx(), by(), u(), mx, my);
        int x = px + 132, w = pw - 144, y = py + 32;
        if (vise < 0 && mx >= x && mx < x + w && my >= y + 14 && my < y + 14 + 6 * PAS) vise = (my - y - 14) / PAS;
        ClientHealth.drawBody(g, bx(), by(), u(), parts, vise, p == null ? 0 : p.tickCount);
        g.drawString(font, fit(d.get("name").getAsString(), w - 80), x, y, TX, false);
        if (d.get("morphine").getAsInt() > 0) { String m = "sous morphine"; g.drawString(font, m, x + w - font.width(m), y, 0xFFB98CFF, false); }
        y += 16;
        for (int i = 0; i < parts.size(); i++) {
            JsonObject o = parts.get(i).getAsJsonObject(); double f = o.get("hp").getAsDouble() / o.get("max").getAsDouble(); int c = ClientHealth.color(f);
            if (i == vise) g.fill(x - 4, y - 3, x + w, y + 12, 0x2862E6F2);
            g.drawString(font, NOMS[i], x, y, i == vise ? CY : TX, false);
            jauge(g, x + 72, y + 2, 66, f, c);
            List<String> t = new ArrayList<>(); if (o.get("bleed").getAsBoolean()) t.add("saigne"); if (o.get("fracture").getAsBoolean()) t.add(o.get("splint").getAsBoolean() ? "attelle" : "fracture");
            if (t.isEmpty()) t.add(o.get("soin").getAsBoolean() ? "guérit" : f <= 0.001 ? "hors service" : f > 0.95 ? "bien" : f > 0.45 ? "blessé" : "grave");
            boolean mal = o.get("bleed").getAsBoolean() || o.get("fracture").getAsBoolean() && !o.get("splint").getAsBoolean();
            g.drawString(font, fit(String.join(", ", t), w - 146), x + 146, y, mal ? RED : f > 0.95 ? DIM : MU, false);
            y += PAS;
        }
        g.fill(x, y, x + w, y + 1, 0x5522505E); y += 5;
        y = critique(g, "Asphyxie", d.get("asphyxie").getAsDouble(), 0xFF7CC4FF, x, y, w, "Retrouver de l'air, ou une trousse au torse.");
        critique(g, "Surpression", d.get("pression").getAsDouble(), 0xFFB98CFF, x, y, w, "Fuir la gravité, ou une trousse à la tête.");
        String h = soin >= 0 && soin < 3 ? vise >= 0 ? SOINS[soin] + " : cliquez pour soigner " + LES[vise] + "." : "Cliquez sur la partie à soigner." : compte(0) + compte(1) + compte(2) + compte(3) == 0 ? "Pas de matériel de soin dans votre sac." : "Choisissez un soin.";
        g.drawString(font, h, px + 14, py + ph - 42, soin >= 0 ? CY : DIM, false);
    }
    private static void jauge(GuiGraphics g, int x, int y, int w, double f, int c) {
        Gfx.para(g, x, y, w, 5, 3.5f, 0xFF0B1E27, 0xFF08161D); if (f > .04) Gfx.para(g, x, y, (float) (w * Math.min(1, f)), 5, 3.5f, Gfx.mix(c, 0xFFFFFFFF, .15f), Gfx.mix(c, 0xFF05090C, .2f));
    }
    private int critique(GuiGraphics g, String nom, double f, int c, int x, int y, int w, String quoi) {
        g.drawString(font, nom, x, y, f > .01 ? TX : MU, false); jauge(g, x + 72, y + 2, 66, f, f > .6 ? RED : c);
        g.drawString(font, f > .01 ? Math.round(f * 100) + " %" : "aucune", x + 146, y, f > .01 ? c : DIM, false);
        if (f > .01) { g.drawString(font, fit(quoi, w), x, y + 10, MU, false); return y + 21; } return y + 13;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (b == 0 && soin >= 0 && soin < 3 && vise >= 0 && my < py + ph - 32) { envoyer(vise, soin); return true; }
        return super.mouseClicked(mx, my, b);
    }
}
