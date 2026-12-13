package fr.wecraft.rebirth.client.sound;

import fr.wecraft.rebirth.RebirthMod;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

/**
 * Filtre passe-bas des sons quand l'oreille est dans le vide ou un air très raréfié : on n'entend plus que des
 * vibrations sourdes (ce qui touche la combinaison). Niveau mis à jour par le client, appliqué sur le fil du son.
 */
public final class Muffle {
    private Muffle() {}

    /** 1 = air normal, 0 = vide. */
    private static volatile float air = 1f;
    private static int filter = -1;
    private static boolean broken;

    public static void setAir(float a) { air = Math.max(0, Math.min(1, a)); }

    public static void apply(int source, boolean relative) {
        if (broken) return;
        try {
            float a = air;
            if (a >= 0.999f || relative) {
                if (filter > 0) AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
                return;
            }
            if (filter < 0) {
                filter = EXTEfx.alGenFilters();
                EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            }
            EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, 0.6f + 0.4f * a);
            EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, Math.max(0.02f, a * a));
            AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, filter);
            if (AL10.alGetError() != AL10.AL_NO_ERROR) throw new IllegalStateException("erreur OpenAL");
        } catch (Throwable t) {
            broken = true;
            RebirthMod.LOGGER.warn("Filtre passe-bas indisponible (EFX) : sons non étouffés dans le vide ({})", t.toString());
        }
    }
}
