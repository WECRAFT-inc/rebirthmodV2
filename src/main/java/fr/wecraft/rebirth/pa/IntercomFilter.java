package fr.wecraft.rebirth.pa;

import java.util.Random;

/**
 * Effet « intercom » à 48 kHz : bande téléphonique (passe-haut 350 Hz, passe-bas 3,2 kHz en deux étages),
 * légère saturation, réduction de résolution et souffle de fond. Une instance par flux (filtres avec mémoire).
 */
public final class IntercomFilter {
    private final Biquad hp = Biquad.highpass(350, 0.75), lp1 = Biquad.lowpass(3200, 0.7), lp2 = Biquad.lowpass(3400, 0.7), peak = Biquad.peaking(1800, 1.2, 4);
    private final Random noise = new Random(1);

    public short[] process(short[] in) {
        short[] out = new short[in.length];
        for (int i = 0; i < in.length; i++) {
            double x = in[i] / 32768.0;
            x = hp.step(x);
            x = peak.step(x);
            x = lp2.step(lp1.step(x));
            x = Math.tanh(2.6 * x) / Math.tanh(2.6);           // saturation douce
            x = Math.round(x * 2048) / 2048.0;                    // ~12 bits
            x += (noise.nextDouble() - 0.5) * 0.012;              // souffle
            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(x * 0.92 * 32767)));
        }
        return out;
    }

    /** Filtre biquadratique (formules RBJ), fréquence d'échantillonnage 48 kHz. */
    static final class Biquad {
        private final double b0, b1, b2, a1, a2;
        private double x1, x2, y1, y2;

        private Biquad(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = b0 / a0; this.b1 = b1 / a0; this.b2 = b2 / a0; this.a1 = a1 / a0; this.a2 = a2 / a0;
        }

        static Biquad lowpass(double f, double q) {
            double w = 2 * Math.PI * f / 48000, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + al, -2 * c, 1 - al);
        }

        static Biquad highpass(double f, double q) {
            double w = 2 * Math.PI * f / 48000, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al);
        }

        static Biquad peaking(double f, double q, double gainDb) {
            double A = Math.pow(10, gainDb / 40), w = 2 * Math.PI * f / 48000, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad(1 + al * A, -2 * c, 1 - al * A, 1 + al / A, -2 * c, 1 - al / A);
        }

        double step(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return y;
        }
    }

    /** 16 kHz → 48 kHz (interpolation linéaire). */
    public static short[] upsample3(short[] in) {
        short[] out = new short[in.length * 3];
        for (int i = 0; i < in.length; i++) {
            int a = in[i], b = i + 1 < in.length ? in[i + 1] : a;
            out[3 * i] = (short) a;
            out[3 * i + 1] = (short) ((2 * a + b) / 3);
            out[3 * i + 2] = (short) ((a + 2 * b) / 3);
        }
        return out;
    }
}
