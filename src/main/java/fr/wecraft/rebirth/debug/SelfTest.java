package fr.wecraft.rebirth.debug;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.spongepowered.asm.mixin.MixinEnvironment;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.gravity.GravityZoneManager;
import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Auto-test utilisé par la CI uniquement (propriété système {@code rebirth.selftest=true}) :
 * force l'application de tous les mixins, vérifie qu'une entité bascule dans une zone de gravité, puis arrête le serveur.
 * Résultat dans les logs : REBIRTH_SELFTEST_OK ou REBIRTH_SELFTEST_FAIL.
 */
public final class SelfTest {
    private Pig pig;
    private int ticks = -1;
    private boolean sawNorth;

    public static boolean enabled() {
        return Boolean.getBoolean("rebirth.selftest");
    }

    public static void init() {
        if (enabled()) NeoForge.EVENT_BUS.register(new SelfTest());
    }

    /**
     * Charge toutes les classes ciblées par des mixins (liste rebirth-mixin-targets.txt) :
     * c'est au chargement que Mixin applique les injections, donc un mixin cassé lève une erreur ici.
     */
    public static boolean auditMixins(boolean includeClient) {
        boolean ok = true;
        int loaded = 0;
        try (InputStream in = SelfTest.class.getResourceAsStream("/rebirth-mixin-targets.txt")) {
            if (in == null) throw new IllegalStateException("rebirth-mixin-targets.txt manquant");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String[] parts = line.trim().split(" ");
                if (parts.length != 2) continue;
                if (parts[0].equals("client") && !includeClient) continue;
                try {
                    Class.forName(parts[1], true, SelfTest.class.getClassLoader());
                    loaded++;
                } catch (Throwable t) {
                    ok = false;
                    RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL mixin target {}", parts[1], t);
                }
            }
        } catch (Exception e) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL mixin audit", e);
            return false;
        }
        try {
            MixinEnvironment.getCurrentEnvironment().audit();
        } catch (Throwable t) {
            RebirthMod.LOGGER.warn("Audit Mixin indisponible : {}", t.toString());
        }
        RebirthMod.LOGGER.info("REBIRTH_MIXIN_AUDIT_DONE loaded={} ok={}", loaded, ok);
        return ok;
    }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        // Le test serveur ne tourne que sur le serveur dédié (pas dans le monde de test visuel du client)
        if (!server.isDedicatedServer()) return;
        if (!auditMixins(false)) {
            server.halt(false);
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        // Monde spatial : vide, apparition à Y=100, apesanteur
        boolean voidWorld = level.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource flat
                && flat.settings().getLayersInfo().isEmpty();
        boolean zeroG = fr.wecraft.rebirth.atmosphere.CompartmentManager.defaultGravity(level) == 0.0;
        fr.wecraft.rebirth.space.Hyperspace.start(server, 10, Direction.NORTH);
        boolean jump = fr.wecraft.rebirth.space.Hyperspace.isActive();
        fr.wecraft.rebirth.space.Hyperspace.stop(server);
        if (voidWorld && spawn.getY() == 100 && zeroG && jump && !fr.wecraft.rebirth.space.Hyperspace.isActive()) {
            RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK space spawn={}", spawn);
        } else {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL space voidWorld={} spawn={} zeroG={} jump={}", voidWorld, spawn, zeroG, jump);
        }
        BlockPos base = new BlockPos(spawn.getX(), level.getMaxBuildHeight() - 20, spawn.getZ());

        GravityZoneManager.get(level).put(level, GravityZone.of("selftest", base.offset(-4, -4, -4), base.offset(4, 4, 4),
                new Vec3(0, 0, -1), 1.0));
        {
            // Formes tournées : une dalle du bas, gravité vers le nord → plaquée contre la face nord du bloc.
            BlockPos sp = base.offset(3, 3, 3);
            level.setBlock(sp, net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState(), 3);
            net.minecraft.world.phys.AABB b = level.getBlockState(sp).getCollisionShape(level, sp, net.minecraft.world.phys.shapes.CollisionContext.empty()).bounds();
            net.minecraft.world.phys.AABB o = level.getBlockState(sp).getShape(level, sp).bounds();
            boolean okShape = Math.abs(b.maxZ - 0.5) < 1e-3 && Math.abs(b.maxY - 1) < 1e-3 && b.minZ < 1e-3 && Math.abs(o.maxZ - 0.5) < 1e-3;
            level.setBlock(sp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            if (okShape) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK gravityshape {}", b);
            else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gravityshape collision={} outline={}", b, o);
        }
        pig = EntityType.PIG.create(level);
        if (pig == null) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL cannot create entity");
            server.halt(false);
            return;
        }
        pig.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, 0, 0);
        level.addFreshEntity(pig);
        ticks = 0;
    }

    private int airlockWait = -1;
    private GasSelfTest gasTest;
    private DecompressionSelfTest decompressionTest;
    private NavSelfTest navTest;

    /** Fichier des métiers : créé au démarrage depuis la liste des postes, chefs et niveaux présents. */
    private static void checkJobs() {
        var all = fr.wecraft.rebirth.work.Jobs.all();
        var cap = fr.wecraft.rebirth.work.Jobs.byName("Capitaine");
        var mag = fr.wecraft.rebirth.work.Jobs.byName("Magasinier");
        if (all.size() < 50 || cap == null || !cap.chief() || cap.level() != 7 || mag == null || all.stream().anyMatch(j -> j.description().isEmpty() || j.tasks().size() < 3))
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL metiers : {} métier(s), capitaine {}", all.size(), cap);
        else RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK metiers {} ({})", all.size(), fr.wecraft.rebirth.work.Jobs.file());
    }

    /** Sauvegarde hors monde : config.dat et joueurs.dat écrits et relisibles, avec des données Rebirth. */
    private static void checkBackup(net.minecraft.server.MinecraftServer srv) {
        try {
            String bad = fr.wecraft.rebirth.backup.Shift.check();
            if (bad != null) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL décalage de sauvegarde : {}", bad); else RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK décalage de sauvegarde");
            String sum = fr.wecraft.rebirth.backup.SaveTransfer.export(srv, true, true);
            java.nio.file.Path root = srv.getServerDirectory().resolve(fr.wecraft.rebirth.backup.SaveTransfer.DIR);
            java.nio.file.Path last;
            try (var s = java.nio.file.Files.list(root)) { last = s.filter(java.nio.file.Files::isDirectory).max(java.util.Comparator.naturalOrder()).orElse(null); }
            net.minecraft.nbt.CompoundTag c = net.minecraft.nbt.NbtIo.readCompressed(last.resolve("config.dat"), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            if (c.getCompound("data").isEmpty()) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL backup config vide : {}", sum);
            else if (!java.nio.file.Files.isRegularFile(last.resolve("joueurs.dat"))) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL backup joueurs.dat absent");
            else RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK backup {} dims {}", sum.replace('\n', ' '), c.getCompound("data").getAllKeys());
        } catch (Exception e) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL backup {}", e.toString());
        }
    }
    private ScreenSelfTest screenTest;
    private DamageSelfTest damageTest;
    private EjectSelfTest ejectTest;
    private AirlockSelfTest prefabTest;
    private SalleSelfTest salleTest;

    @SubscribeEvent
    public void onTick(ServerTickEvent.Post event) {
        if (prefabTest != null) {
            if (prefabTest.tick()) {
                prefabTest = null;
                event.getServer().halt(false);
            }
            return;
        }
        if (ejectTest != null) {
            if (ejectTest.tick()) {
                ejectTest = null;
                salleTest = new SalleSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (salleTest != null) {
            if (salleTest.tick()) {
                salleTest = null;
                prefabTest = new AirlockSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (damageTest != null) {
            if (damageTest.tick()) {
                damageTest = null;
                ejectTest = new EjectSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (screenTest != null) {
            if (screenTest.tick()) {
                screenTest = null;
                damageTest = new DamageSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (navTest != null) {
            if (navTest.tick()) {
                navTest = null;
                checkBackup(event.getServer());
                checkJobs();
                String eco = fr.wecraft.rebirth.eco.Eco.selfTest(event.getServer());
                if (eco == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK economie"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL economie : {}", eco);
                String sk = fr.wecraft.rebirth.suit.SuitKind.selfTest(event.getServer().overworld());
                if (sk == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK combinaisons"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL combinaisons {}", sk);
                String mo = fr.wecraft.rebirth.monde.Lois.selfTest(event.getServer().overworld());
                if (mo == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK mondes"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL mondes {}", mo);
                                String zn = fr.wecraft.rebirth.zone.Protected.selfTest(event.getServer().overworld());
                if (zn == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK zones"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL zones {}", zn);
                String par = fr.wecraft.rebirth.parcel.Parcels.selfTest(event.getServer());
                if (par == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK colis"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL colis {}", par);
                String mod = fr.wecraft.rebirth.staff.Moderation.selfTest();
                if (mod == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK moderation"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL moderation {}", mod);
                String soc = fr.wecraft.rebirth.chip.ChipApps.selfTest(event.getServer());
                if (soc == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK puce_applis"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL puce_applis : {}", soc);
                String dro = DroneSelfTest.run(event.getServer().overworld());
                if (dro == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK drone"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL drone : {}", dro);
                String atl = fr.wecraft.rebirth.atlas.Atlas.selfTest(event.getServer());
                if (atl == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK atlas"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL atlas {}", atl);
                String fus = SystemesSelfTest.run(event.getServer().overworld(), new net.minecraft.core.BlockPos(60, 180, 60));
                if (fus == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK systemes"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL systemes {}", fus);
                String soi = fr.wecraft.rebirth.health.Health.selfTest();
                if (soi == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK soins"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL soins : {}", soi);
                String vot = fr.wecraft.rebirth.chip.Votes.selfTest();
                if (vot == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK votes"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL votes : {}", vot);
                String com = fr.wecraft.rebirth.comms.Comms.selfTest(); if (com == null) com = fr.wecraft.rebirth.pa.SouffleFilter.selfTest();
                if (com == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK communications"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL communications : {}", com);
                screenTest = new ScreenSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (decompressionTest != null) {
            if (decompressionTest.tick()) {
                decompressionTest = null;
                navTest = new NavSelfTest(event.getServer());
            }
            return;
        }
        if (gasTest != null) {
            if (gasTest.tick()) {
                gasTest = null;
                decompressionTest = new DecompressionSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (airlockWait >= 0) {
            if (--airlockWait <= 0) {
                airlockWait = -1;
                checkAirlock(event.getServer());
                gasTest = new GasSelfTest(event.getServer().overworld());
            }
            return;
        }
        if (ticks < 0) return;
        // L'entité bascule puis « tombe » vers le nord, jusqu'à sortir de la zone : on enregistre la bascule au vol.
        if (GravityChangerAPI.getGravityDirection(pig) == Direction.NORTH) sawNorth = true;
        if (++ticks < 60 && !sawNorth) return;
        ticks = -1;
        if (sawNorth && pig.isAlive()) {
            RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK gravity=north pos={}", pig.position());
            testSection(event.getServer());
            // Le sas est construit au premier tick puis scanné : on le vérifie un peu plus tard
            airlockWait = 100;
            return;
        }
        RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gravity={} alive={} pos={}",
                GravityChangerAPI.getGravityDirection(pig), pig.isAlive(), pig.position());
        event.getServer().halt(false);
    }

    /** Meridian mobile : en avançant et en virant, les astres se déplacent autour du vaisseau, à distance cohérente. */
    public static void checkMotion(MinecraftServer server) {
        try {
            var sys = fr.wecraft.rebirth.nav.Navigation.currentSystem();
            var planet = sys == null || sys.planets.isEmpty() ? null : sys.planets.get(0);
            if (planet == null) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL motion aucune planète"); return; }
            fr.wecraft.rebirth.nav.ShipMotion.reset();
            net.minecraft.world.phys.Vec3 a = fr.wecraft.rebirth.nav.ShipMotion.anchor();
            net.minecraft.world.phys.Vec3 w0 = fr.wecraft.rebirth.nav.ShipMotion.world(planet.pos);   // orbites ignorées : position catalogue
            fr.wecraft.rebirth.nav.ShipMotion.command(1, 1);
            for (int i = 0; i < 400; i++) fr.wecraft.rebirth.nav.ShipMotion.tick(server);
            net.minecraft.world.phys.Vec3 w1 = fr.wecraft.rebirth.nav.ShipMotion.world(planet.pos);
            net.minecraft.world.phys.Vec3 S = fr.wecraft.rebirth.nav.ShipMotion.shipPos();
            double dWorld = w1.distanceTo(a), dSys = S.distanceTo(new net.minecraft.world.phys.Vec3(planet.x(), planet.y(), planet.z()));
            double speed = fr.wecraft.rebirth.nav.ShipMotion.speed(), yaw = fr.wecraft.rebirth.nav.ShipMotion.yaw();
            fr.wecraft.rebirth.nav.ShipMotion.reset();
            if (speed > 1 && Math.abs(yaw) > 0.01 && w1.distanceTo(w0) > 10 && Math.abs(dWorld - dSys) < 1e-6)
                RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK motion speed={} yaw={} moved={}", speed, yaw, w1.distanceTo(w0));
            else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL motion speed={} yaw={} moved={} dW={} dS={}", speed, yaw, w1.distanceTo(w0), dWorld, dSys);
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL motion", t);
        }
    }

    /** Pilote automatique : le vaisseau se tourne vers la planète visée et s'en rapproche. */
    public static void checkAutopilot(MinecraftServer server) {
        try {
            var sys = fr.wecraft.rebirth.nav.Navigation.currentSystem();
            var planet = sys == null || sys.planets.isEmpty() ? null : sys.planets.get(sys.planets.size() / 2);
            if (planet == null) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL autopilot aucune planète"); return; }
            fr.wecraft.rebirth.nav.ShipMotion.reset();
            fr.wecraft.rebirth.nav.ShipMotion.setAutoTarget(planet.id);
            double[] q0 = planet.posAt(fr.wecraft.rebirth.nav.Navigation.time());
            net.minecraft.world.phys.Vec3 S0 = fr.wecraft.rebirth.nav.ShipMotion.shipPos();
            double d0 = Math.hypot(q0[0] - S0.x, q0[2] - S0.z);
            for (int i = 0; i < 3600; i++) fr.wecraft.rebirth.nav.ShipMotion.tick(server);
            double[] q = planet.posAt(fr.wecraft.rebirth.nav.Navigation.time());
            net.minecraft.world.phys.Vec3 S = fr.wecraft.rebirth.nav.ShipMotion.shipPos();
            net.minecraft.world.phys.Vec3 h = fr.wecraft.rebirth.nav.ShipFrame.heading(fr.wecraft.rebirth.nav.ShipMotion.forward(), fr.wecraft.rebirth.nav.ShipMotion.yaw());
            double tx = q[0] - S.x, tz = q[2] - S.z, d1 = Math.hypot(tx, tz);
            double err = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (tx * h.x + tz * h.z) / Math.max(1e-9, d1 * Math.hypot(h.x, h.z))))));
            String target = fr.wecraft.rebirth.nav.ShipMotion.autoTarget();
            fr.wecraft.rebirth.nav.ShipMotion.setAutoTarget(null);
            fr.wecraft.rebirth.nav.ShipMotion.reset();
            if (err < 12 && d1 < d0 - 100) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK autopilot err={} d0={} d1={} target={}", err, d0, d1, target);
            else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL autopilot err={} d0={} d1={} target={}", err, d0, d1, target);
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL autopilot", t);
        }
    }

    /** Sas d'apparition : compartiment étanche et respirable autour du point d'apparition. */
    private static void checkAirlock(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        BlockPos spawn = fr.wecraft.rebirth.space.SpaceEvents.SPAWN;
        var airlock = fr.wecraft.rebirth.atmosphere.CompartmentManager.get(ow).at(spawn);
        boolean vacuum = fr.wecraft.rebirth.atmosphere.CompartmentManager.isVacuumDimension(ow);
        if (vacuum && airlock != null && airlock.status() == fr.wecraft.rebirth.atmosphere.Compartment.Status.SEALED
                && airlock.o2KPa() > 20) {
            RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK airlock volume={} o2={}", airlock.volume(), airlock.o2KPa());
            checkMotion(server);
            checkAutopilot(server);
            try {   // bouclier : un générateur signalé → montée en charge, puis impacts jusqu'à la surcharge
                var lvl = server.overworld();
                for (int i = 0; i < 130; i++) { fr.wecraft.rebirth.shield.ForceField.report(lvl, net.minecraft.core.BlockPos.ZERO); fr.wecraft.rebirth.shield.ForceField.tick(server); }
                boolean up = fr.wecraft.rebirth.shield.ForceField.up();
                for (int i = 0; i < 20; i++) fr.wecraft.rebirth.shield.ForceField.hit(server, lvl, net.minecraft.world.phys.Vec3.ZERO, 0.08f);
                boolean over = fr.wecraft.rebirth.shield.ForceField.overloaded(server);
                if (up && over) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK shield");
                else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL shield up={} overload={}", up, over);
            } catch (Throwable t) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL shield", t); }
            try {   // horloge des astres : ×100, puis avance de 2 h, puis retour au normal
                double t0 = fr.wecraft.rebirth.nav.Navigation.time();
                fr.wecraft.rebirth.nav.Navigation.setClock(100, 0);
                long tk = server.overworld().getGameTime();
                double d = fr.wecraft.rebirth.nav.NavClock.at(tk + 20) - fr.wecraft.rebirth.nav.NavClock.at(tk);
                fr.wecraft.rebirth.nav.Navigation.setClock(100, 7200);
                double t2 = fr.wecraft.rebirth.nav.Navigation.time();
                fr.wecraft.rebirth.nav.Navigation.setClock(1, -7200);
                double t3 = fr.wecraft.rebirth.nav.Navigation.time();
                if (Math.abs(d - 100) < 1e-6 && t2 - t0 >= 7200 && Math.abs(t3 - t0) < 1 && fr.wecraft.rebirth.nav.NavClock.factor == 1)
                    RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK clock d={} t0={} t2={} t3={}", d, t0, t2, t3);
                else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL clock d={} t0={} t2={} t3={}", d, t0, t2, t3);
            } catch (Throwable t) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL clock", t); }
        } else {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL airlock vacuum={} compartment={} vent={} be={} wall={}", vacuum,
                    airlock == null ? "aucun" : airlock.status() + " o2=" + airlock.o2KPa(),
                    ow.getBlockState(spawn.above(5)), ow.getBlockEntity(spawn.above(5)), ow.getBlockState(spawn.below()));
        }
    }

    /** Crée une section pivotée (sol = nord) et vérifie stockage, vidage du vaisseau et collisions projetées. */
    private static boolean testSection(MinecraftServer server) {
        try {
            ServerLevel level = server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            BlockPos base = new BlockPos(spawn.getX() + 40, level.getMaxBuildHeight() - 40, spawn.getZ());
            BlockPos a = base.offset(-2, 0, -2), b = base.offset(2, 3, 2);
            // Un « sol » de pierre (au sens monde) dans le volume
            BlockPos stone = base.offset(1, 0, 1);
            level.setBlockAndUpdate(stone, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            fr.wecraft.rebirth.section.SectionManager m = fr.wecraft.rebirth.section.SectionManager.get(server);
            fr.wecraft.rebirth.section.Section s = m.create(server, level, "selftest", a, b, Direction.NORTH, 1);
            ServerLevel storage = fr.wecraft.rebirth.section.SectionManager.storageLevel(server);
            boolean stored = storage != null && storage.getBlockState(s.worldToStorage(stone)).is(net.minecraft.world.level.block.Blocks.STONE);
            boolean cleared = level.getBlockState(stone).isAir();
            boolean roundTrip = s.storageToWorld(s.worldToStorage(stone)).equals(stone);
            boolean collides = !fr.wecraft.rebirth.section.SectionCollisions.shapes(level, null,
                    new net.minecraft.world.phys.AABB(stone).deflate(0.1)).isEmpty();
            boolean free = fr.wecraft.rebirth.section.SectionCollisions.shapes(level, null,
                    new net.minecraft.world.phys.AABB(stone.offset(-1, 1, -1)).deflate(0.1)).isEmpty();
            if (stored && cleared && roundTrip && collides && free) {
                RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK section size={}x{}x{}", s.sx, s.sy, s.sz);
                return testInteraction(level, storage, s, stone);
            }
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL section stored={} cleared={} roundTrip={} collides={} free={}",
                    stored, cleared, roundTrip, collides, free);
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL section", t);
        }
        return false;
    }

    /**
     * Un joueur simulé, dans le vaisseau, pose une planche contre la face « dessus » (locale) du bloc projeté,
     * puis la casse : les deux actions doivent s'appliquer aux vrais blocs du stockage.
     */
    private static boolean testInteraction(ServerLevel level, ServerLevel storage, fr.wecraft.rebirth.section.Section s, BlockPos stone) {
        try {
            var fp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
            Direction worldUp = s.transform.toWorld(Direction.UP);
            BlockPos target = stone.relative(worldUp);
            fp.moveTo(Vec3.atCenterOf(target.relative(worldUp)));
            fp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            net.minecraft.world.item.ItemStack planks = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS);
            fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, planks);
            net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                    Vec3.atCenterOf(stone).add(Vec3.atLowerCornerOf(worldUp.getNormal()).scale(0.5)), worldUp, stone, false);
            var result = fp.gameMode.useItemOn(fp, level, planks, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            BlockPos placedStorage = s.worldToStorage(target);
            boolean placed = storage.getBlockState(placedStorage).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS);
            boolean worldStillAir = level.getBlockState(target).isAir();
            fr.wecraft.rebirth.section.ProjectedInteraction.handleBreakAction(fp, s, target,
                    net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
            boolean broken = storage.getBlockState(placedStorage).isAir();
            if (placed && worldStillAir && broken) {
                RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK interaction result={}", result);
                return true;
            }
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL interaction result={} placed={} worldStillAir={} broken={}",
                    result, placed, worldStillAir, broken);
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL interaction", t);
        }
        return false;
    }

    private SelfTest() {}
}
