package fr.wecraft.rebirth.nav;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fiches des planètes du système en cours, consultables en jeu : table holographique (accroupi + clic droit), poste
 * d'astrogation (bouton « Fiche ») ou {@code /planetes}. Seules les lignes visibles par l'équipage sont envoyées.
 */
public final class PlanetSheets {
    private PlanetSheets() {}

    /** Client → serveur : demande des fiches, ouvertes sur cet astre. */
    public record Ask(String focus) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(RebirthMod.id("planet_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(80), Ask::focus, Ask::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Serveur → client : fiches du système (JSON) et astre à montrer. */
    public record Open(String json, String focus) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(RebirthMod.id("planet_sheets"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(200_000), Open::json, ByteBufCodecs.stringUtf8(80), Open::focus, Open::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void open(ServerPlayer p, String focus) {
        NavCatalog.StarSystem s = Navigation.currentSystem();
        if (s == null || s.planets.isEmpty()) { p.displayClientMessage(net.minecraft.network.chat.Component.literal("Aucune planète connue dans ce système."), true); return; }
        PacketDistributor.sendToPlayer(p, new Open(json(s).toString(), focus));
    }

    public static JsonObject json(NavCatalog.StarSystem s) {
        JsonObject o = new JsonObject();
        o.addProperty("name", s.name); o.addProperty("star", s.star == null ? "" : s.star); o.addProperty("desc", s.description == null ? "" : s.description);
        JsonArray a = new JsonArray();
        for (NavCatalog.Planet p : s.planets) {
            JsonObject j = new JsonObject();
            j.addProperty("id", p.id); j.addProperty("name", p.name); j.addProperty("style", p.style); j.addProperty("ring", p.ring); j.addProperty("rethium", p.rethium);
            j.addProperty("atmo", p.atmosphere == null ? "#aaccff" : p.atmosphere);
            if (p.orbit != null) j.addProperty("orbit", p.orbit.periodHours);
            NavCatalog.Env e = PlanetEnv.of(p);
            boolean su = p.fiche == null || Navigation.analyse(p.id); j.addProperty("su", su); if (su && Navigation.analyses().containsKey(p.id)) j.addProperty("par", Navigation.analyses().get(p.id)); if (su && p.fiche != null) j.addProperty("note", p.fiche.note);
            if (e != null) {
                j.addProperty("g", e.g); j.addProperty("t", e.t);
                JsonObject m = new JsonObject(); e.atm.forEach((k, v) -> { if (v != null && v > 0) m.addProperty(k, v); }); j.add("atm", m);
            }
            JsonArray info = new JsonArray();
            for (NavCatalog.Info i : p.info) if (i.show && (su || !i.sol) && i.k != null && i.v != null) { JsonArray l = new JsonArray(); l.add(i.k); l.add(i.v); info.add(l); }
            j.add("info", info); a.add(j);
        }
        o.add("planets", a);
        return o;
    }

    public static void register(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d) {
        d.register(Commands.literal("planetes").executes(c -> { open(c.getSource().getPlayerOrException(), ""); return 1; }));
    }
}
