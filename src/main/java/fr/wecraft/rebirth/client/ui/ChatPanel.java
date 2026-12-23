package fr.wecraft.rebirth.client.ui;

import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Discussion en widget de verre, à gauche au-dessus du HUD : les derniers messages s'affichent puis s'effacent. La
 * touche de discussion ouvre l'historique et la saisie ; la touche de commande ouvre un invite séparé, avec les réponses
 * du jeu et les suggestions. Les messages restent ceux du jeu (rien n'est filtré ni recopié ailleurs).
 */
public final class ChatPanel {
    private ChatPanel() {}

    static final int W = 230, LINE = 10, SHOW = 200;
    private static Field all, suggestions;
    private static final Map<GuiMessage, List<FormattedCharSequence>> WRAP = new IdentityHashMap<>();
    private static int wrapW;
    /** Moments (tics d'interface) des commandes envoyées : ce qui arrive juste après est leur réponse. */
    private static final List<Integer> SENT = new ArrayList<>();

    public static boolean on() { return fr.wecraft.rebirth.client.hud.VitalsHud.enabled(); }

    @SuppressWarnings("unchecked")
    static List<GuiMessage> messages() {
        try {
            if (all == null) { all = ChatComponent.class.getDeclaredField("allMessages"); all.setAccessible(true); }
            return (List<GuiMessage>) all.get(Minecraft.getInstance().gui.getChat());
        } catch (ReflectiveOperationException | RuntimeException e) { return List.of(); }
    }

    static List<FormattedCharSequence> lines(GuiMessage m, int w) {
        if (wrapW != w || WRAP.size() > 400) { WRAP.clear(); wrapW = w; }
        return WRAP.computeIfAbsent(m, k -> UiFont.get().split(k.content(), w));
    }

    static int accent(GuiMessage m) { return m.tag() == null ? 0xFF5FD6E6 : 0xFF000000 | m.tag().indicatorColor(); }

    static void row(GuiGraphics g, GuiMessage m, List<FormattedCharSequence> ls, int x, float y, int w, float a) {
        int h = ls.size() * LINE + 3;
        Gfx.roundRect(g, x, y, w, h, 3, Gfx.a(0x78060B10, a), Gfx.a(0x90060B10, a));
        Gfx.roundRect(g, x + 1.5f, y + 2.5f, 1.4f, h - 5, 0.7f, Gfx.a(accent(m), a), Gfx.a(accent(m), a));
        int al = Math.max(5, Math.round(a * 255)) << 24;
        for (int i = 0; i < ls.size(); i++) g.drawString(UiFont.get(), ls.get(i), x + 7, Math.round(y) + 2 + i * LINE, al | 0xFFFFFF, false);
    }

    /** Derniers messages en jeu (couche « chat » du HUD). */
    public static void widget(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof Prompt || mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN) return;
        int now = mc.gui.getGuiTicks(), w = Math.min(W, g.guiWidth() / 2 - 20);
        float y = g.guiHeight() - 78;
        int n = 0;
        for (GuiMessage m : messages()) {
            int age = now - m.addedTime();
            if (age > SHOW || n >= 8) break;
            float a = age < SHOW - 30 ? 1 : (SHOW - age) / 30f;
            var ls = lines(m, w - 12);
            y -= ls.size() * LINE + 5;
            if (y < g.guiHeight() / 3f) break;
            row(g, m, ls, 6, y, w, Math.max(0, a));
            n++;
        }
    }

    private static Field barText, barTime;

    /** Message bref au-dessus de la barre d'outils (« action bar »), dans une pastille de verre. */
    public static boolean actionBar(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Component c; int time;
        try {
            if (barText == null) {
                barText = net.minecraft.client.gui.Gui.class.getDeclaredField("overlayMessageString"); barText.setAccessible(true);
                barTime = net.minecraft.client.gui.Gui.class.getDeclaredField("overlayMessageTime"); barTime.setAccessible(true);
            }
            c = (Component) barText.get(mc.gui); time = barTime.getInt(mc.gui);
        } catch (ReflectiveOperationException | RuntimeException e) { return false; }
        if (c == null || time <= 0) return true;
        float a = Math.min(1, (time - partial) / 12f);
        if (a <= 0.04f) return true;
        var ls = UiFont.get().split(c, Math.min(320, g.guiWidth() - 40));
        int w = 0; for (var l : ls) w = Math.max(w, UiFont.get().width(l));
        int h = ls.size() * LINE + 5, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 64 - h;
        Gfx.roundRect(g, x - 9, y, w + 18, h, 6, Gfx.a(0x900D1820, a), Gfx.a(0xA8070D12, a));
        Gfx.roundStroke(g, x - 9, y, w + 18, h, 6, Math.max(1f, Gfx.scale() * 0.4f), Gfx.a(0x605FD6E6, a));
        int al = Math.max(5, Math.round(a * 255)) << 24;
        for (int i = 0; i < ls.size(); i++) g.drawString(UiFont.get(), ls.get(i), (g.guiWidth() - UiFont.get().width(ls.get(i))) / 2, y + 3 + i * LINE, al | 0xFFFFFF, false);
        return true;
    }

    public static void onOpen(ScreenEvent.Opening e) {
        if (!on() || e.getNewScreen() == null || e.getNewScreen().getClass() != ChatScreen.class) return;
        String init = "";
        try { Field f = ChatScreen.class.getDeclaredField("initial"); f.setAccessible(true); init = (String) f.get(e.getNewScreen()); } catch (ReflectiveOperationException | RuntimeException ignored) {}
        e.setNewScreen(new Prompt(init));
    }

    /** Saisie : discussion, ou invite de commande dès que le texte commence par « / ». */
    public static final class Prompt extends ChatScreen {
        private float scroll, max;

        public Prompt(String initial) { super(initial); }

        private boolean cmd() { return input != null && input.getValue().startsWith("/"); }

        @Override
        protected void init() {
            font = UiFont.get();
            super.init();
            input.setX(24); input.setY(height - 14); input.setWidth(width - 36);
            input.setTextColor(0xFFEAF4F7);
        }

        private CommandSuggestions sug() {
            try {
                if (suggestions == null) { suggestions = ChatScreen.class.getDeclaredField("commandSuggestions"); suggestions.setAccessible(true); }
                return (CommandSuggestions) suggestions.get(this);
            } catch (ReflectiveOperationException | RuntimeException e) { return null; }
        }

        private int listW() { return cmd() ? Math.min(420, width - 12) : Math.min(300, width - 12); }
        private int listH() { return Math.min(cmd() ? 120 : 190, height - 60); }
        private int listY() { return height - 24 - listH() - (cmd() ? 0 : 0); }

        private List<GuiMessage> shown() {
            List<GuiMessage> l = messages();
            if (!cmd()) return l;
            List<GuiMessage> out = new ArrayList<>();
            for (GuiMessage m : l) for (int t : SENT) if (m.addedTime() >= t && m.addedTime() <= t + 40) { out.add(m); break; }
            return out;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            Font f = minecraft.font;
            boolean cmd = cmd();
            int x = 6, y = listY(), w = listW(), h = listH(), col = cmd ? 0xFFF2B33D : 0xFF5FD6E6;
            float px = Math.max(1f, Gfx.scale() * 0.4f);
            List<GuiMessage> l = shown();
            if (!l.isEmpty() || !cmd) {
                Gfx.roundRect(g, x, y - 14, w, h + 14, 6, 0xA00D1820, 0xB8070D12);
                Gfx.roundStroke(g, x, y - 14, w, h + 14, 6, px, (col & 0xFFFFFF) | 0x70000000);
                Gfx.spaced(g, f, cmd ? "RÉPONSES" : "DISCUSSION", x + 9, y - 9, col, 0.8f, true);
                g.flush(); g.enableScissor(x, y + 1, x + w, y + h - 2);
                float yy = y + h - 4 + scroll, used = 0;
                for (GuiMessage m : l) {
                    var ls = lines(m, w - 18);
                    int rh = ls.size() * LINE + 5;
                    yy -= rh; used += rh;
                    if (yy + rh > y && yy < y + h) row(g, m, ls, x + 3, yy, w - 9, 1);
                }
                g.flush(); g.disableScissor();
                max = Math.max(0, used - h + 6);
                scroll = Math.max(0, Math.min(scroll, max));
                if (max > 0) { float bh = Math.max(14, h * h / (used + 1)), by = y + (h - bh) * (1 - scroll / max); Gfx.roundRect(g, x + w - 4, by, 1.8f, bh, 0.9f, 0x80BFE4EC, 0x80BFE4EC); }
            }
            Gfx.roundRect(g, 6, height - 19, width - 12, 16, 5, 0xC80D1820, 0xD8070D12);
            Gfx.roundStroke(g, 6, height - 19, width - 12, 16, 5, px, (col & 0xFFFFFF) | 0xC0000000);
            Gfx.text(g, f, cmd ? "›_" : "›", cmd ? 11 : 14, height - 15, col, true);
            input.render(g, mx, my, pt);
            if (input.getValue().isEmpty()) Gfx.text(g, f, "Écrire à l'équipage…   « / » : commande", 33, height - 15, 0xFF6E858F, false);
            if (cmd) { String s = "Maj + Entrée : garder ouvert"; Gfx.text(g, f, s, width - 14 - Gfx.width(f, s, false), height - 31, 0x90BFD0D8, false); }
            CommandSuggestions cs = sug();
            if (cs != null) cs.render(g, mx, my);
            Style st = styleAt(mx, my);
            if (st != null && st.getHoverEvent() != null) g.renderComponentHoverEffect(f, st, mx, my);
        }

        /** Style (lien, survol) du message sous la souris. */
        private Style styleAt(double mx, double my) {
            int x = 6, y = listY(), w = listW(), h = listH();
            if (mx < x + 10 || mx > x + w || my < y || my > y + h) return null;
            float yy = y + h - 4 + scroll;
            for (GuiMessage m : shown()) {
                var ls = lines(m, w - 18);
                yy -= ls.size() * LINE + 5;
                int i = (int) Math.floor((my - Math.round(yy) - 2) / LINE);
                if (my >= yy && i >= 0 && i < ls.size()) return UiFont.get().getSplitter().componentStyleAtWidth(ls.get(i), (int) (mx - x - 10));
                if (my >= yy) return null;
            }
            return null;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int b) {
            CommandSuggestions cs = sug();
            if (cs != null && cs.mouseClicked((int) mx, (int) my, b)) return true;
            if (b == 0) {
                Style st = styleAt(mx, my);
                if (st != null && handleComponentClicked(st)) return true;
            }
            return input.mouseClicked(mx, my, b);
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double sx, double sy) {
            CommandSuggestions cs = sug();
            if (cs != null && cs.mouseScrolled(sy)) return true;
            scroll = Math.max(0, Math.min(max, scroll + (float) sy * 14));
            return true;
        }

        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            if (key == 266 || key == 267) { scroll = Math.max(0, Math.min(max, scroll + (key == 266 ? 1 : -1) * (listH() - 20))); return true; }
            if (key == 257 || key == 335) {
                boolean cmd = cmd();
                if (cmd && input.getValue().length() > 1) { SENT.add(minecraft.gui.getGuiTicks()); while (SENT.size() > 30) SENT.remove(0); }
                if (cmd && hasShiftDown()) {
                    handleChatInput(input.getValue(), true);
                    if (minecraft.screen == this) { input.setValue("/"); scroll = 0; }
                    return true;
                }
            }
            return super.keyPressed(key, scan, mods);
        }

        @Override public Component getTitle() { return Component.literal("Discussion"); }
    }
}
