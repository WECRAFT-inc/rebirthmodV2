package fr.wecraft.rebirth.screen;

import java.util.List;

import fr.wecraft.rebirth.compat.RfCompat;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Ouverture des ordinateurs : demande une session Meridian au nom du joueur, puis ouvre l'interface. */
public final class ComputerService {

    public static boolean isComputer(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof MeridianComputerBlock || RfCompat.isRfComputer(level.getBlockEntity(pos));
    }

    /** Clé de recopie de l'ordinateur en pos. */
    public static String mirrorKey(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MeridianComputerBlockEntity c) return c.key();
        return "P" + Integer.toHexString((level.dimension().location() + "|" + pos.asLong()).hashCode() ^ 0x5bd1e995);
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        Level level = player.level();
        if (!isComputer(level, pos) || !fr.wecraft.rebirth.nav.SableCompat.near(player, pos, 10)) return;
        List<ScreenRelayBlockEntity> relays = Screens.relaysFor(level, pos);
        ScreenRelayBlockEntity first = relays.isEmpty() ? null : relays.get(0);
        int screens = relays.stream().mapToInt(r -> r.screens().size()).sum();
        String mode = first == null ? "default" : first.mode(), page = first == null ? "overview" : first.page(), text = first == null ? "" : first.text();
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        if (link == null || !link.online()) {
            PacketDistributor.sendToPlayer(player, new ScreenPayloads.OpenComputer(pos, "", mode, page, text, relays.size(), screens));
            return;
        }
        java.util.UUID who = fr.wecraft.rebirth.identity.Identity.shipIdentity(player);
        if (who == null && !player.hasPermissions(2)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[MERIDIAN] Aucune puce valide sur vous : accès refusé.").withStyle(net.minecraft.ChatFormatting.RED));
            return;
        }
        link.requestConsoleUrl(who != null ? who : player.getUUID(), who != null ? fr.wecraft.rebirth.identity.Identity.shipName(player) : MeridianService.displayName(player), null, false).whenComplete((url, err) ->
                player.server.execute(() -> PacketDistributor.sendToPlayer(player,
                        new ScreenPayloads.OpenComputer(pos, err == null ? url + "&mirror=" + mirrorKey(level, pos) : "", mode, page, text, relays.size(), screens))));
    }

    private ComputerService() {}
}
