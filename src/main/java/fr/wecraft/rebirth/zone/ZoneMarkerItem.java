package fr.wecraft.rebirth.zone;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.staff.Staff;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Marqueur de zone (staff) : deux clics sur deux blocs opposés rendent tout le volume incassable ; accroupi : retire la zone visée. */
public class ZoneMarkerItem extends Item {
    public ZoneMarkerItem(Properties p) { super(p); }

    private record Corner(String dim, BlockPos at) {}
    private static final Map<UUID, Corner> FIRST = new HashMap<>();
    /** Client : premier coin choisi (contour en cours). */
    public static BlockPos clientFirst;

    private static void say(ServerPlayer p, String s, ChatFormatting c) { p.displayClientMessage(Component.literal(s).withStyle(c), true); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        BlockPos at = c.getClickedPos();
        if (c.getPlayer() == null) return InteractionResult.PASS;
        if (c.getLevel().isClientSide) {
            clientFirst = c.getPlayer().isShiftKeyDown() || clientFirst != null ? null : at.immutable();
            return InteractionResult.SUCCESS;
        }
        if (!(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.PASS;
        if (!Staff.can(p, "zones")) { say(p, "Marqueur réservé au staff.", ChatFormatting.RED); return InteractionResult.CONSUME; }
        String dim = p.level().dimension().location().toString();
        if (p.isShiftKeyDown()) {
            FIRST.remove(p.getUUID());
            Protected.Zone z = Protected.zone(p.level(), at);
            if (z == null) { say(p, "Aucune zone ici.", ChatFormatting.GRAY); return InteractionResult.CONSUME; }
            Protected.get(p.server).remove(z.id());
            say(p, "Zone « " + z.name() + " » retirée : ses blocs redeviennent cassables.", ChatFormatting.GOLD);
            p.level().playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5f, 1.6f);
            return InteractionResult.CONSUME;
        }
        Corner f = FIRST.remove(p.getUUID());
        if (f == null || !f.dim().equals(dim)) {
            FIRST.put(p.getUUID(), new Corner(dim, at.immutable()));
            say(p, "Premier coin : " + at.toShortString() + ". Cliquez le coin opposé.", ChatFormatting.AQUA);
            p.level().playSound(null, at, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, 1.4f);
            return InteractionResult.CONSUME;
        }
        Protected.Zone z = Protected.get(p.server).add(p.level(), f.at(), at, "");
        say(p, z.name() + " : " + z.size() + " blocs incassables. (/zone nommer " + z.id() + " …)", ChatFormatting.GREEN);
        p.level().playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5f, 1.6f);
        return InteractionResult.CONSUME;
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Outil du staff · zones incassables").withStyle(ChatFormatting.LIGHT_PURPLE));
        l.add(Component.literal("Deux clics sur deux coins opposés : tout le volume devient incassable.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Accroupi + clic dans une zone : la retirer. En main, les contours sont visibles.").withStyle(ChatFormatting.GRAY));
    }
}
