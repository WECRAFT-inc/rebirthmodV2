package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.client.ContainerStyle;
import fr.wecraft.rebirth.client.chip.ChipUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetBeaconPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Balise. La pyramide s'allume étage par étage à gauche ; chaque étage ouvre une colonne de pouvoirs, la quatrième
 * donnant un pouvoir de plus ou le niveau II du premier. Dessous : le sac, l'offrande et les deux boutons.
 * Le menu du serveur est celui d'origine.
 */
public final class BaliseScreen extends AbstractContainerScreen<BeaconMenu> {
    private static final int W = 318, H = 214, CX = 88, COL = 53, GAP = 3, TOP = 24, OX = 200;
    private static final String[] ROMAN = {"I", "II", "III", "IV"};
    private static final Map<String, String> USE = Map.of("speed", "Se déplacer plus vite", "haste", "Miner et frapper plus vite", "resistance", "Encaisser moins de dégâts",
            "jump_boost", "Sauter plus haut", "strength", "Frapper plus fort", "regeneration", "Reprendre de la vie");

    private record Tile(Holder<MobEffect> fx, int tier, boolean up, int x, int y, int h) {}

    private final List<Tile> tiles = new ArrayList<>();
    private final long born = System.currentTimeMillis();
    private Holder<MobEffect> first, second;
    private int beam = 0xFF9FF0FA;

    public BaliseScreen(BeaconMenu m, Inventory inv, Component title) {
        super(m, inv, title);
        imageWidth = W; imageHeight = H;
        first = m.getPrimaryEffect(); second = m.getSecondaryEffect();
        m.addSlotListener(new ContainerListener() {
            @Override public void slotChanged(AbstractContainerMenu c, int i, ItemStack s) {}
            @Override public void dataChanged(AbstractContainerMenu c, int i, int v) { first = m.getPrimaryEffect(); second = m.getSecondaryEffect(); }
        });
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.hitResult instanceof BlockHitResult b && mc.level.getBlockEntity(b.getBlockPos()) instanceof BeaconBlockEntity be) {
            var l = be.getBeamSections();
            if (!l.isEmpty()) beam = 0xFF000000 | l.get(l.size() - 1).getColor();
        }
    }

    /** La balise et les villageois d'origine laissent la place aux écrans de bord. */
    public static void onOpen(ScreenEvent.Opening e) {
        if (!ContainerStyle.enabledPublic() || e.getNewScreen() == null || Minecraft.getInstance().player == null) return;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        if (e.getNewScreen().getClass() == BeaconScreen.class) { BeaconScreen s = (BeaconScreen) e.getNewScreen(); e.setNewScreen(new BaliseScreen(s.getMenu(), inv, s.getTitle())); }
        else if (e.getNewScreen().getClass() == net.minecraft.client.gui.screens.inventory.MerchantScreen.class) {
            var s = (net.minecraft.client.gui.screens.inventory.MerchantScreen) e.getNewScreen(); e.setNewScreen(new EchangeScreen(s.getMenu(), inv, s.getTitle()));
        }
    }

    @Override
    protected void init() {
        super.init();
        for (Slot s : menu.slots) {
            if (!(s.container instanceof Inventory)) { ContainerLayout.move(s, OX + 4, 128); continue; }
            ContainerLayout.bag(s, 11, 125);
        }
        tiles.clear();
        for (int t = 0; t < 4 && t < BeaconBlockEntity.BEACON_EFFECTS.size(); t++) {
            var l = BeaconBlockEntity.BEACON_EFFECTS.get(t);
            int n = l.size() + (t == 3 ? 1 : 0), h = (68 - (n - 1) * GAP) / Math.max(1, n), x = CX + t * (COL + GAP);
            for (int i = 0; i < l.size(); i++) tiles.add(new Tile(l.get(i), t, false, x, TOP + 13 + i * (h + GAP), h));
            if (t == 3) tiles.add(new Tile(null, 3, true, x, TOP + 13 + l.size() * (h + GAP), h));
        }
    }

    private Holder<MobEffect> fx(Tile t) { return t.up ? first : t.fx; }
    private boolean open(Tile t) { return t.tier < menu.getLevels() && fx(t) != null; }
    private boolean chosen(Tile t) { return fx(t) != null && (t.tier < 3 ? t.fx.equals(first) : fx(t).equals(second)); }
    private boolean ready() { return first != null && menu.hasPayment() && menu.getLevels() > 0; }
    private Tile under(double mx, double my) {
        for (Tile t : tiles) if (mx >= leftPos + t.x && mx < leftPos + t.x + COL && my >= topPos + t.y && my < topPos + t.y + t.h) return t;
        return null;
    }
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        Tile t = under(mx, my);
        if (t != null) {
            if (b == 0 && open(t) && !chosen(t)) {
                click(1.1f);
                if (t.tier < 3) { if (second != null && second.equals(first)) second = t.fx; first = t.fx; }
                else second = fx(t);
            }
            return true;
        }
        if (b == 0 && in(mx, my, leftPos + OX, topPos + 166, 109, 18)) {
            if (ready()) {
                click(1.3f);
                if (minecraft.getConnection() != null) minecraft.getConnection().send(new ServerboundSetBeaconPacket(Optional.of(first), Optional.ofNullable(second)));
                minecraft.player.closeContainer();
            }
            return true;
        }
        if (b == 0 && in(mx, my, leftPos + OX, topPos + 188, 109, 18)) { click(0.9f); minecraft.player.closeContainer(); return true; }
        return super.mouseClicked(mx, my, b);
    }

    private void click(float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch)); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        Tile t = under(mx, my);
        if (t == null) return;
        List<Component> l = new ArrayList<>();
        Holder<MobEffect> e = fx(t);
        if (e == null) l.add(Gfx.ui("Niveau II du pouvoir choisi"));
        else {
            l.add(Gfx.bold(name(t)));
            String u = USE.get(e.unwrapKey().map(k -> k.location().getPath()).orElse(""));
            if (u != null) l.add(Gfx.ui(u).withColor(0x9DB4BD));
        }
        if (t.tier >= menu.getLevels()) l.add(Gfx.ui(t.tier == 0 ? "Il faut une pyramide de 1 étage" : "Il faut une pyramide de " + (t.tier + 1) + " étages").withColor(0xF2B33D));
        g.renderComponentTooltip(font, l, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {}

    private String name(Tile t) {
        Holder<MobEffect> e = fx(t);
        return e == null ? "Niveau II" : e.value().getDisplayName().getString() + (t.up ? " II" : "");
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        Font f = Minecraft.getInstance().font;
        int x = leftPos, y = topPos, lv = menu.getLevels();
        float px = ChipUi.hair(), age = (System.currentTimeMillis() - born) / 1000f, lit = Math.min(lv, age * 5);
        Hud.window(g, x, y, W, H);
        Hud.title(g, f, title.getString().toUpperCase(java.util.Locale.ROOT), x + 10, y + 7, Hud.CY);
        Gfx.line(g, x + 10, y + 19, x + W - 10, y + 19, px, 0xA05FD6E6, 0x005FD6E6);
        String head = lv == 0 ? "Pyramide incomplète" : "Portée " + (lv * 10 + 10) + " m";
        ChipUi.small(g, head, x + W - 10 - ChipUi.smallWidth(head), y + 9, lv == 0 ? ChipUi.AMB : ChipUi.MUTED);
        pyramid(g, x + 10, y + TOP, 70, 81, lit, age);
        // un étage, une colonne
        for (int t = 0; t < 4; t++) {
            float k = Math.max(0, Math.min(1, lit - t)); int cx = x + CX + t * (COL + GAP);
            Gfx.para(g, cx, y + TOP, COL - 4, 9, 4, 0x60101B22, 0x60101B22);
            if (k > 0) Gfx.para(g, cx, y + TOP, (COL - 4) * k, 9, 4, 0xFF3FA9B8, 0xFF1F6470);
            Gfx.paraStroke(g, cx, y + TOP, COL - 4, 9, 4, px, k >= 1 ? 0xB08FEAF5 : 0x40B6CCD6);
            String s = t == 3 ? "IV · BONUS" : "ÉTAGE " + ROMAN[t]; float w = ChipUi.boldWidth(s, 0.62f);
            ChipUi.bold(g, s, cx + (COL - w) / 2f, y + TOP + 2.2f, 0.62f, k >= 1 ? 0xFFFFFFFF : 0xFF6E858F);
        }
        Tile over = under(mx, my);
        for (Tile t : tiles) tile(g, t, x + t.x, y + t.y, t == over);
        // sac
        InventoryLayout.section(g, f, "SAC", x + 10, y + 111, x + 188);
        for (Slot s : menu.slots) if (s.container instanceof Inventory) Hud.cell(g, x + s.x - 1, y + s.y - 1, 18, false);
        Gfx.line(g, x + 11, y + 185.5f, x + 188, y + 185.5f, px, 0x605FD6E6, 0x105FD6E6);
        offering(g, f, x + OX, y + 111, mx, my);
    }

    private void offering(GuiGraphics g, Font f, int x, int y, int mx, int my) {
        InventoryLayout.section(g, f, "OFFRANDE", x, y, x + 109);
        Hud.cell(g, x, y + 13, 24, true);
        List<Item> l = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.BEACON_PAYMENT_ITEMS).forEach(h -> l.add(h.value()));
        int n = Math.min(5, l.size()), shift = l.size() > 5 ? (int) (System.currentTimeMillis() / 1200 % l.size()) : 0;
        boolean paid = menu.hasPayment();
        for (int i = 0; i < n && !paid; i++) {   // ce qu'elle accepte ; une fois servie, le nom de l'offrande suffit
            g.pose().pushPose(); g.pose().translate(x + 31 + i * 16, y + 19, 0); g.pose().scale(0.8f, 0.8f, 1);
            g.renderFakeItem(new ItemStack(l.get((i + shift) % l.size())), 0, 0);
            g.pose().popPose();
        }
        if (paid) ChipUi.small(g, ChipUi.trimSmall(menu.getSlot(0).getItem().getHoverName().getString(), 76), x + 31, y + 22, ChipUi.TXT);
        String s; int c = ChipUi.MUTED;
        if (menu.getLevels() == 0) { s = "Complétez la pyramide"; c = ChipUi.AMB; }
        else if (first == null) s = "Choisissez un pouvoir";
        else if (!paid) s = "Déposez-en un ici";
        else { s = "Prête à s'activer"; c = ChipUi.GREEN; }
        ChipUi.small(g, s, x, y + 43, c);
        ChipUi.button(g, x, y + 55, 109, 18, "Activer", ready() ? ChipUi.GREEN : Hud.CY, mx, my, ready());
        ChipUi.button(g, x, y + 77, 109, 18, "Annuler", 0xFFB6CCD6, mx, my, true);
    }

    private void tile(GuiGraphics g, Tile t, int x, int y, boolean over) {
        boolean open = open(t), on = open && chosen(t), hot = over && open;
        float px = ChipUi.hair();
        if (on || hot) Gfx.glow(g, x, y, COL, t.h, 4, on ? 0x485FD6E6 : 0x285FD6E6, 4);
        Gfx.roundRect(g, x, y, COL, t.h, 4, on ? 0xC01D4C58 : hot ? 0xA0173A45 : open ? 0x70141F27 : 0x48080D11, on ? 0xC00F2D36 : hot ? 0xA00C252D : open ? 0x780A1218 : 0x48080D11);
        Gfx.roundStroke(g, x, y, COL, t.h, 4, px * (on ? 1.6f : 1), on ? 0xFF8FEAF5 : hot ? Hud.CY : open ? 0x90B6CCD6 : 0x30B6CCD6);
        Holder<MobEffect> e = fx(t);
        float cy = y + (t.h - 26) / 2f, a = open ? 1 : 0.28f;
        if (e != null) {
            g.flush(); com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.setColor(1, 1, 1, a);
            g.pose().pushPose(); g.pose().translate(x + COL / 2f - 9, cy, 0);
            g.blit(0, 0, 0, 18, 18, Minecraft.getInstance().getMobEffectTextures().get(e));
            g.pose().popPose(); g.flush(); g.setColor(1, 1, 1, 1);
        } else {   // renfort : deux chevrons en attendant un premier pouvoir
            float m = x + COL / 2f; for (int i = 0; i < 2; i++) { float q = cy + 6 + i * 5; Gfx.line(g, m - 5, q + 4, m, q, px * 2, 0x605FD6E6, 0x605FD6E6); Gfx.line(g, m, q, m + 5, q + 4, px * 2, 0x605FD6E6, 0x605FD6E6); }
        }
        if (t.up && e != null) { Gfx.roundRect(g, x + COL / 2f + 4, cy + 10, 9, 8, 2, 0xF0102028, 0xF0102028); Gfx.roundStroke(g, x + COL / 2f + 4, cy + 10, 9, 8, 2, px, open ? Hud.CY : 0x405FD6E6); ChipUi.bold(g, "II", x + COL / 2f + 6.3f, cy + 11.4f, 0.6f, open ? 0xFFFFFFFF : 0xFF6E858F); }
        String s = name(t);
        float k = Math.min(0.8f, (COL - 6) / Math.max(1, Gfx.measure(Minecraft.getInstance().font, s, false, 1))), w = Gfx.measure(Minecraft.getInstance().font, s, false, k);
        g.pose().pushPose(); g.pose().translate(x + (COL - w) / 2f, cy + 20 + (0.8f - k) * 4, 0); g.pose().scale(k, k, 1);
        Gfx.text(g, Minecraft.getInstance().font, s, 0, 0, on ? 0xFFFFFFFF : open ? 0xFFD5E3E8 : 0xFF5E707A, false);
        g.pose().popPose();
    }

    /** Pyramide en relief : les étages s'allument du sommet vers la base, puis le faisceau monte. */
    private void pyramid(GuiGraphics g, int x, int y, int w, int h, float lit, float age) {
        float px = ChipUi.hair(), cx = x + w / 2f, base = y + h - 25, step = 6.8f;
        Gfx.roundRect(g, x, y, w, h, 4, 0x3814323C, 0x20050A0E);
        for (int yy = y + 3; yy < y + h - 2; yy += 3) Gfx.line(g, x + 3, yy, x + w - 3, yy, Math.max(1f, Gfx.scale() * 0.25f), 0x0C5FD6E6, 0x0C5FD6E6);
        Gfx.roundStroke(g, x, y, w, h, 4, px, 0x405FD6E6);
        float top = base - 4 * step;
        if (menu.getLevels() > 0) {   // faisceau
            float up = Math.min(1, Math.max(0, age * 2.2f - 0.6f)), y1 = top - 7 - (top - 7 - y - 2) * up; int c = beam & 0xFFFFFF;
            Gfx.quad2(g, cx - 7, y1, cx + 7, y1, cx + 4, top - 6, cx - 4, top - 6, c, 0x38000000 | c);
            Gfx.quad2(g, cx - 2.4f, y1, cx + 2.4f, y1, cx + 2.4f, top - 5, cx - 2.4f, top - 5, 0x30000000 | c, 0xD0000000 | c);
            for (int i = 0; i < 5 && up >= 1; i++) { float q = (age * 0.45f + i * 0.2f) % 1, yy = top - 8 - (top - 10 - y) * q, xx = cx + (float) Math.sin(i * 2.4f + age) * 5; Hud.fillF(g, xx, yy, xx + 1, yy + 1, Gfx.a(0xFFFFFFFF, (1 - q) * 0.8f)); }
        }
        for (int k = 0; k < 4; k++) {
            float half = (9 - 2 * k) * 3.4f, on = Math.max(0, Math.min(1, lit - (3 - k)));
            float yt = base - (k + 1) * step, pulse = on * (0.85f + 0.15f * (float) Math.sin(age * 2.4f + k));
            block(g, cx, yt, half, step, on, pulse, px);
        }
        block(g, cx, top - 7, 4.6f, 7, menu.getLevels() > 0 ? 1.4f : 0, 1, px);
    }

    private static void block(GuiGraphics g, float cx, float yt, float a, float h, float on, float pulse, float px) {
        float b = a / 2; boolean core = on > 1; on = Math.min(1, on);
        int t0 = Gfx.mix(0xFF16242B, core ? 0xFFE9FEFF : 0xFF58CFDF, on * pulse), l0 = Gfx.mix(0xFF101A20, core ? 0xFF9BEAF5 : 0xFF2C8493, on * pulse), r0 = Gfx.mix(0xFF0B1318, core ? 0xFF6CCDDC : 0xFF1B5662, on * pulse);
        Gfx.quad2(g, cx - a, yt, cx, yt + b, cx, yt + b + h, cx - a, yt + h, l0, Gfx.mix(l0, 0xFF05090C, 0.35f));
        Gfx.quad2(g, cx, yt + b, cx + a, yt, cx + a, yt + h, cx, yt + b + h, r0, Gfx.mix(r0, 0xFF05090C, 0.35f));
        Gfx.quad2(g, cx, yt - b, cx + a, yt, cx, yt + b, cx - a, yt, Gfx.mix(t0, 0xFFFFFFFF, 0.12f * on), t0);
        int e = Gfx.mix(0x505FD6E6, 0xE0B8F6FF, on);
        Gfx.line(g, cx - a, yt, cx, yt + b, px, e, e); Gfx.line(g, cx, yt + b, cx + a, yt, px, e, e);
        Gfx.line(g, cx - a, yt, cx, yt - b, px, Gfx.a(e, 0.6f), Gfx.a(e, 0.6f)); Gfx.line(g, cx, yt - b, cx + a, yt, px, Gfx.a(e, 0.6f), Gfx.a(e, 0.6f));
        Gfx.line(g, cx, yt + b, cx, yt + b + h, px, Gfx.a(e, 0.7f), Gfx.a(e, 0.25f));
    }
}
