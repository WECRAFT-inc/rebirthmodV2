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

    public short[] process(short[] in) {
        short[] out = new short[in.length];
        double sum = 0;
        for (int i = 0; i < in.length; i++) {
            double x = in[i] / 32768.0;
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
