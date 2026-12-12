package fr.wecraft.rebirth.nav;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import fr.wecraft.rebirth.RebirthMod;

/**
 * Catalogue de navigation : systèmes planétaires (coordonnées galactiques en années-lumière), planètes
 * (position dans l'espace autour du vaisseau, taille, apparence, dimension, environnement, fiche d'infos)
 * et champs de météorites. Même format JSON que le Meridian (meridian/shared/nav-default.json).
 */
public final class NavCatalog {
    public static final String DEFAULT_RESOURCE = "/data/rebirth/nav/default.json";
    public static final String RETHIUM_DIMENSION = "rebirth:rethium";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public int version = 1;
    public Jump jump = new Jump();
    public Ship ship = new Ship();
    public String start = "sol";
    public List<StarSystem> systems = new ArrayList<>();

    public static final class Jump {
        /** Distance maximale d'un saut (al), quel que soit le carburant. */
        public double maxLy = 12;
        /** Antimatière consommée par année-lumière (g). */
        public double fuelPerLy = 0.5;
        /** Durée d'un saut : base + par al, plafonnée (événement en sessions de 3 h 30 : ~25 min pour 10 al). */
        public double baseSeconds = 300;
        public double secondsPerLy = 120;
        public double maxSeconds = 3600;
    }

    public static final class Ship {
        public double x = 0, y = 100, z = 0;
        /** Meridian mobile : vitesse de croisière (blocs/s). */
        public double cruise = 40;
    }

    public static final class StarSystem {
        public String id, name, star, color, description;
        public double x, y;
        public List<Planet> planets = new ArrayList<>();
        public List<Field> fields = new ArrayList<>();
        /** Étoile(s) du système : pas de dimension, mortelles de près. */
        public List<Sun> suns = new ArrayList<>();
    }

    public static final class Sun {
        public String name = "Étoile", color = "#fff0c0";
        public double[] pos = {0, 100, 0};
        public double size = 1500;

        public double x() { return pos[0]; }
        public double y() { return pos.length > 1 ? pos[1] : 100; }
        public double z() { return pos.length > 2 ? pos[2] : 0; }
    }

    public static final class Planet {
        public String id, name, style = "rocky_grey", atmosphere = "#aaccff", dimension = RETHIUM_DIMENSION;
        /** Centre dans l'espace (coordonnées monde de la dimension du vaisseau). */
        public double[] pos = {0, 100, 0};
        public double size = 160;
        public double spin = 0.4;
        /** Orbite autour d'une étoile (null = position fixe). */
        @Nullable
        public Orbit orbit;
        public boolean rethium = true;
        public boolean ring;
        @Nullable
        public Env env;
        public List<Info> info = new ArrayList<>();

        public double x() { return pos[0]; }
        public double y() { return pos[1]; }
        public double z() { return pos[2]; }

        /** Position dans le système à l'instant t (secondes de jeu). */
        public double[] posAt(double t) {
            return orbit == null ? pos : orbit.at(t);
        }
    }

    /**
     * Orbite circulaire légèrement inclinée : lente mais visible (la Terre fait un tour en 48 h de jeu réel par défaut).
     * Même calcul côté serveur (portails) et client (rendu) à partir du temps de jeu partagé.
     */
    public static final class Orbit {
        public double[] center = {0, 100, 0};
        public double radius = 1000, periodHours = 48, phase = 0, incl = 0;

        public double angleDeg(double t) {
            return phase + 360.0 * t / Math.max(0.01, periodHours * 3600.0);
        }

        public double[] at(double t) {
            return at(center[0], center[1], center[2], radius, periodHours, phase, incl, t);
        }

        public static double[] at(double cx, double cy, double cz, double radius, double periodHours, double phase, double incl, double t) {
            double a = Math.toRadians(phase + 360.0 * t / Math.max(0.01, periodHours * 3600.0)), i = Math.toRadians(incl);
            return new double[] {cx + radius * Math.cos(a), cy + radius * Math.sin(a) * Math.sin(i), cz + radius * Math.sin(a) * Math.cos(i)};
        }
    }

    public static final class Env {
        public double g = 1.0;
        /** Température de surface (°C). */
        public double t = 15;
        /** Pressions partielles (kPa) par formule : O2, N2, CO2, H2, CH4, NH3. */
        public Map<String, Double> atm = new LinkedHashMap<>();
    }

    public static final class Info {
        public String k, v;
        /** Visible sur la carte par l'équipage (sinon réservé aux admins). */
        public boolean show = true;
    }

    public static final class Field {
        public String id, name, density = "moyenne";
        /** Centre (x, z) dans l'espace. */
        public double[] pos = {0, 0};
        public double radius = 200;
        public boolean show = true;
    }

    // ------------------------------------------------------------------ accès

    @Nullable
    public StarSystem system(@Nullable String id) {
        if (id == null) return null;
        for (StarSystem s : systems) if (s.id.equals(id)) return s;
        return null;
    }

    @Nullable
    public Planet planet(String id) {
        for (StarSystem s : systems) for (Planet p : s.planets) if (p.id.equals(id)) return p;
        return null;
    }

    /** Première planète (tous systèmes confondus) menant à cette dimension et portant un environnement. */
    @Nullable
    public Planet planetForDimension(String dimension) {
        for (StarSystem s : systems) for (Planet p : s.planets) if (dimension.equals(p.dimension) && p.env != null) return p;
        return null;
    }

    /**
     * Met les planètes en orbite autour de l'étoile la plus proche en conservant leur position actuelle (au temps t).
     * echelle : distances rapportées pour qu'une « unité astronomique » (la Terre, sinon l'orbite médiane) prenne
     * 30 min à la vitesse de croisière ; périodes en loi de Kepler (48 h pour 1 UA). Renvoie le nombre de planètes.
     */
    public int addOrbits(double t, boolean echelle) {
        int n = 0;
        double au = Math.max(1, ship.cruise) * 1800.0;
        for (StarSystem s : systems) {
            if (s.suns == null || s.suns.isEmpty() || s.planets.isEmpty()) continue;
            java.util.List<Double> radii = new ArrayList<>();
            Planet earth = null;
            for (Planet p : s.planets) {
                Sun c = nearestSun(s, p.pos);
                radii.add(Math.hypot(p.pos[0] - c.x(), p.pos[2] - c.z()));
                if ("terre".equals(p.id) || "earth".equals(p.id)) earth = p;
            }
            java.util.Collections.sort(radii);
            double ref = earth != null ? Math.hypot(earth.pos[0] - nearestSun(s, earth.pos).x(), earth.pos[2] - nearestSun(s, earth.pos).z())
                    : radii.get(radii.size() / 2);
            double k = echelle && ref > 1 ? au / ref : 1;
            for (Planet p : s.planets) {
                Sun c = nearestSun(s, p.pos);
                double dx = p.pos[0] - c.x(), dy = p.pos[1] - c.y(), dz = p.pos[2] - c.z();
                double r = Math.hypot(dx, dz) * k;
                Orbit o = new Orbit();
                o.center = new double[] {c.x(), c.y(), c.z()};
                o.radius = Math.max(c.size, r);
                o.periodHours = 48 * Math.pow(o.radius / au, 1.5);
                o.incl = Math.toDegrees(Math.atan2(dy, Math.max(1, Math.hypot(dx, dz)))) * 0.5;
                double ang = Math.toDegrees(Math.atan2(dz, dx));
                o.phase = ang - 360.0 * t / (o.periodHours * 3600.0);
                p.orbit = o;
                p.pos = o.at(t);
                n++;
            }
        }
        return n;
    }

    private static Sun nearestSun(StarSystem s, double[] pos) {
        Sun best = s.suns.get(0);
        double bd = Double.MAX_VALUE;
        for (Sun sun : s.suns) {
            double d = Math.hypot(pos[0] - sun.x(), pos[2] - sun.z());
            if (d < bd) { bd = d; best = sun; }
        }
        return best;
    }

    public static double distanceLy(StarSystem a, StarSystem b) {
        return Math.hypot(a.x - b.x, a.y - b.y);
    }

    // ------------------------------------------------------------------ JSON

    public static NavCatalog parse(String json) {
        NavCatalog c = GSON.fromJson(json, NavCatalog.class);
        if (c == null) throw new IllegalArgumentException("Catalogue vide");
        c.sanitize();
        return c;
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public NavCatalog copy() {
        return parse(toJson());
    }

    /** Complète les champs manquants (catalogue édité à la main ou par le site). */
    void sanitize() {
        if (jump == null) jump = new Jump();
        // Anciennes règles de test (30 s + 6 s/al) : passage aux durées de l'événement
        if (jump.baseSeconds == 30 && jump.secondsPerLy == 6) { jump.baseSeconds = 300; jump.secondsPerLy = 120; }
        if (jump.maxSeconds <= 0) jump.maxSeconds = 3600;
        if (ship == null) ship = new Ship();
        if (systems == null) systems = new ArrayList<>();
        for (StarSystem s : systems) {
            if (s.planets == null) s.planets = new ArrayList<>();
            if (s.fields == null) s.fields = new ArrayList<>();
            if (s.name == null) s.name = s.id;
            for (Planet p : s.planets) {
                if (p.pos == null || p.pos.length < 3) p.pos = new double[] {0, 100, 0};
                if (p.info == null) p.info = new ArrayList<>();
                if (p.name == null) p.name = p.id;
                if (p.dimension == null || p.dimension.isBlank()) p.dimension = RETHIUM_DIMENSION;
                p.rethium = RETHIUM_DIMENSION.equals(p.dimension);
                p.size = Math.max(16, Math.min(8192, p.size));
                if (p.env != null && p.env.atm == null) p.env.atm = new LinkedHashMap<>();
            }
            for (Field f : s.fields) if (f.pos == null || f.pos.length < 2) f.pos = new double[] {0, 0};
        }
        if (system(start) == null && !systems.isEmpty()) start = systems.get(0).id;
    }

    public static NavCatalog loadDefault() {
        try (Reader r = new InputStreamReader(NavCatalog.class.getResourceAsStream(DEFAULT_RESOURCE), StandardCharsets.UTF_8)) {
            NavCatalog c = GSON.fromJson(r, NavCatalog.class);
            c.sanitize();
            return c;
        } catch (Exception e) {
            RebirthMod.LOGGER.error("Catalogue de navigation par défaut illisible", e);
            return new NavCatalog();
        }
    }
}
