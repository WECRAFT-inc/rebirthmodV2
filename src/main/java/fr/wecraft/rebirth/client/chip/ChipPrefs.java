package fr.wecraft.rebirth.client.chip;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/** Réglages personnels de la puce, gardés sur l'ordinateur du joueur : accent, fond, widgets, ne pas déranger. */
final class ChipPrefs {
    private ChipPrefs() {}

    static final int[] ACCENTS = {0x5FD6E6, 0x7FB2FF, 0x9C8CFF, 0xF08AB4, 0xF2B33D, 0x6FE0A0, 0xE6EDF2};
    static final String[] WALL_NAMES = {"Verre", "Nébuleuse", "Aurore", "Braise", "Abysse"};
    /** Couleurs haut et bas de chaque fond (translucides). */
    static final int[][] WALLS = {{0xC00D1820, 0xD0070D12}, {0xC0241A3E, 0xC80A0E22}, {0xC00E3036, 0xC80A1420}, {0xC03A1C18, 0xC8120A10}, {0xC00A2440, 0xC8050A16}};
    static final String[] WIDGETS = {"clock", "bank", "msg", "gps", "alert", "feed"};
    static final String[] WIDGET_NAMES = {"Horloge et quart", "Solde", "Messages", "GPS", "Alertes", "Fil"};

    static int accent, wall;
    static boolean dnd;
    /** Musique des publications du fil coupée. */
    static boolean mute;
    static final Set<String> hidden = new LinkedHashSet<>();
    private static boolean loaded;

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("rebirth-puce.json"); }

    static void load() {
        if (loaded) return;
        loaded = true;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            accent = Math.floorMod(o.get("accent").getAsInt(), ACCENTS.length);
            wall = Math.floorMod(o.get("wall").getAsInt(), WALLS.length);
            dnd = o.get("dnd").getAsBoolean();
            mute = o.has("mute") && o.get("mute").getAsBoolean();
            hidden.clear();
            for (JsonElement e : o.getAsJsonArray("hidden")) hidden.add(e.getAsString());
        } catch (Exception ignored) {}
        ChipUi.accent(ACCENTS[accent]);
    }

    static void save() {
        ChipUi.accent(ACCENTS[accent]);
        JsonObject o = new JsonObject();
        o.addProperty("accent", accent); o.addProperty("wall", wall); o.addProperty("dnd", dnd); o.addProperty("mute", mute);
        JsonArray h = new JsonArray();
        hidden.forEach(h::add);
        o.add("hidden", h);
        try { Files.writeString(file(), o.toString()); } catch (Exception ignored) {}
    }
}
