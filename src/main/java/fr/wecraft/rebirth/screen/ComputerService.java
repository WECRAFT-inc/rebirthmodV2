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
        return level.getBlockState(pos).getBlock() instanceof MeridianComputerBlock || RfCompat.isRfComputer(level.getBlockEntity(pos))
                || level.getBlockState(pos).getBlock() instanceof ComputerDeskBlock && level.getBlockState(pos).getValue(ComputerDeskBlock.SETUP).computer();
    }

    /** Clé de recopie de l'ordinateur en pos. */
    public static String mirrorKey(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MeridianComputerBlockEntity c) return c.key();
        return "P" + Integer.toHexString((level.dimension().location() + "|" + pos.asLong()).hashCode() ^ 0x5bd1e995);
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        openAs(player, pos, null, null);
    }

    /** Ouvre la console en tant que {@code as} (session ouverte), ou avec l'identité portée par le joueur. */
    public static void openAs(ServerPlayer player, BlockPos pos, @javax.annotation.Nullable java.util.UUID as, @javax.annotation.Nullable String asName) {
        Level level = player.level();
        if (!isComputer(level, pos) || !fr.wecraft.rebirth.nav.SableCompat.near(player, pos, 10)) return;
        List<ScreenRelayBlockEntity> relays = Screens.relaysFor(level, pos);
        ScreenRelayBlockEntity first = relays.isEmpty() ? null : relays.get(0);
        int screens = relays.stream().mapToInt(r -> r.screens().size()).sum();
        String mode = first == null ? "default" : first.mode(), page = first == null ? "overview" : first.page(), text = first == null ? "" : first.text();
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null || fr.wecraft.rebirth.atlas.Atlas.down() && !player.hasPermissions(2) ? null : svc.link();
        if (link == null || !link.online()) {
            PacketDistributor.sendToPlayer(player, new ScreenPayloads.OpenComputer(pos, "", mode, page, text, relays.size(), screens));
            return;
        }
        java.util.UUID who = as != null ? as : fr.wecraft.rebirth.identity.Identity.shipIdentity(player);
        if (who == null && !player.hasPermissions(2)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[MERIDIAN] Aucune puce valide sur vous : accès refusé.").withStyle(net.minecraft.ChatFormatting.RED));
            return;
        }
        String whoName = as != null && asName != null ? asName : who != null ? fr.wecraft.rebirth.identity.Identity.shipName(player) : MeridianService.displayName(player);
        link.requestConsoleUrl(who != null ? who : player.getUUID(), whoName, null, false).whenComplete((url, err) ->
                player.server.execute(() -> PacketDistributor.sendToPlayer(player,
                        new ScreenPayloads.OpenComputer(pos, err == null ? url + "&mirror=" + mirrorKey(level, pos) + fr.wecraft.rebirth.local.WorkstationBlock.base(player) : "", mode, page, text, relays.size(), screens))));
    }

    private ComputerService() {}
}
