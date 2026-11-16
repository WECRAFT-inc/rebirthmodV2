package fr.wecraft.rebirth.giant;

/**
 * Gabarit d'une machine géante : largeur (w, en travers de la façade), hauteur (h), profondeur (d, vers l'arrière).
 * Le bloc posé est le « cœur », au milieu de la façade, au sol ; la machine s'étend derrière lui.
 */
public record GiantSpec(String id, int w, int h, int d) {
    public int minX() { return -(w - 1) / 2; }
    public int maxX() { return w / 2; }
}
