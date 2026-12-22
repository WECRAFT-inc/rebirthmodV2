package fr.wecraft.rebirth.meridian;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chem.Substance;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/**
 * Traduit les compartiments scellés du mod en structure et télémétrie Meridian (voir PROTOCOL.md).
 * Une pièce = un compartiment. Un pont = une bande de hauteur (deckHeight) dans une dimension.
 */
public final class ShipSnapshot {
    /** id Meridian → compartiment, reconstruit à chaque structure. */
    private final Map<String, Compartment> rooms = new HashMap<>();
    private String lastSignature = "";

    public static String roomId(ServerLevel level, Compartment c) {
        String dim = level.dimension().location().getPath();
        return (dim.equals("overworld") ? "" : dim + ":") + c.id.toString().substring(0, 8);
    }

    public Compartment room(String id) { return rooms.get(id); }

    /** Renvoie la structure si elle a changé depuis le dernier envoi, sinon null (sauf force). */
    public JsonObject structureIfChanged(MinecraftServer server, boolean force) {
        int h = MeridianConfig.DECK_HEIGHT.get();
        StringBuilder sig = new StringBuilder();
        JsonArray decks = new JsonArray(), roomsJson = new JsonArray();
        Map<String, JsonObject> deckMap = new TreeMap<>();
        Map<String, Compartment> next = new HashMap<>();

        fr.wecraft.rebirth.build.ClRooms cl = fr.wecraft.rebirth.build.ClRooms.get(server);
        DeckLayout layout = DeckLayout.get(server);
        sig.append("layout:").append(layout.revision()).append(';');
        Map<String, List<String>> bySection = new HashMap<>();
        JsonArray sectionsJson = new JsonArray();
        Map<String, List<String>> byZone = new HashMap<>();   // pièces éjectables (/ejectable) → pièces contenues
        for (ServerLevel level : server.getAllLevels()) {
            String dim = level.dimension().location().getPath();
            String dimFull = level.dimension().location().toString();
            int order = 0;
            for (JsonObject d : layout.json(dimFull)) { d.addProperty("_sort", -1_000_000 + order++); deckMap.put(d.get("id").getAsString(), d); }
            List<Compartment> list = new ArrayList<>(CompartmentManager.get(level).all());
            list.sort(Comparator.comparing(c -> c.id));
            for (Compartment c : list) {
                LongSet cells = c.cells();
                if (cells.isEmpty() || c.status() == Compartment.Status.UNSCANNED) continue;
                if (mostlyNamed(cl, dimFull, cells)) continue;           // une pièce nommée (ClRoom) la remplace sur le plan
                int minY = Integer.MAX_VALUE;
                double sx = 0, sy = 0, sz = 0;
                Map<Integer, Set<Integer>> rows = new TreeMap<>();   // z → x
                for (LongIterator it = cells.iterator(); it.hasNext(); ) {
                    long l = it.nextLong();
                    int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
                    minY = Math.min(minY, y);
                    sx += x; sy += y; sz += z;
                    rows.computeIfAbsent(z, k -> new TreeSet<>()).add(x);
                }
                int n = cells.size();
                DeckLayout.Where w = place(layout, dimFull, sx / n + 0.5, sy / n + 0.5, sz / n + 0.5, minY);
                String deckId = w != null ? w.deck() : bandDeck(deckMap, dim, minY, h);
                String id = roomId(level, c);
                String section = w != null && w.section() >= 0 ? w.deck() + "-" + (w.section() + 1) : null;
                if (section != null) bySection.computeIfAbsent(section, k -> new ArrayList<>()).add(id);
                String ez = fr.wecraft.rebirth.eject.Ejection.zoneAt(server, dimFull, sx / n + 0.5, sy / n + 0.5, sz / n + 0.5);
                if (ez != null) byZone.computeIfAbsent(ez, k -> new ArrayList<>()).add(id);
                if (w != null && w.kind().equals("ring")) rows = unrolledRows(layout.ring(w.deck()), cells);
                next.put(id, c);
                JsonObject r = new JsonObject();
                r.addProperty("id", id);
                r.addProperty("deck", deckId);
                r.addProperty("name", "Compartiment " + id);
                r.addProperty("volume", c.volume());
                r.add("rects", rects(rows));
                if (section != null) r.addProperty("section", section);
                roomsJson.add(r);
                sig.append(id).append(':').append(c.volume()).append(':').append(c.status()).append(';');
            }
            // Pièces nommées à la main : envoyées même non scellées, sans systèmes, et quelle que soit leur taille.
            for (fr.wecraft.rebirth.build.ClRooms.Room room : cl.all()) {
                if (!room.dim.equals(dimFull)) continue;
                DeckLayout.Where w = place(layout, dimFull, (room.minX + room.maxX + 1) / 2.0, (room.minY + room.maxY + 1) / 2.0, (room.minZ + room.maxZ + 1) / 2.0, room.minY);
                String deckId = w != null ? w.deck() : bandDeck(deckMap, dim, room.minY, h);
                JsonObject r = namedRoomJson(room, deckId);
                if (w != null && w.kind().equals("ring"))
                    r.add("rects", rects(unrolledRows(layout.ring(w.deck()), new it.unimi.dsi.fastutil.longs.LongOpenHashSet(room.cells))));
                if (w != null && w.section() >= 0) {
                    String sec = w.deck() + "-" + (w.section() + 1);
                    r.addProperty("section", sec);
                    bySection.computeIfAbsent(sec, k -> new ArrayList<>()).add(room.id);
                }
                String ez = fr.wecraft.rebirth.eject.Ejection.zoneAt(server, dimFull, (room.minX + room.maxX + 1) / 2.0, (room.minY + room.maxY + 1) / 2.0, (room.minZ + room.maxZ + 1) / 2.0);
                if (ez != null) byZone.computeIfAbsent(ez, k -> new ArrayList<>()).add(room.id);
                roomsJson.add(r);
                Compartment best = bestCompartment(level, room);
                if (best != null) next.put(room.id, best);
                sig.append(room.id).append(':').append(room.volume()).append(':').append(best == null ? "-" : best.id).append(';');
            }
            for (var e : layout.sectionsJson(server, dimFull, bySection)) sectionsJson.add(e);
        }
        for (var e : fr.wecraft.rebirth.eject.Ejection.sectionsJson(server, byZone)) sectionsJson.add(e);
        sig.append("eject:").append(fr.wecraft.rebirth.eject.Ejection.revision(server)).append(';');
        sig.append("cl:").append(cl.revision()).append(';');
        rooms.clear();
        rooms.putAll(next);
        sig.append("doors:").append(fr.wecraft.rebirth.door.Doors.version()).append(':').append(fr.wecraft.rebirth.door.Doors.count(server));
        String s = sig.toString();
        if (!force && s.equals(lastSignature)) return null;
        lastSignature = s;

        List<JsonObject> dl = new ArrayList<>(deckMap.values());
        dl.sort(Comparator.comparingInt(d -> d.get("_sort").getAsInt()));
        for (int i = 0; i < dl.size(); i++) { dl.get(i).remove("_sort"); dl.get(i).addProperty("order", i); decks.add(dl.get(i)); }
        JsonObject o = new JsonObject();
        o.add("decks", decks);
        o.add("rooms", roomsJson);
        o.add("doors", fr.wecraft.rebirth.door.Doors.structure(server));
        o.add("valves", new JsonArray());
        o.add("sections", sectionsJson);
        o.add("terminals", new JsonArray());
        return o;
    }

    /** Empreinte au sol : suites de x consécutifs par ligne z, fusionnées entre lignes identiques. */
    private static JsonArray rects(Map<Integer, Set<Integer>> rows) {
        List<int[]> open = new ArrayList<>(), done = new ArrayList<>();   // [x1, z1, x2, z2] (x2, z2 exclus)
        Integer prevZ = null;
        for (Map.Entry<Integer, Set<Integer>> e : rows.entrySet()) {
            int z = e.getKey();
            List<int[]> runs = new ArrayList<>();
            Integer start = null, last = null;
            for (int x : e.getValue()) {
                if (start == null) { start = x; last = x; }
                else if (x == last + 1) last = x;
                else { runs.add(new int[]{start, last + 1}); start = x; last = x; }
            }
            if (start != null) runs.add(new int[]{start, last + 1});
            List<int[]> stillOpen = new ArrayList<>();
            boolean contiguous = prevZ != null && z == prevZ + 1;
            for (int[] run : runs) {
                int[] match = null;
                if (contiguous) for (int[] o : open) if (o[0] == run[0] && o[2] == run[1]) { match = o; break; }
                if (match != null) { match[3] = z + 1; open.remove(match); stillOpen.add(match); }
                else stillOpen.add(new int[]{run[0], z, run[1], z + 1});
            }
            done.addAll(open);
            open = stillOpen;
            prevZ = z;
        }
        done.addAll(open);
        JsonArray a = new JsonArray();
        for (int[] r : done) { JsonArray q = new JsonArray(); for (int v : r) q.add(v); a.add(q); }
        return a;
    }

    /* --------------------------------------------------- pièces nommées (ClRoom) */

    private final Map<String, Object[]> namedCache = new HashMap<>();   // id → {cellsArray, json}

    /* --------------------------------------------------- ponts : découpage réglé ou tranches automatiques */

    /** Pont d'un point : anneau d'après le centre de la pièce, pont ou coursive d'après son point le plus bas. */
    private static DeckLayout.Where place(DeckLayout layout, String dimFull, double cx, double cy, double cz, int minY) {
        DeckLayout.Where ring = layout.locate(dimFull, cx, cy, cz);
        if (ring != null && ring.kind().equals("ring")) return ring;
        return layout.locate(dimFull, cx, minY + 0.5, cz);
    }

    private static String bandDeck(Map<String, JsonObject> deckMap, String dim, int y, int h) {
        int band = Math.floorDiv(y, h);
        String deckId = (dim.equals("overworld") ? "" : dim + "/") + "Y" + (band * h);
        deckMap.computeIfAbsent(deckId, k -> {
            JsonObject d = new JsonObject();
            d.addProperty("id", k);
            d.addProperty("name", "Pont Y " + (band * h) + "–" + (band * h + h - 1) + (dim.equals("overworld") ? "" : " · " + dim));
            d.addProperty("kind", "hull");
            d.addProperty("y0", band * h);
            d.addProperty("y1", band * h + h - 1);
            d.addProperty("_sort", -band);
            return d;
        });
        return deckId;
    }

    /** Empreinte d'une pièce d'anneau vue « déroulée » : lignes = arc sur le sol, colonnes = position le long de l'axe. */
    static Map<Integer, Set<Integer>> unrolledRows(DeckLayout.Ring r, LongSet cells) {
        Map<Integer, Set<Integer>> rows = new TreeMap<>();
        for (LongIterator it = cells.iterator(); it.hasNext(); ) {
            long l = it.nextLong();
            double[] u = DeckLayout.unroll(r, BlockPos.getX(l) + 0.5, BlockPos.getY(l) + 0.5, BlockPos.getZ(l) + 0.5);
            rows.computeIfAbsent((int) Math.floor(u[1]), k -> new TreeSet<>()).add((int) Math.floor(u[0]));
        }
        return rows;
    }

    /** Position sur le plan d'un pont : (x, z) pour la coque, (axe, arc) pour un anneau. */
    public static double[] planXZ(MinecraftServer server, net.minecraft.world.level.Level level, double x, double y, double z) {
        DeckLayout l = DeckLayout.get(server);
        DeckLayout.Where w = l.locate(level.dimension().location().toString(), x, y, z);
        if (w != null && w.kind().equals("ring")) return DeckLayout.unroll(l.ring(w.deck()), x, y, z);
        return new double[] {x, z};
    }

    /** Identifiant du pont à cette position (portes, terminaux…), cohérent avec celui des pièces. */
    public static String deckIdAt(MinecraftServer server, net.minecraft.world.level.Level level, double x, double y, double z) {
        DeckLayout.Where w = DeckLayout.get(server).locate(level.dimension().location().toString(), x, y, z);
        if (w != null) return w.deck();
        String dim = level.dimension().location().getPath();
        int h = MeridianConfig.DECK_HEIGHT.get();
        return (dim.equals("overworld") ? "" : dim + "/") + "Y" + Math.floorDiv((int) Math.floor(y), h) * h;
    }

    private JsonObject namedRoomJson(fr.wecraft.rebirth.build.ClRooms.Room room, String deckId) {
        Object[] cached = namedCache.get(room.id);
        JsonArray rects;
        if (cached != null && cached[0] == room.cells) rects = (JsonArray) cached[1];
        else {
            Map<Integer, Set<Integer>> rows = new TreeMap<>();
            for (long l : room.cells) rows.computeIfAbsent(BlockPos.getZ(l), k -> new TreeSet<>()).add(BlockPos.getX(l));
            rects = rects(rows);
            namedCache.put(room.id, new Object[] {room.cells, rects});
        }
        JsonObject r = new JsonObject();
        r.addProperty("id", room.id);
        r.addProperty("deck", deckId);
        r.addProperty("name", room.name);
        r.addProperty("kind", "room");
        r.addProperty("volume", room.volume());
        r.add("rects", rects.deepCopy());
        return r;
    }

    /** Vrai si plus de la moitié d'un échantillon des cellules du compartiment appartient à une pièce nommée. */
    private static boolean mostlyNamed(fr.wecraft.rebirth.build.ClRooms cl, String dimFull, LongSet cells) {
        if (cl.all().isEmpty()) return false;
        int seen = 0, inside = 0, step = Math.max(1, cells.size() / 500), k = 0;
        for (LongIterator it = cells.iterator(); it.hasNext(); k++) {
            long l = it.nextLong();
            if (k % step != 0) continue;
            seen++;
            if (cl.at(dimFull, l) != null) inside++;
        }
        return seen > 0 && inside * 2 > seen;
    }

    /** Compartiment qui recouvre le plus la pièce nommée (pour son atmosphère), ou null. */
    private static Compartment bestCompartment(ServerLevel level, fr.wecraft.rebirth.build.ClRooms.Room room) {
        Map<Compartment, Integer> count = new HashMap<>();
        int step = Math.max(1, room.cells.length / 1000);
        CompartmentManager cm = CompartmentManager.get(level);
        for (int i = 0; i < room.cells.length; i += step) {
            Compartment c = cm.at(BlockPos.of(room.cells[i]));
            if (c != null) count.merge(c, 1, Integer::sum);
        }
        return count.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    private static JsonObject env(Compartment c) {
        double p = c.pressureKPa();
        JsonObject e = new JsonObject();
        e.addProperty("p", round(p));
        e.addProperty("o2", p > 0.01 ? round(c.kPa(Substance.O2) / p * 100) : 0);
        e.addProperty("co2", p > 0.01 ? round(c.kPa(Substance.CO2) / p * 100) : 0);
        e.addProperty("g", round(c.gravity()));
        e.addProperty("breach", c.status() == Compartment.Status.BREACHED);
        net.minecraft.server.MinecraftServer srv = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (srv != null) e.addProperty("fire", fr.wecraft.rebirth.fire.ShipFires.burning(c, srv.overworld().getGameTime()));
        return e;
    }

    public JsonObject telemetry(MinecraftServer server) {
        JsonObject roomsJson = new JsonObject();
        for (Map.Entry<String, Compartment> en : rooms.entrySet())
            if (en.getKey().startsWith("cl-")) roomsJson.add(en.getKey(), env(en.getValue()));
        for (ServerLevel level : server.getAllLevels())
            for (Compartment c : CompartmentManager.get(level).all()) {
                String id = roomId(level, c);
                if (!rooms.containsKey(id)) continue;
                double p = c.pressureKPa();
                JsonObject e = new JsonObject();
                e.addProperty("p", round(p));
                e.addProperty("o2", p > 0.01 ? round(c.kPa(Substance.O2) / p * 100) : 0);
                e.addProperty("co2", p > 0.01 ? round(c.kPa(Substance.CO2) / p * 100) : 0);
                e.addProperty("g", round(c.gravity()));
                e.addProperty("t", round(c.temperature()));
                e.addProperty("n2", p > 0.01 ? round(c.kPa(Substance.N2) / p * 100) : 0);
                e.addProperty("h2", p > 0.01 ? round(c.kPa(Substance.H2) / p * 100) : 0);
                e.addProperty("breach", c.status() == Compartment.Status.BREACHED);
                e.addProperty("fire", fr.wecraft.rebirth.fire.ShipFires.burning(c, level.getGameTime()));
                roomsJson.add(id, e);
            }
        JsonArray players = new JsonArray();
        for (ServerPlayer pl : server.getPlayerList().getPlayers()) {
            JsonObject o = new JsonObject();
            o.addProperty("uuid", pl.getUUID().toString());
            o.addProperty("mcName", pl.getGameProfile().getName());
            // Puce portée : son propriétaire (vide sans puce). Le site signale au staff une puce portée par un autre.
            fr.wecraft.rebirth.identity.Identity.Chip chip = fr.wecraft.rebirth.identity.Identity.worn(pl);
            o.addProperty("chip", chip == null ? "" : chip.owner().toString());
            BlockPos eye = BlockPos.containing(pl.getEyePosition());
            fr.wecraft.rebirth.build.ClRooms.Room named = fr.wecraft.rebirth.build.ClRooms.get(server).at(pl.serverLevel().dimension().location().toString(), eye.asLong());
            if (named != null) o.addProperty("room", named.id);
            else {
                Compartment c = CompartmentManager.get(pl.serverLevel()).at(eye);
                if (c != null) o.addProperty("room", roomId(pl.serverLevel(), c));
            }
            JsonObject v = new JsonObject();
            v.addProperty("alive", pl.isAlive() && !pl.isDeadOrDying());
            v.addProperty("hp", round(pl.getHealth()));
            v.addProperty("maxHp", round(pl.getMaxHealth()));
            v.addProperty("food", pl.getFoodData().getFoodLevel());
            v.addProperty("o2", Math.round(100.0 * Math.max(0, pl.getAirSupply()) / Math.max(1, pl.getMaxAirSupply())));
            fr.wecraft.rebirth.health.Health.vitals(pl, v);
            com.google.gson.JsonArray known = new com.google.gson.JsonArray();
            for (String n : fr.wecraft.rebirth.identity.Identity.knownNames(pl)) known.add(n);
            v.add("known", known);
            o.add("vitals", v);
            players.add(o);
        }
        JsonObject t = new JsonObject();
        t.addProperty("full", true);
        t.add("rooms", roomsJson);
        t.add("players", players);
        t.add("doors", fr.wecraft.rebirth.door.Doors.telemetry(server));
        t.add("power", fr.wecraft.rebirth.power.PowerGrid.get(server).telemetry(server));
        t.add("air", fr.wecraft.rebirth.netview.AirControl.telemetry(server));
        t.add("life", fr.wecraft.rebirth.power.SystemsBoard.json(server));
        t.addProperty("scorch", fr.wecraft.rebirth.damage.Scorch.get(server).count());
        t.add("comms", fr.wecraft.rebirth.damage.SystemFaults.telemetry(server));
        t.add("damage", fr.wecraft.rebirth.damage.Damage.get(server).telemetry());
        t.add("airlocks", fr.wecraft.rebirth.local.Airlocks.telemetry(server));
        t.add("cams", fr.wecraft.rebirth.camera.Cameras.telemetry(server));
        if (fr.wecraft.rebirth.stock.ShipInventory.json() != null) t.add("inv", fr.wecraft.rebirth.stock.ShipInventory.json());
        long now = System.currentTimeMillis();
        if (now - lastNet > 5000) { lastNet = now; t.add("networks", fr.wecraft.rebirth.netview.NetView.build(server)); }
        return t;
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }
    private static long lastNet;
}
