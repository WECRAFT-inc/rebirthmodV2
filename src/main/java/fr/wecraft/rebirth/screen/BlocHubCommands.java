package fr.wecraft.rebirth.screen;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.wecraft.rebirth.compat.RfCompat;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.UUID;

/**
 * Commandes d'animation de la parodie BlocHub (Mindows) :
 *   /rebirth blochub nom <joueur> <nom…>        ce nom apparaîtra dans les popups BlocHub du joueur
 *   /rebirth blochub nom <joueur> effacer       retire les noms forcés
 *   /rebirth blochub installer [joueur]         installe BlocHub sur l'ordinateur le plus proche du joueur (ou de vous)
 *   /rebirth blochub popup <joueur> [texte…]    popup BlocHub à la prochaine ouverture d'une application par le joueur
 */
public final class BlocHubCommands {
    private BlocHubCommands() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("blochub")
                        .then(Commands.literal("nom").then(Commands.argument("joueur", EntityArgument.player())
                                .then(Commands.literal("effacer").executes(c -> name(c, null)))
                                .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> name(c, StringArgumentType.getString(c, "nom"))))))
                        .then(Commands.literal("installer")
                                .executes(c -> install(c, c.getSource().getPlayerOrException()))
                                .then(Commands.argument("joueur", EntityArgument.player()).executes(c -> install(c, EntityArgument.getPlayer(c, "joueur")))))
                        .then(Commands.literal("popup").then(Commands.argument("joueur", EntityArgument.player())
                                .executes(c -> popup(c, null))
                                .then(Commands.argument("texte", StringArgumentType.greedyString()).executes(c -> popup(c, StringArgumentType.getString(c, "texte"))))))));
    }

    private static UUID personOf(ServerPlayer p) {
        UUID u = Identity.shipIdentity(p);
        return u != null ? u : p.getUUID();
    }

    private static boolean send(CommandContext<CommandSourceStack> c, JsonObject o) {
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null || !svc.link().online()) {
            c.getSource().sendFailure(Component.literal("[BLOCHUB] Meridian hors ligne : commande non transmise."));
            return false;
        }
        o.addProperty("type", "bh");
        svc.link().send(o);
        return true;
    }

    private static int ok(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal("[BLOCHUB] " + msg).withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static int name(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "joueur");
        JsonObject o = new JsonObject();
        o.addProperty("op", "name");
        o.addProperty("uuid", personOf(p).toString());
        if (name == null) o.addProperty("clear", true); else o.addProperty("name", name);
        if (!send(c, o)) return 0;
        return ok(c, name == null ? "Noms forcés retirés pour " + p.getGameProfile().getName() + "."
                : "« " + name + " » apparaîtra dans les popups BlocHub de " + p.getGameProfile().getName() + ".");
    }

    private static int popup(CommandContext<CommandSourceStack> c, String text) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "joueur");
        JsonObject o = new JsonObject();
        o.addProperty("op", "popup");
        o.addProperty("uuid", personOf(p).toString());
        if (text != null) o.addProperty("text", text);
        if (!send(c, o)) return 0;
        return ok(c, "Popup BlocHub programmée pour la prochaine application ouverte par " + p.getGameProfile().getName() + ".");
    }

    private static int install(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        BlockPos pc = nearestComputer(p.serverLevel(), p.blockPosition(), 48);
        if (pc == null) { c.getSource().sendFailure(Component.literal("[BLOCHUB] Aucun ordinateur à moins de 48 blocs.")); return 0; }
        JsonObject o = new JsonObject();
        o.addProperty("op", "install");
        o.addProperty("pc", ComputerService.mirrorKey(p.level(), pc));
        if (!send(c, o)) return 0;
        return ok(c, "BlocHub installé sur l'ordinateur en " + pc.toShortString() + ".");
    }

    /** Ordinateur Meridian (ou ordinateur RF) chargé le plus proche, dans un rayon donné. */
    public static BlockPos nearestComputer(ServerLevel level, BlockPos from, int r) {
        BlockPos best = null; double bd = (double) r * r;
        int cx = from.getX() >> 4, cz = from.getZ() >> 4, cr = (r >> 4) + 1;
        for (int x = cx - cr; x <= cx + cr; x++) for (int z = cz - cr; z <= cz + cr; z++) {
            LevelChunk ch = level.getChunkSource().getChunkNow(x, z);
            if (ch == null) continue;
            for (BlockEntity be : ch.getBlockEntities().values()) {
                if (!(be instanceof MeridianComputerBlockEntity) && !RfCompat.isRfComputer(be)) continue;
                double d = be.getBlockPos().distSqr(from);
                if (d < bd) { bd = d; best = be.getBlockPos(); }
            }
        }
        return best;
    }
}
