package fr.wecraft.rebirth.client.sound;

import fr.wecraft.rebirth.RebirthMod;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

/**
 * Filtre passe-bas des sons : dans le vide ou un air très raréfié on n'entend plus que des vibrations sourdes ; à
 * travers les murs, les portes fermées et les vitres, les sons (voix, machines…) arrivent assourdis et plus faibles.
 * Niveau d'air et position de l'oreille mis à jour par le client, filtre appliqué sur le fil du son.
 */
public final class Muffle {
    private Muffle() {}

    /** 1 = air normal, 0 = vide. */
    private static volatile float air = 1f;
    private static int filter = -1;
    private static boolean broken;

    public static void setAir(float a) { air = Math.max(0, Math.min(1, a)); }

    private static volatile double lx, ly, lz;
    public static void setListener(net.minecraft.world.phys.Vec3 p) { lx = p.x; ly = p.y; lz = p.z; }

    /** Nombre de cloisons pleines (murs, portes fermées, vitres) entre l'oreille et le son, plafonné à 4. */
    public static int walls(double sx, double sy, double sz) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return 0;
        double dx = sx - lx, dy = sy - ly, dz = sz - lz, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.5 || len > 64) return 0;
        int steps = (int) Math.ceil(len * 2), n = 0;
        net.minecraft.core.BlockPos last = null;
        net.minecraft.core.BlockPos.MutableBlockPos q = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            q.set(net.minecraft.util.Mth.floor(lx + dx * t), net.minecraft.util.Mth.floor(ly + dy * t), net.minecraft.util.Mth.floor(lz + dz * t));
            if (q.equals(last)) continue;
            last = q.immutable();
            if (!level.isLoaded(q)) continue;
            var st = level.getBlockState(q);
            if (st.isAir() || !st.isCollisionShapeFullBlock(level, q)) continue;
            if (++n >= 4) break;
        }
        return n;
    }

    /** Voix de Simple Voice Chat : même calcul, mais filtre propre à son contexte audio (autre fil, autre périphérique). */
    private static final ThreadLocal<int[]> VOICE = ThreadLocal.withInitial(() -> new int[]{-1, 0});

    public static void applyVoice(int source, double sx, double sy, double sz) {
        int[] f = VOICE.get();
        if (f[1] != 0) return;
        try {
            float a = air; int w = walls(sx, sy, sz);
            if (a >= 0.999f && w == 0) { if (f[0] > 0) AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL); return; }
            if (f[0] < 0 || !EXTEfx.alIsFilter(f[0])) { AL10.alGetError(); f[0] = EXTEfx.alGenFilters(); EXTEfx.alFilteri(f[0], EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS); }
            // la voix reste compréhensible derrière une cloison ; au-delà de deux, un murmure
            EXTEfx.alFilterf(f[0], EXTEfx.AL_LOWPASS_GAIN, Math.max(0.08f, (0.6f + 0.4f * a) * (float) Math.pow(0.7, w)));
            EXTEfx.alFilterf(f[0], EXTEfx.AL_LOWPASS_GAINHF, Math.max(0.03f, a * a * (float) Math.pow(0.32, w)));
            AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, f[0]);
            if (AL10.alGetError() != AL10.AL_NO_ERROR) throw new IllegalStateException("erreur OpenAL");
        } catch (Throwable t) {
            f[1] = 1;
            RebirthMod.LOGGER.warn("Voix : filtre des cloisons indisponible ({})", t.toString());
        }
    }

    public static void apply(int source, boolean relative) { apply(source, relative, Double.NaN, 0, 0); }

    public static void apply(int source, boolean relative, double sx, double sy, double sz) {
        if (broken) return;
        try {
            float a = air;
            int w = relative || Double.isNaN(sx) ? 0 : walls(sx, sy, sz);
            float occ = (float) Math.pow(0.55, w), occHf = (float) Math.pow(0.3, w);
            if ((a >= 0.999f && w == 0) || relative) {
                if (filter > 0) AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
                return;
            }
            if (filter < 0) {
                filter = EXTEfx.alGenFilters();
                EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            }
            EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, Math.max(0.06f, (0.6f + 0.4f * a) * occ));
            EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, Math.max(0.02f, a * a * occHf));
            AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, filter);
            if (AL10.alGetError() != AL10.AL_NO_ERROR) throw new IllegalStateException("erreur OpenAL");
        } catch (Throwable t) {
            broken = true;
            RebirthMod.LOGGER.warn("Filtre passe-bas indisponible (EFX) : sons non étouffés dans le vide ({})", t.toString());
        }
    }
}
