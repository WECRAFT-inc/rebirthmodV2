package fr.wecraft.rebirth.pa;

import java.util.Random;

/** Voix reçue de loin : souffle radio, mots avalés, sifflement qui flotte. Une instance par flux. Qualité 1 : rien ne change ; 0 : il ne reste que le souffle. */
public final class SouffleFilter {
    private final Random r = new Random(7);
    private final IntercomFilter.Biquad bande = IntercomFilter.Biquad.peaking(1500, 0.6, 6);
    private int trou;
    private double phase, porteuse, gain = 1;

    public short[] process(short[] in, double q) {
        short[] out = new short[in.length]; double mal = 1 - Math.max(0, Math.min(1, q));
        for (int i = 0; i < in.length; i++) {
            if (i % 480 == 0 && trou <= 0 && r.nextDouble() < mal * mal * 0.42) trou = (int) (480 * (1 + r.nextDouble() * 18 * mal));   // un mot avalé
            double vise = trou-- > 0 ? 0 : 1 - 0.55 * mal; gain += (vise - gain) * 0.01;
            double souffle = bande.step((r.nextDouble() - 0.5) * (0.02 + 0.2 * mal));
            porteuse += (900 + 500 * Math.sin(phase += 0.00006)) / 48000.0;
            double x = in[i] / 32768.0 * gain + souffle + Math.sin(porteuse * 2 * Math.PI) * 0.018 * mal * mal;
            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(Math.tanh(x * 1.2) * 32767 / Math.tanh(1.2))));
        }
        return out;
    }

    /** Auto-test : presque intact quand le signal est bon, la voix se perd quand il est mauvais. */
    public static String selfTest() {
        short[] s = new short[48000]; for (int i = 0; i < s.length; i++) s[i] = (short) (Math.sin(i * 0.05) * 9000);
        double bon = ressemblance(s, new SouffleFilter().process(s, 1)), mauvais = ressemblance(s, new SouffleFilter().process(s, 0.07));
        return bon < 0.97 ? "bon signal abîmé : " + bon : mauvais > 0.85 ? "mauvais signal trop net : " + mauvais : null;
    }
    private static double ressemblance(short[] a, short[] b) { double ab = 0, aa = 0, bb = 0; for (int i = 0; i < a.length; i++) { ab += a[i] * (double) b[i]; aa += a[i] * (double) a[i]; bb += b[i] * (double) b[i]; } return ab / Math.sqrt(aa * bb + 1); }
}
