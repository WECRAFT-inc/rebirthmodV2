package fr.wecraft.rebirth.atmosphere;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.power.PowerGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Réserves centrales du vaisseau : oxygène, azote, hydrogène (deutérium), CO₂ capté, méthane, et l'eau des citernes.
 *
 * <pre>
 *   citernes d'eau ──► électrolyseur ──► O₂ + H₂ ──► RÉSERVES ──► bouches de toutes les pièces
 *                                         H₂ ──► réacteur à fusion
 *   pièces ──CO₂──► recycleur (cartouche filtrante) ──► CO₂ / CH₄ en réserve
 * </pre>
 *
 * Plus de tuyaux : les machines centrales et les bouches puisent et versent directement dans ces réserves. Chaque pièce
 * garde son propre air ; ses bouches la ramènent vers 101,3 kPa dont 21,2 kPa d'O₂ tant que le pont est sous tension
 * et la réserve non vide. Une pièce percée garde ses grilles verrouillées (on ne vide pas la réserve dans l'espace).
 */
public final class ShipStores extends SavedData {
    private static final String NAME = "rebirth_ship_stores";
    public static final double ROOM_KPA = 101.3, ROOM_O2_KPA = 21.2, CO2_OK_KPA = 0.04;

    public double o2, n2, h2, co2, ch4, nh3;
    /** Citernes d'eau (clés PowerGrid « dimension|pos »). */
    private final Set<String> tanks = new HashSet<>();
    /** Pièces ventilées au dernier passage (bouches en mode normal ou remplissage, sous tension). */
    private final List<Compartment> ventilated = new ArrayList<>();
    /** Bilans de la dernière seconde (mol/s), pour l'affichage. */
    public double lastSupplied, lastRecovered, lastScrubbed, lastProducedO2;
    public int roomsServed, roomsStarved;

    private static ShipStores cached;
    private static MinecraftServer cachedServer;

    public static ShipStores get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ShipStores::fresh, ShipStores::load), NAME);
        cachedServer = server;
        return cached;
    }

    private static ShipStores fresh() {
        ShipStores s = new ShipStores();
        s.o2 = RebirthConfig.STORE_O2_START.get();
        s.n2 = RebirthConfig.STORE_N2_START.get();
        s.h2 = RebirthConfig.STORE_H2_START.get();
        return s;
    }

    public static double capO2() { return RebirthConfig.STORE_O2_CAP.get(); }
    public static double capN2() { return RebirthConfig.STORE_N2_CAP.get(); }
    public static double capH2() { return RebirthConfig.STORE_H2_CAP.get(); }
    public static double capCo2() { return 20_000; }
    public static double capCh4() { return 10_000; }

    /* ------------------------------------------------------------------ gaz */

    public double amount(Substance s) {
        return switch (s) { case O2 -> o2; case N2 -> n2; case H2 -> h2; case CO2 -> co2; case CH4 -> ch4; case NH3 -> nh3; default -> 0; };
    }

    public double cap(Substance s) {
        return switch (s) { case O2 -> capO2(); case N2 -> capN2(); case H2 -> capH2(); case CO2 -> capCo2(); case CH4 -> capCh4(); case NH3 -> 10_000; default -> 0; };
    }

    public double space(Substance s) { return Math.max(0, cap(s) - amount(s)); }

    /** Prend jusqu'à mol ; renvoie ce qui a été pris. */
    public double take(Substance s, double mol) {
        double t = Math.max(0, Math.min(mol, amount(s)));
        set(s, amount(s) - t);
        return t;
    }

    /** Verse jusqu'à mol (dans la limite de la capacité) ; renvoie ce qui a été versé. */
    public double put(Substance s, double mol) {
        double t = Math.max(0, Math.min(mol, space(s)));
        set(s, amount(s) + t);
        return t;
    }

    private void set(Substance s, double v) {
        switch (s) { case O2 -> o2 = v; case N2 -> n2 = v; case H2 -> h2 = v; case CO2 -> co2 = v; case CH4 -> ch4 = v; case NH3 -> nh3 = v; default -> {} }
        setDirty();
    }

    /* ------------------------------------------------------------------ eau */

    public void addTank(ServerLevel l, BlockPos p) { if (tanks.add(PowerGrid.key(l, p))) setDirty(); }
    public void removeTank(ServerLevel l, BlockPos p) { if (tanks.remove(PowerGrid.key(l, p))) setDirty(); }

    private List<IFluidHandler> tankHandlers(MinecraftServer server) {
        List<IFluidHandler> out = new ArrayList<>();
        for (String k : new ArrayList<>(tanks)) {
            ServerLevel l = PowerGrid.levelAt(server, k);
            BlockPos p = PowerGrid.posAt(k);
            if (l == null || !l.isLoaded(p)) continue;
            if (l.getBlockEntity(p) instanceof fr.wecraft.rebirth.giant.Machines.WaterTank wt) out.add(wt.tank());
        }
        return out;
    }

    /** Eau disponible dans toutes les citernes (mB). */
    public int water(MinecraftServer server) {
        int n = 0;
        for (IFluidHandler h : tankHandlers(server)) n += h.getFluidInTank(0).getAmount();
        return n;
    }

    public int waterCapacity(MinecraftServer server) {
        int n = 0;
        for (IFluidHandler h : tankHandlers(server)) n += h.getTankCapacity(0);
        return n;
    }

    /** Puise de l'eau dans les citernes, la plus pleine d'abord ; renvoie les mB obtenus. */
    public int drainWater(MinecraftServer server, int mB) {
        int left = mB;
        List<IFluidHandler> hs = tankHandlers(server);
        hs.sort((a, b) -> Integer.compare(b.getFluidInTank(0).getAmount(), a.getFluidInTank(0).getAmount()));
        for (IFluidHandler h : hs) {
            if (left <= 0) break;
            left -= h.drain(left, IFluidHandler.FluidAction.EXECUTE).getAmount();
        }
        return mB - left;
    }

    /** Verse de l'eau (eau recyclée) ; renvoie les mB acceptés. */
    public int fillWater(MinecraftServer server, int mB) {
        int left = mB;
        for (IFluidHandler h : tankHandlers(server)) {
            if (left <= 0) break;
            left -= h.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, left), IFluidHandler.FluidAction.EXECUTE);
        }
        return mB - left;
    }

    /* ------------------------------------------------------------------ pièces */

    /** Pièces actuellement ventilées (pour le recycleur et le climatiseur). */
    public List<Compartment> ventilatedRooms() { return ventilated; }

    /**
     * Le recycleur capte jusqu'à budget mol de CO₂ dans les pièces ventilées, au prorata de leur excès ; renvoie ce qu'il
     * a capté.
     */
    public double scrub(double budget) {
        if (budget <= 0) return 0;
        double total = 0;
        for (Compartment c : ventilated) total += Math.max(0, c.co2KPa() - CO2_OK_KPA);
        if (total <= 0) return 0;
        double removed = 0;
        for (Compartment c : ventilated) {
            double share = Math.max(0, c.co2KPa() - CO2_OK_KPA) / total;
            double t = Math.min(c.co2Moles(), budget * share);
            c.addCo2(-t);
            removed += t;
        }
        lastScrubbed += removed;
        return removed;
    }

    /** Une fois par seconde : chaque pièce échange avec les réserves selon le mode de ses bouches. */
    void tickRooms(MinecraftServer server) {
        ventilated.clear();
        double normal = RebirthConfig.VENT_MOL_PER_SECOND.get(), fast = RebirthConfig.VENT_FAST_MOL_PER_SECOND.get();
        double supplied = 0, recovered = 0;
        int served = 0, starved = 0;
        PowerGrid grid = PowerGrid.get(server);
        for (ServerLevel level : server.getAllLevels()) {
            CompartmentManager m = CompartmentManager.get(level);
            for (Compartment c : new ArrayList<>(m.all())) {
                if (c.status() != Compartment.Status.SEALED) continue;
                int nNormal = 0, nFill = 0, nDrain = 0;
                for (long v : c.vents()) {
                    BlockPos vp = BlockPos.of(v);
                    if (!level.isLoaded(vp) || !(level.getBlockEntity(vp) instanceof VentBlockEntity vb) || vb.isGrille() || !vb.isOpen()) continue;
                    if (grid.lightState(level, vp) == 0) continue;   // pont ou pièce hors tension : ventilateur arrêté
                    switch (vb.mode()) { case NORMAL -> nNormal++; case FILL -> nFill++; case DRAIN -> nDrain++; default -> {} }
                }
                double vol = Math.max(1, c.volume());
                var gas = c.gas();
                if (nDrain > 0) {
                    // Vider la pièce : l'air repart en réserve (O₂ et N₂ récupérés, CO₂ capté, le reste rejeté)
                    double budget = nDrain * fast, tot = gas.total();
                    if (tot > 1e-6) {
                        double f = Math.min(1, budget / tot);
                        var out = gas.takeFraction(f);
                        recovered += put(Substance.O2, out.get(Substance.O2)) + put(Substance.N2, out.get(Substance.N2));
                        put(Substance.CO2, out.get(Substance.CO2));
                        m.setDirty();
                    }
                    continue;
                }
                int n = nNormal + nFill;
                if (n == 0) continue;
                ventilated.add(c);
                double budget = nNormal * normal + nFill * fast;
                // O₂ d'abord, puis l'azote pour compléter la pression
                double needO2 = Math.max(0, Gas.moles(ROOM_O2_KPA, vol) - gas.get(Substance.O2));
                double gotO2 = take(Substance.O2, Math.min(needO2, budget));
                gas.add(Substance.O2, gotO2);
                budget -= gotO2;
                double needAll = Math.max(0, Gas.moles(ROOM_KPA, vol) - gas.total());
                double gotN2 = take(Substance.N2, Math.min(needAll, budget));
                gas.add(Substance.N2, gotN2);
                // trop d'O₂ (ou de pression) : la reprise d'air renvoie l'excédent en réserve
                double extraO2 = gas.get(Substance.O2) - Gas.moles(ROOM_O2_KPA * 1.08, vol);
                if (extraO2 > 0) { double t = Math.min(extraO2, normal * n); gas.add(Substance.O2, -t); put(Substance.O2, t); recovered += t; }
                supplied += gotO2 + gotN2;
                if (gotO2 + gotN2 > 0) m.setDirty();
                served++;
                if (needO2 - gotO2 > 0.5 && o2 < 1) starved++;
            }
        }
        // Récupération lente de l'azote (fuites internes, recyclage des déchets)
        put(Substance.N2, RebirthConfig.STORE_N2_RECOVERY.get());
        lastSupplied = supplied; lastRecovered = recovered; roomsServed = served; roomsStarved = starved;
    }

    /** Remet à zéro les compteurs « par seconde » avant le passage des machines. */
    void resetCounters() { lastScrubbed = 0; lastProducedO2 = 0; }

    public String summary(MinecraftServer server) {
        return String.format(Locale.ROOT, "O₂ %.0f / %.0f mol · N₂ %.0f / %.0f mol · H₂ %.0f mol · eau %d L · %d pièce(s) ventilée(s)",
                o2, capO2(), n2, capN2(), h2, water(server) / 1000, roomsServed);
    }

    /* ------------------------------------------------------------------ sauvegarde */

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putDouble("o2", o2); t.putDouble("n2", n2); t.putDouble("h2", h2); t.putDouble("co2", co2); t.putDouble("ch4", ch4); t.putDouble("nh3", nh3);
        ListTag l = new ListTag();
        for (String k : tanks) l.add(StringTag.valueOf(k));
        t.put("tanks", l);
        return t;
    }

    private static ShipStores load(CompoundTag t, HolderLookup.Provider r) {
        ShipStores s = new ShipStores();
        s.o2 = t.getDouble("o2"); s.n2 = t.getDouble("n2"); s.h2 = t.getDouble("h2"); s.co2 = t.getDouble("co2"); s.ch4 = t.getDouble("ch4"); s.nh3 = t.getDouble("nh3");
        for (var e : t.getList("tanks", 8)) s.tanks.add(e.getAsString());
        return s;
    }

    /* ------------------------------------------------------------------ tic */

    @net.neoforged.bus.api.SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        MinecraftServer srv = e.getServer();
        int t = srv.getTickCount();
        ShipStores s = get(srv);
        if (t % 20 == 0) s.tickRooms(srv);
        if (t % 20 == 1) s.resetCounters();
    }
}
