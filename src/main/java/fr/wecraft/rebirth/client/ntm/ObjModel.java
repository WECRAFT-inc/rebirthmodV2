package fr.wecraft.rebirth.client.ntm;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Modèle OBJ minimal (sommets, UV, normales, groupes « o »/« g »), tel que les livre NTM Doors : faces triangulées ou
 * en quadrilatères, V inversé (convention OpenGL). Chargé une fois depuis les ressources du mod.
 */
public final class ObjModel {
    /** Un groupe : liste de faces, chacune de 3 ou 4 sommets {x,y,z,u,v,nx,ny,nz}. */
    public final Map<String, List<float[][]>> groups = new LinkedHashMap<>();

    private static final Map<String, ObjModel> CACHE = new HashMap<>();

    public static ObjModel get(String file) {
        return CACHE.computeIfAbsent(file, ObjModel::load);
    }

    public static void clear() { CACHE.clear(); }

    private static ObjModel load(String file) {
        ObjModel m = new ObjModel();
        ResourceLocation id = RebirthMod.id("models/ntm/" + file);
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(id);
            if (res.isEmpty()) { RebirthMod.LOGGER.warn("Modèle OBJ introuvable : {}", id); return m; }
            List<float[]> v = new ArrayList<>(), vt = new ArrayList<>(), vn = new ArrayList<>();
            List<float[][]> cur = m.groups.computeIfAbsent("default", k -> new ArrayList<>());
            try (BufferedReader r = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.charAt(0) == '#') continue;
                    String[] t = line.split("\\s+");
                    switch (t[0]) {
                        case "v" -> v.add(new float[]{f(t[1]), f(t[2]), f(t[3])});
                        case "vt" -> vt.add(new float[]{f(t[1]), 1f - f(t[2])});
                        case "vn" -> vn.add(new float[]{f(t[1]), f(t[2]), f(t[3])});
                        case "o", "g" -> cur = m.groups.computeIfAbsent(t.length > 1 ? t[1] : "default", k -> new ArrayList<>());
                        case "f" -> {
                            int n = t.length - 1;
                            float[][] pts = new float[n][];
                            for (int i = 0; i < n; i++) {
                                String[] ix = t[i + 1].split("/");
                                float[] p = v.get(idx(ix[0], v.size()));
                                float[] uv = ix.length > 1 && !ix[1].isEmpty() ? vt.get(idx(ix[1], vt.size())) : new float[]{0, 0};
                                float[] nn = ix.length > 2 && !ix[2].isEmpty() ? vn.get(idx(ix[2], vn.size())) : null;
                                pts[i] = new float[]{p[0], p[1], p[2], uv[0], uv[1], nn == null ? 0 : nn[0], nn == null ? 1 : nn[1], nn == null ? 0 : nn[2]};
                            }
                            // polygones > 4 : éventail de triangles
                            if (n <= 4) cur.add(pts);
                            else for (int i = 1; i + 1 < n; i++) cur.add(new float[][]{pts[0], pts[i], pts[i + 1]});
                        }
                        default -> { }
                    }
                }
            }
        } catch (Exception e) {
            RebirthMod.LOGGER.warn("Modèle OBJ illisible : {}", id, e);
        }
        m.groups.values().removeIf(List::isEmpty);
        return m;
    }

    private static float f(String s) { return Float.parseFloat(s); }

    private static int idx(String s, int size) {
        int i = Integer.parseInt(s);
        return i < 0 ? size + i : i - 1;
    }

    /** Dessine un groupe (triangles émis en quadrilatères dégénérés : un seul type de tampon). */
    public void draw(String group, PoseStack pose, VertexConsumer vc, int light, int overlay) {
        List<float[][]> faces = groups.get(group);
        if (faces == null) return;
        PoseStack.Pose e = pose.last();
        for (float[][] f : faces) {
            for (int i = 0; i < 4; i++) {
                float[] p = f[Math.min(i, f.length - 1)];
                vc.addVertex(e, p[0], p[1], p[2]).setColor(-1).setUv(p[3], p[4]).setOverlay(overlay).setLight(light).setNormal(e, p[5], p[6], p[7]);
            }
        }
    }
}
