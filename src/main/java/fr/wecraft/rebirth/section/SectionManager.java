package fr.wecraft.rebirth.section;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.gravity.GravityZoneManager;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Registre global des sections pivotées (sauvegardé avec l'Overworld).
 * Les blocs réels de chaque section vivent dans la dimension {@link #STORAGE} ; le vaisseau n'en voit qu'une projection.
 */
public class SectionManager extends SavedData {
    public static final ResourceKey<Level> STORAGE = ResourceKey.create(Registries.DIMENSION, RebirthMod.id("sections"));
    private static final String DATA_NAME = "rebirth_sections";
    /** Espacement des sections dans la dimension de stockage (blocs). */
    private static final int SLOT_SPACING = 512;
    public static final int MAX_SIZE = 128;

    private final Map<String, Section> byName = new LinkedHashMap<>();
    private final Int2ObjectMap<Section> byId = new Int2ObjectOpenHashMap<>();
    private int nextId = 1;

    /** Modifications de blocs à envoyer aux clients, par section (indices locaux). */
    private final transient Int2ObjectMap<IntSet> pendingChanges = new Int2ObjectOpenHashMap<>();

    private static volatile SectionManager instance;

    public static SectionManager get(MinecraftServer server) {
        SectionManager m = server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(SectionManager::new, SectionManager::load, null), DATA_NAME);
        instance = m;
        return m;
    }

    /** Accès rapide depuis les chemins chauds (collisions) ; null si le serveur n'est pas démarré. */
    @Nullable
    public static SectionManager current() {
        return instance;
    }

    public static void reset() {
        instance = null;
    }

    @Nullable
    public static ServerLevel storageLevel(MinecraftServer server) {
        return server.getLevel(STORAGE);
    }

    // ------------------------------------------------------------------ Requêtes

    public Collection<Section> all() {
        return byName.values();
    }

    @Nullable
    public Section byName(String name) {
        return byName.get(name);
    }

    @Nullable
    public Section byId(int id) {
        return byId.get(id);
    }

    public List<Section> inDimension(ResourceKey<Level> dim) {
        List<Section> out = new ArrayList<>();
        for (Section s : byName.values()) if (s.dimension.equals(dim)) out.add(s);
        return out;
    }

    @Nullable
    public Section atStorage(BlockPos storagePos) {
        int slot = Math.floorDiv(storagePos.getX(), SLOT_SPACING);
        Section s = byId.get(slot);
        return s != null && s.containsStorage(storagePos) ? s : null;
    }

    // ------------------------------------------------------------------ Création / suppression

    /**
     * Crée une section sur le volume monde donné. Les blocs déjà présents y sont transférés dans le stockage
     * (même état de bloc, position pivotée), puis le volume monde est vidé.
     */
    public Section create(MinecraftServer server, ServerLevel world, String name, BlockPos a, BlockPos b, Direction floor, int yaw) {
        ServerLevel storage = storageLevel(server);
        if (storage == null) throw new IllegalStateException("Dimension de stockage absente");
        int id = nextId++;
        BlockPos origin = new BlockPos(id * SLOT_SPACING, 0, 0);
        Section s = new Section(id, name, world.dimension(), a, b, origin, floor, yaw);
        byName.put(name, s);
        byId.put(id, s);
        setDirty();

        forceLoad(storage, s, true);
        transferWorldToStorage(world, storage, s);

        GravityZoneManager.get(world).put(world, GravityZone.of(zoneName(s), s.worldMin, s.worldMax,
                Vec3.atLowerCornerOf(floor.getNormal()), 1.0));
        broadcastDefinitions(server);
        for (ServerPlayer p : world.players()) sendSnapshot(p, s, storage);
        return s;
    }

    public boolean remove(MinecraftServer server, String name, boolean restore) {
        Section s = byName.remove(name);
        if (s == null) return false;
        byId.remove(s.id);
        setDirty();
        ServerLevel storage = storageLevel(server);
        ServerLevel world = server.getLevel(s.dimension);
        if (storage != null && world != null && restore) transferStorageToWorld(storage, world, s);
        if (storage != null) {
            clearStorage(storage, s);
            forceLoad(storage, s, false);
        }
        if (world != null) GravityZoneManager.get(world).remove(world, zoneName(s));
        broadcastDefinitions(server);
        return true;
    }

    public static String zoneName(Section s) {
        return "section_" + s.name;
    }

    private void transferWorldToStorage(ServerLevel world, ServerLevel storage, Section s) {
        for (BlockPos wp : BlockPos.betweenClosed(s.worldMin, s.worldMax)) {
            BlockState state = world.getBlockState(wp);
            if (state.isAir()) continue;
            BlockPos sp = s.worldToStorage(wp);
            CompoundTag beTag = saveBlockEntity(world, wp);
            storage.setBlock(sp, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            loadBlockEntity(storage, sp, beTag);
        }
        for (BlockPos wp : BlockPos.betweenClosed(s.worldMin, s.worldMax)) {
            world.removeBlockEntity(wp);
            world.setBlock(wp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private void transferStorageToWorld(ServerLevel storage, ServerLevel world, Section s) {
        for (BlockPos sp : BlockPos.betweenClosed(s.storageOrigin, s.storageOrigin.offset(s.sx - 1, s.sy - 1, s.sz - 1))) {
            BlockState state = storage.getBlockState(sp);
            if (state.isAir()) continue;
            BlockPos wp = s.storageToWorld(sp);
            CompoundTag beTag = saveBlockEntity(storage, sp);
            world.setBlock(wp, state, Block.UPDATE_ALL);
            loadBlockEntity(world, wp, beTag);
        }
    }

    private void clearStorage(ServerLevel storage, Section s) {
        for (BlockPos sp : BlockPos.betweenClosed(s.storageOrigin, s.storageOrigin.offset(s.sx - 1, s.sy - 1, s.sz - 1))) {
            storage.removeBlockEntity(sp);
            storage.setBlock(sp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Nullable
    private static CompoundTag saveBlockEntity(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? null : be.saveWithoutMetadata(level.registryAccess());
    }

    private static void loadBlockEntity(ServerLevel level, BlockPos pos, @Nullable CompoundTag tag) {
        if (tag == null) return;
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            be.loadWithComponents(tag, level.registryAccess());
            be.setChanged();
        }
    }

    /** Garde les chunks de stockage chargés (et donc les machines actives) tant que la section existe. */
    public void forceLoad(ServerLevel storage, Section s, boolean load) {
        ChunkPos a = new ChunkPos(s.storageOrigin);
        ChunkPos b = new ChunkPos(s.storageOrigin.offset(s.sx - 1, 0, s.sz - 1));
        for (int x = a.x; x <= b.x; x++)
            for (int z = a.z; z <= b.z; z++) storage.setChunkForced(x, z, load);
    }

    public void forceLoadAll(MinecraftServer server) {
        ServerLevel storage = storageLevel(server);
        if (storage == null) return;
        for (Section s : byName.values()) forceLoad(storage, s, true);
    }

    // ------------------------------------------------------------------ Synchronisation

    /** Appelé (mixin) à chaque bloc modifié dans la dimension de stockage. */
    public void onStorageBlockChanged(BlockPos pos) {
        Section s = atStorage(pos);
        if (s == null) return;
        pendingChanges.computeIfAbsent(s.id, k -> new IntOpenHashSet()).add(s.indexOfStorage(pos));
    }

    public void flush(MinecraftServer server) {
        if (pendingChanges.isEmpty()) return;
        ServerLevel storage = storageLevel(server);
        if (storage == null) {
            pendingChanges.clear();
            return;
        }
        for (Int2ObjectMap.Entry<IntSet> e : pendingChanges.int2ObjectEntrySet()) {
            Section s = byId.get(e.getIntKey());
            ServerLevel world = s == null ? null : server.getLevel(s.dimension);
            if (world == null) continue;
            int[] indices = e.getValue().toIntArray();
            int[] states = new int[indices.length];
            for (int i = 0; i < indices.length; i++) {
                BlockPos sp = s.storageFromIndex(indices[i]);
                states[i] = sp == null ? 0 : Block.getId(storage.getBlockState(sp));
            }
            PacketDistributor.sendToPlayersInDimension(world, new SectionPayloads.Delta(s.id, indices, states));
        }
        pendingChanges.clear();
    }

    public void broadcastDefinitions(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendDefinitions(p);
    }

    public void sendDefinitions(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SectionPayloads.Definitions(inDimension(player.level().dimension())));
    }

    /** Envoie à un joueur la définition et le contenu complet des sections de sa dimension. */
    public void syncPlayer(ServerPlayer player) {
        sendDefinitions(player);
        ServerLevel storage = storageLevel(player.server);
        if (storage == null) return;
        for (Section s : inDimension(player.level().dimension())) sendSnapshot(player, s, storage);
    }

    public void sendSnapshot(ServerPlayer player, Section s, ServerLevel storage) {
        int[] states = new int[s.volume()];
        for (int i = 0; i < states.length; i++) {
            BlockPos sp = s.storageFromIndex(i);
            states[i] = sp == null ? 0 : Block.getId(storage.getBlockState(sp));
        }
        PacketDistributor.sendToPlayer(player, new SectionPayloads.Snapshot(s.id, states));
    }

    // ------------------------------------------------------------------ Persistance

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Section s : byName.values()) list.add(s.save());
        tag.put("sections", list);
        tag.putInt("nextId", nextId);
        return tag;
    }

    private static SectionManager load(CompoundTag tag, HolderLookup.Provider registries) {
        SectionManager m = new SectionManager();
        ListTag list = tag.getList("sections", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Section s = Section.load(list.getCompound(i));
            m.byName.put(s.name, s);
            m.byId.put(s.id, s);
        }
        m.nextId = Math.max(tag.getInt("nextId"), 1);
        return m;
    }
}
