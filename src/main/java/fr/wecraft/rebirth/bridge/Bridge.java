package fr.wecraft.rebirth.bridge;

import fr.wecraft.rebirth.nav.MeridianNav;
import fr.wecraft.rebirth.nav.NavCatalog;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.ShipMotion;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Logique serveur des postes de passerelle (actions reçues des écrans, état partagé avec les clients). */
public final class Bridge {
    private Bridge() {}

    public static final String[] ALERTS = {"verte", "jaune", "rouge"};
    private static String lastSent = "";

    public static void handle(BridgePayload p, Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        if (!(sp.level().getBlockState(p.pos()).getBlock() instanceof BridgeStationBlock b) || sp.distanceToSqr(p.pos().getCenter()) > 64) return;
        String who = sp.getName().getString();
        switch (b.station) {
            case NAVIGATION -> {
                if (Navigation.jumping()) { sp.displayClientMessage(Component.literal("Saut en cours : astrogation indisponible.").withStyle(ChatFormatting.GOLD), true); return; }
                if (p.action().equals("auto")) {
                    NavCatalog.StarSystem sys = Navigation.currentSystem();
                    NavCatalog.Planet pl = null;
                    if (sys != null) for (NavCatalog.Planet q : sys.planets) if (q.id.equals(p.arg())) pl = q;
                    if (pl == null) return;
                    ShipMotion.setAutoTarget(pl.id);
                    MeridianNav.event("NAVIGATION", "Pilote automatique engagé par " + who + " : cap sur " + pl.name + ".");
                } else if (p.action().equals("off")) {
                    ShipMotion.setAutoTarget(null);
                    MeridianNav.event("NAVIGATION", "Pilote automatique coupé par " + who + ".");
                }
            }
            case ENGINES -> {
                if (Navigation.jumping()) return;
                double turn = ShipMotion.turn();
                switch (p.action()) {
                    case "throttle" -> {
                        double t;
                        try { t = Double.parseDouble(p.arg()); } catch (NumberFormatException e) { return; }
                        ShipMotion.command(t, turn);
                    }
                    case "stop" -> {
                        ShipMotion.command(0, 0);
                        MeridianNav.event("MACHINES", "Arrêt d'urgence des moteurs ordonné par " + who + ".");
                    }
                    default -> { return; }
                }
            }
            case COMMS -> {
                if (!p.action().equals("say")) return;
                String text = p.arg().strip();
                if (text.isEmpty()) return;
                Component msg = Component.literal("[Passerelle] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                        .append(Component.literal(who + " : ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(text).withStyle(ChatFormatting.WHITE));
                for (ServerPlayer o : sp.server.getPlayerList().getPlayers()) {
                    o.sendSystemMessage(msg);
                    o.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.7f, 1.4f);
                }
                MeridianNav.event("COMMUNICATIONS", who + " : " + text);
            }
            case TACTICAL -> {
                if (!p.action().equals("alert") || !java.util.Arrays.asList(ALERTS).contains(p.arg())) return;
                setAlert(sp.server, p.arg(), who);
            }
            default -> {}
        }
        sync(sp.server, true);
    }

    /** Condition d'alerte : titre et son pour tout l'équipage, journal du Meridian. */
    public static void setAlert(MinecraftServer srv, String a, String who) {
        if (a.equals(ShipMotion.alert())) return;
        ShipMotion.setAlert(a);
        ChatFormatting c = a.equals("rouge") ? ChatFormatting.RED : a.equals("jaune") ? ChatFormatting.GOLD : ChatFormatting.GREEN;
        Component title = Component.literal("ALERTE " + a.toUpperCase(java.util.Locale.ROOT)).withStyle(c, ChatFormatting.BOLD);
        Component sub = Component.literal(a.equals("rouge") ? "Tout le monde à son poste" : a.equals("jaune") ? "Vigilance accrue" : "Fin d'alerte").withStyle(ChatFormatting.GRAY);
        for (ServerPlayer o : srv.getPlayerList().getPlayers()) {
            o.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
            o.connection.send(new ClientboundSetTitleTextPacket(title));
            o.connection.send(new ClientboundSetSubtitleTextPacket(sub));
            o.playNotifySound(a.equals("rouge") ? SoundEvents.BELL_BLOCK : SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 1f, a.equals("rouge") ? 0.6f : 1.2f);
        }
        MeridianNav.event("PASSERELLE", "Alerte " + a + " déclarée par " + who + ".");
    }

    /** Envoie l'état de la passerelle aux clients (si changé, ou forcé). */
    public static void sync(MinecraftServer srv, boolean force) {
        String t = ShipMotion.autoTarget();
        BridgePayload.State st = new BridgePayload.State(ShipMotion.alert(), t == null ? "" : t, ShipMotion.autoStatus);
        String key = st.alert() + "|" + st.target() + "|" + st.status();
        if (!force && key.equals(lastSent)) return;
        lastSent = key;
        PacketDistributor.sendToAllPlayers(st);
    }

    public static void sendTo(ServerPlayer p) {
        String t = ShipMotion.autoTarget();
        PacketDistributor.sendToPlayer(p, new BridgePayload.State(ShipMotion.alert(), t == null ? "" : t, ShipMotion.autoStatus));
    }
}
