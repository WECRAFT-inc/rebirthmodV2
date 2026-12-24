package fr.wecraft.rebirth.sign;

import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.security.SecurityPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Édition des panneaux, plaques mémorielles et plaques de porte (écran côté client, contrôle des droits ici). */
public final class SignService {
    private SignService() {}

    /** Tailles de portes qui acceptent une plaque. */
    public static boolean plateFits(int w, int h) {
        return h >= 2;   // toutes les portes où l'on passe debout
    }

    static boolean canEdit(ServerPlayer p, @Nullable UUID owner) {
        return p.isCreative() || p.hasPermissions(2) || owner == null || owner.equals(p.getUUID());
    }

    private static void denied(ServerPlayer p) {
        p.displayClientMessage(Component.literal("Posé par un autre membre d'équipage : seul lui (ou l'orga) peut le modifier.").withStyle(ChatFormatting.GOLD), true);
    }

    public static void openBlock(ServerPlayer p, BlockPos pos, ShipSignBlockEntity be) {
        if (!canEdit(p, be.owner())) { denied(p); return; }
        JsonObject j = be.data().json();
        j.addProperty("target", "block");
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("sign", pos, j.toString()));
    }

    public static void openDoor(ServerPlayer p, PressureDoorBlockEntity door, int side) {
        if (!plateFits(door.width(), door.height())) {
            p.displayClientMessage(Component.literal("Cette ouverture est trop basse pour une plaque.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (door.plate() != null && !canEdit(p, door.plateOwner())) { denied(p); return; }
        SignData d = door.plate() != null ? door.plate() : SignData.of(SignData.Kind.NOM);
        if (side >= 0) { d = d.copy(); d.side = side; }
        JsonObject j = d.json();
        j.addProperty("target", "door");
        j.addProperty("has", door.plate() != null);
        PacketDistributor.sendToPlayer(p, new SecurityPayloads.Open("sign", door.getBlockPos(), j.toString()));
    }

    /** Plaque retirée : rendue au joueur. */
    public static void removeDoor(ServerPlayer p, PressureDoorBlockEntity door) {
        if (door.plate() == null) return;
        if (!canEdit(p, door.plateOwner())) { denied(p); return; }
        door.setPlate(null, null);
        if (!p.isCreative()) p.getInventory().placeItemBackInInventory(new ItemStack(ModItems.DOOR_PLATE.get()));
        p.displayClientMessage(Component.literal("Plaque retirée.").withStyle(ChatFormatting.GRAY), true);
    }

    public static void handle(ServerPlayer p, BlockPos pos, JsonObject o) {
        String op = o.has("op") ? o.get("op").getAsString() : "";
        if (!op.equals("sign.save")) return;
        SignData d = SignData.json(o);
        var be = p.level().getBlockEntity(pos);
        if (be instanceof ShipSignBlockEntity s) {
            if (!canEdit(p, s.owner())) { denied(p); return; }
            if (s.getBlockState().getBlock() instanceof ShipSignBlock b && b.kind == SignData.Kind.MEMORIAL) d.kind = SignData.Kind.MEMORIAL;
            else if (d.kind == SignData.Kind.MEMORIAL) d.kind = SignData.Kind.ZONE;
            s.set(d);
            return;
        }
        if (be instanceof PressureDoorBlockEntity part && part.controller() != null) {
            PressureDoorBlockEntity door = part.controller();
            if (!plateFits(door.width(), door.height())) return;
            if (door.plate() != null && !canEdit(p, door.plateOwner())) { denied(p); return; }
            if (door.plate() == null && !p.isCreative()) {
                int slot = -1;
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(ModItems.DOOR_PLATE.get())) { slot = i; break; }
                if (slot < 0) { p.displayClientMessage(Component.literal("Il faut une plaque de porte.").withStyle(ChatFormatting.RED), true); return; }
                p.getInventory().getItem(slot).shrink(1);
            }
            d.kind = SignData.Kind.NOM;
            d.width = 1;
            door.setPlate(d, door.plate() != null && door.plateOwner() != null ? door.plateOwner() : p.getUUID());
        }
    }
}
