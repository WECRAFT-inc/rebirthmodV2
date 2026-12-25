package fr.wecraft.rebirth.bridge;

import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.ShipMotion;
import fr.wecraft.rebirth.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Siège invisible du fauteuil du commandant ; affiche l'état du vaisseau à son occupant. */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<? extends SeatEntity> t, Level l) {
        super(t, l);
        noPhysics = true;
    }

    public static void sit(Level level, BlockPos pos, Player p, Direction facing) { asseoir(level, pos, p, facing, 0.3f); }
    /** h : hauteur de l'assise au-dessus du bas du bloc. */
    public static void asseoir(Level level, BlockPos pos, Player p, Direction facing, float h) {
        if (p.isPassenger()) return;
        for (SeatEntity s : level.getEntitiesOfClass(SeatEntity.class, new net.minecraft.world.phys.AABB(pos))) if (s.isVehicle()) return;
        SeatEntity s = new SeatEntity(ModEntities.SEAT.get(), level);
        s.setPos(pos.getX() + 0.5, pos.getY() + h, pos.getZ() + 0.5);
        s.setYRot(facing.toYRot());
        level.addFreshEntity(s);
        p.setYRot(facing.toYRot());
        p.startRiding(s, true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public boolean isPickable() { return false; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, net.minecraft.world.entity.EntityDimensions d, float scale) {
        return new Vec3(0, 0, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        BlockPos at = blockPosition();
        boolean chair = level().getBlockState(at).getBlock() instanceof BridgeStationBlock b && b.station == BridgeStation.COMMAND;
        if (level().getBlockState(at).getBlock() instanceof fr.wecraft.rebirth.deco.Meubles.Siege g && g.assise() > 0) { if (!isVehicle()) discard(); return; }
        if (!isVehicle() || !chair) { ejectPassengers(); discard(); return; }
        if (tickCount % 20 == 0 && getFirstPassenger() instanceof ServerPlayer sp) sp.displayClientMessage(status(), true);
    }

    /** Ligne d'état du fauteuil : alerte, vitesse, cap, pilote automatique ou astre le plus proche. */
    static Component status() {
        String a = ShipMotion.alert();
        ChatFormatting c = a.equals("rouge") ? ChatFormatting.RED : a.equals("jaune") ? ChatFormatting.GOLD : ChatFormatting.GREEN;
        String auto = ShipMotion.autoTarget();
        String nav;
        if (Navigation.jumping()) nav = "en hyperespace";
        else if (auto != null) nav = "pilote auto → " + name(auto) + " (" + ShipMotion.autoStatus + ")";
        else nav = ShipMotion.nearest();
        return Component.literal("● ALERTE " + a.toUpperCase(Locale.ROOT)).withStyle(c, ChatFormatting.BOLD)
                .append(Component.literal(String.format(Locale.ROOT, "   %.0f b/s · cap %03d° · ", ShipMotion.speed(), Math.floorMod(Math.round(Math.toDegrees(ShipMotion.yaw())), 360))).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(nav).withStyle(ChatFormatting.AQUA));
    }

    private static String name(String id) {
        var sys = Navigation.currentSystem();
        if (sys != null) for (var p : sys.planets) if (p.id.equals(id)) return p.name;
        return id;
    }
}
