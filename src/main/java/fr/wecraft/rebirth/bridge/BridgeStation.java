package fr.wecraft.rebirth.bridge;

/** Les postes de la passerelle du Meridian. */
public enum BridgeStation {
    COMMAND("Fauteuil du commandant", "Assis : état du vaisseau, cible, alerte. Clic : s'asseoir."),
    NAVIGATION("Poste d'astrogation", "Choisit une cible dans le système et engage le pilote automatique."),
    ENGINES("Poste des machines", "Poussée par crans, marche arrière, arrêt d'urgence ; état des moteurs."),
    SENSORS("Poste des capteurs", "Astres, étoiles et champs de débris : distance et relèvement depuis la proue."),
    COMMS("Poste des communications", "Annonces à tout l'équipage (texte libre ou messages types)."),
    TACTICAL("Poste d'alerte", "Condition verte, jaune ou rouge pour tout le vaisseau."),
    HOLOTABLE("Table holographique", "Projection du système en cours, vaisseau compris. Clic : zoom.");

    public final String label, help;

    BridgeStation(String label, String help) {
        this.label = label;
        this.help = help;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
}
