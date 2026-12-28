package fr.wecraft.rebirth.netview;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.gasnet.GasNetworks;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.water.WaterNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Commandes du site sur les réseaux : plombs, appareils, tronçons de tuyau, sas. */
public final class NetCommands {
    private NetCommands() {}

    public static String command(JsonObject c) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return "Serveur indisponible";
        String type = c.get("type").getAsString();
        return switch (type) {
            case "power.breaker" -> {
                PowerGrid g = PowerGrid.get(server);
                String id = c.get("breaker").getAsString();
                String act = c.get("action").getAsString();
                yield switch (act) {
                    case "reset" -> g.reset(server, id, false);
                    case "repair" -> g.reset(server, id, true);
                    case "open" -> g.setOpen(server, id, true);
                    case "close" -> g.setOpen(server, id, false);
                    default -> "Action inconnue : " + act;
                };
            }
            case "power.device" -> PowerGrid.get(server).setCut(c.get("device").getAsString(), c.get("off").getAsBoolean());
            case "power.room" -> { PowerGrid.get(server).setRoomOff(c.get("room").getAsString(), c.get("off").getAsBoolean()); yield null; }
            case "air.room" -> AirControl.setRoom(server, c.get("room").getAsString(), c.get("closed").getAsBoolean());
            case "air.mode" -> AirControl.setMode(server, c.get("room").getAsString(), c.get("mode").getAsString());
            case "ship.hatch" -> fr.wecraft.rebirth.atmosphere.ShipStores.get(server).ouvrirTrappes(server, c.get("open").getAsBoolean());
            case "ship.fuses" -> PowerGrid.get(server).rearmer(server, null) ? null : "Les plombs n'ont pas sauté.";   // organisation seulement : l'équipage réarme au réacteur
            case "ship.freeze" -> { fr.wecraft.rebirth.atmosphere.ShipStores.get(server).figer(c.get("on").getAsBoolean()); yield null; }
            case "ship.set" -> { fr.wecraft.rebirth.atmosphere.ShipStores.get(server).regler(c.get("what").getAsString(), c.get("value").getAsDouble(), server); yield null; }
            case "pipe.block" -> {
                String key = c.get("pipe").getAsString();
                boolean on = c.get("on").getAsBoolean();
                String[] s = key.split("\\|");
                if (s.length != 4) yield "Tronçon invalide : " + key;
                ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(s[0])));
                if (level == null) yield "Dimension inconnue";
                PipeBlocks.get(server).set(key, on);
                GasNetworks.get(level).markDirty();
                WaterNetworks.get(level).markDirty();
                BlockPos p = new BlockPos(Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3]));
                level.playSound(null, p, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, on ? 0.7f : 1.2f);
                yield null;
            }
            case "airlock.set" -> fr.wecraft.rebirth.local.Airlocks.command(server, c);
            default -> "Commande inconnue : " + type;
        };
    }

    /** Clé « dimension|x|y|z » d'un tuyau donné par le site sous la forme « dim » + « x,y,z ». */
    public static String pipeKey(String dim, String xyz) { return dim + "|" + xyz.replace(',', '|'); }
}
