package fr.wecraft.rebirth.airlock;

import fr.wecraft.rebirth.door.DoorStyle;
import net.minecraft.core.Direction;

/** Les quatre portes de sas : latérale coulissante, rampe qui s'abaisse, ascenseur vers le haut, ascenseur vers le bas. */
public enum GateType {
    LATERAL("Porte latérale", DoorStyle.SAS),
    RAMP("Rampe", DoorStyle.SAS_RAMPE),
    LIFT_UP("Ascenseur montant", DoorStyle.SAS_TRAPPE),
    LIFT_DOWN("Ascenseur descendant", DoorStyle.SAS_TRAPPE);

    public final String label;
    public final DoorStyle style;

    GateType(String label, DoorStyle style) {
        this.label = label;
        this.style = style;
    }

    public boolean lift() { return this == LIFT_UP || this == LIFT_DOWN; }

    /** Face (normale sortante) sur laquelle la porte peut se poser. */
    public boolean fits(Direction normal) {
        return switch (this) {
            case LIFT_UP -> normal == Direction.UP;
            case LIFT_DOWN -> normal == Direction.DOWN;
            default -> normal.getAxis().isHorizontal();
        };
    }

    public String where() {
        return switch (this) {
            case LIFT_UP -> "le plafond du sas";
            case LIFT_DOWN -> "le plancher du sas";
            default -> "une paroi verticale du sas";
        };
    }

    public static GateType byIndex(int i) {
        GateType[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
