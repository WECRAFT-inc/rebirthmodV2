package fr.wecraft.rebirth.display;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Toiles suspendues : dessins disponibles (générés depuis meridian/site/branding.js, voir tools/render_brand.py). */
public final class HangingDesigns {
    private HangingDesigns() {}

    /** w, h en blocs ; texture relative au domaine rebirth. */
    public record Design(String id, String family, int w, int h, String texture) {}

    public static final List<Design> ALL = List.of(
            new Design("meridian_pointe_2", "meridian_pointe", 1, 2, "textures/hanging/meridian_pointe_2.png"),
            new Design("meridian_pointe_3", "meridian_pointe", 1, 3, "textures/hanging/meridian_pointe_3.png"),
            new Design("meridian_pointe_4", "meridian_pointe", 2, 4, "textures/hanging/meridian_pointe_4.png"),
            new Design("meridian_pointe_5", "meridian_pointe", 2, 5, "textures/hanging/meridian_pointe_5.png"),
            new Design("meridian_pointe_7", "meridian_pointe", 3, 7, "textures/hanging/meridian_pointe_7.png"),
            new Design("meridian_pointe_9", "meridian_pointe", 3, 9, "textures/hanging/meridian_pointe_9.png"),
            new Design("meridian_oriflamme_2", "meridian_oriflamme", 1, 2, "textures/painting/meridian_oriflamme_2.png"),
            new Design("meridian_oriflamme_3", "meridian_oriflamme", 1, 3, "textures/painting/meridian_oriflamme_3.png"),
            new Design("meridian_oriflamme_4", "meridian_oriflamme", 2, 4, "textures/painting/meridian_oriflamme_4.png"),
            new Design("meridian_oriflamme_5", "meridian_oriflamme", 2, 5, "textures/painting/meridian_oriflamme_5.png"),
            new Design("meridian_oriflamme_7", "meridian_oriflamme", 3, 7, "textures/painting/meridian_oriflamme_7.png"),
            new Design("meridian_oriflamme_9", "meridian_oriflamme", 3, 9, "textures/painting/meridian_oriflamme_9.png"),
            new Design("meridian_ecusson_1", "meridian_ecusson", 1, 1, "textures/painting/meridian_ecusson_1.png"),
            new Design("meridian_ecusson_2", "meridian_ecusson", 2, 2, "textures/painting/meridian_ecusson_2.png"),
            new Design("meridian_ecusson_3", "meridian_ecusson", 3, 3, "textures/painting/meridian_ecusson_3.png"),
            new Design("meridian_ecusson_4", "meridian_ecusson", 4, 4, "textures/painting/meridian_ecusson_4.png"),
            new Design("meridian_banniere_1", "meridian_banniere", 3, 1, "textures/painting/meridian_banniere_1.png"),
            new Design("meridian_banniere_2", "meridian_banniere", 6, 2, "textures/painting/meridian_banniere_2.png"),
            new Design("meridian_banniere_3", "meridian_banniere", 9, 3, "textures/painting/meridian_banniere_3.png"),
            new Design("meridian_banniere_4", "meridian_banniere", 12, 4, "textures/painting/meridian_banniere_4.png"),
            new Design("meridian_banniere_5", "meridian_banniere", 15, 5, "textures/painting/meridian_banniere_5.png"),
            new Design("meridian_logo_1", "meridian_logo", 3, 1, "textures/painting/meridian_logo_1.png"),
            new Design("meridian_logo_clair_1", "meridian_logo_clair", 3, 1, "textures/painting/meridian_logo_clair_1.png"),
            new Design("meridian_logo_2", "meridian_logo", 6, 2, "textures/painting/meridian_logo_2.png"),
            new Design("meridian_logo_clair_2", "meridian_logo_clair", 6, 2, "textures/painting/meridian_logo_clair_2.png"),
            new Design("meridian_logo_3", "meridian_logo", 9, 3, "textures/painting/meridian_logo_3.png"),
            new Design("meridian_logo_clair_3", "meridian_logo_clair", 9, 3, "textures/painting/meridian_logo_clair_3.png"),
            new Design("meridian_vertical_1", "meridian_vertical", 1, 1, "textures/painting/meridian_vertical_1.png"),
            new Design("meridian_vertical_2", "meridian_vertical", 2, 2, "textures/painting/meridian_vertical_2.png"),
            new Design("meridian_vertical_3", "meridian_vertical", 3, 3, "textures/painting/meridian_vertical_3.png"),
            new Design("meridian_vertical_4", "meridian_vertical", 4, 4, "textures/painting/meridian_vertical_4.png"),
            new Design("meridian_monogramme_1", "meridian_monogramme", 1, 1, "textures/painting/meridian_monogramme_1.png"),
            new Design("meridian_monogramme_2", "meridian_monogramme", 2, 2, "textures/painting/meridian_monogramme_2.png"),
            new Design("meridian_monogramme_3", "meridian_monogramme", 3, 3, "textures/painting/meridian_monogramme_3.png"),
            new Design("oriflamme_pointe_2", "oriflamme_pointe", 1, 2, "textures/hanging/oriflamme_pointe_2.png"),
            new Design("oriflamme_pointe_3", "oriflamme_pointe", 1, 3, "textures/hanging/oriflamme_pointe_3.png"),
            new Design("oriflamme_pointe_4", "oriflamme_pointe", 2, 4, "textures/hanging/oriflamme_pointe_4.png"),
            new Design("oriflamme_pointe_5", "oriflamme_pointe", 2, 5, "textures/hanging/oriflamme_pointe_5.png"),
            new Design("oriflamme_pointe_7", "oriflamme_pointe", 3, 7, "textures/hanging/oriflamme_pointe_7.png"),
            new Design("oriflamme_pointe_9", "oriflamme_pointe", 3, 9, "textures/hanging/oriflamme_pointe_9.png"),
            new Design("oriflamme_2", "oriflamme", 1, 2, "textures/painting/oriflamme_2.png"),
            new Design("oriflamme_3", "oriflamme", 1, 3, "textures/painting/oriflamme_3.png"),
            new Design("oriflamme_4", "oriflamme", 2, 4, "textures/painting/oriflamme_4.png"),
            new Design("oriflamme_5", "oriflamme", 2, 5, "textures/painting/oriflamme_5.png"),
            new Design("oriflamme_7", "oriflamme", 3, 7, "textures/painting/oriflamme_7.png"),
            new Design("oriflamme_9", "oriflamme", 3, 9, "textures/painting/oriflamme_9.png"),
            new Design("ecusson_mission_1", "ecusson_mission", 1, 1, "textures/painting/ecusson_mission_1.png"),
            new Design("ecusson_mission_2", "ecusson_mission", 2, 2, "textures/painting/ecusson_mission_2.png"),
            new Design("ecusson_mission_3", "ecusson_mission", 3, 3, "textures/painting/ecusson_mission_3.png"),
            new Design("ecusson_mission_4", "ecusson_mission", 4, 4, "textures/painting/ecusson_mission_4.png"),
            new Design("banniere_mission_1", "banniere_mission", 3, 1, "textures/painting/banniere_mission_1.png"),
            new Design("banniere_mission_2", "banniere_mission", 6, 2, "textures/painting/banniere_mission_2.png"),
            new Design("banniere_mission_3", "banniere_mission", 9, 3, "textures/painting/banniere_mission_3.png"),
            new Design("banniere_mission_4", "banniere_mission", 12, 4, "textures/painting/banniere_mission_4.png"),
            new Design("banniere_mission_5", "banniere_mission", 15, 5, "textures/painting/banniere_mission_5.png"),
            new Design("alterra_1", "alterra", 3, 1, "textures/painting/alterra_1.png"),
            new Design("alterra_clair_1", "alterra_clair", 3, 1, "textures/painting/alterra_clair_1.png"),
            new Design("alterra_2", "alterra", 6, 2, "textures/painting/alterra_2.png"),
            new Design("alterra_clair_2", "alterra_clair", 6, 2, "textures/painting/alterra_clair_2.png"),
            new Design("alterra_3", "alterra", 9, 3, "textures/painting/alterra_3.png"),
            new Design("alterra_clair_3", "alterra_clair", 9, 3, "textures/painting/alterra_clair_3.png"),
            new Design("alterra_vertical_1", "alterra_vertical", 1, 1, "textures/painting/alterra_vertical_1.png"),
            new Design("alterra_vertical_2", "alterra_vertical", 2, 2, "textures/painting/alterra_vertical_2.png"),
            new Design("alterra_vertical_3", "alterra_vertical", 3, 3, "textures/painting/alterra_vertical_3.png"),
            new Design("alterra_vertical_4", "alterra_vertical", 4, 4, "textures/painting/alterra_vertical_4.png"),
            new Design("alterra_monogramme_1", "alterra_monogramme", 1, 1, "textures/painting/alterra_monogramme_1.png"),
            new Design("alterra_monogramme_2", "alterra_monogramme", 2, 2, "textures/painting/alterra_monogramme_2.png"),
            new Design("alterra_monogramme_3", "alterra_monogramme", 3, 3, "textures/painting/alterra_monogramme_3.png"),
            new Design("service_commandement_1", "service_commandement", 1, 1, "textures/painting/service_commandement_1.png"),
            new Design("service_commandement_2", "service_commandement", 2, 2, "textures/painting/service_commandement_2.png"),
            new Design("service_ingenierie_1", "service_ingenierie", 1, 1, "textures/painting/service_ingenierie_1.png"),
            new Design("service_ingenierie_2", "service_ingenierie", 2, 2, "textures/painting/service_ingenierie_2.png"),
            new Design("service_medical_1", "service_medical", 1, 1, "textures/painting/service_medical_1.png"),
            new Design("service_medical_2", "service_medical", 2, 2, "textures/painting/service_medical_2.png"),
            new Design("service_pilotage_1", "service_pilotage", 1, 1, "textures/painting/service_pilotage_1.png"),
            new Design("service_pilotage_2", "service_pilotage", 2, 2, "textures/painting/service_pilotage_2.png"),
            new Design("service_exploration_1", "service_exploration", 1, 1, "textures/painting/service_exploration_1.png"),
            new Design("service_exploration_2", "service_exploration", 2, 2, "textures/painting/service_exploration_2.png"),
            new Design("service_securite_1", "service_securite", 1, 1, "textures/painting/service_securite_1.png"),
            new Design("service_securite_2", "service_securite", 2, 2, "textures/painting/service_securite_2.png"),
            new Design("service_colons_1", "service_colons", 1, 1, "textures/painting/service_colons_1.png"),
            new Design("service_colons_2", "service_colons", 2, 2, "textures/painting/service_colons_2.png"),
            new Design("service_sciences_1", "service_sciences", 1, 1, "textures/painting/service_sciences_1.png"),
            new Design("service_sciences_2", "service_sciences", 2, 2, "textures/painting/service_sciences_2.png"),
            new Design("service_recherche_1", "service_recherche", 1, 1, "textures/painting/service_recherche_1.png"),
            new Design("service_recherche_2", "service_recherche", 2, 2, "textures/painting/service_recherche_2.png"),
            new Design("service_intendance_1", "service_intendance", 1, 1, "textures/painting/service_intendance_1.png"),
            new Design("service_intendance_2", "service_intendance", 2, 2, "textures/painting/service_intendance_2.png"),
            new Design("service_communications_1", "service_communications", 1, 1, "textures/painting/service_communications_1.png"),
            new Design("service_communications_2", "service_communications", 2, 2, "textures/painting/service_communications_2.png"),
            new Design("service_administration_1", "service_administration", 1, 1, "textures/painting/service_administration_1.png"),
            new Design("service_administration_2", "service_administration", 2, 2, "textures/painting/service_administration_2.png"),
            new Design("service_secours_1", "service_secours", 1, 1, "textures/painting/service_secours_1.png"),
            new Design("service_secours_2", "service_secours", 2, 2, "textures/painting/service_secours_2.png"),
            new Design("service_travaux_1", "service_travaux", 1, 1, "textures/painting/service_travaux_1.png"),
            new Design("service_travaux_2", "service_travaux", 2, 2, "textures/painting/service_travaux_2.png"));

    private static final Map<String, Design> BY_ID = new LinkedHashMap<>();
    static { for (Design d : ALL) BY_ID.put(d.id(), d); }

    public static Design get(String id) { return BY_ID.get(id); }

    public static String first() { return ALL.get(0).id(); }

    /** Taille suivante de la même famille (ou précédente). */
    public static String nextSize(String id, boolean back) {
        Design d = get(id);
        if (d == null) return first();
        List<Design> same = new ArrayList<>();
        for (Design x : ALL) if (x.family().equals(d.family())) same.add(x);
        int i = same.indexOf(d);
        return same.get(Math.floorMod(i + (back ? -1 : 1), same.size())).id();
    }

    /** Famille suivante (premier format de cette famille). */
    public static String nextFamily(String id) {
        Design d = get(id);
        if (d == null) return first();
        List<String> fams = new ArrayList<>();
        for (Design x : ALL) if (!fams.contains(x.family())) fams.add(x.family());
        String f = fams.get((fams.indexOf(d.family()) + 1) % fams.size());
        for (Design x : ALL) if (x.family().equals(f)) return x.id();
        return first();
    }
}
