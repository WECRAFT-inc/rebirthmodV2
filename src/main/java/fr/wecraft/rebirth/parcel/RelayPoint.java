package fr.wecraft.rebirth.parcel;

import java.util.List;

import fr.wecraft.rebirth.drone.DroneItem;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** Point relais (Meridian Locker ou Meridian Relay) : les colis achetés sur le Store y sont déposés par drone. */
public class RelayPoint extends GiantCoreBlockEntity {
    public static final GiantSpec LOCKER = new GiantSpec("meridian_locker", 3, 3, 1), RELAY = new GiantSpec("meridian_relay", 3, 3, 1);

    public RelayPoint(BlockPos p, BlockState s) { super(ModBlockEntities.RELAY_POINT.get(), p, s); running = true; intensity = 1; }

    public boolean locker() { return getBlockState().is(ModBlocks.MERIDIAN_LOCKER.get()); }
    @Override public GiantSpec spec() { return locker() ? LOCKER : RELAY; }
    @Override public double powerDemand() { return 0; }
    @Override public String runSound() { return null; }

    @Override
    protected void serverTick(ServerLevel l) {
        running = true; intensity = 1;
        if (ticks % 100 == 1) Parcels.get(l.getServer()).seen(l, worldPosition, facing(), locker());
    }

    @Override protected void clientTick() { running = true; intensity = 1; super.clientTick(); animLevel = 1; }

    @Override
    public InteractionResult use(Player player) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.PASS;
        if (DroneItem.recharge(p.getMainHandItem())) {
            level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.6f, 1.6f);
            p.displayClientMessage(Component.literal("Drone rechargé.").withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }
        Parcels.get(p.server).seen((ServerLevel) level, worldPosition, facing(), locker());
        Parcels.open(p, worldPosition);
        return InteractionResult.CONSUME;
    }

    @Override protected void info(List<Component> lines) {}

    @Override
    protected void removed() {
        super.removed();
        if (level instanceof ServerLevel l) Parcels.get(l.getServer()).gone(l, worldPosition);
    }
}
