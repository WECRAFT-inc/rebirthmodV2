package fr.wecraft.rebirth.client.emote;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.identity.Emotes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Animation des gestes militaires sur le modèle des joueurs (appelée après l'animation vanilla). */
public final class ClientEmotes {
    private ClientEmotes() {}

    private static final int SALUTE_TICKS = 44, EASE = 5;

    private static final class State {
        String stance = Emotes.NONE;
        float saluteStart = Float.NaN; // âge de l'entité au début du salut (NaN : pas de salut)
        boolean saluteFresh;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    public static void onSync(Emotes.Sync s) {
        UUID id;
        try { id = UUID.fromString(s.uuid()); } catch (IllegalArgumentException e) { return; }
        State st = STATES.computeIfAbsent(id, k -> new State());
        st.stance = s.stance();
        if (s.salute()) st.saluteFresh = true;
        if (st.stance.isEmpty() && !st.saluteFresh && Float.isNaN(st.saluteStart)) STATES.remove(id);
    }

    public static void clear() { STATES.clear(); }

    /** Le joueur local en marche au pas ne court pas. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        State st = STATES.get(mc.player.getUUID());
        if (st != null && Emotes.MARCH.equals(st.stance) && mc.player.isSprinting()) mc.player.setSprinting(false);
    }

    /** Progression du salut du joueur local (0 → 1 → 0), pour la main en vue à la 1re personne. */
    public static float localSalute(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        State st = STATES.get(mc.player.getUUID());
        if (st == null) return 0;
        float age = mc.player.tickCount + partial;
        if (st.saluteFresh) { st.saluteStart = age; st.saluteFresh = false; }
        if (Float.isNaN(st.saluteStart)) return 0;
        float t = age - st.saluteStart;
        if (t < 0 || t > SALUTE_TICKS) return 0;
        float k = Mth.clamp(Math.min(t, SALUTE_TICKS - t) / EASE, 0f, 1f);
        return k * k * (3 - 2 * k);
    }

    /** Main levée au front en vue à la 1re personne : on dessine nous-mêmes le bras (même avec un objet en main). */
    public static void onRenderHand(net.neoforged.neoforge.client.event.RenderHandEvent e) {
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        float k = localSalute(e.getPartialTick());
        if (k <= 0.02f) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isInvisible()) return;
        e.setCanceled(true);
        boolean right = mc.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        float f = right ? 1 : -1;
        var ps = e.getPoseStack();
        ps.pushPose();
        // geste : la main monte vers le front, paume vers le bas
        ps.translate(-0.26f * k * f, 0.58f * k, 0.10f * k);
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-30f * k));
        ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-48f * k * f));
        // placement vanilla du bras (ItemInHandRenderer#renderPlayerArm, sans balancement)
        float eq = e.getEquipProgress();
        ps.translate(f * 0.64000005f, -0.6f + eq * -0.6f, -0.71999997f);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(f * 45.0f));
        ps.translate(f * -1.0f, 3.6f, 3.5f);
        ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(f * 120.0f));
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(200.0f));
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(f * -135.0f));
        ps.translate(f * 5.6f, 0.0f, 0.0f);
        if (mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr) {
            if (right) pr.renderRightHand(ps, e.getMultiBufferSource(), e.getPackedLight(), mc.player);
            else pr.renderLeftHand(ps, e.getMultiBufferSource(), e.getPackedLight(), mc.player);
        }
        ps.popPose();
    }

    public static boolean isLocalMarching() {
        Minecraft mc = Minecraft.getInstance();
        State st = mc.player == null ? null : STATES.get(mc.player.getUUID());
        return st != null && Emotes.MARCH.equals(st.stance);
    }

    public static void apply(HumanoidModel<?> m, LivingEntity e, float limbSwing, float amount, float age) {
        if (!(e instanceof Player)) return;
        State st = STATES.get(e.getUUID());
        if (st == null) return;
        if (st.saluteFresh) { st.saluteStart = age; st.saluteFresh = false; }
        if (e.isSleeping() || e.isPassenger() || e.isFallFlying() || e.isVisuallySwimming() || m.crouching) return;

        boolean posed = false;
        if (Emotes.ATTENTION.equals(st.stance) || Emotes.MARCH.equals(st.stance)) {
            float a = Emotes.MARCH.equals(st.stance) ? Mth.clamp(amount * 2.2f, 0f, 1f) : 0f, p = limbSwing * 0.6662f;
            float c = Mth.cos(p) * a;
            set(m.rightLeg, c * 0.85f, 0, 0);
            set(m.leftLeg, -c * 0.85f, 0, 0);
            set(m.rightArm, -c * 1.1f, 0, 0.03f);
            set(m.leftArm, c * 1.1f, 0, -0.03f);
            m.body.yRot = 0;
            m.body.xRot = 0;
            m.head.xRot = 0;
            posed = true;
        }
        if (Emotes.OFF.equals(st.stance)) {
            set(m.rightLeg, 0, 0, 0); set(m.leftLeg, 0, 0, 0);
            set(m.rightArm, -0.22f, 0, 0.06f); set(m.leftArm, -0.22f, 0, -0.06f);
            m.body.xRot = 0; m.body.yRot = 0;
            m.head.xRot = 0.85f; m.head.yRot = 0.12f; m.head.zRot = 0.10f;
            posed = true;
        }
        if (!Float.isNaN(st.saluteStart)) {
            float t = age - st.saluteStart;
            if (t > SALUTE_TICKS || t < 0) {
                st.saluteStart = Float.NaN;
                if (st.stance.isEmpty()) STATES.remove(e.getUUID());
            } else {
                float k = Mth.clamp(Math.min(t, SALUTE_TICKS - t) / EASE, 0f, 1f);
                k = k * k * (3 - 2 * k);
                // Main droite au front, paume vers le bas.
                m.rightArm.xRot = Mth.lerp(k, m.rightArm.xRot, -2.56f);
                m.rightArm.yRot = Mth.lerp(k, m.rightArm.yRot, -0.6f);
                m.rightArm.zRot = Mth.lerp(k, m.rightArm.zRot, 0f);
                m.head.xRot = Mth.lerp(k, m.head.xRot, 0f);
                posed = true;
            }
        }
        if (posed) m.hat.copyFrom(m.head);
    }

    private static void set(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }
}
