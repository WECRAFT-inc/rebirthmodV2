package fr.wecraft.rebirth.client.wiki;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * Manuel de bord : sommaire à gauche (avec recherche), page à droite avec l'objet, sa recette d'atelier et le texte.
 * Molette pour défiler ; clic sur une page du sommaire pour l'ouvrir.
 */
public class WikiScreen extends Screen {
    private static final int LIST_W = 140, ROW_H = 11, PAD = 8;
    private static final int BORDER = 0x705FD6E6, ACCENT = 0xFF5FD6E6;
    private static String lastId;

    private final List<WikiData.Entry> all;
    private final List<Object> rows = new ArrayList<>(); // String = catégorie, Entry = page
    private WikiData.Entry current;
    private EditBox search;
    private double listScroll, pageScroll;
    private int pageHeight;
    private ItemStack hovered = ItemStack.EMPTY;

    public WikiScreen(@Nullable String id) {
        super(Component.translatable("wiki.rebirth.title"));
        this.all = WikiData.entries();
        WikiData.Entry e = id == null ? null : WikiData.byId(id);
        if (e == null && lastId != null) e = WikiData.byId(lastId);
        if (e == null && !all.isEmpty()) e = all.get(0);
        this.current = e;
    }

    /** Recherche à préremplir à la prochaine ouverture (menu N → Manuel). */
    public static String pendingQuery;

    public static void open(@Nullable String id) {
        Minecraft.getInstance().setScreen(new WikiScreen(id));
    }

    public WikiData.Entry current() {
        return current;
    }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        search = new EditBox(font, PAD + 5, PAD + 16, LIST_W - 14, 10, Component.translatable("wiki.rebirth.search"));
        search.setHint(Component.translatable("wiki.rebirth.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setBordered(false); search.setTextColor(0xFFEAF4F7);
        search.setResponder(s -> rebuildRows());
        if (pendingQuery != null) { search.setValue(pendingQuery); pendingQuery = null; }
        addRenderableWidget(search);
        rebuildRows();
    }

    private void rebuildRows() {
        rows.clear();
        String q = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        String cat = null;
        for (WikiData.Entry e : all) {
            if (!q.isEmpty() && !matches(e, q)) continue;
            if (!e.category().equals(cat)) {
                cat = e.category();
                rows.add(cat);
            }
            rows.add(e);
        }
        listScroll = 0;
    }

    public static boolean matches(WikiData.Entry e, String q) {
        if (e.title().toLowerCase(Locale.ROOT).contains(q)) return true;
        for (String l : e.text()) if (l.toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }

    private int listTop() {
        return PAD + 32;
    }

    private int pageLeft() {
        return PAD + LIST_W + PAD;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fillGradient(0, 0, width, height, 0x90060B10, 0xB0040709);
        hovered = ItemStack.EMPTY;
        // Titre
        fr.wecraft.rebirth.client.ui.Hud.title(g, minecraft.font, title.getString().split(" [—–-] ")[0].toUpperCase(Locale.ROOT), PAD, PAD, ACCENT);
        fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, PAD - 2, PAD + 12, LIST_W + 2, 15, 4, 0x90060B0F, 0x90060B0F);
        fr.wecraft.rebirth.client.ui.Gfx.roundStroke(g, PAD - 2, PAD + 12, LIST_W + 2, 15, 4, Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f), search.isFocused() ? ACCENT : BORDER);
        // Sommaire
        int lx0 = PAD - 2, ly0 = listTop() - 2, lx1 = PAD + LIST_W, ly1 = height - PAD;
        plate(g, lx0, ly0, lx1 - lx0, ly1 - ly0);
        g.flush();
        g.enableScissor(lx0 + 1, ly0 + 1, lx1 - 1, ly1 - 1);
        int y = listTop() - (int) listScroll;
        for (Object row : rows) {
            if (row instanceof String cat) {
                g.drawString(font, cat.toUpperCase(Locale.ROOT), PAD, y + 2, 0xFFE0B050, false);
            } else if (row instanceof WikiData.Entry e) {
                boolean sel = e == current;
                boolean over = mx >= lx0 && mx < lx1 && my >= y && my < y + ROW_H && my >= ly0 && my < ly1;
                if (sel || over) fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, lx0 + 2, y, lx1 - lx0 - 4, ROW_H, 3, sel ? 0x805FD6E6 : 0x30BFE4EC, sel ? 0x505FD6E6 : 0x20BFE4EC);
                String t = font.width(e.title()) <= LIST_W - 14 ? e.title() : font.plainSubstrByWidth(e.title(), LIST_W - 20).trim() + "…";
                g.drawString(font, t, PAD + 6, y + 2, sel ? 0xFFFFFFFF : 0xFFC8D0D8, false);
            }
            y += ROW_H;
        }
        g.flush();
        g.disableScissor();

        // Page
        int px0 = pageLeft() - 2, py0 = PAD - 2, px1 = width - PAD, py1 = height - PAD;
        plate(g, px0, py0, px1 - px0, py1 - py0);
        if (current != null) {
            g.flush();
            g.enableScissor(px0 + 1, py0 + 1, px1 - 1, py1 - 1);
            pageHeight = renderPage(g, pageLeft() + 4, PAD + 4 - (int) pageScroll, px1 - pageLeft() - 12, mx, my, py0, py1);
            g.flush();
            g.disableScissor();
        } else {
            g.drawString(font, Component.translatable("wiki.rebirth.empty"), pageLeft() + 4, PAD + 4, 0xFFFF6060, false);
        }
        super.render(g, mx, my, partial);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        // Fond dessiné dans render()
    }

    private static void plate(GuiGraphics g, int x, int y, int w, int h) {
        fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x, y, w, h, 6, 0x900D1820, 0xA8070D12);
        fr.wecraft.rebirth.client.ui.Gfx.roundStroke(g, x, y, w, h, 6, Math.max(1f, fr.wecraft.rebirth.client.ui.Gfx.scale() * 0.4f), BORDER);
    }

    /** Dessine la page ; renvoie sa hauteur totale. */
    private int renderPage(GuiGraphics g, int x, int y0, int w, int mx, int my, int clipTop, int clipBottom) {
        int y = y0;
        ItemStack icon = icon(current);
        if (!icon.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(2, 2, 1);
            g.renderItem(icon, 0, 0);
            g.pose().popPose();
        }
        int tx = icon.isEmpty() ? x : x + 40;
        g.pose().pushPose();
        g.pose().translate(tx, y + 4, 0);
        float scale = Math.min(1.5f, (w - (tx - x)) / (float) Math.max(1, font.width(current.title())));
        g.pose().scale(scale, scale, 1);
        g.drawString(font, current.title(), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        g.drawString(font, current.category(), tx, y + 22, 0xFFE0B050, false);
        y += 38;

        // Recette d'atelier de l'objet illustré
        if (!icon.isEmpty()) {
            CraftingRecipe recipe = recipeFor(icon.getItem());
            if (recipe != null) {
                y = renderRecipe(g, recipe, x, y, mx, my, clipTop, clipBottom) + 6;
            }
        }

        // Texte
        int stepNo = 0;
        boolean releves = false; for (String q : current.text()) releves |= q.startsWith("? ") && analyse(q);
        for (String raw : current.text()) {
            // « ? monde ligne » : ne se lit qu'une fois ce monde analysé ; « ?? texte » : tant qu'aucun ne l'est
            if (raw.startsWith("?? ")) { if (releves) continue; raw = "- " + raw.substring(3); }
            else if (raw.startsWith("? ")) { if (!analyse(raw)) continue; raw = raw.substring(raw.indexOf(' ', 2) + 1); }
            if (raw.isEmpty()) {
                y += 5;
                continue;
            }
            // « = » : encadré « En bref », à lire en premier
            if (raw.startsWith("= ")) {
                List<FormattedCharSequence> lines = font.split(FormattedText.of(raw.substring(2)), w - 16);
                int h = 16 + lines.size() * 10;
                fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x, y, w, h, 5, 0x485FD6E6, 0x285FD6E6);
                fr.wecraft.rebirth.client.ui.Hud.title(g, minecraft.font, "EN BREF", x + 8, y + 4, ACCENT);
                int ly = y + 14;
                for (FormattedCharSequence line : lines) { g.drawString(font, line, x + 8, ly, 0xFFFFFFFF, false); ly += 10; }
                y += h + 6;
                continue;
            }
            // « @ objet[+objet] | texte » : étape illustrée, numérotée, avec l'objet en grand
            if (raw.startsWith("@ ") && raw.contains("|")) {
                stepNo++;
                String[] parts = raw.substring(2).split("\\|", 2);
                List<ItemStack> stacks = new ArrayList<>();
                for (String id : parts[0].trim().split("\\+")) {
                    ResourceLocation rl = ResourceLocation.tryParse(id.trim());
                    if (rl != null && BuiltInRegistries.ITEM.containsKey(rl)) stacks.add(new ItemStack(BuiltInRegistries.ITEM.get(rl)));
                }
                int iw = Math.max(1, stacks.size()) * 34;
                List<FormattedCharSequence> lines = font.split(FormattedText.of(parts[1].trim()), w - iw - 22);
                int h = Math.max(38, 8 + lines.size() * 10);
                fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x, y, w, h, 5, 0x28BFE4EC, 0x16BFE4EC);
                fr.wecraft.rebirth.client.ui.Gfx.roundRect(g, x + 1.5f, y + h / 2f - 6, 12, 12, 6, 0xA05FD6E6, 0x705FD6E6);
                g.drawCenteredString(font, String.valueOf(stepNo), x + 7, y + h / 2 - 4, 0xFFFFFFFF);
                int ix = x + 18;
                for (ItemStack st : stacks) {
                    g.pose().pushPose();
                    g.pose().translate(ix, y + (h - 32) / 2f, 0);
                    g.pose().scale(2, 2, 1);
                    g.renderItem(st, 0, 0);
                    g.pose().popPose();
                    if (over(mx, my, ix, y + (h - 32) / 2, 32, clipTop, clipBottom)) g.renderTooltip(font, st, mx, my);
                    ix += 34;
                }
                int ly = y + (h - lines.size() * 10) / 2 + 1;
                for (FormattedCharSequence line : lines) { g.drawString(font, line, x + 18 + iw + 4, ly, 0xFFE8F0D0, false); ly += 10; }
                y += h + 4;
                continue;
            }
            int color = 0xFFD8DEE4, indent = 0;
            String text = raw;
            String prefix = "";
            if (raw.startsWith("# ")) {
                y += 4;
                text = raw.substring(2);
                color = ACCENT;
            } else if (raw.startsWith("- ")) {
                text = raw.substring(2);
                prefix = "• ";
                indent = 6;
            } else if (raw.startsWith("> ")) {
                text = raw.substring(2);
                color = 0xFF9AA4AE;
                indent = 4;
            } else if (raw.startsWith("! ")) {
                text = raw.substring(2);
                color = 0xFFFFA040;
                prefix = "⚠ ";
            } else if (raw.matches("^\\d+\\. .*")) {
                indent = 4;
                color = 0xFFE8F0D0;
            }
            Style style = raw.startsWith("# ") ? Style.EMPTY.withBold(true) : Style.EMPTY;
            List<FormattedCharSequence> lines = font.split(FormattedText.of(prefix + text, style), w - indent);
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, x + indent, y, color, false);
                y += 10;
            }
            if (raw.startsWith("# ")) y += 2;
        }
        return y - y0 + 10;
    }

    private int renderRecipe(GuiGraphics g, CraftingRecipe recipe, int x, int y, int mx, int my, int clipTop, int clipBottom) {
        g.drawString(font, Component.translatable("wiki.rebirth.recipe"), x, y, 0xFF9AA4AE, false);
        y += 11;
        int cols = 3, rw = 3;
        NonNullList<Ingredient> ing = recipe.getIngredients();
        if (recipe instanceof ShapedRecipe shaped) rw = shaped.getWidth();
        long t = System.currentTimeMillis() / 1000;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < cols; c++) {
                int sx = x + c * 18, sy = y + r * 18;
                fr.wecraft.rebirth.client.ui.Hud.cell(g, sx, sy, 17, false);
                int idx = r * rw + c;
                if (c >= rw || idx >= ing.size()) continue;
                ItemStack[] options = ing.get(idx).getItems();
                if (options.length == 0) continue;
                ItemStack st = options[(int) (t % options.length)];
                g.renderItem(st, sx + 1, sy + 1);
                if (over(mx, my, sx, sy, 17, clipTop, clipBottom)) hovered = st;
            }
        }
        int ax = x + 3 * 18 + 6;
        g.drawString(font, "→", ax, y + 22, 0xFFFFFFFF, false);
        ItemStack out = recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
        int ox = ax + 14, oy = y + 18;
        fr.wecraft.rebirth.client.ui.Hud.cell(g, ox - 2, oy - 2, 21, true);
        g.renderItem(out, ox + 1, oy + 1);
        g.renderItemDecorations(font, out, ox + 1, oy + 1);
        if (over(mx, my, ox, oy, 18, clipTop, clipBottom)) hovered = out;
        return y + 3 * 18;
    }

    private static boolean over(int mx, int my, int x, int y, int s, int clipTop, int clipBottom) {
        return mx >= x && mx < x + s && my >= y && my < y + s && my > clipTop && my < clipBottom;
    }

    private static ItemStack icon(WikiData.Entry e) {
        if (e.item() == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(e.item());
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Nullable
    private static CraftingRecipe recipeFor(Item item) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (RecipeHolder<?> h : mc.level.getRecipeManager().getRecipes()) {
            if (h.value() instanceof CraftingRecipe cr && h.id().getNamespace().equals(RebirthMod.MODID)
                    && cr.getResultItem(mc.level.registryAccess()).is(item)) {
                return cr;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= PAD - 2 && mx < PAD + LIST_W && my >= listTop() - 2 && my < height - PAD) {
            int i = (int) ((my - listTop() + listScroll) / ROW_H);
            if (i >= 0 && i < rows.size() && rows.get(i) instanceof WikiData.Entry e) {
                select(e);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    public void select(WikiData.Entry e) {
        current = e;
        lastId = e.id();
        pageScroll = 0;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < PAD + LIST_W) {
            int max = Math.max(0, rows.size() * ROW_H - (height - PAD - listTop()));
            listScroll = Mth.clamp(listScroll - sy * ROW_H * 3, 0, max);
        } else {
            int max = Math.max(0, pageHeight - (height - 2 * PAD));
            pageScroll = Mth.clamp(pageScroll - sy * 30, 0, max);
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (current != null) lastId = current.id();
        super.onClose();
    }

    /** Ouvre la page du bloc du mod visé, sinon la dernière page lue. */
    public static void openContextual() {
        Minecraft mc = Minecraft.getInstance();
        String id = null;
        if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && mc.level != null
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(hit.getBlockPos()).getBlock());
            WikiData.Entry e = WikiData.byItem(key);
            if (e != null) id = e.id();
        }
        open(id);
    }

    /** Vrai si le monde de cette ligne a été analysé ; les organisateurs lisent tout. */
    private static boolean analyse(String l) { var p = net.minecraft.client.Minecraft.getInstance().player; return p != null && p.hasPermissions(2) || fr.wecraft.rebirth.client.monde.MondeClient.ANALYSES.contains(l.substring(2, l.indexOf(' ', 2))); }
}
