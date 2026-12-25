package fr.wecraft.rebirth.stock;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.blockentity.GasTankBlockEntity;
import fr.wecraft.rebirth.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Inventaire automatique du vaisseau, toutes les 30 s : on parcourt les coffres (et tout stockage d'objets) et les
 * réservoirs des pièces pressurisées du vaisseau, et on additionne les ressources.
 *   vivres (rations, en points de nutrition), fournitures médicales, pièces de rechange : objets ;
 *   eau, ergols (carburant), oxygène (cuves de gaz + LOX), matière noire (cuves dédiées) : réservoirs.
 * Le site applique ensuite les erreurs de comptage (objets seulement) et les recomptes de la soute.
 */
public final class ShipInventory {
    private ShipInventory() {}

    public static final TagKey<Item> PARTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("rebirth", "spare_parts"));
    public static final TagKey<Item> MEDS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("rebirth", "medical_supplies"));
    private static final Map<ServerLevel, Set<LevelChunk>> CHUNKS = new WeakHashMap<>();
    private static JsonObject last;
    private static int ticks;

    public static void onChunkLoad(ChunkEvent.Load e) {
        if (e.getLevel() instanceof ServerLevel sl && e.getChunk() instanceof LevelChunk c)
            CHUNKS.computeIfAbsent(sl, k -> Collections.newSetFromMap(new IdentityHashMap<>())).add(c);
    }
    public static void onChunkUnload(ChunkEvent.Unload e) {
        if (e.getLevel() instanceof ServerLevel sl && e.getChunk() instanceof LevelChunk c) {
            Set<LevelChunk> s = CHUNKS.get(sl); if (s != null) s.remove(c);
        }
    }
    public static void onTick(ServerTickEvent.Post e) {
        if (++ticks % 600 != 37) return;
        try { last = scan(e.getServer()); } catch (Exception ex) { /* inventaire suivant */ }
    }

    /** Dernier inventaire (null tant qu'aucun balayage n'a eu lieu). */
    public static JsonObject json() { return last; }

    private static boolean inShip(CompartmentManager cm, BlockPos p) {
        if (cm.at(p) != null) return true;
        for (Direction d : Direction.values()) if (cm.at(p.relative(d)) != null) return true;
        return false;
    }

    static final double PIPE_MB = 250;

    /** Taux de remplissage en eau des réservoirs raccordés à un réseau de conduites. */
    static double netFill(ServerLevel level, fr.wecraft.rebirth.water.WaterNetworks.Net n) {
        double amt = 0, cap = 0;
        for (fr.wecraft.rebirth.water.WaterNetworks.End e : n.ends) {
            IFluidHandler f = level.getCapability(Capabilities.FluidHandler.BLOCK, e.pos(), e.side());
            if (f == null) continue;
            for (int t = 0; t < f.getTanks(); t++) {
                FluidStack fs = f.getFluidInTank(t);
                if (!fs.isEmpty() && fs.getFluid().is(FluidTags.WATER)) amt += fs.getAmount();
                if (fs.isEmpty() || fs.getFluid().is(FluidTags.WATER)) cap += f.getTankCapacity(t);
            }
        }
        return cap <= 0 ? 0 : Math.min(1, amt / cap);
    }

    public static JsonObject scan(MinecraftServer server) {
        long rations = 0, nutrition = 0, meds = 0, parts = 0, containers = 0;
        double water = 0, waterCap = 0, fuel = 0, fuelCap = 0, o2kg = 0;
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        java.util.Map<fr.wecraft.rebirth.water.WaterNetworks.Net, Double> pipeFill = new IdentityHashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            CompartmentManager cm = CompartmentManager.get(level);
            if (cm.all().isEmpty()) continue;
            Set<LevelChunk> chunks = CHUNKS.get(level);
            if (chunks == null) continue;
            for (LevelChunk ch : chunks.toArray(new LevelChunk[0])) {
                for (BlockEntity be : ch.getBlockEntities().values().toArray(new BlockEntity[0])) {
                    BlockPos pos = be.getBlockPos();
                    if (!inShip(cm, pos)) continue;
                    // objets
                    if (be instanceof Container c) {
                        if (!seen.add(c)) continue;
                        containers++;
                        for (int i = 0; i < c.getContainerSize(); i++) {
                            long[] r = count(c.getItem(i)); rations += r[0]; nutrition += r[1]; meds += r[2]; parts += r[3];
                        }
                    } else {
                        IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
                        if (h != null && seen.add(h)) {
                            for (int i = 0; i < h.getSlots(); i++) {
                                long[] r = count(h.getStackInSlot(i)); rations += r[0]; nutrition += r[1]; meds += r[2]; parts += r[3];
                            }
                        }
                    }
                    // eau contenue dans les conduites : 250 mB par tronçon, au taux de remplissage moyen de son réseau
                    if (be instanceof fr.wecraft.rebirth.water.WaterPipeBlockEntity) {
                        fr.wecraft.rebirth.water.WaterNetworks.Net n = fr.wecraft.rebirth.water.WaterNetworks.get(level).netOf(level, pos);
                        double fill = n == null ? 0 : pipeFill.computeIfAbsent(n, k -> netFill(level, k));
                        water += PIPE_MB * fill; waterCap += PIPE_MB;
                        continue;
                    }
                    // gaz
                    if (be instanceof GasTankBlockEntity g && seen.add(g)) o2kg += g.gas().get(Substance.O2) * 0.032;
                    if (be instanceof fr.wecraft.rebirth.giant.Cuves.Gaz g && seen.add(g)) o2kg += g.gas().get(Substance.O2) * 0.032;
                    // liquides
                    for (Direction d : new Direction[]{null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                        IFluidHandler f = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, d);
                        if (f == null || !seen.add(f)) continue;
                        for (int t = 0; t < f.getTanks(); t++) {
                            FluidStack fs = f.getFluidInTank(t);
                            if (fs.isEmpty()) continue;
                            Fluid fl = fs.getFluid();
                            double mb = fs.getAmount(), cap = f.getTankCapacity(t);
                            if (fl.is(FluidTags.WATER)) { water += mb; waterCap += cap; }
                            else if (is(fl, ModFluids.ERGOL) || is(fl, ModFluids.LIQUID_METHANE) || is(fl, ModFluids.LIQUID_HYDROGEN)) { fuel += mb; fuelCap += cap; }
                            else if (is(fl, ModFluids.LIQUID_OXYGEN)) o2kg += mb * 1.141;
                        }
                    }
                }
            }
        }
        JsonObject o = new JsonObject();
        o.addProperty("t", System.currentTimeMillis());
        o.addProperty("containers", containers);
        o.addProperty("rations", rations);
        o.addProperty("food", nutrition);
        o.addProperty("meds", meds);
        o.addProperty("parts", parts);
        o.addProperty("water", Math.round(water / 1000.0 * 10) / 10.0);      // m³ (1 000 mB)
        o.addProperty("waterCap", Math.round(waterCap / 1000.0 * 10) / 10.0);
        o.addProperty("fuel", Math.round(fuel / 1000.0 * 10) / 10.0);
        o.addProperty("fuelCap", Math.round(fuelCap / 1000.0 * 10) / 10.0);
        o.addProperty("o2", Math.round(o2kg * 10) / 10.0);                 // kg
        double am = fr.wecraft.rebirth.nav.Navigation.fuel();
        o.addProperty("am", Math.round(am * 100) / 100.0);                  // g
        o.addProperty("amCap", fr.wecraft.rebirth.nav.Navigation.tankCount() * fr.wecraft.rebirth.RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get());
        return o;
    }

    private static boolean is(Fluid f, ModFluids.Entry e) { return f == e.source.get() || f == e.flowing.get(); }

    /** [rations, nutrition, médical, pièces] */
    private static long[] count(ItemStack st) {
        long[] r = new long[4];
        if (st.isEmpty()) return r;
        int n = st.getCount();
        FoodProperties f = st.get(DataComponents.FOOD);
        if (f != null) { r[0] = n; r[1] = (long) n * f.nutrition(); }
        else if (st.is(MEDS)) r[2] = n;
        else if (st.is(PARTS)) r[3] = n;
        else if (st.getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock) {
            var cont = st.get(DataComponents.CONTAINER);
            if (cont != null) for (ItemStack in : cont.nonEmptyItems()) { long[] q = count(in); for (int i = 0; i < 4; i++) r[i] += q[i]; }
        }
        return r;
    }
}
