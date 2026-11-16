package fr.wecraft.rebirth.client.update;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.update.ModUpdater;
import fr.wecraft.rebirth.update.UpdatePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Côté joueur : récupère la version du serveur et l'installe pour le prochain lancement. */
public final class ClientUpdater {
    private ClientUpdater() {}
    private static ByteArrayOutputStream buf;
    private static UpdatePayloads.Offer offer;
    private static String installed;

    public static void onOffer(UpdatePayloads.Offer o) {
        Path own = ModUpdater.ownJar();
        if (own == null || o.version().equals(installed)) return;            // développement, ou déjà installée
        if (o.version().equals(ModUpdater.version())) return;
        offer = o; buf = new ByteArrayOutputStream(o.size());
        RebirthMod.LOGGER.info("[MAJ] Le serveur a Rebirth {} (nous : {}) : téléchargement…", o.version(), ModUpdater.version());
        toast("Mise à jour de Rebirth", "Téléchargement de la version " + o.version() + "…");
        PacketDistributor.sendToServer(new UpdatePayloads.Request(o.sha256(), 0));
    }

    public static void onChunk(UpdatePayloads.Chunk c) {
        if (offer == null || buf == null || c.offset() != buf.size()) return;
        buf.writeBytes(c.data());
        if (buf.size() < c.total()) return;
        byte[] all = buf.toByteArray();
        buf = null;
        try {
            String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(all));
            if (!sha.equals(offer.sha256())) { RebirthMod.LOGGER.warn("[MAJ] Empreinte incorrecte, mise à jour annulée."); offer = null; return; }
            Path own = ModUpdater.ownJar();
            Path dst = own.getParent().resolve("rebirth-" + offer.version() + ".jar");
            Files.write(dst, all);
            if (!dst.equals(own)) ModUpdater.removeOnExit(own);
            installed = offer.version();
            Minecraft mc = Minecraft.getInstance();
            toast("Rebirth " + installed + " installé", "Relancez le jeu pour l'utiliser.");
            if (mc.player != null) mc.player.displayClientMessage(Component.literal("[Rebirth] Version " + installed + " installée : elle sera utilisée à votre prochain lancement du jeu.").withStyle(ChatFormatting.AQUA), false);
        } catch (Exception e) {
            RebirthMod.LOGGER.warn("[MAJ] Installation impossible : {}", e.toString());
        }
        offer = null;
    }

    static void toast(String title, String text) {
        Minecraft mc = Minecraft.getInstance();
        SystemToast.addOrUpdate(mc.getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, Component.literal(title), Component.literal(text));
    }
}
