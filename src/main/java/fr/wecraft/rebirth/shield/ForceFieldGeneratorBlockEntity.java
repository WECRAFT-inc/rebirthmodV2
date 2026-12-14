package fr.wecraft.rebirth.shield;

import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Générateur de champ de force : 220 kW en marche (12 kW en veille) ; il tient le bouclier tant qu'il est servi. */
public class ForceFieldGeneratorBlockEntity extends BlockEntity implements PowerNode {
    public static final double ON_W = 220_000, IDLE_W = 12_000;
    /** Tests automatiques : monde sans production électrique. */
    public static boolean testPower;

    public ForceFieldGeneratorBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.FORCE_FIELD_GENERATOR.get(), pos, state); }

    public boolean on() { return getBlockState().getValue(ForceFieldGeneratorBlock.ON); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ForceFieldGeneratorBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean fed = testPower || PowerGrid.get(sl.getServer()).fraction(sl, pos) > 0.9;
        boolean active = be.on() && fed;
        if (active) ForceField.report(sl, pos);
        if (state.getValue(ForceFieldGeneratorBlock.ACTIVE) != active) level.setBlock(pos, state.setValue(ForceFieldGeneratorBlock.ACTIVE, active), 3);
    }

    @Override public double powerDemand() { return on() ? ON_W : IDLE_W; }
    @Override public String powerLabel() { return "Générateur de champ de force"; }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).register(sl, worldPosition);
    }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); }
}
