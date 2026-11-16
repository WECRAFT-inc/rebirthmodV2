package fr.wecraft.rebirth.client;

import javax.annotation.Nullable;

import org.joml.Quaternionf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

/** Rotation d'affichage des blocs dans les zones de gravité : le bas du bloc est tourné vers le nouveau sol. */
public final class GravityVisuals {

    /** Rotation à appliquer au bloc en pos (autour de son centre), ou null hors zone ou gravité normale. */
    @Nullable
    public static Quaternionf rotationAt(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return null;
        net.minecraft.core.Direction d = fr.wecraft.rebirth.gravity.GravityShapes.downAt(level, pos);
        return d == null ? null : fr.wecraft.rebirth.gravity.GravityShapes.rotation(d);
    }

    /** Rotation d'un bloc spécial ; les portes et écrans (plusieurs blocs, orientés à la pose) n'en ont pas besoin. */
    @Nullable
    public static Quaternionf blockEntityRotation(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity || be instanceof fr.wecraft.rebirth.screen.ScreenBlockEntity) return null;
        return be.getLevel() == null ? null : rotationAt(be.getBlockPos());
    }

    private GravityVisuals() {}
}
