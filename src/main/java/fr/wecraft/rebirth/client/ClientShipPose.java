package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.nav.ClientPlanets;
import fr.wecraft.rebirth.nav.ShipFrame;
import fr.wecraft.rebirth.nav.ShipPosePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Pose du Meridian mobile côté client : dernière pose reçue, extrapolée entre deux envois (vitesse et rotation
 * constantes). Sert au placement des astres et à l'entraînement du joueur local quand il flotte hors du vaisseau.
 */
public final class ClientShipPose {
    private static volatile ShipPosePayload pose;
    private static long receivedAt;
    private static Vec3 lastFrameVel;
    private static boolean boarded = true;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    public static void update(ShipPosePayload p) {
        pose = p;
        Minecraft mc = Minecraft.getInstance();
        receivedAt = mc.level == null ? p.gameTime() : mc.level.getGameTime();
    }

    public static boolean ready() { return pose != null; }

    /** Secondes écoulées depuis la pose reçue (plafonnées pour ne pas dériver si le serveur se tait). */
    private static double age(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        return Math.max(0, Math.min(3, (mc.level.getGameTime() - receivedAt + partial) / 20.0));
    }

    public static double yaw(float partial) {
        ShipPosePayload p = pose;
        return p == null ? 0 : p.yaw() + p.yawRate() * age(partial);
    }

    public static Vec3 forward() {
        ShipPosePayload p = pose;
        return p == null ? new Vec3(1, 0, 0) : new Vec3(p.fx(), 0, p.fz());
    }

    public static Vec3 anchor() {
        ShipPosePayload p = pose;
        return p == null ? Vec3.ZERO : new Vec3(p.ax(), p.ay(), p.az());
    }

    public static Vec3 ship(float partial) {
        ShipPosePayload p = pose;
        if (p == null) return Vec3.ZERO;
        double t = age(partial);
        Vec3 h = ShipFrame.heading(forward(), p.yaw() + p.yawRate() * t * 0.5);
        return new Vec3(p.sx(), p.sy(), p.sz()).add(h.scale(p.speed() * t));
    }

    /** Position monde d'un astre (coordonnées du système). */
    public static Vec3 world(double x, double y, double z, float partial) {
        if (pose == null) return new Vec3(x, y, z);
        return ShipFrame.toWorld(anchor(), ship(partial), yaw(partial), x, y, z);
    }

    /** À bord : forme du schematic si le serveur l'a calée, sinon la boîte du vaisseau. */
    public static boolean aboard(Vec3 pos) {
        ShipPosePayload p = pose;
        if (p == null) return false;
        if (p.hull()) {
            var h = fr.wecraft.rebirth.ship.ShipHull.meridian();
            if (h != null) return h.aboard(pos, p.hx(), p.hy(), p.hz());
        }
        return zone().contains(pos);
    }

    public static AABB zone() {
        ShipPosePayload p = pose;
        return p == null ? new AABB(0, 0, 0, 0, 0, 0) : new AABB(p.minX(), p.minY(), p.minZ(), p.maxX(), p.maxY(), p.maxZ());
    }

    public static double throttle() { ShipPosePayload p = pose; return p == null ? 0 : p.throttle(); }
    public static double turn() { ShipPosePayload p = pose; return p == null ? 0 : p.turn(); }
    public static double cruise() { ShipPosePayload p = pose; return p == null ? 40 : p.cruise(); }

    public static double speed() { ShipPosePayload p = pose; return p == null ? 0 : p.speed(); }
    public static double yawRate() { ShipPosePayload p = pose; return p == null ? 0 : p.yawRate(); }

    /** Le joueur local flotte hors du vaisseau : il prend du retard quand le Meridian accélère ou tourne. */
    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ShipPosePayload p = pose;
        if (mc.player == null || mc.level == null || p == null || mc.isPaused()) return;
        var data = ClientPlanets.current;
        // Hors de l'espace du Meridian (planète…) : en revenant, on arrive « fixe dans l'univers ».
        if (!data.framed() || !mc.level.dimension().location().toString().equals(data.dimension())) { lastFrameVel = null; boarded = false; return; }
        var pl = mc.player;
        Vec3 pos = pl.position();
        if (pl.isPassenger() || pl.isSpectator() || pl.getAbilities().flying || aboard(pos)
                || fr.wecraft.rebirth.nav.SableCompat.onSubLevel(mc.level, pos)) {
            boarded = true; lastFrameVel = null; return;
        }
        Vec3 v = ShipFrame.frameVelocity(anchor(), forward(), p.speed(), p.yawRate(), pos);
        Vec3 prev = lastFrameVel != null ? lastFrameVel : boarded ? v : Vec3.ZERO;
        Vec3 d = v.subtract(prev).scale(0.05);
        if (d.lengthSqr() > 1e-12) pl.setDeltaMovement(pl.getDeltaMovement().add(d));
        lastFrameVel = v;
        boarded = false;
    }

    public static void clear() { pose = null; lastFrameVel = null; boarded = true; }

    private ClientShipPose() {}
}
