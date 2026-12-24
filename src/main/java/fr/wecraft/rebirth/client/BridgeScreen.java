package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.bridge.BridgePayload;
import fr.wecraft.rebirth.bridge.BridgeStation;
import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.PlanetsPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Écran d'un poste de passerelle : un cadre commun, un contenu et des commandes propres à chaque poste. */
public class BridgeScreen extends Screen {
    private static final int W = 340, H = 236;
    private static final int CY = 0xFF62E6F2, TX = 0xFFE0E6F0, MU = 0xFF8FA8B0, AMB = 0xFFFFC24A;
    private final BlockPos pos;
    private final BridgeStation st;
    private int x0, y0;
    private EditBox text;

    public BridgeScreen(BlockPos pos, BridgeStation st) {
        super(Component.literal(st.label));
        this.pos = pos;
        this.st = st;
    }

    private void send(String action, String arg) { PacketDistributor.sendToServer(new BridgePayload(pos, action, arg)); }

    private double time() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc.level == null ? 0 : fr.wecraft.rebirth.nav.NavClock.at(mc.level.getGameTime());
    }

    /** Planètes du système triées par distance au vaisseau : nom, distance (surface), relèvement (° , + = tribord). */
    record Contact(String id, String name, double dist, double bearing, boolean rethium) {}

    private List<Contact> contacts(float pt) {
        List<Contact> out = new ArrayList<>();
        PlanetsPayload data = ClientPlanets.current;
        if (data == null || !ClientShipPose.ready()) return out;
        Vec3 s = ClientShipPose.ship(pt);
        Vec3 h = fr.wecraft.rebirth.nav.ShipFrame.heading(ClientShipPose.forward(), ClientShipPose.yaw(pt));
        double hl = Math.max(1e-9, Math.hypot(h.x, h.z)), hx = h.x / hl, hz = h.z / hl;
        for (PlanetsPayload.Visual p : data.planets()) {
            double[] q = p.at(time());
            double tx = q[0] - s.x, tz = q[2] - s.z;
            double d = Math.max(0, Math.sqrt(tx * tx + tz * tz + (q[1] - s.y) * (q[1] - s.y)) - p.size() / 2);
            double b = Math.toDegrees(Math.atan2(tx * -hz + tz * hx, tx * hx + tz * hz));
            out.add(new Contact(p.id(), p.name(), d, b, p.rethium()));
        }
        out.sort(Comparator.comparingDouble(Contact::dist));
        return out;
    }

    static String dist(double d) {
        return d >= 10000 ? String.format(Locale.ROOT, "%.1f k", d / 1000) : String.format(Locale.ROOT, "%.0f", d);
    }

    static String bearing(double b) {
        if (Math.abs(b) < 3) return "droit devant";
        if (Math.abs(b) > 177) return "plein arrière";
        return String.format(Locale.ROOT, "%.0f° %s", Math.abs(b), b > 0 ? "tribord" : "bâbord");
    }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        int by = y0 + H - 30;
        switch (st) {
            case NAVIGATION -> {
                List<Contact> cs = contacts(0);
                int y = y0 + 52;
                for (int i = 0; i < Math.min(8, cs.size()); i++) {
                    Contact c = cs.get(i);
                    addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Cap"), b -> send("auto", c.id())).bounds(x0 + W - 48, y - 3, 36, 14).build());
                    addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Fiche"), b -> PacketDistributor.sendToServer(new fr.wecraft.rebirth.nav.PlanetSheets.Ask(c.id()))).bounds(x0 + W - 92, y - 3, 40, 14).build());
                    y += 17;
                }
                addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Couper le pilote automatique").withStyle(ChatFormatting.GOLD), b -> send("off", "")).bounds(x0 + 12, by, W - 24, 20).build());
            }
            case ENGINES -> {
                double[] steps = {-0.25, 0, 0.25, 0.5, 0.75, 1};
                int bw = (W - 24 - 5 * 4) / 6;
                for (int i = 0; i < steps.length; i++) {
                    double v = steps[i];
                    addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal(v < 0 ? "Arr." : Math.round(v * 100) + " %"), b -> send("throttle", Double.toString(v))).bounds(x0 + 12 + i * (bw + 4), y0 + 150, bw, 20).build());
                }
                addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("ARRÊT D'URGENCE").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), b -> send("stop", "")).bounds(x0 + 12, by, W - 24, 20).build());
                addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Systèmes du vaisseau (électricité, air)…"), b -> {
                    com.google.gson.JsonObject o = new com.google.gson.JsonObject(); o.addProperty("op", "sys.open");
                    fr.wecraft.rebirth.client.security.ClientSecurity.send(pos, o);
                }).bounds(x0 + 12, by - 24, W - 24, 20).build());
            }
            case COMMS -> {
                text = new EditBox(font, x0 + 19, y0 + 57, W - 38, 10, Component.literal("Message"));
                text.setBordered(false); text.setTextColor(TX);
                text.setMaxLength(200);
                text.setHint(Component.literal("Message à tout l'équipage…").withStyle(ChatFormatting.DARK_GRAY));
                addRenderableWidget(text);
                setInitialFocus(text);
                String[] presets = {"Rassemblement en passerelle.", "Préparez-vous au saut.", "Équipe de sortie au sas principal.", "Relève de quart dans dix minutes."};
                for (int i = 0; i < presets.length; i++) {
                    String m = presets[i];
                    addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal(m), b -> send("say", m)).bounds(x0 + 12 + (i % 2) * ((W - 28) / 2 + 4), y0 + 84 + (i / 2) * 24, (W - 28) / 2, 20).build());
                }
                addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Diffuser").withStyle(ChatFormatting.AQUA), b -> { if (!text.getValue().isBlank()) { send("say", text.getValue()); text.setValue(""); } }).bounds(x0 + 12, by, W - 24, 20).build());
            }
            case TACTICAL -> {
                String[] a = {"verte", "jaune", "rouge"};
                ChatFormatting[] c = {ChatFormatting.GREEN, ChatFormatting.GOLD, ChatFormatting.RED};
                int bw = (W - 24 - 8) / 3;
                for (int i = 0; i < 3; i++) {
                    String v = a[i];
                    addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("ALERTE " + v.toUpperCase(Locale.ROOT)).withStyle(c[i], ChatFormatting.BOLD), b -> send("alert", v)).bounds(x0 + 12 + i * (bw + 4), by - 40, bw, 34).build());
                }
            }
            default -> {}
        }
    }

    @Override
    public boolean keyPressed(int key, int sc, int mods) {
        if (st == BridgeStation.COMMS && text != null && text.isFocused() && (key == 257 || key == 335)) {
            if (!text.getValue().isBlank()) { send("say", text.getValue()); text.setValue(""); }
            return true;
        }
        return super.keyPressed(key, sc, mods);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x20000000, 0x50000000);
        fr.wecraft.rebirth.client.ui.Hud.window(g, x0, y0, W, H);
        fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x0 + W / 2f - 30, y0 - 1, 60, 2.4f, 1.2f, ClientBridge.alertColor() | 0xFF000000, ClientBridge.alertColor() | 0xFF000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int tx = x0 + 12, y = y0 + 12;
        fr.wecraft.rebirth.client.ui.Hud.title(g, minecraft.font, st.label.toUpperCase(Locale.ROOT), tx, y, fr.wecraft.rebirth.client.ui.Hud.CY);
        String al = "ALERTE " + ClientBridge.alert.toUpperCase(Locale.ROOT);
        g.drawString(font, al, x0 + W - 12 - font.width(al), y, ClientBridge.alertColor());
        y += 14;
        fr.wecraft.rebirth.client.ui.Gfx.line(g, tx, y, x0 + W - 12, y, Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f), 0xA05FD6E6, 0x105FD6E6);
        y += 8;
        double v = ClientShipPose.speed(), cruise = ClientShipPose.cruise();
        int heading = (int) Math.floorMod(Math.round(Math.toDegrees(ClientShipPose.yaw(pt))), 360);
        switch (st) {
            case NAVIGATION -> {
                g.drawString(font, autopilotLine(), tx, y, AMB);
                y += 18;
                List<Contact> cs = contacts(pt);
                if (cs.isEmpty()) g.drawString(font, "Aucun astre : hors de l'espace du vaisseau ou en saut.", tx, y, MU);
                for (int i = 0; i < Math.min(8, cs.size()); i++) {
                    Contact c = cs.get(i);
                    boolean sel = c.id().equals(ClientBridge.target);
                    g.drawString(font, (sel ? "▶ " : "") + c.name() + (c.rethium() ? " ⚠" : ""), tx, y, sel ? CY : c.rethium() ? 0xFFC08AFF : TX);
                    g.drawString(font, dist(c.dist()) + " b · " + bearing(c.bearing()), tx + 100, y, MU);
                    y += 17;
                }
            }
            case ENGINES -> {
                g.drawString(font, String.format(Locale.ROOT, "Vitesse : %.1f blocs/s (croisière %.0f)", v, cruise), tx, y, TX); y += 13;
                g.drawString(font, String.format(Locale.ROOT, "Consigne de poussée : %d %%", Math.round(ClientShipPose.throttle() * 100)), tx, y, CY); y += 13;
                g.drawString(font, ClientBridge.target.isEmpty() ? "Commande manuelle." : "Pilote automatique engagé : la poussée suit l'astrogation.", tx, y, ClientBridge.target.isEmpty() ? MU : AMB); y += 20;
                int gx = tx, gy = y, gw = W - 24;
                fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, gx, gy, gw, 14, 5, 0x90060B0F, 0x90060B0F);
                int zero = gx + (int) (gw * 0.2);
                double frac = Math.max(-0.25, Math.min(1, v / Math.max(1, cruise)));
                int cur = gx + (int) (gw * (0.2 + 0.8 * frac));
                if (Math.abs(cur - zero) > 1) fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, Math.min(zero, cur), gy + 2.5f, Math.abs(cur - zero), 9, 3, v >= 0 ? 0xFF8AF0FA : 0xFFFFC060, v >= 0 ? 0xFF3FB0C0 : 0xFFD98020);
                int tgt = gx + (int) (gw * (0.2 + 0.8 * ClientShipPose.throttle()));
                g.fill(tgt, gy - 3, tgt + 2, gy + 17, 0xFFFFFFFF);
                g.fill(zero, gy, zero + 1, gy + 14, 0x88FFFFFF);
                g.drawString(font, "Poussée réelle et consigne", tx, gy + 22, MU);
            }
            case SENSORS -> {
                g.drawString(font, String.format(Locale.ROOT, "Cap %03d° · %.1f b/s · balayage passif", heading, v), tx, y, TX);
                y += 16;
                List<Contact> cs = contacts(pt);
                if (cs.isEmpty()) g.drawString(font, "Aucun contact.", tx, y, MU);
                // radar : la proue en haut
                int rx = x0 + W - 80, ry = y0 + 132, rr = 62;
                g.fill(rx - rr, ry, rx + rr, ry + 1, 0x4462E6F2);
                g.fill(rx, ry - rr, rx + 1, ry + rr, 0x4462E6F2);
                fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, rx - rr, ry - rr, 2 * rr, 2 * rr, rr, 0x30103038, 0x30081820);
                for (int k = 1; k <= 3; k++) { float q = rr * k / 3f; fr.wecraft.rebirth.client.ui.Gfx.roundStroke(g, rx - q, ry - q, 2 * q, 2 * q, q, Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f), k == 3 ? 0xB05FD6E6 : 0x405FD6E6); }
                double maxD = cs.isEmpty() ? 1 : Math.log10(10 + cs.get(cs.size() - 1).dist());
                for (Contact c : cs) {
                    double r = rr * Math.log10(10 + c.dist()) / maxD, ra = Math.toRadians(c.bearing());
                    int px = rx + (int) (Math.sin(ra) * r), py = ry - (int) (Math.cos(ra) * r);
                    fr.wecraft.rebirth.client.ui.Gfx.glow(g, px - 2, py - 2, 4, 4, 2, c.rethium() ? 0x80C08AFF : 0x80FFD24A, 3); fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, px - 2, py - 2, 4, 4, 2, c.rethium() ? 0xFFC08AFF : 0xFFFFD24A, c.rethium() ? 0xFFC08AFF : 0xFFFFD24A);
                }
                g.fill(rx - 2, ry - 4, rx + 2, ry + 3, CY);
                for (int i = 0; i < Math.min(9, cs.size()); i++) {
                    Contact c = cs.get(i);
                    g.drawString(font, c.name(), tx, y, c.rethium() ? 0xFFC08AFF : TX);
                    g.drawString(font, dist(c.dist()) + " · " + bearing(c.bearing()), tx + 70, y, MU);
                    y += 13;
                }
            }
            case COMMS -> { fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x0 + 12, y0 + 52, W - 24, 18, 4, 0x90060B0F, 0x90060B0F); fr.wecraft.rebirth.client.ui.Gfx.roundStroke(g, x0 + 12, y0 + 52, W - 24, 18, 4, Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f), CY); g.drawString(font, "Message diffusé à tout l'équipage et au journal du Meridian.", tx, y, MU); text.render(g, mx, my, pt); }
            case TACTICAL -> {
                g.drawString(font, "Condition actuelle :", tx, y, MU);
                y += 16;
                String a = "ALERTE " + ClientBridge.alert.toUpperCase(Locale.ROOT);
                g.pose().pushPose();
                g.pose().translate(tx, y, 0);
                g.pose().scale(2.5f, 2.5f, 1);
                g.drawString(font, a, 0, 0, ClientBridge.alertColor());
                g.pose().popPose();
                y += 34;
                g.drawString(font, ClientBridge.alert.equals("rouge") ? "Tout l'équipage à son poste." : ClientBridge.alert.equals("jaune") ? "Vigilance accrue, postes armés." : "Routine de bord.", tx, y, TX);
            }
            default -> {
                g.drawString(font, String.format(Locale.ROOT, "Vitesse %.1f b/s · cap %03d° · poussée %d %%", v, heading, Math.round(ClientShipPose.throttle() * 100)), tx, y, TX); y += 14;
                g.drawString(font, autopilotLine(), tx, y, AMB); y += 14;
                List<Contact> cs = contacts(pt);
                if (!cs.isEmpty()) g.drawString(font, "Plus proche : " + cs.get(0).name() + " · " + dist(cs.get(0).dist()) + " b · " + bearing(cs.get(0).bearing()), tx, y, CY);
            }
        }
    }

    private String autopilotLine() {
        if (ClientBridge.target.isEmpty()) return "Pilote automatique : coupé.";
        String name = ClientBridge.target;
        PlanetsPayload data = ClientPlanets.current;
        if (data != null) for (PlanetsPayload.Visual p : data.planets()) if (p.id().equals(ClientBridge.target)) name = p.name();
        return "Pilote automatique → " + name + (ClientBridge.status.isEmpty() ? "" : " · " + ClientBridge.status);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
