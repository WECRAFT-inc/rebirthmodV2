package fr.wecraft.rebirth.monde;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Bloc plein d'un monde. Le champ x de sa fiche dit ce qu'il fait ; la loi du lieu ({@link Lois}) fait le reste. */
public class MondeBloc extends Block implements Mondes.Vivant {
    /** Allumé (mousse-lueur), refermé (gueule), résolu (stèle). */
    public static final BooleanProperty ACTIF = BooleanProperty.create("actif");
    private final Mondes.Monde monde;
    private final Mondes.Bloc bloc;

    public MondeBloc(BlockBehaviour.Properties p, Mondes.Monde m, Mondes.Bloc b) {
        super(b.x.equals("lueur") ? p.lightLevel(s -> s.getValue(ACTIF) ? 13 : 2) : p);
        monde = m; bloc = b;
        registerDefaultState(stateDefinition.any().setValue(ACTIF, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ACTIF); }
    @Override public Mondes.Bloc bloc() { return bloc; }

    @Override
    public void stepOn(Level l, BlockPos p, BlockState s, Entity e) {
        super.stepOn(l, p, s, e);
        if (l.isClientSide || !(l instanceof ServerLevel sl)) return;
        switch (bloc.x) {
            case "croute" -> { if (e instanceof LivingEntity && !e.isSteppingCarefully() && !(e instanceof Bete) && !sl.getBlockTicks().hasScheduledTick(p, this)) { sl.scheduleTick(p, this, 16); sl.playSound(null, p, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 0.5f, 0.6f); } }
            case "lueur" -> { if (!s.getValue(ACTIF)) sl.setBlock(p, s.setValue(ACTIF, true), 3); if (!sl.getBlockTicks().hasScheduledTick(p, this)) sl.scheduleTick(p, this, 100); }
            case "vesse" -> eclater(sl, p);
            case "gueule" -> { if (e instanceof ServerPlayer pl) Lois.saisir(pl, p); }
            case "fusion" -> { if (e instanceof LivingEntity v && !e.isSteppingCarefully() && !e.fireImmune() && !(e instanceof Bete) && e.tickCount % 10 == 0) { v.hurt(l.damageSources().hotFloor(), 2); if (e instanceof ServerPlayer pl) Lois.use(pl, 0.004); } }
            default -> {}
        }
    }

    /** Vesse-de-loup : nuage de spores, et tout ce qui est autour décolle. */
    private void eclater(ServerLevel l, BlockPos p) {
        l.destroyBlock(p, false);
        l.playSound(null, p, SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.BLOCKS, 1.4f, 0.7f);
        l.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 120, 1.6, 1.1, 1.6, 0.05);
        l.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 24, 0.4, 0.3, 0.4, 0.12);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p).inflate(2.2))) {
            Vec3 d = e.position().subtract(Vec3.atCenterOf(p)).multiply(0.35, 0, 0.35);
            e.push(d.x, 1.05, d.z); e.hurtMarked = true; e.resetFallDistance();
            if (e instanceof ServerPlayer pl) { Lois.amorti(pl, 80); if (!fr.wecraft.rebirth.suit.SuitKind.sealed(pl)) pl.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 160, 0)); }
        }
    }

    @Override
    protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        switch (bloc.x) {
            case "croute" -> { l.destroyBlock(p, false); l.sendParticles(ParticleTypes.LAVA, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0); }
            case "lueur" -> { if (!l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p).expandTowards(0, 1, 0)).isEmpty()) l.scheduleTick(p, this, 60); else l.setBlock(p, s.setValue(ACTIF, false), 3); }
            case "gueule", "stele" -> l.setBlock(p, s.setValue(ACTIF, false), 3);
            default -> {}
        }
    }

    @Override
    public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float d) {
        if (bloc.x.equals("membrane") || bloc.x.equals("rebond")) e.causeFallDamage(d, 0, l.damageSources().fall());
        else if (bloc.k.equals("verre") && bloc.s.equals("laine")) e.causeFallDamage(d, 0.2f, l.damageSources().fall());
        else super.fallOn(l, s, p, e, d);
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter l, Entity e) {
        Vec3 v = e.getDeltaMovement();
        if ((bloc.x.equals("membrane") || bloc.x.equals("rebond")) && !e.isSuppressingBounce() && v.y < -0.12) e.setDeltaMovement(v.x, -v.y * (e instanceof LivingEntity ? 0.86 : 0.6), v.z);
        else super.updateEntityAfterFallOn(l, e);
    }

    /** Sable fluide : on y nage tant qu'on avance, on y coule dès qu'on s'arrête. */
    @Override
    protected void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
        if (bloc.x.equals("coque")) { if (l.isClientSide && e instanceof Player && l.random.nextInt(3) == 0) { for (int i = 0; i < 4; i++) l.addParticle(ParticleTypes.BUBBLE_POP, e.getRandomX(0.8), e.getRandomY(), e.getRandomZ(0.8), 0, 0.02, 0); if (l.random.nextInt(4) == 0) l.playLocalSound(p, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.8f, 0.7f, false); } return; }
        if (!bloc.x.equals("fluide") || e instanceof Bete || e.isSpectator()) return;
        Vec3 v = e.getDeltaMovement();
        if (e instanceof Player pl && pl.getAbilities().flying) return;
        double h = Math.hypot(e.getX() - e.xo, e.getZ() - e.zo), fond = p.getY() + 1 - e.getY(), g = e.getGravity();
        double y = !(e instanceof LivingEntity) ? g + 0.02 : h > 0.045 ? g + Math.min(0.06, (fond - 0.22) * 0.25) : g - 0.03;
        e.setDeltaMovement(v.x * 0.93, v.y < -0.3 ? v.y * 0.5 : y, v.z * 0.93);
        e.resetFallDistance();
        if (l.isClientSide && l.random.nextInt(5) == 0 && h > 0.05) l.addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, s), e.getX(), p.getY() + 1.05, e.getZ(), v.x, 0.12, v.z);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) {
        boolean r = switch (bloc.x) { case "stele", "chronal", "glande", "oxygene", "paratonnerre", "echo" -> true; default -> false; };
        if (!r) return InteractionResult.PASS;
        if (pl instanceof ServerPlayer sp) switch (bloc.x) {
            case "stele" -> Steles.toucher(sp, p, s, hit.getDirection());
            case "chronal" -> Lois.rembobiner(sp, p);
            case "glande" -> Lois.calmer(sp, p);
            case "paratonnerre" -> Lois.decharger(sp, p);
            default -> Lois.info(sp, Mondes.de(l) == null ? "Loin de son monde, ce bloc ne fait plus rien." : monde.conseil);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
        if (bloc.x.equals("chair") && st.is(Mondes.bloc("glande").asItem())) {
            if (pl instanceof ServerPlayer sp) { st.consume(1, pl); Lois.calmer(sp, p); }
            return ItemInteractionResult.sidedSuccess(l.isClientSide);
        }
        return super.useItemOn(st, s, l, p, pl, h, hit);
    }

    @Override protected void attack(BlockState s, Level l, BlockPos p, Player pl) { if (bloc.x.equals("gueule") && l instanceof ServerLevel sl) Lois.ouvrir(sl, p, pl); }
    @Override public void wasExploded(Level l, BlockPos p, Explosion x) { if (bloc.x.equals("poche") && l instanceof ServerLevel sl) Lois.plusTard(sl, 3 + l.random.nextInt(5), () -> Lois.embraser(sl, p, 2.2f)); }
    @Override protected void onProjectileHit(Level l, BlockState s, BlockHitResult h, Projectile pr) { if (bloc.x.equals("poche") && l instanceof ServerLevel sl) { sl.removeBlock(h.getBlockPos(), false); Lois.embraser(sl, h.getBlockPos(), 2.6f); } }
    @Override public boolean skipRendering(BlockState s, BlockState n, net.minecraft.core.Direction d) { return bloc.k.equals("verre") && (bloc.s.equals("verre") || !bloc.x.isEmpty()) && n.is(this) || super.skipRendering(s, n, d); }
    private boolean clair() { return bloc.k.equals("verre"); }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return clair() ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getVisualShape(s, l, p, c); }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return clair() ? 1f : super.getShadeBrightness(s, l, p); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return clair() || super.propagatesSkylightDown(s, l, p); }

    /** Vie des blocs, côté client. */
    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        double x = p.getX() + r.nextDouble(), z = p.getZ() + r.nextDouble(), y = p.getY() + 1.02;
        boolean libre = l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty();
        switch (bloc.x) {
            case "geyser" -> {
                int g = Mondes.geyser(p, l.getGameTime());
                if (g >= 200) for (int i = 0; i < 26; i++) l.addAlwaysVisibleParticle(i % 3 == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD, p.getX() + 0.5 + r.nextGaussian() * 0.2, y + r.nextDouble() * 6, p.getZ() + 0.5 + r.nextGaussian() * 0.2, r.nextGaussian() * 0.04, 0.9 + r.nextDouble() * 0.8, r.nextGaussian() * 0.04);
                else if (g > 150) l.addParticle(ParticleTypes.CLOUD, p.getX() + 0.5, y, p.getZ() + 0.5, 0, 0.12, 0);
                if (g > 198 && g < 204) l.playLocalSound(p, SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.BLOCKS, 1.6f, 0.6f, false);
                else if (g > 160 && g < 166) l.playLocalSound(p, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.7f, false);
            }
            case "oxygene" -> { for (int i = 0; i < 4; i++) { boolean eau = !l.getFluidState(p.above()).isEmpty(); l.addAlwaysVisibleParticle(eau ? ParticleTypes.BUBBLE_COLUMN_UP : ParticleTypes.CLOUD, x, y, z, 0, eau ? 0.3 : 0.05, 0); } if (r.nextInt(12) == 0) l.playLocalSound(p, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.7f, 1f, false); }
            case "noeud" -> { if (libre) l.addParticle(ParticleTypes.CRIMSON_SPORE, x, y + r.nextDouble() * 1.5, z, 0, 0.02, 0); }
            case "crampon" -> { if (libre && r.nextInt(3) == 0) l.addParticle(ParticleTypes.REVERSE_PORTAL, x, y + 0.4, z, 0, -0.03, 0); }
            case "uranite" -> { if (libre) l.addParticle(ParticleTypes.GLOW, x, y + r.nextDouble() * 0.6, z, 0, 0.01, 0); }
            case "chronal", "ancre_temps" -> { if (libre && r.nextInt(2) == 0) l.addParticle(ParticleTypes.ENCHANT, x, y + 0.8, z, (r.nextDouble() - 0.5) * 0.6, -0.4, (r.nextDouble() - 0.5) * 0.6); }
            case "voile" -> { if (r.nextInt(26) == 0) l.addParticle(ParticleTypes.GLOW, x, p.getY() + r.nextDouble(), z, 0, 0.02, 0); }
            case "resine" -> { if (l.getBlockState(p.below()).isAir() && r.nextInt(5) == 0) l.addParticle(ParticleTypes.FALLING_HONEY, x, p.getY() - 0.05, z, 0, 0, 0); }
            case "fusion" -> { if (libre && r.nextInt(14) == 0) l.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0); }
            case "glande" -> { if (libre && r.nextInt(3) == 0) l.addParticle(ParticleTypes.FALLING_HONEY, x, y + 0.02, z, 0, 0, 0); }
            case "paratonnerre", "pointe" -> { if (libre && r.nextInt(6) == 0) l.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0.06, 0); }
            case "croute" -> { if (r.nextInt(30) == 0 && libre) l.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0); }
            case "vesse" -> { if (r.nextInt(8) == 0) l.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0, 0.02, 0); }
            default -> {}
        }
    }

    /** Vrai si l'étincelle vient de ce bloc : torche, feu, lave, four allumé. */
    static boolean flamme(BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.FIRE) || s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH) || s.is(Blocks.LAVA)
                || (s.is(net.minecraft.tags.BlockTags.CAMPFIRES) || s.is(net.minecraft.tags.BlockTags.CANDLES) || s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(Blocks.SMOKER)) && s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
    }
}
