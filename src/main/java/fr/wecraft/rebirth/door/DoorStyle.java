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
    SAS_TRAPPE("Trappe d'ascenseur", Mode.SPLIT, "airlock_floor", "airlock_frame", 2, null, true, false, false);

    /** SPLIT : deux battants latéraux ; SIDE : un battant vers la droite ; UP : un rideau qui monte ; JAW : mâchoire haut/bas ;
     *  RAMP : un pont-levis qui bascule vers l'extérieur autour de son bord bas. */
    public enum Mode { SPLIT, SIDE, UP, JAW, RAMP }

    public final String label;
    public final Mode mode;
    public final String panel, frame, stripe;
    /** Épaisseur du cadre, en pixels. */
    public final float framepx;
    public final boolean hazard, window, handle;

    DoorStyle(String label, Mode mode, String panel, String frame, float framepx, String stripe, boolean hazard, boolean window, boolean handle) {
        this.label = label;
        this.mode = mode;
        this.panel = panel;
        this.frame = frame;
        this.framepx = framepx;
        this.stripe = stripe;
        this.hazard = hazard;
        this.window = window;
        this.handle = handle;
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
