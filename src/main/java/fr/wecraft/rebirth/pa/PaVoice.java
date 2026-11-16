package fr.wecraft.rebirth.pa;

import java.util.List;

/** Voix dans les haut-parleurs (implémentée avec Simple Voice Chat quand il est installé). */
public interface PaVoice {
    /** Télécharge à l'avance un message enregistré. */
    void prefetch(String audioId);

    /** Joue un message enregistré sur ces haut-parleurs ({niveau, position, id}). */
    void playMessage(String audioId, List<Object[]> speakers);
}
