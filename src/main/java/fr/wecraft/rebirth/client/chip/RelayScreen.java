package fr.wecraft.rebirth.client.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.client.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import static fr.wecraft.rebirth.client.chip.ChipUi.*;

/** Borne d'un point relais : les colis prêts à retirer ici, puis ceux qui sont en route ou attendent ailleurs. */
public class RelayScreen extends GlassScreen {
    private JsonObject data;

    public RelayScreen(JsonObject d) { super("Point relais"); data = d; }

    public static void on(JsonObject d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof RelayScreen r) r.data = d; else mc.setScreen(new RelayScreen(d));
    }

    @Override protected void init() { size(380, 262); }
    @Override protected boolean closes(int key, int scan) { return minecraft.options.keyInventory.matches(key, scan); }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }

    private void take(String id) { JsonObject a = act("parcel.take"); a.addProperty("id", id); a.addProperty("pos", data.get("pos").getAsLong()); ClientChip.send(a); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        beginFrame(g, mouseX, mouseY, pt);
        boolean locker = ChipData.bool(data, "locker");
        int c1 = locker ? 0xFFF2851D : 0xFFD6296A, c2 = locker ? 0xFFB85A0C : 0xFF8E1244;
        // bandeau aux couleurs de l'enseigne
        Gfx.roundRect(g, px + 6, py + 6, pw - 12, 34, 6, al(c1, 0xD8), al(c2, 0xD8));
        icon(g, Icon.PARCEL, px + 15, py + 13, 20, 0xFFFFFFFF);
        bold(g, str(data, "name"), px + 43, py + 12, 1.45f, 0xFFFFFFFF);
        small(g, "Retrait des colis commandés sur le Store", px + 43, py + 28, 0xE0FFFFFF);
        int x = px + 14, y = py + 48, w = pw - 28, h = ph - 60;
        JsonArray l = ChipData.arr(data, "list");
        int ready = 0;
        for (JsonElement e : l) if (ChipData.bool(e.getAsJsonObject(), "here") && ChipData.bool(e.getAsJsonObject(), "ready")) ready++;
        if (l.isEmpty()) { empty(g, x, y, w, h, Icon.PARCEL, "Aucun colis à votre nom. Commandez depuis l'appli Store de votre puce, un drone le dépose ici."); endFrame(g, mouseX, mouseY, pt); return; }
        caps(g, ready == 0 ? "Rien à retirer ici" : ready + " colis à retirer ici", x, y + 3, ready > 0 ? GREEN : MUTED);
        if (ready > 1) btn(g, x + w - 90, y - 1, 90, "Tout retirer", GREEN, () -> take(""));
        float yy = beginList(g, "p", x, y + 18, w, h - 18), y0 = yy;
        for (int pass = 0; pass < 2; pass++) for (JsonElement e : l) {
            JsonObject o = e.getAsJsonObject();
            boolean here = ChipData.bool(o, "here") && ChipData.bool(o, "ready");
            if (here != (pass == 0)) continue;
            int Y = Math.round(yy);
            row(g, x, Y, w, 28, here ? GREEN : 0, false);
            ItemStack st = ChipScreen.stack(o);
            ChipScreen.slot(g, st, x + 7, Y + 3);
            text(g, trim(ChipScreen.label(o, st), w - 140), x + 36, Y + 5, here ? TXT : MUTED);
            long left = Math.max(0, (o.get("eta").getAsLong() - System.currentTimeMillis()) / 1000);
            String s = here ? str(o, "from") : ChipData.bool(o, "ready") ? "Vous attend : " + str(o, "pt") : "En route vers " + str(o, "pt") + (left > 0 ? " · " + left + " s" : "");
            small(g, trimSmall(s, w - 130), x + 36, Y + 17, here ? MUTED : FAINT);
            String id = str(o, "id");
            if (here) btn(g, x + w - 76, Y + 7, 70, "Retirer", GREEN, () -> take(id));
            else icon(g, ChipData.bool(o, "ready") ? Icon.PIN : Icon.DRONE, x + w - 24, Y + 7, 14, FAINT);
            yy += 31;
        }
        endList(g, yy - y0);
        endFrame(g, mouseX, mouseY, pt);
    }
}
