package fr.wecraft.rebirth.meridian;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Découpage du vaisseau, réglé à la main (/rebirth pont, /rebirth anneau) :
 *  - ponts de coque : une tranche de hauteur [y0, y1] ;
 *  - coursives d'entretien : l'espace entre deux ponts consécutifs, déduit automatiquement ;
 *  - anneaux : gravité vers l'extérieur, décrits par leur axe (celui du vaisseau), leur étendue le long de l'axe,
 *    leur centre dans le plan de face, leurs rayons intérieur et extérieur, et un nombre de sections.
 * Sans réglage, on retombe sur des tranches de deckHeight blocs (comportement d'origine).
 */
public final class DeckLayout extends SavedData {
    private static final String DATA_NAME = "rebirth_decks";

    public record Deck(String id, String name, String dim, int y0, int y1) {}

    /** axis 'x' : centre (c1 = y, c2 = z) ; axis 'z' : centre (c1 = y, c2 = x). Angle 0 = haut, sens horaire vu de face. */
    public record Ring(String id, String name, String dim, char axis, int a0, int a1, double c1, double c2, double r0, double r1, int sections) {}

    /** Où se trouve un point : identifiant du pont, nature (hull, maintenance, ring) et section d'anneau (-1 sinon). */
    public record Where(String deck, String kind, int section) {}

    private final Map<String, Deck> decks = new LinkedHashMap<>();
    private final Map<String, Ring> rings = new LinkedHashMap<>();
    private int revision;

    public static DeckLayout get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DeckLayout::new, DeckLayout::load, null), DATA_NAME);
    }

    public int revision() { return revision; }
    public Collection<Deck> decks() { return Collections.unmodifiableCollection(decks.values()); }
    public Collection<Ring> rings() { return Collections.unmodifiableCollection(rings.values()); }
    public boolean configured(String dim) {
        return decks.values().stream().anyMatch(d -> d.dim.equals(dim)) || rings.values().stream().anyMatch(r -> r.dim.equals(dim));
    }

    public void putDeck(Deck d) { decks.put(d.id, d); changed(); }
    public void putRing(Ring r) { rings.put(r.id, r); changed(); }
    public boolean remove(String id) { boolean ok = decks.remove(id) != null | rings.remove(id) != null; if (ok) changed(); return ok; }
    public Deck deck(String id) { return decks.get(id); }
    public Ring ring(String id) { return rings.get(id); }
    private void changed() { revision++; setDirty(); }

    /** Ponts de coque d'une dimension, du plus bas au plus haut. */
    public List<Deck> hullDecks(String dim) {
        List<Deck> l = new ArrayList<>();
        for (Deck d : decks.values()) if (d.dim.equals(dim)) l.add(d);
        l.sort(Comparator.comparingInt(Deck::y0));
        return l;
    }

    public Where locate(String dim, double x, double y, double z) {
        for (Ring r : rings.values()) {
            if (!r.dim.equals(dim)) continue;
            double along = r.axis == 'x' ? x : z;
            if (along < r.a0 || along > r.a1 + 1) continue;
            double dv = y - r.c1, dh = (r.axis == 'x' ? z : x) - r.c2;
            double rad = Math.sqrt(dv * dv + dh * dh);
            if (rad < r.r0 || rad > r.r1) continue;
            double ang = Math.atan2(dh, dv);                       // 0 = haut, positif vers +z (ou +x)
            if (ang < 0) ang += 2 * Math.PI;
            int s = Math.min(r.sections - 1, (int) Math.floor(ang / (2 * Math.PI) * r.sections));
            return new Where(r.id, "ring", s);
        }
        List<Deck> l = hullDecks(dim);
        int yi = (int) Math.floor(y);
        for (Deck d : l) if (yi >= d.y0 && yi <= d.y1) return new Where(d.id, "hull", -1);
        for (int i = 0; i + 1 < l.size(); i++) {
            Deck lo = l.get(i), hi = l.get(i + 1);
            if (yi > lo.y1 && yi < hi.y0) return new Where(maintenanceId(lo, hi), "maintenance", -1);
        }
        return null;
    }

    /** Coordonnées « déroulées » dans un anneau : [position le long de l'axe, arc mesuré sur le sol (rayon extérieur)]. */
    public static double[] unroll(Ring r, double x, double y, double z) {
        double dv = y - r.c1, dh = (r.axis == 'x' ? z : x) - r.c2;
        double ang = Math.atan2(dh, dv);
        if (ang < 0) ang += 2 * Math.PI;
        return new double[] {r.axis == 'x' ? x : z, ang * r.r1};
    }

    static String maintenanceId(Deck lo, Deck hi) { return "C-" + hi.id + "-" + lo.id; }

    /** Ponts, coursives et anneaux de la dimension, prêts pour la structure Meridian (du haut vers le bas, puis les anneaux). */
    public List<JsonObject> json(String dim) {
        List<JsonObject> out = new ArrayList<>();
        List<Deck> l = hullDecks(dim);
        for (int i = l.size() - 1; i >= 0; i--) {
            Deck d = l.get(i);
            JsonObject o = new JsonObject();
            o.addProperty("id", d.id); o.addProperty("name", d.name); o.addProperty("kind", "hull");
            o.addProperty("y0", d.y0); o.addProperty("y1", d.y1);
            out.add(o);
            if (i > 0 && l.get(i - 1).y1 + 1 < d.y0) {
                Deck lo = l.get(i - 1);
                JsonObject m = new JsonObject();
                m.addProperty("id", maintenanceId(lo, d));
                m.addProperty("name", "Coursives " + d.id + " / " + lo.id);
                m.addProperty("kind", "maintenance");
                m.addProperty("y0", lo.y1 + 1); m.addProperty("y1", d.y0 - 1);
                out.add(m);
            }
        }
        for (Ring r : rings.values()) {
            if (!r.dim.equals(dim)) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", r.id); o.addProperty("name", r.name); o.addProperty("kind", "ring");
            JsonObject g = new JsonObject();
            g.addProperty("axis", String.valueOf(r.axis));
            g.addProperty("a0", r.a0); g.addProperty("a1", r.a1);
            g.addProperty("c1", r.c1); g.addProperty("c2", r.c2);
            g.addProperty("r0", r.r0); g.addProperty("r1", r.r1);
            g.addProperty("sections", r.sections);
            o.add("ring", g);
            out.add(o);
        }
        return out;
    }

    /** Sections d'anneau (éjectables) pour la structure Meridian. */
    public JsonArray sectionsJson(String dim, Map<String, List<String>> roomsBySection) { return sectionsJson(null, dim, roomsBySection); }

    public JsonArray sectionsJson(net.minecraft.server.MinecraftServer server, String dim, Map<String, List<String>> roomsBySection) {
        JsonArray a = new JsonArray();
        for (Ring r : rings.values()) {
            if (!r.dim.equals(dim)) continue;
            for (int k = 0; k < r.sections; k++) {
                String id = r.id + "-" + (k + 1);
                JsonObject s = new JsonObject();
                s.addProperty("id", id);
                s.addProperty("name", r.name + " · section " + (k + 1));
                var ez = server == null ? null : fr.wecraft.rebirth.eject.Ejection.ringZone(server, id);
                s.addProperty("ejectable", ez != null);   // déclarée par /ejectable section
                if (ez != null) {
                    s.addProperty("eject", true);
                    s.addProperty("state", fr.wecraft.rebirth.eject.Ejection.consoleState(ez));
                    if (ez.state.equals("ejected")) s.addProperty("removeAt", ez.removeAt);
                }
                s.addProperty("ring", r.id);
                s.addProperty("index", k);
                JsonArray rooms = new JsonArray();
                for (String room : roomsBySection.getOrDefault(id, List.of())) rooms.add(room);
                s.add("rooms", rooms);
                a.add(s);
            }
        }
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag dl = new ListTag();
        for (Deck d : decks.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", d.id); t.putString("name", d.name); t.putString("dim", d.dim);
            t.putInt("y0", d.y0); t.putInt("y1", d.y1);
            dl.add(t);
        }
        ListTag rl = new ListTag();
        for (Ring r : rings.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", r.id); t.putString("name", r.name); t.putString("dim", r.dim);
            t.putString("axis", String.valueOf(r.axis));
            t.putInt("a0", r.a0); t.putInt("a1", r.a1);
            t.putDouble("c1", r.c1); t.putDouble("c2", r.c2); t.putDouble("r0", r.r0); t.putDouble("r1", r.r1);
            t.putInt("sections", r.sections);
            rl.add(t);
        }
        tag.put("decks", dl);
        tag.put("rings", rl);
        return tag;
    }

    private static DeckLayout load(CompoundTag tag, HolderLookup.Provider reg) {
        DeckLayout l = new DeckLayout();
        ListTag dl = tag.getList("decks", Tag.TAG_COMPOUND);
        for (int i = 0; i < dl.size(); i++) {
            CompoundTag t = dl.getCompound(i);
            l.decks.put(t.getString("id"), new Deck(t.getString("id"), t.getString("name"), t.getString("dim"), t.getInt("y0"), t.getInt("y1")));
        }
        ListTag rl = tag.getList("rings", Tag.TAG_COMPOUND);
        for (int i = 0; i < rl.size(); i++) {
            CompoundTag t = rl.getCompound(i);
            String ax = t.getString("axis");
            l.rings.put(t.getString("id"), new Ring(t.getString("id"), t.getString("name"), t.getString("dim"), ax.isEmpty() ? 'x' : ax.charAt(0),
                    t.getInt("a0"), t.getInt("a1"), t.getDouble("c1"), t.getDouble("c2"), t.getDouble("r0"), t.getDouble("r1"), Math.max(1, t.getInt("sections"))));
        }
        return l;
    }
}
