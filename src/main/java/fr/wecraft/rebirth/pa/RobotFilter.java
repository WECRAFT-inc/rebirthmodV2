package fr.wecraft.rebirth.pa;

/**
 * Voix de l'ordinateur de bord à 48 kHz : très légèrement robotique. La voix reste au premier plan ; s'y ajoutent un
 * court écho métallique (peigne de 7 ms), une modulation en anneau discrète et un grave un peu réduit.
 */
public final class RobotFilter {
    private static final int COMB = 336, COMB2 = 211;
    private final double[] line = new double[COMB], line2 = new double[COMB2];
    private int i1, i2;
    private double phase, slow;
    private final IntercomFilter.Biquad hp = IntercomFilter.Biquad.highpass(120, 0.7), air = IntercomFilter.Biquad.peaking(3400, 0.9, 3);
    /** Volume du dernier paquet, 0 à 1. */
    public float level;
    /** Extinction : 0 voix normale, 1 presque muette. La voix descend, traîne et se coupe. */
    public float fade;
    private static final int WIN = 4096;
    private final double[] tape = new double[WIN * 2];
    private int head;
    private double drift, smooth;
    private long clock;

    /** Hauteur abaissée sans changer la durée : deux têtes de lecture qui reculent, en fondu l'une sur l'autre. */
    private double sink(double x) {
        smooth += (fade - smooth) / 24000;
        tape[head] = x; head = (head + 1) % tape.length; clock++;
        if (smooth < 0.01) return x;
        drift += 0.42 * smooth + 0.03 * smooth * Math.sin(clock / 9000.0); if (drift >= WIN) drift -= WIN;
        double y = 0;
        for (int k = 0; k < 2; k++) {
            double d = (drift + k * WIN / 2.0) % WIN, p = head - 2 - d; while (p < 0) p += tape.length;
            int i = (int) p; double f = p - i, w = 1 - Math.abs(2 * d / WIN - 1);
            y += w * (tape[i % tape.length] * (1 - f) + tape[(i + 1) % tape.length] * f);
        }
        // coupures : de plus en plus longues
        boolean cut = smooth > 0.35 && (clock / 2400 * 2654435761L >>> 7 & 255) < (smooth - 0.35) * 190;
        double q = Math.pow(2, 13 - 7 * smooth);
        return cut ? 0 : Math.round(y * q) / q * (1 - 0.35 * smooth);
    }

    public short[] process(short[] in) {
        short[] out = new short[in.length];
        double sum = 0;
        for (int i = 0; i < in.length; i++) {
            double x = in[i] / 32768.0;
            x = sink(x);
            sum += x * x;
            x = air.step(hp.step(x));
            double c = line[i1], c2 = line2[i2];
            line[i1] = x + c * 0.42; line2[i2] = x - c2 * 0.30;
            i1 = (i1 + 1) % COMB; i2 = (i2 + 1) % COMB2;
            phase += 2 * Math.PI * 58 / 48000; slow += 2 * Math.PI * 0.21 / 48000;
            if (phase > 2 * Math.PI) phase -= 2 * Math.PI;
            if (slow > 2 * Math.PI) slow -= 2 * Math.PI;
            double ring = x * Math.sin(phase);
            double y = 0.80 * x + (0.17 + 0.03 * Math.sin(slow)) * c + 0.10 * c2 + 0.16 * ring;
            y = Math.tanh(1.15 * y) / Math.tanh(1.15);
            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(y * 0.95 * 32767)));
        }
        level = in.length == 0 ? 0 : (float) Math.min(1, Math.sqrt(sum / in.length) * 5);
        return out;
    }
}
