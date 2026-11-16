package fr.wecraft.rebirth.nav;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.space.Hyperspace;

/** Pont navigation ↔ ordinateur de bord Meridian (état envoyé, ordres reçus). */
public final class MeridianNav {
    private static volatile boolean dirty = true;

    private static MeridianLink link() {
        MeridianService s = MeridianService.get();
        return s == null ? null : s.link();
    }

    /** Quelque chose a changé : renvoyer l'état de navigation au plus tôt. */
    public static void changed() {
        dirty = true;
        flush();
    }

    public static void event(String who, String text) {
        MeridianLink l = link();
        if (l != null) l.event(who, text, "nav");
    }

    /** Envoie l'état de navigation si nécessaire (appelé aussi à chaque télémétrie). */
    public static void flush() {
        MeridianLink l = link();
        if (l == null || !dirty || Navigation.server() == null) return;
        dirty = false;
        l.send(state());
    }

    public static void markDirty() {
        dirty = true;
    }

    /** { type:"nav", system, fuel, fuelMode, jump:{to,seconds,elapsedMs}|null, comlinks:[…] } */
    public static JsonObject state() {
        JsonObject o = new JsonObject();
        o.addProperty("type", "nav");
        NavCatalog.StarSystem s = Navigation.currentSystem();
        o.addProperty("system", s == null ? null : s.id);
        o.addProperty("fuel", Math.round(Navigation.fuel() * 1000) / 1000.0);
        o.addProperty("fuelMode", Navigation.fuelMode());
        o.addProperty("tanks", Navigation.tankCount());
        if (Navigation.jumping()) {
            JsonObject j = new JsonObject();
            j.addProperty("to", Navigation.jumpTarget());
            j.addProperty("seconds", Navigation.jumpSeconds());
            j.addProperty("elapsedMs", Navigation.server() == null ? 0 : Hyperspace.elapsedMillis(Navigation.server()));
            o.add("jump", j);
        }
        o.add("comlinks", comlinks());
        return o;
    }

    public static JsonArray comlinks() {
        JsonArray a = new JsonArray();
        for (NavState.ComLinkInfo c : Navigation.comlinks().values()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", c.id);
            j.addProperty("name", c.name);
            j.addProperty("dim", c.dimension);
            j.addProperty("x", Math.round(c.x * 10) / 10.0);
            j.addProperty("y", Math.round(c.y * 10) / 10.0);
            j.addProperty("z", Math.round(c.z * 10) / 10.0);
            j.addProperty("seen", c.lastSeen);
            j.addProperty("shuttle", c.onSubLevel);
            a.add(j);
        }
        return a;
    }

    /** Ordres de navigation reçus du Meridian. Renvoie une erreur, ou null. Exécuté sur le fil serveur. */
    public static String command(JsonObject c) {
        String type = c.get("type").getAsString();
        String by = str(c, "by") == null ? "MERIDIAN" : str(c, "by");
        String err = null;
        switch (type) {
            case "nav.jump" -> err = Navigation.jump(str(c, "system"), by);
            case "nav.force" -> {
                Integer seconds = c.has("seconds") && !c.get("seconds").isJsonNull() ? Math.max(1, c.get("seconds").getAsInt()) : null;
                String d = str(c, "direction");
                net.minecraft.core.Direction dir = d == null || d.isEmpty() ? null : net.minecraft.core.Direction.byName(d);
                err = Navigation.forceJump(str(c, "system"), seconds, dir, by);
            }
            case "nav.set" -> {
                String id = str(c, "system");
                if (Navigation.catalog().system(id) == null) err = "Système inconnu : " + id;
                else Navigation.setSystem(id);
            }
            case "nav.fuel" -> {
                if ("manual".equals(str(c, "mode"))) Navigation.setFuelManual(Math.max(0, c.get("value").getAsDouble()));
                else Navigation.setFuelFromTanks();
            }
            case "nav.catalog" -> {
                NavCatalog cat = NavCatalog.parse(c.get("catalog").toString());
                if (cat.systems == null || cat.systems.isEmpty()) err = "Catalogue vide.";
                else Navigation.setCatalog(cat, true);
            }
            case "comlink.rename" -> Navigation.renameComLink(str(c, "id"), str(c, "name") == null ? "" : str(c, "name"));
            case "comlink.delete" -> Navigation.removeComLink(str(c, "id"));
            default -> err = "Commande inconnue : " + type;
        }
        changed(); // le Meridian se recale sur l'état réel, même après un refus
        return err;
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null;
    }

    private MeridianNav() {}
}
