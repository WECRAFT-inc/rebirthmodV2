package fr.wecraft.rebirth.gravitycore;

/** Réglages du moteur de gravité (valeurs par défaut de Gravity Changer). */
public final class GravityCoreConfig {
    /** Durée de l'animation de bascule de la caméra (ms). */
    public static int ROTATION_TIME_MS = 500;
    /** false : la vitesse pivote avec la gravité ; true : elle est conservée dans le repère du monde. */
    public static boolean WORLD_VELOCITY = false;
    /** Décale l'entité pour éviter qu'elle se retrouve dans un bloc après une bascule. */
    public static boolean ADJUST_POSITION_AFTER_CHANGING_GRAVITY = true;
    public static boolean VOID_DAMAGE_ABOVE_WORLD = true;
    public static boolean VOID_DAMAGE_ON_HORIZONTAL_FALL_TOO_FAR = true;

    private GravityCoreConfig() {}
}
