package fr.wecraft.rebirth.suit;

import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Systèmes de la combinaison EVA : batterie (régulation thermique, communications, lampe de casque), lampe de casque
 * visible des autres (vraie lumière dans le monde), état partagé avec les joueurs proches (lampe, jetpack).
 */
public final class Suit {
    private Suit() {}

    /** Consommations par seconde (part de la batterie). */
    public static final double DRAIN_COMMS = 0.0004, DRAIN_THERMAL = 0.0007, DRAIN_LAMP = 0.0003, RECHARGE_INSIDE = 0.002;

    public static double power(ItemStack chest) {
        if (!EvaSuitItem.isTank(chest)) return -1;
        Double d = chest.get(ModDataComponents.SUIT_POWER.get());
        return d == null ? 1.0 : d;
    }

    public static void setPower(ItemStack chest, double v) {
        chest.set(ModDataComponents.SUIT_POWER.get(), Math.max(0, Math.min(1, v)));
    }

    public static double power(Player p) { return power(p.getItemBySlot(EquipmentSlot.CHEST)); }

    /* ------------------------------------------------------------ état par joueur (serveur) */

    static final Map<UUID, Boolean> LAMP = new HashMap<>();
    static final Map<UUID, BlockPos> LIGHT_AT = new HashMap<>();
    static final Map<UUID, Long> THRUST_UNTIL = new HashMap<>();

    public static boolean lampOn(Player p) { return Boolean.TRUE.equals(LAMP.get(p.getUUID())); }
    public static boolean thrusting(Player p) { Long t = THRUST_UNTIL.get(p.getUUID()); return t != null && t > p.level().getGameTime(); }

    /** Touche « lampe de casque ». */
    public static void toggleLamp(ServerPlayer p) {
        if (!(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof EvaSuitItem)) {
            p.displayClientMessage(Component.literal("Il faut un casque de combinaison EVA ou E.T.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        boolean on = !lampOn(p);
        if (on && power(p) == 0) { p.displayClientMessage(Component.literal("Batterie de la combinaison vide.").withStyle(ChatFormatting.RED), true); return; }
        LAMP.put(p.getUUID(), on);
        if (!on) clearLight(p);
        p.displayClientMessage(Component.literal("Lampe de casque " + (on ? "allumée" : "éteinte") + ".").withStyle(ChatFormatting.AQUA), true);
        broadcast(p);
    }

    /** Chaque seconde (LifeSupport) : batterie de la combinaison portée. bad = milieu hostile (vide, air irrespirable). */
    public static boolean tickPower(ServerPlayer p, boolean fullSuit, boolean bad, boolean breathableInside) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!fullSuit || !EvaSuitItem.isTank(chest)) {
            COMMS_DOWN.remove(p.getUUID());
            if (lampOn(p) && !(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof EvaSuitItem)) { LAMP.remove(p.getUUID()); clearLight(p); broadcast(p); }
            return true;
        }
        double pw = power(chest);
        double drain = (bad ? DRAIN_COMMS + DRAIN_THERMAL : 0) + (lampOn(p) ? DRAIN_LAMP : 0);
        if (!bad && breathableInside) drain -= RECHARGE_INSIDE;
        double np = Math.max(0, Math.min(1, pw - drain));
        if (np != pw) setPower(chest, np);
        if (np == 0 && lampOn(p)) { LAMP.remove(p.getUUID()); clearLight(p); broadcast(p); }
        boolean down = bad && np == 0;
        if (down && COMMS_DOWN.add(p.getUUID())) {
            fr.wecraft.rebirth.chip.ChipService.dropCallsOf(p.server, p.getUUID(), "Combinaison sans batterie : communications coupées.");
            p.displayClientMessage(Component.literal("Batterie vide : régulation thermique et communications coupées.").withStyle(ChatFormatting.RED), false);
        } else if (!down) COMMS_DOWN.remove(p.getUUID());
        if (bad && np < 0.15 && np > 0 && (p.tickCount / 20) % 10 == 5)
            p.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT, "Combinaison : batterie %d %% — régulation thermique bientôt coupée.", Math.round(np * 100))).withStyle(ChatFormatting.GOLD), true);
        return np > 0;
    }

    /** Chaque tick : la lumière de la lampe suit le regard (bloc de lumière invisible devant le casque). */
    public static void tickLamp(ServerPlayer p) {
        if (!lampOn(p)) return;
        if (p.tickCount % 2 != 0) return;
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockPos target = null;
        for (double d = 3.0; d >= 1.0; d -= 1.0) {
            BlockPos q = BlockPos.containing(eye.add(look.scale(d)));
            BlockState s = l.getBlockState(q);
            if (s.isAir() || s.is(Blocks.LIGHT)) { target = q; break; }
        }
        BlockPos old = LIGHT_AT.get(p.getUUID());
        if (target != null && target.equals(old)) return;
        clearLight(p);
        if (target == null) return;
        l.setBlock(target, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13), 2 | 16);
        LIGHT_AT.put(p.getUUID(), target.immutable());
    }

    public static void clearLight(Player p) {
        BlockPos old = LIGHT_AT.remove(p.getUUID());
        if (old != null && p.level().getBlockState(old).is(Blocks.LIGHT)) p.level().setBlock(old, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    public static void logout(ServerPlayer p) {
        clearLight(p);
        LAMP.remove(p.getUUID());
        THRUST_UNTIL.remove(p.getUUID());
        SENT.remove(p.getUUID());
        COMMS_DOWN.remove(p.getUUID());
    }

    static final Map<UUID, Integer> SENT = new HashMap<>();
    /** Scaphandriers dehors avec une batterie vide : plus de communications. */
    static final java.util.Set<UUID> COMMS_DOWN = new java.util.HashSet<>();

    public static boolean commsDown(UUID id) { return COMMS_DOWN.contains(id); }

    /** Chaque seconde : renvoie l'état s'il a changé (jetpack mis ou retiré…). */
    public static void syncIfChanged(ServerPlayer p) {
        int key = (lampOn(p) ? 1 : 0) | (Jetpack.worn(p) ? 2 : 0) | (thrusting(p) ? 4 : 0);
        Integer old = SENT.get(p.getUUID());
        if (old == null || old != key) broadcast(p);
    }

    /** Lampe et jetpack visibles des joueurs proches. */
    public static void broadcast(ServerPlayer p) {
        SuitPayloads.State st = new SuitPayloads.State(p.getId(), lampOn(p), Jetpack.worn(p), thrusting(p));
        SENT.put(p.getUUID(), (st.lamp() ? 1 : 0) | (st.jetpack() ? 2 : 0) | (st.thrusting() ? 4 : 0));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, st);
    }
}
