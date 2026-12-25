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
    /** But du voyage : mis en valeur sur la carte. */
    @Nullable public String goal;
    /** Couloirs sans Rethium entre systèmes, par paires d'identifiants : un saut en suit un. Vide : seule la distance compte. */
    public List<List<String>> routes = new ArrayList<>();
    public List<StarSystem> systems = new ArrayList<>();

    public static final class Jump {
        /** Distance maximale d'un saut (al), quel que soit le carburant. */
        public double maxLy = 12;
        /** Matière noire consommée par année-lumière (g). */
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
        /** Place sur la carte des sauts (al) ; real : distance vraie au Soleil. */
        public double x, y, real;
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
        /** Ce qu'on y gagne et ce qu'on y laisse (mondes où l'on peut se poser). */
        @Nullable public Fiche fiche;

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

    public static final class Fiche { public String titre = "", prix = "", abonde = "", manque = ""; public int note; public boolean vie; }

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

    /** Reprend du catalogue d'origine les mondes qui ont désormais leur propre sol, sans toucher au reste (systèmes ajoutés, orbites, règles de saut). */
    public int adoptWorlds(NavCatalog def) {
        int n = 0;
        for (StarSystem s : systems) for (Planet p : s.planets) {
            Planet d = def.planet(p.id);
            if (d == null || d.env == null || RETHIUM_DIMENSION.equals(d.dimension)) continue;
            p.dimension = d.dimension; p.rethium = d.rethium; p.env = d.env; p.atmosphere = d.atmosphere; p.style = d.style; p.info = d.info;
            n++;
        }
        version = def.version;
        return n;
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

    /**
     * Génère des systèmes procéduraux autour de la galaxie existante (graine reproductible) : étoile de type et de
     * couleur variés, 1 à 8 planètes en orbite (rocheuses près de l'étoile, géantes et glaces plus loin), noms
     * de catalogue. Les planètes mènent à la dimension générique (rethium) tant qu'aucune n'est assignée.
     * Renvoie le nombre de systèmes ajoutés.
     */
    /** Un système procédural précis à la position (x, y) en années-lumière (anomalies de saut). */
    public StarSystem generateAt(double x, double y, long seed, double t) {
        int before = systems.size();
        double[] lim = {jump.maxLy};
        jump.maxLy = 1e9;   // pas de contrainte de distance pour ce placement
        generateGalaxyAt(1, seed, t, x, y);
        jump.maxLy = lim[0];
        StarSystem s = systems.get(systems.size() - 1);
        if (systems.size() > before) { s.name = "Anomalie " + s.name; s.description = "Région détectée après une anomalie hyperspatiale."; }
        return s;
    }

    public int generateGalaxy(int count, long seed, double t) {
        return generateGalaxyAt(count, seed, t, Double.NaN, Double.NaN);
    }

    private int generateGalaxyAt(int count, long seed, double t, double fx, double fy) {
        java.util.Random r = new java.util.Random(seed);
        String[][] stars = {{"naine rouge", "#ff9a6a", "1400"}, {"naine orange", "#ffc070", "1800"}, {"jaune", "#fff0c0", "2400"},
                {"blanche", "#f4f6ff", "2800"}, {"géante bleue", "#a8c4ff", "4200"}, {"géante rouge", "#ff7a50", "5200"}};
        String[] inner = {"rocky_grey", "rocky_dark", "lava", "desert_red", "io", "toxic_yellow"},
                mid = {"earth", "ocean", "ocean_cold", "tidal", "titan", "desert_red"},
                outer = {"gas_orange", "gas_pale", "gas_purple", "gas_blue", "ice_white", "ice_blue", "ice_cyan", "ice_grey"};
        String[] prefix = {"HD", "Gliese", "Kepler", "TOI", "Wolf", "Ross", "LHS", "GJ", "Lacaille", "Struve"};
        double au = Math.max(1, ship.cruise) * 1800.0;
        double minX = 0, maxX = 0, minY = 0, maxY = 0;
        for (StarSystem s : systems) { minX = Math.min(minX, s.x); maxX = Math.max(maxX, s.x); minY = Math.min(minY, s.y); maxY = Math.max(maxY, s.y); }
        double span = Math.max(30, Math.max(maxX - minX, maxY - minY)) * 1.6;
        int added = 0;
        for (int i = 0; i < count * 20 && added < count; i++) {
            boolean fixed = !Double.isNaN(fx);
            double x = fixed ? fx : (minX + maxX) / 2 + (r.nextDouble() - 0.5) * span, y = fixed ? fy : (minY + maxY) / 2 + (r.nextDouble() - 0.5) * span;
            double nearest = Double.MAX_VALUE;
            for (StarSystem s : systems) nearest = Math.min(nearest, Math.hypot(s.x - x, s.y - y));
            // ni trop près d'un autre système, ni hors de portée de saut
            if (!fixed && (nearest < 2.5 || nearest > jump.maxLy * 0.9)) continue;
            String[] st = stars[r.nextInt(stars.length)];
            StarSystem s = new StarSystem();
            String num = prefix[r.nextInt(prefix.length)] + " " + (100 + r.nextInt(900));
            s.id = num.toLowerCase(java.util.Locale.ROOT).replace(' ', '_') + "_" + added;
            s.name = num;
            s.star = st[0];
            s.color = st[1];
            s.description = "Système généré : étoile " + st[0] + ".";
            s.x = Math.round(x * 10) / 10.0;
            s.y = Math.round(y * 10) / 10.0;
            Sun sun = new Sun();
            sun.name = num;
            sun.color = st[1];
            sun.size = Double.parseDouble(st[2]);
            sun.pos = new double[] {0, 100, -au * 0.6};
            s.suns.add(sun);
            int n = 1 + r.nextInt(8);
            double radius = au * (0.35 + r.nextDouble() * 0.2);
            for (int k = 0; k < n; k++) {
                Planet p = new Planet();
                p.id = s.id + "_" + (char) ('b' + k);
                p.name = num + " " + (char) ('b' + k);
                double rel = radius / au;
                String[] pool = rel < 0.7 ? inner : rel < 2 ? mid : outer;
                p.style = pool[r.nextInt(pool.length)];
                p.size = p.style.startsWith("gas") ? 700 + r.nextInt(900) : 180 + r.nextInt(420);
                p.ring = p.style.startsWith("gas") && r.nextInt(3) == 0;
                p.atmosphere = p.style.startsWith("gas") || p.style.startsWith("ocean") || p.style.equals("earth") ? "#9cc8ff" : p.style.startsWith("lava") ? "#ff9a50" : "#c8c8d0";
                p.spin = 0.2 + r.nextDouble() * 0.6;
                Orbit o = new Orbit();
                o.center = sun.pos.clone();
                o.radius = radius;
                o.periodHours = 48 * Math.pow(radius / au, 1.5);
                o.phase = r.nextDouble() * 360;
                o.incl = (r.nextDouble() - 0.5) * 6;
                p.orbit = o;
                p.pos = o.at(t);
                s.planets.add(p);
                radius *= 1.4 + r.nextDouble() * 0.6;
            }
            systems.add(s);
            added++;
        }
        sanitize();
        return added;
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

    /** Vrai si un couloir sans Rethium relie ces deux systèmes. Un système ajouté à la main, sans aucun couloir, n'obéit qu'à la distance. */
    public boolean linked(String a, String b) {
        boolean ka = false, kb = false;
        for (List<String> r : routes) if (r != null && r.size() == 2) { String u = r.get(0), v = r.get(1); if (u.equals(a) && v.equals(b) || u.equals(b) && v.equals(a)) return true; ka |= u.equals(a) || v.equals(a); kb |= u.equals(b) || v.equals(b); }
        return !ka || !kb;
    }
    /** Systèmes au bout d'un couloir partant de celui-ci. */
    public java.util.Set<String> neighbours(String a) { java.util.Set<String> n = new java.util.LinkedHashSet<>(); for (List<String> r : routes) if (r != null && r.size() == 2) { if (r.get(0).equals(a)) n.add(r.get(1)); else if (r.get(1).equals(a)) n.add(r.get(0)); } return n; }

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
        if (routes == null) routes = new ArrayList<>();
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
                if (RETHIUM_DIMENSION.equals(p.dimension)) p.rethium = true;
                p.size = Math.max(16, Math.min(8192, p.size));
                if (p.env != null && p.env.atm == null) p.env.atm = new LinkedHashMap<>();
            }
            for (Field f : s.fields) if (f.pos == null || f.pos.length < 2) f.pos = new double[] {0, 0};
        }
        if (system(start) == null && !systems.isEmpty()) start = systems.get(0).id;
    }

    public static NavCatalog loadDefault() {
        return loadResource(DEFAULT_RESOURCE);
    }

    /** Catalogue embarqué : "/data/rebirth/nav/default.json" (galaxie réelle) ou "/data/rebirth/nav/ancien.json". */
    public static NavCatalog loadResource(String path) {
        try (Reader r = new InputStreamReader(NavCatalog.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            NavCatalog c = GSON.fromJson(r, NavCatalog.class);
            c.sanitize();
            return c;
        } catch (Exception e) {
            RebirthMod.LOGGER.error("Catalogue de navigation par défaut illisible", e);
            return new NavCatalog();
        }
    }
}
