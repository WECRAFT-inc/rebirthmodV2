package fr.wecraft.rebirth.giant;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModItems;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Chaîne de l'azote : les habitants produisent des déchets organiques que le compacteur central transforme en blocs ;
 * la cuve à biomasse les digère (ammoniac, biogaz, engrais) et le craqueur casse l'ammoniac en azote et hydrogène.
 */
public final class Nitrogen {
    private Nitrogen() {}

    public static final GiantSpec COMPACTOR = new GiantSpec("waste_compactor", 3, 3, 2);
    public static final GiantSpec DIGESTER = new GiantSpec("biomass_tank", 3, 4, 3);
    public static final GiantSpec CRACKER = new GiantSpec("ammonia_cracker", 3, 3, 2);

    static String f(String fmt, Object... a) { return String.format(Locale.ROOT, fmt, a); }

    /** Donne au joueur (main vide) le contenu d'un emplacement de sortie. */
    static boolean handOut(Player p, ItemStackHandler inv, int slot) {
        if (!p.getMainHandItem().isEmpty()) return false;
        ItemStack out = inv.extractItem(slot, 64, false);
        if (out.isEmpty()) return false;
        if (!p.getInventory().add(out)) p.drop(out, false);
        return true;
    }

    /* ===================================================================== Compacteur de déchets */
    /**
     * Compacteur de déchets : reçoit (en RP) les déchets organiques des cabines, sanitaires et cuisines par le réseau
     * d'évacuation et les presse en blocs. Débit = base + part par habitant présent. 6 kW pendant le pressage.
     * Sortie des blocs : arrière (trémie), ou main vide sur la machine.
     */
    public static class Compactor extends GiantCoreBlockEntity {
        final ItemStackHandler out = new ItemStackHandler(1) { @Override protected void onContentsChanged(int s) { setChanged(); } };
        final IItemHandler port = new fr.wecraft.rebirth.blockentity.MachineItemHandler(out) {
            @Override protected boolean canInsert(int slot, ItemStack s) { return false; }
            @Override protected boolean canExtract(int slot) { return true; }
        };
        double progress, want;
        int crew;

        public Compactor(BlockPos p, BlockState s) { super(ModBlockEntities.WASTE_COMPACTOR.get(), p, s); }
        @Override public GiantSpec spec() { return COMPACTOR; }
        @Override public double powerDemand() { return want; }
        @Nullable @Override public IItemHandler itemPort(int lx, int ly, int lz, Direction side) { return lz == -1 && ly == 0 && side == Direction.NORTH ? port : null; }

        /** Blocs par heure de jeu. */
        double perHour(ServerLevel level) {
            crew = 0;
            for (var p : level.players()) if (!p.isSpectator()) crew++;
            return RebirthConfig.BIOWASTE_BASE_PER_HOUR.get() + RebirthConfig.BIOWASTE_PER_CREW_PER_HOUR.get() * crew;
        }

        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            boolean full = out.getStackInSlot(0).getCount() >= 64;
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            want = full ? 300 : 6000;
            if (!full && fr > 0) {
                progress += perHour(level) / 3600.0 * fr;
                if (progress >= 1) {
                    progress -= 1;
                    out.insertItem(0, new ItemStack(ModItems.BIOWASTE.get()), false);
                    level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6f, 0.6f);
                    level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.5f, 0.7f);
                }
            }
            running = !full && fr > 0; intensity = (float) fr;
            Thermal.addJoules(level, worldPosition, want * fr * 0.5);
        }
        @Override public InteractionResult use(Player player) {
            if (level != null && !level.isClientSide && handOut(player, out, 0)) return InteractionResult.CONSUME;
            return super.use(player);
        }
        @Override protected void removed() { super.removed(); if (level != null) net.minecraft.world.Containers.dropContents(level, worldPosition, new net.minecraft.world.SimpleContainer(out.getStackInSlot(0))); }
        @Override protected float spinSpeed() { return 3f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Blocs prêts : %d / 64 · prochain bloc à %.0f %%", out.getStackInSlot(0).getCount(), progress * 100)));
            l.add(Component.literal(f("%d habitant(s) à bord : environ %.1f blocs par heure", crew, level instanceof ServerLevel sl ? perHour(sl) : 0)).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Main vide : récupérer les blocs · trémie à l'arrière, en bas.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("out", out.serializeNBT(r)); t.putDouble("pr", progress); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); if (t.contains("out")) out.deserializeNBT(r, t.getCompound("out")); progress = t.getDouble("pr"); }
    }

    /* ===================================================================== Cuve à biomasse */
    /**
     * Digesteur anaérobie chauffé à 37 °C : un bloc de déchets (~50 kg de matière organique) donne en quelques minutes
     * de l'ammoniac (azote des protéines), du biogaz (méthane) et un sac d'engrais. 1,5 kW (chauffage, brassage).
     * Entrée : dessus (trémie) ou clic droit avec des blocs · NH₃ flanc droit · CH₄ flanc gauche · engrais à l'arrière.
     */
    public static class Digester extends GiantCoreBlockEntity {
        final ItemStackHandler inv = new ItemStackHandler(2) {
            @Override public boolean isItemValid(int slot, ItemStack s) { return slot == 0 ? s.is(ModItems.BIOWASTE.get()) : s.is(ModItems.FERTILIZER.get()); }
            @Override protected void onContentsChanged(int s) { setChanged(); }
        };
        final IItemHandler in = new fr.wecraft.rebirth.blockentity.MachineItemHandler(inv) {
            @Override protected boolean canInsert(int slot, ItemStack s) { return slot == 0 && s.is(ModItems.BIOWASTE.get()); }
            @Override protected boolean canExtract(int slot) { return slot == 1; }
        };
        final Holders.Buffer nh3 = new Holders.Buffer(4.0, this::setChanged), ch4 = new Holders.Buffer(4.0, this::setChanged);
        double digest; // 0..1 du bloc en cours
        boolean loaded;

        public Digester(BlockPos p, BlockState s) { super(ModBlockEntities.BIOMASS_TANK.get(), p, s); }
        @Override public GiantSpec spec() { return DIGESTER; }
        @Override public double powerDemand() { return loaded ? 1500 : 200; }
        @Nullable @Override public GasHolder gasPort(int lx, int ly, int lz, Direction side) {
            if (lx == 1 && ly == 0 && lz == -1 && side == Direction.EAST) return nh3;
            if (lx == -1 && ly == 0 && lz == -1 && side == Direction.WEST) return ch4;
            return null;
        }
        @Nullable @Override public IItemHandler itemPort(int lx, int ly, int lz, Direction side) {
            if (ly == 3 && side == Direction.UP) return in;
            if (lz == -2 && ly == 0 && side == Direction.NORTH) return in;
            return null;
        }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            // plus de tuyaux : l'ammoniac et le biogaz partent dans les réserves centrales
            var st = fr.wecraft.rebirth.atmosphere.ShipStores.get(level.getServer());
            nh3.gas().add(Substance.NH3, -st.put(Substance.NH3, nh3.gas().get(Substance.NH3)));
            ch4.gas().add(Substance.CH4, -st.put(Substance.CH4, ch4.gas().get(Substance.CH4)));
            if (!loaded && !inv.extractItem(0, 1, false).isEmpty()) { loaded = true; digest = 0; }
            boolean room = inv.getStackInSlot(1).getCount() < 64 && nh3.gas().pressureKPa(nh3.volume()) < 600 && ch4.gas().pressureKPa(ch4.volume()) < 600;
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            if (loaded && room && fr > 0) {
                double step = fr / Math.max(10, RebirthConfig.BIOMASS_SECONDS_PER_BLOCK.get());
                digest += step;
                nh3.gas().add(Substance.NH3, RebirthConfig.BIOMASS_NH3_MOL.get() * step);
                ch4.gas().add(Substance.CH4, RebirthConfig.BIOMASS_CH4_MOL.get() * step);
                if (digest >= 1) {
                    loaded = false; digest = 0;
                    inv.insertItem(1, new ItemStack(ModItems.FERTILIZER.get(), 2), false);
                    level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5f, 0.6f);
                }
            }
            running = loaded && room && fr > 0; intensity = running ? 0.6f : 0;
        }
        @Override public InteractionResult use(Player player) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            ItemStack hand = player.getItemInHand(InteractionHand.MAIN_HAND);
            if (hand.is(ModItems.BIOWASTE.get())) {
                ItemStack rest = inv.insertItem(0, hand.copy(), false);
                hand.setCount(rest.getCount());
                level.playSound(null, worldPosition, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
                return InteractionResult.CONSUME;
            }
            if (handOut(player, inv, 1)) return InteractionResult.CONSUME;
            return super.use(player);
        }
        @Override protected void removed() { super.removed(); if (level != null) net.minecraft.world.Containers.dropContents(level, worldPosition, new net.minecraft.world.SimpleContainer(inv.getStackInSlot(0), inv.getStackInSlot(1))); }
        @Override protected float spinSpeed() { return 1.5f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Déchets en attente : %d · digestion %s", inv.getStackInSlot(0).getCount(), loaded ? Math.round(digest * 100) + " %" : "à l'arrêt")));
            l.add(Component.literal(f("NH₃ %.1f mol (%.0f kPa) · CH₄ %.1f mol · engrais prêts : %d", nh3.gas().get(Substance.NH3), nh3.gas().pressureKPa(nh3.volume()),
                    ch4.gas().get(Substance.CH4), inv.getStackInSlot(1).getCount())).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Blocs de déchets : clic droit ou trémie sur le dessus · NH₃ flanc droit · biogaz flanc gauche · engrais : main vide ou arrière.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.saveAdditional(t, r); t.put("inv", inv.serializeNBT(r)); Machines.saveBuf(t, "nh3", nh3); Machines.saveBuf(t, "ch4", ch4);
            t.putDouble("dg", digest); t.putBoolean("ld", loaded);
        }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.loadAdditional(t, r); if (t.contains("inv")) inv.deserializeNBT(r, t.getCompound("inv")); Machines.loadBuf(t, "nh3", nh3); Machines.loadBuf(t, "ch4", ch4);
            digest = t.getDouble("dg"); loaded = t.getBoolean("ld");
        }
    }

    /* ===================================================================== Craqueur d'ammoniac */
    /**
     * Craqueur catalytique (lit de nickel à 700 °C) : 2 NH₃ → N₂ + 3 H₂, endothermique (+46 kJ par mole d'NH₃).
     * Jusqu'à 0,2 mol/s d'ammoniac ; ~18 kW à plein régime. NH₃ flanc gauche · N₂ sur le dessus · H₂ flanc droit.
     */
    public static class Cracker extends GiantCoreBlockEntity {
        static final double KJ_PER_MOL = 46, EFFICIENCY = 0.7;
        final Holders.Buffer nh3 = new Holders.Buffer(2.0, this::setChanged), n2 = new Holders.Buffer(4.0, this::setChanged), h2 = new Holders.Buffer(4.0, this::setChanged);
        double want, rate, total;

        public Cracker(BlockPos p, BlockState s) { super(ModBlockEntities.AMMONIA_CRACKER.get(), p, s); }
        @Override public GiantSpec spec() { return CRACKER; }
        @Override public double powerDemand() { return want; }
        static double cap() { return RebirthConfig.CRACKER_NH3_MOL_PER_SECOND.get(); }
        @Nullable @Override public GasHolder gasPort(int lx, int ly, int lz, Direction side) {
            if (lx == -1 && ly == 0 && lz == -1 && side == Direction.WEST) return nh3;
            if (lx == 1 && ly == 0 && lz == -1 && side == Direction.EAST) return h2;
            if (lx == 0 && ly == 2 && lz == -1 && side == Direction.UP) return n2;
            return null;
        }
        @Override protected void serverTick(ServerLevel level) {
            var st = fr.wecraft.rebirth.atmosphere.ShipStores.get(level.getServer());
            if (ticks % 20 == 0) {
                // ammoniac puisé dans les réserves, azote et hydrogène reversés dedans
                if (nh3.gas().get(Substance.NH3) < cap() * 2) nh3.gas().add(Substance.NH3, st.take(Substance.NH3, cap() * 2));
                n2.gas().add(Substance.N2, -st.put(Substance.N2, n2.gas().get(Substance.N2)));
                h2.gas().add(Substance.H2, -st.put(Substance.H2, h2.gas().get(Substance.H2)));
            }
            double avail = nh3.gas().get(Substance.NH3);
            boolean room = n2.gas().pressureKPa(n2.volume()) < 900 && h2.gas().pressureKPa(h2.volume()) < 900;
            double mol = room ? Math.min(cap() / 20.0, avail) : 0;
            want = mol > 1e-6 ? 2500 + mol * 20 * KJ_PER_MOL * 1000 / EFFICIENCY : 500;
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            double done = mol * fr;
            if (done > 0) {
                nh3.gas().add(Substance.NH3, -done);
                n2.gas().add(Substance.N2, done / 2);
                h2.gas().add(Substance.H2, done * 1.5);
                total += done;
            }
            rate = done * 20;
            running = done > 1e-6; intensity = (float) Math.min(1, rate / Math.max(1e-9, cap()));
            if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, want * fr * (1 - EFFICIENCY));
        }
        @Override protected float spinSpeed() { return 5f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Craquage %.3f mol/s d'NH₃ (max %.2f) · %.1f mol traitées au total", rate, cap(), total)));
            l.add(Component.literal(f("NH₃ %.1f mol · sortie N₂ %.0f kPa · sortie H₂ %.0f kPa", nh3.gas().get(Substance.NH3), n2.gas().pressureKPa(n2.volume()), h2.gas().pressureKPa(h2.volume()))).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Ports : NH₃ flanc gauche (bas) · N₂ sur le dessus · H₂ flanc droit (bas).").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); Machines.saveBuf(t, "nh3", nh3); Machines.saveBuf(t, "n2", n2); Machines.saveBuf(t, "h2", h2); t.putDouble("tot", total); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); Machines.loadBuf(t, "nh3", nh3); Machines.loadBuf(t, "n2", n2); Machines.loadBuf(t, "h2", h2); total = t.getDouble("tot"); }
    }
}
