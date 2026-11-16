package fr.wecraft.rebirth.compat.rf;

import java.util.OptionalInt;

import com.mrcrayfish.furniture.refurbished.blockentity.ComputerBlockEntity;
import com.mrcrayfish.furniture.refurbished.computer.Computer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Tout le code qui touche directement à Refurbished Furniture (chargé seulement si le mod est présent). */
public final class RfImpl {
    public static final net.minecraft.resources.ResourceLocation PROGRAM_ID = RebirthMod.id("meridian");

    public static BlockEntityType<?> computerType(Block block) {
        return BlockEntityType.Builder.of(MeridianRfComputer::new, block).build(null);
    }

    public static BlockEntity newComputer(BlockPos pos, BlockState state) {
        return new MeridianRfComputer(pos, state);
    }

    public static boolean isComputer(BlockEntity be) {
        return be instanceof ComputerBlockEntity;
    }

    public static void installProgram() {
        Computer.get().installProgram(PROGRAM_ID, MeridianProgram::new);
    }

    public static boolean openDesktop(ServerPlayer player, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ComputerBlockEntity c) || c.isBeingUsed()) return false;
        try {
            // FrameworkAPI.openMenuWithData(player, provider, new ComputerMenu.CustomData(pos)), comme le bloc d'origine.
            Class<?> api = Class.forName("com.mrcrayfish.framework.api.FrameworkAPI");
            Class<?> menuData = Class.forName("com.mrcrayfish.framework.api.menu.IMenuData");
            Object data = Class.forName("com.mrcrayfish.furniture.refurbished.inventory.ComputerMenu$CustomData").getConstructor(BlockPos.class).newInstance(pos);
            Object r = api.getMethod("openMenuWithData", ServerPlayer.class, MenuProvider.class, menuData).invoke(null, player, c.createMenuProvider(), data);
            if (r instanceof OptionalInt oi && oi.isPresent()) c.syncStateToPlayer(player);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            RebirthMod.LOGGER.warn("Bureau Refurbished Furniture indisponible : {}", e.toString());
            return false;
        }
    }

    /** Ordinateur de bord qui est aussi un ordinateur Refurbished, toujours alimenté. */
    public static final class MeridianRfComputer extends ComputerBlockEntity {
        public MeridianRfComputer(BlockPos pos, BlockState state) {
            super(ModBlockEntities.MERIDIAN_COMPUTER_RF.get(), pos, state);
        }

        @Override
        public boolean isNodePowered() {
            return true;
        }
    }

    private RfImpl() {}
}
