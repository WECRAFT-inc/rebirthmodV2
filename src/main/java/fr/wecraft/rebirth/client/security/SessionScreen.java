package fr.wecraft.rebirth.client.security;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;

/**
 * Ouverture de session sur un ordinateur du Meridian : identifiant et mot de passe (première connexion : choisir son
 * mot de passe). Avec une clé réseau, la liste des comptes permet d'ouvrir celle de n'importe qui.
 */
public class SessionScreen extends MeridianPanel {
    private final BlockPos pos;
    private final JsonObject s;
    private EditBox user, pass, old;
    private boolean change;

    public SessionScreen(BlockPos pos, JsonObject s) {
        super("Ouverture de session");
        this.pos = pos;
        this.s = s;
        tag = "Serveur du vaisseau";
        ph = s.has("key") && s.get("key").getAsBoolean() ? 300 : 220;
        super.pw = 340;
        ClientSecurity.networkTech = s.has("tech") && s.get("tech").getAsBoolean();
    }

    private boolean first() { return !s.get("hasPw").getAsBoolean(); }

    private void act(String op, JsonObject o) {
        o.addProperty("op", "session." + op);
        ClientSecurity.send(pos, o);
    }

    @Override
    protected void init() {
        super.init();
        int x = px + 14, y = py + 44, w = super.pw - 28;
        if (first() || change) {
            if (change) { old = field(x, y, w, "Ancien mot de passe", 24); old.setFormatter((t, i) -> net.minecraft.util.FormattedCharSequence.forward("•".repeat(t.length()), net.minecraft.network.chat.Style.EMPTY)); y += 26; }
            pass = field(x, y, w, change ? "Nouveau mot de passe (4 à 24 caractères)" : "Choisissez votre mot de passe (4 à 24 caractères)", 24);
            pass.setFormatter((t, i) -> net.minecraft.util.FormattedCharSequence.forward("•".repeat(t.length()), net.minecraft.network.chat.Style.EMPTY));
            button("Enregistrer et ouvrir", x, y + 30, 160, Style.SOLID, () -> {
                JsonObject o = new JsonObject(); o.addProperty("pw", pass.getValue());
                if (old != null) o.addProperty("old", old.getValue());
                act("setpw", o);
            });
            if (change) button("Annuler", x + 166, y + 30, 80, Style.GHOST, () -> { change = false; rebuildWidgets(); });
        } else {
            user = field(x, y, w, "Identifiant", 40);
            user.setValue(s.get("name").getAsString());
            pass = field(x, y + 26, w, "Mot de passe", 24);
            pass.setFormatter((t, i) -> net.minecraft.util.FormattedCharSequence.forward("•".repeat(t.length()), net.minecraft.network.chat.Style.EMPTY));
            setInitialFocus(pass);
            button("Ouvrir la session", x, y + 56, 140, Style.SOLID, this::login);
            button("Changer mon mot de passe", x + 146, y + 56, 166, Style.GHOST, () -> { change = true; rebuildWidgets(); });
        }
        if (s.has("key") && s.get("key").getAsBoolean() && s.has("users")) {
            int by = py + 160, bx = x;
            for (JsonElement e : s.getAsJsonArray("users")) {
                JsonObject u = e.getAsJsonObject();
                if (by > py + ph - 40) break;
                button(fit(u.get("name").getAsString(), 90), bx, by, 100, Style.WARN, () -> { JsonObject o = new JsonObject(); o.add("id", u.get("id")); act("keyLogin", o); });
                bx += 104;
                if (bx > px + super.pw - 110) { bx = x; by += 24; }
            }
        }
        button("Fermer", px + super.pw - 76, py + ph - 28, 64, Style.GHOST, this::onClose);
    }

    private void login() {
        JsonObject o = new JsonObject();
        o.addProperty("user", user.getValue());
        o.addProperty("pw", pass.getValue());
        act("login", o);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == 257 || key == 335) && user != null && !first() && !change) { login(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = px + 14;
        label(g, first() ? "Première connexion : " + s.get("name").getAsString() : "Poste informatique · " + (s.get("chip").getAsBoolean() ? "puce lue" : "aucune puce"), x, py + 30);
        String msg = s.has("msg") ? s.get("msg").getAsString() : "";
        if (!msg.isEmpty()) text(g, msg, x, py + ph - 48, super.pw - 100, RED);
        if (s.has("key") && s.get("key").getAsBoolean()) label(g, "Clé réseau insérée : ouvrir la session de…", x, py + 146);
    }
}
