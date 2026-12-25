package fr.wecraft.rebirth.giant;

/** Machine dont l'écran dit ce qu'elle contient : un titre, un grand chiffre, une ligne, des niveaux. */
public interface Cadran {
    /** Vitre, en pixels dans le repère de la machine : x du milieu, y du bas, z, largeur, hauteur. */
    float[] vitre();
    Lecture lecture();
    /** niveaux de 0 à 1, chacun avec son nom et sa couleur. */
    record Lecture(String titre, String gros, String ligne, int couleur, double[] niveaux, String[] noms, int[] couleurs) {
        public static Lecture un(String titre, String gros, String ligne, int c, double niveau) { return new Lecture(titre, gros, ligne, c, new double[]{niveau}, new String[]{""}, new int[]{c}); }
    }
}
