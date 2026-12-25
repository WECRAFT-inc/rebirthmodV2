package fr.wecraft.rebirth.chip;

import java.util.HashMap;
import java.util.Map;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chip.ShipLightBlock.Ambiance;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Ambiance lumineuse du vaisseau : chaque seconde, chaque éclairage de bord chargé prend la couleur de la phase de
 * session (horaire réglé sur la console) ou de l'alerte (générale, ou de sa pièce).
 */
public final class ShipLights {
    private ShipLights() {}

    private static final int PER_TICK = 600;
    private static final Map<ServerLevel, Integer> CURSOR = new HashMap<>();
    private static int ticks;

    public static Ambiance alertColor(String level) {
        if (level == null) return null;
        return switch (level) { case "1", "2" -> Ambiance.ALERTE_JAUNE; case "3" -> Ambiance.ALERTE_ORANGE; default -> Ambiance.ALERTE_ROUGE; };
    }

    public static Ambiance phaseAmbiance() {
        return switch (ChipData.phaseNow().key()) {
            case "briefing" -> Ambiance.BRIEFING; case "jour" -> Ambiance.JOUR; case "releve" -> Ambiance.RELEVE;
            case "nuit" -> Ambiance.NUIT; case "rapport" -> Ambiance.RAPPORT; default -> Ambiance.HORS;
        };
    }

    /** Ambiance voulue pour un éclairage (côté éclairé = facing). */
    /** Captures d'essai : le monde de test n'a pas de quoi alimenter vingt-neuf salles. */
    public static boolean essai;
    public static Ambiance current(Level level, BlockPos pos, Direction facing) {
        if (!(level instanceof ServerLevel sl)) return Ambiance.JOUR;
        String room = null;
        CompartmentManager cm = CompartmentManager.get(sl);
        Compartment c = cm.at(pos.relative(facing));
        if (c == null) for (Direction d : Direction.values()) { c = cm.at(pos.relative(d)); if (c != null) break; }
        if (c != null) room = ShipSnapshot.roomId(sl, c);
        Ambiance fl = fr.wecraft.rebirth.eject.Ejection.flash(sl, pos);
        if (fl != null) return fl;                            // séquence d'éjection : clignotement rouge
        if (isOff(sl, pos)) return Ambiance.ETEINT;           // éteint à l'interrupteur
        int power = fr.wecraft.rebirth.power.PowerGrid.get(sl.getServer()).lightState(sl, pos);
        if (power == 0) return Ambiance.ETEINT;
        if (power == 1 && !essai) return Ambiance.ALERTE_ROUGE;      // éclairage de secours (délestage, pénurie)
        Ambiance a = alertColor(ChipData.alarmFor(room));
        return a != null ? a : phaseAmbiance();
    }

    public static void onTick(ServerTickEvent.Post e) {
        if (++ticks % 5 != 0) return;
        for (ServerLevel level : e.getServer().getAllLevels()) {
            Store st = store(level);
            if (st.lights.isEmpty()) continue;
            LongArrayList all = new LongArrayList(st.lights);
            int from = CURSOR.getOrDefault(level, 0), n = all.size(), done = 0;
            for (int i = 0; i < Math.min(PER_TICK, n); i++) {
                long l = all.getLong((from + i) % n);
                BlockPos p = BlockPos.of(l);
                if (!level.isLoaded(p)) continue;
                BlockState s = level.getBlockState(p);
                if (!(s.getBlock() instanceof ShipLightBlock)) { st.lights.remove(l); st.setDirty(); continue; }
                Ambiance want = current(level, p, s.getValue(ShipLightBlock.FACING));
                if (s.getValue(ShipLightBlock.AMBIANCE) != want) { level.setBlock(p, s.setValue(ShipLightBlock.AMBIANCE, want), Block.UPDATE_CLIENTS); done++; }
            }
            CURSOR.put(level, (from + PER_TICK) % Math.max(1, n));
        }
    }

    /** Positions des éclairages de bord de cette dimension (pour le réseau électrique). */
    public static LongOpenHashSet positions(ServerLevel level) { return store(level).lights; }

    public static void add(ServerLevel level, BlockPos pos) { Store s = store(level); if (s.lights.add(pos.asLong())) s.setDirty(); }
    public static void remove(ServerLevel level, BlockPos pos) { Store s = store(level); boolean ch = s.lights.remove(pos.asLong()); ch |= s.off.remove(pos.asLong()); if (ch) s.setDirty(); }

    /** Éclairage éteint à l'interrupteur ? */
    public static boolean isOff(ServerLevel level, BlockPos pos) { return store(level).off.contains(pos.asLong()); }

    /** Allume ou éteint un éclairage (interrupteur) et met son bloc à jour tout de suite. */
    public static void setOff(ServerLevel level, BlockPos pos, boolean off) {
        Store s = store(level);
        if (off ? s.off.add(pos.asLong()) : s.off.remove(pos.asLong())) s.setDirty();
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof ShipLightBlock) {
            Ambiance want = current(level, pos, st.getValue(ShipLightBlock.FACING));
            if (st.getValue(ShipLightBlock.AMBIANCE) != want) level.setBlock(pos, st.setValue(ShipLightBlock.AMBIANCE, want), Block.UPDATE_CLIENTS);
        }
    }

    static Store store(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_ship_lights");
    }

    public static final class Store extends SavedData {
        final LongOpenHashSet lights = new LongOpenHashSet(), off = new LongOpenHashSet();
        static Store load(CompoundTag t, HolderLookup.Provider r) { Store s = new Store(); for (long l : t.getLongArray("l")) s.lights.add(l); for (long l : t.getLongArray("off")) s.off.add(l); return s; }
        @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { t.put("l", new LongArrayTag(lights.toLongArray())); t.put("off", new LongArrayTag(off.toLongArray())); return t; }
    }
}
