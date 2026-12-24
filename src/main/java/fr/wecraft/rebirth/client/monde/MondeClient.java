package fr.wecraft.rebirth.client.monde;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.client.chip.ChipUi;
import fr.wecraft.rebirth.client.ui.Gfx;
import fr.wecraft.rebirth.monde.Bete;
import fr.wecraft.rebirth.monde.Lois;
import fr.wecraft.rebirth.monde.MondePayloads;
import fr.wecraft.rebirth.monde.Mondes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Les mondes vus d'ici : ce qui flotte dans l'air, la brume, les poussées (vent, geyser, tambour, arrachement), la jauge de la loi
 * du lieu et le carton d'arrivée. Les poussées suivent la même horloge que le serveur : rien ne tressaute.
 */
public final class MondeClient {
    private MondeClient() {}

    private static MondePayloads.Jauge jauge = MondePayloads.Jauge.VIDE;
    private static float vue;               // valeur lissée de la jauge
    private static long jaugeAt, arriveeAt = -1, flashAt = -1;
    private static int flashK;
    @Nullable private static Mondes.Monde arrivee;
    @Nullable private static BlockPos aimant, prise;
    private static int fer; private static long priseAt;
    private static final Map<BlockPos, long[]> FACES = new HashMap<>();   // stèle → {face, fin}
    @Nullable private static Mirage mirage; private static int mirageVu;
    private static long sonarAt = -1; private static int sonarR; private static Vec3 sonarO = Vec3.ZERO;

    public static void init(IEventBus mod) {
        mod.addListener((RegisterParticleProvidersEvent e) -> e.registerSpriteSet(fr.wecraft.rebirth.registry.ModParticles.BRIN.get(), s -> { Brin.sprites = s; return (t, l, x, y, z, vx, vy, vz) -> new Brin(l, x, y, z, vx, vy, vz, 0, 0xFFFFFF, 0.06f, 60, false, 1); }));
        mod.addListener((RegisterGuiLayersEvent e) -> { e.registerBelowAll(RebirthMod.id("monde_voile"), (g, d) -> voile(g)); e.registerAboveAll(RebirthMod.id("monde"), (g, d) -> hud(g)); });
        mod.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(fr.wecraft.rebirth.registry.ModEntities.BETE.get(), BeteRenderer::new));
        mod.addListener((net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent e) -> e.register(PlaneteEffects.ID, new PlaneteEffects()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, MondeClient::brume);
        NeoForge.EVENT_BUS.addListener(MondeClient::faces);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
    }
    private static void clear() { jauge = MondePayloads.Jauge.VIDE; arrivee = null; aimant = prise = null; FACES.clear(); mirage = null; sonarAt = -1; }

    /* ==================================================== messages */
    public static void onJauge(MondePayloads.Jauge j) { if (jauge.titre().isEmpty()) vue = j.v(); jauge = j; jaugeAt = System.currentTimeMillis(); }
    /** Captures : sans le carton d'arrivée. */
    public static boolean muet;
    public static void onArrivee(MondePayloads.Arrivee a) { arrivee = Mondes.MONDES.get(a.monde()); arriveeAt = System.currentTimeMillis(); prise = aimant = null; }
    public static void onSignal(MondePayloads.Signal s) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; long t = mc.level.getGameTime();
        switch (s.k()) {
            case "mirage" -> apparaitre(mc);
            case "saisi" -> { prise = s.pos(); priseAt = t; }
            case "libre" -> prise = null;
            case "aimant" -> { aimant = s.n() > 0 ? s.pos() : null; fer = s.n(); }
            case "stele" -> FACES.put(s.pos(), new long[]{s.n(), System.currentTimeMillis() + 420});
            case "sonar" -> { sonarAt = t; sonarR = s.n(); sonarO = mc.player.getEyePosition(); }
            case "rembobine" -> { flashAt = System.currentTimeMillis(); flashK = s.n(); }
            default -> {}
        }
    }

    /* ==================================================== à chaque tick */
    private static void tick() {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.isPaused()) return;
        Mondes.Monde m = Mondes.de(mc.level);
        if (m == null) { if (mirage != null) disparaitre(mc); prise = aimant = null; return; }
        long t = mc.level.getGameTime();
        var env = fr.wecraft.rebirth.network.ClientEnvironment.current(); boolean base = env != null && env.inCompartment();
        if (!base) { air(mc, mc.level, m, t); pousser(mc.player, mc.level, m, t); }
        if (mirage != null) suivre(mc);
        if (sonarAt >= 0) sonar(mc, t);
    }

    /** Forces du lieu sur le joueur : le mouvement est calculé ici, comme tout déplacement du joueur. */
    private static void pousser(LocalPlayer p, ClientLevel l, Mondes.Monde m, long t) {
        if (p.getAbilities().flying || p.isSpectator() || p.isPassenger()) return;
        Vec3 v = p.getDeltaMovement(); Mondes.Cycle c = Mondes.cycle(m.loi); String xs = Mondes.x(l.getBlockState(p.getOnPos()));
        switch (m.loi) {
            case "geysers" -> {
                BlockPos q = p.blockPosition();
                for (int i = 1; i < 22; i++) { BlockState b = l.getBlockState(q.below(i)); if (Mondes.x(b).equals("geyser")) { if (Mondes.souffle(q.below(i), t)) { p.setDeltaMovement(v.x * 0.9, Math.min(1.05, v.y + 0.26), v.z * 0.9); p.resetFallDistance(); } break; } if (!b.getCollisionShape(l, q.below(i)).isEmpty()) break; }
            }
            case "vents" -> { if (c.actif(t) && !Mondes.couvert(l, p) && !(p.isShiftKeyDown() && xs.equals("ancre")) && !Lois.abrite(l, p, t)) { Vec3 w = Mondes.vent(t); double k = (p.isShiftKeyDown() ? 0.5 : 1) * (p.onGround() ? 0.13 : 0.045) * Math.sin(Math.PI * Math.min(1, c.part(t) * 1.2 + 0.1)); p.setDeltaMovement(v.x + w.x * k, v.y + (p.onGround() ? 0.02 : 0.008), v.z + w.z * k); } }
            case "tambour" -> { if (c.avant(t) == 0 && p.onGround()) { if (xs.equals("membrane")) p.setDeltaMovement(v.x * 1.5, 1.28, v.z * 1.5); else if (!p.isShiftKeyDown()) p.setDeltaMovement(v.x, 0.42, v.z); } }
            case "arrachement" -> { if (c.actif(t) && !Lois.tient(l, p) && !fr.wecraft.rebirth.safeline.ClientSafelines.TETHERS.containsKey(p.getId())) { p.setDeltaMovement(v.x * 0.98, Math.min(0.42, v.y + 0.035), v.z * 0.98); p.resetFallDistance(); } }
            case "magnetite" -> { if (aimant != null && fer > 0) { Vec3 d = Vec3.atCenterOf(aimant).subtract(p.position().add(0, 0.9, 0)); double n = d.length(); if (n > 1.7) { double k = Math.min(0.055, 0.011 * fer) * (1 - n / 12) * (p.onGround() ? 1.6 : 0.8); p.setDeltaMovement(v.add(d.scale(Math.max(0, k) / n))); } } }
            case "carnivore" -> { if (prise != null) { if (t - priseAt > 12) { prise = null; break; } Vec3 d = Vec3.atBottomCenterOf(prise).add(0, 1, 0).subtract(p.position()); double n = d.length(); p.setDeltaMovement(d.scale(n > 0.05 ? 0.42 : 0).multiply(1, 0.8, 1).add(v.x * 0.35, Math.min(0, v.y) * 0.2, v.z * 0.35)); } }
            case "sables" -> { if (Minecraft.getInstance().options.keyJump.isDown() && Mondes.x(l.getBlockState(p.blockPosition())).equals("fluide")) p.setDeltaMovement(v.x, Math.max(v.y, p.getGravity() + 0.11), v.z); }
            default -> {}
        }
    }

    /* ==================================================== l'air du lieu */
    private static int clair(Mondes.Monde m) { return Integer.parseInt(m.blocs.get(0).c2.substring(1), 16); }
    private static void air(Minecraft mc, ClientLevel l, Mondes.Monde m, long t) {
        if (Brin.sprites == null) return;
        int reg = mc.options.particles().get().getId(); if (reg == 2) return;
        RandomSource r = l.random; Mondes.Cycle c = Mondes.cycle(m.loi); boolean on = c != null && c.actif(t); double q = reg == 1 ? 0.5 : 1;
        switch (m.brins) {
            case "poussiere" -> semer(mc, l, 3 * q, 14, 0, clair(m), 0.07f, 0.05, -0.002, 0.02, false, 0.7f, 70);
            case "pollen" -> semer(mc, l, 2.5 * q, 13, 0, 0xFFE9A6, 0.055f, 0.012, 0.004, 0.006, true, 0.8f, 90);
            case "lucioles" -> semer(mc, l, 1.4 * q, 15, 4, m.loi.equals("nuit") ? 0x6AFFEA : 0x8FE8FF, 0.075f, 0.008, 0.006, 0.012, true, 0.95f, 70);
            case "spores" -> semer(mc, l, 4 * q, 13, 6, 0xFFB4DC, 0.07f, 0.01, -0.008, 0.01, false, 0.8f, 100);
            case "eclat" -> semer(mc, l, (on ? 12 : 1.6) * q, 16, 4, 0xFFFFFF, on ? 0.16f : 0.08f, 0, 0, 0, true, 0.9f, 24);
            case "braises" -> { semer(mc, l, 3 * q, 14, 0, 0xFF8A30, 0.065f, 0.012, 0.035, 0.015, true, 0.95f, 60); semer(mc, l, 1 * q, 15, 7, 0x3A2420, 0.8f, 0.02, 0.015, 0.005, false, 0.22f, 100); }
            case "cendres" -> semer(mc, l, (on ? 2 : 9) * q, 15, on ? 2 : 1, on ? 0xE0F4FF : 0xA8A4B0, on ? 0.09f : 0.075f, on ? 0.004 : 0.05, on ? 0.01 : -0.055, 0.01, on, 0.85f, 90);
            case "neige" -> semer(mc, l, 8 * q, 15, 1, 0xF4FBFF, 0.07f, 0.03, -0.06, 0.012, false, 0.9f, 90);
            case "embruns" -> semer(mc, l, 2.5 * q, 14, 0, 0xE8F8FF, 0.05f, 0.045, -0.006, 0.01, false, 0.7f, 50);
            case "bulles" -> semer(mc, l, 2.2 * q, 13, 5, 0xD8E6FF, 0.10f, 0.008, 0.028, 0.008, false, 0.7f, 90);
            case "nuees" -> { semer(mc, l, 0.9 * q, 20, 7, 0xFFF0D8, 1.7f, 0.05, 0, 0.004, false, 0.26f, 140); if (on) semer(mc, l, 46 * q, 15, 3, 0xDDFBFF, 0.13f, 0.03, -0.95, 0.03, true, 0.95f, 24); }
            case "acide" -> semer(mc, l, 7 * q, 14, 3, 0xF2EE7A, 0.06f, 0.02, -0.34, 0.01, false, 0.7f, 40);
            case "flottant" -> semer(mc, l, 3.4 * q, 14, 0, clair(m), 0.09f, 0.004, (1 - Mondes.maree(t)) * 0.075, 0.004, false, 0.9f, 70);
            case "etincelles" -> { semer(mc, l, 1.4 * q, 13, 4, 0xFFF2A0, 0.075f, 0.01, 0.012, 0.03, true, 1f, 16); semer(mc, l, 2 * q, 14, 0, clair(m), 0.05f, 0.05, 0, 0.01, false, 0.6f, 60); }
            case "souffle" -> semer(mc, l, 0.8 * q, 13, 7, 0xF0C8C0, 0.9f, 0.004, 0.02 * Math.sin(t * 0.03) + 0.012, 0.004, false, 0.18f, 110);
            case "vent" -> vent(mc, l, m, r, c, t, q);
            case "secondes" -> semer(mc, l, 2.4 * q, 13, 4, 0xDCC8FF, 0.07f, 0, c.annonce(t) ? -0.09 : 0.012, 0, true, 0.9f, 60);
            case "limaille" -> semer(mc, l, 3 * q, 13, 3, 0x6A6A80, 0.06f, 0.012, 0.004, 0.012, false, 0.95f, 60);
            case "suie" -> semer(mc, l, 7 * q, 14, 1, 0x26222A, 0.075f, 0.02, -0.03, 0.012, false, 0.95f, 80);
            case "montant" -> semer(mc, l, (on ? 34 : 3) * q, 15, on ? 0 : 3, on ? clair(m) : 0xFFB090, on ? 0.14f : 0.08f, 0.004, on ? 0.6 : 0.05, 0.004, !on, 0.95f, on ? 40 : 80);
            case "vapeur" -> semer(mc, l, 2.2 * q, 12, 7, 0xE8F2F2, 1.5f, 0.012, 0.012, 0.004, false, 0.24f, 110);
            default -> {}
        }
        if (m.loi.equals("enclume") && mc.player.getY() < 150) semer(mc, l, 4 * q, 14, 1, 0xC8C8D4, 0.08f, 0.01, -0.05, 0.01, false, 0.9f, 80);
        if (m.loi.equals("terminateur") && on) semer(mc, l, 14 * q, 15, 4, 0xFFB060, 0.10f, 0.08, -0.05, 0.02, true, 0.9f, 30);
    }

    /** n brins par tick en moyenne, dans un rayon r autour des yeux. */
    private static void semer(Minecraft mc, ClientLevel l, double n, double r, int forme, int col, float taille, double derive, double vy, double agite, boolean luit, float alpha, int vie) {
        RandomSource q = l.random; int k = (int) n + (q.nextDouble() < n - (int) n ? 1 : 0); Vec3 e = mc.gameRenderer.getMainCamera().getPosition();
        double a = l.getGameTime() * 0.0004;
        for (int i = 0; i < k; i++) {
            double x = e.x + (q.nextDouble() * 2 - 1) * r, z = e.z + (q.nextDouble() * 2 - 1) * r, y = e.y + (q.nextDouble() * 2 - 1) * r * 0.7 + (vy < -0.2 ? 7 : 0);
            BlockPos b = BlockPos.containing(x, y, z); if (!l.getBlockState(b).isAir()) continue;
            if (vy < -0.02 && l.getHeight(Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()) > b.getY()) continue;   // pas de pluie sous un toit
            mc.particleEngine.add(new Brin(l, x, y, z, Math.cos(a) * derive + q.nextGaussian() * agite, vy + q.nextGaussian() * agite * 0.5, Math.sin(a) * derive + q.nextGaussian() * agite, forme, col, taille * (0.75f + q.nextFloat() * 0.6f), (int) (vie * (0.7 + q.nextDouble() * 0.6)), luit, alpha));
        }
    }
    private static void vent(Minecraft mc, ClientLevel l, Mondes.Monde m, RandomSource r, Mondes.Cycle c, long t, double q) {
        Vec3 w = Mondes.vent(t), e = mc.gameRenderer.getMainCamera().getPosition(); boolean on = c.actif(t); double n = (on ? 26 : c.annonce(t) ? 5 : 1.6) * q, v = on ? 1.0 : 0.16;
        for (int i = 0; i < n; i++) { double x = e.x + (r.nextDouble() * 2 - 1) * 13 - w.x * (on ? 6 : 0), y = e.y + (r.nextDouble() * 2 - 1) * 6, z = e.z + (r.nextDouble() * 2 - 1) * 13 - w.z * (on ? 6 : 0); if (!l.getBlockState(BlockPos.containing(x, y, z)).isAir()) continue; mc.particleEngine.add(new Brin(l, x, y, z, w.x * v, r.nextGaussian() * 0.01, w.z * v, on && i % 3 > 0 ? 8 : 0, clair(m), on ? 0.13f : 0.06f, on ? 16 : 60, false, 0.75f)); }
        if (on && t % 12 == 0) mc.player.playSound(SoundEvents.ELYTRA_FLYING, 0.5f, 0.8f);
    }

    /** Jusqu'où l'on voit. */
    private static void brume(ViewportEvent.RenderFog e) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || e.getType() != net.minecraft.world.level.material.FogType.NONE) return;
        Mondes.Monde m = Mondes.de(mc.level); if (m == null) return;
        float far = mc.gameRenderer.getRenderDistance(), end; long t = mc.level.getGameTime(); Mondes.Cycle c = Mondes.cycle(m.loi); double y = mc.gameRenderer.getMainCamera().getPosition().y;
        switch (m.loi) {
            case "vapeur" -> end = sonarAt >= 0 && t - sonarAt < 60 ? 26 : 15; case "minuit" -> end = c.actif(t) ? 110 : 34 + 26 * (float) Math.sin(t * 0.0017); case "silence" -> end = 130; case "pluie_verre" -> end = c.actif(t) ? 48 : 170; case "carbone" -> end = 110; case "enclume" -> end = y < 150 ? 58 : 180;
            case "chair" -> end = 130; case "hydrogene" -> end = 140; case "carnivore" -> end = 105; case "nuit" -> end = 84; case "radiation" -> end = 110; case "mycelium" -> end = 130; case "croute" -> end = 120; case "arrachement" -> end = 170; case "ombre" -> end = 1000; default -> end = far * 0.92f;
        }
        end = Math.min(end, far * (m.loi.equals("ombre") ? 1.3f : 0.95f)); boolean ciel = e.getMode() == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_SKY;
        if (ciel && end > 100) return;
        e.setNearPlaneDistance(ciel ? 0 : end * (end < 60 ? 0.12f : 0.42f)); e.setFarPlaneDistance(end); e.setCanceled(true);
    }

    /* ==================================================== mirage d'un équipier */
    private static final class Mirage extends RemotePlayer {
        final PlayerInfo source; int age;
        Mirage(ClientLevel l, PlayerInfo s) { super(l, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "?")); source = s; }
        @Override public PlayerSkin getSkin() { return source == null ? super.getSkin() : source.getSkin(); }
        @Override public boolean shouldShowName() { return false; }
        @Override public boolean isPushable() { return false; }
    }
    private static void apparaitre(Minecraft mc) {
        if (mirage != null || mc.getConnection() == null) return;
        List<PlayerInfo> l = new ArrayList<>(mc.getConnection().getOnlinePlayers()); if (l.isEmpty()) return;
        double a = Math.toRadians(mc.player.getYRot() + 90 + (mc.level.random.nextBoolean() ? 1 : -1) * (28 + mc.level.random.nextInt(30))), d = 20 + mc.level.random.nextInt(9); int x = Mth.floor(mc.player.getX() + Math.cos(a) * d), z = Mth.floor(mc.player.getZ() + Math.sin(a) * d);
        int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); if (Math.abs(y - mc.player.getY()) > 8) return;
        mirage = new Mirage(mc.level, l.get(mc.level.random.nextInt(l.size()))); mirage.setId(-77_000 - mc.level.random.nextInt(1000)); mirage.moveTo(x + 0.5, y, z + 0.5, 0, 0); mirage.setYBodyRot(0); mirageVu = 0;
        mc.level.addEntity(mirage);
    }
    private static void suivre(Minecraft mc) {
        Vec3 d = mc.player.getEyePosition().subtract(mirage.getEyePosition()); float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); mirage.setYRot(y); mirage.yHeadRot = y; mirage.yBodyRot = y; mirage.yRotO = y; mirage.yHeadRotO = y; mirage.yBodyRotO = y;
        double vu = mc.player.getLookAngle().dot(d.normalize().scale(-1)); if (vu > 0.985) mirageVu++;
        if (++mirage.age > 160 || mirageVu > 14 || d.lengthSqr() < 90) disparaitre(mc);
    }
    private static void disparaitre(Minecraft mc) {
        if (mc.level != null && Brin.sprites != null) for (int i = 0; i < 40; i++) mc.particleEngine.add(new Brin(mc.level, mirage.getX() + mc.level.random.nextGaussian() * 0.3, mirage.getY() + mc.level.random.nextDouble() * 1.8, mirage.getZ() + mc.level.random.nextGaussian() * 0.3, 0.02, 0.01, 0, 0, 0xD98552, 0.09f, 40, false, 0.9f));
        if (mc.level != null) mc.level.removeEntity(mirage.getId(), Entity.RemovalReason.DISCARDED); mirage = null;
    }

    /* ==================================================== sonar */
    private static void sonar(Minecraft mc, long t) {
        long a = t - sonarAt; if (a > 80 || Brin.sprites == null) { sonarAt = -1; return; }
        double r = a * (sonarR / 26.0); RandomSource q = mc.level.random;
        if (r < sonarR) for (int i = 0; i < 26; i++) { double k = q.nextDouble() * 6.283, x = sonarO.x + Math.cos(k) * r, z = sonarO.z + Math.sin(k) * r; int h = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)); if (Math.abs(h - sonarO.y) < 14) mc.particleEngine.add(new Brin(mc.level, x, h + 0.15, z, 0, 0.004, 0, 0, 0x9FF6FF, 0.09f, 16, true, 0.9f)); }
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Bete || e instanceof net.minecraft.world.entity.player.Player) || e == mc.player || e.position().distanceTo(sonarO) > Math.min(r, sonarR) || a % 3 != 0) continue;
            var b = e.getBoundingBox(); int col = e instanceof Bete w && (w.espece().conduite.equals("ecouteur") || w.humeur() == 2) ? 0xFF7A6A : 0x9FF6FF;
            for (int i = 0; i < 16; i++) { double x = q.nextDouble(), y = q.nextDouble(), z = q.nextDouble(); int f = q.nextInt(3); if (f == 0) x = Math.round(x); else if (f == 1) y = Math.round(y); else z = Math.round(z); mc.particleEngine.add(new Brin(mc.level, Mth.lerp(x, b.minX, b.maxX), Mth.lerp(y, b.minY, b.maxY), Mth.lerp(z, b.minZ, b.maxZ), 0, 0, 0, 4, col, 0.06f, 12, true, 0.95f)); }
        }
    }

    /* ==================================================== faces de stèle */
    private static void faces(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || FACES.isEmpty()) return;
        long now = System.currentTimeMillis(); FACES.values().removeIf(v -> v[1] < now); if (FACES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance(); var buf = mc.renderBuffers().bufferSource(); VertexConsumer vc = buf.getBuffer(RenderType.lightning()); Vec3 c = e.getCamera().getPosition(); PoseStack ps = e.getPoseStack();
        for (var x : FACES.entrySet()) {
            Direction d = Direction.from3DDataValue((int) x.getValue()[0]); float k = (x.getValue()[1] - now) / 420f, a = (float) Math.sin(Math.PI * Math.min(1, k * 1.15)); BlockPos p = x.getKey();
            ps.pushPose(); ps.translate(p.getX() - c.x + 0.5, p.getY() - c.y + 0.5, p.getZ() - c.z + 0.5); ps.mulPose(d.getRotation()); var m = ps.last().pose();   // +y : la face
            for (int i = 0; i < 2; i++) { float s = i == 0 ? 0.42f : 0.30f, h = 0.512f + i * 0.004f; int al = (int) ((i == 0 ? 120 : 230) * a); vc.addVertex(m, -s, h, -s).setColor(255, 214, 120, al); vc.addVertex(m, -s, h, s).setColor(255, 214, 120, al); vc.addVertex(m, s, h, s).setColor(255, 214, 120, al); vc.addVertex(m, s, h, -s).setColor(255, 214, 120, al); }
            ps.popPose();
        }
        buf.endBatch(RenderType.lightning());
    }

    /* ==================================================== interface */
    private static boolean cache() { Minecraft mc = Minecraft.getInstance(); return mc.options.hideGui || mc.player == null || mc.level == null || Mondes.de(mc.level) == null || fr.wecraft.rebirth.client.chip.ChipPhotos.shooting(); }

    /** Ce que l'œil subit : éclat, retour en arrière, bords rougis quand la loi s'abat. */
    private static void voile(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return; Mondes.Monde m = Mondes.de(mc.level); if (m == null) return; int W = g.guiWidth(), H = g.guiHeight(); long t = mc.level.getGameTime();
        if (m.loi.equals("miroirs") && Mondes.cycle("miroirs").actif(t)) { float k = Mondes.cycle("miroirs").part(t), a = Math.min(1, Math.min(k * 9, (1 - k) * 5)) * (Mondes.couvert(mc.level, mc.player) ? 0.16f : 0.62f * Math.max(0.25f, 1 - Math.max(0, mc.player.getXRot()) / 70f)); g.fill(0, 0, W, H, (int) (a * 255) << 24 | 0xFFFBF0); }
        long f = System.currentTimeMillis() - flashAt; if (flashAt > 0 && f < 700) { float a = 1 - f / 700f; g.fill(0, 0, W, H, (int) (a * 150) << 24 | (flashK == 1 ? 0xFFB4DC : 0xD8C8FF)); for (int i = 0; i < 7; i++) { int y = (int) ((i * 97 + f * 0.9) % H); g.fill(0, y, W, y + 1, (int) (a * 200) << 24 | 0xFFFFFF); } }
        if (jauge.alerte() == 2 && jauge.couleur() == 0xFFFF5B5B) { float p = 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() * 0.007); int n = H / 7; for (int i = 0; i < n; i += 2) { int c = (int) (70 * p * (1 - i / (float) n)) << 24 | 0xFF3A2A; g.fill(0, i, W, i + 2, c); g.fill(0, H - i - 2, W, H - i, c); } }
    }

    private static void hud(GuiGraphics g) {
        if (cache()) return; int W = g.guiWidth(), H = g.guiHeight();
        carton(g, W, H);
        if (jauge.titre().isEmpty() || System.currentTimeMillis() - jaugeAt > 6000) return;
        vue += (jauge.v() - vue) * 0.18f;
        int w = 176, x = Math.max(6, Math.min((W - w) / 2, W - 176 - w)), y = 5, h = 27, c = jauge.couleur(); boolean vif = jauge.alerte() > 0; float p = vif ? 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() * (jauge.alerte() == 2 ? 0.012 : 0.007)) : 1;
        if (vif) Gfx.glow(g, x, y, w, h, 7, Gfx.a(c, 0.32f * p), 6);
        Gfx.roundRect(g, x, y, w, h, 7, 0xB00B151B, 0xA0060C10); Gfx.roundStroke(g, x, y, w, h, 7, ChipUi.hair(), vif ? Gfx.a(c, 0.35f + 0.65f * p) : 0x40BFE4EC);
        ChipUi.caps(g, jauge.titre(), x + 9, y + 5, c);
        // barre fine : douze crans, comme les ailes du bas
        int n = 12; float bx = x + 9, bw = w - 18, cw = (bw - (n - 1) * 1.6f) / n, by = y + 13.5f;
        for (int i = 0; i < n; i++) { float k = Math.max(0, Math.min(1, vue * n - i)), X = bx + i * (cw + 1.6f); Gfx.para(g, X, by, cw, 2.6f, 0.9f, 0x38BFE4EC, 0x28BFE4EC); if (k > 0.02f) Gfx.para(g, X, by, cw * k, 2.6f, 0.9f * k, Gfx.mix(c, 0xFFFFFFFF, 0.2f), c); }
        ChipUi.small(g, ChipUi.trimSmall(jauge.texte(), w - 18), x + 9, y + 19, 0xFFD6E4E9);
    }

    /** Carton d'arrivée : le nom du monde, sa loi, comment y survivre. */
    private static void carton(GuiGraphics g, int W, int H) {
        if (arrivee == null || muet) return; float s = (System.currentTimeMillis() - arriveeAt) / 1000f; if (s > 13) { arrivee = null; return; }
        float a = Math.min(1, Math.min((s - 0.6f) / 0.9f, (13 - s) / 1.2f)); if (a <= 0.02f) return;
        int x = Math.max(18, W / 14), w = Math.min(250, W - 2 * x), y = H / 4; float gl = (1 - Math.min(1, (s - 0.6f) / 0.9f)) * -14; g.pose().pushPose(); g.pose().translate(gl, 0, 0);
        List<net.minecraft.util.FormattedCharSequence> l1 = ChipUi.wrap(arrivee.texte, w), l2 = ChipUi.wrap(arrivee.conseil, w); int h = 46 + l1.size() * 10 + 16 + l2.size() * 10 + 8;
        int F = x + w + 8; Gfx.quad(g, x - 14, y - 10, F, y - 10, F, y + h, x - 14, y + h, Gfx.a(0xD0060C10, a), Gfx.a(0xA8060C10, a), Gfx.a(0xA8060C10, a), Gfx.a(0xD0060C10, a)); Gfx.quad(g, F, y - 10, F + 60, y - 10, F + 60, y + h, F, y + h, Gfx.a(0xA8060C10, a), Gfx.a(0x00060C10, a), Gfx.a(0x00060C10, a), Gfx.a(0xA8060C10, a));
        Gfx.line(g, x - 7, y - 2, x - 7, y - 2 + (h - 8) * Math.min(1, (s - 0.6f) / 1.4f), 2 * ChipUi.hair(), Gfx.a(ChipUi.CY, a), Gfx.a(ChipUi.CY, a * 0.2f));
        ChipUi.caps(g, arrivee.planete, x, y, Gfx.a(0xFF9FC4CE, a)); ChipUi.bold(g, arrivee.titre, x, y + 11, 2.5f, Gfx.a(0xFFFFFFFF, a)); int yy = y + 40;
        for (var q : l1) { g.drawString(ChipUi.font(), q, x, yy, Gfx.a(0xFFD6E4E9, Math.max(0.03f, a)), false); yy += 10; }
        yy += 6; ChipUi.caps(g, "Pour y vivre", x, yy, Gfx.a(ChipUi.CY, a)); yy += 10;
        for (var q : l2) { g.drawString(ChipUi.font(), q, x, yy, Gfx.a(0xFFFFFFFF, Math.max(0.03f, a)), false); yy += 10; }
        g.pose().popPose();
    }

    /* ==================================================== sujet d'une photo */
    public record Sujet(String id, String nom, int entite, @Nullable BlockPos pos) {}

    /** Ce que l'on photographie : la bête la plus en vue, sinon la plante ou la roche visée. */
    @Nullable
    public static Sujet sujet(float zoom) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return null;
        Vec3 o = mc.gameRenderer.getMainCamera().getPosition(), v = new Vec3(mc.gameRenderer.getMainCamera().getLookVector()); double lim = Math.cos(Math.toRadians(mc.options.fov().get() * 0.62 / zoom)); Bete best = null; double score = 0;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Bete b) {
            Vec3 d = b.getBoundingBox().getCenter().subtract(o); double n = d.length(), a = d.normalize().dot(v); if (n > 90 || a < lim) continue;
            double t = b.getBbHeight() * Math.max(1, b.getBbWidth()) * zoom / n * (0.4 + 0.6 * (a - lim) / Math.max(1e-4, 1 - lim)); if (t < 0.045 || t < score) continue;
            if (mc.level.clip(new net.minecraft.world.level.ClipContext(o, b.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            score = t; best = b;
        }
        if (best != null) return new Sujet(best.espece().id, best.espece().nom, best.getId(), null);
        var h = mc.level.clip(new net.minecraft.world.level.ClipContext(o, o.add(v.scale(10 * zoom)), net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
        if (h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && mc.level.getBlockState(h.getBlockPos()).getBlock() instanceof Mondes.Vivant b && Mondes.FLORE.containsKey(b.bloc().id)) return new Sujet(b.bloc().id, b.bloc().nom, -1, h.getBlockPos());
        return null;
    }
}
