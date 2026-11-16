package fr.wecraft.rebirth.power;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/**
 * Compteur de pont : alimente tous les appareils du pont qui n'ont pas de compteur de pièce. Son plomb saute en
 * délestage (consommation &gt; production) : accroupi + clic droit pour le réarmer quand la production suffit.
 */
public class DeckMeterBlock extends PowerPanelBlock {
    public static final MapCodec<DeckMeterBlock> CODEC = simpleCodec(DeckMeterBlock::new);
    public DeckMeterBlock(Properties p) { super(p); }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override public boolean isDeckMeter() { return true; }
}
