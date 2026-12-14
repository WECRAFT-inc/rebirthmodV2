package fr.wecraft.rebirth.door;

/**
 * Styles des portes pressurisées : manœuvre des battants et habillage. Une porte sans style choisi prend
 * celui de sa taille (trappe de service, coursive, sécurité, hangar) ; un admin le change en cliquant
 * accroupi, main vide.
 */
public enum DoorStyle {
    COURSIVE("Coursive", Mode.SPLIT, "door_panel_coursive", "door_frame_light", 2, "door_stripe_blue", false, true, false),
    SERVICE("Service", Mode.UP, "door_panel_service", "door_frame_dark", 2.5f, null, true, false, true),
    SECURITE("Sécurité", Mode.SPLIT, "door_panel_securite", "door_frame_heavy", 3, "door_stripe_red", true, false, false),
    MEDICAL("Médical", Mode.SIDE, "door_panel_medical", "door_frame_white", 2, "door_stripe_teal", false, true, false),
    HANGAR("Hangar", Mode.JAW, "door_panel_hangar", "door_frame_heavy", 3, null, true, false, false),
    // Portes des sas préfabriqués (ajoutées en fin de liste : les numéros enregistrés ne bougent pas)
    SAS("Sas latéral", Mode.SPLIT, "airlock_platform", "airlock_frame", 2, "door_stripe_red", true, true, false),
    SAS_RAMPE("Rampe de sas", Mode.RAMP, "airlock_platform", "airlock_frame", 2, null, true, false, false),
    SAS_TRAPPE("Trappe d'ascenseur", Mode.SPLIT, "airlock_floor", "airlock_frame", 2, null, true, false, false),
    // Variantes par contexte (fin de liste, toujours pour garder les numéros enregistrés)
    CABINE("Cabine", Mode.SIDE, "door_panel_cabine", "door_frame_light", 2, null, false, Glass.PORTHOLE, false, Sz.P),
    VITREE("Vitrée", Mode.SIDE, "door_panel_labo", "door_frame_white", 2, null, false, Glass.FULL, false, Sz.P),
    LABO("Laboratoire", Mode.SPLIT, "door_panel_labo", "door_frame_white", 2, "door_stripe_teal", false, Glass.SLIT, false, Sz.P),
    TECHNIQUE("Technique", Mode.UP, "door_panel_technique", "door_frame_dark", 2.5f, null, false, Glass.NONE, true, Sz.P),
    PASSERELLE("Passerelle", Mode.SPLIT, "door_panel_passerelle", "door_frame_heavy", 2, "door_stripe_gold", false, Glass.BAND, false, Sz.P | Sz.M),
    CELLULE("Cellule", Mode.SIDE, "door_panel_securite", "door_frame_heavy", 3, "door_stripe_red", true, Glass.BARS, false, Sz.P),
    CARGO("Cargo", Mode.UP, "door_panel_cargo", "door_frame_heavy", 3, "door_stripe_yellow", true, Glass.NONE, false, Sz.M | Sz.L),
    BLINDEE("Blindée", Mode.JAW, "door_panel_blindee", "door_frame_heavy", 3, "door_stripe_red", true, Glass.NONE, false, Sz.P | Sz.M | Sz.L),
    SOUTE("Soute", Mode.SPLIT, "door_panel_soute", "door_frame_dark", 3, null, true, Glass.BAND, false, Sz.M | Sz.L),
    HANGAR_VITRE("Hangar vitré", Mode.UP, "door_panel_hangar", "door_frame_heavy", 3, null, true, Glass.BAND, false, Sz.M | Sz.L);

    /** Catégories de taille : personnel (≤ 2 de large), moyenne (3 à 6), grande (≥ 7). */
    static final class Sz { static final int P = 1, M = 2, L = 4; }

    /** Vitrage : aucun, hublot, fente verticale, bandeau horizontal, battant tout vitré, grille de cellule. */
    public enum Glass { NONE, PORTHOLE, SLIT, BAND, FULL, BARS }

    /** SPLIT : deux battants latéraux ; SIDE : un battant vers la droite ; UP : un rideau qui monte ; JAW : mâchoire haut/bas ;
     *  RAMP : un pont-levis qui bascule vers l'extérieur autour de son bord bas. */
    public enum Mode { SPLIT, SIDE, UP, JAW, RAMP }

    public final String label;
    public final Mode mode;
    public final String panel, frame, stripe;
    /** Épaisseur du cadre, en pixels. */
    public final float framepx;
    public final boolean hazard, window, handle;
    public final Glass glass;
    /** Tailles pour lesquelles ce style est proposé (masque P/M/L). */
    public final int sizes;

    DoorStyle(String label, Mode mode, String panel, String frame, float framepx, String stripe, boolean hazard, boolean window, boolean handle) {
        this(label, mode, panel, frame, framepx, stripe, hazard, window ? Glass.PORTHOLE : Glass.NONE, handle, -1);
    }

    DoorStyle(String label, Mode mode, String panel, String frame, float framepx, String stripe, boolean hazard, Glass glass, boolean handle, int sizes) {
        this.label = label;
        this.mode = mode;
        this.panel = panel;
        this.frame = frame;
        this.framepx = framepx;
        this.stripe = stripe;
        this.hazard = hazard;
        this.window = glass != Glass.NONE;
        this.glass = glass;
        this.handle = handle;
        this.sizes = sizes;
    }

    static int category(int w, int h) { return w <= 2 ? Sz.P : w <= 6 ? Sz.M : Sz.L; }

    /** Ce style convient-il à cette taille de porte ? (les styles de sas ne se choisissent pas à la main) */
    public boolean fits(int w, int h) {
        if (this == SAS || this == SAS_RAMPE || this == SAS_TRAPPE) return false;
        int m = sizes >= 0 ? sizes : switch (this) {
            case SERVICE -> Sz.P; case COURSIVE, MEDICAL -> Sz.P | Sz.M; case SECURITE -> Sz.P | Sz.M | Sz.L; case HANGAR -> Sz.M | Sz.L; default -> 0;
        };
        return (m & category(w, h)) != 0;
    }

    /** Style suivant qui convient à la taille. */
    public DoorStyle next(int w, int h) {
        DoorStyle[] v = values();
        for (int k = 1; k <= v.length; k++) {
            DoorStyle d = v[(ordinal() + k) % v.length];
            if (d.fits(w, h)) return d;
        }
        return this;
    }

    /** Style par défaut selon la taille (et le numéro, pour varier les petites portes). */
    public static DoorStyle auto(int w, int h, String doorId) {
        int n = 0;
        try { n = Integer.parseInt(doorId); } catch (NumberFormatException ignored) {}
        if (w == 1) return SERVICE;
        if (w * h <= 6) return n % 2 == 0 ? COURSIVE : MEDICAL;
        if (w * h <= 16) return SECURITE;
        return HANGAR;
    }

    public static DoorStyle byIndex(int i) {
        DoorStyle[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
