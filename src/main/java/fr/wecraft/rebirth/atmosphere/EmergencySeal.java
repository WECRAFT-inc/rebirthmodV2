package fr.wecraft.rebirth.atmosphere;

import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/**
 * Fermeture d'urgence : dès qu'une pièce s'ouvre sur le vide, les portes étanches qui la bordent se ferment, pour
 * qu'un seul trou ne vide pas tout le vaisseau. Le reste du volume, séparé, garde son air.
 */
public final class EmergencySeal {
    private EmergencySeal() {}

    public static int closeAround(ServerLevel level, Compartment c) {
        if (c.positions.isEmpty()) return 0;
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (long l : c.positions) {
            int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z); x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z);
        }
        AABB box = new AABB(x0 - 12, y0 - 12, z0 - 12, x1 + 13, y1 + 13, z1 + 13);
        int closed = 0;
        for (PressureDoorBlockEntity d : Doors.controllersIn(level, box)) {
            if (!d.isOpen()) continue;
            boolean touches = false;
            for (int u = 0; u < d.width() && !touches; u++) for (int v = 0; v < d.height() && !touches; v++) {
                BlockPos p = d.part(u, v);
                if (c.positions.contains(p.asLong())) touches = true;
                for (Direction dir : Direction.values()) if (c.positions.contains(p.relative(dir).asLong())) { touches = true; break; }
            }
            if (touches && d.setOpen(false)) closed++;
        }
        if (closed > 0) {
            CompartmentManager.get(level).markDirty(c);
            for (var pl : level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, box))
                pl.displayClientMessage(Component.literal("⚠ Dépressurisation : fermeture d'urgence de " + closed + " porte(s) étanche(s)").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        }
        return closed;
    }
}
