package fr.wecraft.rebirth.client.sign;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import fr.wecraft.rebirth.client.security.ClientSecurity;
import fr.wecraft.rebirth.sign.SignData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;

/**
 * Édition d'un panneau de bord, d'une plaque de porte ou d'une plaque mémorielle, avec aperçu en direct : deux lignes
 * de texte, genre, pictogramme, flèche, couleurs, largeur (panneau) ou côté (plaque de porte).
 */
public class SignEditScreen extends MeridianPanel {
    private final BlockPos pos;
    private final SignData d;
    private final boolean door, memo;
    private EditBox title, sub;

    public SignEditScreen(BlockPos pos, JsonObject o) {
        super(titleOf(o));
        this.pos = pos;
        this.d = SignData.json(o);
        this.door = o.has("target") && o.get("target").getAsString().equals("door");
        this.memo = d.kind == SignData.Kind.MEMORIAL;
        tag = door ? "Plaque de porte" : memo ? "Plaque mémorielle" : "Signalétique";
        pw = 400; ph = 300;
    }

    private static String titleOf(JsonObject o) {
        boolean door = o.has("target") && o.get("target").getAsString().equals("door");
        int k = o.has("kind") ? o.get("kind").getAsInt() : 0;
        return door ? "Plaque de porte" : k == SignData.Kind.MEMORIAL.ordinal() ? "Plaque mémorielle" : "Panneau de bord";
    }

    private void keep() {
        if (title != null) d.title = title.getValue();
        if (sub != null) d.sub = sub.getValue();
    }

    private void cycle(Runnable r) { keep(); r.run(); rebuildWidgets(); }

    @Override
    protected void init() {
        super.init();
        int x = px + 14, y = py + 40, w = pw - 28;
        title = field(x, y, w, memo ? "Nom" : door ? "Nom de la pièce ou de l'occupant" : "Texte principal", 40);
        title.setValue(d.title);
        sub = field(x, y + 26, w, memo ? "Dates, grade, épitaphe" : door ? "Fonction (facultatif)" : "Seconde ligne (facultatif)", 60);
        sub.setValue(d.sub);
        int by = y + 60, bw = (w - 8) / 3;
        if (!door && !memo)
            button("Genre : " + d.kind.label, x, by, bw, Style.GHOST, () -> cycle(() -> d.kind = SignData.Kind.of((d.kind.ordinal() + 1) % 4)));
        if (door) button("Place : " + SignData.SIDES[d.side], x, by, bw, Style.GHOST, () -> cycle(() -> d.side = (d.side + 1) % SignData.SIDES.length));
        if (memo) button("Largeur : " + d.width, x, by, bw, Style.GHOST, () -> cycle(() -> d.width = d.width % 3 + 1));
        button("Pictogramme : " + SignData.ICONS[d.icon], x + bw + 4, by, bw, Style.GHOST, () -> cycle(() -> d.icon = (d.icon + 1) % SignData.ICONS.length));
        button("Couleurs : " + SignData.THEMES[d.theme], x + 2 * (bw + 4), by, bw, Style.GHOST, () -> cycle(() -> d.theme = (d.theme + 1) % SignData.THEMES.length));
        if (!door && !memo) {
            button("Flèche : " + SignData.ARROWS[d.arrow], x, by + 24, bw, Style.GHOST, () -> cycle(() -> d.arrow = (d.arrow + 1) % SignData.ARROWS.length));
            button("Largeur : " + d.width + (d.width > 1 ? " blocs" : " bloc"), x + bw + 4, by + 24, bw, Style.GHOST, () -> cycle(() -> d.width = d.width % 4 + 1));
        }
        button("Enregistrer", px + pw - 176, py + ph - 28, 96, Style.SOLID, this::save);
        button("Annuler", px + pw - 76, py + ph - 28, 64, Style.GHOST, this::onClose);
    }

    private void save() {
        keep();
        JsonObject o = d.json();
        o.addProperty("op", "sign.save");
        ClientSecurity.send(pos, o);
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        keep();
        label(g, "Aperçu", px + 14, py + 154);
        // aperçu : le panneau tel qu'il sera dessiné, à l'échelle de la fenêtre
        float W = door ? 0.78f : memo ? 0.62f * d.width + 0.3f : d.width - 0.06f, H = SignPainter.height(d);
        int bx = px + 14, bw = pw - 28, top = py + 166, bh = ph - 166 - 36;
        float k = Math.min(bw / W, bh / H);
        g.fill(bx, top, bx + bw, top + bh, 0xFF1A2228);
        g.pose().pushPose();
        g.pose().translate(bx + (bw - W * k) / 2f, top + (bh + H * k) / 2f, 50);
        g.pose().scale(k, -k, k);
        SignPainter.draw(g.pose(), g.bufferSource(), d, W, H, LightTexture.FULL_BRIGHT);
        g.flush();
        g.pose().popPose();
    }
}
