package fr.wecraft.rebirth.monde;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.suit.Suit;
import fr.wecraft.rebirth.suit.SuitKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La loi de chaque monde, côté serveur : dégâts, jauges, blocs, créatures appelées. Les poussées (vent, marées, tambour, geysers,
 * arrachement) sont calculées par le client à partir de la même horloge ({@link Mondes#CYCLES}) : le mouvement reste fluide.
 * Une loi ne prend jamais par surprise : une annonce de quelques secondes, une parade, et le conseil affiché à l'arrivée.
 */
public final class Lois {
    private Lois() {}
    public static final ResourceKey<DamageType> MONDE = ResourceKey.create(Registries.DAMAGE_TYPE, RebirthMod.id("monde"));
    static final int CALME = 0xFF5FD6E6, VIF = 0xFFF2B33D, DANGER = 0xFFFF5B5B, BON = 0xFF5CE69A;

    /** Ce qu'une loi retient d'un joueur. */
    static final class Etat {
        String monde = "";
        double j;                       // la jauge, 0 à 1
        long saisi, libre, famille, sonar, amorti, repos;
        double debit;
        BlockPos gueule, dernier;
        final ArrayDeque<Vec3> passe = new ArrayDeque<>();
        final ArrayDeque<Float> sante = new ArrayDeque<>();
        String sent = "";
        int immobile;
    }
    private static final Map<UUID, Etat> ETATS = new HashMap<>();
    static Etat etat(Player p) { return ETATS.computeIfAbsent(p.getUUID(), k -> new Etat()); }

    /* ==================================================== actions différées */
    private record Plus(net.minecraft.resources.ResourceKey<Level> dim, long at, Runnable r) {}
    private static final List<Plus> PLUS = new ArrayList<>();
    public static void plusTard(ServerLevel l, int ticks, Runnable r) { PLUS.add(new Plus(l.dimension(), l.getGameTime() + ticks, r)); }
    /** Un bloc du monde se referme après un temps (chair, tapis) si la place est libre. */
    static void repousse(ServerLevel l, BlockPos p, BlockState s, int ticks) {
        plusTard(l, ticks, () -> { BlockState n = l.getBlockState(p); if ((n.isAir() || !n.getFluidState().isEmpty()) && l.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) l.setBlock(p, s, 3); else if (n.isAir()) repousse(l, p, s, 100); });
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        var server = e.getServer();
        if (!PLUS.isEmpty()) for (Plus q : new ArrayList<>(PLUS)) {
            ServerLevel l = server.getLevel(q.dim());
            if (l == null) { PLUS.remove(q); continue; }
            if (l.getGameTime() >= q.at()) { PLUS.remove(q); q.r().run(); }
        }
        if (server.getTickCount() % 6000 == 5999) for (ServerLevel l : server.getAllLevels()) if (l.players().isEmpty()) fr.wecraft.rebirth.monde.terrain.Planete.reposer(l);   // plus personne : la planète rend sa mémoire
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Mondes.Monde m = Mondes.de(p.level());
            Etat s = etat(p);
            if (m == null) { if (!s.monde.isEmpty()) { s.monde = ""; s.j = 0; s.sent = ""; PacketDistributor.sendToPlayer(p, MondePayloads.Jauge.VIDE); } continue; }
            if (!s.monde.equals(m.id)) arrivee(p, s, m);
            if (!p.isAlive()) { s.j = 0; continue; }
            try { loi(p, p.serverLevel(), m, s, p.level().getGameTime()); } catch (Exception ex) { if (p.tickCount % 200 == 0) RebirthMod.LOGGER.error("Loi du monde {} : {}", m.id, ex.toString(), ex); }
            if (p.tickCount % 100 == 0) Bete.peupler(p, m);
        }
    }
    @SubscribeEvent public static void onStop(ServerStoppedEvent e) { ETATS.clear(); PLUS.clear(); Steles.clear(); Bete.ALARMES.clear(); LoisNeuves.oublier(); fr.wecraft.rebirth.monde.terrain.Planete.oublier(); }

    private static void arrivee(ServerPlayer p, Etat s, Mondes.Monde m) {
        s.monde = m.id; s.j = 0; s.passe.clear(); s.sante.clear(); s.sent = ""; s.dernier = null; s.immobile = 0; s.gueule = null; s.saisi = s.libre = s.famille = s.sonar = s.amorti = s.repos = 0;
        PacketDistributor.sendToPlayer(p, MondePayloads.Jauge.VIDE); PacketDistributor.sendToPlayer(p, new MondePayloads.Arrivee(m.id, fr.wecraft.rebirth.nav.Navigation.analyse(m.id), false));
        Bestiaire.get(p.server).monde(p, m.id);
    }

    /* ==================================================== outils */
    static boolean exempt(ServerPlayer p) { return p.isCreative() || p.isSpectator(); }
    static boolean vol(ServerPlayer p) { return p.getAbilities().flying || p.isSpectator(); }
    static void mal(ServerPlayer p, float d) { p.hurt(new net.minecraft.world.damagesource.DamageSource(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MONDE)), d); }
    static void effet(ServerPlayer p, net.minecraft.core.Holder<MobEffect> e, int t, int n) { if (!exempt(p)) p.addEffect(new MobEffectInstance(e, t, n, false, false, true)); }
    static void son(ServerPlayer p, SoundEvent s, float v, float h) { p.playNotifySound(s, SoundSource.AMBIENT, v, h); }
    static void son(ServerLevel l, BlockPos p, SoundEvent s, float v, float h) { l.playSound(null, p, s, SoundSource.AMBIENT, v, h); }
    static void info(ServerPlayer p, String s) { p.displayClientMessage(Component.literal(s), true); }
    static boolean combi(ServerPlayer p) { return SuitKind.sealed(p); }
    static void use(ServerPlayer p, double part) { if (!exempt(p)) SuitKind.wear(p, part); }
    static double borne(double v) { return Math.max(0, Math.min(1, v)); }

    /** Affiche la jauge ; alerte : 0 rien, 1 annonce, 2 en cours. */
    static void jauge(ServerPlayer p, Etat s, String titre, double v, String texte, int c, int alerte) {
        if (p.tickCount % 4 != 0) return;
        String k = titre + Math.round(v * 60) + texte + c + alerte;
        if (k.equals(s.sent) && p.tickCount % 60 != 0) return;
        s.sent = k;
        PacketDistributor.sendToPlayer(p, new MondePayloads.Jauge(titre, (float) borne(v), texte, c, alerte));
    }
    static String sec(long ticks) { long q = Math.max(0, (ticks + 19) / 20); return q >= 60 ? q / 60 + " min " + (q % 60 < 10 ? "0" : "") + q % 60 : q + " s"; }

    /* ==================================================== la loi, à chaque tick */
    private static void loi(ServerPlayer p, ServerLevel l, Mondes.Monde m, Etat s, long t) {
        boolean sec = p.tickCount % 20 == 0, demi = p.tickCount % 10 == 0;
        Mondes.Cycle c = Mondes.cycle(m.loi);
        BlockPos pied = p.blockPosition();
        BlockState sous = l.getBlockState(p.getOnPos());
        String xs = Mondes.x(sous);
        double pas = Math.hypot(p.getX() - (s.passe.isEmpty() ? p.getX() : s.passe.peekLast().x), p.getZ() - (s.passe.isEmpty() ? p.getZ() : s.passe.peekLast().z));
        if (pas > 4) pas = 0;
        s.passe.addLast(p.position()); s.sante.addLast(p.getHealth());
        while (s.passe.size() > 300) { s.passe.removeFirst(); s.sante.removeFirst(); }
        s.dernier = pied;
        s.immobile = pas < 0.01 ? s.immobile + 1 : 0;
        if (p.isPassenger() && !(p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity) || fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).at(pied.above()) != null) {   // à bord ou dans une base étanche
            s.j = borne(s.j - 0.004); s.passe.clear(); s.sante.clear();
            jauge(p, s, "À l'abri", s.j, "La loi du monde s'arrête au sas", BON, 0);
            return;
        }
        if (Colonie.dans(l, pied)) { s.j = borne(s.j - 0.004); s.passe.clear(); s.sante.clear(); jauge(p, s, "Colonie", 1, Colonie.nom(l, pied) + " : ici, la loi, c'est vous", BON, 0); return; }
        if (sec) LoisNeuves.extreme(p, l, m);

        switch (m.loi) {
            case "silence" -> {
                if (demi) {
                    boolean compagnie = l.players().stream().anyMatch(q -> q != p && !q.isSpectator() && q.distanceToSqr(p) < 400), sourde = Mondes.proche(l, pied, 3, "sourde") != null;
                    s.j = borne(s.j + (compagnie ? -0.02 : sourde ? -0.012 : 1.0 / 480));
                    if (s.j > 0.35 && l.random.nextInt(50) == 0) {   // des pas, une porte, un appel : derrière, jamais là où l'on regarde
                        SoundEvent[] q = {SoundEvents.STONE_STEP, SoundEvents.IRON_DOOR_OPEN, SoundEvents.AMBIENT_CAVE.value(), SoundEvents.VILLAGER_AMBIENT, SoundEvents.GRAVEL_STEP};
                        Vec3 d = p.position().subtract(p.getLookAngle().multiply(9, 0, 9));
                        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(q[l.random.nextInt(q.length)]), SoundSource.AMBIENT, d.x, d.y, d.z, 0.7f, 0.7f, l.random.nextLong()));
                    }
                    if (s.j > 0.6 && t - s.sonar > 400 && l.random.nextInt(24) == 0) { s.sonar = t; PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("mirage", BlockPos.ZERO, 0)); }
                    if (s.j >= 1) { effet(p, MobEffects.DARKNESS, 200, 0); effet(p, MobEffects.MOVEMENT_SLOWDOWN, 160, 1); son(p, SoundEvents.WARDEN_HEARTBEAT, 1.4f, 0.7f); if (!exempt(p)) mal(p, 2); s.j = 0.62; }
                }
                jauge(p, s, "Silence", s.j, s.j < 0.35 ? "Les radios grésillent" : s.j < 0.7 ? "Quelqu'un marche derrière vous" : "Rejoignez quelqu'un", s.j < 0.35 ? CALME : s.j < 0.7 ? VIF : DANGER, s.j > 0.7 ? 2 : 0);
            }
            case "terminateur" -> {
                double a = Mondes.aube(p.getX(), t), ex = Math.max(0, Math.abs(a) - 0.55) / 0.45;
                boolean nuit = a < 0, toit = Mondes.couvert(l, p) || Mondes.proche(l, p.blockPosition().above(2), 2, "abri") != null;
                s.j += (ex - s.j) * 0.01;
                if (sec && s.j > 0.5 && !combi(p)) { if (nuit) { p.setTicksFrozen(Math.min(300, p.getTicksFrozen() + 60)); mal(p, 1); } else mal(p, 1); }
                else if (sec && s.j > 0.5) use(p, 1.0 / 900);
                if (c.actif(t)) { if (sec && !toit) { mal(p, combi(p) ? 1 : 3); use(p, 0.02); if (!exempt(p) && !combi(p)) p.setRemainingFireTicks(40); } jauge(p, s, "Éruption de Proxima", 1 - c.part(t), toit ? "À l'abri" : "Mettez un toit au-dessus de vous", toit ? BON : DANGER, 2); }
                else if (c.annonce(t)) { if (sec) son(p, SoundEvents.NOTE_BLOCK_BIT.value(), 0.6f, 0.6f); jauge(p, s, "Éruption dans " + sec(c.avant(t)), 1 - c.avant(t) / 400.0, "Trouvez un toit ou du verre solaire", VIF, 1); }
                else jauge(p, s, nuit ? "Côté nuit" : "Côté jour", Math.abs(a), ex < 0.05 ? "La bande du matin" : nuit ? "Le froid gagne : allez vers le jour" : "La chaleur gagne : allez vers l'ombre", ex < 0.05 ? BON : ex < 0.6 ? VIF : DANGER, ex > 0.6 ? 2 : 0);
            }
            case "nuit" -> {
                boolean lampe = Suit.lampOn(p) && Suit.power(p) > 0;
                int lum = l.getMaxLocalRawBrightness(pied, 15) ;
                boolean noir = lum <= 3 && !lampe && !eclaire(p);
                s.j = borne(s.j + (noir ? 1.0 / 400 : -1.0 / 60));
                if (s.j > 0.45 && p.tickCount % Math.max(8, 40 - (int) (s.j * 32)) == 0) son(p, SoundEvents.WARDEN_HEARTBEAT, 0.9f, 1f);
                if (s.j >= 1 && p.tickCount % 40 == 0) { mal(p, 3); effet(p, MobEffects.DARKNESS, 80, 0); son(p, SoundEvents.PHANTOM_BITE, 1f, 0.6f); }
                jauge(p, s, "Ombre", s.j, !noir ? "La lumière vous garde" : s.j < 0.6 ? "Elle s'approche" : "Lampe, ou mousse-lueur, vite", !noir ? BON : s.j < 0.6 ? VIF : DANGER, noir && s.j > 0.6 ? 2 : 0);
            }
            case "mycelium" -> {
                boolean n = xs.equals("noeud") && p.isShiftKeyDown();
                s.j = n && t > s.repos ? borne(s.j + 1.0 / 28) : 0;
                if (n && p.tickCount % 5 == 0) l.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 0.2, p.getZ(), 14, 0.5, 0.2, 0.5, 0.02);
                if (s.j >= 1) { s.j = 0; s.repos = t + 60; voyage(p, l); }
                jauge(p, s, "Réseau", s.j, n ? "Le réseau vous prend" : xs.equals("noeud") ? "Accroupi, visez le nœud suivant" : "Cherchez un nœud rose", xs.equals("noeud") ? BON : CALME, 0);
            }
            case "miroirs" -> {
                if (c.actif(t)) {
                    boolean ok = Mondes.couvert(l, p) || p.isCrouching() && p.getXRot() > 30;
                    if (p.tickCount % 10 == 0 && !ok) { effet(p, MobEffects.BLINDNESS, 70, 0); mal(p, Mondes.proche(l, pied, 4, "miroir") != null ? 3 : 1.5f); use(p, 0.006); }
                    jauge(p, s, "Éclat", 1 - c.part(t), ok ? "Ne levez pas les yeux" : "Un toit, ou accroupi, regard au sol", ok ? BON : DANGER, 2);
                } else if (c.annonce(t)) { if (sec) son(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.7f + (float) (1 - c.avant(t) / 240.0)); jauge(p, s, "Éclat dans " + sec(c.avant(t)), 1 - c.avant(t) / 240.0, "Un toit, ou accroupi le regard au sol", VIF, 1); }
                else jauge(p, s, "Prochain éclat", 1 - c.avant(t) / 2800.0, sec(c.avant(t)), CALME, 0);
            }
            case "croute" -> {
                boolean sur = xs.equals("croute");
                jauge(p, s, "Croûte", sur ? p.isShiftKeyDown() ? 0.15 : Math.min(1, s.immobile / 16.0) : 0, !sur ? "Sol ferme" : p.isShiftKeyDown() ? "Elle vous porte" : "Accroupi, ou toujours en marche", !sur || p.isShiftKeyDown() ? BON : DANGER, 0);
            }
            case "minuit" -> {
                boolean m0 = c.actif(t);
                if (p.tickCount % 3 == 0) roses(p, l, m0);
                if (t % c.total() == c.total() - c.action()) for (int i = 0; i < 12; i++) { int k = i; plusTard(l, 1 + i * 24, () -> son(p, SoundEvents.BELL_BLOCK, 1.3f, 0.55f)); }
                if (m0) jauge(p, s, "Minuit", 1 - c.part(t), "Cueillez les roses de verre · " + sec(c.action() + c.avant(t)), BON, 1);
                else jauge(p, s, "Avant minuit", 1 - c.avant(t) / (double) (c.total() - c.action()), sec(c.avant(t)), c.annonce(t) ? VIF : CALME, 0);
            }
            case "geysers" -> {
                BlockPos ev = null;
                if (!vol(p)) for (int i = 1; i < 22 && ev == null; i++) { BlockState q = l.getBlockState(pied.below(i)); if (Mondes.x(q).equals("geyser")) ev = pied.below(i); else if (!q.getCollisionShape(l, pied.below(i)).isEmpty()) break; }
                if (ev != null && Mondes.souffle(ev, t)) { p.resetFallDistance(); amorti(p, 70); if (!combi(p) && !exempt(p)) p.setTicksFrozen(Math.min(400, p.getTicksFrozen() + 12)); }
                BlockPos pr = demi ? Mondes.proche(l, pied, 7, "geyser") : null;
                if (demi) s.gueule = pr;
                if (s.gueule != null) { int g = Mondes.geyser(s.gueule, t); jauge(p, s, g >= 200 ? "Geyser" : "Geyser dans " + sec(200 - g), g >= 200 ? 1 : g / 200.0, "Restez dessus pour monter", g > 150 ? VIF : CALME, g > 150 && g < 200 ? 1 : 0); }
                else jauge(p, s, "Geysers", 0, "Aucun évent à portée", CALME, 0);
            }
            case "bulles" -> {
                boolean ev = demi && Mondes.proche(l, pied.below(2), 4, "oxygene") != null;
                if (ev) { respirer(p, 0.02); s.repos = t; }
                double prof = p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) ? m.mer - p.getEyeY() : 0, lim = SuitKind.worn(p) == SuitKind.EVA ? 80 : combi(p) ? 22 : 10;
                if (sec && prof > lim) { mal(p, prof > lim + 15 ? 4 : 2); use(p, 0.01); }
                boolean au = t - s.repos < 14;
                jauge(p, s, au ? "Évent d'oxygène" : prof > 0 ? "Profondeur" : "Surface", au ? 1 : prof / lim, au ? "Vos réserves se remplissent" : prof > 0 ? Math.round(prof) + " m · votre tenue tient jusqu'à " + Math.round(lim) + " m" : "Reliez les évents entre eux", au ? BON : prof > lim ? DANGER : prof > lim * 0.7 ? VIF : CALME, prof > lim ? 2 : 0);
            }
            case "carnivore" -> gueule(p, l, s, t);
            case "hydrogene" -> {
                if (demi && !exempt(p)) {
                    BlockPos feu = null;
                    for (BlockPos q : BlockPos.betweenClosed(pied.offset(-6, -4, -6), pied.offset(6, 5, 6))) if (MondeBloc.flamme(l.getBlockState(q)) && (l.getBlockState(q.above()).isAir() || l.getBlockState(q).getCollisionShape(l, q).isEmpty())) { feu = q.immutable(); break; }
                    s.j = feu != null || p.isOnFire() ? s.j + 0.17 : 0;
                    if (s.j >= 1) { s.j = 0; if (feu != null) l.removeBlock(feu, false); embraser(l, feu != null ? feu : pied, 3f); }
                    s.gueule = feu;
                }
                jauge(p, s, s.j > 0 ? "Embrasement" : "Air inflammable", s.j, s.j > 0 ? "Une flamme tout près : éteignez-la" : "Ni torche, ni coup de feu", s.j > 0 ? DANGER : CALME, s.j > 0 ? 2 : 0);
            }
            case "pluie_verre" -> {
                boolean toit = Mondes.couvert(l, p);
                if (c.actif(t)) {
                    if (demi && !toit) { mal(p, combi(p) ? 1 : 3); use(p, 0.012); l.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 6, 0.3, 0.5, 0.3, 0.1); }
                    if (p.tickCount % 16 == 0) planter(l, p, "eclat");
                    jauge(p, s, "Pluie de verre", 1 - c.part(t), toit ? "À couvert" : "Un toit, n'importe lequel", toit ? BON : DANGER, 2);
                } else if (c.annonce(t)) { if (sec) son(p, SoundEvents.GLASS_BREAK, 0.4f, 1.7f); jauge(p, s, "Averse dans " + sec(c.avant(t)), 1 - c.avant(t) / 200.0, "Un toit, n'importe lequel", VIF, 1); }
                else jauge(p, s, "Prochaine averse", 1 - c.avant(t) / 3100.0, sec(c.avant(t)), CALME, 0);
            }
            case "geants" -> {
                if (demi) {
                    Bete b = l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(22), q -> q.espece().conduite.equals("troupeau")).stream().min(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(p))).orElse(null);
                    s.j = borne(s.j + (b == null ? -0.05 : p.isSprinting() ? 0.09 : p.isShiftKeyDown() || s.immobile > 10 ? -0.06 : b.distanceToSqr(p) < 49 ? 0.03 : -0.02));
                    if (!l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(5, 9, 5), q -> q.espece().id.equals("phasme_geant")).isEmpty()) s.j = borne(s.j - 0.12);
                    if (s.j >= 1 && !exempt(p)) { Bete.alarme(l, p.position(), 30, p, 200, "troupeau"); s.j = 0.4; son(l, pied, SoundEvents.RAVAGER_ROAR, 1.6f, 0.6f); }
                }
                jauge(p, s, "Troupeau", s.j, s.j < 0.05 ? "Tranquille" : s.j < 0.55 ? "Il vous a remarqué, ralentissez" : "Il va charger : ne bougez plus", s.j < 0.05 ? BON : s.j < 0.55 ? VIF : DANGER, s.j > 0.55 ? 2 : 0);
            }
            case "ombre" -> {
                float an = l.getSunAngle(1f);   // 0 au zénith
                Vec3 d = new Vec3(-Math.sin(an), Math.cos(an), 0);
                boolean jour = d.y > 0.04, abri;
                if (jour) { Vec3 o = p.getEyePosition(); abri = l.clip(new net.minecraft.world.level.ClipContext(o, o.add(d.scale(64)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != net.minecraft.world.phys.HitResult.Type.MISS; }
                else abri = demi ? Mondes.proche(l, pied, 3, "abri") != null || l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pied) > 9 : s.famille == 1;
                if (!jour && demi) s.famille = abri ? 1 : 0;
                double v = SuitKind.worn(p) == SuitKind.EVA && combi(p) ? 900 : combi(p) ? 500 : 80;
                s.j = borne(s.j + (abri ? -1.0 / 120 : 1.0 / v));
                if (s.j >= 1 && sec) { mal(p, 2); use(p, 0.02); if (!jour) p.setTicksFrozen(Math.max(p.getTicksFrozen(), 200)); }
                jauge(p, s, jour ? "Chaleur" : "Gel", s.j, jour ? abri ? "À l'ombre" : "430 °C : passez à l'ombre" : abri ? "La pierre vous réchauffe" : "Restez près d'une pierre encore chaude", abri ? BON : s.j < 0.6 ? VIF : DANGER, s.j > 0.6 && !abri ? 2 : 0);
            }
            case "enclume" -> {
                double prof = borne((158 - p.getY()) / 95);
                boolean toit = Mondes.couvert(l, p);
                s.j = borne(s.j + (prof > 0.02 ? prof / (SuitKind.worn(p) == SuitKind.EVA ? 1400 : 700) : -1.0 / 200));
                if (sec && prof > 0.02) { use(p, 0.004 + prof * 0.012); if (s.j >= 1 || !combi(p)) mal(p, 2 + (float) prof * 3); }
                if (sec && !toit && l.random.nextInt(4) == 0) use(p, 0.002);
                jauge(p, s, prof > 0.02 ? "Écrasement" : "Îles d'écume", prof > 0.02 ? s.j : 0, prof > 0.02 ? Math.round(1 + prof * 90) + " atmosphères : remontez" : "Une atmosphère, l'air est tiède", prof <= 0.02 ? BON : s.j < 0.5 ? VIF : DANGER, prof > 0.02 && s.j > 0.5 ? 2 : 0);
            }
            case "marees_g" -> {
                boolean lest = xs.equals("lest") || leste(p);
                double g = lest ? 1 : Mondes.maree(t), v = (g - 0.2) / 1.6; boolean monte = Mondes.maree(t + 40) > Mondes.maree(t);
                if (sec && g > 1.6 && !lest && p.isSprinting()) effet(p, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
                jauge(p, s, "Marée de gravité", v, String.format(java.util.Locale.FRANCE, "%.1f g · ", g) + (lest ? "la pierre de lest vous garde" : monte ? "elle monte" : "elle descend"), lest ? BON : g > 1.4 ? DANGER : g < 0.6 ? CALME : VIF, 0);
            }
            case "statique" -> {
                if (Mondes.x(sous).equals("statique") || p.onGround() && sous.getBlock() instanceof Mondes.Vivant) s.j = borne(s.j + pas / 160);
                if (l.isRainingAt(pied)) s.j = borne(s.j + 0.001);
                if (demi && s.j > 0.12 && Mondes.proche(l, pied, 2, "paratonnerre") != null) decharger(p, pied);
                if (demi && s.j > 0.5) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), (int) (s.j * 10), 0.35, 0.7, 0.35, 0.05);
                if (s.j >= 1) { s.j = 0; foudre(p, l); }
                jauge(p, s, "Charge", s.j, s.j < 0.4 ? "Le sable vous charge" : s.j < 0.75 ? "Vos cheveux se dressent" : "Paratonnerre, vite, et loin des autres", s.j < 0.4 ? CALME : s.j < 0.75 ? VIF : DANGER, s.j > 0.75 ? 2 : 0);
            }
            case "chair" -> {
                s.j = borne(s.j - 1.0 / 1800);
                if (p.tickCount % 60 == 0) son(p, SoundEvents.WARDEN_HEARTBEAT, 0.25f + (float) s.j, 0.5f + (float) s.j * 0.5f);
                jauge(p, s, "Douleur du sol", s.j, s.j < 0.05 ? "Il dort" : s.j < 0.6 ? "Il vous sent : arrêtez de creuser" : "Ses anticorps arrivent : une glande", s.j < 0.05 ? BON : s.j < 0.6 ? VIF : DANGER, s.j > 0.6 ? 2 : 0);
            }
            case "vents" -> {
                boolean ok = Mondes.couvert(l, p) || p.isShiftKeyDown() && xs.equals("ancre") || abrite(l, p, t);
                if (c.actif(t)) { if (!ok) amorti(p, 0); jauge(p, s, "Rafale", 1 - c.part(t), ok ? "Vous tenez" : "Pierre d'ancrage, ou derrière un mur", ok ? BON : DANGER, 2); }
                else if (c.annonce(t)) { if (c.avant(t) == 79) orgue(p, l); jauge(p, s, "Rafale dans " + sec(c.avant(t)), 1 - c.avant(t) / 80.0, "Les orgues chantent : agrippez-vous", VIF, 1); }
                else jauge(p, s, "Prochaine rafale", 1 - c.avant(t) / 500.0, sec(c.avant(t)), CALME, 0);
            }
            case "tambour" -> {
                if (c.avant(t) == 0) {
                    son(p, SoundEvents.WARDEN_SONIC_BOOM, 0.5f, 0.5f); l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 20, 4, 0.1, 4, 0.02);
                    amorti(p, xs.equals("membrane") ? 100 : 30);
                    if (Mondes.x(sous).isEmpty() && sous.is(Mondes.bloc("os_de_monde")) && !p.isShiftKeyDown() && p.onGround()) { effet(p, MobEffects.MOVEMENT_SLOWDOWN, 50, 2); mal(p, 2); }
                    for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), e -> !(e instanceof Player) && e.onGround())) { e.push(0, 0.55, 0); e.hurtMarked = true; }
                }
                jauge(p, s, "Battement", 1 - Math.max(0, c.avant(t)) / 194.0, xs.equals("membrane") ? "La croûte va vous lancer" : sous.is(Mondes.bloc("os_de_monde")) ? "Sur l'os, accroupissez-vous" : "Dans " + sec(c.avant(t)), xs.equals("membrane") ? BON : c.annonce(t) ? VIF : CALME, c.annonce(t) ? 1 : 0);
            }
            case "radiation" -> {
                if (demi) {
                    double d = 0; int R = 6; boolean plomb = p.getMainHandItem().is(Mondes.bloc("plomb_natif").asItem()) || p.getOffhandItem().is(Mondes.bloc("plomb_natif").asItem());
                    for (BlockPos q : BlockPos.betweenClosed(pied.offset(-R, -R, -R), pied.offset(R, R, R))) if (Mondes.x(l.getBlockState(q)).equals("uranite")) { Vec3 v = Vec3.atCenterOf(q); if (!ecran(l, v, p.getEyePosition())) d += 1 / Math.max(1, v.distanceToSqr(p.getEyePosition())); }
                    if (p.isInWater()) d += 0.12;
                    if (!l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(3), b -> b.espece().id.equals("tortue_de_scorie")).isEmpty()) d *= 0.05;
                    d *= plomb ? 0.25 : 1; if (SuitKind.worn(p) == SuitKind.HAZMAT && combi(p)) d *= 0.4; else if (combi(p)) d *= 0.7;
                    s.j = borne(s.j + d * 0.030 - 1.0 / 1600);
                    s.debit = d * 1000;
                    if (d > 0.03) for (int i = 0; i < Math.min(5, 1 + d * 8); i++) plusTard(l, l.random.nextInt(10), () -> son(p, SoundEvents.LEVER_CLICK, 0.25f, 2f));
                    if (s.j > 0.5 && sec) { effet(p, MobEffects.HUNGER, 60, 0); if (s.j > 0.75) effet(p, MobEffects.WEAKNESS, 60, 0); }
                    if (s.j >= 1 && p.tickCount % 60 == 0) { mal(p, 3); effet(p, MobEffects.CONFUSION, 160, 0); }
                }
                jauge(p, s, "Dose reçue", s.j, s.debit < 10 ? "Débit faible, elle baisse lentement" : "Débit " + Math.round(s.debit) + " mSv/h : reculez de 4 blocs", s.debit < 10 ? s.j < 0.5 ? CALME : VIF : s.j < 0.5 ? VIF : DANGER, s.j > 0.75 ? 2 : 0);
            }
            case "monolithes" -> Steles.jauge(p, l, (a, b, x, k) -> jauge(p, s, a, b, x, k, 0));
            case "tapis" -> {
                boolean sur = xs.equals("tapis") && !vol(p);
                s.j = sur ? borne(s.j + 1.0 / 60) : borne(s.j - 0.05);
                if (sur && s.j >= 1) {
                    s.j = 0.2; BlockPos o = p.getOnPos();
                    for (BlockPos q : BlockPos.betweenClosed(o.offset(-1, 0, -1), o.offset(1, 0, 1))) { BlockState b = l.getBlockState(q); if (Mondes.x(b).equals("tapis")) { boolean eau = !l.getFluidState(q.below()).isEmpty(); BlockPos r = q.immutable(); if (eau) { l.setBlock(r, Blocks.WATER.defaultBlockState(), 3); repousse(l, r, b, 200 + l.random.nextInt(80)); } } }
                    son(l, o, SoundEvents.PLAYER_SPLASH, 1f, 0.7f);
                } else if (sur && p.tickCount % 8 == 0) l.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 0.1, p.getZ(), 6, 0.4, 0, 0.4, 0);
                jauge(p, s, "Tapis", s.j, sur ? s.j < 0.5 ? "Il s'enfonce" : "Avancez !" : "Les nénuphars durs tiennent", !sur ? BON : s.j < 0.5 ? VIF : DANGER, sur && s.j > 0.5 ? 2 : 0);
            }
            case "chronal" -> {
                BlockPos an = demi ? Mondes.proche(l, pied, 4, "ancre_temps") : null;
                if (demi) s.famille = an != null ? 1 : 0;
                boolean ok = s.famille == 1;
                if (c.avant(t) == 0 && !ok && !vol(p) && s.passe.size() >= 200) {
                    Vec3 q = new ArrayList<>(s.passe).get(s.passe.size() - 200);
                    l.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.9, 0.4, 0.1);
                    p.teleportTo(q.x, q.y, q.z); p.resetFallDistance(); s.passe.clear(); s.sante.clear();
                    son(p, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1f, 1.5f); PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("rembobine", p.blockPosition(), 0));
                }
                if (c.annonce(t) && sec) son(p, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.2f);
                jauge(p, s, c.annonce(t) ? "La boucle se ferme" : "Boucle", 1 - Math.max(0, c.avant(t)) / 2390.0, ok ? "Ancré dans le présent" : "Retour de dix secondes dans " + sec(c.avant(t)), ok ? BON : c.annonce(t) ? VIF : CALME, c.annonce(t) && !ok ? 1 : 0);
            }
            case "ruche" -> {
                boolean fam = t < s.famille;
                if (s.saisi > 0 && t >= s.saisi) { s.saisi = 0; if (!fam && !exempt(p)) essaim(p, l); }
                jauge(p, s, s.saisi > 0 ? "L'essaim arrive" : fam ? "De la famille" : "Ruche", s.saisi > 0 ? 1 - (s.saisi - t) / 200.0 : fam ? (s.famille - t) / 1200.0 : 0, s.saisi > 0 ? fam ? "Vous sentez comme elles : elles passeront" : "Frottez-vous à une fleur-phéromone" : fam ? sec(s.famille - t) : "Casser la cire donne l'alarme", s.saisi > 0 && !fam ? DANGER : fam ? BON : CALME, s.saisi > 0 && !fam ? 2 : 0);
            }
            case "sables" -> {
                boolean dedans = Mondes.x(l.getBlockState(pied)).equals("fluide") || Mondes.x(l.getBlockState(pied.above())).equals("fluide");
                boolean tete = Mondes.x(l.getBlockState(BlockPos.containing(p.getEyePosition()))).equals("fluide");
                double f = 0; if (dedans) { int n = 0; while (n < 9 && Mondes.x(l.getBlockState(pied.above(n))).equals("fluide")) n++; f = n - (p.getY() - pied.getY()); }
                s.j = borne(f / 1.7);
                if (tete && !vol(p)) { if (sec) { mal(p, combi(p) ? 1 : 3); } effet(p, MobEffects.BLINDNESS, 40, 0); }
                jauge(p, s, "Enfoncement", s.j, !dedans ? "Sur la roche, rien ne risque" : s.j < 0.35 ? "Ne vous arrêtez pas" : "Avancez, sautez, ou lancez un câble", !dedans ? BON : s.j < 0.35 ? VIF : DANGER, s.j > 0.6 ? 2 : 0);
            }
            case "magnetite" -> {
                int fe = fer(p);
                if (sec) { if (fe > 0) s.gueule = Mondes.proche(l, pied, 9, "aimant"); else s.gueule = null; }
                jauge(p, s, "Fer porté", Math.min(1, fe / 12.0), fe == 0 ? "Rien à craindre · boussole hors service" : s.gueule != null ? "La magnétite vous tire" : "Fer porté : armure, outils", fe == 0 ? BON : s.gueule != null ? DANGER : VIF, s.gueule != null ? 1 : 0);
                if (demi) PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("aimant", s.gueule == null ? BlockPos.ZERO : s.gueule, s.gueule == null ? 0 : fe));
            }
            case "carbone" -> {
                if (c.avant(t) == 0) eclair(p, l);
                jauge(p, s, c.annonce(t) ? "Éclair dans " + sec(c.avant(t)) : "Prochain éclair", 1 - Math.max(0, c.avant(t)) / 596.0, haut(p, l) ? "Vous êtes le point le plus haut" : "Il frappera la plus haute pointe", haut(p, l) ? DANGER : c.annonce(t) ? VIF : CALME, c.annonce(t) ? 1 : 0);
            }
            case "arrachement" -> {
                boolean tient = tient(l, p), toit = Mondes.couvert(l, p);
                if (c.actif(t)) { if (!tient) amorti(p, 40); if (sec && p.getY() > 300) mal(p, 6); jauge(p, s, "Arrachement", 1 - c.part(t), tient ? "Vous tenez" : toit ? "Le plafond vous retient" : "L'étoile vous prend", tient ? BON : toit ? VIF : DANGER, 2); }
                else if (c.annonce(t)) { if (sec) son(p, SoundEvents.BEACON_DEACTIVATE, 0.9f, 0.5f); jauge(p, s, "Arrachement dans " + sec(c.avant(t)), 1 - c.avant(t) / 300.0, tient ? "Accroché" : "Un crampon, un câble ou un plafond", tient ? BON : VIF, 1); }
                else jauge(p, s, "Prochain arrachement", 1 - c.avant(t) / 4500.0, sec(c.avant(t)), CALME, 0);
            }
            case "vapeur" -> {
                boolean on = p.isShiftKeyDown();
                if (on && s.immobile >= 0 && t > s.sonar && s.saisi == 0) {
                    s.sonar = t + 80; boolean echo = xs.equals("echo") || Mondes.proche(l, pied, 1, "echo") != null;
                    PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("sonar", pied, echo ? 64 : 18)); son(l, pied, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, echo ? 0.6f : 1.2f);
                    if (echo) Bete.alarme(l, p.position(), 40, p, 60, "ecouteur");
                }
                s.saisi = on ? 1 : 0;
                jauge(p, s, "Sonar", 1 - Math.max(0, s.sonar - t) / 80.0, t < s.sonar ? "Il se recharge" : "Accroupissez-vous d'un coup", t < s.sonar ? CALME : BON, 0);
            }
            default -> LoisNeuves.loi(p, l, m, s, t, pas, xs);
        }
    }

    /* ==================================================== détails des lois */

    /** Une source de lumière en main compte comme une lampe. */
    private static boolean eclaire(ServerPlayer p) { for (ItemStack st : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) if (st.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 7) return true; return false; }
    private static boolean leste(Player p) { return p.level().getBlockState(p.blockPosition().below()).getBlock() instanceof MondeBloc b && b.bloc().x.equals("lest"); }
    /** On a fait mal à la planète : tous ceux qui sont autour en répondent. */
    static void douleur(ServerLevel l, BlockPos b, double v) { if (!Mondes.loi(l).equals("chair")) return; for (ServerPlayer p : l.players()) if (p.blockPosition().distSqr(b) < 1600) { Etat s = etat(p); s.j = borne(s.j + v); if (s.j > 0.6) { s.j = 0.35; Bete.appeler(l, "anticorps", p, 3, 9, 1200); info(p, "Le sol envoie ses anticorps."); } } }
    /** Vrai si le joueur est accroché pendant l'arrachement (crampon à portée de main, câble SAFELINE, siège). */
    public static boolean tient(Level l, Player p) { return p.isPassenger() || Mondes.proche(l, p.blockPosition(), 2, "crampon") != null || !l.isClientSide && fr.wecraft.rebirth.safeline.Safeline.isTethered(p); }
    /** Un mur juste au vent arrête la rafale. */
    public static boolean abrite(Level l, Player p, long t) {
        Vec3 v = Mondes.vent(t), o = p.position().add(0, 0.9, 0);
        return l.clip(new net.minecraft.world.level.ClipContext(o, o.subtract(v.scale(3.5)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != net.minecraft.world.phys.HitResult.Type.MISS;
    }
    private static boolean ecran(ServerLevel l, Vec3 a, Vec3 b) { Vec3 d = b.subtract(a); int n = (int) (d.length() * 2); for (int i = 2; i < n; i++) if (Mondes.x(l.getBlockState(BlockPos.containing(a.add(d.scale(i / (double) n))))).equals("plomb")) return true; return false; }
    /** Pièces de fer portées ou en barre d'outils. */
    static int fer(Player p) {
        int n = 0;
        for (ItemStack st : p.getInventory().armor) if (estFer(st)) n += 3;
        for (int i = 0; i < 9; i++) if (estFer(p.getInventory().items.get(i))) n++;
        if (estFer(p.getOffhandItem())) n++;
        return n;
    }
    private static boolean estFer(ItemStack s) { if (s.isEmpty()) return false; var k = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()); return k.getNamespace().equals("minecraft") && (k.getPath().contains("iron") || k.getPath().contains("chain") || k.getPath().contains("anvil") || k.getPath().equals("bucket") || k.getPath().equals("shears")); }

    static void respirer(ServerPlayer p, double part) {
        p.setAirSupply(p.getMaxAirSupply());
        ItemStack ch = p.getItemBySlot(EquipmentSlot.CHEST);
        if (EvaSuitItem.isTank(ch)) LifepackItem.setOxygen(ch, Math.min(EvaSuitItem.capacity(ch), LifepackItem.oxygen(ch) + EvaSuitItem.capacity(ch) * part));
        ItemStack b = fr.wecraft.rebirth.health.Gear.lifepack(p);
        if (b.getItem() instanceof LifepackItem) LifepackItem.setOxygen(b, Math.min(LifepackItem.capacity(), LifepackItem.oxygen(b) + LifepackItem.capacity() * part));
    }

    /** Voyage par le réseau : le nœud suivant dans la direction du regard, à trois cases au plus. */
    private static void voyage(ServerPlayer p, ServerLevel l) {
        Vec3 v = p.getLookAngle().multiply(1, 0, 1).normalize(); int cx = Math.floorDiv(p.getBlockX(), 96), cz = Math.floorDiv(p.getBlockZ(), 96);
        BlockPos best = null; double q = 0.35;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { BlockPos n = Mondes.noeud(cx + i, cz + j); Vec3 d = new Vec3(n.getX() + 0.5 - p.getX(), 0, n.getZ() + 0.5 - p.getZ()); double len = d.length(); if (len < 24) continue; double a = d.normalize().dot(v) - len / 700; if (a > q) { q = a; best = n; } }
        if (best == null) { info(p, "Aucun nœud dans cette direction."); return; }
        l.getChunk(best.getX() >> 4, best.getZ() >> 4);
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, best.getX(), best.getZ());
        for (int k = y + 2; k > y - 12; k--) if (Mondes.x(l.getBlockState(new BlockPos(best.getX(), k, best.getZ()))).equals("noeud")) { y = k + 1; break; }
        son(l, p.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, 1f, 0.7f);
        l.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 80, 0.5, 1, 0.5, 0.1);
        p.teleportTo(l, best.getX() + 0.5, y + 0.1, best.getZ() + 0.5, p.getYRot(), p.getXRot()); p.resetFallDistance();
        son(l, p.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, 1f, 1f); PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("rembobine", p.blockPosition(), 1));
    }

    private static void roses(ServerPlayer p, ServerLevel l, boolean minuit) {
        var r = l.random; int x = p.getBlockX() + r.nextInt(49) - 24, z = p.getBlockZ() + r.nextInt(49) - 24;
        if (!l.hasChunk(x >> 4, z >> 4)) return;
        int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); BlockPos q = new BlockPos(x, y, z), b = q.below();
        BlockState d = l.getBlockState(b);
        if (minuit) { if (l.getBlockState(q).isAir() && d.is(Mondes.bloc("cendre_tiede"))) { l.setBlock(q, Mondes.etat("rose_de_verre"), 3); l.sendParticles(ParticleTypes.END_ROD, x + 0.5, y + 0.6, z + 0.5, 5, 0.2, 0.3, 0.2, 0.02); } }
        else for (BlockPos k : BlockPos.betweenClosed(b.offset(-3, -3, -3), b.offset(3, 3, 3))) if (l.getBlockState(k).is(Mondes.bloc("rose_de_verre"))) { l.destroyBlock(k.immutable(), false); break; }
    }

    private static void planter(ServerLevel l, ServerPlayer p, String x) {
        var r = l.random; int px = p.getBlockX() + r.nextInt(33) - 16, pz = p.getBlockZ() + r.nextInt(33) - 16; if (!l.hasChunk(px >> 4, pz >> 4)) return;
        BlockPos q = new BlockPos(px, l.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz), pz);
        if (l.getBlockState(q).isAir() && l.getBlockState(q.below()).getBlock() instanceof Mondes.Vivant) { l.setBlock(q, Mondes.etat("eclat_plante"), 3); son(l, q, SoundEvents.AMETHYST_CLUSTER_PLACE, 0.8f, 1.6f); }
    }

    /* ---------------- gueule végétale */
    public static void saisir(ServerPlayer p, BlockPos b) {
        Etat s = etat(p); long t = p.level().getGameTime();
        if (exempt(p) || s.gueule != null || t < s.libre || !Mondes.loi(p.level()).equals("carnivore")) return;
        s.gueule = b.immutable(); s.saisi = t; s.j = 0.35;
        ServerLevel l = p.serverLevel(); l.setBlock(b, l.getBlockState(b).setValue(MondeBloc.ACTIF, true), 3); son(l, b, SoundEvents.EVOKER_FANGS_ATTACK, 1f, 0.7f); mal(p, 2);
    }
    public static void ouvrir(ServerLevel l, BlockPos b, @Nullable Player par) {
        for (ServerPlayer q : l.players()) { Etat s = etat(q); if (b.equals(s.gueule) && q != par) { liberer(l, q, s); if (par instanceof ServerPlayer o) info(o, "La gueule s'ouvre."); } }
    }
    private static void liberer(ServerLevel l, ServerPlayer p, Etat s) {
        if (s.gueule == null) return;
        BlockState q = l.getBlockState(s.gueule); if (q.hasProperty(MondeBloc.ACTIF)) l.setBlock(s.gueule, q.setValue(MondeBloc.ACTIF, false), 3);
        son(l, s.gueule, SoundEvents.SLIME_BLOCK_BREAK, 1f, 0.8f); s.gueule = null; s.j = 0; s.libre = l.getGameTime() + 160; PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("libre", BlockPos.ZERO, 0));
    }
    private static void gueule(ServerPlayer p, ServerLevel l, Etat s, long t) {
        if (s.gueule == null) { jauge(p, s, "Gueules", 0, t < s.libre ? "Elles vous laissent un instant" : "Contournez les gueules rouges", t < s.libre ? BON : CALME, 0); return; }
        if (!Mondes.x(l.getBlockState(s.gueule)).equals("gueule") || p.distanceToSqr(Vec3.atCenterOf(s.gueule)) > 16) { liberer(l, p, s); return; }
        if (p.tickCount % 5 == 0) PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("saisi", s.gueule, 1));
        Vec3 c = Vec3.atBottomCenterOf(s.gueule).add(0, 1, 0); boolean calme = p.isShiftKeyDown() && p.position().distanceToSqr(c) < 0.09;
        s.j = borne(s.j + (calme ? -0.0125 : p.position().distanceToSqr(c) > 0.02 ? 0.012 : 0.002));
        if (p.tickCount % 30 == 0) { mal(p, 1 + (float) s.j * 3); son(l, s.gueule, SoundEvents.GENERIC_EAT, 0.8f, 0.6f); }
        if (s.j <= 0) { liberer(l, p, s); return; }
        jauge(p, s, "Étreinte", s.j, calme ? "Elle se relâche" : "Accroupi, immobile : elle vous oublie", calme ? BON : DANGER, 2);
    }

    /* ---------------- hydrogène */
    public static void embraser(ServerLevel l, BlockPos b, float f) {
        l.sendParticles(ParticleTypes.FLAME, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 90, 1.8, 1.4, 1.8, 0.12);
        l.explode(null, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, f, false, Level.ExplosionInteraction.NONE);
        for (Bete q : l.getEntitiesOfClass(Bete.class, new AABB(b).inflate(9), q -> q.espece().id.equals("nageuse_de_gaz"))) if (q.isAlive()) { q.discard(); plusTard(l, 6 + l.random.nextInt(8), () -> embraser(l, q.blockPosition(), 3f)); }
        for (BlockPos k : BlockPos.betweenClosed(b.offset(-3, -3, -3), b.offset(3, 3, 3))) if (Mondes.x(l.getBlockState(k)).equals("poche")) { BlockPos z = k.immutable(); l.removeBlock(z, false); plusTard(l, 4 + l.random.nextInt(8), () -> embraser(l, z, 2.2f)); }
    }
    /** Coup de feu : l'air s'enflamme, ou le troupeau charge. */
    public static void tir(ServerPlayer p) {
        String loi = Mondes.loi(p.level()); ServerLevel l = p.serverLevel();
        if (loi.equals("hydrogene")) { BlockPos b = BlockPos.containing(p.getEyePosition().add(p.getLookAngle().scale(2.5))); plusTard(l, 2, () -> embraser(l, b, 3f)); }
        else if (loi.equals("geants")) Bete.alarme(l, p.position(), 48, p, 260, "troupeau");
        else if (loi.equals("vapeur")) Bete.alarme(l, p.position(), 48, p, 260, "ecouteur");
        else LoisNeuves.bruit(p, loi.equals("nef") ? 1 : 0.3);
    }

    /* ---------------- électricité */
    public static void decharger(ServerPlayer p, BlockPos b) {
        Etat s = etat(p); if (s.j < 0.05) return;
        ServerLevel l = p.serverLevel(); ItemStack ch = p.getItemBySlot(EquipmentSlot.CHEST);
        if (ch.getItem() instanceof EvaSuitItem) { Suit.setPower(ch, Math.min(1, Suit.power(ch) + s.j * 0.5)); info(p, "Décharge : batterie de la combinaison à " + Math.round(Suit.power(ch) * 100) + " %"); }
        else info(p, "Déchargé.");
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.3); son(l, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7f, 1.8f);
        s.j = 0;
    }
    private static void foudre(ServerPlayer p, ServerLevel l) {
        LivingEntity cible = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9), e -> e != p && e.isAlive() && !(e instanceof Player q && (q.isCreative() || q.isSpectator()))).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        Vec3 a = p.getEyePosition(), b = cible != null ? cible.getBoundingBox().getCenter() : a.add(l.random.nextGaussian() * 3, -1.2, l.random.nextGaussian() * 3);
        for (int i = 0; i <= 24; i++) { Vec3 q = a.lerp(b, i / 24.0); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x + l.random.nextGaussian() * 0.12, q.y + l.random.nextGaussian() * 0.12, q.z + l.random.nextGaussian() * 0.12, 2, 0, 0, 0, 0); }
        son(l, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4f, 1f); mal(p, 4); use(p, 0.04);
        if (cible != null) cible.hurt(l.damageSources().lightningBolt(), 6);
        effet(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
    }

    /* ---------------- monde de carbone */
    private static boolean haut(ServerPlayer p, ServerLevel l) { return p.getY() + 0.5 >= sommet(p, l).getY() && !Mondes.couvert(l, p); }
    private static BlockPos sommet(ServerPlayer p, ServerLevel l) {
        long k = p.level().getGameTime() / 20; Etat s = etat(p);
        if (s.gueule != null && s.repos == k) return s.gueule;
        BlockPos best = null;
        for (int dx = -24; dx <= 24; dx += 2) for (int dz = -24; dz <= 24; dz += 2) { int x = p.getBlockX() + dx, z = p.getBlockZ() + dz; if (!l.hasChunk(x >> 4, z >> 4)) continue; int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1; BlockPos q = new BlockPos(x, y, z); int v = y + (Mondes.x(l.getBlockState(q)).equals("pointe") ? 14 : 0); if (best == null || v > best.getY()) best = new BlockPos(x, v, z); }
        s.repos = k; return s.gueule = best == null ? p.blockPosition() : best;
    }
    private static void eclair(ServerPlayer p, ServerLevel l) {
        BlockPos h = sommet(p, l); boolean moi = haut(p, l);
        BlockPos q = moi ? p.blockPosition().below() : new BlockPos(h.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING, h.getX(), h.getZ()) - 1, h.getZ());
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(l); if (b == null) return;
        b.moveTo(Vec3.atBottomCenterOf(q.above())); b.setVisualOnly(true); l.addFreshEntity(b);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(q).inflate(4))) if (e instanceof ServerPlayer o) { mal(o, 9); use(o, 0.08); } else if (!(e instanceof Bete)) e.hurt(l.damageSources().lightningBolt(), 9);
        int n = 0;   // le charbon frappé devient diamant
        for (BlockPos k : BlockPos.betweenClosed(q.offset(-2, -4, -2), q.offset(2, 0, 2))) { String x = Mondes.x(l.getBlockState(k)); if ((x.equals("graphite") || x.equals("pointe")) && l.random.nextInt(x.equals("pointe") ? 2 : 5) == 0 && n < 5) { l.setBlock(k.immutable(), Mondes.etat("fulgurite"), 3); n++; } }
    }

    /* ---------------- chair, cire */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel l) || p.isCreative()) return;
        String x = Mondes.x(e.getState()), loi = Mondes.loi(l); Etat s = etat(p);
        if (x.equals("chair") && loi.equals("chair")) {
            BlockState b = e.getState(); repousse(l, e.getPos().immutable(), b, 160 + l.random.nextInt(140));
            s.j = borne(s.j + 0.13); l.sendParticles(ParticleTypes.CRIMSON_SPORE, e.getPos().getX() + 0.5, e.getPos().getY() + 0.5, e.getPos().getZ() + 0.5, 14, 0.4, 0.4, 0.4, 0.05); son(l, e.getPos(), SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.35f, 0.7f);
            if (s.j > 0.6) { s.j = 0.35; Bete.appeler(l, "anticorps", p, 3, 9, 1200); info(p, "Le sol envoie ses anticorps."); }
        } else if (x.equals("cire") && loi.equals("ruche")) { if (s.saisi == 0) { s.saisi = l.getGameTime() + 200; son(l, e.getPos(), SoundEvents.BEEHIVE_DRIP, 1.4f, 0.5f); info(p, "L'alarme est donnée : dix secondes."); } }
        else if (loi.equals("hydrogene") && x.equals("poche") && p.isOnFire()) embraser(l, e.getPos(), 3f);
        else if (loi.equals("nef")) LoisNeuves.bruit(p, e.getState().getSoundType(l, e.getPos(), p) == net.minecraft.world.level.block.SoundType.SNOW ? 0.04 : 0.16);
    }
    public static void calmer(ServerPlayer p, BlockPos b) { etat(p).j = 0; ServerLevel l = p.serverLevel(); l.sendParticles(ParticleTypes.HEART, b.getX() + 0.5, b.getY() + 1.2, b.getZ() + 0.5, 6, 0.4, 0.3, 0.4, 0); son(l, b, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1f, 0.6f); for (Bete q : l.getEntitiesOfClass(Bete.class, new AABB(b).inflate(24), q -> q.espece().id.equals("anticorps"))) q.discard(); info(p, "Le sol s'apaise."); }
    public static void pheromone(ServerPlayer p) { Etat s = etat(p); s.famille = p.level().getGameTime() + 1200; Bete.pardon(p); info(p, "Vous sentez la ruche : une minute de paix."); }
    /** Le faux-bourdon parle pour vous : l'essaim attend dix secondes de plus, une fois par alarme. */
    static void repit(ServerPlayer p) { Etat s = etat(p); if (s.saisi > 0 && s.repos != s.saisi) { s.saisi += 200; s.repos = s.saisi; } }
    public static boolean famille(Player p) { Etat s = ETATS.get(p.getUUID()); return s != null && Mondes.loi(p.level()).equals("ruche") && p.level().getGameTime() < s.famille; }
    private static void essaim(ServerPlayer p, ServerLevel l) { Bete.appeler(l, "ouvriere", p, 4, 12, 700); son(l, p.blockPosition(), SoundEvents.BEE_LOOP_AGGRESSIVE, 1.5f, 0.8f); }

    /* ---------------- temps */
    public static void rembobiner(ServerPlayer p, BlockPos b) {
        Etat s = etat(p); long t = p.level().getGameTime();
        if (!Mondes.loi(p.level()).equals("chronal")) { info(p, "Loin de Kepler-62 f, le cristal ne fait que luire."); return; }
        if (t < s.libre) { info(p, "Le cristal se recharge : " + sec(s.libre - t) + "."); return; }
        if (s.passe.size() < 40) return;
        s.libre = t + 1200; Vec3 q = s.passe.peekFirst(); float h = s.sante.peekFirst();
        p.teleportTo(q.x, q.y, q.z); p.setHealth(Math.max(p.getHealth(), Math.min(p.getMaxHealth(), h))); p.resetFallDistance(); s.passe.clear(); s.sante.clear();
        son(p, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1f, 1.4f); PacketDistributor.sendToPlayer(p, new MondePayloads.Signal("rembobine", p.blockPosition(), 0)); info(p, "Quinze secondes plus tôt.");
    }

    /* ---------------- vent */
    private static void orgue(ServerPlayer p, ServerLevel l) {
        BlockPos o = Mondes.proche(l, p.blockPosition(), 14, "orgue"); Vec3 at = o == null ? p.position() : Vec3.atCenterOf(o); int[] n = {0, 7, 12, 3};
        for (int i = 0; i < 4; i++) { int k = i; plusTard(l, i * 8, () -> p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_DIDGERIDOO, SoundSource.AMBIENT, at.x, at.y, at.z, 3f, (float) Math.pow(2, (n[k] - 10) / 12.0), l.random.nextLong()))); }
    }

    /* ==================================================== chutes et pesanteur */
    /** Pas de dégâts de chute pendant ce temps : c'est le monde qui a lancé le joueur. */
    static void amorti(ServerPlayer p, int ticks) { Etat s = etat(p); s.amorti = Math.max(s.amorti, p.level().getGameTime() + ticks); }
    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        String loi = Mondes.loi(p.level()); if (loi.isEmpty()) return;
        if (p.level().getGameTime() < etat(p).amorti) e.setDamageMultiplier(loi.equals("arrachement") ? 0.35f : 0.1f);
    }
    /** Pesanteur du lieu pour ce joueur ; base : celle de la planète. */
    public static double pesanteur(ServerLevel l, net.minecraft.world.entity.Entity e, double base) {
        String loi = Mondes.loi(l); long t = l.getGameTime();
        if (loi.equals("marees_g")) return e instanceof Player p && (leste(p) || Mondes.x(l.getBlockState(p.getOnPos())).equals("lest")) ? 1.0 : Math.round(Mondes.maree(t) * 20) / 20.0;
        if (loi.equals("arrachement") && Mondes.cycle(loi).actif(t) && !(e instanceof Player p && tient(l, p))) return 0;
        return base;
    }

    /** Jusqu'où l'on voit, brume du monde comprise. */
    private static double voit(String loi) { return switch (loi) { case "vapeur" -> 32; case "minuit" -> 80; case "nuit" -> 84; case "carnivore" -> 105; case "carbone", "radiation" -> 110; case "nef", "croute" -> 120; case "silence", "chair", "mycelium" -> 130; case "hydrogene" -> 140; case "resine", "sommeil" -> 150; default -> 180; }; }
    /** À appeler quand quelqu'un approche : le point d'arrivée se cherche en arrière-plan. */
    public static java.util.concurrent.CompletableFuture<List<fr.wecraft.rebirth.monde.gen.Arrivee.Lieu>> prevoir(ServerLevel l, Vec3 pos) {
        Mondes.Monde m = Mondes.de(l); return m == null ? java.util.concurrent.CompletableFuture.completedFuture(List.of()) : fr.wecraft.rebirth.monde.terrain.Planete.de(m.id).lieux(pos.x, pos.z, m.loi.equals("enclume"), voit(m.loi));
    }
    /** Le point d'arrivée est-il trouvé ? Sinon la recherche est lancée, et l'on repassera dans un instant : le serveur n'attend jamais. */
    public static boolean pret(ServerLevel l, Vec3 pos) { return prevoir(l, pos).isDone(); }
    private static final List<Object[]> VUES = new ArrayList<>();
    /**
     * Où poser quelqu'un qui arrive : un endroit dégagé, au sec, face à ce que le lieu a de plus grand ; sur une île plutôt que dans le
     * gouffre, sous une bulle quand il n'y a d'air que là. Le générateur propose, le vrai terrain confirme.
     */
    public static Vec3 arrivee(ServerLevel l, Vec3 pos) {
        Mondes.Monde m = Mondes.de(l); if (m == null) return pos;
        List<fr.wecraft.rebirth.monde.gen.Arrivee.Lieu> t; try { t = prevoir(l, pos).join(); } catch (RuntimeException e) { RebirthMod.LOGGER.error("Point d'arrivée introuvable sur {}", m.id, e); t = List.of(); }
        for (int i = 0; i < Math.min(14, t.size()); i++) {
            var k = t.get(i); BlockPos p = new BlockPos(k.x(), k.y(), k.z()); if (!posable(l, p)) continue;
            for (int j = 1; j < 20 && l.hasNearbyAlivePlayer(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 1.1); j++) { BlockPos q = new BlockPos(k.x() + Mth.floor(Math.cos(j * 2.4) * 1.5 * Math.sqrt(j) + 0.5), k.y(), k.z() + Mth.floor(Math.sin(j * 2.4) * 1.5 * Math.sqrt(j) + 0.5)); for (int h = 1; h >= -1; h--) if (posable(l, q.above(h))) { p = q.above(h); break; } }   // un équipage arrive côte à côte, pas empilé
            synchronized (VUES) { VUES.add(new Object[]{l.dimension(), p, k.cap(), k.pente()}); if (VUES.size() > 40) VUES.remove(0); }
            return new Vec3(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5);
        }
        int x = Mth.floor(pos.x), z = Mth.floor(pos.z); l.getChunk(x >> 4, z >> 4); return new Vec3(x + 0.5, Math.max(8, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z)) + 0.1, z + 0.5);
    }
    private static boolean posable(ServerLevel l, BlockPos p) {
        l.getChunk(p.getX() >> 4, p.getZ() >> 4); BlockState b = l.getBlockState(p.below());
        if (!b.isFaceSturdy(l, p.below(), net.minecraft.core.Direction.UP) || List.of("fluide", "gueule", "vesse", "tapis", "croute", "geyser", "fusion", "resine").contains(Mondes.x(b))) return false;
        for (int j = 0; j < 3; j++) if (!l.getBlockState(p.above(j)).getCollisionShape(l, p.above(j)).isEmpty() || !l.getFluidState(p.above(j)).isEmpty()) return false; return true;
    }

    /** Où regarder en se posant, choisi avec le point d'arrivée : {cap, inclinaison}, ou null. */
    @Nullable public static float[] regard(ServerLevel l, Vec3 pos) {
        synchronized (VUES) { for (int i = VUES.size() - 1; i >= 0; i--) { Object[] v = VUES.get(i); if (v[0] == l.dimension() && ((BlockPos) v[1]).distToCenterSqr(pos.x, pos.y, pos.z) < 4) return new float[]{(float) v[2], (float) v[3]}; } } return null;
    }
    /** Où faire entrer une navette de cette taille : au-dessus des montagnes et des géants. */
    public static Vec3 survol(ServerLevel l, Vec3 at, double large, double haute, int sortie) {
        Mondes.Monde m = Mondes.de(l); if (m == null) return at; int[] q = fr.wecraft.rebirth.monde.gen.Arrivee.survol(fr.wecraft.rebirth.monde.terrain.Planete.de(m.id).g, at.x, at.z, large, (int) (sortie - haute * 2 - 44));
        return new Vec3(q[0] + 0.5, Math.min(Math.max(at.y, q[2] + 24 + haute), Math.max(q[2] + haute, sortie - haute - 12)), q[1] + 0.5);
    }

    /** Vérifications sans joueur : horloges, blocs, étiquettes de comportement. */
    public static String selfTest(ServerLevel l) {
        if (Mondes.MONDES.size() != 40) return "mondes : " + Mondes.MONDES.size();
        for (Mondes.Monde m : Mondes.MONDES.values()) {
            for (Mondes.Bloc b : m.blocs) if (Mondes.bloc(b.id) == Blocks.AIR) return "bloc absent : " + b.id;
            var d = l.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, RebirthMod.id(m.id))); if (d == null) return "dimension absente : " + m.id;
            var pl = fr.wecraft.rebirth.monde.terrain.Planete.de(m.id); pl.etats(); if (!fr.wecraft.rebirth.monde.terrain.Planete.INCONNUS.isEmpty()) return m.id + " : blocs inconnus " + fr.wecraft.rebirth.monde.terrain.Planete.INCONNUS;
            if (pl.g.biomes.size() != m.biomes.size() || d.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() != m.biomes.size()) return "biomes : " + m.id;
            if (fr.wecraft.rebirth.nav.NavCatalog.loadDefault().planetForDimension("rebirth:" + m.id) == null) return "fiche absente : " + m.id;
        }
        for (Mondes.Espece e : Mondes.ESPECES.values()) if (!Mondes.MONDES.containsKey(e.monde)) return "espèce sans monde : " + e.id;
        Mondes.Cycle c = Mondes.cycle("vents"); if (c.avant(0) != 500 || !c.annonce(430) || !c.actif(520) || c.actif(499)) return "horloge des vents";
        if (Math.abs(Mondes.maree(600) - 1.8) > 1e-6 || Math.abs(Mondes.maree(1800) - 0.2) > 1e-6) return "marées";
        String a = Compagnon.selfTest(); if (a != null) return a;
        for (Mondes.Monde m : Mondes.MONDES.values()) if (m.vie != Mondes.ESPECES.values().stream().anyMatch(e -> e.monde.equals(m.id) && !java.util.Set.of("bal_masque", "gardien_de_stele", "papillon_d_hier").contains(e.id))) return "vie : " + m.id;
        return null;
    }
}
