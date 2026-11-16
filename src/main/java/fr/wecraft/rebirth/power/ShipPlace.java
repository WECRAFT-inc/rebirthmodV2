package fr.wecraft.rebirth.power;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.build.ClRooms;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Où se trouve un bloc dans le vaisseau : pièce (identifiant Meridian), section, pont. */
public record ShipPlace(String room, String section, String deck) {
    public static ShipPlace of(ServerLevel level, BlockPos pos) {
        String dim = level.dimension().location().toString();
        String room = null;
        ClRooms cl = ClRooms.get(level.getServer());
        ClRooms.Room named = cl.at(dim, pos.asLong());
        if (named == null) for (Direction d : Direction.values()) { named = cl.at(dim, pos.relative(d).asLong()); if (named != null) break; }
        if (named != null) room = named.id;
        else {
            CompartmentManager cm = CompartmentManager.get(level);
            Compartment c = cm.at(pos);
            if (c == null) c = cm.adjacentTo(pos);
            if (c != null) room = ShipSnapshot.roomId(level, c);
        }
        String deck = ShipSnapshot.deckIdAt(level.getServer(), level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (deck == null) deck = "?";
        String section = room == null ? null : PowerGrid.sectionOfRoom(room);
        return new ShipPlace(room == null ? "?" : room, section, deck);
    }
}
