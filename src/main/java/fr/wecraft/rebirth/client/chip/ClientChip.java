package fr.wecraft.rebirth.client.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.chip.ChipPayloads;
import fr.wecraft.rebirth.chip.ShipLightBlock;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Interface de puce, côté client : état reçu du serveur, touche d'affichage (surimpression) et touche de commande
 * (écran interactif), bande lumineuse du GPS au sol (visible seulement par son utilisateur, surimpression active).
 */
public final class ClientChip {
    private ClientChip() {}

    public static final KeyMapping OVERLAY_KEY = new KeyMapping("key.rebirth.chip", org.lwjgl.glfw.GLFW.GLFW_KEY_P, "key.categories.rebirth");
    public static final KeyMapping MENU_KEY = new KeyMapping("key.rebirth.chip_menu", org.lwjgl.glfw.GLFW.GLFW_KEY_O, "key.categories.rebirth");

    static JsonObject data = new JsonObject();
    static int version;
    private static boolean dndSent;
    static boolean overlay;
    static float[] path = new float[0];
    static String gpsTarget = "", gpsStatus = "";
    /** Données des applis (dernier envoi du serveur) et message bref à l'écran. */
    static final java.util.Map<String, JsonObject> apps = new java.util.HashMap<>();
    static String toast = ""; static boolean toastOk; static long toastAt;

    public static void onApp(String app, String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (app.equals("jump")) fr.wecraft.rebirth.client.ClientJump.on(o); else if (app.equals("relay")) RelayScreen.on(o); else if (app.equals("toast")) toast(ChipData.str(o, "x", ""), ChipData.bool(o, "ok")); else apps.put(app, o);
        } catch (Exception ignored) { }
    }

    static void toast(String s, boolean ok) { toast = s; toastOk = ok; toastAt = System.currentTimeMillis(); }
    static JsonObject app(String k) { return apps.getOrDefault(k, new JsonObject()); }
    static void sendDnd() { JsonObject a = new JsonObject(); a.addProperty("op", "dnd"); a.addProperty("on", ChipPrefs.dnd); send(a); }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> { e.register(OVERLAY_KEY); e.register(MENU_KEY); });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(RebirthMod.id("chip"), new ChipHud()));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(fr.wecraft.rebirth.client.ClientJump.LAYER, fr.wecraft.rebirth.client.ClientJump::hud));
        modBus.addListener((RegisterColorHandlersEvent.Block e) -> e.register((state, level, pos, tint) ->
                tint == 0 && state.hasProperty(ShipLightBlock.AMBIANCE) ? state.getValue(ShipLightBlock.AMBIANCE).color : -1, fr.wecraft.rebirth.registry.ModBlocks.SHIP_LIGHT.get()));
        modBus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((stack, tint) -> tint == 0 ? 0xFFF2F6FF : -1, fr.wecraft.rebirth.registry.ModItems.SHIP_LIGHT.get()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance();
            ChipPrefs.load();
            ChipMusic.tick();
            if (ChipPhotos.shooting && (mc.player == null || mc.screen != null)) ChipPhotos.stop(false);
            while (OVERLAY_KEY.consumeClick()) if (mc.screen == null) overlay = !overlay;
            while (MENU_KEY.consumeClick()) if (ChipPhotos.shooting) ChipPhotos.stop(true); else if (mc.screen == null && mc.player != null) { overlay = true; mc.setScreen(new ChipScreen()); }
            if (!(mc.screen instanceof ChipScreen) && mc.player != null) ChipCams.tick(false);
        });
        ChipPhotos.init();
        NeoForge.EVENT_BUS.addListener(ClientChip::onRender);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> { data = new JsonObject(); apps.clear(); dndSent = false; fr.wecraft.rebirth.client.ClientJump.clear(); ChipMusic.stop(); ChipPhotos.stop(false); path = new float[0]; gpsTarget = ""; gpsStatus = ""; Ship3D.load("{}"); });
    }

    public static void onSync(String json) {
        try { data = JsonParser.parseString(json).getAsJsonObject(); version++; if (!dndSent && ChipData.bool(data, "chip")) { dndSent = true; if (ChipPrefs.dnd) sendDnd(); } } catch (Exception ignored) { }
    }

    public static void onModel(String json) { Ship3D.load(json); version++; }

    public static void onPath(ChipPayloads.Path p) {
        path = p.pts(); gpsTarget = p.target(); gpsStatus = p.status(); version++;
    }

    public static void send(JsonObject a) { PacketDistributor.sendToServer(new ChipPayloads.Action(a.toString())); }
    public static void send(String op) { JsonObject a = new JsonObject(); a.addProperty("op", op); send(a); }

    public static boolean overlay() { return overlay; }
    public static void toggleOverlay() { overlay = !overlay; }
    public static boolean gpsActive() { return data.has("gps") || path.length >= 6; }
    static JsonObject me() { return ChipData.obj(data, "me"); }
    static JsonArray arr(String k) { return ChipData.arr(data, k); }

    /* ------------------------------------------------------------ horloge et quarts */
    record Clock(String time, String phase, int color, String shift, String cycle, float frac, boolean onDuty) {}

    static Clock clock() {
        long now = System.currentTimeMillis();
        ChipData.Phase ph = ChipData.phase(ChipData.obj(data, "sched"), now);
        int m = (int) Math.floor(ph.minute());
        String time = String.format("%02d:%02d", m / 60, m % 60);
        JsonObject me = me();
        String team = ChipData.str(me, "team", "aucune"), only = ChipData.str(me, "only", "");
        if (!only.isEmpty()) team = only;
        String shift, cycle = "";
        float frac = 0; boolean duty = false;
        int[] q = "jour".equals(team) ? ph.day() : "nuit".equals(team) ? ph.night() : null;
        if (q == null) shift = "Hors quart · vie libre";
        else {
            String name = "jour".equals(team) ? "jour" : "nuit";
            if (ph.minute() >= q[0] && ph.minute() < q[1]) {
                int left = (int) Math.ceil(q[1] - ph.minute());
                shift = "Quart de " + name + " · fin dans " + fmt(left);
                frac = (float) ((ph.minute() - q[0]) / Math.max(1, q[1] - q[0])); duty = true;
                int len = q[1] - q[0], cyc = Math.max(1, ph.cycle()), n = Math.max(1, (int) Math.ceil(len / (double) cyc));
                int k = Math.min(n, (int) ((ph.minute() - q[0]) / cyc) + 1);
                cycle = "Cycle " + k + "/" + n + " · " + fmt((int) Math.ceil(q[0] + k * cyc - ph.minute())) + " restantes";
            } else if (ph.minute() < q[0]) shift = "Quart de " + name + " dans " + fmt((int) Math.ceil(q[0] - ph.minute()));
            else shift = "Quart de " + name + " terminé";
        }
        return new Clock(time, ph.name() + (ph.forced() ? " (imposé)" : ""), 0xFF000000 | ph.color(), shift, cycle, frac, duty);
    }

    /** Pour le HUD : {phase courte, heure de session, couleur}. */
    public static Object[] hudPhase() {
        ChipData.Phase ph = ChipData.phase(ChipData.obj(data, "sched"), System.currentTimeMillis());
        int m = (int) Math.floor(ph.minute());
        String n = ph.name();
        String shortName = n.startsWith("Quart de jour") ? "JOUR" : n.startsWith("Quart de nuit") ? "NUIT" : n.startsWith("Hors") ? "HORS JEU" : n.toUpperCase(java.util.Locale.ROOT);
        return new Object[]{shortName, String.format("%02d:%02d", m / 60, m % 60), 0xFF000000 | ph.color(), (float) ph.minute(), ph.key()};
    }

    static String fmt(int min) { return min >= 60 ? (min / 60) + " h " + String.format("%02d", min % 60) : min + " min"; }

    /* ------------------------------------------------------------ bande lumineuse au sol */
    static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !overlay || path.length < 6) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        PoseStack.Pose pose = ps.last();
        float t = (mc.player.tickCount + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20f;
        float acc = 0;
        int n = path.length / 3;
        for (int i = 0; i + 1 < n; i++) {
            float ax = path[i * 3], ay = path[i * 3 + 1] + 0.03f, az = path[i * 3 + 2];
            float bx = path[i * 3 + 3], by = path[i * 3 + 4] + 0.03f, bz = path[i * 3 + 5];
            float dx = bx - ax, dy = by - ay, dz = bz - az, len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-3) continue;
            float hl = (float) Math.sqrt(dx * dx + dz * dz);
            float wx, wy = 0, wz;
            if (hl > 0.05f) { wx = -dz / hl; wz = dx / hl; }
            else { Vec3 r = Vec3.directionFromRotation(0, e.getCamera().getYRot() + 90); wx = (float) r.x; wz = (float) r.z; }
            float W = 0.14f;
            // découpe en morceaux de 0,5 bloc pour faire courir une onde lumineuse le long de la bande
            int pieces = Math.max(1, (int) Math.ceil(len / 0.5f));
            for (int k = 0; k < pieces; k++) {
                float u0 = k / (float) pieces, u1 = (k + 1) / (float) pieces;
                float x0 = ax + dx * u0, y0 = ay + dy * u0, z0 = az + dz * u0, x1 = ax + dx * u1, y1 = ay + dy * u1, z1 = az + dz * u1;
                float d0 = acc + len * u0;
                float wave = 0.55f + 0.45f * (float) Math.sin(d0 * 0.9f - t * 6f);
                int a = (int) (90 + 120 * wave);
                int col = (a << 24) | (0x40 << 16) | (0xD8 << 8) | 0xF0;
                quad(vc, pose, x0 - wx * W, y0 - wy * W, z0 - wz * W, x0 + wx * W, y0 + wy * W, z0 + wz * W,
                        x1 + wx * W, y1 + wy * W, z1 + wz * W, x1 - wx * W, y1 - wy * W, z1 - wz * W, col);
                // liseré plus clair au centre
                float w2 = W * 0.35f;
                int core = (Math.min(255, a + 40) << 24) | 0xE8FCFF;
                quad(vc, pose, x0 - wx * w2, y0 + 0.002f, z0 - wz * w2, x0 + wx * w2, y0 + 0.002f, z0 + wz * w2,
                        x1 + wx * w2, y1 + 0.002f, z1 + wz * w2, x1 - wx * w2, y1 + 0.002f, z1 - wz * w2, core);
            }
            acc += len;
        }
        // repère d'arrivée : colonne de lumière
        float ex = path[(n - 1) * 3], ey = path[(n - 1) * 3 + 1], ez = path[(n - 1) * 3 + 2];
        float pulse = 0.6f + 0.4f * (float) Math.sin(t * 4);
        int col = ((int) (120 * pulse) << 24) | 0x62E6F2;
        float r = 0.3f;
        quad(vc, pose, ex - r, ey, ez, ex + r, ey, ez, ex + r, ey + 2.2f, ez, ex - r, ey + 2.2f, ez, col);
        quad(vc, pose, ex, ey, ez - r, ex, ey, ez + r, ex, ey + 2.2f, ez + r, ex, ey + 2.2f, ez - r, col);
        buf.endBatch(RenderType.lightning());
        ps.popPose();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, int argb) {
        vc.addVertex(p, x0, y0, z0).setColor(argb);
        vc.addVertex(p, x1, y1, z1).setColor(argb);
        vc.addVertex(p, x2, y2, z2).setColor(argb);
        vc.addVertex(p, x3, y3, z3).setColor(argb);
        // face arrière (pas d'élimination des faces cachées dans ce rendu)
        vc.addVertex(p, x3, y3, z3).setColor(argb);
        vc.addVertex(p, x2, y2, z2).setColor(argb);
        vc.addVertex(p, x1, y1, z1).setColor(argb);
        vc.addVertex(p, x0, y0, z0).setColor(argb);
    }

    static String name(JsonElement e) { return e != null && e.isJsonPrimitive() ? e.getAsString() : ""; }
}
