package fr.wecraft.rebirth.nav;

import net.minecraft.world.phys.Vec3;

/**
 * Repère du Meridian mobile. Le vaisseau ne bouge jamais dans le monde : il est ancré en A. C'est l'univers qui se
 * déplace autour de lui. Un astre de position P (repère du système, fixe) apparaît dans le monde en
 * W = A + Rot_y(−θ) · (P − S), où S est la position du vaisseau dans le système et θ son cap relatif (radians,
 * 0 à l'arrivée dans le système). Un objet « immobile dans l'univers » a donc dans le monde la vitesse
 * v(W) = −vitesse · avant − θ' · (ŷ × (W − A)).
 * Commun au serveur et au client (calculs purs).
 */
public final class ShipFrame {
    /** Rotation autour de y : x' = x cos a + z sin a, z' = −x sin a + z cos a (dérivée en 0 : ŷ × v). */
    public static Vec3 rotY(Vec3 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c);
    }

    public static Vec3 toWorld(Vec3 anchor, Vec3 ship, double yaw, double px, double py, double pz) {
        return anchor.add(rotY(new Vec3(px - ship.x, py - ship.y, pz - ship.z), -yaw));
    }

    /** Vitesse (blocs/s) dans le monde d'un objet immobile dans l'univers, au point w. */
    public static Vec3 frameVelocity(Vec3 anchor, Vec3 forward, double speed, double yawRate, Vec3 w) {
        Vec3 r = w.subtract(anchor);
        return forward.scale(-speed).add(new Vec3(r.z, 0, -r.x).scale(-yawRate));
    }

    /** Direction de l'avant du vaisseau dans le repère du système, pour un cap relatif θ. */
    public static Vec3 heading(Vec3 forward, double yaw) {
        return rotY(forward, yaw);
    }

    private ShipFrame() {}
}
