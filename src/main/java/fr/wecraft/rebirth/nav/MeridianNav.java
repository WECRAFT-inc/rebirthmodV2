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
    private static long lastSent;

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
        if (l == null || Navigation.server() == null) return;
        long ms = System.currentTimeMillis();
        // Le vaisseau avance et les planètes tournent : position rafraîchie au moins toutes les 15 s (5 s en mouvement)
        if (!dirty && ms - lastSent < (Math.abs(ShipMotion.speed()) > 0.01 || Math.abs(ShipMotion.yawRate()) > 1e-4 ? 5000 : 15000)) return;
        dirty = false;
        lastSent = ms;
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
        JsonArray vu = new JsonArray(); Navigation.visited().forEach(vu::add); o.add("visited", vu);
        JsonObject an = new JsonObject(); Navigation.analyses().forEach(an::addProperty); o.add("analyses", an);
        JsonObject de = new JsonObject(); Navigation.decrets().forEach(de::addProperty); o.add("decrets", de);
        JsonObject co = new JsonObject(); Navigation.colonies().forEach((k, t) -> { JsonObject j = new JsonObject(); j.addProperty("nom", t.getString("nom")); j.addProperty("jour", t.getLong("jour")); j.addProperty("ouverte", t.getBoolean("ouverte")); co.add(k, j); }); o.add("colonies", co); o.add("depart", Depart.etat());
        o.addProperty("tanks", Navigation.tankCount());
        if (Navigation.jumping()) {
            JsonObject j = new JsonObject();
            j.addProperty("to", Navigation.jumpShown());
            j.addProperty("seconds", Navigation.jumpSeconds());
            j.addProperty("elapsedMs", Navigation.server() == null ? 0 : Hyperspace.elapsedMillis(Navigation.server()));
            o.add("jump", j);
        }
        JsonObject call = JumpCall.state(Navigation.server());
        if (call != null) o.add("call", call);
        o.add("comlinks", comlinks());
        // Position réelle du vaisseau dans le repère du système (cartes de la console) et horloge des orbites
        net.minecraft.world.phys.Vec3 sp = ShipMotion.shipPos(), f = ShipFrame.rotY(ShipMotion.forward(), ShipMotion.yaw());
        JsonObject ship = new JsonObject();
        ship.addProperty("x", Math.round(sp.x));
        ship.addProperty("y", Math.round(sp.y));
        ship.addProperty("z", Math.round(sp.z));
        ship.addProperty("yaw", Math.round(Math.toDegrees(Math.atan2(f.x, -f.z)) * 10) / 10.0);
        ship.addProperty("speed", Math.round(ShipMotion.speed() * 10) / 10.0);
        o.add("ship", ship);
        o.addProperty("t", Math.round(Navigation.time() * 10) / 10.0);
        o.addProperty("tf", NavClock.factor);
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
            case "nav.call.now" -> err = JumpCall.now(Navigation.server(), by);
            case "nav.call.cancel" -> err = JumpCall.cancel(Navigation.server(), by);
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
            case "nav.depart" -> err = Depart.commande(str(c, "op") == null ? "" : str(c, "op"), c.has("minutes") && !c.get("minutes").isJsonNull() ? c.get("minutes").getAsDouble() : 0, str(c, "vers"), by);
            case "nav.analyse" -> { String id = str(c, "planet"); if (c.has("on") && !c.get("on").getAsBoolean()) Navigation.oublier(id == null ? "" : id); else if (id != null) Navigation.analyser(id, by); }
            case "nav.decret" -> { String id = str(c, "planet"); if (id == null) err = "Monde inconnu."; else if (c.has("on") && !c.get("on").getAsBoolean()) Navigation.revoquer(id); else err = fr.wecraft.rebirth.monde.CoeurItem.decreter(Navigation.server(), id, by, str(c, "to") == null ? "" : str(c, "to")); }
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
