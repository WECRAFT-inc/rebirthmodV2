package fr.wecraft.rebirth.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.PipeBlock;

/**
 * Gaine d'aération : un gros conduit (12 × 12) du même réseau de gaz que les tuyaux. Deux gaines traversent chaque
 * pièce de chaque pont ; les grilles d'aération s'y branchent par l'arrière, et les machines centrales s'y raccordent
 * dans la salle des machines.
 */
public class AirDuctBlock extends GasPipeBlock {
    public static final MapCodec<AirDuctBlock> CODEC = simpleCodec(AirDuctBlock::new);

    public AirDuctBlock(Properties properties) { super(0.375F, properties); }

    @Override
    protected MapCodec<? extends PipeBlock> codec() { return CODEC; }
}
