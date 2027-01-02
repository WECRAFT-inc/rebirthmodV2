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
            if (app.equals("jump")) fr.wecraft.rebirth.client.ClientJump.on(o); else if (app.equals("atlas")) fr.wecraft.rebirth.client.atlas.ClientAtlas.on(o); else if (app.equals("lumiere")) fr.wecraft.rebirth.client.Lueurs.on(o); else if (app.equals("relay")) RelayScreen.on(o); else if (app.equals("toast")) toast(ChipData.str(o, "x", ""), ChipData.bool(o, "ok")); else apps.put(app, o);
        } catch (Exception ignored) { }
    }

    static void toast(String s, boolean ok) { toast = s; toastOk = ok; toastAt = System.currentTimeMillis(); }
    /** Photo de profil d'une personne, d'après le nom affiché (vide : initiales). */
    static String face(String n) {
        String f = ChipData.str(ChipData.obj(data, "faces"), n, "");
        return f.isEmpty() ? ChipData.str(ChipData.obj(app("feed"), "faces"), n, "") : f;
    }
    static JsonObject app(String k) { return apps.getOrDefault(k, new JsonObject()); }
    static void sendDnd() { JsonObject a = new JsonObject(); a.addProperty("op", "dnd"); a.addProperty("on", ChipPrefs.dnd); send(a); }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> { e.register(OVERLAY_KEY); e.register(MENU_KEY); });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(RebirthMod.id("chip"), new ChipHud()));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(fr.wecraft.rebirth.client.ClientJump.LAYER, fr.wecraft.rebirth.client.ClientJump::hud));
        modBus.addListener((RegisterColorHandlersEvent.Block e) -> e.register((state, level, pos, tint) ->
                tint == 0 && state.hasProperty(ShipLightBlock.AMBIANCE) ? state.getValue(ShipLightBlock.AMBIANCE).color : -1, net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream().filter(b -> b.defaultBlockState().hasProperty(ShipLightBlock.AMBIANCE)).toArray(net.minecraft.world.level.block.Block[]::new)));
        modBus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((stack, tint) -> tint == 0 ? 0xFFF2F6FF : -1, fr.wecraft.rebirth.registry.ModItems.SHIP_LIGHT.get(), fr.wecraft.rebirth.registry.ModBlocks.PAROI_BORD_ECLAIREE.get(), fr.wecraft.rebirth.deco.Deco.BLOCS.get("plafond_bord_lumineux").get()));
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
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> { data = new JsonObject(); apps.clear(); fr.wecraft.rebirth.client.Lueurs.clear(); dndSent = false; fr.wecraft.rebirth.client.ClientJump.clear(); ChipMusic.stop(); ChipPhotos.stop(false); path = new float[0]; gpsTarget = ""; gpsStatus = ""; Ship3D.load("{}"); });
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
    public static boolean puce() { return ChipData.bool(data, "chip"); }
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

    /** Pour le HUD : {phase courte, heure de session, couleur, avancement de la séance (0 à 1), clé de la phase}. */
    public static Object[] hudPhase() {
        ChipData.Phase ph = ChipData.phase(ChipData.obj(data, "sched"), System.currentTimeMillis());
        int m = (int) Math.floor(ph.minute());
        String n = ph.name();
        String shortName = n.startsWith("Quart de jour") ? "JOUR" : n.startsWith("Quart de nuit") ? "NUIT" : n.startsWith("Hors") ? "HORS JEU" : n.toUpperCase(java.util.Locale.ROOT);
        return new Object[]{shortName, String.format("%02d:%02d", m / 60, m % 60), 0xFF000000 | ph.color(), ChipData.avancement(ChipData.obj(data, "sched"), ph.minute()), ph.key()};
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
        float[] path = ahead(mc.player.getPosition(e.getPartialTick().getGameTimeDeltaPartialTick(false)));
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

    private static float[] cutFor;
    private static float passed;   // longueur déjà parcourue le long de la bande : elle ne revient pas en arrière

    /** Ce qu'il reste à parcourir : la bande part toujours des pieds du joueur et s'efface derrière lui. */
    private static float[] ahead(Vec3 me) {
        float[] p = path;
        int n = p.length / 3;
        if (cutFor != p) { cutFor = p; passed = 0; }
        double best = Double.MAX_VALUE;
        int seg = 0; float at = 0, acc = 0, along = 0;
        for (int i = 0; i + 1 < n; i++) {
            double dx = p[i * 3 + 3] - p[i * 3], dy = p[i * 3 + 4] - p[i * 3 + 1], dz = p[i * 3 + 5] - p[i * 3 + 2], l2 = dx * dx + dy * dy + dz * dz;
            float len = (float) Math.sqrt(l2);
            if (l2 > 1e-6 && acc + len >= passed - 2) {
                double k = Math.max(0, Math.min(1, ((me.x - p[i * 3]) * dx + (me.y - p[i * 3 + 1]) * dy + (me.z - p[i * 3 + 2]) * dz) / l2));
                double ex = p[i * 3] + dx * k - me.x, ey = (p[i * 3 + 1] + dy * k - me.y) * 1.5, ez = p[i * 3 + 2] + dz * k - me.z, d = ex * ex + ey * ey + ez * ez;
                if (d < best - 1e-4) { best = d; seg = i; at = (float) k; along = acc + (float) k * len; }
            }
            acc += len;
        }
        if (best > 64) return p;   // loin de la bande : elle reste entière, le serveur en envoie une autre
        passed = Math.max(passed, along);
        float qx = p[seg * 3] + (p[seg * 3 + 3] - p[seg * 3]) * at, qy = p[seg * 3 + 1] + (p[seg * 3 + 4] - p[seg * 3 + 1]) * at, qz = p[seg * 3 + 2] + (p[seg * 3 + 5] - p[seg * 3 + 2]) * at;
        // raccord : du joueur vers un point un peu plus loin sur la bande, au ras du sol
        float[] out = new float[(n - seg + 1) * 3];
        double hx = me.x - qx, hz = me.z - qz;
        boolean aside = hx * hx + hz * hz > 0.04;
        int o = 0;
        if (aside) { out[o++] = (float) me.x; out[o++] = qy; out[o++] = (float) me.z; }
        float lx = p[seg * 3 + 3] - qx, ly = p[seg * 3 + 4] - qy, lz = p[seg * 3 + 5] - qz, ll = (float) Math.sqrt(lx * lx + ly * ly + lz * lz), join = aside ? Math.min(1, 1.2f / Math.max(0.01f, ll)) : 0;
        out[o++] = qx + lx * join; out[o++] = qy + ly * join; out[o++] = qz + lz * join;
        for (int i = seg + 1; i < n; i++) { out[o++] = p[i * 3]; out[o++] = p[i * 3 + 1]; out[o++] = p[i * 3 + 2]; }
        return java.util.Arrays.copyOf(out, o);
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
