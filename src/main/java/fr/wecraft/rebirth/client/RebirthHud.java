package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.suit.Jetpack;
import fr.wecraft.rebirth.suit.JetpackItem;
import fr.wecraft.rebirth.suit.Suit;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Interface Rebirth : jauges de survie (faim, O₂, batterie de combinaison, ergol du jetpack, armure) dans un panneau
 * sobre, barre d'expérience retirée, barre d'outils qui se cache toute seule et revient dès qu'on s'en sert.
 * Positions et options : /interface.
 */
public final class RebirthHud implements LayeredDraw.Layer {
    public static final int PANEL = 0xC0081016, EDGE = 0xFF2FA9B8, TEXT = 0xFFD8E6EE, DIM = 0xFF7F95A0;
    private static final int BAR_W = 60;

    /* ------------------------------------------------------------ barre d'outils escamotable */

    private static int lastSlot = -1;
    private static ItemStack lastItem = ItemStack.EMPTY;
    private static long lastActive;
    private static float hide, prevHide;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) return;
        long now = p.tickCount;
        ItemStack held = p.getMainHandItem();
        if (p.getInventory().selected != lastSlot || !ItemStack.isSameItem(held, lastItem) || mc.screen != null || p.isUsingItem()) {
            lastActive = now;
            lastSlot = p.getInventory().selected;
            lastItem = held.copy();
        }
        var env = fr.wecraft.rebirth.network.ClientEnvironment.current();
        fr.wecraft.rebirth.client.sound.Muffle.setAir(env == null || !env.managed() ? 1f : Math.min(1f, env.pressureKPa() / 60f));
        fr.wecraft.rebirth.client.sound.Muffle.setListener(mc.gameRenderer.getMainCamera().getPosition());
        prevHide = hide;
        boolean want = autohide() && now - lastActive > 80;
        hide = Math.max(0, Math.min(1, hide + (want ? 0.08f : -0.25f)));
    }

    public static void wake() { if (Minecraft.getInstance().player != null) lastActive = Minecraft.getInstance().player.tickCount; }

    /** La barre d'outils ne se cache plus (retiré à la demande de l'utilisateur, 23/12). */
    static boolean autohide() { return false; }
    static boolean rebirthGauges() { return !RebirthClientConfig.SPEC.isLoaded() || RebirthClientConfig.HUD_REBIRTH.get(); }

    /** Décalage vertical de la barre d'outils (px). */
    public static float hotbarOffsetPublic(float partial) { return hotbarOffset(partial); }

    static float hotbarOffset(float partial) {
        float h = prevHide + (hide - prevHide) * partial;
        h = h * h * (3 - 2 * h);
        return h * 34;
    }

    public static void onLayerPre(RenderGuiLayerEvent.Pre e) {
        ResourceLocation n = e.getName();
        if (n.equals(ClientJump.LAYER)) return;   // rappel avant un saut : jamais masqué
        if (StarWatch.active()) { e.setCanceled(true); return; }
        var scr = Minecraft.getInstance().screen;
        if (fr.wecraft.rebirth.client.chip.ChipPhotos.shooting()) {
            if (n.equals(RebirthMod.id("chip"))) fr.wecraft.rebirth.client.chip.ChipPhotos.finder(e.getGuiGraphics());
            e.setCanceled(true); return;
        }
        // aux commandes d'un drone : seul son affichage de vol reste (et la discussion)
        if (fr.wecraft.rebirth.client.drone.DroneView.active() && !n.equals(fr.wecraft.rebirth.client.drone.DroneView.LAYER) && !n.equals(VanillaGuiLayers.CHAT) && !n.equals(VanillaGuiLayers.OVERLAY_MESSAGE)) { e.setCanceled(true); return; }
        // écrans de verre : les jauges et bandeaux du jeu ne transparaissent plus derrière
        if (scr instanceof fr.wecraft.rebirth.client.chip.GlassScreen || scr instanceof fr.wecraft.rebirth.client.identity.MeridianPanel || scr instanceof BridgeScreen || scr instanceof HelmScreen
                || scr instanceof AirlockKitScreen || scr instanceof fr.wecraft.rebirth.client.wiki.WikiScreen || scr instanceof fr.wecraft.rebirth.client.sound.AlarmVolumeScreen) { e.setCanceled(true); return; }
        // en créatif, le jeu descend le nom de l'objet tenu : il passerait sous le cap de la barre
        if (n.equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) { var mc = net.minecraft.client.Minecraft.getInstance(); if (mc.gameMode != null && !mc.gameMode.canHurtPlayer()) mc.gui.leftHeight = Math.max(mc.gui.leftHeight, 74); }
        if (n.equals(VanillaGuiLayers.EXPERIENCE_BAR) || n.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) { e.setCanceled(true); return; }
        if (rebirthGauges() && (n.getNamespace().equals("appleskin") /* satiété dessinée sur nos propres segments */ || n.equals(VanillaGuiLayers.FOOD_LEVEL) || n.equals(VanillaGuiLayers.ARMOR_LEVEL) || n.equals(VanillaGuiLayers.AIR_LEVEL) || n.equals(VanillaGuiLayers.HOTBAR) || n.equals(VanillaGuiLayers.PLAYER_HEALTH))) {
            e.setCanceled(true);
            return;
        }
        if (n.equals(VanillaGuiLayers.OVERLAY_MESSAGE) && fr.wecraft.rebirth.client.ui.ChatPanel.on()
                && fr.wecraft.rebirth.client.ui.ChatPanel.actionBar(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false))) { e.setCanceled(true); return; }
        if (n.equals(VanillaGuiLayers.CHAT) && fr.wecraft.rebirth.client.ui.ChatPanel.on()) {
            fr.wecraft.rebirth.client.ui.ChatPanel.widget(e.getGuiGraphics());
            e.setCanceled(true);
            return;
        }
        if (slides(n)) {
            e.getGuiGraphics().pose().pushPose();
            e.getGuiGraphics().pose().translate(0, hotbarOffset(e.getPartialTick().getGameTimeDeltaPartialTick(false)), 0);
        }
    }

    public static void onLayerPost(RenderGuiLayerEvent.Post e) {
        if (slides(e.getName())) e.getGuiGraphics().pose().popPose();
    }

    private static boolean slides(ResourceLocation n) {
        return n.equals(VanillaGuiLayers.HOTBAR) || n.equals(VanillaGuiLayers.PLAYER_HEALTH) || n.equals(VanillaGuiLayers.FOOD_LEVEL)
                || n.equals(VanillaGuiLayers.ARMOR_LEVEL) || n.equals(VanillaGuiLayers.AIR_LEVEL);
    }

    /* ------------------------------------------------------------ jauges */

    record Gauge(String label, double f, int color, String value) {}

    static List<Gauge> gauges(Player p) {
        List<Gauge> l = new ArrayList<>();
        boolean survival = Minecraft.getInstance().gameMode != null && Minecraft.getInstance().gameMode.canHurtPlayer();
        boolean vit = fr.wecraft.rebirth.client.hud.VitalsHud.enabled();
        if (!vit && survival && p.getFoodData().getFoodLevel() < 20) l.add(new Gauge("FAIM", p.getFoodData().getFoodLevel() / 20.0, 0xFFE0A030, Integer.toString(p.getFoodData().getFoodLevel())));
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        boolean suit = EvaSuitItem.fullSuit(p);
        if (EvaSuitItem.isTank(chest)) {
            double o = LifepackItem.oxygen(chest) / EvaSuitItem.capacity(chest);
            if (!vit) l.add(new Gauge("O₂ COMBI", o, o < 0.2 ? 0xFFFF5050 : 0xFF50C8FF, Math.round(o * 100) + " %"));
            double pw = Suit.power(chest);
            // HUD à ailes : la batterie est dans le creux gauche ; le panneau ne donne le chiffre que sous 25 %
            if (!vit || pw < 0.25) l.add(new Gauge("BATTERIE", pw, pw < 0.15 ? 0xFFFF5050 : 0xFF7CF07C, Math.round(pw * 100) + " %" + (suit ? "" : " ·")));
        }
        // étanchéité de la combinaison portée, dès qu'elle baisse
        var worn = fr.wecraft.rebirth.suit.SuitKind.worn(p);
        if (worn != null) { double c = fr.wecraft.rebirth.suit.SuitKind.integrity(p); if (c < 0.9) l.add(new Gauge("ÉTANCHÉITÉ", c, c < 0.3 ? 0xFFFF5050 : c < 0.6 ? 0xFFFFB040 : 0xFFBFE4EC, c <= 0 ? "PERCÉE" : Math.round(c * 100) + " %")); }
        ItemStack back = fr.wecraft.rebirth.suit.Gear.lifepack(p);
        if (!vit && back.getItem() instanceof LifepackItem) {
            double o = LifepackItem.oxygen(back) / LifepackItem.capacity();
            l.add(new Gauge("LIFEPACK", o, 0xFF50C8FF, Math.round(o * 100) + " %"));
        }
        ItemStack jp = Jetpack.stack(p);
        if (!vit && !jp.isEmpty()) {
            double f = JetpackItem.fuel(jp) / JetpackItem.CAPACITY;
            l.add(new Gauge("ERGOL", f, 0xFFFF9A30, Math.round(f * 100) + " %"));
        }
        if (!vit && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply()))
            l.add(new Gauge("SOUFFLE", Math.max(0, p.getAirSupply()) / (double) p.getMaxAirSupply(), 0xFFA0E0FF, ""));
        int armor = p.getArmorValue();
        // L'armure reste sur le HUD vanilla de l'inventaire : elle ne change pas en jeu et encombrait le panneau.
        return declutter(l, p.tickCount);
    }

    /** Dernière valeur vue et moment du dernier changement, par jauge. */
    private static final java.util.Map<String, double[]> SEEN = new java.util.HashMap<>();

    /**
     * Ne garde que ce qui demande l'attention : une jauge basse, ou qui bouge (consommation, recharge) depuis moins de
     * 5 s. Une réserve pleine et stable disparaît ; la valeur chiffrée n'est écrite que sous 25 %.
     */
    static List<Gauge> declutter(List<Gauge> all, int tick) {
        List<Gauge> out = new ArrayList<>();
        for (Gauge g : all) {
            double[] st = SEEN.computeIfAbsent(g.label(), k -> new double[]{g.f(), -1000});
            if (Math.abs(st[0] - g.f()) > 0.004) { st[0] = g.f(); st[1] = tick; }
            if (st[1] > tick) st[1] = -1000;
            boolean low = g.f() < ("FAIM".equals(g.label()) ? 0.6 : 0.35);
            boolean moving = tick - st[1] < 100;
            if (!low && !moving && !"SOUFFLE".equals(g.label())) continue;
            out.add(new Gauge(g.label(), g.f(), g.color(), g.f() < 0.25 ? g.value() : ""));
        }
        return out;
    }

    /** Taille du panneau de jauges. */
    static int[] size(Font font, int n) {
        return new int[]{BAR_W + 88, Math.max(1, n) * 11 + 6};
    }

    static int[] pos(int sw, int sh, int w, int h) {
        double gx = RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.GAUGES_X.get() : -1, gy = RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.GAUGES_Y.get() : -1;
        if (gx < 0 || gy < 0) return fr.wecraft.rebirth.client.hud.VitalsHud.enabled() ? new int[]{Math.min(sw - w - 4, sw / 2 + 100), sh - h - 66} : new int[]{Math.min(sw - w - 4, sw / 2 + 96), sh - h - 3};
        return new int[]{(int) Math.round(gx * (sw - w)), (int) Math.round(gy * (sh - h))};
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!rebirthGauges() || mc.options.hideGui || mc.player == null || mc.getDebugOverlay().showDebugScreen() || mc.player.isSpectator()) return;
        List<Gauge> l = gauges(mc.player);
        if (l.isEmpty()) return;
        int[] s = size(mc.font, l.size());
        int[] p = pos(g.guiWidth(), g.guiHeight(), s[0], s[1]);
        draw(g, mc.font, l, p[0], p[1], mc.player.tickCount);
    }

    static void draw(GuiGraphics g, Font font, List<Gauge> l, int x, int y, int tick) {
        int[] s = size(font, l.size());
        panel(g, x, y, s[0], s[1]);
        for (int i = 0; i < l.size(); i++) {
            Gauge gg = l.get(i);
            int yy = y + 4 + i * 11;
            boolean blink = gg.f < 0.15 && (tick / 8) % 2 == 0;
            g.drawString(font, gg.label, x + 4, yy + 1, blink ? 0xFFFF6060 : DIM, false);
            int bx = x + 54;
            g.fill(bx, yy + 2, bx + BAR_W, yy + 7, 0xFF16242C);
            int fw = (int) Math.round(BAR_W * Math.max(0, Math.min(1, gg.f)));
            g.fill(bx, yy + 2, bx + fw, yy + 7, gg.color);
            g.fill(bx, yy + 2, bx + fw, yy + 3, 0x40FFFFFF);
            for (int t = 1; t < 4; t++) g.fill(bx + t * BAR_W / 4, yy + 2, bx + t * BAR_W / 4 + 1, yy + 7, 0x50000000);
            if (!gg.value.isEmpty()) g.drawString(font, gg.value, bx + BAR_W + 4, yy + 1, TEXT, false);
        }
    }

    /** Fond de panneau commun (jauges, environnement). */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + 2, y + h, EDGE);
        g.fill(x + 2, y, x + w, y + 1, 0x602FA9B8);
    }

    /* ------------------------------------------------------------ son atténué dans le vide */

    /** Facteur de volume des sons ambiants selon la pression autour de l'oreille (vide = presque rien). */
    public static float muffle(net.minecraft.client.resources.sounds.SoundInstance s) {
        var env = fr.wecraft.rebirth.network.ClientEnvironment.current();
        if (env == null || !env.managed()) return 1f;
        float kpa = env.pressureKPa();
        if (kpa >= 60) return 1f;
        if (s.getSource() == net.minecraft.sounds.SoundSource.MASTER || s.getSource() == net.minecraft.sounds.SoundSource.MUSIC
                || s.getSource() == net.minecraft.sounds.SoundSource.VOICE || s.isRelative()) return 1f;
        Player p = Minecraft.getInstance().player;
        double d = p == null ? 99 : Math.sqrt(p.distanceToSqr(s.getX(), s.getY(), s.getZ()));
        float air = kpa / 60f;
        float contact = d < 1.6 ? 0.55f : d < 3 ? 0.2f : 0f;   // ce qu'on touche se transmet par la combinaison
        return Math.max(0.03f, Math.max(air, contact));
    }

    public static String fmt(double v) { return String.format(Locale.ROOT, "%.0f", v); }
}
