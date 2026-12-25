package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.client.chip.ChipUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.Comparator;

/**
 * Échanges avec un villageois ou un marchand. À gauche les offres en toutes lettres, avec leur prix et ce qu'il en
 * reste ; à droite le marchand en personne, son niveau, l'échange en cours et le sac. Le menu du serveur est celui
 * d'origine : les offres se choisissent d'un clic, le résultat se prend dans sa case.
 */
public final class EchangeScreen extends AbstractContainerScreen<MerchantMenu> {
    private static final int W = 318, H = 214, LX = 9, LY = 25, LW = 115, LH = 181, ROW = 26, RX = 131, TX = 189;
    /** Marchand à montrer quand il n'y en a pas devant le joueur (essais). */
    public static LivingEntity demo;

    private final LivingEntity who;
    private final long born = System.currentTimeMillis();
    private int shop = -1;
    private float scroll, goal;
    private boolean drag;

    public EchangeScreen(MerchantMenu m, Inventory inv, Component title) {
        super(m, inv, title);
        imageWidth = W; imageHeight = H;
        who = find();
    }

    private static LivingEntity find() {
        Minecraft mc = Minecraft.getInstance();
        if (demo != null) return demo;
        if (mc.level == null || mc.player == null) return null;
        if (mc.crosshairPickEntity instanceof LivingEntity l && l instanceof Merchant) return l;
        return mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(6), e -> e instanceof Merchant).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player))).orElse(null);
    }

    @Override
    protected void init() {
        super.init();
        for (Slot s : menu.slots) {
            if (s.container instanceof Inventory) ContainerLayout.bag(s, RX + 1, 125);
            else ContainerLayout.move(s, s.index == 0 ? TX + 1 : s.index == 1 ? TX + 33 : TX + 100, 82);
        }
    }

    /* ------------------------------------------------------------ offres */

    private MerchantOffers offers() { return menu.getOffers(); }
    private float max() { return Math.max(0, offers().size() * ROW - 2 - LH); }
    private MerchantOffer picked() { return shop >= 0 && shop < offers().size() ? offers().get(shop) : null; }

    private int row(double mx, double my) {
        if (mx < leftPos + LX || mx >= leftPos + LX + LW - 6 || my < topPos + LY || my >= topPos + LY + LH) return -1;
        double v = my - topPos - LY + scroll; int i = (int) (v / ROW);
        return i < offers().size() && v - i * ROW < ROW - 2 ? i : -1;
    }

    private void pick(int i) {
        shop = i;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.1f));
        menu.setSelectionHint(i); menu.tryMoveItems(i);
        if (minecraft.getConnection() != null) minecraft.getConnection().send(new ServerboundSelectTradePacket(i));
    }

    private int have(ItemCost c) {
        int n = 0;
        for (ItemStack s : minecraft.player.getInventory().items) if (!s.isEmpty() && c.test(s)) n += s.getCount();
        for (int i = 0; i < 2; i++) { ItemStack s = menu.getSlot(i).getItem(); if (!s.isEmpty() && c.test(s)) n += s.getCount(); }
        return n;
    }
    private boolean payable(MerchantOffer o) { return have(o.getItemCostA()) >= o.getCostA().getCount() && (o.getItemCostB().isEmpty() || have(o.getItemCostB().get()) >= o.getCostB().getCount()); }

    /** Nom de l'objet vendu ; un livre enchanté porte le nom de son enchantement. */
    private static String label(ItemStack s) {
        ItemEnchantments en = s.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!en.isEmpty()) { var e = en.entrySet().iterator().next(); return Enchantment.getFullname(e.getKey(), e.getIntValue()).getString(); }
        return s.getHoverName().getString();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        drag = false;
        int i = row(mx, my);
        if (i >= 0) { if (b == 0) pick(i); return true; }
        if (b == 0 && max() > 0 && mx >= leftPos + LX + LW - 6 && mx < leftPos + LX + LW + 1 && my >= topPos + LY && my < topPos + LY + LH) { drag = true; follow(my); return true; }
        return super.mouseClicked(mx, my, b);
    }

    private void follow(double my) { float k = LH * Math.min(1, LH / (max() + LH)); goal = Mth.clamp((float) (my - topPos - LY - k / 2) / Math.max(1, LH - k), 0, 1) * max(); }

    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) { if (drag) { follow(my); return true; } return super.mouseDragged(mx, my, b, dx, dy); }
    @Override public boolean mouseReleased(double mx, double my, int b) { drag = false; return super.mouseReleased(mx, my, b); }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < leftPos || mx >= leftPos + RX) return super.mouseScrolled(mx, my, sx, sy);
        goal = Mth.clamp(goal - (float) sy * ROW, 0, max());
        return true;
    }

    @Override
    public boolean keyPressed(int k, int sc, int mod) {
        if ((k == 264 || k == 265) && !offers().isEmpty()) {   // haut, bas
            int i = Mth.clamp(shop + (k == 264 ? 1 : -1), 0, offers().size() - 1);
            if (i != shop) pick(i);
            goal = Mth.clamp(goal, Math.max(0, i * ROW - LH + ROW), Math.max(0, i * ROW)); goal = Mth.clamp(goal, 0, max());
            return true;
        }
        return super.keyPressed(k, sc, mod);
    }

    /* ------------------------------------------------------------ dessin */

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        goal = Mth.clamp(goal, 0, max());
        scroll += (goal - scroll) * Math.min(1, 0.35f + pt * 0.1f); if (Math.abs(goal - scroll) < 0.3f) scroll = goal;
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int i = row(mx, my);
        if (i < 0) return;
        MerchantOffer o = offers().get(i);
        float x = mx - leftPos - LX, y = my - topPos - LY + scroll - i * ROW;
        ItemStack tip = x < 23 ? o.getResult() : y >= 11 && x < 23 + price(o.getCostA(), o.getBaseCostA()) ? o.getCostA() : y >= 11 && !o.getCostB().isEmpty() && x >= 33 + price(o.getCostA(), o.getBaseCostA()) && x < 45 + price(o.getCostA(), o.getBaseCostA()) ? o.getCostB() : ItemStack.EMPTY;
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        Font f = Minecraft.getInstance().font;
        int x = leftPos, y = topPos; float px = ChipUi.hair();
        Hud.window(g, x, y, W, H);
        Hud.title(g, f, "ÉCHANGES", x + 10, y + 7, Hud.CY);
        Gfx.line(g, x + 10, y + 19, x + W - 10, y + 19, px, 0xA05FD6E6, 0x005FD6E6);
        list(g, x + LX, y + LY, mx, my);
        merchant(g, x, y, mx, my);
        InventoryLayout.section(g, f, "SAC", x + RX, y + 111, x + W - 9);
        for (Slot s : menu.slots) if (s.container instanceof Inventory) Hud.cell(g, x + s.x - 1, y + s.y - 1, 18, false);
        Gfx.line(g, x + RX, y + 185.5f, x + RX + 178, y + 185.5f, px, 0x605FD6E6, 0x105FD6E6);
    }

    private void list(GuiGraphics g, int x, int y, int mx, int my) {
        int n = offers().size(), over = row(mx, my);
        if (n == 0) { ChipUi.small(g, "Rien à proposer", x + 2, y + 4, ChipUi.MUTED); return; }
        float in = Math.min(1, (System.currentTimeMillis() - born) / 260f);
        g.flush(); g.enableScissor(x - 1, y - 1, x + LW - 5, y + LH + 1);
        for (int i = 0; i < n; i++) {
            float ry = y + i * ROW - scroll + (1 - in) * (6 + i * 3);
            if (ry > y + LH || ry + ROW < y) continue;
            offer(g, offers().get(i), x, ry, LW - 7, i == shop, i == over);
        }
        g.flush(); g.disableScissor();
        if (max() > 0) {
            float k = LH * LH / (max() + LH), at = (LH - k) * scroll / max(); boolean hot = drag || mx >= x + LW - 6 && mx < x + LW + 1 && my >= y && my < y + LH;
            Gfx.roundRect(g, x + LW - 4, y, 2.4f, LH, 1.2f, 0x405FD6E6, 0x205FD6E6);
            Gfx.roundRect(g, x + LW - 4, y + at, 2.4f, k, 1.2f, hot ? 0xFFFFFFFF : Hud.CY, hot ? 0xFFFFFFFF : 0xFF3B97A4);
        }
    }

    /** Largeur d'un prix : icône, quantité, et l'ancien prix barré s'il a changé. */
    private static float price(ItemStack s, ItemStack base) { return 11 + ChipUi.smallWidth("" + s.getCount()) + (s.getCount() != base.getCount() ? ChipUi.smallWidth("" + base.getCount()) + 3 : 0); }

    private static void mini(GuiGraphics g, ItemStack s, float x, float y) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(0.6f, 0.6f, 0.6f); g.renderFakeItem(s, 0, 0); g.pose().popPose();
    }

    private void offer(GuiGraphics g, MerchantOffer o, int x, float y, int w, boolean on, boolean hot) {
        boolean out = o.isOutOfStock(), pay = !out && payable(o);
        int h = ROW - 2; float px = ChipUi.hair();
        if (on) Gfx.glow(g, x, y, w, h, 4, 0x305FD6E6, 3);
        Gfx.roundRect(g, x, y, w, h, 4, on ? 0xB01D4C58 : hot ? 0x40BFE4EC : 0x22BFE4EC, on ? 0xB00F2D36 : hot ? 0x30BFE4EC : 0x14BFE4EC);
        if (on || hot) Gfx.roundStroke(g, x, y, w, h, 4, px, on ? 0xFF8FEAF5 : 0x705FD6E6);
        Hud.cell(g, x + 3, y + 3, 18, false);
        g.pose().pushPose(); g.pose().translate(x + 4, y + 4, 0);
        g.renderFakeItem(o.getResult(), 0, 0); g.renderItemDecorations(Minecraft.getInstance().font, o.getResult(), 0, 0);
        g.pose().popPose();
        g.pose().pushPose(); g.pose().translate(0, y - Math.round(y), 0); int yy = Math.round(y);
        ChipUi.small(g, ChipUi.trimSmall(label(o.getResult()), w - 29), x + 25, yy + 4, out ? 0xFF6E858F : pay || on ? ChipUi.TXT : 0xFFB4C6CD);
        ItemStack a = o.getCostA(), base = o.getBaseCostA(), b = o.getCostB();
        float cx = x + 25; int col = out ? 0xFF5E707A : have(o.getItemCostA()) >= a.getCount() ? ChipUi.MUTED : 0xFFE08585;
        mini(g, a, cx - 1, yy + 12.5f); cx += 10;
        if (a.getCount() != base.getCount()) {   // prix changé : l'ancien reste lisible, barré
            int bw = ChipUi.smallWidth("" + base.getCount());
            ChipUi.small(g, "" + base.getCount(), Math.round(cx), yy + 14, 0xFF6E858F); Gfx.line(g, cx - 0.5f, yy + 17.4f, cx + bw + 0.5f, yy + 16.6f, px * 1.2f, 0xFF9DB4BD, 0xFF9DB4BD); cx += bw + 3;
            col = out ? col : a.getCount() < base.getCount() ? ChipUi.GREEN : ChipUi.AMB;
        }
        ChipUi.small(g, "" + a.getCount(), Math.round(cx), yy + 14, col); cx += ChipUi.smallWidth("" + a.getCount()) + 3;
        if (!b.isEmpty()) {
            ChipUi.small(g, "+", Math.round(cx), yy + 14, 0xFF6E858F); cx += 6; mini(g, b, cx, yy + 12.5f); cx += 11;
            ChipUi.small(g, "" + b.getCount(), Math.round(cx), yy + 14, out ? 0xFF5E707A : have(o.getItemCostB().orElseThrow()) >= b.getCount() ? ChipUi.MUTED : 0xFFE08585); cx += ChipUi.smallWidth("" + b.getCount()) + 3;
        }
        int left = o.getMaxUses() - o.getUses(); String s = out ? "Épuisé" : left <= 3 ? "Reste " + left : "";
        if (!s.isEmpty()) { float sw = ChipUi.boldWidth(s, 0.66f); if (cx + sw < x + w - 3) ChipUi.bold(g, s, x + w - 4 - sw, yy + 14.6f, 0.66f, out ? 0xFFFF7A6E : ChipUi.AMB); }
        g.pose().popPose();
    }

    private void merchant(GuiGraphics g, int x, int y, int mx, int my) {
        float px = ChipUi.hair();
        int x0 = x + RX, y0 = y + LY, x1 = x0 + 50, y1 = y0 + 78;
        Gfx.roundRect(g, x0, y0, 50, 78, 4, 0x3814323C, 0x20050A0E);
        for (int yy = y0 + 3; yy < y1 - 2; yy += 3) Gfx.line(g, x0 + 3, yy, x1 - 3, yy, Math.max(1f, Gfx.scale() * 0.25f), 0x0C5FD6E6, 0x0C5FD6E6);
        Gfx.roundStroke(g, x0, y0, 50, 78, 4, px, 0x405FD6E6);
        Gfx.line(g, x0 + 8, y1 - 6.5f, x1 - 8, y1 - 6.5f, px, 0x005FD6E6, 0x605FD6E6);
        if (who != null) InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0, y0 + 2, x1, y1, Math.round(33 / Math.max(0.8f, who.getBbHeight() / 1.95f)), 0.0625f, mx, my, who);
        else ChipUi.icon(g, ChipUi.Icon.USER, x0 + 15f, y0 + 28f, 20, 0x805FD6E6);
        // nom, métier, niveau
        int tx = x + TX, w = 120, lv = menu.getTraderLevel(); boolean ranks = lv > 0 && lv <= 5 && menu.showProgressBar();
        String name = title.getString(); float k = Math.min(1.1f, w / Math.max(1, ChipUi.boldWidth(name, 1)));
        ChipUi.bold(g, name, tx, y + 25 + (1.1f - k) * 4, k, 0xFFFFFFFF);
        String sub = ranks ? Component.translatable("merchant.level." + lv).getString() : "De passage";
        if (who instanceof Villager v && v.hasCustomName()) { var id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(v.getVillagerData().getProfession()); sub = Component.translatable("entity.minecraft.villager." + (id.getNamespace().equals("minecraft") ? "" : id.getNamespace() + ".") + id.getPath()).getString() + " · " + sub; }
        ChipUi.small(g, ChipUi.trimSmall(sub, w), tx, y + 38, ChipUi.MUTED);
        if (ranks) ranks(g, tx, y + 49, w, lv);
        // échange en cours
        MerchantOffer o = picked(); String s; int c = ChipUi.MUTED;
        if (menu.getSlot(2).hasItem()) { s = "Prenez l'objet à droite"; c = ChipUi.GREEN; }
        else if (o == null) s = "Choisissez une offre";
        else if (o.isOutOfStock()) { s = menu.canRestock() ? "Épuisé, il en refera bientôt" : "Épuisé"; c = 0xFFFF7A6E; }
        else {
            ItemStack need = have(o.getItemCostA()) < o.getCostA().getCount() ? o.getCostA() : o.getCostB();
            int miss = need.getCount() - have(need == o.getCostA() ? o.getItemCostA() : o.getItemCostB().orElse(o.getItemCostA()));
            s = need.isEmpty() || miss <= 0 ? "Déposez le paiement" : "Il manque " + miss + " × " + need.getHoverName().getString(); c = miss > 0 ? 0xFFE08585 : c;
        }
        ChipUi.small(g, ChipUi.trimSmall(s, w), tx, y + 65, c);
        for (int i = 0; i < 2; i++) {
            Slot sl = menu.getSlot(i); Hud.cell(g, x + sl.x - 1, y + sl.y - 1, 18, false);
            ItemStack ghost = o == null || o.isOutOfStock() || sl.hasItem() ? ItemStack.EMPTY : i == 0 ? o.getCostA() : o.getCostB();
            if (!ghost.isEmpty()) {
                g.renderFakeItem(ghost, x + sl.x, y + sl.y);
                g.pose().pushPose(); g.pose().translate(0, 0, 200); g.fill(x + sl.x, y + sl.y, x + sl.x + 16, y + sl.y + 16, 0xA8081218); g.pose().popPose();
            }
        }
        float cy = y + 90, p = x + TX + 25.5f, q = x + TX + 58, r = x + TX + 88;
        Gfx.line(g, p - 3, cy, p + 3, cy, px * 1.3f, 0xA05FD6E6, 0xA05FD6E6); Gfx.line(g, p, cy - 3, p, cy + 3, px * 1.3f, 0xA05FD6E6, 0xA05FD6E6);
        boolean go = menu.getSlot(2).hasItem(); int ac = go ? 0xFFFFFFFF : Hud.CY;
        Gfx.line(g, q, cy, r, cy, px * 1.6f, 0x205FD6E6, ac); Gfx.line(g, r - 4, cy - 4, r + 0.4f, cy, px * 1.6f, ac, ac); Gfx.line(g, r - 4, cy + 4, r + 0.4f, cy, px * 1.6f, ac, ac);
        if (go) { float t = System.currentTimeMillis() % 900 / 900f; Gfx.roundRect(g, q + (r - q - 6) * t, cy - 1.5f, 5, 3, 1.5f, Gfx.a(0xFFFFFFFF, 1 - t * 0.7f), Gfx.a(Hud.CY, 1 - t * 0.7f)); }
        if (o != null && o.isOutOfStock()) { Gfx.line(g, q + 11, cy - 5, q + 19, cy + 5, px * 2, 0xFFFF7A6E, 0xFFFF7A6E); Gfx.line(g, q + 19, cy - 5, q + 11, cy + 5, px * 2, 0xFFFF7A6E, 0xFFFF7A6E); }
        Slot res = menu.getSlot(2);
        Hud.cell(g, x + res.x - 4, y + res.y - 4, 24, true);
        if (o != null && !res.hasItem()) {
            g.renderFakeItem(o.getResult(), x + res.x, y + res.y);
            g.pose().pushPose(); g.pose().translate(0, 0, 200); g.fill(x + res.x, y + res.y, x + res.x + 16, y + res.y + 16, 0xA8081218); g.pose().popPose();
        }
    }

    /** Cinq niveaux en segments inclinés ; le bout clair montre ce que l'échange en cours va rapporter. */
    private void ranks(GuiGraphics g, int x, int y, int w, int lv) {
        float gap = 2.5f, sk = 3, seg = (w - sk - 4 * gap) / 5, px = ChipUi.hair();
        int xp = menu.getTraderXp(), lo = VillagerData.getMinXpPerLevel(lv); boolean up = VillagerData.canLevelUp(lv);
        float span = up ? Math.max(1, VillagerData.getMaxXpPerLevel(lv) - lo) : 1, now = up ? Mth.clamp((xp - lo) / span, 0, 1) : 1, then = up ? Mth.clamp((xp + menu.getFutureTraderXp() - lo) / span, 0, 1) : 1;
        for (int i = 0; i < 5; i++) {
            float sx = x + i * (seg + gap); boolean done = i + 1 < lv || lv == 5, cur = i + 1 == lv && !done;
            Gfx.para(g, sx, y, seg, 6, sk, 0x60101B22, 0x60101B22);
            if (done) Gfx.para(g, sx, y, seg, 6, sk, 0xFF4FBFCE, 0xFF23707D);
            if (cur && then > now) Gfx.para(g, sx, y, seg * then, 6, sk, 0xA0E9FEFF, 0x80B8F6FF);
            if (cur && now > 0) Gfx.para(g, sx, y, seg * now, 6, sk, 0xFF4FBFCE, 0xFF23707D);
            Gfx.paraStroke(g, sx, y, seg, 6, sk, px, done || cur ? 0x908FEAF5 : 0x40B6CCD6);
        }
    }
}
