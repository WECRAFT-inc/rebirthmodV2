package fr.wecraft.rebirth.security;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Serrure électronique commune aux pavés à code, lecteurs biométriques, lecteurs polyvalents et coffres : modes actifs
 * (carte, code, empreinte), « tous requis » ou « un seul suffit », code, personnes enregistrées, propriétaire,
 * verrouillage après trois codes faux, contournement temporaire après un piratage réussi.
 */
public final class SecurityLock {
    public static final int CARD = 1, CODE = 2, BIO = 4;

    public int modes;
    public boolean requireAll = true;
    public String code = "";
    @javax.annotation.Nullable public UUID owner;
    public String ownerName = "";
    /** Empreintes enregistrées : UUID → nom affiché. */
    public final Map<UUID, String> bio = new LinkedHashMap<>();
    /** Cartes acceptées (coffres ; les lecteurs de porte utilisent les cartes de la porte). */
    public final Set<String> cards = new LinkedHashSet<>();
    public int fails;
    public long lockedUntil;
    /** Piraté : s'ouvre sans contrôle jusqu'à ce tick. */
    public long bypassUntil;
    /** Détruit à la thermite : plus aucun contrôle (à remplacer). */
    public boolean burnt;

    public SecurityLock(int modes) { this.modes = modes; }

    public boolean has(int m) { return (modes & m) != 0; }

    public boolean configured() {
        return (!has(CODE) || !code.isEmpty()) && (!has(BIO) || !bio.isEmpty() || owner != null);
    }

    public boolean isOwner(ServerPlayer p) {
        return owner == null || owner.equals(p.getUUID()) || p.hasPermissions(2) || p.isCreative();
    }

    public void claim(ServerPlayer p) {
        if (owner != null) return;
        owner = p.getUUID();
        ownerName = fr.wecraft.rebirth.identity.Identity.shipName(p);
        bio.put(owner, ownerName);
    }

    /** Empreinte acceptée : la personne enregistrée elle-même, ou quelqu'un qui porte sur lui la tête de celle-ci. */
    public boolean fingerprint(net.minecraft.world.entity.player.Player p) {
        if (bio.containsKey(p.getUUID())) return true;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var st = p.getInventory().getItem(i);
            var prof = st.is(net.minecraft.world.item.Items.PLAYER_HEAD) ? st.get(net.minecraft.core.component.DataComponents.PROFILE) : null;
            if (prof != null && prof.id().isPresent() && bio.containsKey(prof.id().get())) return true;
        }
        return false;
    }

    /** Résultat d'un contrôle. */
    public enum Result { OK, DENIED, LOCKED_OUT, NOT_CONFIGURED }

    /**
     * Contrôle d'un passage : {@code typed} = code saisi (null si non saisi), {@code cardOk} = une carte acceptée
     * présentée, {@code who} = la personne (empreinte).
     */
    public Result check(long now, ServerPlayer who, @javax.annotation.Nullable String typed, boolean cardOk) {
        if (burnt || now < bypassUntil) return Result.OK;
        if (now < lockedUntil) return Result.LOCKED_OUT;
        if (modes == 0) return Result.OK;
        if (!configured()) return Result.NOT_CONFIGURED;
        int okCount = 0, n = 0;
        boolean codeTried = false;
        if (has(CARD)) { n++; if (cardOk) okCount++; }
        if (has(CODE)) { n++; codeTried = typed != null; if (typed != null && typed.equals(code)) okCount++; }
        if (has(BIO)) { n++; if (fingerprint(who)) okCount++; }
        boolean pass = requireAll ? okCount == n : okCount > 0;
        if (pass) { fails = 0; return Result.OK; }
        if (codeTried && ++fails >= 3) { fails = 0; lockedUntil = now + 20 * 30; return Result.LOCKED_OUT; }
        return Result.DENIED;
    }

    /** Réglages partagés par tous les lecteurs d'une même porte (le mode de lecture reste celui de chaque appareil). */
    public void copyConfig(SecurityLock o) {
        code = o.code;
        requireAll = o.requireAll;
        owner = o.owner;
        ownerName = o.ownerName;
        bio.clear();
        bio.putAll(o.bio);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("modes", modes);
        t.putBoolean("all", requireAll);
        t.putString("code", code);
        if (owner != null) { t.putUUID("owner", owner); t.putString("ownerName", ownerName); }
        CompoundTag b = new CompoundTag();
        bio.forEach((k, v) -> b.putString(k.toString(), v));
        t.put("bio", b);
        ListTag c = new ListTag();
        for (String s : cards) c.add(StringTag.valueOf(s));
        t.put("cards", c);
        t.putInt("fails", fails);
        t.putLong("lockedUntil", lockedUntil);
        t.putLong("bypassUntil", bypassUntil);
        t.putBoolean("burnt", burnt);
        return t;
    }

    public void load(CompoundTag t) {
        if (t.contains("modes")) modes = t.getInt("modes");
        requireAll = !t.contains("all") || t.getBoolean("all");
        code = t.getString("code");
        owner = t.hasUUID("owner") ? t.getUUID("owner") : null;
        ownerName = t.getString("ownerName");
        bio.clear();
        CompoundTag b = t.getCompound("bio");
        for (String k : b.getAllKeys()) try { bio.put(UUID.fromString(k), b.getString(k)); } catch (IllegalArgumentException ignored) {}
        cards.clear();
        for (Tag x : t.getList("cards", Tag.TAG_STRING)) cards.add(x.getAsString());
        fails = t.getInt("fails");
        lockedUntil = t.getLong("lockedUntil");
        bypassUntil = t.getLong("bypassUntil");
        burnt = t.getBoolean("burnt");
    }

    /** État visible par le propriétaire dans l'écran de réglage (jamais le code lui-même). */
    public JsonObject toJson(boolean ownerView) {
        JsonObject o = new JsonObject();
        o.addProperty("modes", modes);
        o.addProperty("all", requireAll);
        o.addProperty("hasCode", !code.isEmpty());
        o.addProperty("codeLen", code.length());
        o.addProperty("owner", ownerName);
        o.addProperty("burnt", burnt);
        if (ownerView) {
            JsonArray a = new JsonArray();
            bio.forEach((k, v) -> { JsonObject e = new JsonObject(); e.addProperty("id", k.toString()); e.addProperty("name", v); a.add(e); });
            o.add("bio", a);
            o.addProperty("cards", cards.size());
        }
        return o;
    }
}
