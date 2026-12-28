package fr.wecraft.rebirth.power;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquets du réseau électrique. */
public final class PowerPayloads {
    private PowerPayloads() {}

    /** Écran d'un panneau (JSON de PowerGrid.panelInfo). */
    public record PanelInfo(BlockPos pos, String json) implements CustomPacketPayload {
        public static final Type<PanelInfo> TYPE = new Type<>(RebirthMod.id("power_panel"));
        public static final StreamCodec<ByteBuf, PanelInfo> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, PanelInfo::pos, ByteBufCodecs.stringUtf8(1 << 16), PanelInfo::json, PanelInfo::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Action depuis l'écran d'un panneau : reset / open / close d'un plomb de la chaîne. */
    public record PanelAction(BlockPos pos, String breaker, String action) implements CustomPacketPayload {
        public static final Type<PanelAction> TYPE = new Type<>(RebirthMod.id("power_panel_action"));
        public static final StreamCodec<ByteBuf, PanelAction> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, PanelAction::pos,
                ByteBufCodecs.stringUtf8(256), PanelAction::breaker, ByteBufCodecs.stringUtf8(32), PanelAction::action, PanelAction::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** État électrique d'un appareil ordinaire qu'on vient d'ouvrir (bandeau dans son interface). */
    public record Appliance(BlockPos pos, boolean linked, boolean powered, String panel, double watts) implements CustomPacketPayload {
        public static final Type<Appliance> TYPE = new Type<>(RebirthMod.id("power_appliance"));
        public static final StreamCodec<ByteBuf, Appliance> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Appliance::pos, ByteBufCodecs.BOOL, Appliance::linked,
                ByteBufCodecs.BOOL, Appliance::powered, ByteBufCodecs.stringUtf8(128), Appliance::panel, ByteBufCodecs.DOUBLE, Appliance::watts, Appliance::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Bouton marche/arrêt d'une interface d'appareil. */
    public record Toggle(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Toggle> TYPE = new Type<>(RebirthMod.id("power_toggle"));
        public static final StreamCodec<ByteBuf, Toggle> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Toggle::pos, Toggle::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Liaisons visibles autour d'un joueur qui tient la trousse : x1 y1 z1 x2 y2 z2 kind (… répété). */
    public record Links(String data) implements CustomPacketPayload {
        public static final Type<Links> TYPE = new Type<>(RebirthMod.id("toolkit_links"));
        public static final StreamCodec<ByteBuf, Links> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 18), Links::data, Links::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void handleAction(net.minecraft.server.level.ServerPlayer p, PanelAction a) {
        if (!fr.wecraft.rebirth.nav.SableCompat.near(p, a.pos(), 8)) return;
        if (!(p.level().getBlockState(a.pos()).getBlock() instanceof PowerPanelBlock pb)) return;
        PowerGrid g = PowerGrid.get(p.getServer());
        PowerGrid.Panel pn = g.panel(p.level(), a.pos());
        String own = pb.isDeckMeter() ? "deck:" + (pn == null ? "?" : pn.deck) : "room:" + PowerGrid.key(p.level(), a.pos());
        if (!a.breaker().equals(own) && !p.hasPermissions(2)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Plomb du pont : à réarmer sur le compteur du pont ou depuis la console."), true);
            return;
        }
        String err = switch (a.action()) {
            case "reset" -> { String e = g.reset(p.getServer(), a.breaker(), false); if (e == null && g.plombsSautes()) { e = PowerGrid.auReacteur(p.getServer()); if (e == null) g.rearmer(p.getServer(), fr.wecraft.rebirth.identity.Identity.shipName(p)); } yield e; }
            case "open" -> g.setOpen(p.getServer(), a.breaker(), true);
            case "close" -> g.setOpen(p.getServer(), a.breaker(), false);
            default -> null;
        };
        if (err != null) p.displayClientMessage(net.minecraft.network.chat.Component.literal(err).withStyle(net.minecraft.ChatFormatting.RED), true);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new PanelInfo(a.pos(), g.panelInfo(p.getServer(), p.level(), a.pos()).toString()));
    }
}
