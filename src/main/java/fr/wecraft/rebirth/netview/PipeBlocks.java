package fr.wecraft.rebirth.netview;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Tronçons de tuyau fermés depuis le site (vanne d'isolement) : le gaz ou l'eau ne les traverse plus. */
public final class PipeBlocks extends SavedData {
    private final Set<String> blocked = new HashSet<>();
    private static PipeBlocks cached; private static MinecraftServer cachedServer;

    public static PipeBlocks get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(PipeBlocks::new, PipeBlocks::load), "rebirth_pipe_blocks");
        cachedServer = server;
        return cached;
    }

    public static String key(Level level, BlockPos pos) { return level.dimension().location() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ(); }

    public static boolean isBlocked(Level level, BlockPos pos) {
        return cached != null && !cached.blocked.isEmpty() && cached.blocked.contains(key(level, pos));
    }

    public boolean set(String key, boolean on) {
        boolean ch = on ? blocked.add(key) : blocked.remove(key);
        if (ch) setDirty();
        return ch;
    }

    public Set<String> all() { return blocked; }

    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { ListTag l = new ListTag(); for (String s : blocked) l.add(StringTag.valueOf(s)); t.put("b", l); return t; }
    static PipeBlocks load(CompoundTag t, HolderLookup.Provider r) { PipeBlocks p = new PipeBlocks(); for (Tag x : t.getList("b", Tag.TAG_STRING)) p.blocked.add(x.getAsString()); return p; }
}
