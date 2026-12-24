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
    private final java.util.Set<String> shown = new java.util.HashSet<>();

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
        JsonObject to = d.nearest(p.level(), p.position()), c = new JsonObject();
        int n = d.root.get("next").getAsInt();
        d.root.addProperty("next", n + 1);
        String k = "C" + n;
        c.addProperty("id", k); c.addProperty("to", id); c.addProperty("pt", to == null ? "" : str(to, "id")); c.addProperty("st", "fly"); c.addProperty("from", from);
        c.addProperty("t", System.currentTimeMillis()); c.addProperty("eta", System.currentTimeMillis() + EcoConfig.delivery * 1000L);
        d.goods.put(k, item.copy());
        d.parcels().add(c);
        d.setDirty();
        return to == null ? "Commande passée : un drone vous l'apporte." : "Commande passée : un drone l'emporte au " + name(to) + ".";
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

    /** Un drone vient prendre cet objet chez le vendeur (décor ; l'objet est déjà en sûreté dans le Store). */
    public static void collect(ServerPlayer p, ItemStack item) {
        List<Vec3> way = approach(p);
        if (way.size() < 2) return;
        List<Vec3> r = new ArrayList<>(way);
        for (int i = way.size() - 2; i >= 0; i--) r.add(way.get(i));
        DroneEntity.courier(p.serverLevel(), r, way.size() - 1, item, true);
    }

    /**
     * Arrivée vers un joueur : le chemin à pied depuis le point relais (même calcul que le GPS), à hauteur de tête, sur les
     * 28 derniers blocs. Sans chemin connu, le drone descend simplement d'au-dessus.
     */
    private static List<Vec3> approach(ServerPlayer p) {
        Vec3 end = p.getEyePosition().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4)).add(0, -0.35, 0);
        List<Vec3> out = new ArrayList<>();
        Object[] g = guide(p);
        if (g != null) {
            List<BlockPos> path = fr.wecraft.rebirth.chip.ChipGps.toPoint(p, (BlockPos) g[0]).path();
            for (int i = Math.min(path.size() - 1, 28); i > 1; i -= 2) out.add(Vec3.atBottomCenterOf(path.get(i)).add(0, 1.55, 0));
        }
        if (out.isEmpty()) out.add(end.add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(6)).add(0, 4, 0));
        out.add(end);
        return out;
    }

    /** Arrivée au point relais : le drone se pose sur le toit, lâche le colis et repart. */
    private static void land(ServerLevel l, JsonObject pt, ItemStack item) {
        Direction f = facing(pt);
        Vec3 pad = Vec3.atBottomCenterOf(pos(pt)).add(0, 3.12, 0), front = pad.add(f.getStepX() * 7, 0.1, f.getStepZ() * 7);
        double up = 0.9;
        // plafond bas : le drone reste sous la première dalle au-dessus du toit
        BlockPos roof = BlockPos.containing(pad);
        while (up < 2.6 && l.getBlockState(roof.above((int) Math.ceil(up))).isAir()) up += 0.5;
        DroneEntity.courier(l, List.of(front.add(0, up * 0.7, 0), pad.add(0, Math.max(0.5, up * 0.7), 0), pad, pad.add(0, Math.max(0.5, up * 0.7), 0), front.add(0, up * 0.7, 0)), 2, item, false);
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
                if (now > eta - 4500 && shown.add(id)) {
                    ServerLevel l = level(s, str(pt, "dim"));
                    if (l != null && l.isLoaded(pos(pt)) && l.getNearestPlayer(pos(pt).getX(), pos(pt).getY(), pos(pt).getZ(), 48, false) != null) land(l, pt, g);
                }
                if (now < eta) continue;
                c.addProperty("st", "ready");
                setDirty();
                shown.remove(id);
                ServerPlayer p = Eco.online(s, str(c, "to"));
                if (p != null) {
                    p.displayClientMessage(Component.literal("Colis arrivé au " + name(pt) + " : " + g.getCount() + " × " + g.getHoverName().getString()).withStyle(ChatFormatting.GREEN), false);
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6f, 1.5f);
                }
            } else if (now >= eta) {   // aucun point relais installé : le drone livre la personne
                JsonObject any = points().isEmpty() ? null : points().get(0).getAsJsonObject();
                if (any != null) { c.addProperty("pt", str(any, "id")); c.addProperty("eta", now + 6000); setDirty(); continue; }
                ServerPlayer p = Eco.online(s, str(c, "to"));
                if (p == null || !p.isAlive()) continue;
                if (shown.add(id)) {
                    List<Vec3> way = approach(p), r = new ArrayList<>(way);
                    for (int k = way.size() - 2; k >= 0; k--) r.add(way.get(k));
                    DroneEntity.courier(p.serverLevel(), r, way.size() - 1, g, false);
                    c.addProperty("eta", now + 5000);
                    continue;
                }
                shown.remove(id);
                goods.remove(id);
                parcels().remove(i--);
                setDirty();
                Eco.give(p, g);
                p.displayClientMessage(Component.literal("Livraison : " + g.getCount() + " × " + g.getHoverName().getString()).withStyle(ChatFormatting.GREEN), false);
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
