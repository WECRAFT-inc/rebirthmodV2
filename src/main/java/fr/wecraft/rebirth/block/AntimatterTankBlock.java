package fr.wecraft.rebirth.block;

import java.util.Locale;

import com.mojang.serialization.MapCodec;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.nav.MeridianNav;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Cuve à matière noire pressurisée : le carburant des sauts. Son contenu est tenu par la navigation
 * (il compte même quand la cuve n'est pas chargée) ; cassée, elle garde sa charge dans l'objet.
 */
public class AntimatterTankBlock extends Block implements VivantBlockEntity.Porteur {
    public static final MapCodec<AntimatterTankBlock> CODEC = simpleCodec(AntimatterTankBlock::new);

    public AntimatterTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel) {
            Double g = stack.get(ModDataComponents.ANTIMATTER.get());
            Navigation.setTank(level, pos, g == null ? 0 : g);
            MeridianNav.changed();
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel && !old.is(this) && Navigation.tank(level, pos) <= 0) Navigation.setTank(level, pos, 0);
    }

    /** Cassée par un joueur : la charge reste dans l'objet. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel && !player.getAbilities().instabuild) {
            double g = Navigation.tank(level, pos);
            ItemStack drop = new ItemStack(ModItems.ANTIMATTER_TANK.get());
            if (g > 0) drop.set(ModDataComponents.ANTIMATTER.get(), g);
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (level instanceof ServerLevel && !newState.is(this)) {
            Navigation.removeTank(level, pos);
            MeridianNav.changed();
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.ANTIMATTER_CAPSULE.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel) {
            double cap = RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get(), have = Navigation.tank(level, pos);
            double add = RebirthConfig.ANTIMATTER_CAPSULE_G.get();
            if (have + add > cap + 1e-9) {
                player.displayClientMessage(Component.translatable("info.rebirth.antimatter.full"), true);
            } else {
                Navigation.setTank(level, pos, have + add);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                MeridianNav.changed();
                player.displayClientMessage(Component.translatable("info.rebirth.antimatter.level", fmt(have + add), fmt(cap)), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel) {
            player.sendSystemMessage(getName().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            player.sendSystemMessage(Component.translatable("info.rebirth.antimatter.level", fmt(Navigation.tank(level, pos)),
                    fmt(RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get())));
            player.sendSystemMessage(Component.translatable("info.rebirth.antimatter.ship", fmt(Navigation.fuel()), Navigation.tankCount(),
                    Component.translatable("info.rebirth.antimatter.mode." + Navigation.fuelMode())).withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static String fmt(double g) {
        return String.format(Locale.ROOT, "%.2f", g);
    }
}
