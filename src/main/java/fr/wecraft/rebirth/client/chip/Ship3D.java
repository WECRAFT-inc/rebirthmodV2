package fr.wecraft.rebirth.client.chip;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/**
 * Modèle 3D du vaisseau dans l'interface de puce : les mêmes pièces extrudées que la vue 3D de la console
 * (ponts et pièces), avec l'itinéraire du GPS tracé à travers. Projection orthographique, dessin du fond vers l'avant.
 */
public final class Ship3D {
    private Ship3D() {}

    /** Boîte d'une pièce (coordonnées du monde). */
    public record Box(String room, float x0, float y0, float z0, float x1, float y1, float z1, boolean corridor) {}

    static final List<Box> BOXES = new ArrayList<>();
    static final Map<String, String> NAMES = new HashMap<>();
    static JsonArray rooms = new JsonArray();

    public static void load(String json) {
        BOXES.clear(); NAMES.clear();
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            rooms = o.has("rooms") ? o.getAsJsonArray("rooms") : new JsonArray();
            for (JsonElement e : rooms) { JsonObject r = e.getAsJsonObject(); NAMES.put(r.get("id").getAsString(), r.has("n") ? r.get("n").getAsString() : ""); }
            JsonObject m = o.has("model") ? o.getAsJsonObject("model") : new JsonObject();
            Map<String, float[]> decks = new HashMap<>();
            if (m.has("decks")) for (JsonElement e : m.getAsJsonArray("decks")) {
                JsonArray d = e.getAsJsonArray();
                if (d.get(1).isJsonNull() || d.get(2).isJsonNull()) continue;
                decks.put(d.get(0).getAsString(), new float[]{d.get(1).getAsFloat(), d.get(2).getAsFloat()});
            }
            if (m.has("rooms")) for (JsonElement e : m.getAsJsonArray("rooms")) {
                JsonArray r = e.getAsJsonArray();
                float[] dk = decks.get(r.get(1).getAsString());
                if (dk == null) continue;
                boolean cor = r.get(2).getAsInt() == 1;
                for (JsonElement q : r.get(3).getAsJsonArray()) {
                    JsonArray a = q.getAsJsonArray();
                    float ax = a.get(0).getAsFloat(), az = a.get(1).getAsFloat(), bx = a.get(2).getAsFloat(), bz = a.get(3).getAsFloat();
                    BOXES.add(new Box(r.get(0).getAsString(), Math.min(ax, bx), dk[0], Math.min(az, bz), Math.max(ax, bx) + 1, dk[1] + 1, Math.max(az, bz) + 1, cor));
                }
            }
        } catch (Exception ignored) { }
    }

    record P(float sx, float sy, float d) {}

    public static boolean hasModel() { return !BOXES.isEmpty(); }

    static Box boxAt(double x, double y, double z) {
        for (Box b : BOXES) if (x >= b.x0 && x < b.x1 && y >= b.y0 && y < b.y1 + 0.5 && z >= b.z0 && z < b.z1) return b;
        return null;
    }

    /** Vue : yaw/pitch en degrés, zoom (1 = cadrage automatique). */
    public static void render(GuiGraphics g, int x, int y, int w, int h, float yawDeg, float pitchDeg, float zoom,
                              double px, double py, double pz, float playerYaw, float[] path, float time) {
        g.fill(x, y, x + w, y + h, 0x9002080C);
        // cadrage : joueur + itinéraire, plus une marge
        double minX = px - 10, maxX = px + 10, minY = py - 4, maxY = py + 4, minZ = pz - 10, maxZ = pz + 10;
        for (int i = 0; i + 2 < path.length; i += 3) {
            minX = Math.min(minX, path[i] - 6); maxX = Math.max(maxX, path[i] + 6);
            minY = Math.min(minY, path[i + 1] - 3); maxY = Math.max(maxY, path[i + 1] + 3);
            minZ = Math.min(minZ, path[i + 2] - 6); maxZ = Math.max(maxZ, path[i + 2] + 6);
        }
        double cx = (minX + maxX) / 2, cy = (minY + maxY) / 2, cz = (minZ + maxZ) / 2;
        double ext = Math.max(maxX - minX, Math.max(maxZ - minZ, (maxY - minY) * 1.5));
        double scale = Math.min(w, h) / Math.max(12, ext) * 0.95 * zoom;
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        double cyw = Math.cos(yaw), syw = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        int ox = x + w / 2, oy = y + h / 2;
        // projection : on tourne autour de Y (yaw) puis on incline (pitch) ; écran : X à droite, Y vers le bas ; profondeur = Z
        java.util.function.Function<double[], P> proj = v -> {
            double dx = v[0] - cx, dy = v[1] - cy, dz = v[2] - cz;
            // repère du regard : avant = (-sin yaw, cos yaw), droite = (-cos yaw, -sin yaw)
            double rx = -(dx * cyw + dz * syw), rz = -dx * syw + dz * cyw;
            double ry = dy * cp + rz * sp, rd = rz * cp - dy * sp;   // vu de haut et de l'arrière ; rd grand = loin
            return new P((float) (ox + rx * scale), (float) (oy - ry * scale), (float) rd);
        };
        g.enableScissor(x, y, x + w, y + h);
        Matrix4f mat = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        // pièces proches du cadrage, du fond vers l'avant
        double mx = ext * 0.6 + 8;
        List<Object[]> draw = new ArrayList<>();
        Box here = boxAt(px, py, pz);
        java.util.Set<String> onPath = new java.util.HashSet<>();
        for (int i = 0; i + 2 < path.length; i += 3) { Box b = boxAt(path[i], path[i + 1] + 0.5, path[i + 2]); if (b != null) onPath.add(b.room); }
        String dest = null;
        if (path.length >= 3) { Box b = boxAt(path[path.length - 3], path[path.length - 2] + 0.5, path[path.length - 1]); if (b != null) dest = b.room; }
        for (Box b : BOXES) {
            if (b.x1 < cx - mx || b.x0 > cx + mx || b.z1 < cz - mx || b.z0 > cz + mx || b.y1 < cy - mx || b.y0 > cy + mx) continue;
            P c = proj.apply(new double[]{(b.x0 + b.x1) / 2, (b.y0 + b.y1) / 2, (b.z0 + b.z1) / 2});
            draw.add(new Object[]{b, c.d});
        }
        draw.sort((a, b) -> Float.compare((float) b[1], (float) a[1]));
        for (Object[] o : draw) {
            Box b = (Box) o[0];
            boolean isDest = b.room.equals(dest), path_ = onPath.contains(b.room), me = here != null && here.room.equals(b.room);
            int face = isDest ? 0x50F2B33D : me ? 0x405FE3F0 : path_ ? 0x302BA6B4 : b.corridor ? 0x14284A55 : 0x1C2E5A66;
            int edge = isDest ? 0xFFF2B33D : me ? 0xF05FE3F0 : path_ ? 0xC05FE3F0 : 0x603C7C88;
            float x0 = b.x0 + 0.15f, x1 = b.x1 - 0.15f, y0 = b.y0 + 0.1f, y1 = b.y1 - 0.1f, z0 = b.z0 + 0.15f, z1 = b.z1 - 0.15f;
            P[] v = new P[8];
            double[][] cs = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
            for (int i = 0; i < 8; i++) v[i] = proj.apply(cs[i]);
            int[][] faces = {{4, 5, 6, 7}, {0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}};
            for (int[] f : faces) quad(vc, mat, v[f[0]], v[f[1]], v[f[2]], v[f[3]], face);
            int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
            for (int[] e : edges) line(vc, mat, v[e[0]].sx, v[e[0]].sy, v[e[1]].sx, v[e[1]].sy, 0.6f, edge);
        }
        // itinéraire : halo puis trait, avec une onde lumineuse
        float acc = 0;
        for (int i = 0; i + 5 < path.length; i += 3) {
            P a = proj.apply(new double[]{path[i], path[i + 1] + 0.1, path[i + 2]}), b = proj.apply(new double[]{path[i + 3], path[i + 4] + 0.1, path[i + 5]});
            line(vc, mat, a.sx, a.sy, b.sx, b.sy, 3.2f, 0x405FE3F0);
            float seg = (float) Math.hypot(path[i + 3] - path[i], path[i + 5] - path[i + 2]);
            int pulse = (int) (180 + 75 * Math.sin(acc * 0.6f - time * 5f));
            line(vc, mat, a.sx, a.sy, b.sx, b.sy, 1.3f, (pulse << 24) | 0xA8F6FF);
            acc += seg;
        }
        // arrivée
        if (path.length >= 3) {
            P e = proj.apply(new double[]{path[path.length - 3], path[path.length - 2] + 0.1, path[path.length - 1]});
            float r = 3.5f + (float) Math.sin(time * 4) * 1.2f;
            quad(vc, mat, new P(e.sx, e.sy - r, 0), new P(e.sx + r, e.sy, 0), new P(e.sx, e.sy + r, 0), new P(e.sx - r, e.sy, 0), 0xFFF2B33D);
        }
        // joueur : flèche orientée selon son regard
        P me = proj.apply(new double[]{px, py + 0.1, pz});
        double fx = -Math.sin(Math.toRadians(playerYaw)), fz = Math.cos(Math.toRadians(playerYaw));
        P tip = proj.apply(new double[]{px + fx * 2.2, py + 0.1, pz + fz * 2.2});
        float dx = tip.sx - me.sx, dy = tip.sy - me.sy, l = (float) Math.max(0.001, Math.hypot(dx, dy));
        float ux = dx / l * 5, uy = dy / l * 5, nx = -uy * 0.6f, ny = ux * 0.6f;
        quad(vc, mat, new P(me.sx + ux, me.sy + uy, 0), new P(me.sx - ux * 0.6f + nx, me.sy - uy * 0.6f + ny, 0), new P(me.sx - ux * 0.25f, me.sy - uy * 0.25f, 0), new P(me.sx - ux * 0.6f - nx, me.sy - uy * 0.6f - ny, 0), 0xFFFFFFFF);
        g.flush();
        g.disableScissor();
        // cadre
        g.fill(x, y, x + w, y + 1, 0x602E5B66); g.fill(x, y + h - 1, x + w, y + h, 0x602E5B66);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, P a, P b, P c, P d, int col) {
        vc.addVertex(m, a.sx, a.sy, 0).setColor(col);
        vc.addVertex(m, b.sx, b.sy, 0).setColor(col);
        vc.addVertex(m, c.sx, c.sy, 0).setColor(col);
        vc.addVertex(m, d.sx, d.sy, 0).setColor(col);
        // sens inverse : l'interface élimine les faces « de dos »
        vc.addVertex(m, d.sx, d.sy, 0).setColor(col);
        vc.addVertex(m, c.sx, c.sy, 0).setColor(col);
        vc.addVertex(m, b.sx, b.sy, 0).setColor(col);
        vc.addVertex(m, a.sx, a.sy, 0).setColor(col);
    }

    private static void line(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float wdt, int col) {
        float dx = x1 - x0, dy = y1 - y0, l = (float) Math.hypot(dx, dy);
        if (l < 0.01f) return;
        float nx = -dy / l * wdt / 2, ny = dx / l * wdt / 2;
        quad(vc, m, new P(x0 + nx, y0 + ny, 0), new P(x0 - nx, y0 - ny, 0), new P(x1 - nx, y1 - ny, 0), new P(x1 + nx, y1 + ny, 0), col);
    }
}
