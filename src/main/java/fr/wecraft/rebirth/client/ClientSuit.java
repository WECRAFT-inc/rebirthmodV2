package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.suit.JetpackItem;
import fr.wecraft.rebirth.suit.SuitPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

/** Combinaison côté client : touche de la lampe, pilotage du jetpack, état visible des autres joueurs. */
public final class ClientSuit {
    private ClientSuit() {}

    public static final net.minecraft.client.KeyMapping LAMP_KEY = new net.minecraft.client.KeyMapping(
            "key.rebirth.lamp", org.lwjgl.glfw.GLFW.GLFW_KEY_V, "key.categories.rebirth");

    public record Look(boolean lamp, boolean jetpack, boolean thrusting) {}
    private static final Map<Integer, Look> STATES = new HashMap<>();
    private static int thrustTicks;

    public static void state(SuitPayloads.State p) { STATES.put(p.entity(), new Look(p.lamp(), p.jetpack(), p.thrusting())); }

    public static Look look(Player p) {
        Look l = STATES.getOrDefault(p.getId(), new Look(false, false, false));
        if (p == Minecraft.getInstance().player) return new Look(l.lamp(), jetpackStack(p) != null, thrustTicks > 0);
        return l;
    }

    public static void clear() { STATES.clear(); }

    private static net.minecraft.world.item.ItemStack jetpackStack(Player p) {
        var s = fr.wecraft.rebirth.suit.Jetpack.stack(p);
        return s.isEmpty() ? null : s;
    }

    /** Fin de tick client : lampe et poussée. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        while (LAMP_KEY.consumeClick()) PacketDistributor.sendToServer(new SuitPayloads.Lamp());
        if (thrustTicks > 0) thrustTicks--;
        var jp = jetpackStack(p);
        if (jp == null || JetpackItem.fuel(jp) <= 0 || p.isSpectator() || p.getAbilities().flying || mc.screen != null) return;
        boolean jump = mc.options.keyJump.isDown(), sneak = mc.options.keyShift.isDown();
        if (!jump || p.onGround() || p.isInWater()) return;
        var env = fr.wecraft.rebirth.network.ClientEnvironment.current();
        double g = env == null || !env.managed() ? 1.0 : env.gravity();
        Vec3 v = p.getDeltaMovement();
        Vec3 dir;
        if (g < 0.15) {
            // Apesanteur : poussée dans l'axe du regard ; Maj freine
            Vec3 look = p.getLookAngle();
            dir = sneak ? v.scale(-1).normalize() : look;
            v = sneak ? v.scale(0.85) : v.add(look.scale(0.035));
            if (v.length() > 1.2) v = v.normalize().scale(1.2);
        } else {
            // Gravité : sustentation et déplacement dans le sens de la marche
            float yaw = (float) Math.toRadians(p.getYRot());
            double fwd = p.input.forwardImpulse, side = p.input.leftImpulse;
            double hx = (-Math.sin(yaw) * fwd + Math.cos(yaw) * side) * 0.03, hz = (Math.cos(yaw) * fwd + Math.sin(yaw) * side) * 0.03;
            double vy = Math.min(0.42, v.y + 0.08 * Math.max(0.5, g) + 0.05);
            v = new Vec3(v.x + hx, vy, v.z + hz);
            double h = Math.hypot(v.x, v.z);
            if (h > 0.6) v = new Vec3(v.x / h * 0.6, v.y, v.z / h * 0.6);
            dir = new Vec3(0, 1, 0);
        }
        p.setDeltaMovement(v);
        p.fallDistance = 0;
        thrustTicks = 3;
        PacketDistributor.sendToServer(new SuitPayloads.Thrust(dir.x, dir.y, dir.z));
    }
}
