package fr.wecraft.rebirth.giant;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.item.GasCylinderItem;
import fr.wecraft.rebirth.nav.MeridianNav;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModFluids;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.shield.ForceField;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Cuves de gaz, de liquides cryogéniques et de matière noire, catalyseur à ergol, projecteur de bouclier : autrefois un bloc chacun, ce sont
 * des machines entières. Les anciens petits blocs déjà posés marchent toujours ; leur objet pose désormais la grande.
 */
public final class Cuves {
    private Cuves() {}
    public static final GiantSpec GAZ = new GiantSpec("cuve_gaz", 3, 5, 3), CRYO = new GiantSpec("cuve_cryo", 3, 3, 5), NOIRE = new GiantSpec("cuve_noire", 3, 5, 3),
            ERGOL = new GiantSpec("catalyseur_ergol", 5, 4, 3), BOUCLIER = new GiantSpec("projecteur_bouclier", 5, 6, 5);
    /** Une grande cuve vaut huit petites. */
    public static final int FOIS = 8;
    private static final int CY = 0xFF62E6F2, BL = 0xFF6FA8FF, VI = 0xFFC08AFF, AM = 0xFFFFB648, MU = 0xFF8FA8B0, RO = 0xFFFF6B5E;
    private static String f(String s, Object... a) { return String.format(Locale.FRANCE, s, a); }

    /** Écran tenu à jour : renvoyé aux clients dès que ce qu'il affiche change. */
    abstract static class Cuve extends GiantCoreBlockEntity implements Cadran {
        private int montre;
        Cuve(BlockEntityType<?> t, BlockPos p, BlockState s) { super(t, p, s); }
        final void ecran() {
            if (ticks % 10 != 0 || level == null) return; Lecture l = lecture(); int k = java.util.Objects.hash(l.gros(), l.ligne(), l.couleur(), java.util.Arrays.hashCode(java.util.Arrays.stream(l.niveaux()).mapToLong(v -> Math.round(v * 60)).toArray()));
            if (k == montre) return; montre = k; envoyer();
        }
        final void envoyer() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); saveClient(t); }
    }

    /* ===================================================================== gaz comprimés */
    /** Quatre bouteilles sur une même rampe : raccords au ras du sol sur les quatre côtés, et au sommet. */
    public static final class Gaz extends Cuve {
        private final Holders.Buffer buffer = new Holders.Buffer(RebirthConfig.TANK_VOLUME_M3.get() * FOIS, this::setChanged);
        private boolean ouverte = true;
        public Gaz(BlockPos p, BlockState s) { super(ModBlockEntities.CUVE_GAZ.get(), p, s); }
        @Override public GiantSpec spec() { return GAZ; }
        public Holders.Buffer buffer() { return buffer; }
        public GasMix gas() { return buffer.gas(); }
        private static boolean raccord(int ly, Direction side) { return ly == 0 && side.getAxis().isHorizontal() || ly == GAZ.h() - 1 && side == Direction.UP; }
        @Nullable @Override public GasHolder gasPort(int lx, int ly, int lz, Direction side) { return ouverte && raccord(ly, side) ? buffer : null; }
        /** Cases de la machine où un tuyau peut se brancher. */
        public List<BlockPos> raccords() {
            List<BlockPos> l = new java.util.ArrayList<>(); GiantSpec s = GAZ;
            for (int x = s.minX(); x <= s.maxX(); x++) for (int z = 0; z < s.d(); z++) { if (x == s.minX() || x == s.maxX() || z == 0 || z == s.d() - 1) l.add(at(x, 0, -z)); l.add(at(x, s.h() - 1, -z)); }
            return l;
        }
        @Override protected void serverTick(ServerLevel l) { running = ouverte && gas().total() > 1; intensity = running ? 0.4f : 0; ecran(); }
        @Override public String runSound() { return null; }
        @Override public float[] vitre() { return new float[]{-4.6f, 28.6f, 6.75f, 17, 12.6f}; }
        @Override public Lecture lecture() {
            double k = buffer.pressureKPa(); String g = gas().total() < 1 ? "vide" : GasPipeBlock.composition(gas());
            return Lecture.un(ouverte ? "VANNE OUVERTE" : "VANNE FERMÉE", k < 1000 ? f("%.0f kPa", k) : f("%.1f MPa", k / 1000), g, ouverte ? CY : RO, Math.min(1, k / 30_000));
        }
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS; ItemStack s = p.getMainHandItem();
            if (s.getItem() instanceof GasCylinderItem) {
                Holders.Buffer b = new Holders.Buffer(GasCylinderItem.volume(), () -> {}); b.gas().addAll(GasCylinderItem.getGas(s)); Holders.equalize(buffer, b); GasCylinderItem.setGas(s, b.gas()); setChanged();
                p.displayClientMessage(Component.translatable("info.rebirth.tank.cylinder", f("%.0f", buffer.pressureKPa())), true); return InteractionResult.CONSUME;
            }
            if (p.isShiftKeyDown()) {
                ouverte = !ouverte; GasNetworks.get((ServerLevel) level).markDirty(); envoyer(); level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1, 0.6f);
                p.displayClientMessage(Component.translatable(ouverte ? "info.rebirth.tank.valve_open" : "info.rebirth.tank.valve_closed"), true); return InteractionResult.CONSUME;
            }
            return super.use(p);
        }
        @Override protected void info(List<Component> l) {
            l.add(Component.translatable(ouverte ? "info.rebirth.tank.valve_open" : "info.rebirth.tank.valve_closed").withStyle(ouverte ? ChatFormatting.GREEN : ChatFormatting.RED));
            l.add(Component.translatable("info.rebirth.tank.gas", f("%.1f", buffer.pressureKPa()), f("%.1f", buffer.volume()), f("%.1f", gas().total()))); l.add(Component.literal(GasPipeBlock.composition(gas())).withStyle(ChatFormatting.DARK_AQUA)); l.add(Component.translatable("info.rebirth.tank.hint"));
        }
        /** Démontée : son contenu s'échappe dans la pièce. */
        @Override protected void removed() { super.removed(); if (level instanceof ServerLevel l) { CompartmentManager m = CompartmentManager.get(l); Compartment c = m.adjacentTo(worldPosition); if (c != null) { c.gas().addAll(gas()); m.setDirty(); } } }
        @Override public void demo() { super.demo(); gas().add(Substance.O2, buffer.volume() * 5200); }
        @Override protected void saveClient(CompoundTag t) { t.put("gas", gas().save()); t.putBoolean("ouverte", ouverte); }
        @Override protected void loadClient(CompoundTag t) { if (t.contains("gas")) { gas().clear(); gas().addAll(GasMix.load(t.getCompound("gas"))); } if (t.contains("ouverte")) ouverte = t.getBoolean("ouverte"); }
    }
    /** La grande cuve de gaz à laquelle appartient cette case, s'il y en a une. */
    @Nullable public static Gaz gaz(BlockGetter l, BlockPos p) { var b = l.getBlockEntity(p); return b instanceof Gaz g ? g : b instanceof GiantPartBlockEntity q && q.coreBe() instanceof Gaz g ? g : null; }

    /* ===================================================================== liquides cryogéniques */
    public static final class Cryo extends Cuve {
        private final FluidTank tank = new FluidTank((int) Math.min(Integer.MAX_VALUE, (long) RebirthConfig.CRYO_TANK_CAPACITY_MB.get() * FOIS), s -> ModFluids.of(s) != null) { @Override protected void onContentsChanged() { setChanged(); } };
        public Cryo(BlockPos p, BlockState s) { super(ModBlockEntities.CUVE_CRYO.get(), p, s); }
        @Override public GiantSpec spec() { return CRYO; }
        public FluidTank tank() { return tank; }
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return ly == 0 || side == Direction.UP ? tank : null; }
        @Override protected void serverTick(ServerLevel l) {
            running = !tank.isEmpty(); intensity = running ? 0.3f : 0; ecran();
            if (running && ticks % 7 == 0) { BlockPos e = at(0, 2, -3); l.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, e.getX() + 0.5, e.getY() + 1.05, e.getZ() + 0.5, 0, 0, 0.35, 0, 0.09); }
        }
        @Override public String runSound() { return null; }
        @Override public float[] vitre() { return new float[]{2.6f, 22.6f, 7.35f, 17.4f, 12.8f}; }
        @Override public void demo() { super.demo(); tank.setFluid(ModFluids.LIQUID_OXYGEN.stack(tank.getCapacity() * 7 / 10)); }
        private double plein() { return tank.getFluidAmount() / (double) tank.getCapacity(); }
        @Override public Lecture lecture() { return Lecture.un("NIVEAU", f("%.0f %%", plein() * 100), tank.isEmpty() ? "vide" : tank.getFluid().getHoverName().getString(), BL, plein()); }
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            if (FluidUtil.getFluidHandler(p.getMainHandItem()).isPresent()) { FluidUtil.interactWithFluidHandler(p, InteractionHand.MAIN_HAND, tank); return InteractionResult.CONSUME; }
            return super.use(p);
        }
        @Override protected void info(List<Component> l) { l.add(Component.translatable("info.rebirth.tank.liquid", tank.isEmpty() ? Component.translatable("tooltip.rebirth.empty") : tank.getFluid().getHoverName(), tank.getFluidAmount(), tank.getCapacity())); l.add(Component.literal("Remplir ou vider : bouteille cryogénique, seau ou tuyaux, au ras du sol ou par le dessus.").withStyle(ChatFormatting.DARK_GRAY)); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("tank", tank.writeToNBT(r, new CompoundTag())); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); tank.readFromNBT(r, t.getCompound("tank")); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = super.getUpdateTag(r); t.put("tank", tank.writeToNBT(r, new CompoundTag())); return t; }
        @Override public void handleUpdateTag(CompoundTag t, HolderLookup.Provider r) { super.handleUpdateTag(t, r); tank.readFromNBT(r, t.getCompound("tank")); }
    }

    /* ===================================================================== matière noire */
    /** Carburant des sauts. Son contenu est tenu par la navigation : il compte même quand la cuve n'est pas chargée. */
    public static final class Noire extends Cuve {
        private double grammes, dernier = -1;
        public Noire(BlockPos p, BlockState s) { super(ModBlockEntities.CUVE_NOIRE.get(), p, s); }
        @Override public GiantSpec spec() { return NOIRE; }
        /** Ce qu'elle contient, ou ce qu'elle contenait au moment d'être démontée. */
        public double charge() { return dernier >= 0 ? dernier : level instanceof ServerLevel ? Navigation.tank(level, worldPosition) : grammes; }
        private static double max() { return RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get(); }
        @Override protected void serverTick(ServerLevel l) { grammes = Navigation.tank(l, worldPosition); if (ticks == 1 && !Navigation.tankKeys().contains(Navigation.tankKey(l, worldPosition))) Navigation.setTank(l, worldPosition, grammes); running = grammes > 0; intensity = running ? (float) (0.35 + 0.65 * grammes / max()) : 0; ecran(); }
        @Override protected float spinSpeed() { return 3f; }
        @Override public float[] vitre() { return new float[]{0, 15.4f, 7.55f, 19, 13.4f}; }
        @Override public Lecture lecture() { return Lecture.un("MATIÈRE NOIRE", f("%.2f g", grammes), f("sur %.0f g", max()), VI, grammes / max()); }
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS; ItemStack s = p.getMainHandItem(); if (!s.is(ModItems.ANTIMATTER_CAPSULE.get())) return super.use(p);
            double a = Navigation.tank(level, worldPosition), plus = RebirthConfig.ANTIMATTER_CAPSULE_G.get(); if (a + plus > max() + 1e-9) { p.displayClientMessage(Component.translatable("info.rebirth.antimatter.full"), true); return InteractionResult.CONSUME; }
            Navigation.setTank(level, worldPosition, a + plus); s.consume(1, p); MeridianNav.changed(); level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.8f, 1.4f);
            p.displayClientMessage(Component.translatable("info.rebirth.antimatter.level", f("%.2f", a + plus), f("%.2f", max())), true); return InteractionResult.CONSUME;
        }
        @Override protected void info(List<Component> l) {
            l.add(Component.translatable("info.rebirth.antimatter.level", f("%.2f", grammes), f("%.2f", max())));
            l.add(Component.translatable("info.rebirth.antimatter.ship", f("%.2f", Navigation.fuel()), Navigation.tankCount(), Component.translatable("info.rebirth.antimatter.mode." + Navigation.fuelMode())).withStyle(ChatFormatting.GRAY));
        }
        @Override protected void removed() { super.removed(); if (level instanceof ServerLevel) { dernier = Navigation.tank(level, worldPosition); Navigation.removeTank(level, worldPosition); MeridianNav.changed(); } }
        @Override public void demo() { super.demo(); grammes = max() * 0.74; }
        @Override protected void saveClient(CompoundTag t) { t.putDouble("g", grammes); }
        @Override protected void loadClient(CompoundTag t) { grammes = t.getDouble("g"); }
    }
    /** Le bloc garde la charge dans l'objet quand on le démonte, et la rend quand on le repose. */
    public static final class NoireBlock extends GiantCoreBlock {
        public NoireBlock(Properties p) { super(p, NOIRE, () -> ModBlockEntities.CUVE_NOIRE.get(), Noire::new); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity e, ItemStack i) {
            super.setPlacedBy(l, p, s, e, i); if (l instanceof ServerLevel) { Double g = i.get(ModDataComponents.ANTIMATTER.get()); Navigation.setTank(l, p, g == null ? 0 : g); MeridianNav.changed(); }
        }
        @Override protected List<ItemStack> getDrops(BlockState s, net.minecraft.world.level.storage.loot.LootParams.Builder b) {
            ItemStack i = new ItemStack(ModItems.ANTIMATTER_TANK.get()); if (b.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof Noire n && n.charge() > 0) i.set(ModDataComponents.ANTIMATTER.get(), n.charge()); return List.of(i);
        }
    }
    /** La cuve de matière noire, grande ou petite, à laquelle appartient cette case ; null : ce n'en est pas une. */
    @Nullable public static BlockPos noire(BlockGetter l, BlockPos p) {
        if (l.getBlockState(p).getBlock() instanceof fr.wecraft.rebirth.block.AntimatterTankBlock || l.getBlockState(p).getBlock() instanceof NoireBlock) return p.immutable();
        return l.getBlockEntity(p) instanceof GiantPartBlockEntity q && q.coreBe() instanceof Noire n ? n.getBlockPos() : null;
    }

    /* ===================================================================== catalyseur à ergol */
    /** Méthane et oxygène, liquéfiés depuis les réserves centrales ou amenés par tuyaux : 1 mol pour 2, et l'ergol sort devant. */
    public static final class Ergol extends Cuve {
        public static final int CAP = 64_000; private static final double WATTS = 60_000;
        private final FluidTank lox = cuve(ModFluids.LIQUID_OXYGEN), ch4 = cuve(ModFluids.LIQUID_METHANE), ergol = cuve(ModFluids.ERGOL);
        private double dO, dC, dE, veut;
        public Ergol(BlockPos p, BlockState s) { super(ModBlockEntities.CATALYSEUR_ERGOL.get(), p, s); }
        private FluidTank cuve(ModFluids.Entry e) { return new FluidTank(CAP, e::is) { @Override protected void onContentsChanged() { setChanged(); } }; }
        @Override public GiantSpec spec() { return ERGOL; }
        private final IFluidHandler prise = new IFluidHandler() {
            private FluidTank de(int i) { return i == 0 ? lox : i == 1 ? ch4 : ergol; }
            @Override public int getTanks() { return 3; }
            @Override public FluidStack getFluidInTank(int t) { return de(t).getFluid(); }
            @Override public int getTankCapacity(int t) { return CAP; }
            @Override public boolean isFluidValid(int t, FluidStack s) { return t < 2 && de(t).isFluidValid(s); }
            @Override public int fill(FluidStack s, FluidAction a) { return ModFluids.LIQUID_OXYGEN.is(s) ? lox.fill(s, a) : ModFluids.LIQUID_METHANE.is(s) ? ch4.fill(s, a) : 0; }
            @Override public FluidStack drain(FluidStack s, FluidAction a) { return ergol.drain(s, a); }
            @Override public FluidStack drain(int n, FluidAction a) { return ergol.drain(n, a); }
        };
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return ly == 0 ? prise : null; }
        @Override public double powerDemand() { return veut; }
        @Override protected void serverTick(ServerLevel l) {
            if (ticks % 20 == 0) {
                ShipStores st = ShipStores.get(l.getServer()); int mb = Math.min(ch4.getSpace(), 800);
                if (mb > 0) { double mol = st.take(Substance.CH4, mb * Substance.CH4.molesPerMb()); ch4.fill(ModFluids.LIQUID_METHANE.stack((int) Math.floor(mol / Substance.CH4.molesPerMb())), IFluidHandler.FluidAction.EXECUTE); }
                mb = Math.min(lox.getSpace(), 1600);
                if (mb > 0 && st.o2 > 2000) { double mol = st.take(Substance.O2, mb * Substance.O2.molesPerMb()); lox.fill(ModFluids.LIQUID_OXYGEN.stack((int) Math.floor(mol / Substance.O2.molesPerMb())), IFluidHandler.FluidAction.EXECUTE); }
            }
            double mol = RebirthConfig.ERGOL_CH4_MOL_PER_SECOND.get() * 4 / 20, c = mol / Substance.CH4.molesPerMb(), o = 2 * mol / Substance.O2.molesPerMb();
            boolean peut = ch4.getFluidAmount() >= Math.ceil(dC + c) && lox.getFluidAmount() >= Math.ceil(dO + o) && ergol.getSpace() >= Math.ceil(dE + c + o) && !Damage.get(l.getServer()).broken(l, worldPosition);
            veut = peut ? WATTS : 1000; double k = peut ? PowerGrid.get(l.getServer()).fraction(l, worldPosition) : 0;
            if (k > 0.05) {
                dC += c * k; dO += o * k; dE += (c + o) * k; int a = (int) dC, b = (int) dO, e = (int) dE; dC -= a; dO -= b; dE -= e;
                if (a > 0) ch4.drain(a, IFluidHandler.FluidAction.EXECUTE); if (b > 0) lox.drain(b, IFluidHandler.FluidAction.EXECUTE); if (e > 0) ergol.fill(ModFluids.ERGOL.stack(e), IFluidHandler.FluidAction.EXECUTE);
            }
            running = k > 0.05; intensity = (float) k; ecran();
        }
        @Override protected float spinSpeed() { return 5f; }
        @Override public float[] vitre() { return new float[]{0, 17.6f, 4.75f, 18.4f, 13.4f}; }
        @Override public Lecture lecture() {
            return new Lecture(running ? "EN MARCHE" : "EN ATTENTE", "", running ? "mélange 1 CH4 pour 2 O2" : lox.getFluidAmount() < 100 ? "manque d'oxygène" : ch4.getFluidAmount() < 100 ? "manque de méthane" : ergol.getSpace() < 100 ? "cuve d'ergol pleine" : "pas de courant", running ? AM : MU,
                    new double[]{lox.getFluidAmount() / (double) CAP, ch4.getFluidAmount() / (double) CAP, ergol.getFluidAmount() / (double) CAP}, new String[]{"LOX", "CH4", "ERGOL"}, new int[]{BL, 0xFFFF8A4C, AM});
        }
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            if (FluidUtil.getFluidHandler(p.getMainHandItem()).isPresent()) { FluidUtil.interactWithFluidHandler(p, InteractionHand.MAIN_HAND, prise); return InteractionResult.CONSUME; }
            return super.use(p);
        }
        @Override protected void info(List<Component> l) { l.add(Component.translatable("info.rebirth.ergol.tanks", lox.getFluidAmount(), ch4.getFluidAmount(), ergol.getFluidAmount(), CAP)); l.add(Component.translatable("info.rebirth.ergol.hint")); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putDouble("dO", dO); t.putDouble("dC", dC); t.putDouble("dE", dE); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); dO = t.getDouble("dO"); dC = t.getDouble("dC"); dE = t.getDouble("dE"); }
        @Override public void demo() { super.demo(); lox.setFluid(ModFluids.LIQUID_OXYGEN.stack(CAP * 6 / 10)); ch4.setFluid(ModFluids.LIQUID_METHANE.stack(CAP * 8 / 10)); ergol.setFluid(ModFluids.ERGOL.stack(CAP * 45 / 100)); }
        @Override protected void saveClient(CompoundTag t) { t.putInt("lox", lox.getFluidAmount()); t.putInt("ch4", ch4.getFluidAmount()); t.putInt("ergol", ergol.getFluidAmount()); }
        @Override protected void loadClient(CompoundTag t) { lox.setFluid(ModFluids.LIQUID_OXYGEN.stack(t.getInt("lox"))); ch4.setFluid(ModFluids.LIQUID_METHANE.stack(t.getInt("ch4"))); ergol.setFluid(ModFluids.ERGOL.stack(t.getInt("ergol"))); }
    }

    /* ===================================================================== projecteur de bouclier */
    /** 220 kW en marche, 12 kW en veille ; il tient le bouclier du vaisseau tant qu'il est servi. */
    public static final class Bouclier extends Cuve {
        private boolean marche; private float charge, solidite; private int nombre; private String etat = "";
        public Bouclier(BlockPos p, BlockState s) { super(ModBlockEntities.PROJECTEUR_BOUCLIER.get(), p, s); }
        @Override public GiantSpec spec() { return BOUCLIER; }
        @Override public double powerDemand() { return marche ? fr.wecraft.rebirth.shield.ForceFieldGeneratorBlockEntity.ON_W : fr.wecraft.rebirth.shield.ForceFieldGeneratorBlockEntity.IDLE_W; }
        public void marche(boolean m) { marche = m; envoyer(); }
        @Override protected void serverTick(ServerLevel l) {
            boolean servi = fr.wecraft.rebirth.shield.ForceFieldGeneratorBlockEntity.testPower || PowerGrid.get(l.getServer()).fraction(l, worldPosition) > 0.9; running = marche && servi; if (running) ForceField.report(l, worldPosition);
            if (ticks % 10 == 0) { charge = (float) ForceField.charge(); solidite = (float) ForceField.strength(); nombre = ForceField.generators(l.getServer()); etat = !marche ? "à l'arrêt" : !servi ? "pas assez de courant" : ForceField.overloaded(l.getServer()) ? "effondré : surcharge" : ForceField.up() ? "bouclier levé" : "montée en charge"; }
            intensity = running ? 0.45f + 0.55f * charge : 0; ecran();
        }
        @Override protected float spinSpeed() { return 4.5f; }
        @Override public float[] vitre() { return new float[]{0, 14.6f, 5.15f, 21, 14}; }
        @Override public Lecture lecture() { return new Lecture(marche ? "EN MARCHE" : "EN VEILLE", f("%.0f %%", charge * 100), etat, running ? VI : MU, new double[]{charge, solidite}, new String[]{"CHARGE", "SOLIDITÉ"}, new int[]{VI, CY}); }
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS; if (p.isShiftKeyDown()) return super.use(p);
            marche = !marche; if (marche && level instanceof ServerLevel l && l == Navigation.spaceLevel(l.getServer())) fr.wecraft.rebirth.shield.ShipEnvelope.scanLoaded(l);
            boolean servi = PowerGrid.get(level.getServer()).fraction(level, worldPosition) > 0.9; envoyer(); level.playSound(null, at(0, 3, -2), marche ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.4f, 0.8f);
            p.displayClientMessage(Component.literal(marche ? servi ? "Projecteur en marche : le bouclier monte en charge." : "Projecteur en marche, mais pas assez de courant (220 kW)." : "Projecteur arrêté.").withStyle(marche ? servi ? ChatFormatting.AQUA : ChatFormatting.GOLD : ChatFormatting.GRAY), true); return InteractionResult.CONSUME;
        }
        @Override protected void info(List<Component> l) { l.add(Component.literal(f("Bouclier : %s · charge %.0f %% · solidité %.0f %% · %d projecteur(s) actif(s)", etat, charge * 100, solidite * 100, nombre))); l.add(Component.literal("Clic droit : marche ou arrêt. Accroupi : cet état.").withStyle(ChatFormatting.DARK_GRAY)); }
        @Override public String powerLabel() { return "Projecteur de champ de force"; }
        @Override protected void saveClient(CompoundTag t) { t.putBoolean("marche", marche); t.putFloat("charge", charge); t.putFloat("solide", solidite); t.putInt("n", nombre); t.putString("etat", etat); }
        @Override protected void loadClient(CompoundTag t) { marche = t.getBoolean("marche"); charge = t.getFloat("charge"); solidite = t.getFloat("solide"); nombre = t.getInt("n"); etat = t.getString("etat"); }
        @Override public void demo() { super.demo(); marche = true; charge = 0.86f; solidite = 0.97f; etat = "bouclier levé"; }
    }
}
