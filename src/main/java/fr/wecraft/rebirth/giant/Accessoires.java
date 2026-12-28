package fr.wecraft.rebirth.giant;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ce qui habille une salle des machines : interrupteur à cadre, bobines, armoire électrique, baie mémoire, soufflerie, couronne.
 * Chacun suit la machine géante la plus proche : il s'anime quand elle tourne et s'arrête quand on lui coupe le courant.
 */
public final class Accessoires {
    private Accessoires() {}

    public static final int PORTEE = 18;

    private static boolean ailleurs(GiantCoreBlockEntity m, Level l) {
        Level ml = m.getLevel();
        return m.isRemoved() || ml == null || ml != l && ml.isClientSide == l.isClientSide && (l.isClientSide || ml.getServer() != l.getServer());
    }
    /** La machine que sert un accessoire posé là : la plus proche qui n'est pas elle-même un accessoire. */
    @Nullable public static GiantCoreBlockEntity proche(Level l, BlockPos p) {
        GiantCoreBlockEntity best = null; double d = PORTEE * PORTEE;
        for (var it = GiantCoreBlockEntity.CHARGEES.iterator(); it.hasNext(); ) {
            GiantCoreBlockEntity m = it.next();
            if (ailleurs(m, l)) { it.remove(); continue; }
            if (m.getLevel() != l || m instanceof Accessoire || m instanceof fr.wecraft.rebirth.parcel.RelayPoint || m instanceof fr.wecraft.rebirth.nav.DistressBeacon || m instanceof fr.wecraft.rebirth.monde.Colonie) continue;
            double q = m.renderBox().getCenter().distanceToSqr(p.getCenter());
            if (q < d) { d = q; best = m; }
        }
        return best;
    }

    public static abstract class Accessoire extends GiantCoreBlockEntity {
        @Nullable private GiantCoreBlockEntity machine;
        private int vu = -100;
        protected Accessoire(BlockEntityType<?> t, BlockPos p, BlockState s) { super(t, p, s); }

        /** Machine désignée à la pose de la salle ; sinon, la plus proche. */
        @Nullable private BlockPos lien;
        public void lier(BlockPos p) { lien = p.immutable(); vu = -100; setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
        /** Machine suivie, cherchée de nouveau toutes les deux secondes. */
        @Nullable public GiantCoreBlockEntity machine() {
            if (level == null) return null;
            if (machine != null && machine.isRemoved()) { machine = null; vu = -100; }
            if (ticks - vu >= 40 || vu > ticks) { vu = ticks; machine = lien != null && level.isLoaded(lien) && level.getBlockEntity(lien) instanceof GiantCoreBlockEntity m ? m : proche(level, worldPosition); }
            return machine;
        }
        @Override protected void saveClient(CompoundTag t) { if (lien != null) t.putLong("lien", lien.asLong()); }
        @Override protected void loadClient(CompoundTag t) { if (t.contains("lien")) lien = BlockPos.of(t.getLong("lien")); }
        @Override protected void saveAdditional(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) { super.saveAdditional(t, r); if (lien != null) t.putLong("lien", lien.asLong()); }
        protected static boolean alimentee(ServerLevel l, GiantCoreBlockEntity m) { return PowerGrid.get(l.getServer()).isOn(l, m.getBlockPos()); }
        @Override protected void serverTick(ServerLevel l) {
            if (ticks % 10 != 0) return;
            GiantCoreBlockEntity m = machine();
            running = m != null && m.running() && alimentee(l, m); intensity = running ? Math.max(0.3f, m.intensity()) : 0;
        }
        @Override public String runSound() { return null; }
        @Override protected void removed() {}
        @Override protected void info(List<Component> l) { GiantCoreBlockEntity m = machine(); l.add(Component.literal(m == null ? "Aucune machine à moins de " + PORTEE + " blocs." : "Relié à : " + m.powerLabel()).withStyle(ChatFormatting.GRAY)); }
    }

    /* ------------------------------------------------------------ interrupteur à cadre */

    /** Le grand interrupteur d'usine : on garde le clic pour abaisser (ou relever) le cadre ; il coupe la machine de la salle. */
    public static class Interrupteur extends Accessoire {
        public static final GiantSpec SPEC = new GiantSpec("interrupteur_lame", 1, 2, 1);
        private static final int COURSE = 12;
        /** Cadre abaissé : le circuit est fermé, la machine a son courant. */
        private boolean ferme = true;
        private int debut = -1, dernier = -100, repos;
        private float avance = -1;                    // manœuvre en cours, 0 à 1
        private int silence; private boolean pret;   // client
        public Interrupteur(BlockPos p, BlockState s) { super(ModBlockEntities.INTERRUPTEUR_LAME.get(), p, s); }
        @Override public GiantSpec spec() { return SPEC; }
        public boolean ferme() { return ferme; }
        private void sync() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
        /** Point devant la platine, en pixels. */
        private Vec3 px(double x, double y, double z) { var f = facing(); var r = f.getCounterClockWise(); return Vec3.atBottomCenterOf(worldPosition).add((r.getStepX() * x + f.getStepX() * z) / 16, y / 16, (r.getStepZ() * x + f.getStepZ() * z) / 16); }

        @Override
        public InteractionResult use(Player p) {
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            int now = l.getServer().getTickCount(); GiantCoreBlockEntity m = machine();
            if (m == null) { p.displayClientMessage(Component.literal("Aucune machine à moins de " + PORTEE + " blocs.").withStyle(ChatFormatting.RED), true); return InteractionResult.CONSUME; }
            if (now < repos) { repos = now + 8; return InteractionResult.CONSUME; }      // après une manœuvre, il faut lâcher la poignée
            if (debut < 0 || now - dernier > 9) { debut = now; l.playSound(null, px(0, 18, 4).x, px(0, 18, 4).y, px(0, 18, 4).z, ModSounds.LAME_COURSE.get(), SoundSource.BLOCKS, 0.6f, 0.95f + l.random.nextFloat() * 0.1f); }
            dernier = now;
            if (now - debut >= COURSE) { debut = -1; repos = now + 8; basculer(l, m, !ferme, p.getDisplayName().getString()); }
            else { avance = Math.min(1, (now - debut + 4f) / COURSE); sync(); p.displayClientMessage(Component.literal((ferme ? "Vous relevez le cadre : " : "Vous abaissez le cadre : ") + m.powerLabel()).withStyle(ChatFormatting.GOLD), true); }
            return InteractionResult.CONSUME;
        }

        /** Mène le cadre au bout. Le réseau garde l'état : la console et l'interrupteur disent toujours la même chose. */
        public void basculer(ServerLevel l, GiantCoreBlockEntity m, boolean f, String qui) {
            PowerGrid g = PowerGrid.get(l.getServer()); g.setCut(PowerGrid.key(l, m.getBlockPos()), !f); poser(l, f);
            Damage.event(l.getServer(), m.powerLabel() + " : " + (f ? "courant rétabli" : m instanceof fr.wecraft.rebirth.atlas.AtlasCore ? "courant coupé, noyau sur ses batteries de secours" : "courant coupé") + " à l'interrupteur de salle par " + qui + ".", "power");
        }
        private void poser(ServerLevel l, boolean f) {
            ferme = f; avance = -1; running = f; intensity = f ? 1 : 0; sync();
            Vec3 at = px(0, f ? 5 : 27, 2);
            l.playSound(null, at.x, at.y, at.z, f ? ModSounds.LAME_FERME.get() : ModSounds.LAME_OUVRE.get(), SoundSource.BLOCKS, 1.6f, 0.96f + l.random.nextFloat() * 0.08f);
            for (int q : new int[]{-4, 4}) { Vec3 e = px(q, f ? 5 : 8, 3); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.x, e.y, e.z, f ? 14 : 8, 0.05, 0.05, 0.05, 0.35); }
        }

        @Override protected void serverTick(ServerLevel l) {
            if (debut >= 0 && l.getServer().getTickCount() - dernier > 9) { debut = -1; avance = -1; sync(); }        // poignée lâchée : le ressort ramène le cadre
            if (ticks % 10 != 0 || debut >= 0) return;
            GiantCoreBlockEntity m = machine(); boolean on = m == null || alimentee(l, m);
            if (on != ferme) poser(l, on);                                                                           // coupé ou rendu depuis la console
            running = ferme; intensity = ferme ? 1 : 0;
        }
        @Override protected void clientTick() {
            animLevel += ((ferme ? 1 : 0) - animLevel) * 0.2f; prevSpin = spin;
            if (avance >= 0 && ++silence > 12) avance = -1;
            float but = avance < 0 ? ferme ? 1 : 0 : ferme ? 1 - avance * 0.84f : avance * 0.84f, v = avance >= 0 ? 0.09f : 0.24f;
            if (!pret) { pret = true; spin = prevSpin = but; }
            spin += Mth.clamp(but - spin, -v, v);
        }
        @Override protected void saveClient(CompoundTag t) { super.saveClient(t); t.putBoolean("f", ferme); t.putFloat("a", avance); }
        @Override protected void loadClient(CompoundTag t) { super.loadClient(t); ferme = !t.contains("f") || t.getBoolean("f"); avance = t.contains("a") ? t.getFloat("a") : -1; silence = 0; }
        @Override protected void saveAdditional(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) { super.saveAdditional(t, r); t.putBoolean("f", ferme); }
    }

    /** Platine murale : seule la moitié arrière du bloc est pleine. */
    public static class LameBlock extends GiantCoreBlock {
        private static final VoxelShape[] F = new VoxelShape[4];
        static { F[Direction.SOUTH.get2DDataValue()] = Block.box(0, 0, 0, 16, 16, 7); F[Direction.NORTH.get2DDataValue()] = Block.box(0, 0, 9, 16, 16, 16); F[Direction.EAST.get2DDataValue()] = Block.box(0, 0, 0, 7, 16, 16); F[Direction.WEST.get2DDataValue()] = Block.box(9, 0, 0, 16, 16, 16); }
        public LameBlock(Properties p) { super(p, Interrupteur.SPEC, () -> ModBlockEntities.INTERRUPTEUR_LAME.get(), Interrupteur::new); }
        @Override public VoxelShape forme(BlockState s, int lx, int ly, int lz) { return F[s.getValue(FACING).get2DDataValue()]; }
    }

    /* ------------------------------------------------------------ bobine */

    /** Bobine haute tension : tant que la machine tourne, des arcs sautent vers elle, vers les autres bobines ou dans l'air. */
    public static class Bobine extends Accessoire {
        public static final GiantSpec SPEC = new GiantSpec("bobine_tesla", 1, 3, 1);
        /** Un arc : du point a au point b, né au tick ne, éteint vie ticks plus tard. */
        public record Arc(Vec3 a, Vec3 b, long graine, int ne, int vie, float force) {}
        /** Client : arcs en cours. */
        public final List<Arc> arcs = new ArrayList<>();
        private static long dernierSon;
        public Bobine(BlockPos p, BlockState s) { super(ModBlockEntities.BOBINE_TESLA.get(), p, s); }
        @Override public GiantSpec spec() { return SPEC; }
        public int ticks() { return ticks; }
        public Vec3 tete() { return Vec3.atBottomCenterOf(worldPosition).add(0, 2.62, 0); }

        @Override protected void clientTick() {
            super.clientTick(); if (level == null) return;
            arcs.removeIf(x -> ticks - x.ne > x.vie);
            var r = level.random;
            if (animLevel < 0.12f || arcs.size() > 2 || r.nextFloat() > 0.035f + 0.075f * animLevel) return;
            Vec3 a = tete(), b = null; float quoi = r.nextFloat(); double ang = r.nextDouble() * Math.PI * 2;
            if (quoi < 0.36f) {                                                                      // vers une autre bobine
                List<Bobine> l = new ArrayList<>(); for (GiantCoreBlockEntity m : CHARGEES) if (m instanceof Bobine o && o != this && o.level == level && o.worldPosition.distSqr(worldPosition) < 14 * 14) l.add(o);
                if (!l.isEmpty()) b = l.get(r.nextInt(l.size())).tete();
            } else if (quoi < 0.84f) {                                                               // vers la machine ou la couronne
                GiantCoreBlockEntity m = machine(); if (r.nextInt(3) == 0) for (GiantCoreBlockEntity o : CHARGEES) if (o instanceof Couronne && o.getLevel() == level && o.getBlockPos().distSqr(worldPosition) < 14 * 14) m = o;
                if (m != null) { AABB x = m.renderBox().deflate(1); Vec3 c = x.getCenter(); double u = r.nextDouble(); b = new Vec3(Mth.clamp(a.x + (c.x - a.x) * 0.75 + (u - .5) * 1.4, x.minX, x.maxX), x.maxY - r.nextDouble() * Math.min(1.4, x.getYsize() * 0.5), Mth.clamp(a.z + (c.z - a.z) * 0.75 + (r.nextDouble() - .5) * 1.4, x.minZ, x.maxZ)); }
            }
            if (b == null || b.distanceToSqr(a) > 15 * 15) { double d = 0.9 + r.nextDouble() * 1.5; b = a.add(Math.cos(ang) * d, 0.2 + r.nextDouble() * 0.9, Math.sin(ang) * d); }
            Vec3 s = a.add(b.subtract(a).multiply(1, 0.2, 1).normalize().scale(0.44));                // part du bord du tore, du côté visé
            arcs.add(new Arc(s, b, r.nextLong(), ticks, 5 + r.nextInt(7), 0.7f + r.nextFloat() * 0.5f));
            for (int i = 0; i < 4; i++) level.addParticle(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, (r.nextDouble() - .5) * .5, (r.nextDouble() - .2) * .5, (r.nextDouble() - .5) * .5);
            long t = level.getGameTime(); if (Math.abs(t - dernierSon) > 7) { dernierSon = t; level.playLocalSound(a.x, a.y, a.z, ModSounds.ARC.get(), SoundSource.BLOCKS, 0.32f + 0.25f * r.nextFloat(), 0.8f + r.nextFloat() * 0.5f, false); }
        }
        @Override public InteractionResult use(Player p) {
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            if (!running) { p.displayClientMessage(Component.literal(machine() == null ? "Aucune machine à moins de " + PORTEE + " blocs." : "La bobine est froide : la machine est arrêtée.").withStyle(ChatFormatting.GRAY), true); return InteractionResult.CONSUME; }
            Vec3 v = p.position().subtract(Vec3.atBottomCenterOf(worldPosition)).multiply(1, 0, 1); v = v.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : v.normalize();
            p.push(v.x * 0.6, 0.25, v.z * 0.6); p.hurtMarked = true; p.hurt(l.damageSources().lightningBolt(), 1f);
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 24, 0.3, 0.5, 0.3, 0.4); l.playSound(null, worldPosition.above(), ModSounds.ARC.get(), SoundSource.BLOCKS, 1f, 1.1f);
            p.displayClientMessage(Component.literal("Cent mille volts : on ne touche pas.").withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }
    }
    public static class BobineBlock extends GiantCoreBlock {
        private static final VoxelShape FUT = Block.box(2, 0, 2, 14, 16, 14), PIED = Block.box(0.5, 0, 0.5, 15.5, 16, 15.5);
        public BobineBlock(Properties p) { super(p, Bobine.SPEC, () -> ModBlockEntities.BOBINE_TESLA.get(), Bobine::new); }
        @Override public VoxelShape forme(BlockState s, int lx, int ly, int lz) { return ly == 1 ? FUT : PIED; }
    }

    /* ------------------------------------------------------------ armoire, baie, soufflerie, couronne */

    /** Armoire électrique : dit tout de l'alimentation de la machine, et permet de la couper d'un clic. */
    public static class Armoire extends Accessoire {
        public static final GiantSpec SPEC = new GiantSpec("armoire_electrique", 1, 2, 1);
        public Armoire(BlockPos p, BlockState s) { super(ModBlockEntities.ARMOIRE_ELECTRIQUE.get(), p, s); }
        @Override public GiantSpec spec() { return SPEC; }
        @Override public InteractionResult use(Player p) {
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            if (p.isShiftKeyDown() && PowerGrid.auReacteur(l.getServer()) == null && PowerGrid.get(l.getServer()).rearmer(l.getServer(), p instanceof net.minecraft.server.level.ServerPlayer sp ? fr.wecraft.rebirth.identity.Identity.shipName(sp) : "")) return InteractionResult.CONSUME;
            GiantCoreBlockEntity m = machine(); List<Component> t = new ArrayList<>();
            t.add(Component.literal("Armoire électrique" + (m == null ? "" : " · " + m.powerLabel())).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            if (m == null) info(t);
            else {
                m.info(t); PowerGrid g = PowerGrid.get(l.getServer());
                t.add(Component.literal(switch (g.mode()) { case "normal" -> "Un réacteur tourne : tout le vaisseau est alimenté."; case "plombs" -> "Plombs sautés : à réarmer au réacteur à fusion, clic droit maintenu."; default -> "Aucun réacteur en marche : courant de secours."; }).withStyle(g.mode().equals("normal") ? ChatFormatting.GRAY : ChatFormatting.RED));
                t.add(fr.wecraft.rebirth.power.Appliances.chatLine(l, m.getBlockPos()));
            }
            t.forEach(p::sendSystemMessage); return InteractionResult.CONSUME;
        }
    }

    /** Baie mémoire : ouvrir un tiroir donne les derniers relevés techniques gardés par A.T.L.A.S. */
    public static class Baie extends Accessoire {
        public static final GiantSpec SPEC = new GiantSpec("baie_memoire", 1, 3, 1);
        public Baie(BlockPos p, BlockState s) { super(ModBlockEntities.BAIE_MEMOIRE.get(), p, s); }
        @Override public GiantSpec spec() { return SPEC; }
        @Override public InteractionResult use(Player p) {
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            l.playSound(null, worldPosition.above(), net.minecraft.sounds.SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.5f, 1.5f);
            p.sendSystemMessage(Component.literal("Baie mémoire · derniers relevés techniques").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            // chaque baie garde sa tranche du journal : en ouvrir plusieurs remonte plus loin
            List<String> j = fr.wecraft.rebirth.salle.Journal.lire(l.getServer()); int n = 4, k = Math.floorMod(Math.round(worldPosition.getX() * 7.3f + worldPosition.getZ() * 3.1f), Math.max(1, (j.size() + n - 1) / n)) * n;
            if (j.isEmpty()) p.sendSystemMessage(Component.literal("Rien à signaler depuis le démarrage.").withStyle(ChatFormatting.GRAY));
            for (int i = k; i < Math.min(j.size(), k + n); i++) p.sendSystemMessage(Component.literal(j.get(j.size() - 1 - i)).withStyle(ChatFormatting.GRAY));
            return InteractionResult.CONSUME;
        }
    }

    /** Soufflerie : évacue la chaleur de la pièce tant qu'elle dépasse la consigne. */
    public static class Soufflerie extends Accessoire {
        public static final GiantSpec SPEC = new GiantSpec("ventilateur_geant", 3, 3, 1);
        private static final double FROID_W = 40_000;
        private double tire;
        public Soufflerie(BlockPos p, BlockState s) { super(ModBlockEntities.VENTILATEUR_GEANT.get(), p, s); }
        @Override public GiantSpec spec() { return SPEC; }
        @Override protected float spinSpeed() { return 3.2f; }
        @Override public String runSound() { return "giant.hum"; }
        @Override protected void serverTick(ServerLevel l) {
            super.serverTick(l); if (ticks % 20 != 0) return;
            tire = 0; if (!running) return;
            CompartmentManager cm = CompartmentManager.get(l); Compartment c = cm.at(at(0, 1, 1)); if (c == null) return;
            double trop = c.temperature() - Thermal.setpoint(c); if (trop <= 0.3) return;
            tire = Math.min(FROID_W, trop * Thermal.capacity(c)); Thermal.addJoules(c, -tire);
        }
        @Override protected void clientTick() {
            super.clientTick(); if (level == null || animLevel < 0.2f || level.random.nextInt(5) != 0) return;
            var r = level.random; var f = facing(); BlockPos a = at(r.nextInt(3) - 1, r.nextInt(3), 1);
            level.addParticle(ParticleTypes.WHITE_ASH, a.getX() + r.nextDouble(), a.getY() + r.nextDouble(), a.getZ() + r.nextDouble(), f.getStepX() * 3.5, 0, f.getStepZ() * 3.5);
        }
        @Override protected void info(List<Component> t) { super.info(t); t.add(Component.literal(tire > 0 ? "Évacue " + PowerGrid.fmt(tire) + " de chaleur" : running ? "Pièce à la bonne température" : "À l'arrêt")); }
    }

    /** Couronne mémoire, à suspendre au-dessus du noyau A.T.L.A.S. */
    public static class Couronne extends Accessoire {
        public static final GiantSpec SPEC = new GiantSpec("couronne_atlas", 5, 3, 5);
        public Couronne(BlockPos p, BlockState s) { super(ModBlockEntities.COURONNE_ATLAS.get(), p, s); }
        @Override public GiantSpec spec() { return SPEC; }
        @Override protected float spinSpeed() { return 1.1f; }
        @Override public AABB renderBox() { return super.renderBox().inflate(0, 1, 0); }
    }
}
