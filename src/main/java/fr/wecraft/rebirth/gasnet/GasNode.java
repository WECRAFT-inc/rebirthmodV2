package fr.wecraft.rebirth.gasnet;

import javax.annotation.Nullable;

import net.minecraft.core.Direction;

/** Bloc (bouche, machine, cuve, dépressuriseur) raccordable aux tuyaux de gaz. */
public interface GasNode {
    /** Un tuyau voisin sur cette face s'y raccorde-t-il (aspect visuel et réseau) ? */
    boolean connectsGas(Direction side);

    /** Volume échangé par cette face à cet instant, ou null (vanne fermée, machine éteinte...). */
    @Nullable
    GasHolder gasHolder(Direction side);
}
