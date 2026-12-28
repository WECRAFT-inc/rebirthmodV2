package fr.wecraft.rebirth.airlock;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.nav.SableCompat;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Cœur d'un sas préfabriqué : garde la géométrie, les portes posées sur ses faces, la plateforme d'ascenseur et le
 * cycle (fermer, pomper, ouvrir, sortir la plateforme). Il est logé dans un coin du cadre de la paroi d'entrée.
 * Le panneau de sas posé dedans (ou juste à côté) lui transmet les demandes de cycle.
 */
public class AirlockCoreBlockEntity extends BlockEntity implements PowerNode {
    public static final Set<AirlockCoreBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    /** Vitesse de la plateforme (blocs/tick) : 2 blocs/s. */
    public static final double LIFT_SPEED = 0.1;
    /** Auto-tests : le sas fonctionne sans réseau électrique. */
    public static boolean testPower;

    public enum Phase { IDLE, TO_OUTSIDE, TO_INSIDE }

    /** Une porte posée : face du sas, type, porte pressurisée (contrôleur), rôle (intérieure = côté vaisseau). */
    public record Gate(int face, GateType type, BlockPos door, boolean inner) {}

    @Nullable AirlockGeo geo;
    final List<Gate> gates = new ArrayList<>();
    Phase phase = Phase.IDLE;
    boolean outside;
    int timer;
    /** Plateforme : position (0 = rentrée, travel = sortie), sens du mouvement (-1, 0, 1), début du mouvement (temps du jeu). */
    double lift, liftFrom;
    int liftDir, travel;
    long liftStart;
    String panelMsg = "";
    /** Sas construit à la main (blocs posés par les joueurs) : le démonter ne retire que les portes. */
    boolean handmade;

    public AirlockCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AIRLOCK_CORE.get(), pos, state);
    }

    @Nullable public AirlockGeo geo() { return geo; }
    public List<Gate> gates() { return gates; }
    public Phase phase() { return phase; }
    public boolean outside() { return outside; }

    public void setup(AirlockGeo g) {
        geo = g;
        if (level instanceof ServerLevel l) ensureVent(l);
        sync();
    }

    /**
     * Bouche intégrée (pompes du sas) : elle définit la chambre pour le calcul de l'atmosphère. Elle est posée sur une
     * paroi sans porte, de préférence latérale, et déplacée si une porte vient prendre sa place.
     */
    void ensureVent(ServerLevel l) {
        if (geo == null) return;
        BlockState vent = fr.wecraft.rebirth.registry.ModBlocks.VENT.get().defaultBlockState();
        for (int f : new int[]{2, 3, 0, 1, 5, 4}) {
            boolean used = false;
            for (Gate g : gates) if (g.face == f) used = true;
            if (used) continue;
            for (BlockPos q : geo.faceRect(f)) {
                BlockPos in = q.relative(geo.normal(f).getOpposite());
                int[] c = geo.local(in);
                if (c == null || !geo.interior(c[0], c[1], c[2])) continue;
                if (l.getBlockState(q).getBlock() instanceof fr.wecraft.rebirth.block.VentBlock) {
                    CompartmentManager.get(l).registerVent(q);
                    return;
                }
            }
        }
        for (int f : new int[]{2, 3, 0, 1, 5, 4}) {
            boolean used = false;
            for (Gate g : gates) if (g.face == f) used = true;
            if (used) continue;
            for (BlockPos q : geo.faceRect(f)) {
                BlockPos in = q.relative(geo.normal(f).getOpposite());
                int[] c = geo.local(in);
                if (c == null || !geo.interior(c[0], c[1], c[2]) || !AirlockKitItem.isStructure(l.getBlockState(q))) continue;
                l.setBlock(q, vent.setValue(fr.wecraft.rebirth.block.VentBlock.FACING, geo.normal(f).getOpposite()), 3);
                if (l.getBlockEntity(q) instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity vb) vb.markAirlock();
                CompartmentManager.get(l).registerVent(q);
                return;
            }
        }
    }

    /** Le sas qui contient cette position (ou qui la touche : un panneau posé contre sa paroi). */
    @Nullable
    public static AirlockCoreBlockEntity find(Level level, BlockPos pos) {
        for (AirlockCoreBlockEntity c : LOADED) {
            if (c.isRemoved() || c.level != level || c.geo == null) continue;
            if (c.geo.box().inflate(1.01).contains(Vec3.atCenterOf(pos))) return c;
        }
        return null;
    }

    /** Le sas dont la structure contient cette case (pour poser une porte). */
    @Nullable
    public static AirlockCoreBlockEntity owning(Level level, BlockPos pos) {
        for (AirlockCoreBlockEntity c : LOADED) {
            if (c.isRemoved() || c.level != level || c.geo == null) continue;
            if (c.geo.local(pos) != null) return c;
        }
        return null;
    }

    /* ------------------------------------------------------------ portes */

    /** Pose une porte sur la face qui contient la case cliquée. Renvoie un message d'erreur, ou null. */
    @Nullable
    public String installGate(ServerLevel l, BlockPos clicked, Direction clickedFace, GateType type, @Nullable ServerPlayer p) {
        if (geo == null) return "Sas inconnu.";
        int[] c = geo.local(clicked);
        if (c == null) return "Cliquez sur une paroi du sas.";
        List<Integer> faces = geo.facesOf(c[0], c[1], c[2]);
        int face = -1;
        for (int f : faces) if (geo.normal(f).getAxis() == clickedFace.getAxis()) face = f;
        if (face < 0 && faces.size() == 1) face = faces.get(0);
        if (face < 0) return "Cliquez sur une paroi du sas (pas sur une arête).";
        // Ascenseur : la trappe va au plafond (montant) ou au plancher (descendant), où que l'on clique ;
        // recliquer avec une porte d'ascenseur sur un sas qui en a déjà un change de sens (mode).
        if (type.lift()) {
            if (liftGate() != null) return toggleLift(l, p);
            int lf = faceWithNormal(type == GateType.LIFT_UP ? Direction.UP : Direction.DOWN);
            if (lf < 0) return "Ce sas n'a ni plancher ni plafond horizontal.";
            face = lf;
        }
        Direction n = geo.normal(face);
        // Clic sur une porte déjà posée : on inverse son rôle (intérieure / extérieure).
        for (int i = 0; i < gates.size(); i++) {
            Gate g = gates.get(i);
            if (g.face == face) {
                gates.set(i, new Gate(g.face, g.type, g.door, !g.inner));
                sync();
                if (p != null) p.displayClientMessage(Component.literal("Porte " + g.type.label.toLowerCase() + " : désormais " + (!g.inner ? "INTÉRIEURE (côté vaisseau)" : "EXTÉRIEURE (côté vide)") + ".").withStyle(ChatFormatting.AQUA), true);
                return null;
            }
        }
        if (!type.fits(n)) return type.label + " : à poser sur " + type.where() + ".";
        if (type.lift()) for (Gate g : gates) if (g.type.lift()) return "Ce sas a déjà un ascenseur.";
        if (phase != Phase.IDLE) return "Cycle en cours.";
        List<BlockPos> rect = geo.faceRect(face);
        for (BlockPos q : rect) if (l.getBlockEntity(q) != null && !(l.getBlockState(q).getBlock() instanceof fr.wecraft.rebirth.block.VentBlock))
            return "Un appareil occupe la paroi en " + q.toShortString() + ".";
        for (BlockPos q : rect) if (l.getBlockState(q).getBlock() instanceof fr.wecraft.rebirth.block.VentBlock) CompartmentManager.get(l).removeVent(q);
        // Repère de la porte : droite × haut = normale ; sur une paroi verticale, « haut » est le haut du monde.
        Direction up = n.getAxis().isHorizontal() ? Direction.UP : geo.depth().getAxis() == Direction.Axis.Y ? geo.rise() : geo.depth();
        Direction right = cross(up, n);
        BlockPos origin = rect.get(0);
        int minR = Integer.MAX_VALUE, minU = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE, maxU = Integer.MIN_VALUE;
        for (BlockPos q : rect) {
            int r = dot(q, right), u = dot(q, up);
            minR = Math.min(minR, r); maxR = Math.max(maxR, r); minU = Math.min(minU, u); maxU = Math.max(maxU, u);
        }
        for (BlockPos q : rect) if (dot(q, right) == minR && dot(q, up) == minU) origin = q;
        int w = maxR - minR + 1, h = maxU - minU + 1;
        for (BlockPos q : rect) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | Block.UPDATE_SUPPRESS_DROPS);
        PressureDoorBlockEntity door = Doors.placeForTest(l, origin, w, h, n, right, up);
        door.setupGate(type.name(), type.style);
        for (BlockPos q : rect) l.updateNeighborsAt(q, ModBlocks.PRESSURE_DOOR.get());
        // Rôle : intérieure si la case derrière la porte est une pièce pressurisée.
        BlockPos beyond = rect.get(rect.size() / 2).relative(n);
        Compartment out = CompartmentManager.get(l).at(beyond);
        boolean inner = !type.lift() && out != null && out.status() == Compartment.Status.SEALED && out.pressureKPa() > 40;
        gates.add(new Gate(face, type, origin.immutable(), inner));
        normalizeRoles();
        ensureVent(l);
        if (type.lift()) {
            travel = 0;
            lift = 0;
            liftDir = 0;
            for (BlockPos q : platformHome()) if (l.getBlockState(q).isAir()) l.setBlock(q, ModBlocks.AIRLOCK_LIFT_DECK.get().defaultBlockState(), 3);
        }
        sync();
        if (p != null) p.displayClientMessage(Component.literal(type.label + " posée (" + w + "×" + h + ", porte " + (inner ? "intérieure" : "extérieure")
                + "). Recliquez dessus avec une porte de sas pour inverser son rôle.").withStyle(ChatFormatting.AQUA), false);
        return null;
    }

    private int faceWithNormal(Direction d) {
        for (int f = 0; f < 6; f++) if (geo.normal(f) == d) return f;
        return -1;
    }

    /** Change le sens de l'ascenseur : trappe au plafond (montant) ↔ trappe au plancher (descendant). */
    @Nullable
    public String toggleLift(ServerLevel l, @Nullable ServerPlayer p) {
        Gate g = liftGate();
        if (geo == null || g == null) return "Ce sas n'a pas d'ascenseur.";
        if (phase != Phase.IDLE || liftDir != 0 || lift > 0.01) return "Ascenseur en service : attendez que la plateforme soit rentrée.";
        GateType nt = g.type == GateType.LIFT_UP ? GateType.LIFT_DOWN : GateType.LIFT_UP;
        int nf = faceWithNormal(nt == GateType.LIFT_UP ? Direction.UP : Direction.DOWN);
        if (nf < 0) return "Ce sas n'a pas de " + (nt == GateType.LIFT_UP ? "plafond" : "plancher") + " horizontal.";
        // retire l'ancienne trappe et rebouche sa paroi
        PressureDoorBlockEntity d = door(g);
        if (d != null) l.setBlock(d.getBlockPos(), Blocks.AIR.defaultBlockState(), 3);
        BlockState fill = (geo.normal(g.face) == Direction.DOWN ? (handmade ? ModBlocks.AIRLOCK_PLATFORM : ModBlocks.AIRLOCK_FLOOR) : ModBlocks.AIRLOCK_HULL).get().defaultBlockState();
        for (BlockPos q : geo.faceRect(g.face)) if (l.getBlockState(q).isAir() || l.getBlockState(q).is(ModBlocks.PRESSURE_DOOR.get())) l.setBlock(q, fill, 3);
        gates.remove(g);
        String err = installGate(l, geo.faceRect(nf).get(0), geo.normal(nf), nt, null);
        if (err != null) return err;
        CompartmentManager.get(l).markAllDirty();
        if (p != null) p.displayClientMessage(Component.literal("Ascenseur : mode " + (nt == GateType.LIFT_UP ? "MONTANT (trappe au plafond)" : "DESCENDANT (trappe au plancher)") + ".").withStyle(ChatFormatting.AQUA), true);
        return null;
    }

    /**
     * Un sas a toujours un côté vaisseau et un côté extérieur : avec deux portes ou plus, au moins une intérieure et
     * une extérieure (sinon elles s'ouvriraient ensemble). Par défaut, la première porte posée (hors ascenseur) est
     * l'intérieure.
     */
    void normalizeRoles() {
        if (gates.size() < 2) return;
        boolean anyIn = false, anyOut = false;
        for (Gate g : gates) { if (g.inner) anyIn = true; else anyOut = true; }
        if (!anyIn) {
            int k = 0;
            for (int i = 0; i < gates.size(); i++) if (!gates.get(i).type.lift()) { k = i; break; }
            Gate g = gates.get(k);
            gates.set(k, new Gate(g.face, g.type, g.door, true));
        } else if (!anyOut) {
            int k = gates.size() - 1;
            for (int i = gates.size() - 1; i >= 0; i--) if (gates.get(i).type.lift()) { k = i; break; }
            Gate g = gates.get(k);
            gates.set(k, new Gate(g.face, g.type, g.door, false));
        }
    }

    static Direction cross(Direction a, Direction b) {
        int x = a.getStepY() * b.getStepZ() - a.getStepZ() * b.getStepY();
        int y = a.getStepZ() * b.getStepX() - a.getStepX() * b.getStepZ();
        int z = a.getStepX() * b.getStepY() - a.getStepY() * b.getStepX();
        Direction d = Direction.fromDelta(x, y, z);
        return d == null ? Direction.EAST : d;
    }

    private static int dot(BlockPos q, Direction d) {
        return q.getX() * d.getStepX() + q.getY() * d.getStepY() + q.getZ() * d.getStepZ();
    }

    @Nullable PressureDoorBlockEntity door(Gate g) {
        return level != null && level.getBlockEntity(g.door) instanceof PressureDoorBlockEntity d ? d : null;
    }

    /** Retire les portes cassées. */
    private void prune() {
        if (gates.removeIf(g -> door(g) == null)) sync();
    }

    @Nullable Gate liftGate() {
        for (Gate g : gates) if (g.type.lift()) return g;
        return null;
    }

    /* ------------------------------------------------------------ plateforme */

    /** Cases de la plateforme rentrée : contre le plancher (ascenseur montant ou descendant). */
    public List<BlockPos> platformHome() {
        Gate g = liftGate();
        if (geo == null || g == null) return List.of();
        int floorFace = -1;
        for (int f = 0; f < 6; f++) if (geo.normal(f) == Direction.DOWN) floorFace = f;
        return floorFace < 0 ? List.of() : geo.layerAgainst(floorFace);
    }

    public Direction liftNormal() {
        Gate g = liftGate();
        return g == null ? Direction.UP : g.type == GateType.LIFT_UP ? Direction.UP : Direction.DOWN;
    }

    /** Position actuelle de la plateforme (blocs), côté client comme serveur. */
    public double liftAt(float partial) {
        if (liftDir == 0 || level == null) return lift;
        double t = level.getGameTime() + partial - liftStart;
        return Math.max(0, Math.min(travel, liftFrom + liftDir * LIFT_SPEED * t));
    }

    public boolean liftMoving() { return liftDir != 0; }

    /** Course de la plateforme : jusqu'au-dessus du toit (montant) ou jusqu'au sol sous le sas (descendant, 48 blocs au plus). */
    private int computeTravel(ServerLevel l) {
        Gate g = liftGate();
        List<BlockPos> home = platformHome();
        if (g == null || home.isEmpty() || geo == null) return 0;
        Direction n = liftNormal();
        int up = geo.span(g.face) + 1;
        int max = n == Direction.UP ? up : 32;
        for (int s = 1; s <= max; s++) {
            boolean free = true;
            for (BlockPos q : home) {
                BlockPos r = q.relative(n, s);
                BlockState st = l.getBlockState(r);
                if (!(st.isAir() || st.canBeReplaced() || st.is(ModBlocks.PRESSURE_DOOR.get()))) { free = false; break; }
            }
            if (!free) return Math.max(0, s - 1);
            if (n == Direction.DOWN && s >= 2) {
                // descend jusqu'au pont du dessous : s'arrête juste au-dessus du premier sol rencontré
                boolean ground = false;
                for (BlockPos q : home) if (!l.getBlockState(q.relative(n, s + 1)).isAir()) { ground = true; break; }
                if (ground) return s;
            }
        }
        // Rien dessous (le vide) : la plateforme sort juste sous la coque, comme un monte-charge
        return n == Direction.UP ? up : Math.min(max, up);
    }

    private void startLift(ServerLevel l, int dir) {
        if (dir > 0) travel = computeTravel(l);
        if (travel <= 0) return;
        // La plateforme devient mobile : ses blocs disparaissent, le rendu prend le relais.
        int at = (int) Math.round(lift);
        for (BlockPos q : platformHome()) {
            BlockPos r = q.relative(liftNormal(), at);
            if (l.getBlockState(r).is(ModBlocks.AIRLOCK_PLATFORM.get()) || l.getBlockState(r).is(ModBlocks.AIRLOCK_LIFT_DECK.get())) l.setBlock(r, Blocks.AIR.defaultBlockState(), 3 | Block.UPDATE_SUPPRESS_DROPS);
        }
        liftFrom = lift;
        liftDir = dir;
        liftStart = l.getGameTime();
        l.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1f, 0.5f);
        sync();
    }

    private void stopLift(ServerLevel l) {
        lift = liftDir > 0 ? travel : 0;
        liftDir = 0;
        int at = (int) Math.round(lift);
        for (BlockPos q : platformHome()) {
            BlockPos r = q.relative(liftNormal(), at);
            if (l.getBlockState(r).isAir()) l.setBlock(r, ModBlocks.AIRLOCK_LIFT_DECK.get().defaultBlockState(), 3);
        }
        // Ceux qui étaient dessus : posés sur la plateforme.
        for (Entity e : carried(l, lift)) if (!(e instanceof Player)) e.setPos(e.getX(), top(lift), e.getZ());
        l.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1f, 0.6f);
        sync();
    }

    /** Hauteur du dessus de la plateforme. */
    public double top(double at) {
        List<BlockPos> home = platformHome();
        if (home.isEmpty()) return 0;
        return home.get(0).getY() + 3 / 16.0 + (liftNormal() == Direction.UP ? at : -at);
    }

    /** Emprise horizontale de la plateforme. */
    public AABB footprint() {
        List<BlockPos> home = platformHome();
        if (home.isEmpty()) return new AABB(worldPosition);
        AABB b = new AABB(home.get(0));
        for (BlockPos q : home) b = b.minmax(new AABB(q));
        return b;
    }

    private List<Entity> carried(Level l, double at) {
        double y = top(at);
        AABB f = footprint();
        AABB zone = new AABB(f.minX, y - 0.6, f.minZ, f.maxX, y + 1.2, f.maxZ);
        return l.getEntities((Entity) null, zone, e -> e.isAlive() && !e.isPassenger() && !e.isSpectator());
    }

    /** Emporte ce qui est sur la plateforme en mouvement : entités, et navettes Sable posées dessus. */
    private void carry(ServerLevel l) {
        double at = liftAt(0), y = top(at), v = liftDir * LIFT_SPEED * (liftNormal() == Direction.UP ? 1 : -1);
        for (Entity e : carried(l, at)) {
            if (e instanceof Player) continue; // le client du joueur s'en charge (voir ClientAirlockLift)
            e.setPos(e.getX(), y, e.getZ());
            e.setDeltaMovement(e.getDeltaMovement().x, 0, e.getDeltaMovement().z);
            e.fallDistance = 0;
            e.setOnGround(true);
            e.hurtMarked = true;
        }
        if (SableCompat.available()) {
            AABB f = footprint();
            for (Object sub : SableCompat.intersecting(l, new AABB(f.minX, y - 0.5, f.minZ, f.maxX, y + 2, f.maxZ))) {
                UUID id = SableCompat.id(sub);
                Vec3 vel = id == null ? null : fr.wecraft.rebirth.compat.sable.SableEject.velocity(l, id);
                if (vel == null) continue;
                fr.wecraft.rebirth.compat.sable.SableEject.pushSub(sub, new Vec3(0, v * 20 - vel.y, 0), Vec3.ZERO);
            }
        }
    }

    /* ------------------------------------------------------------ cycle */

    /** Demande de cycle (panneau de sas ou console). */
    public String cycle(ServerLevel l, @Nullable Boolean toOutside) {
        prune();
        normalizeRoles();
        if (gates.isEmpty()) return "Sas sans porte : cliquez une paroi avec une porte de sas.";
        if (!testPower && !PowerGrid.get(l.getServer()).powered(l, worldPosition)) return "Sas hors tension.";
        boolean dest = toOutside != null ? toOutside : !outside;
        phase = dest ? Phase.TO_OUTSIDE : Phase.TO_INSIDE;
        timer = 0;
        sync();
        l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
        return null;
    }

    /** Chambre d'un sas en manœuvre ou laissée au vide : ses bouches n'ont pas à la remplir. */
    public static boolean auVide(ServerLevel l, Compartment c) {
        for (AirlockCoreBlockEntity a : new ArrayList<>(LOADED)) if (a.level == l && !a.isRemoved() && (a.phase != Phase.IDLE || a.outside) && a.chamber(l) == c) return true;
        return false;
    }
    @Nullable Compartment chamber(ServerLevel l) {
        if (geo == null) return null;
        CompartmentManager m = CompartmentManager.get(l);
        List<BlockPos> home = platformHome();
        for (BlockPos q : geo.interiorCells()) {
            if (home.contains(q)) continue;
            Compartment c = m.at(q);
            if (c != null) return c;
        }
        return null;
    }

    /** Pressions visées côté vaisseau (portes intérieures) ou côté extérieur ; vide par défaut dehors, air normal dedans. */
    private double[] side(ServerLevel l, boolean inner) {
        for (Gate g : gates) {
            if (g.inner != inner) continue;
            PressureDoorBlockEntity d = door(g);
            if (d == null) continue;
            BlockPos c = d.part(d.width() / 2, d.height() / 2).relative(d.normal());
            Compartment x = CompartmentManager.get(l).at(c);
            if (x != null && x.status() == Compartment.Status.SEALED) return new double[]{x.o2KPa(), x.n2KPa(), x.co2KPa()};
        }
        return inner ? new double[]{21.2, 79.0, 0.04} : new double[]{0, 0, 0};
    }

    private boolean allClosed(boolean inner) {
        for (Gate g : gates) {
            if (g.inner != inner) continue;
            PressureDoorBlockEntity d = door(g);
            if (d != null && (d.isOpen() || d.progress(1f) > 0.02f)) return false;
        }
        return true;
    }

    private void setGates(boolean inner, boolean open) {
        for (Gate g : gates) if (g.inner == inner) { PressureDoorBlockEntity d = door(g); if (d != null) d.setOpen(open); }
    }

    private boolean liftOuter() {
        Gate g = liftGate();
        return g != null && !g.inner;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AirlockCoreBlockEntity be) {
        if (!(level instanceof ServerLevel l)) return;
        LOADED.add(be);
        if (be.liftDir != 0) {
            be.carry(l);
            double at = be.liftAt(0);
            if ((be.liftDir > 0 && at >= be.travel) || (be.liftDir < 0 && at <= 0)) be.stopLift(l);
        }
        if (l.getGameTime() % 5 != 0) return;
        if (l.getGameTime() % 40 == 0) be.prune();
        be.mirrorPanels(l);
        if (be.phase == Phase.IDLE) return;
        be.timer += 5;
        boolean toOut = be.phase == Phase.TO_OUTSIDE;
        boolean powered = testPower || PowerGrid.get(l.getServer()).fraction(l, pos) > 0.2;
        // 1. Rentrer la plateforme avant de refermer
        if (!toOut && be.liftOuter() && (be.lift > 0 || be.liftDir != 0)) {
            if (be.liftDir == 0 && powered) be.startLift(l, -1);
            return;
        }
        // 2. Fermer le côté qu'on quitte (portes intérieures quand on sort)
        if (!be.allClosed(toOut)) { be.setGates(toOut, false); return; }
        // 3. Pomper vers les pressions du côté visé
        Compartment ch = be.chamber(l);
        double[] goal = be.side(l, !toOut);
        if (ch != null && !be.pumpDone(ch, goal)) {
            if (!powered) return;
            be.pump(ch, goal);
            if (be.timer % 40 == 0) l.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.6f, toOut ? 0.6f : 1.1f);
            if (be.timer < 20 * 120) return;
        }
        // 4. Ouvrir le côté visé (portes extérieures quand on sort), puis sortir la plateforme
        be.setGates(!toOut, true);
        if (toOut && be.liftOuter()) {
            Gate g = be.liftGate();
            PressureDoorBlockEntity d = g == null ? null : be.door(g);
            if (d != null && d.progress(1f) < 0.98f) return;
            if (be.lift < 0.5 && be.liftDir == 0) { if (powered) be.startLift(l, 1); return; }
            if (be.liftDir != 0) return;
        }
        be.outside = toOut;
        be.phase = Phase.IDLE;
        be.sync();
        l.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.4f);
    }

    /** Durée de pompage : 4 s plus 1 s par 60 m³. */
    private double pumpSeconds(Compartment ch) {
        return 4 + ch.volume() / 60.0;
    }

    private boolean pumpDone(Compartment ch, double[] goal) {
        double target = goal[0] + goal[1] + goal[2];
        return Math.abs(ch.pressureKPa() - target) < (target < 5 ? 2.5 : 4);
    }

    private void pump(Compartment ch, double[] goal) {
        // Approche exponentielle (×30 en pumpSeconds) plus un pas constant pour finir.
        double k = 1 - Math.exp(-3.4 * 0.25 / pumpSeconds(ch)), step = 101.3 * 0.25 / pumpSeconds(ch) * 0.15;
        double o = toward(ch.o2KPa(), goal[0], k, step * 0.21), n = toward(ch.n2KPa(), goal[1], k, step * 0.79), c = toward(ch.co2KPa(), goal[2], k, step * 0.01);
        ch.setPartialPressures(o, n, c);
    }

    private static double toward(double v, double goal, double k, double step) {
        double nv = v + (goal - v) * k;
        if (Math.abs(goal - nv) <= step) return goal;
        return nv + Math.signum(goal - nv) * step;
    }

    /** Les panneaux de sas posés dans le sas affichent son état (console et clic). */
    private void mirrorPanels(ServerLevel l) {
        if (geo == null) return;
        AABB b = geo.box().inflate(1.01);
        for (fr.wecraft.rebirth.local.AirlockPanelBlockEntity p : fr.wecraft.rebirth.local.Airlocks.LOADED)
            if (p.getLevel() == l && b.contains(Vec3.atCenterOf(p.getBlockPos()))) p.mirror(phase.ordinal(), outside, gates.size());
    }

    public Component status(ServerLevel l) {
        Compartment ch = chamber(l);
        double p = ch == null ? -1 : ch.pressureKPa();
        String ph = switch (phase) {
            case IDLE -> outside ? "ouvert côté extérieur" : "ouvert côté vaisseau";
            case TO_OUTSIDE -> "sortie : " + (!allClosed(true) ? "fermeture…" : liftDir != 0 ? "plateforme…" : "pompage…");
            case TO_INSIDE -> "entrée : " + (lift > 0 || liftDir != 0 ? "plateforme…" : !allClosed(false) ? "fermeture…" : "pompage…");
        };
        String dims = geo == null ? "" : " · " + geo.w() + "×" + geo.h() + "×" + geo.d() + " " + geo.shape().label.toLowerCase();
        return Component.literal("[Sas" + dims + "] " + ph + (p >= 0 ? String.format(" · %.0f kPa", p) : "") + " · " + gates.size() + " porte(s)")
                .withStyle(phase == Phase.IDLE ? ChatFormatting.AQUA : ChatFormatting.GOLD);
    }

    /* ------------------------------------------------------------ démontage */

    /** Retire toute la structure (blocs du sas, portes, plateforme). */
    public void dismantle(ServerLevel l) {
        if (geo == null) return;
        AirlockGeo g = geo;
        List<BlockPos> home = platformHome();
        geo = null;
        for (BlockPos q : home) if (l.getBlockState(q).is(ModBlocks.AIRLOCK_LIFT_DECK.get()) || handmade && l.getBlockState(q).is(ModBlocks.AIRLOCK_PLATFORM.get())) l.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
        for (Gate gt : gates) {
            PressureDoorBlockEntity d = door(gt);
            if (d != null) l.setBlock(d.getBlockPos(), Blocks.AIR.defaultBlockState(), 3);
            // Sas fait main : la paroi est rebouchée (plateformes pour un ascenseur, coque sinon)
            if (handmade) for (BlockPos q : g.faceRect(gt.face())) if (l.getBlockState(q).isAir() || l.getBlockState(q).is(ModBlocks.PRESSURE_DOOR.get()))
                l.setBlock(q, (gt.type().lift() ? ModBlocks.AIRLOCK_PLATFORM : ModBlocks.AIRLOCK_HULL).get().defaultBlockState(), 3);
        }
        gates.clear();
        for (int k = 0; k < g.D(); k++) for (int j = 0; j < g.H(); j++) for (int i = 0; i < g.W(); i++) {
            BlockPos q = g.cell(i, j, k);
            BlockState s = l.getBlockState(q);
            if (s.getBlock() instanceof fr.wecraft.rebirth.block.VentBlock) CompartmentManager.get(l).removeVent(q);
            if (handmade) {
                // Les blocs des joueurs restent : la bouche redevient de la coque, la plateforme rentre au plancher.
                if (s.getBlock() instanceof fr.wecraft.rebirth.block.VentBlock) l.setBlock(q, ModBlocks.AIRLOCK_HULL.get().defaultBlockState(), 3);
                continue;
            }
            if ((AirlockKitItem.isStructure(s) || s.getBlock() instanceof fr.wecraft.rebirth.block.VentBlock) && !q.equals(worldPosition)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | Block.UPDATE_SUPPRESS_DROPS);
        }
        l.setBlock(worldPosition, handmade ? ModBlocks.AIRLOCK_FRAME.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), 3 | Block.UPDATE_SUPPRESS_DROPS);
    }

    /* ------------------------------------------------------------ énergie */

    @Override public double powerDemand() { return phase == Phase.IDLE && liftDir == 0 ? 60 : 4000; }
    @Override public boolean vitalPower() { return true; }
    @Override public String powerLabel() { return handmade ? "Sas" : "Sas préfabriqué"; }

    /* ------------------------------------------------------------ sauvegarde */

    void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        write(t);
    }

    private void write(CompoundTag t) {
        if (geo != null) t.put("geo", geo.save());
        ListTag gl = new ListTag();
        for (Gate g : gates) {
            CompoundTag x = new CompoundTag();
            x.putInt("face", g.face);
            x.putString("type", g.type.name());
            x.put("door", NbtUtils.writeBlockPos(g.door));
            x.putBoolean("inner", g.inner);
            gl.add(x);
        }
        t.put("gates", gl);
        t.putString("phase", phase.name());
        t.putBoolean("out", outside);
        t.putDouble("lift", lift);
        t.putDouble("liftFrom", liftFrom);
        t.putInt("liftDir", liftDir);
        t.putInt("travel", travel);
        t.putLong("liftStart", liftStart);
        t.putBoolean("handmade", handmade);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        geo = AirlockGeo.load(t.getCompound("geo"));
        gates.clear();
        for (Tag x : t.getList("gates", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            GateType type;
            try { type = GateType.valueOf(c.getString("type")); } catch (IllegalArgumentException e) { continue; }
            gates.add(new Gate(c.getInt("face"), type, NbtUtils.readBlockPos(c, "door").orElse(BlockPos.ZERO), c.getBoolean("inner")));
        }
        try { phase = Phase.valueOf(t.getString("phase")); } catch (IllegalArgumentException e) { phase = Phase.IDLE; }
        outside = t.getBoolean("out");
        lift = t.getDouble("lift");
        liftFrom = t.getDouble("liftFrom");
        liftDir = t.getInt("liftDir");
        travel = t.getInt("travel");
        liftStart = t.getLong("liftStart");
        handmade = t.getBoolean("handmade");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = super.getUpdateTag(r);
        write(t);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        LOADED.add(this);
    }

    @Override
    public void setRemoved() {
        LOADED.remove(this);
        super.setRemoved();
    }
}
