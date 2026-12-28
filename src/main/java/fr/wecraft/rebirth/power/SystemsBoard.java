package fr.wecraft.rebirth.power;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.giant.Cuves;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.Machines;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.security.SecurityPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * État du vaisseau sur un écran : le courant, l'air, l'eau, et les machines qui les font. Rien à régler, seulement à lire ; on n'y réarme que
 * les plombs. Ouvert depuis le poste « Machines » de la passerelle ou un compteur. La console reçoit la même chose.
 */
public final class SystemsBoard {
    private SystemsBoard() {}

    public static JsonObject json(MinecraftServer srv) {
        PowerGrid g = PowerGrid.get(srv); ShipStores st = ShipStores.get(srv);
        JsonObject o = new JsonObject();
        o.addProperty("mode", g.mode()); o.addProperty("why", g.plombsCause());
        o.addProperty("reactor", Machines.Fusion.enMarche(srv)); o.addProperty("reactors", Machines.Fusion.LOADED.size());
        o.addProperty("fuel", arr(st.combustible)); o.addProperty("fuelMin", Math.round(st.combustible * RebirthConfig.COMBUSTIBLE_HEURES.get() * 60)); o.addProperty("hatch", st.trappes());
        o.addProperty("air", st.air()); o.addProperty("oxy", st.oxygene()); o.addProperty("co2", st.recycleur()); o.addProperty("leaks", st.fuites());
        o.addProperty("o2", arr(st.partO2())); o.addProperty("o2Min", Math.round(st.partO2() * (st.fuites() > 0 ? RebirthConfig.BRECHE_MINUTES.get() / st.fuites() : RebirthConfig.AIR_RESERVE_MINUTES.get()))); o.addProperty("o2Why", st.cause(srv));
        o.addProperty("rooms", st.roomsServed); o.addProperty("starved", st.roomsStarved);
        int w = st.water(srv), wc = st.waterCapacity(srv);
        o.addProperty("water", w); o.addProperty("waterCap", wc); o.addProperty("waterMin", Math.round(w / ShipStores.soifParSeconde() / 60));
        int e = 0, ec = 0; for (GiantCoreBlockEntity m : GiantCoreBlockEntity.CHARGEES) if (m instanceof Cuves.Ergol x && !m.isRemoved() && m.getLevel() instanceof net.minecraft.server.level.ServerLevel l && l.getServer() == srv) { e += x.stock(); ec += Cuves.Ergol.CAP; }
        o.addProperty("ergol", e); o.addProperty("ergolCap", ec);
        o.addProperty("am", Math.round(Navigation.fuel() * 100) / 100.0); o.addProperty("amCap", Navigation.tankCount() * RebirthConfig.ANTIMATTER_TANK_CAPACITY_G.get());
        o.addProperty("n2", arr(st.partN2())); o.addProperty("frozen", st.fige()); o.addProperty("played", st.joue());
        o.add("machines", Damage.machinesJson(srv));
        return o;
    }
    private static double arr(double v) { return Math.round(v * 1000) / 1000.0; }

    public static void open(ServerPlayer p, BlockPos pos) {
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("systems", pos, json(p.server).toString()));
    }

    public static void handle(ServerPlayer p, BlockPos pos, JsonObject o) {
        switch (o.has("op") ? o.get("op").getAsString() : "") {
            case "sys.open" -> {}
            case "sys.fuses" -> { if (!PowerGrid.get(p.server).rearmer(p.server, fr.wecraft.rebirth.identity.Identity.shipName(p))) p.displayClientMessage(Component.literal("Les plombs n'ont pas sauté.").withStyle(ChatFormatting.GRAY), true); }
            default -> { return; }
        }
        open(p, pos);
    }
}
