package fr.wecraft.rebirth.compat;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.compat.rf.RfImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Compatibilité Refurbished Furniture (MrCrayfish). Rien de Refurbished n'est chargé si le mod est absent :
 * toutes les classes qui en dépendent sont dans le paquet compat.rf et ne sont appelées qu'après loaded().
 */
public final class RfCompat {
    public static final String MODID = "refurbished_furniture";
    private static final boolean LOADED = ModList.get() != null && ModList.get().isLoaded(MODID);

    public static boolean loaded() {
        return LOADED;
    }

    public static void init(IEventBus modBus) {
        if (!LOADED) return;
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(RfImpl::installProgram));
    }

    public static BlockEntity newComputer(BlockPos pos, BlockState state) {
        return RfImpl.newComputer(pos, state);
    }

    @Nullable
    public static <T extends BlockEntity> BlockEntityTicker<T> computerTicker(Level level, BlockEntityType<T> type) {
        // Les ordinateurs Refurbished sont animés par le réseau électrique du mod lui-même.
        return null;
    }

    public static boolean isRfComputer(@Nullable BlockEntity be) {
        return LOADED && be != null && RfImpl.isComputer(be);
    }

    /** Ouvre le bureau Refurbished (programmes de MrCrayfish) de l'ordinateur. */
    public static boolean openDesktop(ServerPlayer player, Level level, BlockPos pos) {
        return LOADED && RfImpl.openDesktop(player, level, pos);
    }

    private RfCompat() {}
}
