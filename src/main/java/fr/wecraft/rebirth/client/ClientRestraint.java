package fr.wecraft.rebirth.client;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.restraint.RestraintPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Taser et menottes côté client : la personne paralysée tombe (couchée) et ne bouge plus, l'image tremble ; menottée,
 * elle n'ouvre plus son inventaire et le clic droit essaie la clé de menottes qu'elle porte. La laisse est dessinée
 * entre elle et celui qui la tient (ou le poteau).
 */
public final class ClientRestraint {
    private ClientRestraint() {}

    private record S(long stunUntil, boolean cuffed, int leader, long post, float wear) {}
    private static final Map<Integer, S> STATES = new HashMap<>();
    private static final long NO_POST = Long.MIN_VALUE;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ClientRestraint::tick);
        NeoForge.EVENT_BUS.addListener(ClientRestraint::input);
        NeoForge.EVENT_BUS.addListener(ClientRestraint::keys);
        NeoForge.EVENT_BUS.addListener(ClientRestraint::screen);
        NeoForge.EVENT_BUS.addListener(ClientRestraint::camera);
        NeoForge.EVENT_BUS.addListener(ClientRestraint::render);
    }

    private static long now() { var l = Minecraft.getInstance().level; return l == null ? 0 : l.getGameTime(); }

    public static void update(RestraintPayloads.State p) {
        if (!p.cuffed() && p.stun() <= 0) STATES.remove(p.entity());
        else STATES.put(p.entity(), new S(now() + p.stun(), p.cuffed(), p.leader(), p.post(), p.wear()));
        applyPose(p.entity());
    }

    private static void applyPose(int id) {
        var l = Minecraft.getInstance().level;
        if (l == null || !(l.getEntity(id) instanceof Player pl)) return;
        S s = STATES.get(id);
        pl.setForcedPose(s != null && now() < s.stunUntil ? Pose.SWIMMING : null);
    }

    private static S local() {
        var mc = Minecraft.getInstance();
        return mc.player == null ? null : STATES.get(mc.player.getId());
    }

    public static boolean stunned() { S s = local(); return s != null && now() < s.stunUntil; }
    public static boolean cuffed() { S s = local(); return s != null && s.cuffed; }

    private static void tick(ClientTickEvent.Post e) {
        if (Minecraft.getInstance().level == null) { STATES.clear(); return; }
        long t = now();
        STATES.entrySet().removeIf(en -> !en.getValue().cuffed && t >= en.getValue().stunUntil + 2);
        for (int id : STATES.keySet()) applyPose(id);
    }

    private static void input(MovementInputUpdateEvent e) {
        if (!stunned()) return;
        var in = e.getInput();
        in.forwardImpulse = 0; in.leftImpulse = 0; in.jumping = false; in.shiftKeyDown = false;
        in.up = in.down = in.left = in.right = false;
    }

    private static void keys(InputEvent.InteractionKeyMappingTriggered e) {
        if (!stunned() && !cuffed()) return;
        if (e.isUseItem()) {
            e.setCanceled(true);
            e.setSwingHand(false);
            var p = Minecraft.getInstance().player;
            if (cuffed() && p != null && p.getInventory().contains(new net.minecraft.world.item.ItemStack(ModItems.HANDCUFF_KEY.get())))
                PacketDistributor.sendToServer(new RestraintPayloads.UseKey(true));
        } else if (e.isPickBlock() || stunned()) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    private static void screen(ScreenEvent.Opening e) {
        if ((stunned() || cuffed()) && (e.getNewScreen() instanceof InventoryScreen || e.getNewScreen() instanceof CreativeModeInventoryScreen)) e.setCanceled(true);
    }

    private static void camera(ViewportEvent.ComputeCameraAngles e) {
        S s = local();
        if (s == null || now() >= s.stunUntil) return;
        float left = (s.stunUntil - now()) / 20f;
        float k = Math.min(1f, left / 2f);
        double t = e.getPartialTick() + now();
        e.setRoll(e.getRoll() + (float) (18 + Math.sin(t * 2.7) * 3 + Math.sin(t * 9.1) * 1.5) * k);
        e.setPitch(e.getPitch() + (float) Math.sin(t * 7.3) * 0.8f * k);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || STATES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Map.Entry<Integer, S> en : STATES.entrySet()) {
            S s = en.getValue();
            if (!s.cuffed || (s.leader < 0 && s.post == NO_POST)) continue;
            Entity who = level.getEntity(en.getKey());
            if (who == null) continue;
            Vec3 a = who.getPosition(partial).add(0, who.getBbHeight() * 0.5, 0);
            Vec3 b;
            if (s.leader >= 0) {
                Entity l = level.getEntity(s.leader);
                if (l == null) continue;
                b = l.getPosition(partial).add(0, l.getBbHeight() * 0.55, 0);
                if (l == mc.player && mc.options.getCameraType().isFirstPerson()) b = b.add(mc.player.getLookAngle().scale(0.4)).add(0, -0.2, 0);
            } else b = Vec3.atBottomCenterOf(BlockPos.of(s.post)).add(0, 0.8, 0);
            pose.pushPose();
            pose.translate(-cam.x, -cam.y, -cam.z);
            SafelineRenderer.drawCable(pose.last().pose(), buffers.getBuffer(RenderType.leash()), level, a, b);
            pose.popPose();
            buffers.endBatch(RenderType.leash());
        }
    }
}
