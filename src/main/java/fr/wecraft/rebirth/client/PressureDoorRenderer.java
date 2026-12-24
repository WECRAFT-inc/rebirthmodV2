package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.door.DoorStyle;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Porte pressurisée : cadre et battants selon le style de la porte (voir {@link DoorStyle}) — deux battants
 * latéraux, un battant coulissant, un rideau qui monte ou une mâchoire haut/bas — avec joints, bandes peintes,
 * hublots, poignée ou bandes de danger, et un voyant d'état.
 */
public class PressureDoorRenderer implements BlockEntityRenderer<PressureDoorBlockEntity> {
    private static final float PX = 1f / 16, PN0 = 6f / 16, PN1 = 10f / 16;

    public PressureDoorRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(RebirthMod.id("block/" + name));
    }

    /** Contexte d'un rendu : ouverture (bords intérieurs du cadre) et porte. */
    private static final class Ctx {
        PressureDoorBlockEntity be; VertexConsumer vc, glass; PoseStack pose; float F; int w, h; boolean clip = true;
    }

    @Override
    public void render(PressureDoorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.isController() || be.doorId().isEmpty()) return;
        int w = be.width(), h = be.height();
        float p = be.progress(partial);
        DoorStyle st = be.style();
        Direction r = be.right(), u = be.up(), n = be.normal();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Matrix4f(r.getStepX(), r.getStepY(), r.getStepZ(), 0, u.getStepX(), u.getStepY(), u.getStepZ(), 0,
                n.getStepX(), n.getStepY(), n.getStepZ(), 0, 0, 0, 0, 1));
        pose.translate(-0.5, -0.5, -0.5);
        fr.wecraft.rebirth.door.NtmDoorData.Decl nd = be.ntm();
        if (nd != null) {
            // Modèle 3D repris de NTM Doors : il porte son propre cadre. Détruite : le cadre reste droit, les pièces mobiles
            // sont figées grandes ouvertes, calcinées et faussées, et des débris jonchent le seuil : on voit qu'on passe.
            if (be.breached()) {
                fr.wecraft.rebirth.client.ntm.NtmDoorRenderer.renderBroken(nd, be.skin(), w, pose, buffers, light(be, w / 2, h / 2));
                debris(be, pose, buffers, w, h);
            } else fr.wecraft.rebirth.client.ntm.NtmDoorRenderer.render(nd, be.skin(), p, w, pose, buffers, light(be, w / 2, h / 2));
            pose.popPose();
            plate(be, partial, pose, buffers, r, u, n);
            return;
        }
        Ctx c = new Ctx();
        c.be = be; c.pose = pose; c.w = w; c.h = h;
        c.vc = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        c.glass = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        c.F = Math.min(st.framepx * PX, Math.min(w, h) * 0.2f);
        float F = c.F;
        float fz = (st.framepx >= 3 ? 4f : 5f) / 16, FN0 = fz, FN1 = 1 - fz;
        TextureAtlasSprite frame = sprite(st.frame);

        // Cadre (et son seuil sombre côté intérieur)
        box(c.vc, pose, 0, 0, FN0, F, h, FN1, frame, -1, light(be, 0, h / 2));
        box(c.vc, pose, w - F, 0, FN0, w, h, FN1, frame, -1, light(be, w - 1, h / 2));
        box(c.vc, pose, F, h - F, FN0, w - F, h, FN1, frame, -1, light(be, w / 2, h - 1));
        box(c.vc, pose, F, 0, FN0, w - F, F, FN1, frame, -1, light(be, w / 2, 0));
        if (st.hazard && w >= 2) {
            // bandes de danger sur le seuil
            TextureAtlasSprite hz = sprite("door_hazard");
            box(c.vc, pose, F, F - 0.6f * PX, FN0 - 0.2f * PX, w - F, F, FN1 + 0.2f * PX, hz, -1, light(be, w / 2, 0));
        }

        // Détruite : le cadre reste droit, le battant est arraché et gît à plat dans le passage (petite porte) ou part en
        // débris (grande) : l'ouverture est visiblement libre.
        if (be.breached()) {
            if (w * h <= 6) {
                float lh = Math.min(0.9f, h - 2 * F);
                pose.pushPose();
                pose.translate(F, 0.03f, 0.5f);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-7));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-88));
                pose.translate(-F, -F, -0.5f);
                c.clip = false;
                leaf(c, st, F, w - F, F, F + lh, 0, 0, 1);
                c.clip = true;
                pose.popPose();
            } else debris(be, pose, buffers, w, h);
            // traces de brûlure sur le cadre
            TextureAtlasSprite burn = sprite("door_frame_dark");
            box(c.vc, pose, -0.01f, -0.01f, FN0 - 0.02f, F * 0.6f, h * 0.6f, FN1 + 0.02f, burn, 0xFF2A2420, light(be, 0, 0));
            box(c.vc, pose, w - F * 0.6f, h * 0.3f, FN0 - 0.02f, w + 0.01f, h * 0.8f, FN1 + 0.02f, burn, 0xFF2A2420, light(be, w - 1, h / 2));
            p = 1f;
        }
        // Battants
        if (!be.breached() && (p < 0.999f || st.mode == DoorStyle.Mode.RAMP)) {
            int mode = st.mode.ordinal();
            if (w < 2 && st.mode == DoorStyle.Mode.SPLIT && st.glass == DoorStyle.Glass.NONE) mode = DoorStyle.Mode.UP.ordinal();
            float half = w / 2f, mid = h / 2f;
            switch (DoorStyle.Mode.values()[mode]) {
                case SPLIT -> {
                    float s = p * (half - F);
                    leaf(c, st, F, half, F, h - F, -s, 0, 1);
                    leaf(c, st, half, w - F, F, h - F, s, 0, -1);
                }
                case SIDE -> leaf(c, st, F, w - F, F, h - F, p * (w - 2 * F), 0, -1);
                case UP -> leaf(c, st, F, w - F, F, h - F, 0, p * (h - 2 * F), -2);
                case JAW -> {
                    float s = p * (mid - F);
                    leaf(c, st, F, w - F, mid, h - F, 0, s, -2);
                    leaf(c, st, F, w - F, F, mid, 0, -s, 2);
                }
                case RAMP -> {
                    // Pont-levis : bascule autour du bord bas, vers l'extérieur (+n), un peu au-delà de l'horizontale.
                    pose.pushPose();
                    pose.translate(0, F, 0.5f);
                    pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(p * 100f));
                    pose.translate(0, -F, -0.5f);
                    c.clip = false;
                    leaf(c, st, F, w - F, F, h - F, 0, 0, 2);
                    c.clip = true;
                    pose.popPose();
                }
            }
        }

        // Voyants : vert ouvert, blanc fermé, orange verrouillé, rouge scellé
        int col = be.isLockedDown() ? 0xFFFF3030 : be.isLocked() ? 0xFFFFA020 : be.isOpen() ? 0xFF40FF70 : 0xFFE8F4FF;
        float cx = w / 2f;
        box(c.vc, pose, cx - 0.12f, h - F * 0.75f, FN0 - 0.01f, cx + 0.12f, h - F * 0.25f, FN1 + 0.01f, frame, col, LightTexture.FULL_BRIGHT);
        pose.popPose();
        plate(be, partial, pose, buffers, r, u, n);
    }

    /** Débris calcinés au pied d'une porte détruite (plaques tordues posées au sol, dans le passage). */
    private static void debris(PressureDoorBlockEntity be, PoseStack pose, MultiBufferSource buffers, int w, int h) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        TextureAtlasSprite sp = sprite("door_frame_dark");
        int n = Math.min(10, 2 + w);
        long seed = be.getBlockPos().asLong() * 31 + 7;
        for (int i = 0; i < n; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float x = 0.3f + (w - 0.6f) * ((seed >>> 20 & 1023) / 1023f), z = 0.15f + 0.7f * ((seed >>> 40 & 1023) / 1023f);
            float sx = 0.25f + 0.35f * ((seed >>> 8 & 255) / 255f), sz = 0.15f + 0.3f * ((seed >>> 30 & 255) / 255f);
            pose.pushPose();
            pose.translate(x, 0.01f, z);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((seed >>> 50 & 255) * 1.4f));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(((seed >>> 12 & 31) - 16) * 0.8f));
            box(vc, pose, -sx / 2, 0, -sz / 2, sx / 2, 0.06f, sz / 2, sp, 0xFF3A3430, light(be, Math.round(x), 0));
            pose.popPose();
        }
    }

    /** Plaque de nom / fonction, sur le mur à côté de la porte, au-dessus, ou sur le battant ; lisible des deux côtés. */
    private static void plate(PressureDoorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, Direction r, Direction u, Direction n) {
        fr.wecraft.rebirth.sign.SignData d = be.plate();
        if (d == null) return;
        int w = be.width(), h = be.height();
        float W = 0.78f, H = fr.wecraft.rebirth.client.sign.SignPainter.height(d);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Matrix4f(r.getStepX(), r.getStepY(), r.getStepZ(), 0, u.getStepX(), u.getStepY(), u.getStepZ(), 0,
                n.getStepX(), n.getStepY(), n.getStepZ(), 0, 0, 0, 0, 1));
        pose.translate(-0.5, -0.5, -0.5);
        if (d.side == 3) { if (!be.breached()) for (int side = 0; side < 2; side++) onLeaf(be, d, side == 1, be.progress(partial), w, h, W, H, pose, buffers); pose.popPose(); return; }
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            if (side == 1) { pose.translate(w / 2f, 0, 0.5f); pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180)); pose.translate(-w / 2f, 0, -0.5f); }
            float[] at = plateSpot(be, d.side, side == 1, w, h, W, H, r, u, side == 0 ? n : n.getOpposite());
            pose.translate(at[0], at[1], at[2]);
            fr.wecraft.rebirth.client.sign.SignPainter.draw(pose, buffers, d, W, H, (int) at[3]);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Plaque vissée sur le battant : à hauteur des yeux, au milieu (battant de droite s'il y en a deux) ; elle bouge avec lui. */
    private static void onLeaf(PressureDoorBlockEntity be, fr.wecraft.rebirth.sign.SignData d, boolean back, float p, int w, int h, float W, float H, PoseStack pose, MultiBufferSource buffers) {
        DoorStyle st = be.style();
        float y = Math.min(1.5f, h - 0.42f), x, z0, z1, room, dx = 0, dy = 0, tilt = 0;
        var nd = be.ntm();
        pose.pushPose();
        if (nd != null) {
            var leaf = fr.wecraft.rebirth.client.ntm.NtmDoorRenderer.leaf(nd, w, w / 2f + 0.01f, y);
            // deux battants : le bord du premier passe au milieu de la porte
            if (leaf == null || leaf.x1() - leaf.x0() < w * 0.62f) { var r = fr.wecraft.rebirth.client.ntm.NtmDoorRenderer.leaf(nd, w, w * (back ? 0.27f : 0.73f), y); if (r != null) leaf = r; }
            if (leaf == null) { pose.popPose(); return; }
            fr.wecraft.rebirth.client.ntm.NtmDoorRenderer.follow(nd, w, leaf.group(), p, pose);
            x = (leaf.x0() + leaf.x1()) / 2; z0 = leaf.z0(); z1 = leaf.z1(); room = leaf.x1() - leaf.x0();
        } else {
            float F = Math.min(st.framepx * PX, Math.min(w, h) * 0.2f);
            boolean split = st.mode == DoorStyle.Mode.SPLIT && !(w < 2 && st.glass == DoorStyle.Glass.NONE);
            boolean up = st.mode == DoorStyle.Mode.UP || st.mode == DoorStyle.Mode.SPLIT && !split;
            z0 = PN0; z1 = PN1;
            float x0 = split && !back ? w / 2f : F, x1 = split && back ? w / 2f : w - F, y0 = F, y1 = h - F;
            if (st.mode == DoorStyle.Mode.JAW) { if (y >= h / 2f) y0 = h / 2f; else y1 = h / 2f; dy = (y >= h / 2f ? 1 : -1) * p * (h / 2f - F); }
            else if (split) dx = (back ? -1 : 1) * p * (w / 2f - F);
            else if (up) dy = p * (h - 2 * F);
            else if (st.mode == DoorStyle.Mode.SIDE) dx = p * (w - 2 * F);
            else tilt = p * 100f;
            // sous la vitre quand elle est à hauteur des yeux
            float[] win = window(st, x0, x1, y0, y1, split ? back ? 1 : -1 : st.mode == DoorStyle.Mode.SIDE ? -1 : st.mode == DoorStyle.Mode.JAW ? y0 > F ? -2 : 2 : up ? -2 : 2);
            if (win != null && win[1] - win[0] > (x1 - x0) * 0.25f && y + H / 2 > win[2] && y - H / 2 < win[3]) y = Math.max(y0 + H, win[2] - H / 2 - 0.08f);
            x = (x0 + x1) / 2; room = x1 - x0;
            float hw = Math.min(W, room * 0.86f) / 2;
            // le battant rentre dans le cadre : la plaque disparaît avec lui
            if (tilt == 0 && (x + dx + hw > w - F * 0.4f || x + dx - hw < F * 0.4f || y + dy + H / 2 > h - F * 0.4f || y + dy - H / 2 < F * 0.4f)) { pose.popPose(); return; }
            if (tilt > 0) { pose.translate(0, F, 0.5f); pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(tilt)); pose.translate(0, -F, -0.5f); }
            pose.translate(dx, dy, 0);
        }
        float k = Math.min(1, room * 0.86f / W);
        if (back) { pose.translate(w / 2f, 0, 0.5f); pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180)); pose.translate(-w / 2f, 0, -0.5f); }
        pose.translate((back ? w - x : x) - W * k / 2, y - H * k / 2, (back ? 1 - z0 : z1) + 0.012f);
        pose.scale(k, k, 1);
        fr.wecraft.rebirth.client.sign.SignPainter.draw(pose, buffers, d, W, H, light(be, (int) Math.floor(Math.max(0, Math.min(w - 0.01f, x))), 1));
        pose.popPose();
    }

    /**
     * Emplacement de la plaque sur une face de la porte {x, y, z, lumière}. Le mur n'est pas toujours au ras du cadre : on
     * avance jusqu'à sa surface (trois blocs au plus), sinon la plaque restait noyée dedans. Sans mur du côté choisi, elle
     * passe de l'autre côté, puis au-dessus, puis sur le linteau de la porte.
     */
    private static float[] plateSpot(PressureDoorBlockEntity be, int want, boolean back, int w, int h, float W, float H, Direction r, Direction u, Direction out) {
        var l = be.getLevel();
        int[] order = want == 2 ? new int[]{2, 0, 1} : want == 1 ? new int[]{1, 0, 2} : new int[]{0, 1, 2};
        for (int side : order) {
            float x = side == 0 ? w + 0.1f : side == 1 ? -0.1f - W : w / 2f - W / 2f, y = side == 2 ? h + 0.1f : Math.min(1.45f, h - H - 0.1f);
            // case du monde derrière le centre de la plaque (repère de la face avant)
            float mx = x + W / 2f, my = y + H / 2f;
            int bx = (int) Math.floor(back ? w - mx : mx), by = (int) Math.floor(my);
            var pos = be.getBlockPos().relative(r, bx).relative(u, by);
            if (l == null) return new float[]{x, y, 1.012f, LightTexture.FULL_BRIGHT};
            int k = 0;
            while (k < 3 && wall(l, pos.relative(out, k + 1))) k++;
            if (k >= 3 || !wall(l, pos.relative(out, k))) continue;
            return new float[]{x, y, k + 1.012f, LevelRenderer.getLightColor(l, pos.relative(out, k + 1))};
        }
        return new float[]{w / 2f - W / 2f, h - H - 0.06f, 1.03f, l == null ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(l, be.getBlockPos().relative(u, h - 1).relative(out))};
    }

    private static boolean wall(net.minecraft.world.level.Level l, net.minecraft.core.BlockPos p) {
        var s = l.getBlockState(p);
        return !(l.getBlockEntity(p) instanceof PressureDoorBlockEntity) && s.isCollisionShapeFullBlock(l, p);
    }

    /**
     * Un battant fermé en [x0,x1]×[y0,y1], décalé de (dx,dy). edge : bord qui reçoit le joint
     * (1 droite, -1 gauche, 2 haut, -2 bas).
     */
    private void leaf(Ctx c, DoorStyle st, float x0, float x1, float y0, float y1, float dx, float dy, int edge) {
        TextureAtlasSprite panel = sprite(st.panel);
        float lw = x1 - x0, lh = y1 - y0, d = 0.35f * PX;
        // Vitrage : rectangle [wa,wb]×[wy0,wy1] (repère du battant) découpé dans le panneau, vraiment transparent
        float[] win = window(st, x0, x1, y0, y1, edge);
        if (win == null) part(c, x0 + dx, x1 + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy);
        else {
            float a = win[0], b = win[1], wy0 = win[2], wy1 = win[3];
            part(c, x0 + dx, a + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy);
            part(c, b + dx, x1 + dx, y0 + dy, y1 + dy, PN0, PN1, panel, dx, dy);
            part(c, a + dx, b + dx, y0 + dy, wy0 + dy, PN0, PN1, panel, dx, dy);
            part(c, a + dx, b + dx, wy1 + dy, y1 + dy, PN0, PN1, panel, dx, dy);
        }
        // Joint caoutchouc sur le bord de rencontre
        TextureAtlasSprite seal = sprite("door_seal");
        float t = 1.5f * PX;
        switch (edge) {
            case 1 -> part(c, x1 - t + dx, x1 + dx, y0 + dy, y1 + dy, PN0 - d, PN1 + d, seal, 0, 0);
            case -1 -> part(c, x0 + dx, x0 + t + dx, y0 + dy, y1 + dy, PN0 - d, PN1 + d, seal, 0, 0);
            case 2 -> part(c, x0 + dx, x1 + dx, y1 - t + dy, y1 + dy, PN0 - d, PN1 + d, seal, 0, 0);
            case -2 -> part(c, x0 + dx, x1 + dx, y0 + dy, y0 + t + dy, PN0 - d, PN1 + d, seal, 0, 0);
            default -> { }
        }
        // Bandes de danger le long de la mâchoire / au pied
        if (st.hazard && (st.mode == DoorStyle.Mode.JAW || st.mode == DoorStyle.Mode.SPLIT)) {
            TextureAtlasSprite hz = sprite("door_hazard");
            float bh = Math.min(0.5f, lh * 0.18f);
            if (st.mode == DoorStyle.Mode.JAW) {
                float yb = edge == 2 ? y1 - t - bh : y0 + t;
                part(c, x0 + dx, x1 + dx, yb + dy, yb + bh + dy, PN0 - 0.2f * PX, PN1 + 0.2f * PX, hz, dx, dy);
            } else part(c, x0 + dx, x1 + dx, y0 + dy, y0 + bh + dy, PN0 - 0.2f * PX, PN1 + 0.2f * PX, hz, dx, dy);
        }
        // Bande peinte horizontale
        if (st.stripe != null && st.glass != DoorStyle.Glass.FULL && !(st.mode == DoorStyle.Mode.JAW && lh < 1.5f)) {
            float ys = y0 + Math.max(0.35f, lh * 0.38f);
            part(c, x0 + dx, x1 + dx, ys + dy, ys + 2.5f * PX + dy, PN0 - 0.25f * PX, PN1 + 0.25f * PX, sprite(st.stripe), 0, 0);
        }
        // Vitre teintée, encadrement et détails (meneau, barreaux)
        if (win != null) {
            float a = win[0], b = win[1], wy = win[2], wy1 = win[3], e = 1.2f * PX, zm = (PN0 + PN1) / 2;
            TextureAtlasSprite fr = sprite(st.frame), gl = sprite("door_glass");
            VertexConsumer keep = c.vc;
            c.vc = c.glass;
            part(c, a + dx, b + dx, wy + dy, wy1 + dy, zm - 0.4f * PX, zm + 0.4f * PX, gl, 0, 0);
            c.vc = keep;
            part(c, a - e + dx, b + e + dx, wy - e + dy, wy + dy, PN0 - d, PN1 + d, fr, 0, 0);
            part(c, a - e + dx, b + e + dx, wy1 + dy, wy1 + e + dy, PN0 - d, PN1 + d, fr, 0, 0);
            part(c, a - e + dx, a + dx, wy + dy, wy1 + dy, PN0 - d, PN1 + d, fr, 0, 0);
            part(c, b + dx, b + e + dx, wy + dy, wy1 + dy, PN0 - d, PN1 + d, fr, 0, 0);
            if (st.glass == DoorStyle.Glass.FULL && wy1 - wy > 1.2f) {
                float my = wy + (wy1 - wy) * 0.42f;     // meneau horizontal (barre d'appui)
                part(c, a + dx, b + dx, my + dy, my + 1.5f * PX + dy, PN0 - d, PN1 + d, fr, 0, 0);
            }
            if (st.glass == DoorStyle.Glass.BARS) {
                for (float x = a + 0.18f; x < b - 0.05f; x += 0.25f)
                    part(c, x + dx, x + 1.6f * PX + dx, wy + dy, wy1 + dy, PN0 - 0.6f * PX, PN1 + 0.6f * PX, fr, 0, 0);
            }
        }
        // Poignée jaune (rideau de service)
        if (st.handle) {
            float hw = Math.min(lw * 0.5f, 0.6f), cx = (x0 + x1) / 2, hy = y0 + Math.min(0.3f, lh * 0.25f);
            part(c, cx - hw / 2 + dx, cx + hw / 2 + dx, hy + dy, hy + 2 * PX + dy, PN0 - PX, PN1 + PX, sprite("door_handle"), 0, 0);
        }
    }

    /** Emplacement de la vitre dans un battant, selon le style ; null si pas de vitre. */
    private static float[] window(DoorStyle st, float x0, float x1, float y0, float y1, int edge) {
        float lw = x1 - x0, lh = y1 - y0;
        switch (st.glass) {
            case PORTHOLE -> {
                if (lh < 1.2f) return null;
                float ww = Math.min(lw * 0.5f, 0.75f), wh = Math.min(lh * 0.28f, 1f);
                float cx = edge == 1 ? x1 - lw * 0.42f : edge == -1 && st.mode == DoorStyle.Mode.SPLIT ? x0 + lw * 0.42f : (x0 + x1) / 2;
                float wy = y0 + lh * 0.58f;
                return new float[]{cx - ww / 2, cx + ww / 2, wy, wy + wh};
            }
            case SLIT -> {
                if (lh < 1.2f) return null;
                float ww = Math.max(3 * PX, Math.min(lw * 0.2f, 0.3f));
                float cx = edge == 1 ? x1 - lw * 0.3f : edge == -1 ? x0 + lw * 0.3f : (x0 + x1) / 2;
                return new float[]{cx - ww / 2, cx + ww / 2, y0 + lh * 0.45f, y0 + lh * 0.88f};
            }
            case BAND -> {
                float bh = Math.max(4 * PX, Math.min(0.6f, lh * 0.14f));
                float wy = y0 + lh * 0.62f;
                return new float[]{x0 + Math.min(0.25f, lw * 0.12f), x1 - Math.min(0.25f, lw * 0.12f), wy, wy + bh};
            }
            case FULL -> {
                float m = Math.min(3 * PX, lw * 0.15f);
                return new float[]{x0 + m, x1 - m, y0 + Math.min(lh * 0.12f, 0.3f), y1 - m};
            }
            case BARS -> {
                if (lh < 1.2f) return null;
                float ww = Math.min(lw * 0.6f, 1.2f), cx = (x0 + x1) / 2;
                return new float[]{cx - ww / 2, cx + ww / 2, y0 + lh * 0.5f, y0 + lh * 0.85f};
            }
            default -> { return null; }
        }
    }

    /**
     * Pavé limité à l'ouverture, découpé pour que la texture se répète bloc par bloc ; (tx,ty) = décalage de la
     * texture (elle glisse avec le battant).
     */
    private void part(Ctx c, float u0, float u1, float v0, float v1, float z0, float z1, TextureAtlasSprite sp, float tx, float ty) {
        float a0 = Math.max(u0, c.F), a1 = Math.min(u1, c.w - c.F), b0 = Math.max(v0, c.F), b1 = Math.min(v1, c.h - c.F);
        if (a1 - a0 < 1e-3 || b1 - b0 < 1e-3) return;
        // découpe sur les bords de tuile de la texture
        for (float x = a0; x < a1 - 1e-4; ) {
            float xe = Math.min(a1, (float) Math.floor(x - tx + 1e-4) + 1 + tx);
            for (float y = b0; y < b1 - 1e-4; ) {
                float ye = Math.min(b1, (float) Math.floor(y - ty + 1e-4) + 1 + ty);
                int lt = light(c.be, (int) Math.floor((x + xe) / 2), (int) Math.floor((y + ye) / 2));
                boxUv(c.vc, c.pose, x, y, z0, xe, ye, z1, sp, x - tx, xe - tx, y - ty, ye - ty, -1, lt);
                y = ye;
            }
            x = xe;
        }
    }

    private static int light(PressureDoorBlockEntity be, int u, int v) {
        if (be.getLevel() == null) return LightTexture.FULL_BRIGHT;
        BlockPos q = be.part(Math.max(0, Math.min(be.width() - 1, u)), Math.max(0, Math.min(be.height() - 1, v)));
        int a = LevelRenderer.getLightColor(be.getLevel(), q.relative(be.normal())), b = LevelRenderer.getLightColor(be.getLevel(), q.relative(be.normal().getOpposite()));
        return Math.max(a & 0xFFFF, b & 0xFFFF) | Math.max(a >>> 16, b >>> 16) << 16;
    }

    static void box(VertexConsumer vc, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp, int color, int light) {
        boxUv(vc, pose, x0, y0, z0, x1, y1, z1, sp, x0, x1, y0, y1, color, light);
    }

    /** Pavé texturé ; (su0..su1, sv0..sv1) = position dans la texture, en blocs (repliée dans [0, 1]). */
    static void boxUv(VertexConsumer vc, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, TextureAtlasSprite sp,
                              float su0, float su1, float sv0, float sv1, int color, int light) {
        float fu = (float) Math.floor(su0 + 1e-4f), fv = (float) Math.floor(sv0 + 1e-4f);
        float ua = sp.getU(Math.max(0, Math.min(1, su0 - fu))), ub = sp.getU(Math.max(0, Math.min(1, su1 - fu))),
              va = sp.getV(Math.max(0, Math.min(1, 1 - (sv1 - fv)))), vb = sp.getV(Math.max(0, Math.min(1, 1 - (sv0 - fv))));
        float eu = sp.getU(Math.min(1, z1 - z0)), e0 = sp.getU0(), ev = sp.getV(Math.min(1, z1 - z0)), f0 = sp.getV0();
        PoseStack.Pose m = pose.last();
        // Face avant (+n) et arrière (-n)
        quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, ua, vb, ub, va, 0, 0, 1, color, light);
        quad(vc, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, ub, vb, ua, va, 0, 0, -1, color, light);
        // Côtés
        quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, e0, vb, eu, va, -1, 0, 0, color, light);
        quad(vc, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, e0, vb, eu, va, 1, 0, 0, color, light);
        quad(vc, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, ua, f0, ub, ev, 0, 1, 0, color, light);
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, ua, f0, ub, ev, 0, -1, 0, color, light);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz, int color, int light) {
        vert(vc, m, ax, ay, az, u0, v0, nx, ny, nz, color, light);
        vert(vc, m, bx, by, bz, u1, v0, nx, ny, nz, color, light);
        vert(vc, m, cx, cy, cz, u1, v1, nx, ny, nz, color, light);
        vert(vc, m, dx, dy, dz, u0, v1, nx, ny, nz, color, light);
    }

    private static void vert(VertexConsumer vc, PoseStack.Pose m, float x, float y, float z, float u, float v, float nx, float ny, float nz, int color, int light) {
        vc.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen(PressureDoorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(PressureDoorBlockEntity be) {
        return be.box().inflate(be.ntm() != null ? 6 : be.plate() != null ? 4 : 1);   // battants 3D et plaques sortent du cadre
    }
}
