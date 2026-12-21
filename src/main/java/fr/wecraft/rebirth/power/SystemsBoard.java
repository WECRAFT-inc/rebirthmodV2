package fr.wecraft.rebirth.power;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.giant.Machines;
import fr.wecraft.rebirth.security.SecurityPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tableau des systèmes : tout l'état du vaisseau sur un écran (réacteur, batteries, systèmes et leurs priorités,
 * plombs de pont, réserves d'air et d'eau), avec les commandes du quotidien. Ouvert depuis le poste « Machines » de la
 * passerelle ou un tableau de pont.
 */
public final class SystemsBoard {
    private SystemsBoard() {}

    public static JsonObject json(MinecraftServer srv) {
        PowerGrid g = PowerGrid.get(srv);
        ShipStores st = ShipStores.get(srv);
        JsonObject o = new JsonObject();
        o.addProperty("prod", g.production());
        o.addProperty("demand", g.demandW());
        o.addProperty("mode", g.mode());
        o.addProperty("reactor", Machines.Fusion.current());
        o.addProperty("reactors", Machines.Fusion.LOADED.size());
        o.addProperty("battJ", g.batteryStored());
        o.addProperty("battCapJ", g.batteryCapacity());
        o.addProperty("battW", g.batteryW());
        JsonArray sys = new JsonArray();
        for (PowerGrid.Sys x : PowerGrid.Sys.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", x.name()); j.addProperty("label", x.label); j.addProperty("w", g.sysDemand(x));
            j.addProperty("off", g.sysManualOff(x)); j.addProperty("shed", g.sysShed(x));
            sys.add(j);
        }
        o.add("systems", sys);
        JsonArray decks = new JsonArray();
        for (PowerGrid.Breaker b : g.deckBreakers()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", b.id); j.addProperty("name", g.breakerLabel(b)); j.addProperty("load", b.load);
            j.addProperty("closed", b.closed()); j.addProperty("tripped", b.tripped); j.addProperty("open", b.manualOpen);
            j.addProperty("reason", b.reason); j.addProperty("health", b.health);
            decks.add(j);
        }
        o.add("decks", decks);
        JsonObject air = new JsonObject();
        for (Substance s : new Substance[]{Substance.O2, Substance.N2, Substance.H2, Substance.CO2}) {
            JsonObject j = new JsonObject();
            j.addProperty("mol", st.amount(s)); j.addProperty("cap", st.cap(s));
            air.add(s.name(), j);
        }
        air.addProperty("water", st.water(srv));
        air.addProperty("waterCap", st.waterCapacity(srv));
        air.addProperty("rooms", st.roomsServed);
        air.addProperty("starved", st.roomsStarved);
        air.addProperty("supplied", st.lastSupplied);
        o.add("air", air);
        return o;
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("systems", pos, json(p.server).toString()));
    }

    public static void handle(ServerPlayer p, BlockPos pos, JsonObject o) {
        String op = o.has("op") ? o.get("op").getAsString() : "";
        MinecraftServer srv = p.server;
        PowerGrid g = PowerGrid.get(srv);
        String err = null;
        switch (op) {
            case "sys.open" -> {}
            case "sys.reactor" -> {
                double t = Math.max(0, Math.min(1.2, o.get("v").getAsDouble()));
                Machines.Fusion.setAll(t);
                if (t > 1.0) p.displayClientMessage(Component.literal("Surrégime : plus de chaleur, risque de perte de confinement.").withStyle(ChatFormatting.GOLD), true);
            }
            case "sys.system" -> {
                PowerGrid.Sys x = PowerGrid.Sys.of(o.get("id").getAsString());
                if (x != null) g.setSys(x, o.get("on").getAsBoolean());
            }
            case "sys.deck" -> {
                String id = o.get("id").getAsString();
                if (o.get("action").getAsString().equals("reset")) { err = g.reset(srv, id, false); if (err == null) g.setOpen(srv, id, false); }
                else err = g.setOpen(srv, id, o.get("action").getAsString().equals("open"));
            }
            default -> { return; }
        }
        if (err != null) p.displayClientMessage(Component.literal(err).withStyle(ChatFormatting.RED), true);
        open(p, pos);
    }
}
