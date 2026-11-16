package fr.wecraft.rebirth.health;

/** Parties du corps : points de vie propres (total 52, ramené aux 20 PV de Minecraft). */
public enum BodyPart {
    HEAD("Tête", 8, true), TORSO("Torse", 14, true), LEFT_ARM("Bras gauche", 7, false), RIGHT_ARM("Bras droit", 7, false),
    LEFT_LEG("Jambe gauche", 8, false), RIGHT_LEG("Jambe droite", 8, false);

    public static final BodyPart[] VALUES = values();
    public static final float TOTAL;
    static { float t = 0; for (BodyPart p : VALUES) t += p.max; TOTAL = t; }

    public final String label;
    public final float max;
    /** Vital : à zéro, c'est la mort. */
    public final boolean vital;

    BodyPart(String label, float max, boolean vital) { this.label = label; this.max = max; this.vital = vital; }

    public boolean isLeg() { return this == LEFT_LEG || this == RIGHT_LEG; }
    public boolean isArm() { return this == LEFT_ARM || this == RIGHT_ARM; }
}
