package fr.wecraft.rebirth.meridian;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config serveur, propre à chaque monde : saves/<monde>/serverconfig/rebirth-server.toml */
public final class MeridianConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.ConfigValue<String> URL;
    public static final ModConfigSpec.ConfigValue<String> TOKEN;
    public static final ModConfigSpec.IntValue DECK_HEIGHT;
    public static final ModConfigSpec.IntValue TELEMETRY_TICKS;
    public static final ModConfigSpec.BooleanValue UPDATE_ENABLED, UPDATE_CLIENTS;
    public static final ModConfigSpec.ConfigValue<String> UPDATE_REPO, UPDATE_TOKEN;
    public static final ModConfigSpec.IntValue UPDATE_MINUTES;
    public static final ModConfigSpec SPEC;

    static {
        B.comment("Liaison avec l'ordinateur de bord Meridian (site de contrôle du vaisseau)").push("meridian");
        ENABLED = B.comment("Activer la liaison").define("enabled", true);
        URL = B.comment("Adresse du Worker, ex. https://rebirthproject.<compte>.workers.dev").define("url", "");
        TOKEN = B.comment("MOD_TOKEN du Worker. Ne jamais le partager.").define("token", "");
        DECK_HEIGHT = B.comment("Hauteur d'un pont en blocs : un compartiment appartient au pont qui contient son point le plus bas").defineInRange("deckHeight", 16, 4, 64);
        TELEMETRY_TICKS = B.comment("Intervalle d'envoi de la télémétrie, en ticks (20 = 1 s)").defineInRange("telemetryTicks", 20, 10, 200);
        B.pop();
        B.comment("Mise à jour automatique du mod (serveur, puis joueurs à la connexion)").push("autoUpdate");
        UPDATE_ENABLED = B.comment("Le serveur télécharge la dernière version publiée ; elle s'installe au prochain redémarrage").define("enabled", true);
        UPDATE_REPO = B.comment("Dépôt GitHub des versions (releases)").define("repo", "WECRAFT-inc/rebirthmodV2");
        UPDATE_TOKEN = B.comment("Jeton GitHub en lecture seule (obligatoire si le dépôt est privé). Ne jamais le partager.").define("githubToken", "");
        UPDATE_MINUTES = B.comment("Vérification toutes les N minutes").defineInRange("checkMinutes", 30, 5, 1440);
        UPDATE_CLIENTS = B.comment("Envoyer la version du serveur aux joueurs dont le mod est différent (installée à leur prochain lancement)").define("updateClients", true);
        B.pop();
        SPEC = B.build();
    }

    public static boolean configured() {
        return ENABLED.get() && !URL.get().isBlank() && !TOKEN.get().isBlank();
    }

    private MeridianConfig() {}
}
