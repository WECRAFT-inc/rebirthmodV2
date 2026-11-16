package fr.wecraft.rebirth.section;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Copie côté client des sections de la dimension courante et de leurs blocs.
 * Classe commune (aucune dépendance au rendu) : le rendu lit {@link Entry#version} pour savoir quand reconstruire.
 */
public final class ClientSections {
    public static final class Entry {
        public final Section section;
        public final BlockState[] states;
        public volatile int version;

        Entry(Section section) {
            this.section = section;
            this.states = new BlockState[section.volume()];
            java.util.Arrays.fill(states, Blocks.AIR.defaultBlockState());
        }

        public BlockState stateAtStorage(BlockPos storagePos) {
            if (!section.containsStorage(storagePos)) return Blocks.AIR.defaultBlockState();
            return states[section.indexOfStorage(storagePos)];
        }
    }

    private static final Int2ObjectMap<Entry> ENTRIES = new Int2ObjectOpenHashMap<>();
    private static volatile List<Entry> snapshot = List.of();

    public static synchronized void define(List<Section> sections) {
        Int2ObjectMap<Entry> next = new Int2ObjectOpenHashMap<>();
        for (Section s : sections) {
            Entry old = ENTRIES.get(s.id);
            // Conserve les blocs si la géométrie n'a pas changé
            if (old != null && old.section.volume() == s.volume() && old.section.storageOrigin.equals(s.storageOrigin)
                    && old.section.transform.floor == s.transform.floor && old.section.transform.yaw == s.transform.yaw
                    && old.section.worldMin.equals(s.worldMin)) {
                next.put(s.id, old);
            } else {
                next.put(s.id, new Entry(s));
            }
        }
        ENTRIES.clear();
        ENTRIES.putAll(next);
        snapshot = List.copyOf(ENTRIES.values());
    }

    public static synchronized void applySnapshot(int id, int[] states) {
        Entry e = ENTRIES.get(id);
        if (e == null) return;
        int n = Math.min(states.length, e.states.length);
        for (int i = 0; i < n; i++) e.states[i] = Block.stateById(states[i]);
        e.version++;
    }

    public static synchronized void applyDelta(int id, int[] indices, int[] states) {
        Entry e = ENTRIES.get(id);
        if (e == null) return;
        for (int i = 0; i < indices.length && i < states.length; i++) {
            if (indices[i] >= 0 && indices[i] < e.states.length) e.states[indices[i]] = Block.stateById(states[i]);
        }
        e.version++;
    }

    public static synchronized void clear() {
        ENTRIES.clear();
        snapshot = List.of();
    }

    public static Collection<Entry> all() {
        return snapshot;
    }

    public static List<Entry> inDimension(ResourceKey<Level> dim) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : snapshot) if (e.section.dimension.equals(dim)) out.add(e);
        return out;
    }

    @Nullable
    public static Entry get(int id) {
        for (Entry e : snapshot) if (e.section.id == id) return e;
        return null;
    }

    private ClientSections() {}
}
