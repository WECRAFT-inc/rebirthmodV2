package fr.wecraft.rebirth.sign;

import com.google.gson.JsonObject;

import net.minecraft.nbt.CompoundTag;

/**
 * Contenu d'un panneau de bord, d'une plaque de porte ou d'une plaque mémorielle : genre, deux lignes de texte,
 * pictogramme, flèche, couleurs et largeur (en blocs).
 */
public final class SignData {
    public enum Kind {
        DIRECTION("Direction"), ZONE("Zone"), FONCTION("Fonction"), NOM("Nom"), MEMORIAL("Plaque mémorielle");
        public final String label;
        Kind(String l) { label = l; }
        public static Kind of(int i) { return values()[Math.floorMod(i, values().length)]; }
    }

    /** Pictogrammes : 0 = aucun, sinon case (i − 1) de textures/gui/sign_icons.png (voir tools/sign_icons.py). */
    public static final String[] ICONS = {"Aucun", "Meridian", "Flèche", "Médical", "Ingénierie", "Passerelle", "Danger", "Sas",
            "Oxygène", "Énergie", "Quartiers", "Restauration", "Laboratoire", "Sécurité", "Cargo", "Sortie", "Incendie"};
    public static final String[] ARROWS = {"Aucune", "Gauche", "Droite", "Haut", "Bas"};
    /** Couleurs : nom, fond, texte, liseré. */
    public static final String[] THEMES = {"Marine", "Blanc", "Rouge", "Jaune", "Vert", "Laiton", "Gris acier"};
    public static final int[][] COLORS = {
        {0xFF0C1E33, 0xFFE8F0F6, 0xFF3FB6C8},
        {0xFFEDF1F5, 0xFF13212F, 0xFF5D7487},
        {0xFF8E1F25, 0xFFFFF2F0, 0xFFE0A49E},
        {0xFFE8B321, 0xFF1C1608, 0xFF3A2E10},
        {0xFF1E6B44, 0xFFEFFAF2, 0xFF8FD3AE},
        {0xFF6B4A2B, 0xFFF0DDB0, 0xFFC9A46A},
        {0xFF3A4450, 0xFFE4EAF0, 0xFF8796A6},
    };
    /** Côté d'une plaque de porte. */
    public static final String[] SIDES = {"À droite", "À gauche", "Au-dessus", "Sur la porte"};

    public Kind kind = Kind.DIRECTION;
    public String title = "", sub = "";
    public int icon, arrow, theme, width = 1, side;

    public SignData() {}

    public static SignData of(Kind k) {
        SignData d = new SignData();
        d.kind = k;
        if (k == Kind.MEMORIAL) { d.theme = 5; d.title = "Nom"; d.sub = "Dates"; }
        else if (k == Kind.NOM) { d.theme = 1; d.title = "Nom de la pièce"; d.sub = "Fonction"; }
        else { d.icon = 1; d.arrow = 2; d.title = "Passerelle"; }
        return d;
    }

    public int bg() { return COLORS[Math.floorMod(theme, COLORS.length)][0]; }
    public int fg() { return COLORS[Math.floorMod(theme, COLORS.length)][1]; }
    public int edge() { return COLORS[Math.floorMod(theme, COLORS.length)][2]; }

    private static String clip(String s, int n) {
        s = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "");
        return s.length() > n ? s.substring(0, n) : s;
    }

    private void clamp() {
        title = clip(title, 40); sub = clip(sub, 60);
        icon = Math.floorMod(icon, ICONS.length); arrow = Math.floorMod(arrow, ARROWS.length);
        theme = Math.floorMod(theme, THEMES.length); width = Math.max(1, Math.min(4, width)); side = Math.floorMod(side, SIDES.length);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("kind", kind.ordinal()); t.putString("title", title); t.putString("sub", sub);
        t.putInt("icon", icon); t.putInt("arrow", arrow); t.putInt("theme", theme); t.putInt("width", width); t.putInt("side", side);
        return t;
    }

    public static SignData load(CompoundTag t) {
        SignData d = new SignData();
        d.kind = Kind.of(t.getInt("kind")); d.title = t.getString("title"); d.sub = t.getString("sub");
        d.icon = t.getInt("icon"); d.arrow = t.getInt("arrow"); d.theme = t.getInt("theme"); d.width = t.contains("width") ? t.getInt("width") : 1; d.side = t.getInt("side");
        d.clamp();
        return d;
    }

    public JsonObject json() {
        JsonObject o = new JsonObject();
        o.addProperty("kind", kind.ordinal()); o.addProperty("title", title); o.addProperty("sub", sub);
        o.addProperty("icon", icon); o.addProperty("arrow", arrow); o.addProperty("theme", theme); o.addProperty("width", width); o.addProperty("side", side);
        return o;
    }

    public static SignData json(JsonObject o) {
        SignData d = new SignData();
        d.kind = Kind.of(o.has("kind") ? o.get("kind").getAsInt() : 0);
        d.title = o.has("title") ? o.get("title").getAsString() : "";
        d.sub = o.has("sub") ? o.get("sub").getAsString() : "";
        d.icon = o.has("icon") ? o.get("icon").getAsInt() : 0;
        d.arrow = o.has("arrow") ? o.get("arrow").getAsInt() : 0;
        d.theme = o.has("theme") ? o.get("theme").getAsInt() : 0;
        d.width = o.has("width") ? o.get("width").getAsInt() : 1;
        d.side = o.has("side") ? o.get("side").getAsInt() : 0;
        d.clamp();
        return d;
    }

    public SignData copy() { return load(save()); }
}
