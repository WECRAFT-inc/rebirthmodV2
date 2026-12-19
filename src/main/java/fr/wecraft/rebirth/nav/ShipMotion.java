package fr.wecraft.rebirth.nav;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.compat.sable.SableEject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Meridian mobile (côté serveur). Le vaisseau reste ancré dans le monde ; sa pose dans le système (position S, cap
 * relatif θ) avance selon les consignes du poste de pilotage. Les astres sont affichés et traversés à leur position
 * monde (voir {@link ShipFrame}). Tout ce qui flotte dehors (navettes Sable, scaphandriers, objets) reçoit à chaque
 * tick la variation de la vitesse du repère : quand le Meridian accélère ou tourne, ce qui n'est pas à bord prend du
 * retard ou tourne réellement autour de lui ; les manœuvres propres s'y ajoutent.
 */
public final class ShipMotion {
    /** Vitesse de croisière (blocs/s) et accélération / rotation maximales. */
    public static double CRUISE = 40, ACCEL = 2.0, MAX_TURN_DEG = 1.5, TURN_ACCEL_DEG = 0.6;
    private static final double DT = 0.05;
    /** Ce qui a été vu à bord (dans le volume du vaisseau) part avec la vitesse du vaisseau ; le reste est fixe dans l'univers. */
    private static final Map<UUID, Vec3> lastFrameVel = new HashMap<>();
    private static final Set<UUID> boardedOnce = new HashSet<>();
    private static AABB zoneCache;
    private static long zoneCacheAt = -1;
    private static int syncCountdown;

    static NavState st() { return Navigation.stateOrNull(); }

    public static Vec3 anchor() {
        NavCatalog.Ship s = Navigation.catalog().ship;
        return new Vec3(s.x, s.y, s.z);
    }

    static void ensure() {
        NavState s = st();
        if (s != null && !s.poseSet) reset();
    }

    /** Nouveau système (ou remise à zéro) : le vaisseau est à son point d'ancrage, cap 0, à l'arrêt. */
    public static void reset() {
        NavState s = st();
        if (s == null) return;
        Vec3 a = anchor();
        s.sx = a.x; s.sy = a.y; s.sz = a.z; s.yaw = 0; s.speed = 0; s.yawRate = 0; s.throttle = 0; s.turn = 0;
        s.poseSet = true;
        s.setDirty();
        lastFrameVel.clear();
        syncCountdown = 0;
    }

    public static Direction forwardDirection() {
        Vec3 f = forward();
        return Direction.getNearest(f.x, 0, f.z);
    }

    /** Position dans le repère du système d'un point du monde (inverse de world()). */
    public static Vec3 toSystem(Vec3 w) {
        return shipPos().add(ShipFrame.rotY(w.subtract(anchor()), yaw()));
    }

    /**
     * Sortie de saut : le Meridian se place en bordure du système visé, du côté d'où il vient, la proue tournée vers
     * l'étoile (à ~0,8 UA, ou plus loin pour une étoile géante). Vitesse et virage remis à zéro.
     */
    public static void arriveIn(NavCatalog.StarSystem to, NavCatalog.StarSystem from) {
        NavState s = st();
        if (s == null) return;
        reset();
        if (to.suns == null || to.suns.isEmpty()) return;
        NavCatalog.Sun sun = to.suns.get(0);
        double au = Math.max(1, Navigation.catalog().ship.cruise) * 1800.0;
        double dist = Math.max(sun.size * 4, au * 0.8);
        Vec3 dir = from == null ? new Vec3(1, 0, 0) : new Vec3(from.x - to.x, 0, from.y - to.y);
        if (dir.lengthSqr() < 1e-9) dir = new Vec3(1, 0, 0);
        dir = dir.normalize();
        Vec3 star = new Vec3(sun.x(), sun.y(), sun.z());
        Vec3 S = star.add(dir.scale(dist));
        Vec3 toStar = dir.scale(-1), f = forward();
        s.sx = S.x; s.sy = star.y; s.sz = S.z;
        s.yaw = Math.atan2(f.z * toStar.x - f.x * toStar.z, f.x * toStar.x + f.z * toStar.z);
        s.setDirty();
    }

    public static Vec3 forward() {
        NavState s = st();
        Direction d = s == null ? Direction.EAST : Direction.byName(s.forward);
        if (d == null || d.getAxis() == Direction.Axis.Y) d = Direction.EAST;
        return new Vec3(d.getStepX(), 0, d.getStepZ());
    }

    public static Vec3 shipPos() {
        NavState s = st();
        return s == null || !s.poseSet ? anchor() : new Vec3(s.sx, s.sy, s.sz);
    }

    public static double yaw() { NavState s = st(); return s == null ? 0 : s.yaw; }
    public static double speed() { NavState s = st(); return s == null ? 0 : s.speed; }
    public static double yawRate() { NavState s = st(); return s == null ? 0 : s.yawRate; }
    public static double throttle() { NavState s = st(); return s == null ? 0 : s.throttle; }
    public static double turn() { NavState s = st(); return s == null ? 0 : s.turn; }

    /** Position monde d'un astre du système actuel. */
    public static Vec3 world(double x, double y, double z) {
        return ShipFrame.toWorld(anchor(), shipPos(), yaw(), x, y, z);
    }

    public static Vec3 world(double[] p) {
        return world(p[0], p.length > 1 ? p[1] : 100, p.length > 2 ? p[2] : 0);
    }

    /** Consignes du poste de pilotage : poussée −1..1 (fraction de la croisière), virage −1 (bâbord) .. 1 (tribord). */
    public static void command(double throttle, double turn) {
        NavState s = st();
        if (s == null) return;
        ensure();
        s.autoTarget = null;   // reprise en main : le pilote automatique se coupe
        autoStatus = "";
        s.throttle = Math.max(-0.25, Math.min(1, throttle));
        s.turn = Math.max(-1, Math.min(1, turn));
        s.setDirty();
        syncCountdown = 0;
    }

    public static void setForward(Direction d) {
        NavState s = st();
        if (s == null || d.getAxis() == Direction.Axis.Y) return;
        s.forward = d.getName();
        s.setDirty();
        syncCountdown = 0;
    }

    public static void setZone(BlockPos a, BlockPos b) {
        NavState s = st();
        if (s == null) return;
        s.zoneSet = true;
        s.zx0 = Math.min(a.getX(), b.getX()); s.zy0 = Math.min(a.getY(), b.getY()); s.zz0 = Math.min(a.getZ(), b.getZ());
        s.zx1 = Math.max(a.getX(), b.getX()); s.zy1 = Math.max(a.getY(), b.getY()); s.zz1 = Math.max(a.getZ(), b.getZ());
        s.setDirty();
        zoneCacheAt = -1;
        syncCountdown = 0;
    }

    public static boolean zoneIsSet() { NavState s = st(); return s != null && s.zoneSet; }

    /** Volume du vaisseau : réglé par commande, sinon enveloppe des compartiments de la dimension spatiale (+8). */
    /** À bord du Meridian : d'après la forme du schematic une fois calé, sinon d'après la zone. */
    public static boolean aboard(MinecraftServer srv, ServerLevel level, Vec3 p) {
        Boolean h = fr.wecraft.rebirth.ship.ShipPlacement.aboard(srv, level, p);
        if (h != null) return h;
        return level == Navigation.spaceLevel(srv) && zone(srv).contains(p);
    }

    public static AABB zone(MinecraftServer srv) {
        NavState s = st();
        if (s != null && s.zoneSet) return new AABB(s.zx0, s.zy0, s.zz0, s.zx1 + 1, s.zy1 + 1, s.zz1 + 1);
        AABB hb = fr.wecraft.rebirth.ship.ShipPlacement.box(srv);
        if (hb != null) return hb;
        long now = srv.getTickCount();
        if (zoneCache != null && now - zoneCacheAt < 200) return zoneCache;
        ServerLevel space = Navigation.spaceLevel(srv);
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        if (space != null) for (Compartment c : CompartmentManager.get(space).all()) {
            for (long l : c.cells()) {
                int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
                if (x < x0) x0 = x; if (y < y0) y0 = y; if (z < z0) z0 = z;
                if (x > x1) x1 = x; if (y > y1) y1 = y; if (z > z1) z1 = z;
            }
        }
        Vec3 a = anchor();
        zoneCache = x0 == Integer.MAX_VALUE ? new AABB(a, a).inflate(64) : new AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1).inflate(8);
        zoneCacheAt = now;
        return zoneCache;
    }

    public static void tick(MinecraftServer srv) {
        NavState s = st();
        if (s == null) return;
        double c = Navigation.catalog().ship.cruise;
        if (c > 0 && c != CRUISE) { CRUISE = c; ACCEL = c / 20; }
        ensure();
        if (Navigation.jumping()) {
            // En saut : la pose n'a plus de sens (le système change) ; on coupe tout.
            if (s.speed != 0 || s.yawRate != 0) { s.speed = 0; s.yawRate = 0; s.throttle = 0; s.turn = 0; s.setDirty(); }
            return;
        }
        autopilot(s);
        double targetV = s.throttle * CRUISE, targetW = Math.toRadians(-s.turn * MAX_TURN_DEG); // virage > 0 = tribord (droite vue de la proue)
        double dv = ACCEL * DT, dw = Math.toRadians(TURN_ACCEL_DEG) * DT;
        boolean moving = s.speed != 0 || s.yawRate != 0 || targetV != 0 || targetW != 0;
        s.speed = approach(s.speed, targetV, dv);
        s.yawRate = approach(s.yawRate, targetW, dw);
        if (moving) {
            Vec3 h = ShipFrame.heading(forward(), s.yaw).scale(s.speed * DT);
            s.sx += h.x; s.sy += h.y; s.sz += h.z;
            s.yaw += s.yawRate * DT;
            if (srv.getTickCount() % 20 == 0) s.setDirty();
        }
        dragOutside(srv, s);
        if (--syncCountdown <= 0) {
            syncCountdown = moving ? 10 : 100;
            sync(srv, null);
        }
    }

    // ------------------------------------------------------------ pilote automatique (poste d'astrogation)

    public static String autoTarget() { NavState s = st(); return s == null ? null : s.autoTarget; }
    public static String autoStatus = "";

    /** Engage (id de planète) ou coupe (null) le pilote automatique. */
    public static void setAutoTarget(String id) {
        NavState s = st();
        if (s == null) return;
        s.autoTarget = id;
        if (id == null) { s.throttle = 0; s.turn = 0; autoStatus = ""; }
        s.setDirty();
        syncCountdown = 0;
    }

    public static String alert() { NavState s = st(); return s == null ? "verte" : s.alert; }

    public static void setAlert(String a) {
        NavState s = st();
        if (s == null) return;
        s.alert = a;
        s.setDirty();
    }

    /**
     * Cap sur la planète visée : virage proportionnel à l'écart (avec anticipation de l'inertie de rotation), poussée qui
     * décroît pour s'arrêter en orbite haute, à ~1,5 diamètre de la surface. Se coupe une fois arrivé.
     */
    private static void autopilot(NavState s) {
        if (s.autoTarget == null) return;
        NavCatalog.StarSystem sys = Navigation.currentSystem();
        NavCatalog.Planet p = null;
        if (sys != null) for (NavCatalog.Planet q : sys.planets) if (q.id.equals(s.autoTarget)) p = q;
        if (p == null) { s.autoTarget = null; s.throttle = 0; s.turn = 0; autoStatus = ""; return; }
        double[] q = p.posAt(Navigation.time());
        double tx = q[0] - s.sx, tz = q[2] - s.sz, dist = Math.hypot(tx, tz);
        Vec3 h = ShipFrame.heading(forward(), s.yaw);
        double hx = h.x, hz = h.z, hl = Math.hypot(hx, hz);
        if (hl < 1e-9) return;
        hx /= hl; hz /= hl;
        double rx = -hz, rz = hx;   // tribord
        double err = Math.atan2(tx * rx + tz * rz, tx * hx + tz * hz);
        double rr = -s.yawRate, acc = Math.toRadians(TURN_ACCEL_DEG);
        double stop = rr * Math.abs(rr) / (2 * acc);
        s.turn = Math.max(-1, Math.min(1, (err - stop) / Math.toRadians(8)));
        double standoff = p.size * (0.5 + Navigation.ATMOSPHERE_MARGIN) + Math.max(150, p.size * 1.5);
        double left = dist - standoff, brake = CRUISE * CRUISE / (2 * ACCEL) + 60;
        double thr = Math.max(0, Math.min(1, left / (brake * 2.5)));
        if (Math.abs(err) > Math.toRadians(50)) thr = Math.min(thr, 0.15);
        if (left < 40) thr = 0;
        s.throttle = thr;
        long eta = s.speed > 0.5 ? Math.round(left / s.speed) : -1;
        autoStatus = left < 40 ? "en orbite haute" : String.format(java.util.Locale.ROOT, "%.0f blocs%s", Math.max(0, left), eta > 0 ? " · " + eta / 60 + " min " + eta % 60 + " s" : "");
        if (left < 40 && Math.abs(s.speed) < 0.3) {
            s.autoTarget = null;
            s.turn = 0;
            autoStatus = "";
            MeridianNav.event("NAVIGATION", "Pilote automatique : arrivée en orbite haute de " + p.name + ".");
        }
        s.setDirty();
    }

    private static double approach(double v, double target, double step) {
        return Math.abs(target - v) <= step ? target : v + Math.signum(target - v) * step;
    }

    /** Applique à tout ce qui flotte hors du vaisseau la variation de vitesse du repère depuis le tick précédent. */
    private static void dragOutside(MinecraftServer srv, NavState s) {
        ServerLevel space = Navigation.spaceLevel(srv);
        if (space == null) return;
        Vec3 a = anchor(), f = forward();
        AABB zone = zone(srv);
        Set<UUID> seen = new HashSet<>();
        // Navettes et pièces éjectées (Sable)
        if (SableCompat.available()) {
            for (Object sub : SableCompat.intersecting(space, new AABB(a, a).inflate(6000, 1000, 6000))) {
                UUID id = SableCompat.id(sub);
                AABB b = SableCompat.bounds(sub);
                if (id == null || b == null) continue;
                seen.add(id);
                Vec3 c = b.getCenter();
                if (aboard(srv, space, c)) { boardedOnce.add(id); lastFrameVel.remove(id); prevYaw.remove(id); continue; }
                Vec3 v = ShipFrame.frameVelocity(a, f, s.speed, s.yawRate, c);
                Vec3 prev = lastFrameVel.get(id);
                boolean boarded = boardedOnce.contains(id);
                if (prev == null) prev = boarded ? v : Vec3.ZERO;   // sorti du vaisseau : garde sa vitesse ; venu d'ailleurs : fixe dans l'univers
                Vec3 d = v.subtract(prev);
                double dyaw = -(s.yawRate - prevYawRate(id, s.yawRate, boarded));
                if (d.lengthSqr() > 1e-10 || Math.abs(dyaw) > 1e-9) SableEject.pushSub(sub, d, new Vec3(0, dyaw, 0));
                lastFrameVel.put(id, v);
            }
        }
        // Entités libres (hors joueurs, gérés par leur client ; hors passagers et hors navettes)
        for (Entity e : space.getAllEntities()) {
            if (e instanceof ServerPlayer || e.isPassenger() || e.isNoGravity() && e instanceof net.minecraft.world.entity.decoration.HangingEntity) continue;
            Vec3 p = e.position();
            if (p.distanceToSqr(a) > 6000.0 * 6000.0) continue;
            UUID id = e.getUUID();
            seen.add(id);
            if (aboard(srv, space, p) || SableCompat.onSubLevel(space, p)) { boardedOnce.add(id); lastFrameVel.remove(id); continue; }
            Vec3 v = ShipFrame.frameVelocity(a, f, s.speed, s.yawRate, p);
            Vec3 prev = lastFrameVel.get(id);
            if (prev == null) prev = boardedOnce.contains(id) ? v : Vec3.ZERO;
            Vec3 d = v.subtract(prev).scale(DT);   // blocs/tick
            if (d.lengthSqr() > 1e-12) { e.setDeltaMovement(e.getDeltaMovement().add(d)); e.hurtMarked = true; }
            lastFrameVel.put(id, v);
        }
        if (srv.getTickCount() % 200 == 0) { lastFrameVel.keySet().retainAll(seen); boardedOnce.retainAll(seen); prevYaw.keySet().retainAll(seen); }
    }

    private static final Map<UUID, Double> prevYaw = new HashMap<>();
    private static double prevYawRate(UUID id, double now, boolean boarded) {
        Double p = prevYaw.put(id, now);
        return p == null ? (boarded ? now : 0) : p;
    }

    // ------------------------------------------------------------ synchronisation

    public static ShipPosePayload payload(MinecraftServer srv) {
        NavState s = st();
        Vec3 a = anchor(), S = shipPos(), f = forward();
        AABB z = zone(srv);
        fr.wecraft.rebirth.ship.ShipPlacement hp0 = fr.wecraft.rebirth.ship.ShipPlacement.get(srv);
        fr.wecraft.rebirth.ship.ShipPlacement hp = hp0.set && fr.wecraft.rebirth.ship.ShipHull.meridian() != null ? hp0 : null;
        return new ShipPosePayload(a.x, a.y, a.z, S.x, S.y, S.z, yaw(), speed(), yawRate(), f.x, f.z, throttle(), turn(), CRUISE,
                (int) Math.floor(z.minX), (int) Math.floor(z.minY), (int) Math.floor(z.minZ), (int) Math.ceil(z.maxX), (int) Math.ceil(z.maxY), (int) Math.ceil(z.maxZ),
                srv.overworld().getGameTime(), hp != null, hp == null ? 0 : hp.x, hp == null ? 0 : hp.y, hp == null ? 0 : hp.z);
    }

    public static void sync(MinecraftServer srv, ServerPlayer only) {
        if (st() == null) return;
        ShipPosePayload p = payload(srv);
        if (only != null) PacketDistributor.sendToPlayer(only, p);
        else PacketDistributor.sendToAllPlayers(p);
    }

    /** Astre le plus proche du vaisseau dans le système actuel : nom, distance (blocs), délai en croisière (s). */
    public static String nearest() {
        NavCatalog.StarSystem sys = Navigation.currentSystem();
        if (sys == null) return "—";
        Vec3 S = shipPos();
        String best = "—";
        double bd = Double.MAX_VALUE;
        for (NavCatalog.Planet p : sys.planets) {
            double[] q = p.posAt(Navigation.time());
            double d = Math.max(0, S.distanceTo(new Vec3(q[0], q[1], q[2])) - p.size / 2);
            if (d < bd) { bd = d; best = p.name; }
        }
        return bd == Double.MAX_VALUE ? "—" : String.format(java.util.Locale.ROOT, "%s · %.0f blocs · %.0f s", best, bd, bd / CRUISE);
    }

    private ShipMotion() {}

    static { RebirthMod.LOGGER.debug("ShipMotion prêt"); }
}
