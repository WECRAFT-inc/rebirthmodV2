package fr.wecraft.rebirth.giant;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.chem.Chemistry;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Les machines centrales : quelques grosses installations qui font vivre tout le vaisseau. */
public final class Machines {
    private Machines() {}

    public static final GiantSpec FUSION = new GiantSpec("fusion_reactor", 5, 5, 5);
    public static final GiantSpec FUEL_CELL = new GiantSpec("fuel_cell", 3, 3, 2);
    public static final GiantSpec BATTERY = new GiantSpec("battery_bank", 3, 3, 2);
    public static final GiantSpec ELECTROLYZER = new GiantSpec("industrial_electrolyzer", 3, 4, 3);
    public static final GiantSpec RECYCLER = new GiantSpec("atmo_recycler", 3, 3, 3);
    public static final GiantSpec HVAC = new GiantSpec("hvac", 3, 3, 2);
    public static final GiantSpec WATER_TANK = new GiantSpec("water_tank", 3, 4, 3);

    static String w(double watts) { return PowerGrid.fmt(watts); }
    static String f(String fmt, Object... a) { return String.format(Locale.ROOT, fmt, a); }
    static double kPa(GasHolder h, Substance s) { return h.gas().kPa(s, h.volume()); }

    /** Tampon de gaz d'un port. */
    static Holders.Buffer buffer(GiantCoreBlockEntity be, double m3) { return new Holders.Buffer(m3, be::setChanged); }

    static void saveBuf(CompoundTag t, String k, Holders.Buffer b) { t.put(k, b.gas().save()); }
    static void loadBuf(CompoundTag t, String k, Holders.Buffer b) { if (t.contains(k)) { b.gas().clear(); b.gas().addAll(fr.wecraft.rebirth.chem.GasMix.load(t.getCompound(k))); } }

    /* ===================================================================== Réacteur à fusion */
    /**
     * Réacteur à fusion « Prométhée » : brûle l'hydrogène (le deutérium qu'il contient) dans un tore magnétique.
     * Jusqu'à 1,5 MW ; ~0,6 mol/s d'H₂ à pleine puissance. Démarrage : 20 s de montée en régime.
     */
    public static class Fusion extends GiantCoreBlockEntity {
        final Holders.Buffer h2 = buffer(this, 4.0);
        double spool; // 0..1

        public Fusion(BlockPos p, BlockState s) { super(ModBlockEntities.FUSION_REACTOR.get(), p, s); }
        @Override public GiantSpec spec() { return FUSION; }
        static double rated() { return RebirthConfig.FUSION_RATED_W.get(); }
        static double molPerJ() { return 1.0 / 2.5e6; }

        @Nullable @Override
        public GasHolder gasPort(int lx, int ly, int lz, Direction side) {
            return ly == 0 && lz == -2 && ((lx == -2 && side == Direction.WEST) || (lx == 2 && side == Direction.EAST)) ? h2 : null;
        }

        @Override protected void serverTick(ServerLevel level) {
            boolean fuel = h2.gas().get(Substance.H2) > 0.05;
            spool = Math.max(0, Math.min(1, spool + (fuel ? 1.0 / 400 : -1.0 / 200)));
            if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, intensity * rated() * 0.03);
        }
        @Override public double powerOffer() { return h2.gas().get(Substance.H2) > 0.05 ? rated() * spool : 0; }
        @Override public void powerResult(double fr, double producedW, double b) {
            double mol = producedW * 0.5 * molPerJ();
            h2.gas().add(Substance.H2, -Math.min(mol, h2.gas().get(Substance.H2)));
            intensity = (float) (producedW / rated());
            running = spool > 0.05;
        }
        @Override protected float spinSpeed() { return 9f; }
        @Override public String runSound() { return "giant.fusion"; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Régime %.0f %% · production %s / %s", spool * 100, w(intensity * rated()), w(rated()))));
            l.add(Component.literal(f("H₂ en entrée : %.1f mol (%.0f kPa)", h2.gas().get(Substance.H2), kPa(h2, Substance.H2))).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Ports H₂ : bas de chaque flanc, au milieu.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); saveBuf(t, "h2", h2); t.putDouble("spool", spool); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); loadBuf(t, "h2", h2); spool = t.getDouble("spool"); }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).addSource(sl, worldPosition); }
    }

    /* ===================================================================== Pile à combustible */
    /** Pile à combustible de secours : H₂ + ½ O₂ → eau + 250 kW. Prend le relais quand la production principale manque. */
    public static class FuelCell extends GiantCoreBlockEntity {
        final Holders.Buffer h2 = buffer(this, 2.0), o2 = buffer(this, 2.0);
        public FuelCell(BlockPos p, BlockState s) { super(ModBlockEntities.FUEL_CELL.get(), p, s); }
        @Override public GiantSpec spec() { return FUEL_CELL; }
        static final double RATED = 250_000, J_PER_MOL = 140_000;
        @Nullable @Override public GasHolder gasPort(int lx, int ly, int lz, Direction side) {
            if (ly != 0 || lz != -1) return null;
            return lx == -1 && side == Direction.WEST ? h2 : lx == 1 && side == Direction.EAST ? o2 : null;
        }
        @Override protected void serverTick(ServerLevel level) { if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, intensity * RATED * 0.4); }
        @Override public int powerPriority() { return 1; }
        @Override public double powerOffer() { return h2.gas().get(Substance.H2) > 0.05 && o2.gas().get(Substance.O2) > 0.03 ? RATED : 0; }
        @Override public void powerResult(double fr, double producedW, double b) {
            double mol = producedW * 0.5 / J_PER_MOL;
            h2.gas().add(Substance.H2, -Math.min(mol, h2.gas().get(Substance.H2)));
            o2.gas().add(Substance.O2, -Math.min(mol / 2, o2.gas().get(Substance.O2)));
            intensity = (float) (producedW / RATED); running = producedW > 1;
        }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Production %s / %s (secours : sert après la production principale)", w(intensity * RATED), w(RATED))));
            l.add(Component.literal(f("H₂ %.1f mol · O₂ %.1f mol", h2.gas().get(Substance.H2), o2.gas().get(Substance.O2))).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Ports : H₂ flanc gauche, O₂ flanc droit (en bas, à l'arrière).").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); saveBuf(t, "h2", h2); saveBuf(t, "o2", o2); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); loadBuf(t, "h2", h2); loadBuf(t, "o2", o2); }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).addSource(sl, worldPosition); }
    }

    /* ===================================================================== Batteries */
    /** Banc de batteries : 200 kWh, ±400 kW. Se charge avec le surplus, alimente le secours. */
    public static class Battery extends GiantCoreBlockEntity implements PowerGrid.BatteryInfo {
        static final double CAP = 720e6, RATE = 400_000;
        double stored = CAP * 0.5;
        public Battery(BlockPos p, BlockState s) { super(ModBlockEntities.BATTERY_BANK.get(), p, s); }
        @Override public GiantSpec spec() { return BATTERY; }
        @Override protected void serverTick(ServerLevel level) {}
        @Override public double batteryDischarge() { return stored > 1000 ? Math.min(RATE, stored * 2) : 0; }
        @Override public double batteryCharge() { return stored < CAP ? RATE : 0; }
        @Override public void powerResult(double fr, double producedW, double batteryW) {
            stored = Math.max(0, Math.min(CAP, stored + batteryW * 0.5));
            intensity = (float) (stored / CAP); running = Math.abs(batteryW) > 100;
            setChanged();
        }
        @Override public double storedJ() { return stored; }
        @Override public double capacityJ() { return CAP; }
        @Override public String runSound() { return null; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Charge %.0f %% (%.0f / %.0f kWh)", stored / CAP * 100, stored / 3.6e6, CAP / 3.6e6)));
        }
        @Override protected void saveClient(CompoundTag t) { t.putDouble("st", stored); }
        @Override protected void loadClient(CompoundTag t) { if (t.contains("st")) stored = t.getDouble("st"); }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).addSource(sl, worldPosition); }
    }

    /* ===================================================================== Électrolyseur industriel */
    /** Électrolyseur industriel : 1 mol/s d'eau → O₂ pour ~35 personnes. ~290 kW. Eau par le flanc gauche, O₂ en haut, H₂ flanc droit. */
    public static class Electrolyzer extends GiantCoreBlockEntity {
        final FluidTank water = new FluidTank(64_000, s -> s.getFluid().is(FluidTags.WATER)) { @Override protected void onContentsChanged() { setChanged(); } };
        final Holders.Buffer o2 = buffer(this, 4.0), h2 = buffer(this, 4.0);
        double waterDebt, want;
        public Electrolyzer(BlockPos p, BlockState s) { super(ModBlockEntities.INDUSTRIAL_ELECTROLYZER.get(), p, s); }
        @Override public GiantSpec spec() { return ELECTROLYZER; }
        static double rate() { return RebirthConfig.INDUSTRIAL_ELECTROLYZER_MOL_PER_SECOND.get(); }
        @Nullable @Override public GasHolder gasPort(int lx, int ly, int lz, Direction side) {
            if (lx == 0 && ly == 3 && lz == -1 && side == Direction.UP) return o2;
            if (lx == 1 && ly == 0 && lz == -1 && side == Direction.EAST) return h2;
            return null;
        }
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return lx == -1 && ly == 0 && lz == -1 && side == Direction.WEST ? water : null; }
        @Override public boolean vitalPower() { return true; }
        @Override public double powerDemand() { return want; }
        @Override protected void serverTick(ServerLevel level) {
            double mol = rate() / 20.0;
            if (fr.wecraft.rebirth.atmosphere.O2Boost.machineBoosted(worldPosition, level.getGameTime())) mol *= 2;
            boolean can = water.getFluidAmount() > mol * 18 + 1 && o2.gas().pressureKPa(o2.volume()) < 900 && h2.gas().pressureKPa(h2.volume()) < 900;
            want = can ? mol * 20 * Chemistry.ELECTROLYSIS_KJ * 1000 : 2000;
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            double done = can ? mol * fr : 0;
            if (done > 0) {
                waterDebt += done * 18.015;
                int whole = (int) Math.floor(waterDebt);
                if (whole > 0) { water.drain(whole, IFluidHandler.FluidAction.EXECUTE); waterDebt -= whole; }
                o2.gas().add(Substance.O2, done / 2); h2.gas().add(Substance.H2, done);
            }
            running = done > 0; intensity = (float) (done / Math.max(1e-9, mol));
            if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, want * fr * 0.15);
        }
        @Override protected float spinSpeed() { return 4f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Débit %.0f %% de %.2f mol/s d'eau · eau %d / 64 000 mB", intensity * 100, rate(), water.getFluidAmount())));
            l.add(Component.literal(f("Sortie O₂ %.0f kPa · sortie H₂ %.0f kPa", o2.gas().pressureKPa(o2.volume()), h2.gas().pressureKPa(h2.volume()))).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Ports : eau flanc gauche (bas), O₂ sur le dessus, H₂ flanc droit (bas).").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); saveBuf(t, "o2", o2); saveBuf(t, "h2", h2); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); loadBuf(t, "o2", o2); loadBuf(t, "h2", h2); }
    }

    /* ===================================================================== Recycleur atmosphérique */
    /**
     * Recycleur atmosphérique : aspire le CO₂ de toutes les pièces reliées à sa prise d'air (dessus) par les tuyaux et
     * les bouches ; avec de l'H₂ (flanc droit), réaction de Sabatier : CO₂ + 4 H₂ → CH₄ + 2 H₂O. L'eau ressort au flanc
     * gauche, le méthane (ou le CO₂ faute d'H₂) à l'arrière.
     */
    public static class Recycler extends GiantCoreBlockEntity {
        final Holders.Buffer h2 = buffer(this, 2.0), exhaust = buffer(this, 4.0);
        final FluidTank water = new FluidTank(32_000) { @Override protected void onContentsChanged() { setChanged(); } };
        double want, waterDebt, deposit; int served;
        /** Cartouche filtrante : le carbone du CO₂ capté l'encrasse peu à peu ; encrassée, le recycleur s'arrête. */
        final net.neoforged.neoforge.items.ItemStackHandler filter = new net.neoforged.neoforge.items.ItemStackHandler(1) { @Override protected void onContentsChanged(int s) { setChanged(); } };
        public Recycler(BlockPos p, BlockState s) { super(ModBlockEntities.ATMO_RECYCLER.get(), p, s); filter.setStackInSlot(0, new ItemStack(fr.wecraft.rebirth.registry.ModItems.FILTER_CARTRIDGE.get())); }
        boolean filterOk() { return filter.getStackInSlot(0).is(fr.wecraft.rebirth.registry.ModItems.FILTER_CARTRIDGE.get()); }
        void clog(double co2Mol) {
            ItemStack f = filter.getStackInSlot(0);
            if (!filterOk()) return;
            deposit += co2Mol * RebirthConfig.RECYCLER_FILTER_FOULING.get();
            double perPoint = RebirthConfig.FILTER_CARTRIDGE_CARBON_MOL.get() / f.getMaxDamage();
            int pts = (int) Math.floor(deposit / perPoint);
            if (pts <= 0) return;
            deposit -= pts * perPoint;
            if (f.getDamageValue() + pts >= f.getMaxDamage()) { filter.setStackInSlot(0, new ItemStack(fr.wecraft.rebirth.registry.ModItems.CLOGGED_FILTER.get())); deposit = 0; }
            else { f = f.copy(); f.setDamageValue(f.getDamageValue() + pts); filter.setStackInSlot(0, f); }
        }
        @Override public InteractionResult use(Player player) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            ItemStack hand = player.getMainHandItem();
            ItemStack cur = filter.getStackInSlot(0);
            if (hand.is(fr.wecraft.rebirth.registry.ModItems.FILTER_CARTRIDGE.get())) {
                filter.setStackInSlot(0, hand.split(1));
                if (!cur.isEmpty() && !player.getInventory().add(cur)) player.drop(cur, false);
                level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, .6f, 1.3f);
                player.displayClientMessage(Component.literal("Cartouche filtrante neuve en place.").withStyle(ChatFormatting.GREEN), true);
                return InteractionResult.CONSUME;
            }
            if (hand.isEmpty() && cur.is(fr.wecraft.rebirth.registry.ModItems.CLOGGED_FILTER.get())) {
                filter.setStackInSlot(0, ItemStack.EMPTY);
                if (!player.getInventory().add(cur)) player.drop(cur, false);
                player.displayClientMessage(Component.literal("Cartouche encrassée retirée : à nettoyer à la centrifugeuse.").withStyle(ChatFormatting.GOLD), true);
                return InteractionResult.CONSUME;
            }
            return super.use(player);
        }
        @Override protected void removed() { super.removed(); if (level != null && !filter.getStackInSlot(0).isEmpty()) net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), filter.getStackInSlot(0)); }
        @Override public GiantSpec spec() { return RECYCLER; }
        static double cap() { return RebirthConfig.RECYCLER_CO2_MOL_PER_SECOND.get(); }
        @Nullable @Override public GasHolder gasPort(int lx, int ly, int lz, Direction side) {
            if (lx == 1 && ly == 0 && lz == -1 && side == Direction.EAST) return h2;
            if (lx == 0 && ly == 0 && lz == -2 && side == Direction.NORTH) return exhaust;
            return null;
        }
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return lx == -1 && ly == 0 && lz == -1 && side == Direction.WEST ? water : null; }
        @Override public boolean vitalPower() { return true; }
        @Override public double powerDemand() { return want; }
        @Override public boolean hasGasPort(int lx, int ly, int lz) { return super.hasGasPort(lx, ly, lz) || (lx == 0 && ly == 2 && lz == -1); }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            List<Compartment> rooms = PipeReach.rooms(level, at(0, 2, -1), Direction.UP);
            served = rooms.size();
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            double budget = filterOk() ? cap() * fr : 0, removed = 0;
            double total = 0;
            for (Compartment c : rooms) total += Math.max(0, c.co2KPa() - 0.04);
            if (total > 0) for (Compartment c : rooms) {
                double share = Math.max(0, c.co2KPa() - 0.04) / total;
                double take = Math.min(c.co2Moles(), budget * share);
                c.addCo2(-take); removed += take;
            }
            want = 8000 + (total > 0 ? cap() * 45_000 : 0);
            double hAvail = h2.gas().get(Substance.H2), sab = Math.min(removed, hAvail / 4);
            if (sab > 0 && water.getSpace() > 40) {
                h2.gas().add(Substance.H2, -sab * 4);
                exhaust.gas().add(Substance.CH4, sab);
                waterDebt += sab * 2 * 18.015;
                int whole = (int) Math.floor(waterDebt);
                if (whole > 0) { water.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, whole), IFluidHandler.FluidAction.EXECUTE); waterDebt -= whole; }
            } else sab = 0;
            exhaust.gas().add(Substance.CO2, removed - sab);
            clog(removed);
            if (exhaust.gas().pressureKPa(exhaust.volume()) > 1500) exhaust.gas().clear(); // purge vers l'extérieur
            running = removed > 1e-4; intensity = (float) Math.min(1, removed / Math.max(1e-9, cap()));
            Thermal.addJoules(level, worldPosition, want * fr * 0.3);
        }
        @Override protected float spinSpeed() { return 12f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("%d pièce(s) desservie(s) · captage %.0f %% de %.1f mol/s de CO₂", served, intensity * 100, cap())));
            l.add(Component.literal(f("H₂ %.1f mol · eau produite %d mB", h2.gas().get(Substance.H2), water.getFluidAmount())).withStyle(ChatFormatting.GRAY));
            ItemStack fs = filter.getStackInSlot(0);
            l.add(Component.literal(filterOk() ? f("Cartouche filtrante : usée à %d %%", Math.round(100.0 * fs.getDamageValue() / Math.max(1, fs.getMaxDamage())))
                    : fs.isEmpty() ? "⚠ Aucune cartouche filtrante : recycleur arrêté. Clic droit avec une cartouche." : "⚠ Cartouche encrassée : recycleur arrêté. Main vide pour la retirer, puis une neuve.")
                    .withStyle(filterOk() ? ChatFormatting.GRAY : ChatFormatting.RED));
            l.add(Component.literal("Prise d'air : dessus (tuyaux vers les bouches) · H₂ flanc droit · eau flanc gauche · rejets à l'arrière.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); saveBuf(t, "h2", h2); saveBuf(t, "ex", exhaust); t.put("filter", filter.serializeNBT(r)); t.putDouble("dep", deposit); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); loadBuf(t, "h2", h2); loadBuf(t, "ex", exhaust);
            if (t.contains("filter")) filter.deserializeNBT(r, t.getCompound("filter"));
            deposit = t.getDouble("dep");
        }
    }

    /* ===================================================================== Climatisation */
    /** Climatiseur central : chauffe ou refroidit les pièces reliées à sa prise d'air vers leur consigne (21 °C par défaut). 300 kW thermiques. */
    public static class Hvac extends GiantCoreBlockEntity {
        static final double THERMAL_W = 300_000, COP = 3.0;
        double want; int served; double moved;
        public Hvac(BlockPos p, BlockState s) { super(ModBlockEntities.HVAC.get(), p, s); }
        @Override public GiantSpec spec() { return HVAC; }
        @Override public boolean vitalPower() { return true; }
        @Override public double powerDemand() { return want; }
        @Override public boolean hasGasPort(int lx, int ly, int lz) { return lx == 0 && ly == 2 && lz == -1; }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            List<Compartment> rooms = PipeReach.rooms(level, at(0, 2, -1), Direction.UP);
            served = rooms.size();
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            double need = 0;
            for (Compartment c : rooms) need += Math.abs(Thermal.setpoint(c) - c.temperature()) * Thermal.capacity(c) * 0.05;
            double scale = need > THERMAL_W ? THERMAL_W / need : 1;
            moved = 0;
            for (Compartment c : rooms) {
                double j = (Thermal.setpoint(c) - c.temperature()) * Thermal.capacity(c) * 0.05 * scale * fr;
                Thermal.addJoules(c, j);
                moved += Math.abs(j);
            }
            want = 3000 + Math.min(need, THERMAL_W) / COP;
            running = moved > 100; intensity = (float) Math.min(1, moved / THERMAL_W);
        }
        @Override protected float spinSpeed() { return 14f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("%d pièce(s) desservie(s) · %s thermiques échangés", served, w(moved))));
            l.add(Component.literal("Prise d'air sur le dessus, reliée par tuyaux aux bouches des pièces. Consigne : site, page Environnement.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /* ===================================================================== Citerne d'eau */
    /** Citerne de 256 m³… non : 256 seaux (256 000 mB). Raccords sur toutes les faces du bas et sur le dessus. */
    public static class WaterTank extends GiantCoreBlockEntity {
        final FluidTank water = new FluidTank(256_000, s -> s.getFluid().is(FluidTags.WATER)) { @Override protected void onContentsChanged() { setChanged(); } };
        public WaterTank(BlockPos p, BlockState s) { super(ModBlockEntities.WATER_TANK.get(), p, s); }
        @Override public GiantSpec spec() { return WATER_TANK; }
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return ly == 0 || side == Direction.UP ? water : null; }
        @Override protected void serverTick(ServerLevel level) { intensity = water.getFluidAmount() / 256_000f; running = false; }
        @Override public String runSound() { return null; }
        @Override protected void info(List<Component> l) { l.add(Component.literal(f("Eau : %d / 256 000 mB (%.0f %%)", water.getFluidAmount(), intensity * 100))); }
        @Override protected void saveClient(CompoundTag t) { t.putInt("w", water.getFluidAmount()); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); }
    }
}
