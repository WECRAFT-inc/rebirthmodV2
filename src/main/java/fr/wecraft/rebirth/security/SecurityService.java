package fr.wecraft.rebirth.security;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.door.reader.AccessCardItem;
import fr.wecraft.rebirth.door.reader.CardHolderItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Côté serveur des systèmes de sécurité : passage devant un lecteur ou un coffre (code, carte, empreinte), réglages du
 * propriétaire, piratage au boîtier d'intrusion (mini-jeu + temps passé à côté).
 */
public final class SecurityService {
    private SecurityService() {}

    public static List<String> presentedCards(ServerPlayer p) {
        List<String> ids = new ArrayList<>();
        for (ItemStack st : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if (st.getItem() instanceof AccessCardItem) ids.add(AccessCardItem.id(st, p.getRandom()));
            else if (st.getItem() instanceof CardHolderItem) ids.addAll(CardHolderItem.ids(st));
        }
        return ids;
    }

    private static void open(ServerPlayer p, String kind, BlockPos pos, JsonObject o) {
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open(kind, pos, o.toString()));
    }

    /** Clic sur un dispositif. Accroupi : réglages (propriétaire). Sinon : identification. */
    public static void use(ServerPlayer p, Lockable dev, BlockPos pos) {
        SecurityLock lock = dev.lock();
        long now = p.serverLevel().getGameTime();
        if (p.isShiftKeyDown() && lock.isOwner(p)) { openConfig(p, dev, pos); return; }
        if (lock.burnt) { dev.grant(p); return; }
        if (!lock.configured()) {
            if (lock.isOwner(p)) openConfig(p, dev, pos);
            else dev.deny(p, "Dispositif non configuré.");
            return;
        }
        if (lock.has(SecurityLock.CODE) && now >= lock.bypassUntil) {
            // le code se tape sur le pavé : l'écran renvoie la saisie
            JsonObject o = new JsonObject();
            o.addProperty("title", dev.label());
            o.addProperty("len", lock.code.length());
            o.addProperty("lockedFor", Math.max(0, (lock.lockedUntil - now) / 20));
            o.addProperty("modes", lock.modes);
            o.addProperty("all", lock.requireAll);
            open(p, "keypad", pos, o);
            return;
        }
        attempt(p, dev, null);
    }

    private static void attempt(ServerPlayer p, Lockable dev, String typed) {
        SecurityLock lock = dev.lock();
        long now = p.serverLevel().getGameTime();
        switch (lock.check(now, p, typed, lock.has(SecurityLock.CARD) && dev.cardPresented(p))) {
            case OK -> dev.grant(p);
            case LOCKED_OUT -> { dev.deny(p, "Trop d'essais : bloqué " + Math.max(1, (lock.lockedUntil - now) / 20) + " s."); dev.changed(); }
            case NOT_CONFIGURED -> dev.deny(p, "Dispositif non configuré.");
            case DENIED -> { dev.deny(p, denyText(lock, typed)); dev.changed(); }
        }
    }

    private static String denyText(SecurityLock lock, String typed) {
        List<String> need = new ArrayList<>();
        if (lock.has(SecurityLock.CARD)) need.add("carte");
        if (lock.has(SecurityLock.CODE)) need.add("code");
        if (lock.has(SecurityLock.BIO)) need.add("empreinte");
        return "Accès refusé" + (need.size() > 1 ? " (" + String.join(lock.requireAll ? " + " : " ou ", need) + ")" : "") + ".";
    }

    private static void openConfig(ServerPlayer p, Lockable dev, BlockPos pos) {
        JsonObject o = dev.lock().toJson(true);
        o.addProperty("title", dev.label());
        o.addProperty("multi", dev instanceof SecurityReaderBlockEntity r && r.kind() == SecurityReaderBlock.Kind.MULTI
                || dev instanceof SafeBlockEntity);
        JsonArray near = new JsonArray();
        for (ServerPlayer o2 : p.serverLevel().players())
            if (o2 != p && o2.distanceToSqr(p) < 8 * 8) {
                JsonObject e = new JsonObject();
                e.addProperty("id", o2.getUUID().toString());
                e.addProperty("name", fr.wecraft.rebirth.identity.Identity.shipName(o2));
                near.add(e);
            }
        o.add("near", near);
        open(p, "config", pos, o);
    }

    @javax.annotation.Nullable
    private static Lockable at(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof Lockable l ? l : null;
    }

    /** Action reçue d'un client. */
    public static void handle(SecurityPayloads.Action a, net.minecraft.world.entity.player.Player player) {
        if (!(player instanceof ServerPlayer p)) return;
        if (p.distanceToSqr(a.pos().getCenter()) > 10 * 10) return;
        JsonObject o;
        try { o = JsonParser.parseString(a.json()).getAsJsonObject(); } catch (Exception e) { return; }
        String op = o.has("op") ? o.get("op").getAsString() : "";
        if (op.equals("hack")) { LockHack.finish(p, a.pos(), o.has("ok") && o.get("ok").getAsBoolean()); return; }
        if (op.startsWith("session.")) { o.addProperty("op", op.substring(8)); fr.wecraft.rebirth.screen.ComputerSessions.handle(p, a.pos(), o); return; }
        Lockable dev = at(p.serverLevel(), a.pos());
        if (dev == null) return;
        SecurityLock lock = dev.lock();
        if (op.equals("code")) { attempt(p, dev, o.get("code").getAsString()); return; }
        if (!lock.isOwner(p)) { p.displayClientMessage(Component.literal("Réservé au propriétaire.").withStyle(ChatFormatting.RED), true); return; }
        switch (op) {
            case "setCode" -> {
                String c = o.get("code").getAsString().replaceAll("[^0-9]", "");
                if (c.length() < 4 || c.length() > 8) { p.displayClientMessage(Component.literal("Le code fait 4 à 8 chiffres.").withStyle(ChatFormatting.GOLD), true); return; }
                lock.code = c;
                p.displayClientMessage(Component.literal("Code enregistré (" + c.length() + " chiffres).").withStyle(ChatFormatting.GREEN), true);
            }
            case "modes" -> {
                int m = o.get("modes").getAsInt() & 7;
                if (m == 0) { p.displayClientMessage(Component.literal("Gardez au moins un mode actif.").withStyle(ChatFormatting.GOLD), true); return; }
                lock.modes = m;
            }
            case "all" -> lock.requireAll = o.get("all").getAsBoolean();
            case "bioSelf" -> lock.bio.put(p.getUUID(), fr.wecraft.rebirth.identity.Identity.shipName(p));
            case "bioAdd" -> {
                UUID id = UUID.fromString(o.get("id").getAsString());
                ServerPlayer t = p.server.getPlayerList().getPlayer(id);
                if (t == null || t.distanceToSqr(p) > 8 * 8) { p.displayClientMessage(Component.literal("La personne doit être à côté pour poser la main.").withStyle(ChatFormatting.GOLD), true); return; }
                lock.bio.put(id, fr.wecraft.rebirth.identity.Identity.shipName(t));
                t.displayClientMessage(Component.literal("Empreinte enregistrée sur « " + dev.label() + " ».").withStyle(ChatFormatting.AQUA), true);
            }
            case "bioRemove" -> lock.bio.remove(UUID.fromString(o.get("id").getAsString()));
            case "cardLink" -> {
                List<String> ids = presentedCards(p);
                if (ids.isEmpty()) { p.displayClientMessage(Component.literal("Tenez la carte à ajouter en main.").withStyle(ChatFormatting.GOLD), true); return; }
                if (dev instanceof SecurityReaderBlockEntity r && r.door(p.serverLevel()) != null) {
                    var d = r.door(p.serverLevel());
                    for (String id : ids) if (!d.cardOk(id)) d.toggleCard(id);
                } else lock.cards.addAll(ids);
                p.displayClientMessage(Component.literal("Carte acceptée.").withStyle(ChatFormatting.GREEN), true);
            }
            case "cardsClear" -> lock.cards.clear();
            case "repair" -> { lock.burnt = false; lock.bypassUntil = 0; lock.lockedUntil = 0; }
            default -> { return; }
        }
        dev.changed();
        p.serverLevel().playSound(null, a.pos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4f, 1.4f);
        openConfig(p, dev, a.pos());
    }
}
