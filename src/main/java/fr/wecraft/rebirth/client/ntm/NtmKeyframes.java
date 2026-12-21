package fr.wecraft.rebirth.client.ntm;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Animation par images clés d'une porte NTM (fichier « modèle.anim » : pour chaque groupe, une matrice 3×4 en fonction
 * de l'ouverture). Utilisée par le joint de transition, dont les pièces suivent des trajectoires trop complexes pour de
 * simples translations ou rotations.
 */
public final class NtmKeyframes {
    private final Map<String, List<float[]>> groups = new HashMap<>();
    private static final Map<String, NtmKeyframes> CACHE = new HashMap<>();
    private static final NtmKeyframes NONE = new NtmKeyframes();

    public static NtmKeyframes get(String model) {
        return CACHE.computeIfAbsent(model, NtmKeyframes::load);
    }

    public static void clear() { CACHE.clear(); }

    public boolean has(String group) { return groups.containsKey(group); }
    public boolean isEmpty() { return groups.isEmpty(); }

    private static NtmKeyframes load(String model) {
        var id = RebirthMod.id("models/ntm/" + model.replace(".obj", ".anim"));
        var res = Minecraft.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) return NONE;
        NtmKeyframes k = new NtmKeyframes();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] t = line.trim().split("\\s+");
                if (t.length < 14) continue;
                float[] f = new float[13];
                for (int i = 0; i < 13; i++) f[i] = Float.parseFloat(t[i + 1]);
                k.groups.computeIfAbsent(t[0], x -> new ArrayList<>()).add(f);
            }
        } catch (Exception e) {
            RebirthMod.LOGGER.warn("Animation de porte illisible : {}", id, e);
        }
        return k;
    }

    /** Matrice du groupe à l'ouverture t (0..1), interpolée entre les deux images voisines. */
    public Matrix4f at(String group, float t) {
        List<float[]> l = groups.get(group);
        float[] a = l.get(0), b = a;
        for (float[] f : l) {
            if (f[0] <= t) a = f;
            if (f[0] >= t) { b = f; break; }
        }
        float s = b[0] > a[0] ? (t - a[0]) / (b[0] - a[0]) : 0f;
        float[] m = new float[12];
        for (int i = 0; i < 12; i++) m[i] = a[i + 1] + (b[i + 1] - a[i + 1]) * s;
        // fichier en lignes (m00 m01 m02 m03 / m10 … / m20 …) ; JOML : mXY = colonne X, ligne Y
        Matrix4f r = new Matrix4f();
        r.m00(m[0]).m10(m[1]).m20(m[2]).m30(m[3])
         .m01(m[4]).m11(m[5]).m21(m[6]).m31(m[7])
         .m02(m[8]).m12(m[9]).m22(m[10]).m32(m[11]);
        return r;
    }

    public static void apply(com.mojang.blaze3d.vertex.PoseStack pose, Matrix4f m) {
        pose.last().pose().mul(m);
        pose.last().normal().mul(new Matrix3f(m).invert().transpose());
    }
}
