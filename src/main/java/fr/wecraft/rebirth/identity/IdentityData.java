package fr.wecraft.rebirth.identity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Données d'identité du monde : noms à bord, puces valides, puces portées, ce que chacun sait des autres
 * (présentations) et demandes d'aide.
 */
public final class IdentityData extends SavedData {
    private static final String DATA_NAME = "rebirth_identity";

    /** Nom à bord connu de chaque joueur (même hors ligne). */
    final Map<UUID, String> names = new HashMap<>();
    /** Seul numéro de puce valide par identité : réémettre une puce invalide l'ancienne. */
    final Map<UUID, Integer> validSerial = new HashMap<>();
    /** Puce portée par chaque joueur (numéro de série). */
    final Map<UUID, Integer> worn = new HashMap<>();
    /** Ce que sait chaque observateur : clé "id:<identité>" (puce présentée) ou "face:<joueur>" (vraie identité révélée) → nom. */
    final Map<UUID, Map<String, String>> known = new HashMap<>();
    /** Membres du staff qui voient les vrais noms au-dessus des têtes. */
    final Set<UUID> seeAll = new HashSet<>();
    /** Réinitialisations demandées pendant que le joueur était hors ligne. */
    final Set<UUID> pendingReset = new HashSet<>();
    final List<Ticket> tickets = new ArrayList<>();
    int nextSerial = 1, nextTicket = 1;

    public static final class Ticket {
        public int id;
        public UUID from;
        public String mc = "", rp = "", type = "", msg = "", status = "open", claimedBy = "", dim = "";
        public boolean anon;
        public long created;
        public double x, y, z;
    }

    public static IdentityData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(IdentityData::new, IdentityData::load, null), DATA_NAME);
    }

    public Ticket ticket(int id) { for (Ticket t : tickets) if (t.id == id) return t; return null; }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        CompoundTag n = new CompoundTag();
        names.forEach((k, v) -> n.putString(k.toString(), v));
        tag.put("names", n);
        CompoundTag v = new CompoundTag();
        validSerial.forEach((k, s) -> v.putInt(k.toString(), s));
        tag.put("valid", v);
        CompoundTag w = new CompoundTag();
        worn.forEach((k, s) -> w.putInt(k.toString(), s));
        tag.put("worn", w);
        CompoundTag kn = new CompoundTag();
        known.forEach((viewer, m) -> { CompoundTag t = new CompoundTag(); m.forEach(t::putString); kn.put(viewer.toString(), t); });
        tag.put("known", kn);
        ListTag sa = new ListTag();
        for (UUID u : seeAll) { CompoundTag t = new CompoundTag(); t.putUUID("u", u); sa.add(t); }
        tag.put("seeAll", sa);
        ListTag pr = new ListTag();
        for (UUID u : pendingReset) { CompoundTag t = new CompoundTag(); t.putUUID("u", u); pr.add(t); }
        tag.put("pendingReset", pr);
        ListTag tl = new ListTag();
        for (Ticket t : tickets) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", t.id); c.putUUID("from", t.from);
            c.putString("mc", t.mc); c.putString("rp", t.rp); c.putString("type", t.type); c.putString("msg", t.msg);
            c.putString("status", t.status); c.putString("claimedBy", t.claimedBy); c.putString("dim", t.dim);
            c.putBoolean("anon", t.anon); c.putLong("created", t.created);
            c.putDouble("x", t.x); c.putDouble("y", t.y); c.putDouble("z", t.z);
            tl.add(c);
        }
        tag.put("tickets", tl);
        tag.putInt("nextSerial", nextSerial);
        tag.putInt("nextTicket", nextTicket);
        return tag;
    }

    private static IdentityData load(CompoundTag tag, HolderLookup.Provider reg) {
        IdentityData d = new IdentityData();
        CompoundTag n = tag.getCompound("names");
        for (String k : n.getAllKeys()) d.names.put(UUID.fromString(k), n.getString(k));
        CompoundTag v = tag.getCompound("valid");
        for (String k : v.getAllKeys()) d.validSerial.put(UUID.fromString(k), v.getInt(k));
        CompoundTag w = tag.getCompound("worn");
        for (String k : w.getAllKeys()) d.worn.put(UUID.fromString(k), w.getInt(k));
        CompoundTag kn = tag.getCompound("known");
        for (String k : kn.getAllKeys()) {
            CompoundTag t = kn.getCompound(k);
            Map<String, String> m = new HashMap<>();
            for (String key : t.getAllKeys()) m.put(key, t.getString(key));
            d.known.put(UUID.fromString(k), m);
        }
        ListTag sa = tag.getList("seeAll", Tag.TAG_COMPOUND);
        for (int i = 0; i < sa.size(); i++) d.seeAll.add(sa.getCompound(i).getUUID("u"));
        ListTag pr = tag.getList("pendingReset", Tag.TAG_COMPOUND);
        for (int i = 0; i < pr.size(); i++) d.pendingReset.add(pr.getCompound(i).getUUID("u"));
        ListTag tl = tag.getList("tickets", Tag.TAG_COMPOUND);
        for (int i = 0; i < tl.size(); i++) {
            CompoundTag c = tl.getCompound(i);
            Ticket t = new Ticket();
            t.id = c.getInt("id"); t.from = c.getUUID("from");
            t.mc = c.getString("mc"); t.rp = c.getString("rp"); t.type = c.getString("type"); t.msg = c.getString("msg");
            t.status = c.getString("status"); t.claimedBy = c.getString("claimedBy"); t.dim = c.getString("dim");
            t.anon = c.getBoolean("anon"); t.created = c.getLong("created");
            t.x = c.getDouble("x"); t.y = c.getDouble("y"); t.z = c.getDouble("z");
            d.tickets.add(t);
        }
        d.nextSerial = Math.max(1, tag.getInt("nextSerial"));
        d.nextTicket = Math.max(1, tag.getInt("nextTicket"));
        return d;
    }
}
