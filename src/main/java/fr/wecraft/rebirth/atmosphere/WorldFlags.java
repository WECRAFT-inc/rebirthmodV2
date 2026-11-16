package fr.wecraft.rebirth.atmosphere;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Réglages d'atmosphère enregistrés avec le monde (prioritaires sur la config) :
 * vide forcé ou non par dimension, décompression explosive active ou non.
 */
public final class WorldFlags extends SavedData {
    final Map<String, Boolean> vacuum = new HashMap<>();
    boolean decompression = true;

    @Nullable
    private static WorldFlags cached;
    @Nullable
    private static MinecraftServer cachedServer;

    public static WorldFlags get(MinecraftServer server) {
        if (cachedServer != server || cached == null) {
            cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(WorldFlags::new, WorldFlags::load), "rebirth_world_flags");
            cachedServer = server;
        }
        return cached;
    }

    /** Réglage forcé du vide pour cette dimension, ou null (pas de réglage : défaut du mod puis config). */
    @Nullable
    public Boolean vacuum(String dim) {
        return vacuum.get(dim);
    }

    public void setVacuum(String dim, @Nullable Boolean v) {
        if (v == null) vacuum.remove(dim);
        else vacuum.put(dim, v);
        setDirty();
    }

    public boolean decompression() {
        return decompression;
    }

    public void setDecompression(boolean v) {
        decompression = v;
        setDirty();
    }

    /** Au démarrage : indique dans le journal quelles dimensions sont sans air. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onStarted(net.neoforged.neoforge.event.server.ServerStartedEvent e) {
        cached = null;
        for (net.minecraft.server.level.ServerLevel l : e.getServer().getAllLevels())
            fr.wecraft.rebirth.RebirthMod.LOGGER.info("Atmosphère : {} → {}", l.dimension().location(), CompartmentManager.isVacuumDimension(l) ? "VIDE (pas d'air hors compartiments)" : "air respirable");
    }

    static WorldFlags load(CompoundTag t, HolderLookup.Provider p) {
        WorldFlags f = new WorldFlags();
        CompoundTag v = t.getCompound("vacuum");
        for (String k : v.getAllKeys()) f.vacuum.put(k, v.getBoolean(k));
        f.decompression = !t.contains("decompression") || t.getBoolean("decompression");
        return f;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        CompoundTag v = new CompoundTag();
        vacuum.forEach(v::putBoolean);
        t.put("vacuum", v);
        t.putBoolean("decompression", decompression);
        return t;
    }
}
