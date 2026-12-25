package fr.wecraft.rebirth.salle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Plaque d'une salle préfabriquée : la nomme, et la démonte (l'organisateur, ou celui qui l'a posée). */
public class PlaqueModule extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final Map<UUID, Integer> CONFIRME = new HashMap<>();
    public PlaqueModule(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return switch (s.getValue(FACING)) { case NORTH -> Block.box(2, 3, 14, 14, 13, 16); case SOUTH -> Block.box(2, 3, 0, 14, 13, 2); case WEST -> Block.box(14, 3, 2, 16, 13, 14); default -> Block.box(0, 3, 2, 2, 13, 14); };
    }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level lv, BlockPos pos, Player p, BlockHitResult h) {
        if (!(lv instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        Chantiers.Pose q = Chantiers.de(l).a(pos);
        if (q == null) { p.displayClientMessage(Component.literal("Cette plaque n'est liée à aucune salle."), true); return InteractionResult.CONSUME; }
        boolean droit = p.isCreative() || p.hasPermissions(2) || p.getUUID().equals(q.id);
        if (!p.isShiftKeyDown()) {
            p.sendSystemMessage(Component.literal(q.salle.nom).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.literal(q.salle.texte).withStyle(ChatFormatting.GRAY));
            p.sendSystemMessage(Component.literal("Module de " + q.salle.largeur + " × " + q.salle.hauteur() + " × " + q.salle.profondeur + ", monté par " + q.qui + (q.fini() ? "." : " (" + q.pourcent() + " %).")).withStyle(ChatFormatting.DARK_GRAY));
            if (droit) p.sendSystemMessage(Component.literal("Accroupi + clic : démonter la salle et rendre le lieu tel qu'il était.").withStyle(ChatFormatting.DARK_GRAY));
            return InteractionResult.CONSUME;
        }
        if (!droit) { p.displayClientMessage(Component.literal("Seul un organisateur, ou celui qui l'a posée, peut démonter cette salle.").withStyle(ChatFormatting.RED), true); return InteractionResult.CONSUME; }
        if (!p.isCreative()) for (Salle.Machine m : q.salle.machines) if (!l.getBlockState(q.lieu.at(m.x(), m.y(), m.p())).is(m.bloc())) { p.displayClientMessage(Component.literal("Il manque : " + fr.wecraft.rebirth.util.Noms.de(m.bloc().getName()) + ". Remettez-la en place d'abord.").withStyle(ChatFormatting.RED), true); return InteractionResult.CONSUME; }
        int now = l.getServer().getTickCount(); Integer t = CONFIRME.get(p.getUUID());
        if (t == null || now - t > 100 || now - t < 6) { if (t == null || now - t > 100) CONFIRME.put(p.getUUID(), now); p.displayClientMessage(Component.literal("Démonter " + q.salle.nom + " ? Refaites le geste pour confirmer.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
        CONFIRME.remove(p.getUUID()); Chantiers.de(l).demonter(l, q);
        if (!p.isCreative()) { ItemStack st = fr.wecraft.rebirth.registry.ModItems.module(q.salle.id).getDefaultInstance(); if (!p.getInventory().add(st)) p.drop(st, false); }
        p.displayClientMessage(Component.literal(q.salle.nom + " démontée.").withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }
}
