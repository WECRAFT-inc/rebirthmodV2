package fr.wecraft.rebirth.zone;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.staff.Staff;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Zones incassables, délimitées avec le marqueur de zone (staff). Dedans, un bloc ne cède ni à la main, ni aux outils,
 * ni aux explosions, tirs, incendies ou pistons ; seuls le mode créatif et le découpeur d'ingénieur passent. Ce que les
 * joueurs posent eux-mêmes dans la zone reste démontable, sinon leur mobilier s'y retrouverait scellé.
 */
public final class Protected extends SavedData {
    private static final String ID = "rebirth_protected";

    public record Zone(int id, String name, String dim, BlockPos a, BlockPos b, boolean totale) {
        public boolean has(BlockPos p) { return p.getX() >= a.getX() && p.getX() <= b.getX() && p.getY() >= a.getY() && p.getY() <= b.getY() && p.getZ() >= a.getZ() && p.getZ() <= b.getZ(); }
        public long size() { return (long) (b.getX() - a.getX() + 1) * (b.getY() - a.getY() + 1) * (b.getZ() - a.getZ() + 1); }
    }

    /** Serveur → client : toutes les zones (vitesse de minage, contours du marqueur). */
    public record Sync(List<Zone> zones) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(RebirthMod.id("protected_zones"));
        private static final StreamCodec<ByteBuf, Zone> ZONE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Zone::id, ByteBufCodecs.stringUtf8(64), Zone::name, ByteBufCodecs.stringUtf8(128), Zone::dim, BlockPos.STREAM_CODEC, Zone::a, BlockPos.STREAM_CODEC, Zone::b, ByteBufCodecs.BOOL, Zone::totale, Zone::new);
        public static final StreamCodec<ByteBuf, Sync> CODEC = ZONE.apply(ByteBufCodecs.list(4096)).map(Sync::new, Sync::zones);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Serveur → client : blocs démontables d'une dimension ({@code add} faux : ce bloc n'existe plus). */
    public record Placed(String dim, long[] at, boolean add) implements CustomPacketPayload {
        public static final Type<Placed> TYPE = new Type<>(RebirthMod.id("protected_placed"));
        public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, Placed> CODEC = StreamCodec.of((b, p) -> { b.writeUtf(p.dim); b.writeLongArray(p.at); b.writeBoolean(p.add); }, b -> new Placed(b.readUtf(), b.readLongArray(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static final java.util.Map<String, LongOpenHashSet> CLIENT_PLACED = new java.util.HashMap<>();
    public static void onPlaced(Placed p) {
        LongOpenHashSet s = CLIENT_PLACED.computeIfAbsent(p.dim(), k -> new LongOpenHashSet());
        for (long l : p.at()) if (p.add()) s.add(l); else s.remove(l);
    }

    private final List<Zone> zones = new CopyOnWriteArrayList<>();
    /** Blocs posés par des joueurs dans une zone, par dimension : eux restent démontables. */
    private final java.util.Map<String, LongOpenHashSet> placed = new java.util.HashMap<>();
    private int next = 1;
    /** Côté client : zones reçues. */
    public static volatile List<Zone> client = List.of();
    private static Protected live;

    public static Protected get(MinecraftServer s) {
        return live = s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Protected::new, Protected::load, null), ID);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag l = new ListTag();
        for (Zone z : zones) {
            CompoundTag t = new CompoundTag();
            t.putInt("id", z.id); t.putString("name", z.name); t.putString("dim", z.dim); t.putLong("a", z.a.asLong()); t.putLong("b", z.b.asLong()); if (z.totale) t.putBoolean("totale", true);
            l.add(t);
        }
        tag.put("zones", l); tag.putInt("next", next);
        CompoundTag pl = new CompoundTag();
        placed.forEach((k, v) -> { if (!v.isEmpty()) pl.putLongArray(k, v.toLongArray()); });
        tag.put("placed", pl);
        return tag;
    }

    static Protected load(CompoundTag tag, HolderLookup.Provider reg) {
        Protected d = new Protected();
        for (Tag x : tag.getList("zones", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) x;
            d.zones.add(new Zone(t.getInt("id"), t.getString("name"), t.getString("dim"), BlockPos.of(t.getLong("a")), BlockPos.of(t.getLong("b")), t.getBoolean("totale")));
        }
        d.next = Math.max(1, tag.getInt("next"));
        CompoundTag pl = tag.getCompound("placed");
        for (String k : pl.getAllKeys()) d.placed.put(k, new LongOpenHashSet(pl.getLongArray(k)));
        return d;
    }

    /* ============================================================ zones */

    public Zone add(Level l, BlockPos a, BlockPos b, String name) { return add(l, a, b, name, false); }
    /** totale : même le découpeur d'ingénieur n'y peut rien, seul le mode créatif passe. */
    public Zone add(Level l, BlockPos a, BlockPos b, String name, boolean totale) {
        Zone z = new Zone(next, name.isBlank() ? "Zone " + next : name, l.dimension().location().toString(), BlockPos.min(a, b), BlockPos.max(a, b), totale);
        next++;
        zones.add(z);
        changed();
        return z;
    }

    public boolean remove(int id) { boolean r = zones.removeIf(z -> z.id == id); if (r) changed(); return r; }

    private void changed() { setDirty(); PacketDistributor.sendToAllPlayers(new Sync(List.copyOf(zones))); }

    public static void sync(ServerPlayer p) {
        Protected d = get(p.server);
        PacketDistributor.sendToPlayer(p, new Sync(List.copyOf(d.zones)));
        d.placed.forEach((k, v) -> { if (!v.isEmpty()) PacketDistributor.sendToPlayer(p, new Placed(k, v.toLongArray(), true)); });
    }

    @Nullable
    private static Zone find(List<Zone> l, String dim, BlockPos p) { for (Zone z : l) if (z.has(p) && z.dim.equals(dim)) return z; return null; }

    /** Zone qui contient ce bloc, ou null. */
    @Nullable
    public static Zone zone(Level l, BlockPos p) {
        if (l.isClientSide) return find(client, l.dimension().location().toString(), p);
        return l.getServer() == null ? null : find(get(l.getServer()).zones, l.dimension().location().toString(), p);
    }

    /** Vrai si rien ne doit pouvoir détruire ce bloc (appelé aussi par les incendies, tirs et charges du mod). */
    public static boolean at(Level l, BlockPos p) {
        if (zone(l, p) == null) return false;
        LongOpenHashSet s = (l.isClientSide ? CLIENT_PLACED : live.placed).get(l.dimension().location().toString());
        return s == null || !s.contains(p.asLong());
    }

    /** Vrai si une zone totale couvre ce bloc : les zones peuvent se recouvrir, la plus stricte l'emporte. */
    public static boolean totale(Level l, BlockPos p) {
        String dim = l.dimension().location().toString(); List<Zone> zs = l.isClientSide ? client : l.getServer() == null ? List.of() : get(l.getServer()).zones;
        for (Zone z : zs) if (z.totale && z.has(p) && z.dim.equals(dim)) return true;
        return false;
    }
    /** Zone totale qui contient ce point, ou null (baguette). */
    @Nullable public static Zone zoneTotale(Level l, BlockPos p) { for (Zone z : l.isClientSide ? client : get(l.getServer()).zones) if (z.totale && z.has(p) && z.dim.equals(l.dimension().location().toString())) return z; return null; }
    private static boolean cutter(Player p) { return p.getMainHandItem().is(ModItems.HULL_CUTTER.get()); }
    private static boolean free(Player p, BlockPos at) { return p.isCreative() || cutter(p) && !totale(p.level(), at); }

    /* ============================================================ protection */

    public static void init() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGH, (BlockEvent.BreakEvent e) -> {
            if (!(e.getLevel() instanceof ServerLevel l) || !at(l, e.getPos()) || free(e.getPlayer(), e.getPos())) return;
            e.setCanceled(true);
            e.getPlayer().displayClientMessage(Component.literal(totale(l, e.getPos()) ? "Zone protégée : rien ne s'y casse." : "Structure du vaisseau : incassable sans découpeur d'ingénieur.").withStyle(ChatFormatting.GOLD), true);
        });
        // des deux côtés : le minage n'avance même pas
        bus.addListener((PlayerEvent.BreakSpeed e) -> { if (e.getPosition().isPresent() && at(e.getEntity().level(), e.getPosition().get()) && !free(e.getEntity(), e.getPosition().get())) e.setCanceled(true); });
        // le découpeur : efficacité d'une pioche en diamant, seulement dans une zone (y compris sur ce que les joueurs y ont posé)
        bus.addListener(EventPriority.LOW, (PlayerEvent.BreakSpeed e) -> { if (e.getPosition().isPresent() && cutter(e.getEntity()) && zone(e.getEntity().level(), e.getPosition().get()) != null) e.setNewSpeed(e.getNewSpeed() * 8f); });
        bus.addListener((PlayerEvent.HarvestCheck e) -> { if (cutter(e.getEntity()) && e.getLevel() instanceof Level l && zone(l, e.getPos()) != null && !e.getTargetBlock().is(net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL)) e.setCanHarvest(true); });
        bus.addListener(EventPriority.LOW, (ExplosionEvent.Detonate e) -> e.getAffectedBlocks().removeIf(p -> at(e.getLevel(), p)));
        bus.addListener((LivingDestroyBlockEvent e) -> { if (at(e.getEntity().level(), e.getPos())) e.setCanceled(true); });
        bus.addListener((PistonEvent.Pre e) -> {
            if (!(e.getLevel() instanceof ServerLevel l)) return;
            var r = e.getStructureHelper();
            if (r == null || !r.resolve()) return;
            List<BlockPos> all = new ArrayList<>(r.getToPush());
            all.addAll(r.getToDestroy());
            for (BlockPos p : all) if (at(l, p)) { e.setCanceled(true); return; }
        });
        bus.addListener(EventPriority.LOWEST, (BlockEvent.EntityPlaceEvent e) -> {
            if (!(e.getLevel() instanceof ServerLevel l) || !(e.getEntity() instanceof ServerPlayer p) || p.isCreative() || zone(l, e.getPos()) == null) return;
            // un bloc remis avec le découpeur à la ceinture fait partie de la structure
            if (p.getInventory().contains(s -> s.is(ModItems.HULL_CUTTER.get()))) return;
            live.placed.computeIfAbsent(l.dimension().location().toString(), k -> new LongOpenHashSet()).add(e.getPos().asLong());
            live.setDirty();
            PacketDistributor.sendToAllPlayers(new Placed(l.dimension().location().toString(), new long[]{e.getPos().asLong()}, true));
        });
        bus.addListener(EventPriority.LOWEST, (BlockEvent.BreakEvent e) -> {
            if (!(e.getLevel() instanceof ServerLevel l) || live == null) return;
            LongOpenHashSet s = live.placed.get(l.dimension().location().toString());
            if (s != null && s.remove(e.getPos().asLong())) { live.setDirty(); PacketDistributor.sendToAllPlayers(new Placed(l.dimension().location().toString(), new long[]{e.getPos().asLong()}, false)); }
        });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) sync(p); });
        bus.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("zone").requires(c -> c.hasPermission(2) || c.getEntity() instanceof ServerPlayer p && Staff.can(p, "zones"))
                .then(Commands.literal("liste").executes(c -> {
                    Protected d = get(c.getSource().getServer());
                    if (d.zones.isEmpty()) return say(c.getSource(), "Aucune zone incassable. Posez-en une avec le marqueur de zone.");
                    for (Zone z : d.zones) say(c.getSource(), "#" + z.id + " " + z.name + " · " + z.a.toShortString() + " → " + z.b.toShortString() + " · " + z.size() + " blocs" + (z.totale ? " · totale" : ""));
                    return d.zones.size();
                }))
                .then(Commands.literal("supprimer").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> {
                    boolean ok = get(c.getSource().getServer()).remove(IntegerArgumentType.getInteger(c, "id"));
                    return say(c.getSource(), ok ? "Zone supprimée : ses blocs redeviennent cassables." : "Zone introuvable.");
                })))
                .then(Commands.literal("nommer").then(Commands.argument("id", IntegerArgumentType.integer(1)).then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> {
                    Protected d = get(c.getSource().getServer());
                    int id = IntegerArgumentType.getInteger(c, "id");
                    String n = StringArgumentType.getString(c, "nom").trim();
                    for (int i = 0; i < d.zones.size(); i++) if (d.zones.get(i).id == id) {
                        Zone z = d.zones.get(i);
                        d.zones.set(i, new Zone(id, n.length() > 40 ? n.substring(0, 40) : n, z.dim, z.a, z.b, z.totale));
                        d.changed();
                        return say(c.getSource(), "Zone #" + id + " : " + n + ".");
                    }
                    return say(c.getSource(), "Zone introuvable.");
                }))))));
    }

    private static int say(CommandSourceStack s, String m) { s.sendSuccess(() -> Component.literal(m).withStyle(ChatFormatting.AQUA), false); return 1; }

    /** Auto-test : bornes, bloc posé par un joueur, sauvegarde. */
    public static String selfTest(ServerLevel l) {
        Protected d = get(l.getServer());
        Zone z = d.add(l, new BlockPos(5, 100, 5), new BlockPos(1, 90, 1), "test");
        try {
            if (!at(l, new BlockPos(1, 90, 1)) || !at(l, new BlockPos(5, 100, 5)) || at(l, new BlockPos(6, 95, 3))) return "bornes";
            d.placed.computeIfAbsent(l.dimension().location().toString(), k -> new LongOpenHashSet()).add(new BlockPos(2, 95, 2).asLong());
            if (at(l, new BlockPos(2, 95, 2))) return "bloc posé";
            Zone t = d.add(l, new BlockPos(2, 92, 2), new BlockPos(3, 93, 3), "totale", true); boolean ok = totale(l, new BlockPos(3, 93, 3)) && !totale(l, new BlockPos(4, 93, 3)) && load(d.save(new CompoundTag(), l.registryAccess()), l.registryAccess()).zones.getLast().totale; d.remove(t.id); if (!ok) return "zone totale";
            Protected r = load(d.save(new CompoundTag(), l.registryAccess()), l.registryAccess());
            return r.zones.size() == d.zones.size() && !r.placed.isEmpty() ? null : "sauvegarde";
        } finally { d.placed.clear(); d.remove(z.id); }
    }
}
