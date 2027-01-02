package fr.wecraft.rebirth.perimetre;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Piquet de périmètre : deux blocs de haut. Il se relie tout seul à ses voisins ; un clic coupe ou remet la barrière du groupe. */
public class PiquetBlock extends Block implements EntityBlock {
    public static final EnumProperty<DoubleBlockHalf> MOITIE = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty ACTIF = BooleanProperty.create("actif");
    private static final VoxelShape BAS = net.minecraft.world.phys.shapes.Shapes.or(Block.box(3, 0, 3, 13, 3, 13), Block.box(5, 3, 5, 11, 16, 11)), TETE = Block.box(5, 0, 5, 11, 15, 11);
    public PiquetBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(MOITIE, DoubleBlockHalf.LOWER).setValue(ACTIF, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(MOITIE, ACTIF); }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(MOITIE) == DoubleBlockHalf.LOWER ? new PiquetBlockEntity(p, s) : null; }
    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockPos u = c.getClickedPos().above(); return c.getLevel().getBlockState(u).canBeReplaced(c) && canSurvive(defaultBlockState(), c.getLevel(), c.getClickedPos()) ? defaultBlockState() : null; }
    @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return s.getValue(MOITIE) == DoubleBlockHalf.UPPER || l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP, net.minecraft.world.level.block.SupportType.CENTER); }
    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) { l.setBlock(p.above(), s.setValue(MOITIE, DoubleBlockHalf.UPPER), 3); }
    @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean m) { super.onPlace(s, l, p, old, m); if (l instanceof ServerLevel sl && !old.is(this) && s.getValue(MOITIE) == DoubleBlockHalf.LOWER) Perimetres.get(sl).ajouter(p); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean m) { if (l instanceof ServerLevel sl && !now.is(this) && s.getValue(MOITIE) == DoubleBlockHalf.LOWER) Perimetres.get(sl).retirer(p); super.onRemove(s, l, p, now, m); }
    @Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) {
        boolean bas = s.getValue(MOITIE) == DoubleBlockHalf.LOWER; if (d == (bas ? Direction.UP : Direction.DOWN) && !(n.is(this) && n.getValue(MOITIE) != s.getValue(MOITIE))) return Blocks.AIR.defaultBlockState();
        return bas && d == Direction.DOWN && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : s;
    }
    @Override public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) { if (!l.isClientSide && j.isCreative() && s.getValue(MOITIE) == DoubleBlockHalf.UPPER && l.getBlockState(p.below()).is(this)) l.setBlock(p.below(), Blocks.AIR.defaultBlockState(), 35); return super.playerWillDestroy(l, p, s, j); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(MOITIE) == DoubleBlockHalf.LOWER ? BAS : TETE; }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
        if (!(l instanceof ServerLevel sl)) return InteractionResult.SUCCESS; BlockPos b = s.getValue(MOITIE) == DoubleBlockHalf.LOWER ? p : p.below(); Perimetres d = Perimetres.get(sl); Perimetres.Groupe g = d.groupe(b);
        if (!j.isShiftKeyDown()) d.basculer(b);
        boolean m = d.enMarche(b); int n = g == null ? 1 : g.tour.size(); String t = n + (n > 1 ? " piquets, " : " piquet, ") + (g == null ? 0 : Math.round(g.longueur)) + " blocs · ";
        t += !m ? "barrière coupée" : g != null && !g.courant ? "pas de courant : approchez un Cœur de colonie, un réacteur ou une batterie" : n < 2 ? "il en faut au moins deux" : g.ferme ? "périmètre fermé" : "périmètre ouvert : rapprochez les piquets (" + Perimetres.ECART + " blocs au plus) pour le fermer";
        j.displayClientMessage(Component.literal(t).withStyle(m && g != null && g.courant && g.ferme ? ChatFormatting.AQUA : ChatFormatting.GOLD), true); return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack st, Item.TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("Se relie aux piquets à moins de " + Perimetres.ECART + " blocs.").withStyle(ChatFormatting.DARK_AQUA)); t.add(Component.literal("Courant : sous le dôme d'une colonie, près d'un réacteur ou d'une batterie, ou en FE.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
