package fr.wecraft.rebirth.identity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import fr.wecraft.rebirth.RebirthMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Gestes militaires : salut, garde-à-vous, marche au pas.
 * Le serveur tient la posture de chaque joueur et la transmet à ceux qui le voient ; l'animation est faite côté client.
 */
public final class Emotes {
    private Emotes() {}

    public static final String NONE = "", ATTENTION = "attention", MARCH = "march";
    /** Ordinateur de bord éteint : tête tombée, bras ballants (posé et levé par atlas.Atlas). */
    public static final String OFF = "eteint";
    private static final ResourceLocation MARCH_SPEED = RebirthMod.id("march_pace");
    private static final Map<UUID, String> STANCE = new HashMap<>();
    private static final Map<UUID, Vec3> ANCHOR = new HashMap<>();

    /** Serveur → clients : posture d'un joueur, et s'il commence un salut. */
    public record Sync(String uuid, String stance, boolean salute) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(RebirthMod.id("emote"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64), Sync::uuid, ByteBufCodecs.stringUtf8(32), Sync::stance, ByteBufCodecs.BOOL, Sync::salute, Sync::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static String stance(ServerPlayer p) { return STANCE.getOrDefault(p.getUUID(), NONE); }

    public static void setStance(ServerPlayer p, String stance) {
        if (stance.equals(stance(p))) return;
        if (stance.isEmpty()) STANCE.remove(p.getUUID()); else STANCE.put(p.getUUID(), stance);
        ANCHOR.put(p.getUUID(), p.position());
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MARCH_SPEED);
            if (MARCH.equals(stance)) speed.addTransientModifier(new AttributeModifier(MARCH_SPEED, -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (MARCH.equals(stance)) p.setSprinting(false);
        ShipAi.emote(p, new Sync(p.getUUID().toString(), stance, false));
    }

    public static void salute(ServerPlayer p) {
        ShipAi.emote(p, new Sync(p.getUUID().toString(), stance(p), true));
    }

    private static int run(CommandContext<CommandSourceStack> c, String what) {
        ServerPlayer p = c.getSource().getPlayer();
        if (p == null || OFF.equals(stance(p))) return 0;
        switch (what) {
            case "salute" -> salute(p);
            case ATTENTION -> {
                boolean on = !ATTENTION.equals(stance(p));
                setStance(p, on ? ATTENTION : NONE);
                p.displayClientMessage(Component.literal(on ? "Garde-à-vous." : "Repos."), true);
            }
            case MARCH -> {
                boolean on = !MARCH.equals(stance(p));
                setStance(p, on ? MARCH : NONE);
                p.displayClientMessage(Component.literal(on ? "Marche au pas." : "Repos."), true);
            }
            default -> {
                setStance(p, NONE);
                p.displayClientMessage(Component.literal("Repos."), true);
            }
        }
        return 1;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("geste")
                .then(Commands.literal("salut").executes(c -> run(c, "salute")))
                .then(Commands.literal("gardeavous").executes(c -> run(c, ATTENTION)))
                .then(Commands.literal("marche").executes(c -> run(c, MARCH)))
                .then(Commands.literal("repos").executes(c -> run(c, NONE))));
        d.register(Commands.literal("salut").executes(c -> run(c, "salute")));
        d.register(Commands.literal("gardeavous").executes(c -> run(c, ATTENTION)));
        d.register(Commands.literal("marcheaupas").executes(c -> run(c, MARCH)));
        d.register(Commands.literal("repos").executes(c -> run(c, NONE)));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || OFF.equals(stance(p))) return;
        String s = STANCE.get(p.getUUID());
        if (s == null) return;
        if (ATTENTION.equals(s)) {
            // On rompt le garde-à-vous en se déplaçant.
            Vec3 a = ANCHOR.getOrDefault(p.getUUID(), p.position());
            double dx = p.getX() - a.x, dz = p.getZ() - a.z;
            if (dx * dx + dz * dz > 0.36) {
                setStance(p, NONE);
                p.displayClientMessage(Component.literal("Repos."), true);
            }
        } else if (MARCH.equals(s) && p.isSprinting()) p.setSprinting(false);
        if (p.isSleeping() || p.isPassenger() || p.isFallFlying() || p.isSwimming() || p.isDeadOrDying()) setStance(p, NONE);
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer t && e.getEntity() instanceof ServerPlayer viewer && STANCE.containsKey(t.getUUID()))
            PacketDistributor.sendToPlayer(viewer, new Sync(t.getUUID().toString(), stance(t), false));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        STANCE.remove(e.getEntity().getUUID());
        ANCHOR.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        STANCE.remove(p.getUUID());
        ANCHOR.remove(p.getUUID());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Sync(p.getUUID().toString(), NONE, false));
    }
}
