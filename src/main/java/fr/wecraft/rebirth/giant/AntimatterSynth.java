package fr.wecraft.rebirth.giant;

import java.util.List;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.AntimatterTankBlock;
import fr.wecraft.rebirth.nav.Navigation;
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
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Condenseur de matière noire (5 × 4 × 7) : l'exotite, un cristal qui ne se forme que sous les champs magnétiques
 * intenses de quelques planètes, piège des antiprotons dans son réseau. Le synthétiseur la broie sous vide, freine
 * ces antiprotons dans un anneau, les apparie à des positons et envoie l'antihydrogène tout seul dans les cuves de matière noire du bord.
 */
public class AntimatterSynth extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("antimatter_synth", 5, 4, 7);
    final ItemStackHandler input = new ItemStackHandler(1) {
        @Override public boolean isItemValid(int slot, ItemStack s) { return s.is(ModItems.EXOTITE.get()); }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    double progress; // 0..1
    double want;
    int catalyse;   // cristaux restants à rendement double

    public AntimatterSynth(BlockPos p, BlockState s) { super(ModBlockEntities.ANTIMATTER_SYNTH.get(), p, s); }
    @Override public GiantSpec spec() { return SPEC; }
    @Override public IItemHandler itemPort(int lx, int ly, int lz, Direction side) { return ly == 0 && lz == 0 ? input : null; }
    @Override public double powerDemand() { return want; }
    @Override public String runSound() { return "giant.synth"; }
    @Override protected float spinSpeed() { return 16f; }

    @Override
    protected void serverTick(ServerLevel level) {
        boolean have = !input.getStackInSlot(0).isEmpty();
        BlockPos tank = have ? tankWithRoom(level) : null;
        want = have && tank != null ? 600_000 : 5_000;
        double f = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
        running = have && tank != null && f > 0.5;
        if (running) {
            progress += 1 / (20.0 * RebirthConfig.ANTIMATTER_SECONDS_PER_CRYSTAL.get());
            if (progress >= 1) {
                progress = 0;
                input.extractItem(0, 1, false);
                double g = RebirthConfig.ANTIMATTER_GRAMS_PER_CRYSTAL.get();
                if (catalyse > 0) { catalyse--; g *= 2; }
                Navigation.setTank(level, tank, Navigation.tank(level, tank) + g);
            }
            if (ticks % 20 == 0) fr.wecraft.rebirth.atmosphere.Thermal.addJoules(level, worldPosition, 120_000);
        }
        intensity = running ? 1f : 0f;
    }

    /** La cuve de matière noire la plus proche où il reste de la place, n'importe où dans le vaisseau. */
    private BlockPos tankWithRoom(ServerLevel level) {
        double cap = RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get(), d = Double.MAX_VALUE; BlockPos best = null; String dim = level.dimension().location() + "|";
        for (String k : Navigation.tankKeys()) {
            if (!k.startsWith(dim)) continue;
            String[] c = k.substring(dim.length()).split(","); BlockPos p = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
            if (Navigation.tank(level, p) < cap - 1e-6 && p.distSqr(worldPosition) < d) { d = p.distSqr(worldPosition); best = p; }
        }
        return best;
    }

    @Override
    public InteractionResult use(Player player) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack h = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (h.is(ModItems.EXOTITE.get())) {
            ItemStack rest = input.insertItem(0, h.copy(), false);
            player.setItemInHand(InteractionHand.MAIN_HAND, rest);
            return InteractionResult.CONSUME;
        }
        if (h.is(ModItems.CATALYSEUR.get())) {
            if (catalyse > 48) { player.displayClientMessage(Component.literal("Le catalyseur en place suffit encore pour " + catalyse + " cristaux."), true); return InteractionResult.CONSUME; }
            catalyse += fr.wecraft.rebirth.monde.Objets.Catalyseur.CHARGES; h.consume(1, player); setChanged();
            player.displayClientMessage(Component.literal("Catalyseur boréal en place : " + catalyse + " cristaux à rendement double."), true); return InteractionResult.CONSUME;
        }
        return super.use(player);
    }

    @Override
    protected void info(List<Component> l) {
        boolean plein = level instanceof ServerLevel sl && tankWithRoom(sl) == null;
        l.add(Machines.etat(this, running, input.getStackInSlot(0).isEmpty() ? "En attente d'exotite." : plein ? "Aucune cuve de matière noire avec de la place." : null));
        l.add(Component.literal(String.format(java.util.Locale.ROOT, "Exotite en attente : %d · %.0f %% du cristal en cours. Un cristal donne %.2f g.", input.getStackInSlot(0).getCount(), progress * 100, RebirthConfig.ANTIMATTER_GRAMS_PER_CRYSTAL.get())).withStyle(ChatFormatting.GRAY));
        if (catalyse > 0) l.add(Component.literal("Catalyseur boréal : " + catalyse + " cristaux à rendement double.").withStyle(ChatFormatting.AQUA));
        l.add(Component.literal("Y mettre des cristaux d'exotite, qu'on trouve sur quelques planètes (clic droit, ou trémie en bas de la façade). La matière noire part toute seule dans les cuves du bord.").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override protected void removed() {
        super.removed();
        if (level != null) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), input.getStackInSlot(0));
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("in", input.serializeNBT(r)); t.putDouble("p", progress); t.putInt("cat", catalyse); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); if (t.contains("in")) input.deserializeNBT(r, t.getCompound("in")); progress = t.getDouble("p"); catalyse = t.getInt("cat"); }
}
