package fr.wecraft.rebirth.ascenseur;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Borne de palier, au mur : un clic appelle la cabine. Quand elle est là, la borne donne un signal de redstone : de quoi ouvrir une porte. */
public class BorneBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LA = BooleanProperty.create("cabine");
    private static final VoxelShape[] F = {Block.box(4, 2, 0, 12, 14, 2), Block.box(14, 2, 4, 16, 14, 12), Block.box(4, 2, 14, 12, 14, 16), Block.box(0, 2, 4, 2, 14, 12)};
    public BorneBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LA, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> d) { d.add(FACING, LA); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { Direction f = c.getClickedFace(); return defaultBlockState().setValue(FACING, f.getAxis().isHorizontal() ? f : c.getHorizontalDirection().getOpposite()); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BorneBlockEntity(p, s); }
    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, @Nullable LivingEntity e, ItemStack i) { if (l.getBlockEntity(p) instanceof BorneBlockEntity b && i.has(DataComponents.CUSTOM_NAME)) b.nommer(i.getHoverName().getString()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F[s.getValue(FACING).get2DDataValue()]; }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected boolean isSignalSource(BlockState s) { return true; }
    @Override protected int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return s.getValue(LA) ? 15 : 0; }
    @Override protected int getDirectSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return s.getValue(LA) && d == s.getValue(FACING) ? 15 : 0; }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean m) { if (!now.is(this) && s.getValue(LA)) voisins(l, p, s); super.onRemove(s, l, p, now, m); }
    private void voisins(Level l, BlockPos p, BlockState s) { l.updateNeighborsAt(p, this); l.updateNeighborsAt(p.relative(s.getValue(FACING).getOpposite()), this); }

    /** La cabine arrive à un palier, ou le quitte. */
    static void prevenir(ServerLevel l, Ascenseur a, boolean la) {
        for (BorneBlockEntity b : BorneBlockEntity.chargees(l)) {
            BlockPos p = b.getBlockPos(); if (Math.abs(p.getX() + .5 - a.getX()) > Ascenseur.PORTEE || Math.abs(p.getZ() + .5 - a.getZ()) > Ascenseur.PORTEE) continue;
            boolean v = la && Math.abs(b.sol() - a.vers()) < 0.6; BlockState s = b.getBlockState(); if (s.getValue(LA) == v) continue; l.setBlock(p, s.setValue(LA, v), 3); ((BorneBlock) s.getBlock()).voisins(l, p, s);
        }
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
        if (!(l instanceof ServerLevel sl) || !(j instanceof ServerPlayer sp) || !(l.getBlockEntity(p) instanceof BorneBlockEntity b)) return InteractionResult.SUCCESS;
        Ascenseur a = Ascenseur.pres(l, p); if (a == null) { j.displayClientMessage(Component.literal("Aucune cabine dans cette gaine.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
        l.playSound(null, p, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5f, 1.4f);
        if (a.dedans().contains(j)) a.ouvrir(sp); else { a.demander(sl, b.sol(), sp); if (a.roule()) j.displayClientMessage(Component.literal("Cabine appelée.").withStyle(ChatFormatting.AQUA), true); } return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack st, Item.TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("Une par étage, à moins de " + (int) Ascenseur.PORTEE + " blocs de la gaine.").withStyle(ChatFormatting.DARK_AQUA)); t.add(Component.literal("Renommée à l'enclume, elle donne son nom à l'étage. Ouvre la porte voisine quand la cabine est là.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
