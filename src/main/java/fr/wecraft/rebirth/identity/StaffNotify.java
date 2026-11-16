package fr.wecraft.rebirth.identity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.UUID;

/** Notification du site vers les membres du staff en jeu (message à l'ordinateur de bord, demande d'aide…). */
public final class StaffNotify {
    private StaffNotify() {}

    /** cmd : { uuids: [...], title, text }. Renvoie null (ordre toujours accepté, même sans destinataire en ligne). */
    public static String notify(MinecraftServer server, JsonObject cmd) {
        if (server == null || !cmd.has("uuids")) return null;
        String title = cmd.has("title") ? cmd.get("title").getAsString() : "ORDINATEUR";
        String text = cmd.has("text") ? cmd.get("text").getAsString() : "";
        for (JsonElement e : cmd.getAsJsonArray("uuids")) {
            ServerPlayer p;
            try { p = server.getPlayerList().getPlayer(UUID.fromString(e.getAsString())); } catch (Exception ex) { continue; }
            if (p == null) continue;
            p.sendSystemMessage(Component.literal("[" + title + "] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal(text + " ").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("[répondre sur la console]").withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/meridian console")))));
            p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.8f, 1.6f);
        }
        return null;
    }
}
