package fr.wecraft.rebirth.build;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.text.Normalizer;
import java.util.*;

/**
 * Pièces nommées à la main avec /rebirth ClRoom. Elles sont envoyées au plan Meridian comme les compartiments,
 * même sans être scellées, sans capteurs ni vannes, et quelle que soit leur taille.
 * Sauvegardées avec le monde (stockage de l'overworld).
 */
public final class ClRooms extends SavedData {
    private static final String DATA_NAME = "rebirth_clrooms";

    public static final class Room {
        public final String id, name, dim;
        public final long[] cells;
        public final int minX, minY, minZ, maxX, maxY, maxZ;

        Room(String id, String name, String dim, long[] cells) {
            this.id = id; this.name = name; this.dim = dim; this.cells = cells;
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (long l : cells) {
                int x = net.minecraft.core.BlockPos.getX(l), y = net.minecraft.core.BlockPos.getY(l), z = net.minecraft.core.BlockPos.getZ(l);
                x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z);
                x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z);
            }
            minX = x0; minY = y0; minZ = z0; maxX = x1; maxY = y1; maxZ = z1;
        }
        public int volume() { return cells.length; }
    }

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    /** dimension → (cellule → pièce), pour savoir où se trouve un joueur. */
    private final Map<String, Long2ObjectOpenHashMap<Room>> index = new HashMap<>();
    private int revision;

    public static ClRooms get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ClRooms::new, ClRooms::load, null), DATA_NAME);
    }

    public Collection<Room> all() { return Collections.unmodifiableCollection(rooms.values()); }
    public Room byName(String name) { for (Room r : rooms.values()) if (r.name.equalsIgnoreCase(name) || r.id.equalsIgnoreCase(name)) return r; return null; }
    public Room at(String dim, long cell) { Long2ObjectOpenHashMap<Room> m = index.get(dim); return m == null ? null : m.get(cell); }
    /** Change à chaque ajout ou suppression (sert à détecter qu'il faut renvoyer la structure). */
    public int revision() { return revision; }

    public static String slug(String name) {
        String s = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return s.isEmpty() ? "piece" : s.length() > 40 ? s.substring(0, 40) : s;
    }

    /** Ajoute ou remplace la pièce de ce nom. Les cellules déjà prises par une autre pièce lui sont retirées. */
    public Room put(String name, String dim, LongSet cells) {
        Room old = byName(name);
        String id = old != null ? old.id : uniqueId("cl-" + slug(name));
        if (old != null) remove(old);
        for (Room other : new ArrayList<>(rooms.values())) {
            if (!other.dim.equals(dim)) continue;
            boolean overlap = false;
            for (long l : other.cells) if (cells.contains(l)) { overlap = true; break; }
            if (!overlap) continue;
            LongOpenHashSet rest = new LongOpenHashSet();
            for (long l : other.cells) if (!cells.contains(l)) rest.add(l);
            remove(other);
            if (!rest.isEmpty()) add(new Room(other.id, other.name, other.dim, rest.toLongArray()));
        }
        Room r = new Room(id, name, dim, cells.toLongArray());
        add(r);
        setDirty();
        return r;
    }

    public boolean delete(String name) {
        Room r = byName(name);
        if (r == null) return false;
        remove(r);
        setDirty();
        return true;
    }

    private String uniqueId(String base) {
        String id = base; int n = 2;
        while (rooms.containsKey(id)) id = base + "-" + n++;
        return id;
    }

    private void add(Room r) {
        rooms.put(r.id, r);
        Long2ObjectOpenHashMap<Room> m = index.computeIfAbsent(r.dim, k -> new Long2ObjectOpenHashMap<>());
        for (long l : r.cells) m.put(l, r);
        revision++;
    }

    private void remove(Room r) {
        rooms.remove(r.id);
        Long2ObjectOpenHashMap<Room> m = index.get(r.dim);
        if (m != null) for (long l : r.cells) if (m.get(l) == r) m.remove(l);
        revision++;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Room r : rooms.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", r.id);
            t.putString("name", r.name);
            t.putString("dim", r.dim);
            t.put("cells", new LongArrayTag(r.cells));
            list.add(t);
        }
        tag.put("rooms", list);
        return tag;
    }

    private static ClRooms load(CompoundTag tag, HolderLookup.Provider registries) {
        ClRooms c = new ClRooms();
        ListTag list = tag.getList("rooms", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            c.add(new Room(t.getString("id"), t.getString("name"), t.getString("dim"), t.getLongArray("cells")));
        }
        return c;
    }
}
