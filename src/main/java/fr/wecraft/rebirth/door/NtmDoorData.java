package fr.wecraft.rebirth.door;

import java.util.List;
import java.util.Map;

/**
 * Portes reprises de NTM Doors (LGPL-3.0, d'après HBM's Nuclear Tech Mod) : déclarations générées par
 * tools/ntm/port_doors.py — ne pas modifier à la main. Voir assets/rebirth/ntm/NOTICE.txt.
 */
public final class NtmDoorData {
    private NtmDoorData() {}

    /** Mouvement d'un groupe du modèle : translation (x,y,z) ou rotation (angle autour de x,y,z, pivot p), entre start et end (0..1). */
    public record Anim(boolean rotate, float x, float y, float z, float angle, float px, float py, float pz, float start, float end, boolean constant) {
        public float progress(float t) {
            if (constant) return 1f;
            float span = end - start;
            if (span <= 0) return t >= end ? 1f : 0f;
            float k = Math.max(0f, Math.min(1f, (t - start) / span));
            return k * k * (3 - 2 * k);
        }
    }
    /** Son joué à un tick donné de la manœuvre. */
    public record Cue(int tick, String sound, boolean onOpen, boolean onClose) {}
    /** Une porte : taille (w×h), case centrale (minX), durées, modèle et habillages, mouvements, sons {début, boucle, fin} ;
     *  une copie réduite porte son échelle et l'id de la porte d'origine (base), dont elle reprend le placement du modèle. */
    public record Decl(String id, String name, int w, int h, int minX, int openTicks, int closeTicks, float yaw, float ox, float oy, float oz,
                       String model, List<String> skins, Map<String, String> partTextures, Map<String, List<Anim>> anims,
                       String[] openSounds, String[] closeSounds, List<Cue> cues, float volume, float scale, String base) {}

    public static final List<Decl> ALL = List.of(
        new Decl("vault_door", "Porte d'abri (coffre-fort)", 5, 5, -2, 120, 120, 90.0f, 0.0f, 0.0f, 0.0f,
            "vault_door.obj", List.of("vault_door.png", "vault_door_4.png", "vault_door_s.png"), Map.ofEntries(Map.entry("Label", "vault_door_label.png")),
            Map.ofEntries(Map.entry("VaultPanel", List.of(new Anim(false, -1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.33333334f, false), new Anim(false, 0.0f, 0.0f, 5.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.33333334f, 1.0f, false))), Map.entry("Door", List.of(new Anim(false, -1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.33333334f, false), new Anim(false, 0.0f, 0.0f, 5.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.33333334f, 1.0f, false), new Anim(true, 1.0f, 0.0f, 0.0f, 134.8f, 0.0f, 2.5f, 0.0f, 0.33333334f, 1.0f, false))), Map.entry("Label", List.of(new Anim(false, -1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.33333334f, false), new Anim(false, 0.0f, 0.0f, 5.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.33333334f, 1.0f, false), new Anim(true, 1.0f, 0.0f, 0.0f, 134.8f, 0.0f, 2.5f, 0.0f, 0.33333334f, 1.0f, false)))),
            new String[]{null, null, null}, new String[]{null, null, null}, List.of(new Cue(0, "door_vault_scrape", true, true), new Cue(45, "door_vault_thud", true, true), new Cue(55, "door_vault_thud", true, true), new Cue(65, "door_vault_thud", true, true), new Cue(75, "door_vault_thud", true, true), new Cue(85, "door_vault_thud", true, true), new Cue(95, "door_vault_thud", true, true), new Cue(105, "door_vault_thud", true, true), new Cue(115, "door_vault_thud", true, true)), 1.0f, 1.0f, null),
        new Decl("sliding_blast_door", "Porte blindée coulissante", 7, 4, -3, 24, 24, 90.0f, 0.0f, 0.0f, 0.0f,
            "sliding_blast_door.obj", List.of("sliding_blast_door.png", "sliding_blast_door_black.png", "sliding_blast_door_grey.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("LeftDoor", List.of(new Anim(false, 0.0f, 0.0f, 2.125f, 0.0f, 0.0f, 0.0f, 0.0f, 0.29166666f, 1.0f, false))), Map.entry("RightDoor", List.of(new Anim(false, 0.0f, 0.0f, -2.125f, 0.0f, 0.0f, 0.0f, 0.0f, 0.29166666f, 1.0f, false))), Map.entry("RightLock", List.of(new Anim(false, 0.0f, 0.0f, 2.125f, 0.0f, 0.0f, 0.0f, 0.0f, 0.29166666f, 1.0f, false), new Anim(true, 1.0f, 0.0f, 0.0f, 90.0f, 0.0f, 1.8125f, 0.0f, 0.0f, 1.0f, true), new Anim(true, 1.0f, 0.0f, 0.0f, 90.0f, 0.0f, 1.8125f, 0.0f, 0.0f, 0.16666667f, false))), Map.entry("LeftLock", List.of(new Anim(false, 0.0f, 0.0f, -2.125f, 0.0f, 0.0f, 0.0f, 0.0f, 0.29166666f, 1.0f, false), new Anim(true, 1.0f, 0.0f, 0.0f, 90.0f, 0.0f, 1.8125f, 0.0f, 0.0f, 1.0f, true), new Anim(true, 1.0f, 0.0f, 0.0f, 90.0f, 0.0f, 1.8125f, 0.0f, 0.0f, 0.16666667f, false)))),
            new String[]{null, "door_sliding_opening", "door_sliding_opened"}, new String[]{null, "door_sliding_opening", "door_sliding_shut"}, List.of(), 1.0f, 1.0f, null),
        new Decl("qe_sliding_door", "Porte coulissante de labo", 2, 2, 0, 10, 10, 90.0f, 0.53125f, 0.001f, 0.5f,
            "qe_sliding_door.obj", List.of("qe_sliding_door.png", "qe_sliding_door_white.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Left", List.of(new Anim(false, 0.0f, 0.0f, 0.95f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("Right", List.of(new Anim(false, 0.0f, 0.0f, -0.95f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_sliding_opening", "door_sliding_opened"}, new String[]{null, "door_sliding_opening", "door_sliding_shut"}, List.of(), 1.0f, 1.0f, null),
        new Decl("qe_sliding_panel", "Panneau coulissant de labo", 1, 2, 0, 10, 10, 90.0f, 0.53125f, 0.001f, 0.5f,
            "qe_sliding_door.obj", List.of("qe_sliding_door.png", "qe_sliding_door_white.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Right", List.of(new Anim(false, 0.0f, 0.0f, -0.95f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_sliding_opening", "door_sliding_opened"}, new String[]{null, "door_sliding_opening", "door_sliding_shut"}, List.of(), 1.0f, 1.0f, null),
        new Decl("fire_door", "Porte coupe-feu", 4, 3, -1, 160, 160, 180.0f, -0.5f, 0.0f, 0.0f,
            "fire_door.obj", List.of("fire_door.png", "fire_door_black.png", "fire_door_orange.png", "fire_door_yellow.png", "fire_door_trefoil.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(false, 0.0f, 2.75f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_wgh_start", "door_wgh_stop"}, new String[]{null, "door_wgh_start", "door_wgh_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("secure_access_door", "Porte d'accès sécurisé", 5, 5, -2, 120, 120, 90.0f, 0.0f, 1.0f, 0.0f,
            "secure_access_door.obj", List.of("secure_access_door.png", "secure_access_door_yellow.png", "secure_access_door_green.png", "secure_access_door_blue.png", "secure_access_door_grey.png", "secure_access_door_black.png", "secure_access_door_hbm_yellow.png", "secure_access_door_white.png", "secure_access_door_orange.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(false, 0.0f, 3.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_garage_move", "door_garage_stop"}, new String[]{null, "door_garage_move", "door_garage_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("sliding_seal_door", "Porte étanche coulissante", 1, 2, 0, 20, 20, 90.0f, 0.5f, 0.0f, 0.0f,
            "sliding_seal_door.obj", List.of("sliding_seal_door.png", "sliding_seal_door_clean.png", "sliding_seal_door_trefoil.png", "sliding_seal_door_white.png", "sliding_seal_door_red.png", "sliding_seal_door_grey.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(false, 0.0f, 0.0f, 0.9f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_seal_open", null, "door_seal_stop"}, new String[]{"door_seal_open", null, "door_seal_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("round_airlock_door", "Porte ronde de sas", 4, 4, -1, 60, 60, 90.0f, 0.0f, 0.0f, 0.5f,
            "round_airlock_door.obj", List.of("round_airlock_door.png", "round_airlock_door_clean.png", "round_airlock_door_green.png", "round_airlock_door_space.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Left", List.of(new Anim(false, 0.0f, 0.0f, 1.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("Right", List.of(new Anim(false, 0.0f, 0.0f, -1.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_garage_move", "door_garage_stop"}, new String[]{null, "door_garage_move", "door_garage_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("cargo_door", "Porte de fret", 3, 3, -1, 60, 60, 90.0f, 0.0f, 0.0f, 0.0f,
            "cargo_door.obj", List.of("cargo_door.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("DoorBot", List.of(new Anim(false, 0.0f, 2.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorTop", List.of(new Anim(false, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.5f, 1.0f, false)))),
            new String[]{null, "door_garage_move", "door_garage_stop"}, new String[]{null, "door_garage_move", "door_garage_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("large_vehicle_door", "Porte de hangar à véhicules", 7, 6, -3, 60, 60, 180.0f, 0.0f, 0.0f, 0.0f,
            "large_vehicle_door.obj", List.of("large_vehicle_door.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Left", List.of(new Anim(false, -3.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("Right", List.of(new Anim(false, 3.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_garage_move", "door_garage_stop"}, new String[]{null, "door_garage_move", "door_garage_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("qe_containment", "Porte de confinement", 3, 3, -1, 160, 160, 90.0f, 0.25f, 0.0f, 0.0f,
            "qe_containment.obj", List.of("qe_containment.png", "qe_containment_trefoil.png", "qe_containment_trefoil_yellow.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(false, 0.0f, 2.25f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_wgh_start", "door_wgh_stop"}, new String[]{null, "door_wgh_start", "door_wgh_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("water_door", "Porte étanche à volant", 3, 3, -1, 60, 60, 180.0f, 0.0f, 0.0f, 0.375f,
            "water_door.obj", List.of("water_door.png", "water_door_clean.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door_Cube.003", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -120.0f, -1.1875f, 0.0f, 0.0f, 0.5f, 1.0f, false))), Map.entry("Bolts", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -120.0f, -1.1875f, 0.0f, 0.0f, 0.5f, 1.0f, false), new Anim(false, -0.4f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.5f, false))), Map.entry("Top", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -120.0f, -1.1875f, 0.0f, 0.0f, 0.5f, 1.0f, false), new Anim(true, 0.0f, 0.0f, 1.0f, 360.0f, 0.40625f, 2.28125f, 0.0f, 0.0f, 0.5f, false))), Map.entry("Bottom", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -120.0f, -1.1875f, 0.0f, 0.0f, 0.5f, 1.0f, false), new Anim(true, 0.0f, 0.0f, 1.0f, 360.0f, 0.40625f, 0.71875f, 0.0f, 0.0f, 0.5f, false)))),
            new String[]{"door_lever", "door_wgh_big_start", "door_wgh_big_stop"}, new String[]{null, "door_wgh_big_start", "door_lever"}, List.of(), 1.0f, 1.0f, null),
        new Decl("transition_seal", "Joint de transition", 26, 24, -12, 480, 480, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 6.0f, 1.0f, null),
        new Decl("transition_seal_half", "Joint de transition (1/2)", 13, 12, -6, 339, 339, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 3.0f, 0.5f, "transition_seal"),
        new Decl("transition_seal_quarter", "Joint de transition (1/4)", 7, 6, -3, 240, 240, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 1.5f, 0.25f, "transition_seal"),
        new Decl("transition_seal_eighth", "Joint de transition (1/8)", 4, 3, -1, 170, 170, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 0.75f, 0.125f, "transition_seal"),
        new Decl("transition_seal_5x5", "Joint de transition", 5, 5, -2, 210, 210, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 1.153846153846154f, 0.19230769230769232f, "transition_seal"),
        new Decl("transition_seal_3x3", "Joint de transition", 3, 3, -1, 163, 163, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 0.6923076923076923f, 0.11538461538461539f, "transition_seal"),
        new Decl("transition_seal_1x1", "Joint de transition", 1, 1, 0, 94, 94, 90.0f, 0.0f, 0.0f, 0.5f,
            "transition_seal.obj", List.of("transition_seal.png"), Map.ofEntries(),
            Map.ofEntries(),
            new String[]{"door_transition_seal", null, null}, new String[]{"door_transition_seal", null, null}, List.of(), 0.6f, 0.038461538461538464f, "transition_seal"),
        new Decl("test_door", "Porte de chambre d'essai", 3, 3, -1, 40, 40, 90.0f, 0.25f, 0.0f, 0.0f,
            "qe_containment.obj", List.of("test_door.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(false, 0.0f, 2.25f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_wgh_start", "door_wgh_stop"}, new String[]{null, "door_wgh_start", "door_wgh_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("blast_shutter", "Volet blindé", 3, 3, -1, 40, 40, 0.0f, 0.0f, 0.0f, 0.34375f,
            "blast_shutter.obj", List.of("blast_shutter.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("plate", List.of(new Anim(false, 0.0f, 3.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{null, "door_garage_move", "door_garage_stop"}, new String[]{null, "door_garage_move", "door_garage_stop"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_1", "Porte de bureau (panneaux)", 1, 2, 0, 30, 30, 0.0f, 0.0f, 0.0f, -0.4f,
            "office_door_1.obj", List.of("office_door_1.png"), Map.ofEntries(Map.entry("Handle", "office_door_1.png")),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.395f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("Handle", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.395f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_1_double", "Double porte de bureau (panneaux)", 2, 2, 0, 30, 30, 0.0f, 0.5f, 0.0f, -0.4f,
            "office_door_1_double.obj", List.of("office_door_1.png"), Map.ofEntries(Map.entry("HandleRight", "office_door_1.png"), Map.entry("HandleLeft", "office_door_1.png")),
            Map.ofEntries(Map.entry("DoorRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("HandleRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("HandleLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_2", "Porte de bureau (vitrée)", 1, 2, 0, 30, 30, 0.0f, 0.0f, 0.0f, -0.4f,
            "office_door_2.obj", List.of("office_door_2.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.395f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_2_double", "Double porte de bureau (vitrée)", 2, 2, 0, 30, 30, 0.0f, 0.5f, 0.0f, -0.4f,
            "office_door_2_double.obj", List.of("office_door_2.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("DoorRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_3", "Porte de bureau (pleine)", 1, 2, 0, 30, 30, 0.0f, 0.0f, 0.0f, -0.4f,
            "office_door_3.obj", List.of("office_door_3.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("Door", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.395f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_3_double", "Double porte de bureau (pleine)", 2, 2, 0, 30, 30, 0.0f, 0.5f, 0.0f, -0.4f,
            "office_door_3_double.obj", List.of("office_door_3.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("DoorRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -0.9f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_1_double_3x3", "Grande double porte de bureau (panneaux)", 3, 3, 0, 30, 30, 0.0f, 1.0f, 0.0f, -0.35f,
            "office_door_1_double_3x3.obj", List.of("office_door_1.png"), Map.ofEntries(Map.entry("HandleRight", "office_door_1.png"), Map.entry("HandleLeft", "office_door_1.png")),
            Map.ofEntries(Map.entry("DoorRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("HandleRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("HandleLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_2_double_3x3", "Grande double porte de bureau (vitrée)", 3, 3, 0, 30, 30, 0.0f, 1.0f, 0.0f, -0.35f,
            "office_door_2_double_3x3.obj", List.of("office_door_2.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("DoorRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null),
        new Decl("office_door_3_double_3x3", "Grande double porte de bureau (pleine)", 3, 3, 0, 30, 30, 0.0f, 1.0f, 0.0f, -0.35f,
            "office_door_3_double_3x3.obj", List.of("office_door_3.png"), Map.ofEntries(),
            Map.ofEntries(Map.entry("DoorRight", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, -90.0f, 1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false))), Map.entry("DoorLeft", List.of(new Anim(true, 0.0f, 1.0f, 0.0f, 90.0f, -1.35f, 0.0f, 0.0f, 0.0f, 1.0f, false)))),
            new String[]{"door_latch", null, null}, new String[]{null, null, "door_latch"}, List.of(), 1.0f, 1.0f, null)
    );

    public static Decl byId(String id) {
        for (Decl d : ALL) if (d.id().equals(id)) return d;
        return null;
    }
}
