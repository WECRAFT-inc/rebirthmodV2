package fr.wecraft.rebirth.gravitycore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.wecraft.rebirth.gravity.GravityShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zones de gravité : collision, contour et visée des blocs tournés comme leur affichage
 * (une dalle posée au sol d'une zone « murale » devient une dalle contre le mur où l'on marche).
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseGravityShapeMixin {
    @Shadow
    public abstract VoxelShape getCollisionShape(BlockGetter level, BlockPos pos, CollisionContext context);

    /** Profondeur d'appel dans getCollisionShape : la collision par défaut d'un bloc passe par getShape, qu'on ne tourne alors pas deux fois. */
    @org.spongepowered.asm.mixin.Unique
    private static final ThreadLocal<int[]> rebirth$inCollision = ThreadLocal.withInitial(() -> new int[1]);

    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"), cancellable = true)
    private void rebirth$rotateShape(BlockGetter level, BlockPos pos, CollisionContext ctx, CallbackInfoReturnable<VoxelShape> cir) {
        if (rebirth$inCollision.get()[0] > 0) return;
        Direction d = GravityShapes.downAt(level, pos);
        if (d != null) cir.setReturnValue(GravityShapes.rotate(cir.getReturnValue(), d));
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("HEAD"))
    private void rebirth$enterCollision(BlockGetter level, BlockPos pos, CollisionContext ctx, CallbackInfoReturnable<VoxelShape> cir) {
        rebirth$inCollision.get()[0]++;
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"), cancellable = true)
    private void rebirth$rotateCollision(BlockGetter level, BlockPos pos, CollisionContext ctx, CallbackInfoReturnable<VoxelShape> cir) {
        int[] depth = rebirth$inCollision.get();
        depth[0] = Math.max(0, depth[0] - 1);
        if (depth[0] > 0) return;
        Direction d = GravityShapes.downAt(level, pos);
        if (d != null) cir.setReturnValue(GravityShapes.rotate(cir.getReturnValue(), d));
    }

    /** La variante sans contexte lit une forme en cache : en zone, on passe par la forme tournée. */
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("HEAD"), cancellable = true)
    private void rebirth$rotateCachedCollision(BlockGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> cir) {
        if (GravityShapes.downAt(level, pos) != null) cir.setReturnValue(getCollisionShape(level, pos, CollisionContext.empty()));
    }
}
