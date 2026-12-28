package fr.wecraft.rebirth.giant;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.chem.Substance;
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
 * Les machines des déchets et de l'azote. Le compacteur presse les déchets du bord en blocs, la cuve à biomasse va les chercher toute
 * seule et en fait de l'engrais, le craqueur tient pleine la réserve d'azote des extincteurs. Chacune fait son stock et s'arrête quand il est plein.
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
                progress += perHour(level) / 3600.0;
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
            l.add(Component.literal("Presse tout seul les déchets du bord, jusqu'à 64 blocs. La cuve à biomasse vient les prendre. Main vide : récupérer les blocs (ou trémie à l'arrière).").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("out", out.serializeNBT(r)); t.putDouble("pr", progress); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); if (t.contains("out")) out.deserializeNBT(r, t.getCompound("out")); progress = t.getDouble("pr"); }
    }

    /* ===================================================================== Cuve à biomasse */
    /** Cuve à biomasse : va chercher les blocs du compacteur, un par un, et en fait de l'engrais. S'arrête quand son stock est plein. */
    public static class Digester extends GiantCoreBlockEntity {
        final ItemStackHandler inv = new ItemStackHandler(2) {
            @Override public boolean isItemValid(int slot, ItemStack s) { return slot == 0 ? s.is(ModItems.BIOWASTE.get()) : s.is(ModItems.FERTILIZER.get()); }
            @Override protected void onContentsChanged(int s) { setChanged(); }
        };
        final IItemHandler in = new fr.wecraft.rebirth.blockentity.MachineItemHandler(inv) {
            @Override protected boolean canInsert(int slot, ItemStack s) { return slot == 0 && s.is(ModItems.BIOWASTE.get()); }
            @Override protected boolean canExtract(int slot) { return slot == 1; }
        };
        double digest; // 0..1 du bloc en cours
        boolean loaded;

        public Digester(BlockPos p, BlockState s) { super(ModBlockEntities.BIOMASS_TANK.get(), p, s); }
        @Override public GiantSpec spec() { return DIGESTER; }
        @Override public double powerDemand() { return loaded ? 1500 : 200; }
        @Nullable @Override public IItemHandler itemPort(int lx, int ly, int lz, Direction side) { return ly == 3 && side == Direction.UP || lz == -2 && ly == 0 && side == Direction.NORTH ? in : null; }
        /** Un bloc pris dans le stock, sinon dans un compacteur du bord. */
        private boolean prendre(ServerLevel l) {
            if (!inv.extractItem(0, 1, false).isEmpty()) return true;
            for (GiantCoreBlockEntity m : CHARGEES) if (m instanceof Compactor c && c.getLevel() == l && !c.isRemoved() && !c.out.extractItem(0, 1, false).isEmpty()) return true;
            return false;
        }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            boolean place = inv.getStackInSlot(1).getCount() < 63, courant = PowerGrid.get(level.getServer()).powered(level, worldPosition);
            if (!loaded && place && courant && prendre(level)) { loaded = true; digest = 0; }
            running = loaded && courant && place; intensity = running ? 0.6f : 0;
            if (!running) return;
            digest += 1 / Math.max(10, RebirthConfig.BIOMASS_SECONDS_PER_BLOCK.get());
            if (digest >= 1) { loaded = false; digest = 0; inv.insertItem(1, new ItemStack(ModItems.FERTILIZER.get(), 2), false); level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5f, 0.6f); }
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
            l.add(Machines.etat(this, running, inv.getStackInSlot(1).getCount() >= 63 ? "Stock d'engrais plein." : "En attente de déchets."));
            l.add(Component.literal(f("Engrais prêt : %d sur 64%s", inv.getStackInSlot(1).getCount(), loaded ? " · bloc en cours " + Math.round(digest * 100) + " %" : "")).withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("Va chercher les blocs de déchets du compacteur et en fait de l'engrais. Main vide : prendre l'engrais.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("inv", inv.serializeNBT(r)); t.putDouble("dg", digest); t.putBoolean("ld", loaded); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); if (t.contains("inv")) inv.deserializeNBT(r, t.getCompound("inv")); digest = t.getDouble("dg"); loaded = t.getBoolean("ld"); }
    }

    /* ===================================================================== Craqueur d'ammoniac */
    /** Craqueur d'ammoniac : tant qu'il tourne, la réserve d'azote des diffuseurs anti-incendie se refait toute seule. */
    public static class Cracker extends GiantCoreBlockEntity {
        public Cracker(BlockPos p, BlockState s) { super(ModBlockEntities.AMMONIA_CRACKER.get(), p, s); }
        @Override public GiantSpec spec() { return CRACKER; }
        @Override public double powerDemand() { return 18_000; }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            var st = fr.wecraft.rebirth.atmosphere.ShipStores.get(level.getServer());
            boolean courant = PowerGrid.get(level.getServer()).powered(level, worldPosition);
            running = courant && st.partN2() < 1; intensity = running ? 1 : 0;
            if (running) st.put(Substance.N2, fr.wecraft.rebirth.atmosphere.ShipStores.capN2() / 600);
        }
        @Override protected float spinSpeed() { return 5f; }
        @Override protected void info(List<Component> l) {
            double n = level instanceof ServerLevel sl ? fr.wecraft.rebirth.atmosphere.ShipStores.get(sl.getServer()).partN2() : 0;
            l.add(Machines.etat(this, running, n >= 1 ? "Réserve pleine, en attente." : null));
            l.add(Component.literal(f("Réserve d'azote : %.0f %%. Elle sert aux diffuseurs anti-incendie.", n * 100)).withStyle(ChatFormatting.GRAY));
        }
    }
}
