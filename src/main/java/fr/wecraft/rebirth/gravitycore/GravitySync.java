package fr.wecraft.rebirth.gravitycore;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Synchronisation serveur → client du composant de gravité (remplace la synchro de Cardinal Components). */
public final class GravitySync {

    public record Payload(int entityId, CompoundTag data) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(RebirthMod.id("gravity_sync"));
        public static final StreamCodec<FriendlyByteBuf, Payload> CODEC = StreamCodec.ofMember(Payload::write, Payload::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
            buf.writeNbt(data);
        }

        private static Payload read(FriendlyByteBuf buf) {
            int id = buf.readVarInt();
            CompoundTag tag = buf.readNbt();
            return new Payload(id, tag == null ? new CompoundTag() : tag);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static Payload payload(Entity entity, GravityComponent component) {
        CompoundTag tag = new CompoundTag();
        component.writeToNbt(tag, entity.registryAccess());
        return new Payload(entity.getId(), tag);
    }

    public static void syncToTrackingAndSelf(Entity entity, GravityComponent component) {
        if (entity.level().isClientSide()) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload(entity, component));
    }

    public static void syncToTracking(Entity entity, GravityComponent component) {
        if (entity.level().isClientSide()) return;
        PacketDistributor.sendToPlayersTrackingEntity(entity, payload(entity, component));
    }

    public static void syncTo(ServerPlayer player, Entity entity) {
        if (!GravityChangerAPI.canChangeGravity(entity)) return;
        PacketDistributor.sendToPlayer(player, payload(entity, GravityChangerAPI.getGravityComponent(entity)));
    }

    /** Côté client (thread principal). N'utilise aucune classe client directement. */
    public static void handle(Payload payload, IPayloadContext ctx) {
        Entity entity = ctx.player().level().getEntity(payload.entityId());
        if (entity == null || !GravityChangerAPI.canChangeGravity(entity)) return;
        GravityChangerAPI.getGravityComponent(entity).applySyncTag(payload.data(), entity.registryAccess());
    }

    private GravitySync() {}
}
