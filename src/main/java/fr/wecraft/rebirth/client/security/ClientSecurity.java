package fr.wecraft.rebirth.client.security;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.security.SecurityPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;

/** Côté client des systèmes de sécurité : ouverture des écrans et envoi des actions. */
public final class ClientSecurity {
    private ClientSecurity() {}

    /** Le joueur est technicien réseau (dernière ouverture de session) : l'annuaire réseau lui est proposé. */
    public static boolean networkTech;

    public static void open(SecurityPayloads.Open p) {
        Minecraft mc = Minecraft.getInstance();
        JsonObject o;
        try { o = JsonParser.parseString(p.json()).getAsJsonObject(); } catch (Exception e) { o = new JsonObject(); }
        switch (p.kind()) {
            case "keypad" -> mc.setScreen(new KeypadScreen(p.pos(), o));
            case "config" -> mc.setScreen(new SecurityConfigScreen(p.pos(), o));
            case "hack" -> mc.setScreen(new HackScreen(p.pos(), o));
            case "hack_abort" -> { if (mc.screen instanceof HackScreen) mc.setScreen(null); }
            case "session" -> mc.setScreen(new SessionScreen(p.pos(), o));
            case "netdir" -> mc.setScreen(new NetDirectoryScreen(p.pos(), o));
            case "systems" -> { if (mc.screen instanceof fr.wecraft.rebirth.client.SystemsScreen ss) ss.update(o); else mc.setScreen(new fr.wecraft.rebirth.client.SystemsScreen(p.pos(), o)); }
            case "colonie" -> { if (mc.screen instanceof fr.wecraft.rebirth.client.monde.ColonieScreen cs) cs.update(o); else mc.setScreen(new fr.wecraft.rebirth.client.monde.ColonieScreen(p.pos(), o)); }
            case "sign" -> mc.setScreen(new fr.wecraft.rebirth.client.sign.SignEditScreen(p.pos(), o));
            default -> { }
        }
    }

    public static void send(BlockPos pos, JsonObject o) {
        PacketDistributor.sendToServer(new SecurityPayloads.Action(pos, o.toString()));
    }

    public static void send(BlockPos pos, String op) {
        JsonObject o = new JsonObject();
        o.addProperty("op", op);
        send(pos, o);
    }
}
