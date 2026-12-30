package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.RebirthClient;
import fr.wecraft.rebirth.client.chip.ChipUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import fr.wecraft.rebirth.client.RebirthClientConfig;
import fr.wecraft.rebirth.client.wiki.WikiData;
import fr.wecraft.rebirth.client.wiki.WikiScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menu de bord du joueur (touche N). Une carte d'identité en tête (visage, nom à bord, puce portée), puis un rail
 * d'onglets : mon état (poste, grade, accès, vie, puces), se présenter, guide illustré pas à pas, manuel (recherche
 * et fiches), gestes, réglages, aide. La mise en page suit la hauteur réelle de l'écran.
 */
public class MenuScreen extends MeridianPanel {
    private enum Tab { STATUS("Mon état", ChipUi.Icon.CHIP), PRESENT("Présenter", ChipUi.Icon.USER), WORK("Fiche de poste", ChipUi.Icon.GROUP), GUIDE("Guide", ChipUi.Icon.PIN),
        MANUAL("Manuel", ChipUi.Icon.CHAT), GESTURES("Gestes", ChipUi.Icon.USER), SETTINGS("Réglages", ChipUi.Icon.GEAR), HELP("Aide", ChipUi.Icon.BELL);
        final String label; final ChipUi.Icon icon;
        Tab(String l, ChipUi.Icon i) { label = l; icon = i; } }

    private static Tab tab = Tab.STATUS;
    private static int step;
    private static String query = "";
    private EditBox searchBox;

    /** Une étape du guide : titre, explication en mots simples, fiche du manuel liée, image de secours. */
    private record Step(String title, String text, String wiki, ChipUi.Icon icon) {}
    private static final Step[] GUIDE = {
        new Step("Votre puce", "Votre puce vous identifie. Sans elle, les portes restent fermées et les ordinateurs vous refusent. Choisissez celle que vous portez dans « Mon état ».", "puce_interface", ChipUi.Icon.CHIP),
        new Step("Ouvrir une porte", "Faites un clic droit sur le lecteur à côté de la porte. Vert : c'est ouvert. Rouge : votre niveau d'accès ne suffit pas, demandez à un responsable.", "card_reader", ChipUi.Icon.CHIP),
        new Step("Respirer", "Le vaisseau fait son air tout seul. Si une alarme sonne ou si vous étouffez, quittez la pièce, fermez la porte derrière vous et prévenez l'ingénierie.", "breathing", ChipUi.Icon.ALERT),
        new Step("Sortir dans le vide", "Dehors, il faut une combinaison et un lifepack plein. Remplissez-le au compresseur de lifepack avant de passer le sas.", "lifepack", ChipUi.Icon.PIN),
        new Step("Un incendie", "Le feu brûle l'oxygène de la pièce. Prenez un extincteur, visez la base des flammes et prévenez l'équipage.", "extinguisher", ChipUi.Icon.ALERT),
        new Step("Une machine en panne", "Elle fume et s'arrête. Trousse à outils en main et un lot de pièces de rechange sur vous : accroupi, clic droit, jusqu'à 100 %. Rien ne presse, sauf si l'air manque.", "damage", ChipUi.Icon.ALERT),
        new Step("Se soigner", "Touche K : votre corps, partie par partie. Bandage contre un saignement, attelle contre une fracture, trousse de soins pour le reste. Choisissez le soin, puis la partie.", "soins", ChipUi.Icon.USER),
        new Step("Les ordinateurs", "Les ordinateurs du vaisseau ouvrent Meridian. Son accueil dit ce qu'il faut faire maintenant, et où.", "meridian_computer", ChipUi.Icon.CAM),
        new Step("Besoin d'aide ?", "Le manuel (touche J) explique chaque objet. Pour un souci de jeu ou un bug, écrivez au staff depuis l'onglet « Aide ».", null, ChipUi.Icon.CHAT),
    };
    private JsonObject data;
    private boolean aliasMode;
    private EditBox alias;

    MenuScreen(JsonObject data) { super("Terminal personnel"); this.data = data; pw = 470; ph = 300; tag = "Touche N"; }

    /** Auto-test : ouvre le menu sur un onglet et une étape du guide. */
    public static MenuScreen forTest(JsonObject o, int tabIndex, int guideStep) {
        tab = Tab.values()[tabIndex]; step = guideStep; return new MenuScreen(o);
    }

    void refresh(JsonObject o) { data = o; rebuildWidgets(); }

    // Géométrie
    private static final int RAIL = 104;
    /** Petit écran (grande échelle d'interface) : carte d'identité et rail resserrés. */
    private boolean compact() { return ph < 270; }
    private int idH() { return compact() ? 26 : 44; }
    /** Pas du rail : sept onglets doivent tenir dans la hauteur du contenu. */
    private int rs() { return Math.max(15, Math.min(23, contentH() / Tab.values().length)); }
    private int cx() { return px + 14 + RAIL + 8; }
    private int cw() { return pw - 28 - RAIL - 8; }
    private int top() { return py + 30 + idH() + 8; }
    private int contentH() { return py + ph - 22 - top(); }

    private int offers() { return data.has("offers") ? data.get("offers").getAsInt() : 0; }

    @Override
    protected void init() {
        super.init();
        // Rail des onglets
        int ry = top();
        for (Tab t : Tab.values()) {
            addRenderableWidget(new MButton(px + 14, ry, RAIL, Math.min(20, rs() - 2), t.label, Style.TAB, () -> {
                if (t == Tab.WORK) { ClientIdentity.send(ClientIdentity.act("work")); return; }   // fiche de poste et groupes : écran à part
                tab = t; aliasMode = false; rebuildWidgets(); })).left(23).selected(tab == t);
            ry += rs();
        }
        int x = cx() + 8, w = cw() - 16, y = top() + 20;
        switch (tab) {
            case PRESENT -> {
                if (aliasMode) {
                    alias = field(x, y + 22, w, "Pseudonyme", 32);
                    setInitialFocus(alias);
                    int bw = (w - 8) / 3;
                    button("À la personne", x, y + 48, bw, Style.SOLID, () -> sendAlias(false));
                    button("À tous", x + bw + 4, y + 48, bw, () -> sendAlias(true));
                    button("Annuler", x + 2 * (bw + 4), y + 48, w - 2 * (bw + 4), Style.GHOST, () -> { aliasMode = false; rebuildWidgets(); });
                    return;
                }
                int hw = (w - 4) / 2;
                button("Se présenter", x, y, hw, Style.SOLID, () -> present("chip", false));
                button("À tous", x + hw + 4, y, w - hw - 4, () -> present("chip", true));
                button("Pseudonyme…", x, y + 24, hw, Style.GHOST, () -> { aliasMode = true; rebuildWidgets(); });
                button("Vraie identité", x + hw + 4, y + 24, w - hw - 4, Style.WARN, () -> present("real", false));
                var acc = button(offers() > 0 ? "Accepter la présentation reçue" : "Aucune présentation reçue", x, y + 50, w, Style.PRIMARY,
                        () -> ClientIdentity.send(ClientIdentity.act("accept")));
                acc.active = offers() > 0;
            }
            case STATUS -> {
                int cy = y + 62, max = top() + contentH() - 24;
                if (data.has("chips")) for (JsonElement e : data.getAsJsonArray("chips")) {
                    if (cy > max) break;
                    JsonObject c = e.getAsJsonObject();
                    int serial = c.get("serial").getAsInt();
                    boolean worn = data.has("worn") && data.getAsJsonObject("worn").get("serial").getAsInt() == serial;
                    var b = button((worn ? "✔ " : "") + c.get("name").getAsString() + String.format("  ·  n° %06d", serial), x, cy, w, Style.TAB, () -> {
                        JsonObject a = ClientIdentity.act("wear"); a.addProperty("serial", serial); ClientIdentity.send(a);
                    }).selected(worn);
                    b.active = !worn;
                    cy += 23;
                }
            }
            case GUIDE -> {
                int by = top() + contentH() - 26, bw = 78;
                var prev = button("‹ Précédent", x, by, bw, Style.GHOST, () -> { step = Math.max(0, step - 1); rebuildWidgets(); });
                prev.active = step > 0;
                Step st = GUIDE[step];
                if (st.wiki() != null) button("Lire la fiche", x + w / 2 - 45, by, 90, () -> WikiScreen.open(st.wiki()));
                else button("Écrire au staff…", x + w / 2 - 50, by, 100, Style.WARN, () -> minecraft.setScreen(new HelpScreen(this)));
                if (step < GUIDE.length - 1) button("Suivant ›", x + w - bw, by, bw, Style.SOLID, () -> { step++; rebuildWidgets(); });
                else button("Recommencer", x + w - bw, by, bw, Style.GHOST, () -> { step = 0; rebuildWidgets(); });
            }
            case MANUAL -> {
                searchBox = field(x, y, w, "Chercher : porte, oxygène, feu…", 40);
                searchBox.setValue(query);
                searchBox.setResponder(v -> { if (!v.equals(query)) { query = v; rebuildWidgets(); } });
                setInitialFocus(searchBox);
                int cy = y + 22, max = top() + contentH() - 46;
                for (WikiData.Entry e : results()) {
                    if (cy > max) break;
                    button(fit(e.title() + "  ·  " + e.category(), w - 12), x, cy, w, Style.TAB, () -> WikiScreen.open(e.id()));
                    cy += 21;
                }
                button("Ouvrir le manuel complet  [" + ChipUi.key(RebirthClient.MANUAL_KEY) + "]", x, top() + contentH() - 24, w, Style.GHOST, () -> {
                    WikiScreen.pendingQuery = query.isBlank() ? null : query; WikiScreen.openContextual(); });
            }
            case SETTINGS -> {
                int cy = y, hw = (w - 4) / 2;
                toggle("Jauges", RebirthClientConfig.HUD_REBIRTH, x, cy, hw);
                toggle("Inventaires", RebirthClientConfig.REBIRTH_INVENTORIES, x + hw + 4, cy, w - hw - 4);
                String[] lu = {"fixe", "douce", "vive"};
                button("Lumière : " + lu[RebirthClientConfig.LUEURS.get()], x + hw + 4, cy + 22, w - hw - 4, Style.GHOST, () -> cycle(RebirthClientConfig.LUEURS));
                button("Écran puce : " + (fr.wecraft.rebirth.client.chip.ClientChip.overlay() ? "oui" : "non"), x, cy + 22, hw, Style.GHOST, () -> {
                    fr.wecraft.rebirth.client.chip.ClientChip.toggleOverlay(); rebuildWidgets(); });
                String[] fx = {"aucun", "légers", "complets"};
                button("Effets : " + fx[RebirthClientConfig.VISUALS.get()], x, cy + 44, hw, Style.GHOST, () -> cycle(RebirthClientConfig.VISUALS));
                String[] q = {"basse", "normale", "haute"};
                button("Planètes : " + q[RebirthClientConfig.PLANET_QUALITY.get()], x + hw + 4, cy + 44, w - hw - 4, Style.GHOST, () -> cycle(RebirthClientConfig.PLANET_QUALITY));
                String[] a = {"aucun", "peu", "beaucoup"};
                button("Astéroïdes : " + a[RebirthClientConfig.ASTEROIDS.get()], x, cy + 66, hw, Style.GHOST, () -> cycle(RebirthClientConfig.ASTEROIDS));
                button("Placer jauges…", x + hw + 4, cy + 66, w - hw - 4, Style.GHOST, () -> minecraft.setScreen(new fr.wecraft.rebirth.client.HudLayoutScreen()));
                button("Alarmes…", x, cy + 92, hw, Style.GHOST, () -> minecraft.setScreen(new fr.wecraft.rebirth.client.sound.AlarmVolumeScreen(this)));
                button("Touches…", x + hw + 4, cy + 92, w - hw - 4, Style.GHOST,
                        () -> minecraft.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(this, minecraft.options)));
            }
            case GESTURES -> {
                button("Saluer", x, y, w - 30, Style.GHOST, () -> gesture("salut"));
                button("Garde-à-vous", x, y + 24, w - 30, Style.GHOST, () -> gesture("gardeavous"));
                button("Marche au pas", x, y + 48, w - 30, Style.GHOST, () -> gesture("marche"));
            }
            case HELP -> {
                button("Écrire au staff…", x, y + 46, w, Style.WARN, () -> minecraft.setScreen(new HelpScreen(this)));
                button("Volume des alarmes…", x, y + 72, w, Style.GHOST, () -> minecraft.setScreen(new fr.wecraft.rebirth.client.sound.AlarmVolumeScreen(this)));
            }
        }
    }

    private void toggle(String label, net.neoforged.neoforge.common.ModConfigSpec.BooleanValue v, int x, int y, int w) {
        button((v.get() ? "✔ " : "✕ ") + label, x, y, w, Style.TAB, () -> { v.set(!v.get()); RebirthClientConfig.SPEC.save(); rebuildWidgets(); }).selected(v.get());
    }

    private void cycle(net.neoforged.neoforge.common.ModConfigSpec.IntValue v) {
        v.set((v.get() + 1) % 3); RebirthClientConfig.SPEC.save(); rebuildWidgets();
    }

    /** Fiches du manuel qui répondent à la recherche ; sans recherche, les fiches de base. */
    private static List<WikiData.Entry> results() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<WikiData.Entry> out = new ArrayList<>(), more = new ArrayList<>();
        if (q.isEmpty()) {
            for (String id : new String[]{"welcome", "breathing", "card_reader", "fire", "lifepack", "puce_interface", "troubleshooting"}) {
                WikiData.Entry e = WikiData.byId(id); if (e != null) out.add(e);
            }
            return out;
        }
        for (WikiData.Entry e : WikiData.entries()) {
            if (e.title().toLowerCase(Locale.ROOT).contains(q)) out.add(e);
            else if (WikiScreen.matches(e, q)) more.add(e);
        }
        out.addAll(more);
        return out;
    }

    private void gesture(String g) {
        onClose();
        if (minecraft.player != null) minecraft.player.connection.sendCommand("geste " + g);
    }

    private void present(String kind, boolean all) {
        JsonObject a = ClientIdentity.act("present"); a.addProperty("kind", kind); a.addProperty("all", all);
        ClientIdentity.send(a);
    }

    private void sendAlias(boolean all) {
        JsonObject a = ClientIdentity.act("present"); a.addProperty("kind", "alias"); a.addProperty("all", all); a.addProperty("alias", alias.getValue());
        ClientIdentity.send(a);
        aliasMode = false;
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        identity(g);
        int x = cx() + 8, w = cw() - 16, y = top();
        card(g, cx(), y, cw(), contentH(), switch (tab) {
            case STATUS, WORK -> "Mon état";
            case PRESENT -> aliasMode ? "Pseudonyme" : "Se présenter";
            case GUIDE -> "Guide · étape " + (step + 1) + " sur " + GUIDE.length;
            case MANUAL -> "Manuel";
            case SETTINGS -> "Réglages";
            case GESTURES -> "Gestes";
            case HELP -> "Aide";
        });
        int ty = y + 20;
        switch (tab) {
            case PRESENT -> {
                if (aliasMode) { text(g, "Ce nom remplacera celui de votre puce pour ceux qui le reçoivent.", x, ty, w, MU); break; }
                text(g, "La personne visée (ou toutes les personnes proches) retient votre nom.", x, ty + 76, w, DIM);
                if (offers() > 0) { String o = offers() + (offers() > 1 ? " reçues" : " reçue"); pill(g, o, cx() + cw() - 8 - spacedWidth(o.toUpperCase(), 1) - 9, y + 4, AMB); }
            }
            case STATUS -> {
                int col = x + w / 2;
                row(g, "Poste", first("role", "job") + (data.has("group") ? " · " + data.get("group").getAsString() : ""), x, ty, w - 44);
                row(g, "Grade", first("rank"), x, ty + 14, w / 2 - 50);
                row(g, "Accès", data.has("ai") ? "niveau MAX" : data.has("level") ? "niveau " + data.get("level").getAsInt() : "—", col, ty + 14, w / 2 - 44);
                float hp = data.has("hp") ? data.get("hp").getAsFloat() : 0, max = data.has("maxHp") ? data.get("maxHp").getAsFloat() : 20;
                g.drawString(font, "Vie", x, ty + 28, MU, false);
                int bx = x + 44, bw = w - 44 - (data.has("cuffed") && data.get("cuffed").getAsBoolean() ? 80 : 0);
                float f = Math.max(0, Math.min(1, hp / Math.max(1, max)));
                ChipUi.bar(g, bx, ty + 29, bw, 6, f, f > .6f ? OK : f > .3f ? AMB : RED);
                if (data.has("cuffed") && data.get("cuffed").getAsBoolean()) pill(g, "Menotté", x + w - 70, ty + 27, AMB);
                g.fill(x, ty + 47, x + w, ty + 48, 0x5522505E);
                g.drawString(font, "Puces sur vous — cliquez pour porter", x, ty + 51, DIM, false);
                if (!data.has("chips") || data.getAsJsonArray("chips").isEmpty())
                    text(g, "Aucune puce dans votre inventaire. Le bureau RH peut vous en remettre une.", x, ty + 64, w, DIM);
            }
            case GUIDE -> {
                Step st = GUIDE[step];
                // Illustration : l'objet de la fiche en grand, sinon le pictogramme
                int ix = x, iy = ty + 2, is = 56;
                fr.wecraft.rebirth.client.ui.Hud.cell(g, ix, iy, is, true);
                WikiData.Entry e = st.wiki() == null ? null : WikiData.byId(st.wiki());
                ItemStack stack = e != null && e.item() != null ? new ItemStack(BuiltInRegistries.ITEM.get(e.item())) : ItemStack.EMPTY;
                g.pose().pushPose();
                if (!stack.isEmpty()) { g.pose().translate(ix + 4, iy + 4, 0); g.pose().scale(3f, 3f, 1f); g.renderItem(stack, 0, 0); }
                else { g.pose().translate(ix + 8, iy + 8, 0); g.pose().scale(5f, 5f, 1f); ChipUi.icon(g, st.icon(), 0, 0, CY); }
                g.pose().popPose();
                int tx = ix + is + 10, tw = w - is - 10;
                g.pose().pushPose(); g.pose().translate(tx, ty + 2, 0); g.pose().scale(1.4f, 1.4f, 1f);
                g.drawString(font, fit(st.title(), (int) (tw / 1.4f)), 0, 0, TX, false);
                g.pose().popPose();
                text(g, st.text(), tx, ty + 20, tw, MU);
                // Avancement
                int dw = GUIDE.length * 10, dx = x + (w - dw) / 2, dy = top() + contentH() - 36;
                for (int i = 0; i < GUIDE.length; i++) g.fill(dx + i * 10, dy, dx + i * 10 + 6, dy + 3, i == step ? CY : i < step ? CY2 : LINE);
            }
            case MANUAL -> {
                if (!query.isBlank() && results().isEmpty()) text(g, "Aucune fiche ne parle de « " + query + " ».", x, ty + 26, w, DIM);
            }
            case SETTINGS -> { if (contentH() > 170) text(g, "Les réglages sont gardés sur votre ordinateur. Les effets visuels se coupent d'office avec un pack de shaders.", x, ty + 118, w, DIM); }
            case GESTURES -> {
                String[] keys = {ChipUi.key(RebirthClient.SALUTE_KEY), ChipUi.key(RebirthClient.ATTENTION_KEY), ChipUi.key(RebirthClient.MARCH_KEY)};
                for (int i = 0; i < 3; i++) keycap(g, keys[i], x + w, ty + 4 + i * 24);
                text(g, "Raccourcis utilisables à tout moment, sans ouvrir ce menu.", x, ty + 74, w, DIM);
            }
            case HELP -> {
                text(g, "Une question, un souci de rôle, un bug ou une urgence : le staff reçoit votre demande en direct.", x, ty, w, MU);
                if (data.has("tickets") && data.getAsJsonArray("tickets").size() > 0)
                    text(g, "Dernière demande : " + data.getAsJsonArray("tickets").get(0).getAsString(), x, ty + 72, w, AMB);
            }
        }
        // Pied : personnes proches
        StringBuilder near = new StringBuilder();
        if (data.has("near")) for (JsonElement e : data.getAsJsonArray("near")) {
            if (near.length() > 0) near.append(", ");
            near.append(e.getAsJsonObject().get("name").getAsString());
        }
        int fy = py + ph - 16;
        g.fill(px + 1, fy - 5, px + pw - 1, fy - 4, 0x5522505E);
        ChipUi.icon(g, ChipUi.Icon.PIN, px + 14, fy - 1, DIM);
        g.drawString(font, fit("À proximité : " + (near.length() == 0 ? "personne" : near), pw - 40), px + 26, fy, MU, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        // Pictogrammes du rail, par-dessus les boutons ; pastille si une présentation attend
        int ry = top();
        for (Tab t : Tab.values()) {
            int oy = (Math.min(20, rs() - 2) - 8) / 2;
            ChipUi.icon(g, t.icon, px + 14 + 7, ry + oy, tab == t ? CY : MU);
            if (t == Tab.PRESENT && offers() > 0) ChipUi.dot(g, px + 14 + RAIL - 9, ry + oy + 3, AMB);
            ry += rs();
        }
    }

    /** Carte d'identité : visage, nom à bord, puce portée et son état. */
    private void identity(GuiGraphics g) {
        int x = px + 14, y = py + 30, w = pw - 28;
        boolean c0 = compact();
        int ih = idH(), face = c0 ? 18 : 32, ly = c0 ? y + 15 : y + 27;
        card(g, x, y, w, ih, null);
        g.fill(x, y, x + 2, y + ih, CY2);
        if (minecraft.player != null) {
            g.fill(x + 7, y + (ih - face) / 2 - 1, x + 9 + face, y + (ih + face) / 2 + 1, LINE);
            PlayerFaceRenderer.draw(g, minecraft.player.getSkin(), x + 8, y + (ih - face) / 2, face);
        }
        int tx = x + face + 18;
        String rp = data.has("rp") ? data.get("rp").getAsString() : "?";
        float ns = c0 ? 1f : 1.5f;
        g.pose().pushPose();
        g.pose().translate(tx, c0 ? y + 4 : y + 8, 0);
        g.pose().scale(ns, ns, 1f);
        g.drawString(font, fit(rp, (int) ((w - 60 - 110) / ns)), 0, 0, TX, false);
        g.pose().popPose();
        if (data.has("worn")) {
            JsonObject wo = data.getAsJsonObject("worn");
            boolean own = wo.get("own").getAsBoolean(), valid = wo.get("valid").getAsBoolean();
            String st = !valid ? "Invalidée" : own ? "Puce valide" : "Puce d'autrui";
            int c = !valid ? RED : own ? OK : AMB;
            pill(g, st, x + w - 8 - spacedWidth(st.toUpperCase(), 1) - 9, c0 ? y + 4 : y + 7, c);
            ChipUi.icon(g, ChipUi.Icon.CHIP, tx, ly, CY2);
            String line = String.format("n° %06d · %s", wo.get("serial").getAsInt(), wo.get("name").getAsString());
            if (!own) line += " — pour le vaisseau, vous êtes cette personne";
            else if (!valid) line += " — les portes la refusent";
            g.drawString(font, fit(line, w - 70), tx + 12, ly, own && valid ? MU : c, false);
        } else {
            pill(g, "Aucune puce", x + w - 8 - spacedWidth("AUCUNE PUCE", 1) - 9, c0 ? y + 4 : y + 7, RED);
            g.drawString(font, fit("Portes fermées, consoles refusées.", w - 60), tx, ly, RED, false);
        }
    }

    private String first(String... keys) {
        for (String k : keys) if (data.has(k) && !data.get(k).getAsString().isBlank()) return data.get(k).getAsString();
        return "—";
    }

    private void row(GuiGraphics g, String k, String v, int x, int y, int vw) {
        g.drawString(font, k, x, y, MU, false);
        g.drawString(font, fit(v, vw), x + 44, y, TX, false);
    }

    /** Touche du clavier dessinée en relief. */
    private void keycap(GuiGraphics g, String k, int right, int y) {
        int kw = Math.max(14, font.width(k) + 8), x = right - kw;
        fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x, y, kw, 13, 3, 0x70BFE4EC, 0x38BFE4EC);
        border(g, x, y, kw, 12, LINE2);
        g.drawString(font, k, x + (kw - font.width(k)) / 2, y + 2, CY, false);
    }
}
