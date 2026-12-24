package fr.wecraft.rebirth.client.identity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.wecraft.rebirth.identity.IdPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Côté client : noms vus au-dessus des têtes, ouverture des écrans d'identité. */
public final class ClientIdentity {
    private ClientIdentity() {}

    private static final Map<UUID, String> NAMES = new HashMap<>();

    public static String nameOf(java.util.UUID id) { return NAMES.get(id); }

    public static void onNames(String json) {
        NAMES.clear();
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            for (var e : o.entrySet()) NAMES.put(UUID.fromString(e.getKey()), e.getValue().getAsString());
        } catch (Exception ignored) {}
    }

    /** Au-dessus des têtes : le nom que ce joueur connaît, sinon « Inconnu ». */
    public static void onNameTag(RenderNameTagEvent e) {
        if (!(e.getEntity() instanceof Player p) || p == Minecraft.getInstance().player) return;
        e.setContent(Component.literal(NAMES.getOrDefault(p.getUUID(), "Inconnu")));
    }

    public static void onPanel(String kind, String json) {
        Minecraft mc = Minecraft.getInstance();
        JsonObject o;
        try { o = JsonParser.parseString(json).getAsJsonObject(); } catch (Exception e) { return; }
        switch (kind) {
            case "menu" -> mc.setScreen(new MenuScreen(o));
            case "face" -> mc.setScreen(new FaceScreen(o));
            case "alarms" -> mc.setScreen(new fr.wecraft.rebirth.client.sound.AlarmVolumeScreen(null));
            case "idsheet" -> mc.setScreen(new IdentitySheetScreen(o));
            case "menu-refresh" -> { if (mc.screen instanceof MenuScreen m) m.refresh(o); }
            case "work" -> mc.setScreen(new WorkScreen(o));
            case "work-refresh" -> { if (mc.screen instanceof WorkScreen w) w.refresh(o); }
            case "admin" -> { if (mc.screen instanceof AdminScreen a) a.refresh(o); else mc.setScreen(new AdminScreen(o)); }
            case "stranded" -> mc.setScreen(new StrandedScreen(o));
            case "mod" -> fr.wecraft.rebirth.client.chip.ModerationScreen.on(o, false);
            case "mod-show" -> fr.wecraft.rebirth.client.chip.ModerationScreen.on(o, true);
            case "mod-export" -> fr.wecraft.rebirth.client.chip.ModerationScreen.onExport(o);
            default -> {}
        }
    }

    public static void send(JsonObject action) {
        PacketDistributor.sendToServer(new IdPayloads.Action(action.toString()));
    }

    public static JsonObject act(String a) {
        JsonObject o = new JsonObject();
        o.addProperty("a", a);
        return o;
    }
}
