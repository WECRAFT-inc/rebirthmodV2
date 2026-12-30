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
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.damage.Damage;

/**
 * Les machines centrales : quelques grosses installations qui font vivre tout le vaisseau, sans tuyaux ni réglages. Chacune
 * marche ou ne marche pas ; ce qu'elle donne vaut alors pour tout le bord ({@link ShipStores}, {@link PowerGrid}).
 */
public final class Machines {
    private Machines() {}

    public static final GiantSpec FUSION = new GiantSpec("fusion_reactor", 7, 5, 7);
    public static final GiantSpec FUEL_CELL = new GiantSpec("fuel_cell", 3, 3, 2);
    public static final GiantSpec BATTERY = new GiantSpec("battery_bank", 3, 3, 2);
    public static final GiantSpec ELECTROLYZER = new GiantSpec("industrial_electrolyzer", 3, 4, 3);
    public static final GiantSpec RECYCLER = new GiantSpec("atmo_recycler", 3, 3, 3);
    public static final GiantSpec HVAC = new GiantSpec("hvac", 3, 3, 2);
    public static final GiantSpec WATER_TANK = new GiantSpec("water_tank", 3, 4, 3);

    static String f(String fmt, Object... a) { return String.format(Locale.ROOT, fmt, a); }

    static boolean enPanne(ServerLevel l, BlockPos p) { return Damage.get(l.getServer()).broken(l, p); }
    /** Première ligne d'une machine : en marche, ou pourquoi elle ne l'est pas. */
    static Component etat(GiantCoreBlockEntity m, boolean marche, String attend) {
        if (m.getLevel() instanceof ServerLevel l) {
            if (enPanne(l, m.getBlockPos())) return Component.literal("En panne : trousse à outils, accroupi + clic droit (1 lot de pièces de rechange).").withStyle(ChatFormatting.RED);
            if (!PowerGrid.get(l.getServer()).isOn(l, m.getBlockPos())) return Component.literal("Éteinte.").withStyle(ChatFormatting.GRAY);
            if (!marche && attend == null && !PowerGrid.get(l.getServer()).powered(l, m.getBlockPos())) return Component.literal("Pas de courant.").withStyle(ChatFormatting.RED);
        }
        return marche ? Component.literal("En marche.").withStyle(ChatFormatting.GREEN) : Component.literal(attend == null ? "À l'arrêt." : attend).withStyle(ChatFormatting.GOLD);
    }

    /* ===================================================================== Réacteur à fusion */
    /** Réacteur à fusion « Prométhée » : tant qu'il tourne, tout le vaisseau a du courant. Il lui faut du combustible, et ne pas être en panne. */
    public static class Fusion extends GiantCoreBlockEntity {
        /** Vannes de la dalle (décor), repère de la machine en pixels : x, z, et l'angle de leur face. */
        public static final int[][] VALVES = {{-29, -3, 0}, {49, -48, 90}, {0, -97, 180}, {-49, -48, -90}};
        /** Montée en régime, 0 à 1. */
        private double spool;
        /** Réacteurs chargés. */
        public static final java.util.Set<Fusion> LOADED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        public Fusion(BlockPos p, BlockState s) { super(ModBlockEntities.FUSION_REACTOR.get(), p, s); }
        @Override public GiantSpec spec() { return FUSION; }
        private boolean peut(ServerLevel l) { return ShipStores.get(l.getServer()).combustible > 0 && !enPanne(l, worldPosition) && PowerGrid.get(l.getServer()).isOn(l, worldPosition); }
        @Override protected void serverTick(ServerLevel l) {
            spool = Math.max(0, Math.min(1, spool + (peut(l) ? 1.0 / 200 : -1.0 / 100)));
            running = spool > 0.05; intensity = (float) spool;
            if (ticks % 20 == 0) Thermal.addJoules(l, worldPosition, spool * 75_000);
        }
        /** Un réacteur tourne-t-il à bord ? */
        public static boolean enMarche(net.minecraft.server.MinecraftServer s) {
            for (Fusion f : new java.util.ArrayList<>(LOADED)) if (!f.isRemoved() && f.running && f.level instanceof ServerLevel l && l.getServer() == s && ShipStores.aBordDe(l) && f.peut(l)) return true;
            return false;
        }
        /** Met en panne le réacteur en marche (ou à défaut le premier trouvé). */
        public static boolean casser(net.minecraft.server.MinecraftServer s, String cause) {
            Fusion f = null;
            for (Fusion x : new java.util.ArrayList<>(LOADED)) if (!x.isRemoved() && x.level instanceof ServerLevel l && l.getServer() == s && ShipStores.aBordDe(l) && !enPanne(l, x.worldPosition) && (f == null || x.running)) f = x;
            if (f == null) return false;
            Damage.get(s).panne((ServerLevel) f.level, f.worldPosition, cause); return true;
        }
        /** Auto-test : prêt à tourner tout de suite. */
        public void lancer() { spool = 1; running = true; }
        @Override protected float spinSpeed() { return 9f; }
        @Override public String runSound() { return "giant.fusion"; }
        /** Réarmement des plombs, clic droit maintenu trois secondes. Par joueur : premier clic, dernier clic, déjà fait. */
        private final java.util.Map<java.util.UUID, int[]> mains = new java.util.HashMap<>();
        private static final int TENIR = 60;
        @Override public net.minecraft.world.InteractionResult use(net.minecraft.world.entity.player.Player p) {
            if (!(level instanceof ServerLevel l) || !(p instanceof net.minecraft.server.level.ServerPlayer sp)) return net.minecraft.world.InteractionResult.SUCCESS;
            int t = l.getServer().getTickCount(); int[] h = mains.get(p.getUUID()); PowerGrid g = PowerGrid.get(l.getServer());
            if (h != null && t - h[1] > 9) { mains.remove(p.getUUID()); h = null; }
            if (h == null && !g.plombsSautes()) return super.use(p);
            if (h == null) mains.put(p.getUUID(), h = new int[]{t, t, 0});
            h[1] = t; if (h[2] == 1 || !g.plombsSautes()) return net.minecraft.world.InteractionResult.CONSUME;   // il faut relâcher
            int fait = t - h[0]; BlockPos b = worldPosition;
            if (fait < TENIR) {
                int n = fait * 10 / TENIR;
                if (fait % 8 < 4) l.playSound(null, b, net.minecraft.sounds.SoundEvents.COPPER_GRATE_STEP, net.minecraft.sounds.SoundSource.BLOCKS, 1f, .6f + fait * .01f);
                p.displayClientMessage(Component.literal("Réarmement des plombs  " + "▮".repeat(n) + "▯".repeat(10 - n)).withStyle(ChatFormatting.AQUA), true);
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            h[2] = 1; g.rearmer(l.getServer(), fr.wecraft.rebirth.identity.Identity.shipName(sp));
            l.playSound(null, b, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 1.4f, .5f); l.playSound(null, b, net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 1.6f, .7f);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, b.getX() + .5, b.getY() + 1.4, b.getZ() + .5, 40, .8, .6, .8, .3);
            p.displayClientMessage(Component.literal("Plombs réarmés.").withStyle(ChatFormatting.GREEN), true);
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        @Override protected void info(List<Component> l) {
            ShipStores st = level instanceof ServerLevel sl ? ShipStores.get(sl.getServer()) : null; double c = st == null ? 0 : st.combustible;
            l.add(etat(this, running, c <= 0 ? "Plus de combustible." : "Démarrage."));
            l.add(Component.literal(f("Combustible : %.0f %%, soit %s de jeu%s.", c * 100, ShipStores.duree(c * RebirthConfig.COMBUSTIBLE_HEURES.get() * 60), st != null && st.trappes() ? " · trappes ouvertes, il remonte" : "")).withStyle(c < .25 ? ChatFormatting.RED : ChatFormatting.GRAY));
            double u = st == null ? 1 : st.reacteur;
            l.add(Component.literal(f("État : %.0f %%%s.", u * 100, u < RebirthConfig.FEU_ETAT.get() ? ", des feux peuvent partir dans le vaisseau" : "")).withStyle(u < RebirthConfig.FEU_ETAT.get() ? ChatFormatting.RED : u < .65 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            l.add(Component.literal("Chaque plein par les trappes l'abîme. Entretien : trousse à outils et pièces de rechange, accroupi + clic droit.").withStyle(ChatFormatting.DARK_GRAY));
            l.add(Component.literal("Tant qu'il tourne, tout le vaisseau est alimenté. Combustible : ouvrir les trappes extérieures depuis la console, page Machines.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putDouble("spool", spool); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); spool = t.getDouble("spool"); }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel) LOADED.add(this); }
        @Override public void setRemoved() { super.setRemoved(); LOADED.remove(this); }
    }

    /* ===================================================================== Secours : pile à combustible et batteries */
    /** Secours : sans réacteur, une pile ou un banc de batteries à bord garde l'éclairage normal et la gravité. */
    public static abstract class Secours extends GiantCoreBlockEntity {
        protected Secours(net.minecraft.world.level.block.entity.BlockEntityType<?> t, BlockPos p, BlockState s) { super(t, p, s); }
        @Override protected void serverTick(ServerLevel l) {
            if (ticks % 10 != 0) return;
            running = PowerGrid.get(l.getServer()).surSecours() && !enPanne(l, worldPosition) && PowerGrid.get(l.getServer()).isOn(l, worldPosition); intensity = running ? 0.8f : 0;
        }
        @Override protected void info(List<Component> l) {
            l.add(etat(this, running, "Prête, en attente."));
            l.add(Component.literal("Secours : si le réacteur s'arrête, une seule suffit à garder la gravité et l'éclairage normal. Rien à recharger.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
    public static class FuelCell extends Secours {
        public FuelCell(BlockPos p, BlockState s) { super(ModBlockEntities.FUEL_CELL.get(), p, s); }
        @Override public GiantSpec spec() { return FUEL_CELL; }
    }
    public static class Battery extends Secours {
        public Battery(BlockPos p, BlockState s) { super(ModBlockEntities.BATTERY_BANK.get(), p, s); }
        @Override public GiantSpec spec() { return BATTERY; }
        @Override public String runSound() { return null; }
    }

    /* ===================================================================== Électrolyseur */
    /** Électrolyseur : fait l'oxygène avec l'eau des cuves. Avec un recycleur en marche, tout le vaisseau a de l'air. */
    public static class Electrolyzer extends GiantCoreBlockEntity {
        public Electrolyzer(BlockPos p, BlockState s) { super(ModBlockEntities.INDUSTRIAL_ELECTROLYZER.get(), p, s); }
        @Override public GiantSpec spec() { return ELECTROLYZER; }
        @Override public double powerDemand() { return 290_000; }
        private int eau;
        @Override protected void serverTick(ServerLevel l) {
            if (ticks % 20 != 0) return;
            eau = ShipStores.get(l.getServer()).water(l.getServer());
            running = eau > 0 && PowerGrid.get(l.getServer()).powered(l, worldPosition); intensity = running ? 1 : 0;
        }
        @Override protected float spinSpeed() { return 4f; }
        @Override protected void info(List<Component> l) {
            l.add(etat(this, running, eau > 0 ? null : "Pas d'eau dans les cuves."));
            if (level instanceof ServerLevel sl) l.add(air(sl));
            l.add(Component.literal("Fait l'oxygène avec l'eau des cuves, sans tuyaux. Il faut aussi un recycleur de CO₂ en marche.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
    /** Où en est l'air du vaisseau. */
    static Component air(ServerLevel l) {
        ShipStores st = ShipStores.get(l.getServer());
        String t = st.air() && st.fuites() == 0 ? "Air produit pour tout le vaisseau." : "Air non assuré : " + st.cause(l.getServer()) + ".";
        return Component.literal(t + f(" Réserve d'oxygène : %.0f %%.", st.partO2() * 100)).withStyle(st.air() && st.fuites() == 0 ? ChatFormatting.GRAY : ChatFormatting.RED);
    }

    /* ===================================================================== Recycleur atmosphérique */
    /** Recycleur atmosphérique : retire le CO₂ de tout le vaisseau. */
    public static class Recycler extends GiantCoreBlockEntity {
        public Recycler(BlockPos p, BlockState s) { super(ModBlockEntities.ATMO_RECYCLER.get(), p, s); }
        @Override public GiantSpec spec() { return RECYCLER; }
        @Override public double powerDemand() { return 26_000; }
        @Override protected void serverTick(ServerLevel l) { if (ticks % 20 == 0) { running = PowerGrid.get(l.getServer()).powered(l, worldPosition); intensity = running ? 1 : 0; } }
        @Override protected float spinSpeed() { return 12f; }
        @Override protected void info(List<Component> l) {
            l.add(etat(this, running, null));
            if (level instanceof ServerLevel sl) l.add(air(sl));
            l.add(Component.literal("Retire le CO₂ de toutes les pièces qui ont une bouche d'aération, sans tuyaux ni filtre. Il faut aussi un électrolyseur en marche.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /* ===================================================================== Climatisation */
    /** Climatiseur central : tant qu'il tourne, toutes les pièces ventilées restent à leur consigne (21 °C par défaut). */
    public static class Hvac extends GiantCoreBlockEntity {
        private int served;
        public Hvac(BlockPos p, BlockState s) { super(ModBlockEntities.HVAC.get(), p, s); }
        @Override public GiantSpec spec() { return HVAC; }
        @Override public double powerDemand() { return 40_000; }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            running = PowerGrid.get(level.getServer()).powered(level, worldPosition); intensity = running ? 0.7f : 0;
            List<Compartment> rooms = ShipStores.get(level.getServer()).ventilatedRooms(); served = rooms.size();
            if (running) for (Compartment c : rooms) Thermal.addJoules(c, (Thermal.setpoint(c) - c.temperature()) * Thermal.capacity(c) * 0.06);
        }
        @Override protected float spinSpeed() { return 14f; }
        @Override protected void info(List<Component> l) {
            l.add(etat(this, running, null));
            l.add(Component.literal(f("%d pièce(s) à la bonne température, sans tuyaux. Consigne : console, page Environnement.", served)).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /* ===================================================================== Cuve d'eau */
    /** Cuve d'eau du vaisseau : 256 seaux. On y verse de l'eau (seau, tuyau, réservoir d'une navette) ou de la glace, qui y fond. */
    public static class WaterTank extends GiantCoreBlockEntity {
        public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> GLACE = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, fr.wecraft.rebirth.RebirthMod.id("eau_solide"));
        final FluidTank water = new FluidTank(ShipStores.CUVE_MB, s -> s.getFluid().is(FluidTags.WATER)) { @Override protected void onContentsChanged() { setChanged(); } };
        /** Trémie du dessus : la glace qu'on y met fond aussitôt. */
        private final net.neoforged.neoforge.items.IItemHandler tremie = new net.neoforged.neoforge.items.IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int i) { return ItemStack.EMPTY; }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { int n = Math.min(s.getCount(), place(s)); if (n <= 0) return s; if (!sim) fondre(s, n); return s.copyWithCount(s.getCount() - n); }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int i) { return 64; }
            @Override public boolean isItemValid(int i, ItemStack s) { return mb(s) > 0; }
        };
        public WaterTank(BlockPos p, BlockState s) { super(ModBlockEntities.WATER_TANK.get(), p, s); }
        @Override public GiantSpec spec() { return WATER_TANK; }
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return ly == 0 || side == Direction.UP ? water : null; }
        @Nullable @Override public net.neoforged.neoforge.items.IItemHandler itemPort(int lx, int ly, int lz, Direction side) { return side == Direction.UP ? tremie : null; }
        public IFluidHandler tank() { return water; }
        /** Eau contenue dans un bloc de glace ou de neige (mB), 0 si ça n'en est pas. */
        public static int mb(ItemStack s) {
            if (!s.is(GLACE)) return 0;
            var i = s.getItem(); return i == net.minecraft.world.item.Items.SNOWBALL ? 125 : i == net.minecraft.world.item.Items.SNOW_BLOCK ? 500 : i == net.minecraft.world.item.Items.PACKED_ICE ? 2000 : i == net.minecraft.world.item.Items.BLUE_ICE ? 4000 : 1000;
        }
        /** Combien de ces blocs tiennent encore (le dernier peut déborder un peu). */
        private int place(ItemStack s) { int m = mb(s); return m <= 0 || water.getSpace() <= 0 ? 0 : (water.getSpace() + m - 1) / m; }
        private void fondre(ItemStack s, int n) { water.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, mb(s) * n), IFluidHandler.FluidAction.EXECUTE); }
        @Override public InteractionResult use(Player p) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            ItemStack h = p.getMainHandItem();
            if (mb(h) > 0) {
                int n = Math.min(p.isShiftKeyDown() ? 1 : h.getCount(), place(h));
                if (n <= 0) { p.displayClientMessage(Component.literal("La cuve d'eau est pleine.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
                String nom = h.getHoverName().getString(); fondre(h, n); if (!p.getAbilities().instabuild) h.shrink(n);
                level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, .5f, 1.5f); level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, .8f, .8f);
                p.displayClientMessage(Component.literal(n + " × " + nom + " dans la cuve : " + water.getFluidAmount() / 1000 + " seaux sur " + ShipStores.CUVE_MB / 1000 + ".").withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }
            if (net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(h).isPresent()) {
                net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(p, net.minecraft.world.InteractionHand.MAIN_HAND, water);
                p.displayClientMessage(Component.literal("Cuve d'eau : " + water.getFluidAmount() / 1000 + " seaux sur " + ShipStores.CUVE_MB / 1000 + ".").withStyle(ChatFormatting.AQUA), true); return InteractionResult.CONSUME;
            }
            return super.use(p);
        }
        @Override protected void serverTick(ServerLevel level) { intensity = water.getFluidAmount() / (float) ShipStores.CUVE_MB; running = false; }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) ShipStores.get(sl.getServer()).addTank(sl, worldPosition); }
        @Override protected void removed() { super.removed(); if (level instanceof ServerLevel sl) ShipStores.get(sl.getServer()).removeTank(sl, worldPosition); }
        @Override public String runSound() { return null; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Eau : %d seaux sur %d (%.0f %%), soit %s de jeu.", water.getFluidAmount() / 1000, ShipStores.CUVE_MB / 1000, intensity * 100, ShipStores.duree(water.getFluidAmount() / ShipStores.soifParSeconde() / 60))));
            l.add(Component.literal("Y verser de l'eau (seau, tuyau, réservoir d'une navette) ou de la glace et de la neige, qui y fondent. L'électrolyseur s'y sert tout seul.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveClient(CompoundTag t) { t.putInt("w", water.getFluidAmount()); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); }
    }
}
