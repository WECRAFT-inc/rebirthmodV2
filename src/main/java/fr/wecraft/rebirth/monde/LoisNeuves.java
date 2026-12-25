package fr.wecraft.rebirth.monde;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.monde.Lois.Etat;
import fr.wecraft.rebirth.monde.terrain.Planete;
import fr.wecraft.rebirth.suit.Suit;
import fr.wecraft.rebirth.suit.SuitKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static fr.wecraft.rebirth.monde.Lois.BON;
import static fr.wecraft.rebirth.monde.Lois.CALME;
import static fr.wecraft.rebirth.monde.Lois.DANGER;
import static fr.wecraft.rebirth.monde.Lois.VIF;
import static fr.wecraft.rebirth.monde.Lois.borne;
import static fr.wecraft.rebirth.monde.Lois.combi;
import static fr.wecraft.rebirth.monde.Lois.effet;
import static fr.wecraft.rebirth.monde.Lois.exempt;
import static fr.wecraft.rebirth.monde.Lois.jauge;
import static fr.wecraft.rebirth.monde.Lois.mal;
import static fr.wecraft.rebirth.monde.Lois.plusTard;
import static fr.wecraft.rebirth.monde.Lois.sec;
import static fr.wecraft.rebirth.monde.Lois.son;
import static fr.wecraft.rebirth.monde.Lois.use;

/**
 * Les lois des dix derniers mondes : la meute, le rideau du ciel, les bulles d'air, le gaz lourd, l'anneau qui tombe, la résine, la
 * fournaise, la nef qui écoute, le sommeil, et la paix d'Alpha. Même règle que les autres : une annonce, une parade, un conseil.
 */
public final class LoisNeuves {
    private LoisNeuves() {}

    static void loi(ServerPlayer p, ServerLevel l, Mondes.Monde m, Etat s, long t, double pas, String xs) {
        boolean sec = p.tickCount % 20 == 0, demi = p.tickCount % 10 == 0; Mondes.Cycle c = Mondes.cycle(m.loi); BlockPos pied = p.blockPosition();
        switch (m.loi) {
            case "meute" -> meute(p, l, s, t, demi, pied);
            case "aurore" -> {
                boolean toit = Mondes.couvert(l, p); ItemStack ch = p.getItemBySlot(EquipmentSlot.CHEST); boolean pile = EvaSuitItem.isTank(ch);
                if (demi) s.famille = Mondes.proche(l, pied, 3, "voile") != null ? 1 : 0;
                if (c.actif(t)) {
                    if (sec && !toit && !exempt(p)) { if (pile) Suit.setPower(ch, Math.max(0, Suit.power(ch) - 0.05)); if (Suit.lampOn(p)) { Suit.toggleLamp(p); son(p, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.6f); } if (!combi(p)) mal(p, 1); }
                    if (!toit && p.tickCount % 4 == 0) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 3, 0.4, 0.8, 0.4, 0.05);
                    jauge(p, s, "Le rideau passe", 1 - c.part(t), toit ? "Le toit l'arrête" : pile ? "Il boit la batterie : " + Math.round(Suit.power(ch) * 100) + " %" : "Il boit tout ce qui s'allume", toit ? BON : DANGER, 2);
                } else if (c.annonce(t)) { if (sec) son(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 0.5f + (float) (1 - c.avant(t) / 300.0) * 0.6f); jauge(p, s, "Rideau dans " + sec(c.avant(t)), 1 - c.avant(t) / 300.0, "Un toit de pierre, vite", VIF, 1); }
                else if (s.famille == 1) { if (sec && pile) Suit.setPower(ch, Math.min(1, Suit.power(ch) + 0.02)); jauge(p, s, "Cœur du voile", pile ? Suit.power(ch) : 1, pile ? "Il recharge votre combinaison : " + Math.round(Suit.power(ch) * 100) + " %" : "Il rechargerait une combinaison", BON, 0); }
                else jauge(p, s, "Prochain rideau", 1 - c.avant(t) / 4840.0, sec(c.avant(t)), CALME, 0);
            }
            case "bulles_d_air" -> {
                double q = air(l, p.getX(), p.getEyeY(), p.getZ());
                if (q >= 0) {
                    long k = Planete.de(m.id).g.bulleDe(p.getX(), p.getEyeY(), p.getZ()); int n = 0; for (ServerPlayer o : l.players()) if (!o.isSpectator() && Planete.de(m.id).g.bulleDe(o.getX(), o.getEyeY(), o.getZ()) == k) n++;
                    jauge(p, s, "Air de la bulle", q, n <= 3 ? "Elle respire pour trois" + (n > 1 ? " · vous êtes " + n : "") : "Vous êtes " + n + " : elle ne suffira pas", n <= 3 ? BON : q > 0.4 ? VIF : DANGER, n > 3 && q < 0.4 ? 2 : 0);
                } else { if (demi) s.debit = Planete.de(m.id).g.versBulle(p.getX(), p.getEyeY(), p.getZ()); jauge(p, s, "Le vide", 0, s.debit < 900 ? "La bulle la plus proche est à " + Math.round(s.debit) + " m" : "Aucune bulle en vue", s.debit < 40 ? CALME : VIF, 0); }
            }
            case "gaz" -> {
                double h = Mondes.nappe(m.mer, t) - p.getEyeY(); boolean dedans = h > 0;
                s.j = borne(s.j + (dedans ? combi(p) ? 1.0 / 1600 : 1.0 / 160 : -1.0 / 120));
                if (dedans && sec) { use(p, 1.0 / 900); if (s.j > 0.5) effet(p, MobEffects.CONFUSION, 100, 0); }
                if (s.j >= 1 && sec) { effet(p, MobEffects.BLINDNESS, 60, 0); effet(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 3); mal(p, 3); }
                jauge(p, s, dedans ? "Gaz lourd" : s.j > 0.05 ? "Vous reprenez vos esprits" : "La nappe", dedans || s.j > 0.05 ? s.j : borne(1 + h / 22), dedans ? "Montez de " + Math.max(1, Math.round(h + 1)) + " blocs" : "À " + Math.round(-h) + " m sous vous, elle " + (Mondes.nappeMonte(t) ? "monte" : "descend"), dedans ? DANGER : h > -5 && Mondes.nappeMonte(t) ? VIF : CALME, dedans ? 2 : h > -5 && Mondes.nappeMonte(t) ? 1 : 0);
            }
            case "debris" -> {
                boolean toit = Mondes.couvert(l, p);
                if (c.actif(t)) { if (p.tickCount % 13 == 0) debris(l, p); jauge(p, s, "Pluie de l'anneau", 1 - c.part(t), toit ? "À l'abri de la pierre" : "Une arche, un toit de pierre", toit ? BON : DANGER, 2); }
                else if (c.annonce(t)) { if (sec) son(p, SoundEvents.ELDER_GUARDIAN_AMBIENT, 0.5f, 0.5f); jauge(p, s, "Averse dans " + sec(c.avant(t)), 1 - c.avant(t) / 280.0, "Une traînée dans le ciel : trouvez de la pierre", VIF, 1); }
                else jauge(p, s, "Prochaine averse", 1 - c.avant(t) / 4280.0, sec(c.avant(t)), CALME, 0);
            }
            case "resine" -> resine(p, l, s, t, xs, pied);
            case "fournaise" -> {
                boolean ombre = Mondes.couvert(l, p); double k = (ombre ? 1.0 / 1440 : 1.0 / 480) * doublure(p), i = combi(p) ? SuitKind.integrity(p) : 0;
                if (sec) { if (combi(p)) use(p, k * tenue(p)); else { mal(p, 4); if (!exempt(p)) p.setRemainingFireTicks(40); } }
                double min = i / (k * tenue(p)) / 60;
                jauge(p, s, combi(p) ? "Étanchéité" : "Fournaise", i, !combi(p) ? "Quatre cents degrés sans combinaison" : (ombre ? "À l'ombre, elle tient encore " : "En plein soleil, elle tient encore ") + (min < 1.5 ? Math.round(min * 60) + " s" : Math.round(min) + " min"), i > 0.6 ? ombre ? BON : CALME : i > 0.3 ? VIF : DANGER, i <= 0.3 ? 2 : 0);
            }
            case "nef" -> {
                if (p.tickCount % 2 == 0) s.j = borne(s.j + (p.isSprinting() && pas > 0.15 ? 1.0 / 60 : p.isShiftKeyDown() ? -1.0 / 60 : -1.0 / 170) + (parle(p, 400) ? 1.0 / 120 : 0));
                boolean ok = pilier(l, p);
                if (s.saisi > t) { if (p.tickCount % 5 == 0) pic(l, p, ok, p.tickCount % 15 == 0); jauge(p, s, "La voûte tombe", (s.saisi - t) / 120.0, ok ? "Le pilier vous couvre" : "Contre un pilier, vite", ok ? BON : DANGER, 2); }
                else {
                    if (s.j >= 1) { s.saisi = t + 120; s.j = 0.25; son(l, pied, SoundEvents.GLASS_BREAK, 2f, 0.4f); son(l, pied, SoundEvents.WARDEN_SONIC_CHARGE, 1.4f, 1.4f); }
                    else if (s.j > 0.7 && p.tickCount % 24 == 0) son(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.6f + (float) s.j * 0.5f);
                    jauge(p, s, "La voûte écoute", s.j, s.j < 0.3 ? "Marchez, ne courez pas" : s.j < 0.7 ? "La glace vibre : plus doucement" : "Elle chante : arrêtez-vous", s.j < 0.3 ? BON : s.j < 0.7 ? VIF : DANGER, s.j > 0.7 ? 1 : 0);
                }
            }
            case "sommeil" -> {
                if (demi) {
                    boolean voix = l.players().stream().anyMatch(q -> q.distanceToSqr(p) < 400 && parle(q, 2500));
                    if (voix) { if (s.j >= 1) son(p, SoundEvents.BELL_RESONATE, 0.6f, 1.6f); s.j = borne(s.j - 0.25); }
                    else s.j = borne(s.j + (s.immobile > 40 ? 1.5 : 1) * (Mondes.proche(l, pied, 5, "veille") != null ? 0.35 : 1) / 170);
                    if (s.j > 0.55 && l.random.nextInt(18) == 0) son(p, SoundEvents.BEACON_AMBIENT, 0.8f, 0.5f);
                }
                if (s.j >= 1 && sec) { effet(p, MobEffects.BLINDNESS, 60, 0); effet(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 5); if (p.tickCount % 60 == 0) mal(p, 1); }
                jauge(p, s, s.j >= 1 ? "Vous dormez" : "Sommeil", s.j, s.j < 0.25 ? "On vous entend, tout va bien" : s.j < 0.6 ? "Parlez, à n'importe qui" : s.j < 1 ? "Vos paupières tombent : parlez !" : "Une voix à vingt blocs vous réveillera", s.j < 0.25 ? BON : s.j < 0.6 ? VIF : DANGER, s.j > 0.6 ? 2 : 0);
            }
            default -> {}   // Alpha du Centaure : rien à craindre, rien à afficher
        }
    }

    /* ==================================================== la meute */

    /** Vrai si l'on se tient bien au-dessus du terrain : les tours de craie, un mât, un toit. La meute ne grimpe pas. */
    static boolean perche(Entity e) {
        Planete p = Planete.de(e.level()); if (p == null) return false; int h = 0, x = e.getBlockX(), z = e.getBlockZ();
        for (int i = 0; i < 5; i++) h = Math.max(h, p.sol(x + (i == 1 ? 3 : i == 2 ? -3 : 0), z + (i == 3 ? 3 : i == 4 ? -3 : 0), false));
        return e.getY() - h > 4.5;
    }
    static boolean gardee(Level l, BlockPos b) { return Mondes.proche(l, b, 6, "guet") != null; }

    private static void meute(ServerPlayer p, ServerLevel l, Etat s, long t, boolean demi, BlockPos pied) {
        boolean nuit = Mondes.nuit(l);
        if (demi) {
            s.famille = gardee(l, pied) ? 2 : perche(p) ? 1 : 0;
            double v = (p.isSprinting() ? 3 : p.isShiftKeyDown() ? 0.4 : 1) * (p.getHealth() < p.getMaxHealth() * 0.7f ? 1.7 : 1) / 260;
            s.j = borne(s.j + (!nuit ? -1.0 / 60 : s.famille > 0 ? -1.0 / 100 : v));
            if (nuit && s.j > 0.35 && l.random.nextInt(16) == 0) { Vec3 d = Vec3.directionFromRotation(0, l.random.nextFloat() * 360).scale(18); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(l.random.nextBoolean() ? SoundEvents.WOLF_HOWL : SoundEvents.WOLF_GROWL), net.minecraft.sounds.SoundSource.HOSTILE, p.getX() + d.x, p.getY(), p.getZ() + d.z, 1.2f, 0.5f, l.random.nextLong())); }
            if (s.j >= 1 && nuit && s.famille == 0 && !exempt(p) && t > s.repos) { s.repos = t + 1200; s.j = 0.75; int n = 3 + (int) Math.min(3, l.players().stream().filter(q -> q.distanceToSqr(p) < 1600 && !exempt(q)).count()); Bete.lacher(l, "veneur", p, n, 34); son(l, pied, SoundEvents.WOLF_HOWL, 3f, 0.45f); }
        }
        if (demi) s.debit = l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(40), b -> b.espece().conduite.equals("meute")).size();
        boolean la = s.debit > 0; long av = Mondes.avantNuit(l);
        jauge(p, s, !nuit ? "Avant la nuit" : la ? "La meute est là" : "Odeur", !nuit ? 1 - Math.min(1, av / 10000.0) : s.j,
                !nuit ? av < 1800 ? "La nuit tombe dans " + sec(av) + " : trouvez de la hauteur" : sec(av) + " de jour devant vous" : s.famille == 2 ? "La fleur de guet les tient à distance" : s.famille == 1 ? "Ils ne grimpent pas" : la ? "Ne courez pas : hauteur, ou fleur de guet" : s.j < 0.5 ? "Des pas, loin" : "Elle vous a senti",
                !nuit ? av < 1800 ? VIF : CALME : s.famille > 0 ? BON : la || s.j > 0.8 ? DANGER : VIF, nuit && s.famille == 0 && la ? 2 : !nuit && av < 1800 ? 1 : 0);
    }

    /* ==================================================== bulles d'air */

    /** Réserve de chaque bulle : {part restante, dernier relevé}. Trois personnes l'usent aussi vite que ses plantes la refont. */
    private static final Map<Long, double[]> AIR = new HashMap<>();
    /** Air de la bulle en ce point, de 0 à 1 ; −1 hors de toute bulle. */
    public static double air(ServerLevel l, double x, double y, double z) {
        Planete p = Planete.de(l); if (p == null) return -1; long k = p.g.bulleDe(x, y, z); if (k == 0) return -1;
        long t = l.getGameTime(); double[] a = AIR.computeIfAbsent(k, q -> new double[]{1, t}); double dt = t - a[1];
        if (dt >= 20) { int n = 0; for (ServerPlayer o : l.players()) if (!o.isSpectator() && p.g.bulleDe(o.getX(), o.getEyeY(), o.getZ()) == k) n++; a[0] = borne(a[0] + (3 - n) * Math.min(dt, 1200) / 20 / 600); a[1] = t; }
        return a[0];
    }

    /* ==================================================== l'anneau tombe */
    private static void debris(ServerLevel l, ServerPlayer p) {
        var r = l.random; double a = r.nextDouble() * Math.PI * 2, d = r.nextInt(5) == 0 ? r.nextDouble() * 3 : 5 + r.nextDouble() * 24; int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
        if (!l.hasChunk(x >> 4, z >> 4)) return;
        BlockPos b = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        for (ServerPlayer q : l.players()) if (q.distanceToSqr(p) < 25600) PacketDistributor.sendToPlayer(q, new MondePayloads.Signal("meteore", b, 34));
        plusTard(l, 34, () -> impact(l, b));
    }
    private static void impact(ServerLevel l, BlockPos b) {
        Vec3 c = Vec3.atBottomCenterOf(b); var r = l.random;
        l.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.6, c.z, 2, 0.6, 0.3, 0.6, 0); l.sendParticles(ParticleTypes.LAVA, c.x, c.y + 0.4, c.z, 14, 0.7, 0.2, 0.7, 0); l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.4, c.z, 8, 0.8, 0.2, 0.8, 0.02);
        son(l, b, SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 0.7f + r.nextFloat() * 0.3f);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(3.6, 3, 3.6))) if (Math.abs(e.getY() - b.getY()) < 4 && !Mondes.couvert(l, e)) {
            if (e instanceof ServerPlayer o) { mal(o, (float) (12 - 2.4 * Math.sqrt(o.distanceToSqr(c)))); use(o, 0.05); } else e.hurt(l.damageSources().generic(), 8);
            Vec3 k = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.push(k.x * 0.8, 0.45, k.z * 0.8); e.hurtMarked = true;
        }
        // le terrain se vitrifie et garde le métal ; rien de ce que l'équipage a bâti ne bouge
        Planete p = Planete.de(l); if (p == null || Math.abs(p.sol(b.getX(), b.getZ(), false) - b.getY()) > 1) return;
        for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, -2, -2), b.offset(2, 0, 2))) {
            double d = Math.sqrt(q.distSqr(b.below())); BlockState s = l.getBlockState(q); if (d > 2.3 || !(s.getBlock() instanceof Mondes.Vivant) || p.sol(q.getX(), q.getZ(), false) - q.getY() > 3) continue;
            if (d < 1.1) l.setBlock(q.immutable(), r.nextInt(5) < 2 ? Mondes.etat("metal_meteorique") : Mondes.etat("impact_vitrifie"), 3); else if (r.nextFloat() < 0.75f - d * 0.2f) l.setBlock(q.immutable(), Mondes.etat("impact_vitrifie"), 3);
        }
    }

    /* ==================================================== la résine */
    private static boolean goutte(ServerLevel l, ServerPlayer p) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); int y = Mth.floor(p.getEyeY()) + 1;
        for (int i = 0; i < 26; i++) {
            BlockState b = l.getBlockState(q.set(p.getBlockX(), y + i, p.getBlockZ())); if (b.isAir()) continue;
            if (b.getBlock() instanceof Mondes.Vivant v && (v.bloc().x.equals("resine") || v.bloc().x.equals("ambre") || v.bloc().id.equals("fil_de_resine") || v.bloc().id.equals("coulee_d_ambre"))) return true;
            if (!b.getCollisionShape(l, q).isEmpty()) return b.is(net.minecraft.tags.BlockTags.LEAVES);
        }
        return false;
    }
    private static void resine(ServerPlayer p, ServerLevel l, Etat s, long t, String xs, BlockPos pied) {
        if (s.gueule != null) {   // pris
            boolean tient = Mondes.x(l.getBlockState(s.gueule)).equals("ambre") || Mondes.x(l.getBlockState(s.gueule.above())).equals("ambre");
            if (!tient || p.distanceToSqr(Vec3.atBottomCenterOf(s.gueule)) > 9) { s.gueule = null; s.j = 0; s.libre = t + 200; son(l, pied, SoundEvents.GLASS_BREAK, 1f, 0.8f); PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("libre", BlockPos.ZERO, 0)); return; }
            if (p.tickCount % 5 == 0) PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("saisi", s.gueule.below(), 1));
            effet(p, MobEffects.DIG_SLOWDOWN, 30, 2); long d = t - s.saisi; if (d > 300 && p.tickCount % 40 == 0) mal(p, 2);
            jauge(p, s, "Pris dans l'ambre", 1 - Math.min(1, d / 300.0), "Un équipier, une pioche. Seul, frappez l'ambre longtemps", DANGER, 2); return;
        }
        if (p.tickCount % 5 == 0) s.famille = goutte(l, p) ? 1 : 0; boolean colle = xs.equals("resine");
        s.j = borne(s.j + (colle ? 1.0 / 160 : s.famille == 1 ? s.immobile > 20 ? 1.0 / 260 : 1.0 / 900 : -1.0 / 260));
        if ((colle || s.famille == 1) && p.tickCount % 12 == 0) l.sendParticles(ParticleTypes.FALLING_HONEY, p.getX(), p.getEyeY() + 1.5, p.getZ(), 2, 0.4, 0.2, 0.4, 0);
        if (s.j > 0.6 && p.tickCount % 20 == 0) effet(p, MobEffects.MOVEMENT_SLOWDOWN, 30, 0);
        if (s.j >= 1 && !exempt(p) && t > s.libre) {
            BlockState a = Mondes.etat(l.random.nextBoolean() ? "ambre" : "ambre_rouge"); s.gueule = pied.immutable(); s.saisi = t; for (int i = 0; i < 2; i++) if (l.getBlockState(pied.above(i)).canBeReplaced()) l.setBlock(pied.above(i), a, 3);
            if (!Mondes.x(l.getBlockState(pied)).equals("ambre") && !Mondes.x(l.getBlockState(pied.above())).equals("ambre")) { s.gueule = null; s.j = 0.5; return; }
            son(l, pied, SoundEvents.HONEY_BLOCK_PLACE, 1.4f, 0.6f); for (ServerPlayer q : l.players()) if (q != p && q.distanceToSqr(p) < 2500) Lois.info(q, p.getGameProfile().getName() + " est pris dans l'ambre.");
        }
        jauge(p, s, "Résine", s.j, colle ? "Vous marchez dedans : sortez" : s.famille == 1 ? "Elle goutte sur vous : avancez" : s.j > 0.05 ? "Elle sèche et tombe" : "Le ciel est dégagé", !colle && s.famille == 0 ? BON : s.j < 0.5 ? VIF : DANGER, (colle || s.famille == 1) && s.j > 0.5 ? 2 : 0);
    }

    /* ==================================================== la nef */
    /** Un pilier ou un mur à deux pas, plein sur quatre blocs de haut. */
    private static boolean pilier(ServerLevel l, ServerPlayer p) {
        BlockPos b = p.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) for (int k = 1; k <= 2; k++) { int n = 0; while (n < 4 && !l.getBlockState(b.relative(d, k).above(n)).getCollisionShape(l, b.relative(d, k).above(n)).isEmpty()) n++; if (n == 4) return true; }
        return false;
    }
    private static void pic(ServerLevel l, ServerPlayer p, boolean ok, boolean vise) {
        var r = l.random; double a = r.nextDouble() * Math.PI * 2, d = vise && !ok ? 0.2 : 2.5 + r.nextDouble() * 9; int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d); if (!l.hasChunk(x >> 4, z >> 4)) return;
        BlockPos b = new BlockPos(x, p.getBlockY() + 3, z); for (int k = 0; k < 10 && l.getBlockState(b.below()).getCollisionShape(l, b.below()).isEmpty(); k++) b = b.below(); BlockPos q = b;
        for (ServerPlayer o : l.players()) if (o.distanceToSqr(p) < 4096) PacketDistributor.sendToPlayer(o, new MondePayloads.Signal("pic", q, 26));
        plusTard(l, 26, () -> {
            l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Mondes.etat("glace_de_nef")), q.getX() + 0.5, q.getY() + 0.4, q.getZ() + 0.5, 30, 0.4, 0.3, 0.4, 0.15); son(l, q, SoundEvents.GLASS_BREAK, 1.2f, 0.7f + r.nextFloat() * 0.5f);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(q).inflate(0.7, 1.5, 0.7))) if (e instanceof ServerPlayer o) { if (!pilier(l, o)) { mal(o, 7); use(o, 0.04); } } else e.hurt(l.damageSources().generic(), 7);
        });
    }
    /** Un bruit fort : la voûte l'entend, la meute aussi. */
    static void bruit(ServerPlayer p, double v) { String loi = Mondes.loi(p.level()); if (loi.equals("nef") || loi.equals("meute") && Mondes.nuit(p.level())) { Etat s = Lois.etat(p); s.j = borne(s.j + v); } }

    /* ==================================================== les voix */
    private static final Map<UUID, Long> VOIX = new ConcurrentHashMap<>();
    /** Quelqu'un parle (micro, sauf chuchotement, ou message) ; peut venir du fil de la voix. */
    public static void entendre(UUID qui) { VOIX.put(qui, System.currentTimeMillis()); }
    private static boolean parle(ServerPlayer p, long ms) { Long t = VOIX.get(p.getUUID()); return t != null && System.currentTimeMillis() - t < ms; }

    /* ==================================================== températures extrêmes */

    /** Une combinaison doublée s'use deux fois et demie moins vite à la chaleur et au froid. */
    public static final String DOUBLURE = "rebirth_doublure";
    public static boolean doublee(ItemStack torse) { var d = torse.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA); return d != null && d.contains(DOUBLURE); }
    static double doublure(ServerPlayer p) { return doublee(p.getItemBySlot(EquipmentSlot.CHEST)) ? 0.4 : 1; }
    /** Ce que vaut la tenue face à la température : l'EVA est faite pour, les autres souffrent. */
    static double tenue(ServerPlayer p) { SuitKind k = SuitKind.worn(p); return k == SuitKind.EVA ? 1 : k == SuitKind.ET ? 1.5 : 2; }
    /** Usure par seconde d'une combinaison EVA à cette température ; 0 : elle s'en moque. */
    public static double usure(double temp) { return temp >= 350 ? 1.0 / 480 : temp >= 200 ? 1.0 / 1200 : temp >= 115 ? 1.0 / 2100 : temp >= 80 ? 1.0 / 3600 : temp <= -80 ? 1.0 / 2400 : temp <= -55 ? 1.0 / 4200 : 0; }
    /** Chaque seconde, dehors : le chaud et le froid extrêmes rongent la combinaison, moins vite à l'ombre. */
    static void extreme(ServerPlayer p, ServerLevel l, Mondes.Monde m) {
        if (exempt(p) || !combi(p) || m.loi.equals("fournaise")) return; var e = fr.wecraft.rebirth.nav.PlanetEnv.of(l); if (e == null) return; double k = usure(e.t); if (k == 0) return;
        double avant = SuitKind.integrity(p); use(p, k * tenue(p) * doublure(p) * (e.t > 0 && Mondes.couvert(l, p) ? 1.0 / 3 : 1)); double apres = SuitKind.integrity(p);
        for (double q : new double[]{0.75, 0.5, 0.25, 0.1}) if (avant > q && apres <= q) { p.displayClientMessage(net.minecraft.network.chat.Component.literal((e.t > 0 ? "La chaleur" : "Le froid") + " ronge votre combinaison : étanchéité " + Math.round(apres * 100) + " %.").withStyle(q <= 0.25 ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GOLD), true); son(p, SoundEvents.FIRE_EXTINGUISH, 0.5f, 1.7f); }
        if (avant > 0 && apres <= 0) { p.displayClientMessage(net.minecraft.network.chat.Component.literal("Combinaison percée.").withStyle(net.minecraft.ChatFormatting.RED), false); son(p, SoundEvents.GLASS_BREAK, 1f, 0.7f); }
    }

    static void oublier() { AIR.clear(); VOIX.clear(); }
    static boolean airLibre(BlockState s) { return s.isAir() || s.is(Blocks.CAVE_AIR); }
    static boolean proieInterdite(Player p) { return p.isCreative() || p.isSpectator(); }
}
