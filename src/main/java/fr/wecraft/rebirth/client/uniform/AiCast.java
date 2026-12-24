package fr.wecraft.rebirth.client.uniform;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import fr.wecraft.rebirth.client.chip.ChipUi;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.identity.ShipAi;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Diffusion de l'ordinateur de bord, côté spectateur : une copie du joueur debout sur un projecteur, en haut à gauche.
 * Elle reproduit marche, accroupissement, coups, objets, gestes et regard, reçus dix fois par seconde et lissés.
 */
public final class AiCast {
    private AiCast() {}

    private static final int BOX = 74, TOP = 12, LEFT = 10;
    private static final Map<UUID, Puppet> ON = new LinkedHashMap<>();

    /** Copie du joueur : jamais ajoutée au monde, animée d'après les messages du serveur. */
    private static final class Puppet extends RemotePlayer {
        String shown = "";
        ShipAi.Move move;
        float limb, turn, turnO, headOff, headOffO, pitchNow, pitchOld, level, fade;
        float lastBody = Float.NaN;
        short swings = -1;
        boolean closing;

        Puppet(ClientLevel l, GameProfile g) { super(l, g); setPos(0, -5000, 0); }

        void step() {
            fade = Mth.clamp(fade + (closing ? -0.12f : 0.12f), 0, 1);
            tickCount++;
            Minecraft mc = Minecraft.getInstance();
            Player real = mc.level == null ? null : mc.level.getPlayerByUUID(getUUID());
            if (real != null) tickCount = real.tickCount;   // gestes partagés avec le vrai joueur : même horloge
            if (move == null) return;
            limb += (move.limb() - limb) * 0.6f;
            walkAnimation.update(limb, 0.4f);
            // il pivote quand le joueur tourne, puis revient lentement face à nous
            turnO = turn;
            if (!Float.isNaN(lastBody)) turn = Mth.clamp(turn + Mth.wrapDegrees(move.body() - lastBody), -170, 170);
            lastBody = move.body();
            turn *= limb > 0.05f ? 0.96f : 0.90f;
            headOffO = headOff; headOff += (Mth.clamp(Mth.wrapDegrees(move.head() - move.body()), -75, 75) - headOff) * 0.5f;
            pitchOld = pitchNow; pitchNow += (move.pitch() - pitchNow) * 0.5f;
            level += (move.voice() / 100f - level) * 0.45f;
            if (swings >= 0 && swings != move.swing()) swing(InteractionHand.MAIN_HAND, false);
            swings = move.swing();
            oAttackAnim = attackAnim;
            updateSwingTime();
            if (isUsingItem()) { useItemRemaining--; }
            var sc = getAttribute(Attributes.SCALE);
            if (sc != null && sc.getBaseValue() != move.scale()) sc.setBaseValue(move.scale());
            setSprinting((move.flags() & 1) != 0);
        }

        @Override public boolean shouldShowName() { return false; }
        @Override public boolean isCustomNameVisible() { return false; }
    }

    public static void on(ShipAi.Cast c) {
        Minecraft mc = Minecraft.getInstance();
        Puppet p = ON.get(c.id());
        if (!c.on()) { if (p != null) p.closing = true; return; }
        if (mc.level == null) return;
        if (p == null || p.level() != mc.level) {
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(c.id());
            float f = p == null ? 0 : p.fade;
            p = new Puppet(mc.level, info != null ? info.getProfile() : new GameProfile(c.id(), "IA"));
            p.fade = f;
            ON.put(c.id(), p);
        }
        p.closing = false;
        p.shown = c.name();
    }

    public static void on(ShipAi.Move m) { Puppet p = ON.get(m.id()); if (p != null) p.move = m; }

    public static void on(ShipAi.Look l) {
        Puppet p = ON.get(l.id());
        if (p == null) return;
        // le serveur n'envoie que ce qui sort de l'ordinaire : on repart donc de la posture debout, sinon il resterait accroupi
        p.setPose(net.minecraft.world.entity.Pose.STANDING);
        p.setShiftKeyDown(false); p.setSprinting(false); p.setSwimming(false); p.setInvisible(false);
        p.stopUsingItem();
        p.getEntityData().assignValues(l.data().packedItems());
        l.gear().getSlots().forEach(s -> p.setItemSlot(s.getFirst(), s.getSecond()));
    }

    public static void clear() { ON.clear(); HoloSkin.clear(); }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ON.clear(); return; }
        ON.values().removeIf(p -> p.closing && p.fade <= 0);
        for (Map.Entry<UUID, Puppet> e : ON.entrySet()) {
            Puppet p = e.getValue();
            if (p.level() != mc.level) {   // changement de monde : la copie est refaite à l'identique
                Puppet n = new Puppet(mc.level, p.getGameProfile());
                n.shown = p.shown; n.move = p.move; n.fade = p.fade; n.closing = p.closing;
                var v = p.getEntityData().getNonDefaultValues();
                if (v != null) n.getEntityData().assignValues(v);
                for (var s : net.minecraft.world.entity.EquipmentSlot.values()) if (s.getType() != net.minecraft.world.entity.EquipmentSlot.Type.ANIMAL_ARMOR) n.setItemSlot(s, p.getItemBySlot(s));
                e.setValue(n); p = n;
            }
            p.step();
        }
    }

    /** Largeur prise en haut à gauche (0 : personne à l'antenne). */
    public static int width() { return ON.isEmpty() ? 0 : LEFT + ON.size() * BOX; }

    public static void hud(GuiGraphics g, DeltaTracker dt) {
        if (ON.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        int x = LEFT;
        for (Puppet p : ON.values()) { draw(g, p, x, TOP, dt.getGameTimeDeltaPartialTick(false)); x += BOX; }
    }

    private static void draw(GuiGraphics g, Puppet p, int x, int y, float pt) {
        float k = p.fade * p.fade * (3 - 2 * p.fade);
        if (k <= 0.01f) return;
        Minecraft mc = Minecraft.getInstance();
        int cx = x + BOX / 2 - 4, feet = y + 84, cy = 0x40DCFF;
        float t = System.currentTimeMillis() % 100000 / 1000f;
        // projecteur : faisceau qui s'évase vers le haut, anneaux de base
        float w0 = 11, w1 = 27, top = y + 2;
        int beam = Gfx.a(0xFF000000 | cy, (0.17f + 0.10f * p.level) * k);
        Gfx.quad(g, cx - w1, top, cx + w1, top, cx + w0, feet, cx - w0, feet, 0x00FFFFFF & beam, 0x00FFFFFF & beam, beam, beam);
        for (int i = 0; i < 3; i++) {   // lignes qui montent dans le faisceau
            float f = (t * 0.22f + i / 3f) % 1f, yy = Mth.lerp(f, feet, top), w = Mth.lerp(f, w0, w1);
            Gfx.line(g, cx - w, yy, cx + w, yy, 1.2f, Gfx.a(0xFF9CEEFF, 0.30f * (1 - f) * k), Gfx.a(0xFF9CEEFF, 0.30f * (1 - f) * k));
        }
        ellipse(g, cx, feet + 1, 21, 5.2f, Gfx.a(0xFF40DCFF, 0.75f * k)); ellipse(g, cx, feet + 1, 14 + 3 * p.level, 3.4f, Gfx.a(0xFFBFF5FF, 0.85f * k));
        entity(g, p, cx, feet, 36, pt, k);
        // nom et niveau de la voix
        String n = p.shown.isEmpty() ? "A.T.L.A.S." : p.shown;
        int nw = Math.min(ChipUi.smallWidth(n), 96), ny = feet + 10;
        ChipUi.dot(g, x + 1, ny + 2, Gfx.a((mc.gui.getGuiTicks() / 10) % 2 == 0 ? 0xFFFF5B5B : 0xFFFF9C9C, k));
        ChipUi.small(g, ChipUi.trim(n, 120), x + 8, ny, Gfx.a(0xFFE4F9FF, k));
        for (int i = 0; i < 9; i++) {
            float a = p.level * (0.35f + 0.65f * Math.abs((float) Math.sin(t * (7 + i * 1.7f) + i * 1.3f))), hh = 1 + 7 * a;
            Gfx.roundRect(g, x + 9 + i * 4f, ny + 14 - hh / 2, 2, hh, 0.8f, Gfx.a(0xFF9CEEFF, k), Gfx.a(0xFF40DCFF, k));
        }
    }

    private static void ellipse(GuiGraphics g, float cx, float cy, float rx, float ry, int col) {
        int n = 40; float[] xs = new float[n], ys = new float[n]; float s = Gfx.begin(g);
        for (int i = 0; i < n; i++) { double a = Math.PI * 2 * i / n; xs[i] = (float) (cx + rx * Math.cos(a)) * s; ys[i] = (float) (cy + ry * Math.sin(a)) * s; }
        Gfx.strokePx(g, xs, ys, true, Math.max(1.2f, s * 0.6f), col, col);
        Gfx.end(g);
    }

    /** Le joueur, 18° de trois quarts, avec la vraie fraction de tick pour une marche fluide. */
    private static void entity(GuiGraphics g, Puppet p, int x, int y, float size, float pt, float k) {
        float face = 180 + 18, b = Mth.lerp(pt, p.turnO, p.turn);
        p.yBodyRot = p.yBodyRotO = face + b;
        p.yHeadRot = p.yHeadRotO = face + b + Mth.lerp(pt, p.headOffO, p.headOff);
        p.setYRot(p.yHeadRot); p.yRotO = p.yHeadRot;
        float pitch = Mth.lerp(pt, p.pitchOld, p.pitchNow);
        p.setXRot(pitch); p.xRotO = pitch;
        g.flush();
        var pose = g.pose();
        pose.pushPose();
        // Les surcouches du jeu s'empilent en profondeur (200 par couche). Les vêtements sont dessinés avec un rétrécissement
        // de 0,02 % censé les décoller de la peau : si loin de l'origine, il les faisait passer derrière elle. On met donc
        // cette profondeur dans la matrice de vue, et on dessine le personnage près de zéro.
        float deep = pose.last().pose().m32();
        pose.translate(x, y, 60 - deep);
        RenderSystem.getModelViewStack().pushMatrix().translate(0, 0, deep);
        RenderSystem.applyModelViewMatrix();
        pose.scale(size, size * Math.max(0.02f, k), -size);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.XP.rotationDegrees(-6));
        Lighting.setupForEntityInInventory();
        var d = Minecraft.getInstance().getEntityRenderDispatcher();
        d.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> d.render(p, 0, 0, 0, 0, pt, pose, g.bufferSource(), 15728880));
        g.flush();
        d.setRenderShadow(true);
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    /** Capture de contrôle : le joueur local à l'antenne, en marche, voix ouverte. */
    public static void forTest(net.minecraft.client.player.LocalPlayer me, String name) {
        on(new ShipAi.Cast(me.getUUID(), name, true));
        on(new ShipAi.Move(me.getUUID(), 0, 20, 4, 0.75f, 1, (byte) 2, (short) 0, (byte) 70));
        ON.get(me.getUUID()).fade = 1;
    }
}
