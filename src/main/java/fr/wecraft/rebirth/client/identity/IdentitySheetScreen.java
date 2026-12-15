package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonObject;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/**
 * Fiche d'identité de première connexion : prénom, nom, sexe, âge, taille (1,50 à 2,00 m), corpulence, lieu de
 * naissance, avec l'aperçu du personnage à sa taille et sa carrure, à côté d'une toise. Une fois enregistrée, la
 * fiche ne se change plus (le staff peut la rouvrir).
 */
public class IdentitySheetScreen extends MeridianPanel {
    private final JsonObject init;
    private EditBox first, last, age, place;
    private boolean female;
    private int build = 1;
    private double height01;
    private final int minCm, maxCm;

    public IdentitySheetScreen(JsonObject o) {
        super("Fiche d'identité");
        init = o;
        minCm = o.get("minCm").getAsInt();
        maxCm = o.get("maxCm").getAsInt();
        height01 = (175.0 - minCm) / (maxCm - minCm);
        pw = 440; ph = 270;
        tag = "Registre du vaisseau";
    }

    private int cm() { return (int) Math.round(minCm + height01 * (maxCm - minCm)); }

    @Override
    protected void init() {
        String f0 = first != null ? first.getValue() : init.get("first").getAsString(), l0 = last != null ? last.getValue() : init.get("last").getAsString();
        String a0 = age != null ? age.getValue() : "30", p0 = place != null ? place.getValue() : "";
        super.init();
        int x = px + 14, y = py + 44, w = 128;
        first = field(x, y, w, "Prénom", 20); first.setValue(f0);
        last = field(x + w + 8, y, w, "Nom", 24); last.setValue(l0);
        y += 27;
        button("Homme", x, y, 62, female ? Style.GHOST : Style.SOLID, () -> { female = false; rebuildWidgets(); }).selected(!female);
        button("Femme", x + 66, y, 62, female ? Style.SOLID : Style.GHOST, () -> { female = true; rebuildWidgets(); }).selected(female);
        age = field(x + w + 8, y, w, "Âge (" + init.get("minAge").getAsInt() + " à " + init.get("maxAge").getAsInt() + ")", 2);
        age.setFilter(t -> t.matches("[0-9]*"));
        age.setValue(a0);
        y += 27;
        addRenderableWidget(new AbstractSliderButton(x, y, w * 2 + 8, 20, label(), height01) {
            @Override protected void updateMessage() { setMessage(label()); }
            @Override protected void applyValue() { height01 = value; }
        });
        y += 25;
        String[] b = {"Mince", "Moyenne", "Forte"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            button(b[i], x + i * 88, y, 84, build == i ? Style.SOLID : Style.GHOST, () -> { build = k; rebuildWidgets(); }).selected(build == i);
        }
        y += 25;
        place = field(x, y, w * 2 + 8, "Lieu de naissance (facultatif)", 40);
        place.setValue(p0);
        button("Enregistrer mon identité", x, py + ph - 30, w * 2 + 8, Style.SOLID, this::submit);
    }

    private Component label() { return Component.literal(String.format(java.util.Locale.FRANCE, "Taille : %.2f m", cm() / 100.0)); }

    private void submit() {
        int a;
        try { a = Integer.parseInt(age.getValue()); } catch (NumberFormatException e) { a = 30; }
        JsonObject o = ClientIdentity.act("idsheet");
        o.addProperty("first", first.getValue());
        o.addProperty("last", last.getValue());
        o.addProperty("sex", female ? "F" : "H");
        o.addProperty("age", a);
        o.addProperty("height", cm());
        o.addProperty("build", build);
        o.addProperty("place", place.getValue());
        ClientIdentity.send(o);
        onClose();
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x0 = px + 290, x1 = px + pw - 14, top = py + 34, bottom = py + ph - 16;
        card(g, x0, top, x1 - x0, bottom - top, null);
        // toise : 0 à 2 m
        int scaleH = bottom - top - 24, base = bottom - 8;
        for (int cm = 0; cm <= 200; cm += 10) {
            int yy = base - cm * scaleH / 200;
            g.fill(x0 + 6, yy, x0 + (cm % 50 == 0 ? 16 : 11), yy + 1, cm % 50 == 0 ? MU : DIM);
            if (cm % 50 == 0 && cm > 0) g.drawString(font, (cm / 100) + (cm % 100 == 0 ? "" : ",5") + " m", x0 + 18, yy - 4, MU, false);
        }
        int yMax = base - 200 * scaleH / 200;
        g.fill(x0 + 6, yMax, x1 - 6, yMax + 1, AMB);
        g.drawString(font, "2 BLOCS · MAX", x0 + 40, yMax - 10, AMB, false);
        int yMe = base - cm() * scaleH / 200;
        g.fill(x0 + 6, yMe, x1 - 6, yMe + 1, CY);
        // personnage à l'échelle de la toise (1,80 m = modèle)
        if (minecraft != null && minecraft.player != null) {
            float px2 = (x0 + x1) / 2f + 8;
            float want = scaleH * (cm() / 200f);   // hauteur voulue en pixels (la toise va jusqu'à 2 m)
            // le modèle est dessiné à 1,8 bloc × size (la taille du joueur est compensée par le rendu d'inventaire)
            int size = Math.max(4, Math.round(want / 1.8f));
            float bb = minecraft.player.getBbHeight();   // la boîte peut être couchée (nage, apesanteur) : on recale les pieds
            float w = new float[]{0.9f, 1f, 1.12f}[build];
            g.enableScissor(x0 + 1, top + 1, x1 - 1, bottom - 1);   // en apesanteur la pose change : rien ne déborde du cadre
            g.pose().pushPose();
            g.pose().translate(px2, base, 50);
            g.pose().scale(w, 1f, 1f);
            g.pose().translate(-px2, -base, -50);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, (int) px2 - 40, base - Math.round(bb * size), (int) px2 + 40, base, size, 0f, mx, my, minecraft.player);
            g.pose().popPose();
            g.disableScissor();
        }
        g.pose().pushPose();
        g.pose().translate(px + 14, py + ph - 47, 0);
        g.pose().scale(0.8f, 0.8f, 1f);
        int ly = 0;
        for (var line : font.split(net.minecraft.network.chat.Component.literal("Tout figurera sur votre carte d'identité ; une fois enregistrée, la fiche ne se change plus."), (int) ((x0 - px - 24) / 0.8f))) {
            g.drawString(font, line, 0, ly, MU, false);
            ly += 10;
        }
        g.pose().popPose();
    }
}
