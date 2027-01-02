package fr.wecraft.rebirth.monde;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.deco.Grands;
import fr.wecraft.rebirth.giant.Accessoires;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.nav.NavCatalog;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.ShipPlace;
import fr.wecraft.rebirth.salle.Chantiers;
import fr.wecraft.rebirth.salle.Salle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Ce que la console montre d'une base et ce qu'elle peut lui demander (messages « bases » et ordres « base.* », voir PROTOCOL.md).
 * Le Cœur de colonie en est l'ordinateur : une base sans personne sur place garde son dernier état connu.
 */
public final class Bases {
    private Bases() {}
    private static final Map<String, JsonObject> CONNUES = new HashMap<>();
    /** Ce que contiennent les coffres d'une base, recompté toutes les dix secondes. */
    private static final Map<BlockPos, JsonObject> RESERVES = new HashMap<>(); private static final Map<BlockPos, Long> COMPTE = new HashMap<>();
    private static final Map<String, String> MATIERES = new LinkedHashMap<>();
    static { MATIERES.put("minecraft:iron_ingot", "Fer"); MATIERES.put("minecraft:quartz", "Quartz"); MATIERES.put("minecraft:glass", "Verre"); MATIERES.put("minecraft:glowstone_dust", "Poudre lumineuse"); MATIERES.put("minecraft:copper_ingot", "Cuivre"); MATIERES.put("minecraft:redstone", "Redstone"); }

    public static void oublier() { CONNUES.clear(); RESERVES.clear(); COMPTE.clear(); }

    @Nullable private static Colonie coeur(MinecraftServer s, String monde) {
        for (GiantCoreBlockEntity g : GiantCoreBlockEntity.CHARGEES) if (g instanceof Colonie c && !c.isRemoved() && c.getLevel() instanceof ServerLevel l && l.getServer() == s && Mondes.de(l) != null && Mondes.de(l).id.equals(monde)) return c;
        return null;
    }
    /** Le cœur de cette base, son terrain chargé s'il le faut. */
    @Nullable private static Colonie reveiller(MinecraftServer s, String monde) {
        Colonie c = coeur(s, monde); if (c != null) return c;
        CompoundTag t = Navigation.colonies().get(monde); if (t == null || !t.contains("pos")) return null;
        ServerLevel l = s.getLevel(ResourceKey.create(Registries.DIMENSION, fr.wecraft.rebirth.RebirthMod.id(monde))); if (l == null) return null;
        BlockPos p = BlockPos.of(t.getLong("pos")); l.getChunkAt(p); return l.getBlockEntity(p) instanceof Colonie q ? q : null;
    }

    /** Toutes les bases, pour la télémétrie. */
    public static JsonArray telemetry(MinecraftServer s) {
        JsonArray a = new JsonArray(); CONNUES.keySet().retainAll(Navigation.colonies().keySet());
        for (var e : Navigation.colonies().entrySet()) {
            Colonie c = coeur(s, e.getKey()); JsonObject o;
            if (c != null && c.running()) { o = etat(s, c); CONNUES.put(e.getKey(), o); }
            else {
                o = CONNUES.get(e.getKey()); o = o == null ? new JsonObject() : o.deepCopy(); CompoundTag t = e.getValue(); Mondes.Monde m = Mondes.MONDES.get(e.getKey());
                o.addProperty("id", e.getKey()); o.addProperty("nom", t.getString("nom")); o.addProperty("monde", m == null ? e.getKey() : m.planete); o.addProperty("jour", t.getLong("jour")); o.addProperty("ouverte", t.getBoolean("ouverte")); o.addProperty("veille", true); o.add("gens", new JsonArray());
            }
            a.add(o);
        }
        return a;
    }

    private static JsonObject etat(MinecraftServer s, Colonie c) {
        ServerLevel l = (ServerLevel) c.getLevel(); Mondes.Monde m = Mondes.de(l); BlockPos p = c.getBlockPos(); JsonObject o = c.resume();
        o.addProperty("id", m.id); o.addProperty("monde", m.planete); o.addProperty("titre", m.titre); o.addProperty("danger", m.danger); o.addProperty("conseil", m.conseil); o.addProperty("note", m.note);
        o.addProperty("x", p.getX()); o.addProperty("y", p.getY()); o.addProperty("z", p.getZ());
        long t = l.getDayTime() % 24000; o.addProperty("heure", (int) ((t / 1000 + 6) % 24)); o.addProperty("nuit", m.nuit || t > 12800 && t < 23200); o.addProperty("pluie", l.isRaining());
        NavCatalog.Env env = env(m.id); if (env != null) { JsonObject q = new JsonObject(); q.addProperty("t", Math.round(env.t)); q.addProperty("g", Math.round(env.g * 100) / 100.0); double kpa = 0; for (Double v : env.atm.values()) kpa += v == null ? 0 : v; q.addProperty("p", Math.round(kpa * 10) / 10.0); o.add("dehors", q); }
        JsonArray gens = new JsonArray(); int R = c.rayon(); for (ServerPlayer j : l.players()) if (!j.isSpectator() && j.blockPosition().distSqr(p) <= R * R) gens.add(j.getUUID().toString()); o.add("gens", gens);
        JsonArray mod = new JsonArray();
        for (Chantiers.Pose q : Chantiers.de(l).poses()) { JsonObject j = new JsonObject(); j.addProperty("k", cle(q)); j.addProperty("id", q.salle.id); j.addProperty("nom", q.salle.nom); j.addProperty("pct", q.pourcent()); j.addProperty("qui", q.qui); BlockPos v = BlockPos.containing(q.salle.boite(q.lieu).getCenter()); j.addProperty("x", v.getX()); j.addProperty("z", v.getZ()); boolean ns = q.lieu.dir().getAxis() == net.minecraft.core.Direction.Axis.Z; j.addProperty("w", ns ? q.salle.largeur : q.salle.profondeur); j.addProperty("d", ns ? q.salle.profondeur : q.salle.largeur); mod.add(j); }
        o.add("modules", mod);
        JsonArray mac = new JsonArray(); PowerGrid g = PowerGrid.get(s); Damage d = Damage.get(s);
        for (GiantCoreBlockEntity k : GiantCoreBlockEntity.CHARGEES) {
            if (k.getLevel() != l || k.isRemoved() || k instanceof Colonie || k instanceof Grands.Decor || k instanceof Accessoires.Accessoire) continue; BlockPos q = k.getBlockPos(); JsonObject j = new JsonObject();
            j.addProperty("id", PowerGrid.key(l, q)); j.addProperty("name", k.powerLabel()); j.addProperty("room", ShipPlace.of(l, q).room()); j.addProperty("st", d.broken(l, q) ? "panne" : !g.isOn(l, q) ? "eteinte" : k.running() ? "marche" : "arret"); mac.add(j);
        }
        o.add("machines", mac); o.add("reserves", reserves(l, c)); return o;
    }
    /** Module préfabriqué où se trouve ce point d'une planète, ou null : c'est le nom de la pièce sur le plan de la base. */
    @Nullable public static String piece(ServerLevel l, BlockPos p) { if (Mondes.de(l) == null) return null; Chantiers.Pose q = Chantiers.de(l).a(p); if (q == null) return null; String n = q.salle.nom; int i = n.indexOf(" : "); n = i < 0 ? n : n.substring(i + 3); return Character.toUpperCase(n.charAt(0)) + n.substring(1); }
    static String cle(Chantiers.Pose q) { return Long.toString(q.lieu.o().asLong(), 36); }
    @Nullable private static NavCatalog.Env env(String id) { for (var y : Navigation.catalog().systems) for (var q : y.planets) if (q.id.equals(id)) return q.env; return null; }

    private static JsonObject reserves(ServerLevel l, Colonie c) {
        BlockPos p = c.getBlockPos().immutable(); long now = l.getGameTime(); if (RESERVES.containsKey(p) && now - COMPTE.getOrDefault(p, 0L) < 200 && now >= COMPTE.getOrDefault(p, 0L)) return RESERVES.get(p);
        Map<String, Integer> n = new LinkedHashMap<>(); for (String k : MATIERES.values()) n.put(k, 0); int repas = 0, coffres = 0, R = c.rayon();
        for (int cx = p.getX() - R >> 4; cx <= p.getX() + R >> 4; cx++) for (int cz = p.getZ() - R >> 4; cz <= p.getZ() + R >> 4; cz++) {
            if (!l.hasChunk(cx, cz)) continue;
            for (BlockEntity b : l.getChunk(cx, cz).getBlockEntities().values()) if (b instanceof Container k && !b.isRemoved()) {
                coffres++;
                for (int i = 0; i < k.getContainerSize(); i++) { ItemStack st = k.getItem(i); if (st.isEmpty()) continue; if (st.has(DataComponents.FOOD)) repas += st.getCount(); String q = MATIERES.get(BuiltInRegistries.ITEM.getKey(st.getItem()).toString()); if (q != null) n.merge(q, st.getCount(), Integer::sum); }
            }
        }
        JsonObject o = new JsonObject(); o.addProperty("coffres", coffres); o.addProperty("Repas", repas); n.forEach(o::addProperty); RESERVES.put(p, o); COMPTE.put(p, now); return o;
    }

    /** Ordres « base.* » de la console. Renvoie une erreur, ou null. */
    @Nullable public static String commande(MinecraftServer s, JsonObject o) {
        String id = o.has("base") ? o.get("base").getAsString() : ""; Colonie c = reveiller(s, id); if (c == null) return "Base injoignable : son Cœur est introuvable.";
        ServerLevel l = (ServerLevel) c.getLevel(); String par = o.has("by") ? o.get("by").getAsString() : "la console";
        switch (o.get("type").getAsString()) {
            case "base.set" -> {
                if (o.has("nom")) c.nommer(o.get("nom").getAsString());
                if (o.has("ouverte") && o.get("ouverte").getAsBoolean() != c.ouverte()) return c.declarer(l, par);
                if (o.has("alerte")) { int n = Math.max(0, Math.min(2, o.get("alerte").getAsInt())); c.alerter(l, n, par); }
                return null;
            }
            case "base.annonce" -> { annoncer(l, c, o.get("text").getAsString(), par, ChatFormatting.WHITE); return null; }
            case "base.demonter" -> {
                String k = o.has("module") ? o.get("module").getAsString() : ""; Chantiers h = Chantiers.de(l); Chantiers.Pose q = null; for (Chantiers.Pose x : h.poses()) if (cle(x).equals(k)) q = x;
                if (q == null) return "Module introuvable."; if (q.salle.id.equals(CoeurItem.SALLE)) return "La pièce centrale ne se démonte pas d'ici."; if (!q.fini()) return "Ce module est encore en montage.";
                for (ServerPlayer j : l.players()) if (!j.isSpectator() && q.salle.boite(q.lieu).contains(j.position())) return "Quelqu'un s'y trouve encore.";
                Salle m = q.salle; for (BlockPos b : BlockPos.betweenClosed(q.lieu.at(-m.largeur / 2, m.bas, 0), q.lieu.at(m.largeur / 2, m.haut, m.profondeur - 1))) if (l.getBlockEntity(b) instanceof Container z && !z.isEmpty()) return "Il reste des objets rangés dans ce module : videz-le d'abord.";
                h.demonter(l, q); annoncer(l, c, m.nom + " a été démontée sur ordre de " + par + ".", "Base", ChatFormatting.GRAY); return null;
            }
            default -> { return "Ordre inconnu."; }
        }
    }
    static void annoncer(ServerLevel l, Colonie c, String texte, String de, ChatFormatting f) {
        int R = c.rayon() + 40;
        for (ServerPlayer p : l.players()) if (p.blockPosition().distSqr(c.getBlockPos()) <= R * R) { p.sendSystemMessage(Component.literal("[" + c.nom() + "] ").withStyle(ChatFormatting.AQUA).append(Component.literal(de + " : " + texte).withStyle(f))); p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.7f, 1.2f); }
    }
    static void titre(ServerLevel l, Colonie c, String t, String s, int couleur) {
        int R = c.rayon() + 40;
        for (ServerPlayer p : l.players()) if (p.blockPosition().distSqr(c.getBlockPos()) <= R * R) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 70, 20)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(s).withStyle(st -> st.withFont(fr.wecraft.rebirth.RebirthMod.id("ui"))))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(t).withStyle(st -> st.withColor(couleur).withFont(fr.wecraft.rebirth.RebirthMod.id("ui")))));
        }
    }
}
