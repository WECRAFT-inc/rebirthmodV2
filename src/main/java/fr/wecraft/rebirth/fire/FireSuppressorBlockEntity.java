package fr.wecraft.rebirth.fire;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Diffuseur anti-incendie : raccordé par l'arrière à un réseau d'azote (cuve de N₂). Quand il se déclenche
 * (redstone ou ordre du Meridian), il ouvre le réseau sur la pièce :
 * l'azote noie l'air jusqu'à ce que l'oxygène ne suffise plus à la flamme. Il souffle aussi directement
 * sur les foyers proches.
 */
public class FireSuppressorBlockEntity extends BlockEntity implements GasNode, fr.wecraft.rebirth.power.ToolLinkable {
    private int t;
    private boolean open;
    /** Tuyau de gaz proche relié à la trousse à outils (évite d'avoir un tuyau collé à l'arrière). */
    @Nullable private BlockPos link;

    @Override public String toolLink(ServerLevel level, BlockPos target) {
        if (!(level.getBlockState(target).getBlock() instanceof fr.wecraft.rebirth.block.GasPipeBlock)) return "Reliez le diffuseur à un tuyau de gaz.";
        if (target.distSqr(worldPosition) > 16 * 16) return "Tuyau trop loin (16 blocs maximum).";
        if (target.equals(link)) { link = null; setChanged(); return "Diffuseur détaché du tuyau."; }
        link = target.immutable(); setChanged();
        return "Diffuseur raccordé au tuyau en " + target.toShortString() + ".";
    }
    @Override public java.util.List<BlockPos> toolLinks() { return link == null ? java.util.List.of() : java.util.List.of(link); }
    @Override public String toolHint() { return "Diffuseur : cliquez maintenant un tuyau de gaz (azote) proche."; }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider r) { super.saveAdditional(tag, r); if (link != null) tag.putLong("link", link.asLong()); }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider r) { super.loadAdditional(tag, r); link = tag.contains("link") ? BlockPos.of(tag.getLong("link")) : null; }

    /** Alimentation à distance : on prélève dans les cuves du réseau du tuyau relié et on lâche le gaz dans la pièce. */
    private boolean remoteFeed(ServerLevel sl, Compartment room) {
        if (link == null || !(sl.getBlockState(link).getBlock() instanceof fr.wecraft.rebirth.block.GasPipeBlock)) return false;
        GasNetworks.Network net = GasNetworks.get(sl).networkOfPipe(sl, link);
        if (net == null) return false;
        double moved = 0;
        for (GasHolder h : GasNetworks.holders(sl, net)) {
            if (h.infinite() || h.gas().isEmpty()) continue;
            fr.wecraft.rebirth.chem.GasMix m = h.gas().takeMoles(Math.min(h.gas().total(), 6.0 - moved));
            h.changed();
            if (room != null) { GasHolder rh = Holders.compartment(room, CompartmentManager.get(sl)); rh.gas().addAll(m); rh.changed(); }
            moved += m.total();
            if (moved >= 6.0) break;
        }
        return moved > 0.01;
    }

    public FireSuppressorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FIRE_SUPPRESSOR.get(), pos, state);
    }

    private Direction back() { return getBlockState().getValue(FireDeviceBlock.FACING).getOpposite(); }

    @Override
    public boolean connectsGas(Direction side) { return side == back(); }

    @Nullable
    @Override
    public GasHolder gasHolder(Direction side) {
        if (!open || side != back() || !(level instanceof ServerLevel sl)) return null;
        Compartment c = ShipFires.roomOf(sl, worldPosition, getBlockState().getValue(FireDeviceBlock.FACING));
        return c == null ? null : Holders.compartment(c, CompartmentManager.get(sl));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FireSuppressorBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || ++be.t % 10 != 0) return;
        Compartment room = ShipFires.roomOf(sl, pos, state.getValue(FireDeviceBlock.FACING));
        long now = sl.getGameTime();
        if (room != null) ShipFires.suppressorAlive(room, now);
        // Déclenchement volontaire seulement : redstone ou ordre du Meridian (le détecteur donne l'alarme, pas l'azote).
        boolean on = sl.hasNeighborSignal(pos) || (room != null && ShipFires.suppressing(room, now));
        be.open = on;
        // Le jet direct n'existe que si un tuyau l'alimente par l'arrière.
        BlockPos b = pos.relative(state.getValue(FireDeviceBlock.FACING).getOpposite());
        boolean piped = sl.getBlockEntity(b) instanceof GasNode || sl.getBlockState(b).getBlock() instanceof fr.wecraft.rebirth.block.GasPipeBlock;
        if (on && be.link != null) piped = be.remoteFeed(sl, room) || piped;
        if (on != state.getValue(FireDeviceBlock.ACTIVE)) {
            sl.setBlock(pos, state.setValue(FireDeviceBlock.ACTIVE, on), Block.UPDATE_CLIENTS);
            if (on) sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.2f, 0.6f);
        }
        if (on && be.t % 20 == 0) {
            sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 0.4f);
            if (piped) for (BlockPos f : ShipFires.near(sl, pos, 5, room)) if (sl.getRandom().nextFloat() < 0.35f) ShipFires.extinguish(sl, f, true);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) GasNetworks.get(server).register(worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel server) GasNetworks.get(server).unregister(worldPosition);
        super.setRemoved();
    }
}
