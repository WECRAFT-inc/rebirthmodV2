package fr.wecraft.rebirth.door;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.meridian.MeridianConfig;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Registre des portes pressurisées : numéros, positions, et tout ce que le Meridian en voit
 * (structure, état ouvert/fermé, ordres « door.set », contrôle des badges).
 */
public final class Doors {
    private static int version;

    private static Store store(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_doors");
    }

    @Nullable
    private static Store store() {
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        return s == null ? null : store(s);
    }

    /** Prochain numéro libre (« 1 », « 2 »… comme les numéros peints sur les portes). */
    static String nextId(Level level) {
        Store st = store(level.getServer());
        String id;
        do id = String.valueOf(++st.counter); while (st.doors.containsKey(id));
        st.setDirty();
        return id;
    }

    static void register(Level level, PressureDoorBlockEntity be) {
        Store st = store(level.getServer());
        CompoundTag t = new CompoundTag();
        t.putString("dim", level.dimension().location().toString());
        t.put("pos", NbtUtils.writeBlockPos(be.getBlockPos()));
        t.putString("size", be.width() + "×" + be.height());
        t.putBoolean("open", be.isOpen());
        if (!t.equals(st.doors.get(be.doorId()))) {
            boolean shape = st.doors.get(be.doorId()) == null || !NbtUtils.readBlockPos(st.doors.get(be.doorId()), "pos").equals(NbtUtils.readBlockPos(t, "pos"));
            st.doors.put(be.doorId(), t);
            st.setDirty();
            if (shape) version++;
        }
    }

    static void forget(String id) {
        Store st = store();
        if (st != null && st.doors.remove(id) != null) {
            st.setDirty();
            version++;
        }
    }

    /** Signale un changement d'état (la télémétrie suivante le transmet). */
    static void changed() {
    }

    /** Change quand une porte est posée ou retirée (la structure doit être renvoyée). */
    public static int version() {
        return version;
    }

    @Nullable
    public static PressureDoorBlockEntity find(MinecraftServer server, String id) {
        CompoundTag t = store(server).doors.get(id);
        if (t == null) return null;
        ServerLevel lvl = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        BlockPos p = NbtUtils.readBlockPos(t, "pos").orElse(null);
        if (lvl == null || p == null) return null;
        lvl.getChunk(p.getX() >> 4, p.getZ() >> 4);
        return lvl.getBlockEntity(p) instanceof PressureDoorBlockEntity be && be.isController() ? be : null;
    }

    /** Portes (contrôleurs chargés) d'un niveau dont la position tombe dans la boîte. */
    public static java.util.List<PressureDoorBlockEntity> controllersIn(ServerLevel level, net.minecraft.world.phys.AABB box) {
        java.util.List<PressureDoorBlockEntity> out = new java.util.ArrayList<>();
        String dim = level.dimension().location().toString();
        for (CompoundTag t : store(level.getServer()).doors.values()) {
            if (!dim.equals(t.getString("dim"))) continue;
            BlockPos p = NbtUtils.readBlockPos(t, "pos").orElse(null);
            if (p == null || !box.contains(p.getX() + .5, p.getY() + .5, p.getZ() + .5) || !level.isLoaded(p)) continue;
            if (level.getBlockEntity(p) instanceof PressureDoorBlockEntity be && be.isController()) out.add(be);
        }
        return out;
    }

    /** Plombs sautés (ou réarmés) : toutes les portes chargées, sauf celles qui gardent leur verrou. */
    public static void relacher(MinecraftServer server, boolean on) {
        for (CompoundTag t : new java.util.ArrayList<>(store(server).doors.values())) {
            ServerLevel l = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim")))); BlockPos p = NbtUtils.readBlockPos(t, "pos").orElse(null);
            if (l != null && p != null && l.isLoaded(p) && l.getBlockEntity(p) instanceof PressureDoorBlockEntity d && d.isController()) d.relacher(l, on);
        }
    }

    /* ------------------------------------------------------------ badges */

    /** Droit d'ouvrir : sans ordinateur de bord, ou pour une porte qu'il ne connaît pas encore, tout le monde peut. */
    public static boolean canOpen(ServerPlayer p, String id) {
        if (fr.wecraft.rebirth.atlas.Atlas.down()) return true;   // ordinateur éteint : portes en manuel
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        if (link == null || !link.online() || !link.acl().knows(id)) return true;
        if (link.acl().isAdmin(p.getUUID())) return true;
        if (link.acl().isPublic(id)) return true;   // « n'importe qui peut passer » : pas besoin de puce
        // C'est la puce portée qui ouvre : celle d'un autre ouvre ses portes, sans puce valide rien ne s'ouvre.
        java.util.UUID who = fr.wecraft.rebirth.identity.Identity.shipIdentity(p);
        return who != null && link.acl().canOpen(who, id);
    }

    /** Porte que n'importe qui peut ouvrir à la main : ni verrou, ni scellé, ni sas, ni lecteur, et publique pour l'ordinateur de bord. */
    public static boolean everyone(PressureDoorBlockEntity d) {
        if (d.isLocked() || d.isLockedDown() || !d.gate().isEmpty() || d.hasReaders()) return false;
        if (fr.wecraft.rebirth.atlas.Atlas.down()) return true;
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        return link == null || !link.online() || !link.acl().knows(d.doorId()) || link.acl().isPublic(d.doorId());
    }

    static void logPass(ServerPlayer p, String id) {
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        java.util.UUID who = fr.wecraft.rebirth.identity.Identity.shipIdentity(p);
        if (link != null && link.online() && link.acl().knows(id)) link.logBadge(who != null ? who : p.getUUID(), id);
    }

    /* ------------------------------------------------------------ Meridian */

    /** Ordre « door.set » du site. Renvoie une erreur, ou null. */
    public static String set(MinecraftServer server, String id, Boolean open, Boolean locked, Boolean lockdown) {
        PressureDoorBlockEntity d = find(server, id);
        if (d == null) return "Porte " + id + " introuvable";
        if (d.standalone()) return "Porte " + id + " : gérée par un lecteur de carte délié, commande à distance impossible";
        if (lockdown != null) d.setLockdown(lockdown);
        if (locked != null) d.setLocked(locked);
        if (open != null && !d.setOpen(open)) return "Porte " + id + " scellée";
        return null;
    }

    /** Portes pour le message « structure ». */
    public static JsonArray structure(MinecraftServer server) {
        JsonArray a = new JsonArray();
        int h = MeridianConfig.DECK_HEIGHT.get();
        for (Map.Entry<String, CompoundTag> e : store(server).doors.entrySet()) {
            CompoundTag t = e.getValue();
            ServerLevel lvl = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
            BlockPos p = NbtUtils.readBlockPos(t, "pos").orElse(null);
            if (lvl == null || p == null) continue;
            PressureDoorBlockEntity d = lvl.isLoaded(p) && lvl.getBlockEntity(p) instanceof PressureDoorBlockEntity be ? be : null;
            Vec3 c = d != null ? d.box().getCenter() : Vec3.atCenterOf(p);
            String dim = lvl.dimension().location().getPath();
            JsonObject o = new JsonObject();
            o.addProperty("id", e.getKey());
            o.addProperty("deck", fr.wecraft.rebirth.meridian.ShipSnapshot.deckIdAt(server, lvl, c.x, c.y, c.z));
            double[] plan = fr.wecraft.rebirth.meridian.ShipSnapshot.planXZ(server, lvl, c.x, c.y, c.z);   // anneau : coordonnées déroulées
            o.addProperty("x", Math.round(plan[0] * 10) / 10.0);
            o.addProperty("z", Math.round(plan[1] * 10) / 10.0);
            o.addProperty("size", t.getString("size"));
            o.addProperty("airtight", true);
            if (d != null && d.hasReaders()) o.addProperty("reader", d.standalone() ? "unlinked" : "managed");
            JsonArray rooms = new JsonArray();
            if (d != null) {
                // Les pièces de part et d'autre du milieu de la porte.
                CompartmentManager cm = CompartmentManager.get(lvl);
                BlockPos mid = d.part(d.width() / 2, Math.min(1, d.height() - 1));
                for (BlockPos q : new BlockPos[] {mid.relative(d.normal()), mid.relative(d.normal().getOpposite())}) {
                    Compartment comp = cm.at(q);
                    if (comp != null) rooms.add(ShipSnapshot.roomId(lvl, comp));
                }
            }
            o.add("rooms", rooms);
            a.add(o);
        }
        return a;
    }

    /** Portes pour la télémétrie : ouvert / fermé. */
    public static JsonObject telemetry(MinecraftServer server) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, CompoundTag> e : store(server).doors.entrySet()) {
            JsonObject s = new JsonObject();
            s.addProperty("open", e.getValue().getBoolean("open"));
            o.add(e.getKey(), s);
        }
        return o;
    }

    /** Pose directe d'une porte (auto-tests). */
    public static PressureDoorBlockEntity placeForTest(Level level, BlockPos origin, int w, int h, net.minecraft.core.Direction normal,
            net.minecraft.core.Direction right, net.minecraft.core.Direction up) {
        net.minecraft.world.level.block.state.BlockState part = fr.wecraft.rebirth.registry.ModBlocks.PRESSURE_DOOR.get().defaultBlockState()
                .setValue(PressureDoorBlock.AXIS, normal.getAxis());
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) level.setBlock(origin.relative(right, u).relative(up, v), part, 3);
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++)
            if (level.getBlockEntity(origin.relative(right, u).relative(up, v)) instanceof PressureDoorBlockEntity be) be.setController(origin);
        PressureDoorBlockEntity c = (PressureDoorBlockEntity) level.getBlockEntity(origin);
        c.setupController(nextId(level), w, h, normal, right, up);
        return c;
    }

    public static int count(MinecraftServer server) {
        return store(server).doors.size();
    }

    /* ------------------------------------------------------------ sauvegarde */

    public static final class Store extends SavedData {
        final Map<String, CompoundTag> doors = new LinkedHashMap<>();
        int counter;

        static Store load(CompoundTag tag, HolderLookup.Provider registries) {
            Store s = new Store();
            s.counter = tag.getInt("counter");
            CompoundTag l = tag.getCompound("doors");
            for (String k : l.getAllKeys()) s.doors.put(k, l.getCompound(k));
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("counter", counter);
            CompoundTag l = new CompoundTag();
            doors.forEach(l::put);
            tag.put("doors", l);
            return tag;
        }
    }

    private Doors() {}
}
