package fr.wecraft.rebirth.client.screen;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.screen.ScreenPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ordinateur de bord : la console Meridian du joueur (navigateur MCEF) à gauche, la commande des relais écran
 * à droite (recopie, par défaut, écran précis : page ou texte).
 */
public class ComputerScreen extends Screen {
    /** Pages de la console (mêmes clés que PAGES dans meridian/shared/core.js, sans celles de l'organisation) : liste sans navigateur, et page suivie en recopie. */
    static final String[][] PAGES = {
        {"home", "Accueil"}, {"plan", "Plan et pièces"}, {"doors", "Portes"}, {"energy", "Machines"}, {"crew", "Équipage"}, {"cameras", "Caméras"},
        {"chat", "Messages"}, {"pa", "Alertes et annonces"}, {"galaxy", "Carte interstellaire"}, {"starmap", "Carte du système"}, {"procs", "Manuel et éjection"}, {"log", "Journal"}
    };
    private static final int SIDE = 0, PAD = 8;
    /** Fenêtre : environ 84 % de l'écran, le jeu reste visible autour. */
    private int wx, wy, ww, wh;

    private final ScreenPayloads.OpenComputer data;
    private String mode, page, text;
    private BrowserView view;
    private boolean browserFocus = true;
    private EditBox textBox;
    private final List<Button> modeButtons = new ArrayList<>();
    private int ticks;
    private boolean sessionButtonsPending;
    private String lastMirrorPage = "";

    public ComputerScreen(ScreenPayloads.OpenComputer data) {
        super(Component.translatable("screen.rebirth.computer.title"));
        this.data = data;
        this.mode = data.mode();
        this.page = data.page();
        this.text = data.text();
    }

    private int browserW() {
        return ww - SIDE - PAD * 3;
    }

    private int browserH() {
        return wh - PAD * 2;
    }

    private int bx0() {
        return wx + PAD;
    }

    private int by0() {
        return wy + PAD;
    }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        modeButtons.clear();
        sessionButtonsPending = true;
        ww = Math.max(360, (int) (width * 0.84));
        wh = Math.max(220, (int) (height * 0.86));
        ww = Math.min(ww, width);
        wh = Math.min(wh, height);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        if (view == null) view = ClientScreens.takeParked(data.pos());
        if (view == null && !data.url().isEmpty() && ClientScreens.browserReady()) {
            double s = minecraft.getWindow().getGuiScale();
            String start = ClientScreens.lastPage(data.pos());
            view = McefSupport.createView(data.url() + (data.url().contains("#") ? "" : "#" + (start != null ? start : page)), (int) (browserW() * s), (int) (browserH() * s));
        }
        boolean linked = data.relays() > 0;
        if (view == null) {
            // Sans navigateur : liste des pages pour « écran précis », et lien vers la console.
            int bx = bx0() + 10, by = by0() + 58, col = Math.max(120, (browserW() - 30) / 2);
            for (int i = 0; i < PAGES.length; i++) {
                final String key = PAGES[i][0];
                var b = addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal(PAGES[i][1]), btn -> {
                    page = key;
                    if (view == null) ConfirmLinkScreen.confirmLinkNow(this, data.url() + "#" + key);
                }).bounds(bx + (i % 2) * (col + 10), by + (i / 2) * 22, col, 20).build());
                b.active = !data.url().isEmpty();
            }
            if (!data.url().isEmpty()) {
                addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.translatable("screen.rebirth.computer.open_link"),
                        b -> ConfirmLinkScreen.confirmLinkNow(this, data.url())).bounds(bx, by + (PAGES.length + 1) / 2 * 22 + 8, col * 2 + 10, 20).build());
            }
        }
    }

    /** Applications de session : fermer la session ; annuaire réseau pour les techniciens. */
    private void sessionButtons() {
        int y = Math.max(2, wy - 20), x = wx + ww - 120;
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Fermer la session"), b -> {
            fr.wecraft.rebirth.client.security.ClientSecurity.send(data.pos(), "session.logout");
            onClose();
        }).bounds(x, y, 120, 16).build());
        if (fr.wecraft.rebirth.client.security.ClientSecurity.networkTech)
            addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Annuaire réseau"), b ->
                    fr.wecraft.rebirth.client.security.ClientSecurity.send(data.pos(), "session.netdir")).bounds(x - 106, y, 102, 16).build());
    }

    private void send(String m) {
        mode = m;
        if (view != null && (m.equals("page") || m.equals("mirror"))) {
            String p = pageFromUrl(view.url());
            if (!p.isEmpty()) page = p;
        }
        lastMirrorPage = page;
        PacketDistributor.sendToServer(new ScreenPayloads.SetMode(data.pos(), mode, page, text));
    }

    private static String pageFromUrl(String url) {
        int i = url.indexOf('#');
        if (i < 0) return "";
        String h = url.substring(i + 1);
        for (String[] p : PAGES) if (p[0].equals(h)) return h;
        return "";
    }

    @Override
    public void tick() {
        super.tick();
        if (sessionButtonsPending) { sessionButtonsPending = false; sessionButtons(); }
        // Recopie : suit la page ouverte dans le navigateur.
        if (++ticks % 10 == 0 && view != null && mode.equals("mirror")) {
            String p = pageFromUrl(view.url());
            if (!p.isEmpty() && !p.equals(lastMirrorPage)) {
                page = p;
                lastMirrorPage = p;
                PacketDistributor.sendToServer(new ScreenPayloads.SetMode(data.pos(), "mirror", p, text));
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int bw = browserW(), bh = browserH(), x0 = bx0(), y0 = by0();
        g.fill(x0 - 1, y0 - 1, x0 + bw + 1, y0 + bh + 1, 0xFF2A5560);
        g.fill(x0, y0, x0 + bw, y0 + bh, 0xFF050A10);
        if (view != null) view.render(g, x0, y0, bw, bh);
        else {
            g.drawString(font, Component.literal("MERIDIAN").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), x0 + 10, y0 + 10, 0xFFFFFF);
            Component why = data.url().isEmpty() ? Component.translatable("screen.rebirth.computer.offline")
                    : !ClientScreens.mcefPresent() ? Component.translatable("screen.rebirth.computer.no_mcef")
                    : Component.translatable("screen.rebirth.computer.mcef_loading");
            g.drawWordWrap(font, why, x0 + 10, y0 + 24, bw - 20, 0xA8C6CC);
            g.drawString(font, Component.translatable("screen.rebirth.computer.pick_page"), x0 + 10, y0 + 46, 0x62E6F2);
            for (var child : children()) if (child instanceof Button b && !modeButtons.contains(b)) b.render(g, mx, my, pt);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // Pas de voile sur tout l'écran : seulement le cadre de l'ordinateur.
        g.fill(wx - 2, wy - 2, wx + ww + 2, wy + wh + 2, 0xFF2A5560);
        g.fill(wx, wy, wx + ww, wy + wh, 0xF0030810);
    }

    private boolean inBrowser(double mx, double my) {
        return view != null && mx >= bx0() && my >= by0() && mx < bx0() + browserW() && my < by0() + browserH();
    }

    @Override
    public void mouseMoved(double mx, double my) {
        if (inBrowser(mx, my)) view.mouseMove(mx, my);
        super.mouseMoved(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBrowser(mx, my)) {
            browserFocus = true;
            setFocused(null);
            view.mouseButton(mx, my, button, true);
            return true;
        }
        browserFocus = false;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (inBrowser(mx, my)) {
            view.mouseButton(mx, my, button, false);
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (inBrowser(mx, my)) {
            view.mouseMove(mx, my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (inBrowser(mx, my)) {
            view.scroll(mx, my, sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(key, scan, mods);
        if (view != null && browserFocus) {
            view.key(key, scan, mods, true);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (view != null && browserFocus) {
            view.key(key, scan, mods, false);
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (view != null && browserFocus) {
            view.typed(c, mods);
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public void removed() {
        // Le navigateur est gardé en arrière-plan : on retrouve la console là où on l'a laissée.
        if (view != null) {
            String p = pageFromUrl(view.url());
            if (!p.isEmpty()) ClientScreens.rememberPage(data.pos(), p);
            ClientScreens.park(data.pos(), view);
        }
        view = null;
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
