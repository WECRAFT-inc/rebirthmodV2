package fr.wecraft.rebirth.monde;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.identity.Identity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Le carnet d'exploration de l'équipage : ce qui a été photographié, par qui, avec la photo. Une espèce se découvre avec l'appareil de la
 * puce ; le serveur vérifie qu'elle était bien là. Une seconde photo, par n'importe qui, complète la fiche.
 */
public final class Bestiaire extends SavedData {
    /** especes → {by, n, t, p (photo), c (observations)} ; mondes → {by, t}. */
    public JsonObject root = new JsonObject();

    public static Bestiaire get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Bestiaire::new, Bestiaire::load, null), "rebirth_bestiaire"); }
    private static Bestiaire load(CompoundTag t, HolderLookup.Provider r) { Bestiaire b = new Bestiaire(); try { b.root = JsonParser.parseString(t.getString("json")).getAsJsonObject(); } catch (Exception e) { b.root = new JsonObject(); } return b; }
    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { t.putString("json", root.toString()); return t; }
    private JsonObject part(String k) { if (!root.has(k)) root.add(k, new JsonObject()); return root.getAsJsonObject(k); }

    /** Ce que la puce affiche : le carnet, et les mondes dont le terrain a été analysé (« an » : qui). */
    public static JsonObject pour(MinecraftServer s) { JsonObject o = get(s).root.deepCopy(), a = new JsonObject(); fr.wecraft.rebirth.nav.Navigation.analyses().forEach(a::addProperty); o.add("an", a); return o; }

    /** Premier pas sur un monde : son nom entre au carnet. */
    void monde(ServerPlayer p, String id) {
        JsonObject m = part("mondes"); if (m.has(id) || p.isSpectator()) return;
        JsonObject o = new JsonObject(); o.addProperty("by", Identity.shipName(p)); o.addProperty("t", System.currentTimeMillis()); m.add(id, o); setDirty();
    }

    /** Vrai si le joueur a pu voir ce qu'il dit avoir photographié. */
    public static boolean verifier(ServerPlayer p, String id, int entite, BlockPos b) {
        Vec3 o = p.getEyePosition(), v = p.getLookAngle();
        if (Mondes.ESPECES.containsKey(id)) return p.level().getEntity(entite) instanceof Bete q && q.espece().id.equals(id) && q.distanceToSqr(p) < 96 * 96 && q.getBoundingBox().getCenter().subtract(o).normalize().dot(v) > 0.3;
        return Mondes.FLORE.containsKey(id) && b != null && b.distToCenterSqr(o) < 60 * 60 && p.level().getBlockState(b).is(Mondes.bloc(id));
    }

    /** Enregistre une observation ; renvoie le message pour le photographe. */
    public String photo(ServerPlayer p, String id, String photo) {
        JsonObject e = part("especes"), o = e.getAsJsonObject(id); String nom = nom(id), qui = Identity.shipName(p);
        if (o == null) {
            o = new JsonObject(); o.addProperty("by", qui); o.addProperty("t", System.currentTimeMillis()); o.addProperty("p", photo); o.addProperty("c", 1); e.add(id, o); setDirty();
            int prime = Mondes.ESPECES.containsKey(id) ? RebirthConfig.DISCOVERY_REWARD.get() : RebirthConfig.DISCOVERY_REWARD.get() / 5;
            var who = Identity.shipIdentity(p);
            boolean paye = prime > 0 && who != null && fr.wecraft.rebirth.eco.Eco.add(p.server, who.toString(), prime, "Découverte : " + nom);
            for (ServerPlayer q : p.server.getPlayerList().getPlayers()) { q.sendSystemMessage(Component.literal("Carnet d'exploration, nouvelle espèce : ").withStyle(ChatFormatting.GRAY).append(Component.literal(nom).withStyle(ChatFormatting.AQUA)).append(Component.literal(", par " + qui + ".").withStyle(ChatFormatting.GRAY))); }
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 1.2f);
            return nom + " : première observation" + (paye ? ", prime de " + fr.wecraft.rebirth.eco.Eco.fmt(prime) : "") + ".";
        }
        int c = o.get("c").getAsInt() + 1; o.addProperty("c", c);
        if (qui.equals(o.get("by").getAsString())) o.addProperty("p", photo);   // le découvreur peut améliorer sa photo
        setDirty();
        return c == 2 && Mondes.ESPECES.containsKey(id) && fr.wecraft.rebirth.nav.Navigation.analyse(Mondes.ESPECES.get(id).monde) ? nom + " : la fiche est complète." : nom + " : observation " + c + ".";
    }
    public static String nom(String id) { var e = Mondes.ESPECES.get(id); if (e != null) return e.nom; var m = Mondes.FLORE.get(id); if (m != null) for (Mondes.Bloc b : m.blocs) if (b.id.equals(id)) return b.nom; return id; }
}
