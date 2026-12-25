package fr.wecraft.rebirth.parcel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.chip.ChipPayloads;
import fr.wecraft.rebirth.drone.DroneEntity;
import fr.wecraft.rebirth.eco.Eco;
import fr.wecraft.rebirth.eco.EcoConfig;
import fr.wecraft.rebirth.util.JsonNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Colis du Store. Un achat part au point relais le plus proche de l'acheteur et y attend ; une vente est emportée par un
 * drone venu chercher l'objet. Tout est tenu par l'heure d'arrivée, enregistrée : le drone que l'on voit n'est qu'un
 * décor, un colis arrive même si personne ne regarde ou si le serveur redémarre.
 */
public final class Parcels extends SavedData {
    public static final String DATA_NAME = "rebirth_parcels";
    private static final int EACH = 40;

    JsonObject root = fresh();
    final Map<String, ItemStack> goods = new HashMap<>();
    /** Colis dont le drone d'arrivée a déjà été lancé (décor, non enregistré). */
    private final java.util.Set<String> shown = new java.util.HashSet<>(), air = new java.util.HashSet<>();

    static JsonObject fresh() {
        JsonObject o = new JsonObject();
        o.add("points", new JsonArray()); o.add("parcels", new JsonArray()); o.addProperty("next", 1);
        return o;
    }

    public static Parcels get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Parcels::new, Parcels::load, null), DATA_NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        JsonNbt.put(tag, root);
        CompoundTag g = new CompoundTag();
        goods.forEach((k, v) -> { if (!v.isEmpty()) g.put(k, v.save(reg)); });
        tag.put("goods", g);
        return tag;
    }

    static Parcels load(CompoundTag tag, HolderLookup.Provider reg) {
        Parcels d = new Parcels();
        d.root = JsonNbt.get(tag, fresh());
        CompoundTag g = tag.getCompound("goods");
        for (String k : g.getAllKeys()) ItemStack.parse(reg, g.getCompound(k)).ifPresent(s -> d.goods.put(k, s));
        return d;
    }

    private static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }
    private JsonArray points() { return root.getAsJsonArray("points"); }
    private JsonArray parcels() { return root.getAsJsonArray("parcels"); }

    /* ============================================================ points relais */

    private static String key(Level l, BlockPos p) { return l.dimension().location() + "|" + p.asLong(); }

    void seen(ServerLevel l, BlockPos p, Direction f, boolean locker) {
        JsonObject o = point(key(l, p));
        if (o != null) return;
        o = new JsonObject();
        int n = 1;
        for (JsonElement e : points()) if (ChipData.bool(e.getAsJsonObject(), "locker") == locker) n = Math.max(n, e.getAsJsonObject().get("n").getAsInt() + 1);
        o.addProperty("id", key(l, p)); o.addProperty("dim", l.dimension().location().toString());
        o.addProperty("x", p.getX()); o.addProperty("y", p.getY()); o.addProperty("z", p.getZ()); o.addProperty("f", f.getName());
        o.addProperty("locker", locker); o.addProperty("n", n);
        points().add(o);
        setDirty();
    }

    /** Point relais retiré : ses colis repartent vers un autre, ou attendent qu'il y en ait un. */
    void gone(ServerLevel l, BlockPos p) {
        String k = key(l, p);
        for (int i = points().size() - 1; i >= 0; i--) if (str(points().get(i).getAsJsonObject(), "id").equals(k)) points().remove(i);
        for (JsonElement e : parcels()) {
            JsonObject c = e.getAsJsonObject();
            if (!str(c, "pt").equals(k)) continue;
            JsonObject to = nearest(l, Vec3.atCenterOf(p));
            c.addProperty("pt", to == null ? "" : str(to, "id")); c.addProperty("st", "fly"); c.addProperty("eta", System.currentTimeMillis() + EcoConfig.delivery * 1000L);
            shown.remove(str(c, "id"));
        }
        setDirty();
    }

    @Nullable private JsonObject point(String id) { for (JsonElement e : points()) if (str(e.getAsJsonObject(), "id").equals(id)) return e.getAsJsonObject(); return null; }

    private static BlockPos pos(JsonObject o) { return new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()); }
    private static Direction facing(JsonObject o) { Direction d = Direction.byName(str(o, "f")); return d == null ? Direction.NORTH : d; }

    /** Nom affiché : « Meridian Locker 2 ». */
    static String name(@Nullable JsonObject o) { return o == null ? "point relais" : (ChipData.bool(o, "locker") ? "Meridian Locker " : "Meridian Relay ") + o.get("n").getAsInt(); }

    /** Point relais le plus proche dans ce monde ; à défaut (sortie, planète), le premier du vaisseau. */
    @Nullable
    JsonObject nearest(Level l, Vec3 at) {
        JsonObject best = null;
        double bd = Double.MAX_VALUE;
        String dim = l.dimension().location().toString();
        for (JsonElement e : points()) {
            JsonObject o = e.getAsJsonObject();
            double d = str(o, "dim").equals(dim) ? pos(o).distToCenterSqr(at) : 1e15;
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    /** Case où se tenir devant le point relais le plus proche dans ce monde (GPS), et son nom. */
    @Nullable
    public static Object[] guide(ServerPlayer p) {
        JsonObject o = get(p.server).nearest(p.level(), p.position());
        if (o == null || !str(o, "dim").equals(p.level().dimension().location().toString())) return null;
        return new Object[]{pos(o).relative(facing(o)), name(o)};
    }

    /** Vrai à moins de {@code r} blocs d'un point relais (recharge des drones). */
    public static boolean nearPoint(Level l, Vec3 at, double r) {
        if (l.getServer() == null) return false;
        String dim = l.dimension().location().toString();
        for (JsonElement e : get(l.getServer()).points()) if (str(e.getAsJsonObject(), "dim").equals(dim) && pos(e.getAsJsonObject()).distToCenterSqr(at) < r * r) return true;
        return false;
    }

    /* ============================================================ commandes */

    /** Expédie un objet à cette identité, au point relais le plus proche d'elle. Renvoie la phrase à afficher. */
    public static String ship(ServerPlayer p, String id, ItemStack item, String from) {
        Parcels d = get(p.server);
        boolean hand = hand(p.server, id);
        JsonObject to = hand ? null : d.nearest(p.level(), p.position()), c = new JsonObject();
        int n = d.root.get("next").getAsInt();
        d.root.addProperty("next", n + 1);
        String k = "C" + n;
        c.addProperty("id", k); c.addProperty("to", id); c.addProperty("pt", to == null ? "" : str(to, "id")); c.addProperty("st", "fly"); c.addProperty("from", from);
        c.addProperty("t", System.currentTimeMillis()); c.addProperty("eta", System.currentTimeMillis() + EcoConfig.delivery * 1000L);
        if (hand) c.addProperty("main", true);
        d.goods.put(k, item.copy());
        d.parcels().add(c);
        d.setDirty();
        return to == null ? "Commande passée : un drone vous l'apporte dans " + EcoConfig.delivery + " s." : "Commande passée : un drone l'emporte au " + name(to) + ".";
    }

    /** Livraison en main propre (le drone rejoint l'acheteur où qu'il soit à bord) ou au point relais. En main propre au départ. */
    public static boolean hand(MinecraftServer s, String id) { JsonObject r = get(s).root; return !r.has("relais") || !r.getAsJsonObject("relais").has(id); }
    public static void hand(MinecraftServer s, String id, boolean on) {
        Parcels d = get(s); if (!d.root.has("relais")) d.root.add("relais", new JsonObject());
        if (on) d.root.getAsJsonObject("relais").remove(id); else d.root.getAsJsonObject("relais").addProperty(id, true); d.setDirty();
    }

    /** Trop de colis en attente : on ne commande plus avant d'en retirer. */
    public static boolean full(MinecraftServer s, String id) { int n = 0; for (JsonElement e : get(s).parcels()) if (str(e.getAsJsonObject(), "to").equals(id)) n++; return n >= EACH; }

    /** Colis d'une identité (appli Store, point relais) ; {@code only} : seulement ceux de ce point. */
    public static JsonArray list(MinecraftServer s, String id, @Nullable String only) {
        Parcels d = get(s);
        JsonArray out = new JsonArray();
        for (JsonElement e : d.parcels()) {
            JsonObject c = e.getAsJsonObject();
            if (!str(c, "to").equals(id)) continue;
            ItemStack g = d.goods.getOrDefault(str(c, "id"), ItemStack.EMPTY);
            JsonObject x = new JsonObject();
            Eco.describe(x, g);
            x.addProperty("id", str(c, "id")); x.addProperty("from", str(c, "from")); x.addProperty("eta", c.get("eta").getAsLong());
            x.addProperty("ready", str(c, "st").equals("ready")); x.addProperty("pt", str(c, "pt").isEmpty() ? "Livraison en main propre" : name(d.point(str(c, "pt"))));
            x.addProperty("here", only != null && str(c, "pt").equals(only));
            out.add(x);
        }
        return out;
    }

    public static int ready(MinecraftServer s, String id) { int n = 0; for (JsonElement e : get(s).parcels()) if (str(e.getAsJsonObject(), "to").equals(id) && str(e.getAsJsonObject(), "st").equals("ready")) n++; return n; }

    /** Ouvre l'écran d'un point relais pour ce joueur (sa puce fait foi). */
    static void open(ServerPlayer p, BlockPos at) {
        java.util.UUID u = fr.wecraft.rebirth.identity.Identity.shipIdentity(p);
        if (u == null) { p.displayClientMessage(Component.literal("Approchez une puce valide de la borne.").withStyle(ChatFormatting.GOLD), true); return; }
        Parcels d = get(p.server);
        JsonObject pt = d.point(key(p.level(), at)), o = new JsonObject();
        o.addProperty("name", name(pt)); o.addProperty("locker", pt != null && ChipData.bool(pt, "locker")); o.addProperty("pos", at.asLong());
        o.add("list", list(p.server, u.toString(), key(p.level(), at)));
        PacketDistributor.sendToPlayer(p, new ChipPayloads.App("relay", o.toString()));
    }

    /** Retrait (« parcel.take ») : un colis, ou tous ceux du point si {@code id} est vide. */
    @Nullable
    public static String take(ServerPlayer p, String owner, JsonObject a) {
        BlockPos at = BlockPos.of(a.has("pos") ? a.get("pos").getAsLong() : 0);
        if (p.distanceToSqr(Vec3.atCenterOf(at)) > 64) return "Approchez-vous du point relais.";
        Parcels d = get(p.server);
        String k = key(p.level(), at), want = str(a, "id");
        int n = 0;
        for (int i = 0; i < d.parcels().size(); i++) {
            JsonObject c = d.parcels().get(i).getAsJsonObject();
            if (!str(c, "to").equals(owner) || !str(c, "pt").equals(k) || !str(c, "st").equals("ready") || !want.isEmpty() && !want.equals(str(c, "id"))) continue;
            ItemStack g = d.goods.getOrDefault(str(c, "id"), ItemStack.EMPTY);
            if (!g.isEmpty() && p.getInventory().getFreeSlot() < 0) { if (n == 0) return "Inventaire plein."; break; }
            d.goods.remove(str(c, "id"));
            d.parcels().remove(i--);
            Eco.give(p, g);
            n++;
        }
        if (n == 0) return "Aucun colis à retirer ici.";
        d.setDirty();
        p.level().playSound(null, at, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.7f, 1.3f);
        open(p, at);
        return null;
    }

    /* ============================================================ drones et arrivées */

    /** Case où se tenir devant un point relais. */
    private static BlockPos front(JsonObject o) { return pos(o).relative(facing(o)); }

    /** Du toit d'un point relais jusqu'à hauteur de vol, devant lui (hauteur limitée sous un plafond bas). */
    private static List<Vec3> takeoff(ServerLevel l, JsonObject pt) {
        Direction f = facing(pt);
        Vec3 pad = Vec3.atBottomCenterOf(pos(pt)).add(0, 3.12, 0);
        double up = l.getBlockState(BlockPos.containing(pad.add(0, 1, 0))).isAir() ? 0.7 : 0.25;
        return List.of(pad, pad.add(0, up, 0), pad.add(f.getStepX() * 1.3, up, f.getStepZ() * 1.3), Vec3.atBottomCenterOf(front(pt)).add(f.getStepX() * 0.3, 1.45, f.getStepZ() * 0.3));
    }

    /** Point relais d'où part le drone qui livre celui-ci : le plus proche de lui, dans le même monde. */
    @Nullable
    private JsonObject neighbour(JsonObject pt) {
        JsonObject best = null;
        double bd = Double.MAX_VALUE;
        for (JsonElement e : points()) {
            JsonObject o = e.getAsJsonObject();
            if (o == pt || !str(o, "dim").equals(str(pt, "dim"))) continue;
            double d = pos(o).distSqr(pos(pt));
            if (d < bd) { bd = d; best = o; }
        }
        return best;
    }

    /** Trajets entre points relais, gardés dix minutes : le calcul traverse tout le vaisseau. */
    private record Leg(List<Vec3> way, long until) {}
    private final Map<String, Leg> legs = new HashMap<>();

    /** Vol complet d'un point relais à un autre, posé sur le toit d'arrivée ; vide si aucun couloir ne les relie. */
    private List<Vec3> between(ServerLevel l, JsonObject from, JsonObject to) {
        String k = str(from, "id") + ">" + str(to, "id");
        Leg g = legs.get(k);
        long now = System.currentTimeMillis();
        if (g != null && now < g.until) return g.way;
        List<Vec3> way = new ArrayList<>();
        List<BlockPos> path = fr.wecraft.rebirth.chip.ChipGps.fly(l, front(from), front(to));
        if (path.size() > 1) {
            way.addAll(takeoff(l, from)); way.addAll(DroneEntity.above(path));
            List<Vec3> in = new ArrayList<>(takeoff(l, to));
            java.util.Collections.reverse(in);
            way.addAll(in);
        }
        legs.put(k, new Leg(way, now + 600_000));
        return way;
    }

    /**
     * Un drone part du point relais le plus proche du vendeur, suit les couloirs jusqu'à lui, prend l'objet et rentre par le même
     * chemin (décor ; l'objet est déjà en sûreté dans le Store).
     */
    public static void collect(ServerPlayer p, ItemStack item) {
        List<Vec3> way = approach(p);
        if (way.size() > 1) DroneEntity.courier(p.serverLevel(), way, item, true, p, null);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.4f, 1.2f);
    }

    /** Du point relais le plus proche jusqu'au joueur, par les couloirs ; sans point relais ni chemin, le drone descend d'au-dessus de lui. */
    private static List<Vec3> approach(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        JsonObject o = get(p.server).nearest(l, p.position());
        List<Vec3> out = new ArrayList<>();
        if (o != null && str(o, "dim").equals(l.dimension().location().toString())) {
            List<BlockPos> path = fr.wecraft.rebirth.chip.ChipGps.fly(l, front(o), p.blockPosition());
            if (!path.isEmpty()) { out.addAll(takeoff(l, o)); List<Vec3> w = DroneEntity.above(path); out.addAll(w.size() > 2 ? w.subList(0, w.size() - 1) : w); }
        }
        out = new ArrayList<>(DroneEntity.seen(l, out.isEmpty() ? DroneEntity.around(l, p.getEyePosition().add(0, -0.35, 0)) : out, 64));
        if (out.size() < 2) {
            out.clear(); Vec3 end = p.getEyePosition().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4)).add(0, -0.35, 0);
            out.add(end.add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(6)).add(0, 4, 0)); out.add(end);
        }
        return out;
    }

    /** Arrivée sans autre point relais relié : le drone vient d'en face, se pose sur le toit, lâche le colis et repart. */
    private static List<Vec3> land(ServerLevel l, JsonObject pt) {
        Direction f = facing(pt);
        Vec3 pad = Vec3.atBottomCenterOf(pos(pt)).add(0, 3.12, 0);
        double up = l.getBlockState(BlockPos.containing(pad.add(0, 1, 0))).isAir() ? 0.8 : 0.3;
        List<Vec3> way = new ArrayList<>(DroneEntity.around(l, pad.add(f.getStepX() * 1.3, up, f.getStepZ() * 1.3)));
        if (way.isEmpty()) way.add(pad.add(f.getStepX() * 7, up, f.getStepZ() * 7));
        way.add(pad.add(0, up, 0)); way.add(pad);
        return way;
    }

    @Nullable private static ServerLevel level(MinecraftServer s, String dim) { ResourceLocation r = ResourceLocation.tryParse(dim); return r == null ? null : s.getLevel(ResourceKey.create(Registries.DIMENSION, r)); }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 10 == 0) get(e.getServer()).step(e.getServer()); });
    }

    private void step(MinecraftServer s) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < parcels().size(); i++) {
            JsonObject c = parcels().get(i).getAsJsonObject();
            if (!str(c, "st").equals("fly")) continue;
            long eta = c.get("eta").getAsLong();
            String id = str(c, "id");
            ItemStack g = goods.getOrDefault(id, ItemStack.EMPTY);
            JsonObject pt = str(c, "pt").isEmpty() ? null : point(str(c, "pt"));
            if (pt != null) {
                ServerLevel l = level(s, str(pt, "dim"));
                if (l != null && !shown.contains(id) && l.isLoaded(pos(pt)) && !l.players().isEmpty()) {
                    // le drone vient du point relais voisin ; il part assez tôt pour arriver à l'heure dite
                    JsonObject from = neighbour(pt);
                    List<Vec3> way = from == null ? List.of() : DroneEntity.seen(l, between(l, from, pt), 90);
                    if (way.size() < 2) way = land(l, pt);
                    long fly = (long) (DroneEntity.length(way) / DroneEntity.CRUISE * 50) + 2500;
                    if (now + fly >= eta) {
                        shown.add(id); air.add(id);
                        if (now + fly > eta + 1000) { c.addProperty("eta", eta = now + fly); setDirty(); }
                        DroneEntity.courier(l, way, g, false, null, () -> air.remove(id));
                    }
                }
                if (now < eta && !(shown.contains(id) && !air.contains(id)) || air.contains(id) && now < eta + 25_000) continue;   // posé : arrivé ; en vol : on l'attend un peu
                air.remove(id);
                c.addProperty("st", "ready");
                setDirty();
                shown.remove(id);
                ServerPlayer p = Eco.online(s, str(c, "to"));
                if (p != null) {
                    p.displayClientMessage(Component.literal("Colis arrivé au " + name(pt) + " : " + g.getCount() + " × " + fr.wecraft.rebirth.util.Noms.de(g)).withStyle(ChatFormatting.GREEN), false);
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6f, 1.5f);
                }
            } else {   // en main propre : le drone rejoint la personne où qu'elle soit
                JsonObject any = points().isEmpty() || ChipData.bool(c, "main") ? null : points().get(0).getAsJsonObject();
                if (any != null) { c.addProperty("pt", str(any, "id")); c.addProperty("eta", Math.max(eta, now + 6000)); setDirty(); continue; }
                ServerPlayer p = Eco.online(s, str(c, "to"));
                if (p == null || !p.isAlive() || p.isSpectator()) continue;
                if (!shown.contains(id)) {
                    if (now < eta - 12_000) continue;
                    List<Vec3> way = approach(p);
                    long fly = (long) (DroneEntity.length(way) / DroneEntity.CRUISE * 50) + 2500;
                    if (now + fly < eta) continue;
                    shown.add(id); air.add(id); c.addProperty("eta", now + fly);
                    DroneEntity.courier(p.serverLevel(), way, g, false, p, () -> air.remove(id));
                    continue;
                }
                if (air.contains(id) && now < eta + 45_000) continue;
                air.remove(id); shown.remove(id); goods.remove(id); parcels().remove(i--);
                setDirty();
                Eco.give(p, g);
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6f, 1.5f);
                p.displayClientMessage(Component.literal("Livraison : " + g.getCount() + " × " + fr.wecraft.rebirth.util.Noms.de(g)).withStyle(ChatFormatting.GREEN), false);
            }
        }
    }

    /** Auto-test : choix du plus proche, aller-retour de sauvegarde avec l'objet. */
    public static String selfTest(MinecraftServer s) {
        Parcels d = new Parcels();
        ServerLevel l = s.overworld();
        d.seen(l, new BlockPos(0, 64, 0), Direction.NORTH, true);
        d.seen(l, new BlockPos(50, 64, 0), Direction.NORTH, false);
        d.seen(l, new BlockPos(50, 64, 0), Direction.NORTH, false);
        if (d.points().size() != 2) return "doublon";
        if (!name(d.nearest(l, new Vec3(40, 64, 0))).equals("Meridian Relay 1")) return "plus proche";
        d.goods.put("C1", new ItemStack(net.minecraft.world.item.Items.BREAD, 4));
        Parcels r = load(d.save(new CompoundTag(), s.registryAccess()), s.registryAccess());
        return r.points().size() == 2 && r.goods.get("C1").getCount() == 4 ? null : "sauvegarde";
    }
}
