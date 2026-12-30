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

    /** Saisie en cours sur un pavé, par joueur et par pavé. */
    private static final java.util.Map<String, String> TYPED = new java.util.HashMap<>();
    private static final java.util.Map<String, Long> TYPED_AT = new java.util.HashMap<>();
    /** Touches du pavé (repère de la face, vue de devant) : rangée de haut en bas, colonne de gauche à droite. */
    private static final String[][] KEYS = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"C", "0", "OK"}};

    /**
     * Clic direct sur les touches du pavé posé au mur (comme dans NTM Doors). Renvoie false si le clic doit suivre le
     * chemin habituel (réglages, dispositif non configuré, verrou contourné…).
     */
    public static boolean pressKey(ServerPlayer p, SecurityReaderBlockEntity dev, BlockPos pos, net.minecraft.world.phys.Vec3 hit, net.minecraft.core.Direction facing) {
        SecurityLock lock = dev.lock();
        long now = p.serverLevel().getGameTime();
        if (facing.getAxis().isVertical() || p.isShiftKeyDown() || lock.burnt || !lock.configured() || !lock.has(SecurityLock.CODE) || now < lock.bypassUntil) return false;
        // coordonnées sur la face, vue de devant : h vers la droite, v vers le haut (en blocs)
        net.minecraft.core.Direction right = facing.getOpposite().getClockWise();
        double lx = hit.x - pos.getX() - 0.5, lz = hit.z - pos.getZ() - 0.5;
        double h = lx * right.getStepX() + lz * right.getStepZ();
        double v = hit.y - pos.getY();
        // modèle NTM réduit à 0,62 : touches de 0,097 bloc, colonnes à -0,145 / 0 / +0,145, rangées
        double[] rows = {0.17 + 0.62 * 0.629, 0.17 + 0.62 * 0.453, 0.17 + 0.62 * 0.277, 0.17 + 0.62 * 0.101};
        double[] cols = {-0.145, 0, 0.145};
        String key = null;
        for (int r = 0; r < 4; r++) for (int c = 0; c < 3; c++)
            if (Math.abs(v - rows[r]) <= 0.05 && Math.abs(h - cols[c]) <= 0.065) key = KEYS[r][c];
        String id = p.getUUID() + "@" + pos.asLong();
        if (TYPED_AT.getOrDefault(id, 0L) < now - 200) TYPED.remove(id);
        String cur = TYPED.getOrDefault(id, "");
        if (now < lock.lockedUntil) {
            dev.deny(p, "Bloqué encore " + Math.max(1, (lock.lockedUntil - now) / 20) + " s.");
            return true;
        }
        if (key == null) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Tapez le code sur les touches du pavé, puis OK.").withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return true;
        }
        var sl = p.serverLevel();
        switch (key) {
            case "C" -> { cur = ""; sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 0.8f); }
            case "OK" -> {
                TYPED.remove(id);
                sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.4f);
                attempt(p, dev, cur);
                return true;
            }
            default -> {
                if (cur.length() < 8) cur += key;
                sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.45f, 1.2f + 0.08f * (key.charAt(0) - '0'));
            }
        }
        TYPED.put(id, cur); TYPED_AT.put(id, now);
        int len = Math.max(lock.code.length(), cur.length());
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("Code : " + "●".repeat(cur.length()) + "○".repeat(Math.max(0, len - cur.length())) + "   (C : effacer, OK : valider)")
                .withStyle(net.minecraft.ChatFormatting.AQUA), true);
        return true;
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
        if (op.startsWith("sys.")) { fr.wecraft.rebirth.power.SystemsBoard.handle(p, a.pos(), o); return; }
        if (op.startsWith("col.")) { fr.wecraft.rebirth.monde.Colonie.action(p, a.pos(), o); return; }
        if (op.startsWith("sign.")) { fr.wecraft.rebirth.sign.SignService.handle(p, a.pos(), o); return; }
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
        if (dev instanceof SecurityReaderBlockEntity r) r.propagate(p.serverLevel());
        p.serverLevel().playSound(null, a.pos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4f, 1.4f);
        openConfig(p, dev, a.pos());
    }
}
