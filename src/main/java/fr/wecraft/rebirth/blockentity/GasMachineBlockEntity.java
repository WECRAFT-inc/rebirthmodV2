package fr.wecraft.rebirth.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.Gas;
import fr.wecraft.rebirth.block.GasMachineBlock;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.chem.Chemistry;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.gasnet.GasNode;
import fr.wecraft.rebirth.gasnet.Holders;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;

/**
 * Machine du circuit des gaz : énergie FE + ports gaz (petits volumes tampons raccordables aux tuyaux).
 * Convention : face avant = vers le joueur à la pose ; ARRIÈRE = entrée, DESSUS = sortie principale,
 * CÔTÉ (à droite vu de face) = sortie secondaire.
 */
public abstract class GasMachineBlockEntity extends PoweredMachineBlockEntity implements GasNode {

    public enum Side { FRONT, BACK, TOP, BOTTOM, SIDE }

    public final class Port {
        public final String name;
        public final Side side;
        public final boolean input;
        public final Holders.Buffer buffer;
        /** Pression maximale à laquelle la machine remplit ce port (sorties). */
        public double maxKPa = RebirthConfig.MACHINE_PORT_MAX_KPA.get();

        Port(String name, Side side, boolean input) {
            this.name = name;
            this.side = side;
            this.input = input;
            this.buffer = new Holders.Buffer(RebirthConfig.PORT_BUFFER_M3.get(), GasMachineBlockEntity.this::setChanged);
        }

        public GasMix gas() {
            return buffer.gas();
        }

        public double kPa() {
            return buffer.pressureKPa();
        }

        public boolean full() {
            return kPa() >= maxKPa;
        }

        public Direction direction() {
            return GasMachineBlockEntity.this.direction(side);
        }
    }

    protected final List<Port> ports = new ArrayList<>();

    protected GasMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int maxReceive) {
        super(type, pos, state, capacity, maxReceive);
    }

    protected Port addPort(String name, Side side, boolean input) {
        Port p = new Port(name, side, input);
        ports.add(p);
        return p;
    }

    /** Port par nom (tests, commandes). */
    @Nullable
    public Port port(String name) {
        for (Port p : ports) if (p.name.equals(name)) return p;
        return null;
    }

    public Direction facing() {
        BlockState s = getBlockState();
        return s.hasProperty(GasMachineBlock.FACING) ? s.getValue(GasMachineBlock.FACING) : Direction.NORTH;
    }

    public Direction direction(Side side) {
        Direction f = facing();
        return switch (side) {
            case FRONT -> f;
            case BACK -> f.getOpposite();
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
            case SIDE -> f.getAxis().isHorizontal() ? f.getCounterClockWise() : Direction.EAST;
        };
    }

    /** Un port peut être désactivé (tuyau directionnel fermé...). */
    protected boolean portEnabled(Port p) {
        return true;
    }

    @Nullable
    private Port portAt(Direction side) {
        for (Port p : ports) if (portEnabled(p) && p.direction() == side) return p;
        return null;
    }

    @Override
    public boolean connectsGas(Direction side) {
        return portAt(side) != null;
    }

    @Nullable
    @Override
    public GasHolder gasHolder(Direction side) {
        Port p = portAt(side);
        return p == null ? null : p.buffer;
    }

    /** Vrai si un tuyau (ou un autre nœud) est raccordé à ce port. */
    protected boolean piped(Port p) {
        return level != null && GasNetworks.isConnected(level, worldPosition, p.direction());
    }

    /**
     * Volume d'où la machine aspire : le port s'il est raccordé, sinon la pièce étanche voisine (null si aucune).
     */
    @Nullable
    protected GasHolder intake(ServerLevel level, Port p) {
        if (piped(p)) return p.buffer;
        return adjacentRoom(level);
    }

    @Nullable
    protected GasHolder adjacentRoom(ServerLevel level) {
        CompartmentManager m = CompartmentManager.get(level);
        Compartment c = m.adjacentTo(worldPosition);
        if (c == null || c.status() != Compartment.Status.SEALED) return null;
        return Holders.compartment(c, m);
    }

    /** Énergie (FE) d'une compression isotherme de {@code mol} moles de {@code fromKPa} à {@code toKPa}. */
    protected static double compressionFe(double mol, double fromKPa, double toKPa) {
        double ratio = Math.max(1.0, toKPa) / Math.max(1.0, fromKPa);
        if (ratio <= 1.0) return 0;
        double kJPerMol = Gas.R * Gas.CABIN_TEMPERATURE * Math.log(ratio) / 1000.0;
        return Chemistry.fe(kJPerMol, mol);
    }

    // --------------------------------------------------------------- inventaire / fluides (optionnels)

    @Nullable
    public IFluidHandler fluidHandler(@Nullable Direction side) {
        return null;
    }

    @Nullable
    public IItemHandler itemHandler(@Nullable Direction side) {
        return null;
    }

    /** Inventaire interne (déposé au sol quand la machine est cassée). */
    @Nullable
    protected ItemStackHandler inventory() {
        return null;
    }

    /**
     * Pousse le contenu d'un emplacement vers les inventaires voisins qui l'acceptent
     * (ex : carbone → catalyseur à méthane collé à la machine).
     */
    protected void pushItems(ServerLevel level, int slot) {
        ItemStackHandler inv = inventory();
        if (inv == null || inv.getStackInSlot(slot).isEmpty() || level.getGameTime() % 10 != 0) return;
        for (Direction d : Direction.values()) {
            ItemStack stack = inv.getStackInSlot(slot);
            if (stack.isEmpty()) return;
            IItemHandler target = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    worldPosition.relative(d), d.getOpposite());
            if (target == null) continue;
            ItemStack rest = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) inv.setStackInSlot(slot, rest);
        }
    }

    /** Machine cassée : les objets tombent, le gaz des ports s'échappe dans la pièce voisine. */
    public void dropContents(Level level, BlockPos pos) {
        ItemStackHandler inv = inventory();
        if (inv != null) {
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack st = inv.getStackInSlot(i);
                if (!st.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st.copy());
            }
        }
        if (level instanceof ServerLevel server) {
            GasHolder room = adjacentRoom(server);
            if (room != null) {
                for (Port p : ports) room.gas().addAll(p.gas());
                room.changed();
            }
        }
    }

    /** Clic droit avec un objet ; PASS pour laisser le comportement par défaut. */
    public ItemInteractionResult useItem(Player player, InteractionHand hand, ItemStack stack) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Accroupi + clic droit main vide (ex : récupérer le contenu, changer de réglage). Vrai si traité. */
    public boolean sneakUse(Player player) {
        return false;
    }

    // --------------------------------------------------------------- réseau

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

    @Override
    public void appendInfo(List<Component> lines) {
        super.appendInfo(lines);
        for (Port p : ports) {
            if (!portEnabled(p)) continue;
            lines.add(Component.translatable("info.rebirth.port", Component.translatable("port.rebirth." + p.name),
                            Component.translatable("side.rebirth." + p.side.name().toLowerCase(Locale.ROOT)),
                            String.format(Locale.ROOT, "%.1f", p.kPa()), GasPipeBlock.composition(p.gas()))
                    .withStyle(p.input ? ChatFormatting.BLUE : ChatFormatting.GOLD));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ItemStackHandler inv = inventory();
        if (inv != null) tag.put("inventory", inv.serializeNBT(registries));
        CompoundTag pt = new CompoundTag();
        for (Port p : ports) pt.put(p.name, p.gas().save());
        tag.put("ports", pt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ItemStackHandler inv = inventory();
        if (inv != null && tag.contains("inventory")) inv.deserializeNBT(registries, tag.getCompound("inventory"));
        CompoundTag pt = tag.getCompound("ports");
        for (Port p : ports) {
            p.gas().clear();
            p.gas().addAll(GasMix.load(pt.getCompound(p.name)));
        }
    }
}
