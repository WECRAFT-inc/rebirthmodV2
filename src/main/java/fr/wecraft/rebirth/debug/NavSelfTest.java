package fr.wecraft.rebirth.debug;

import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.nav.NavCatalog;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.space.Hyperspace;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Navigation : catalogue, portail planétaire (aller-retour), Rethium (15 s), saut forcé (planètes échangées),
 * saut normal (portée et carburant), interruption.
 */
final class NavSelfTest {
    private final MinecraftServer server;
    private int tick;
    private boolean ok = true;
    private UUID pig;
    private final StringBuilder report = new StringBuilder();

    NavSelfTest(MinecraftServer server) {
        this.server = server;
    }

    private void fail(String what) {
        ok = false;
        RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL nav {}", what);
    }

    private ServerLevel dim(String id) {
        return Navigation.level(server, id);
    }

    private int rethiumAt = -1;

    boolean tick() {
        tick++;
        try {
            // Retour dans l'espace : attendu entre 110 et 240 ticks (le portail a un temps de recharge après l'arrivée).
            if (tick > 110 && rethiumAt < 0 && tick <= 240 && Navigation.spaceLevel(server).getEntity(pig) != null) {
                checkReturned();
                rethiumAt = tick + 20 * 15 + 60;
            }
            if (tick == 241 && rethiumAt < 0) fail("retour : cochon absent de l'espace");
            if (tick == rethiumAt) checkRethium();
            switch (tick) {
                case 1 -> start();
                case 110 -> checkArrived();
                case 620 -> {
                    String err = Navigation.forceJump("rex_magna_1", 2, null, "selftest");
                    if (err != null || !Navigation.placedPlanets().isEmpty()) fail("forceJump err=" + err + " planets=" + Navigation.placedPlanets().size());
                }
                case 840 -> checkJump();
                case 860 -> {
                    if (Navigation.jumping() || !"rex_magna_1".equals(Navigation.currentSystem().id)) fail("abort jumping=" + Navigation.jumping());
                    Navigation.setSystem("sol");
                    Navigation.setFuelFromTanks();
                    startStranded();
                }
                case 920 -> checkStranded();
                case 990 -> {
                    checkRescued();
                    Navigation.setSystem("sol");
                    if (ok) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK nav{}", report);
                    return true;
                }
                default -> {}
            }
        } catch (Throwable t) {
            RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL nav exception", t);
            return true;
        }
        return false;
    }

    private void start() {
        NavCatalog cat = Navigation.catalog();
        report.append(" systems=").append(cat.systems.size());
        if (cat.systems.size() < 13 || !"sol".equals(Navigation.currentSystem().id) || Navigation.placedPlanets().size() != 8) {
            fail("catalog systems=" + cat.systems.size() + " current=" + Navigation.currentSystem().id + " planets=" + Navigation.placedPlanets().size());
        }
        // La suite du test utilise les systèmes de l'ancien catalogue (dimensions de test : Kronos, Néo-Titan…)
        Navigation.setCatalog(NavCatalog.loadResource("/data/rebirth/nav/ancien.json"), false);
        fr.wecraft.rebirth.nav.ShipMotion.reset();
        cat = Navigation.catalog();
        Navigation.setSystem("kronos");
        NavCatalog.Planet titan = cat.planet("neo_titan");
        ServerLevel space = Navigation.spaceLevel(server);
        space.setChunkForced((int) titan.x() >> 4, (int) titan.z() >> 4, true);
        Pig p = EntityType.PIG.create(space);
        p.moveTo(titan.x(), titan.y(), titan.z(), 0, 0);
        space.addFreshEntity(p);
        pig = p.getUUID();
        ServerLevel t = dim("rebirth:neo_titan");
        if (t == null) fail("dimension rebirth:neo_titan absente");
        else t.setChunkForced(0, 0, true);
    }

    private void checkArrived() {
        ServerLevel t = dim("rebirth:neo_titan");
        Entity e = t == null ? null : t.getEntity(pig);
        if (e == null) {
            fail("portail : cochon absent de neo_titan");
            return;
        }
        report.append(String.format(java.util.Locale.ROOT, " titan=(%.0f,%.0f,%.0f)", e.getX(), e.getY(), e.getZ()));
        e.teleportTo(e.getX(), Navigation.exitHeight(t) + 10, e.getZ());
    }

    private void checkReturned() {
        ServerLevel space = Navigation.spaceLevel(server);
        Entity e = space.getEntity(pig);
        if (e == null) {
            fail("retour : cochon absent de l'espace");
            return;
        }
        NavCatalog.Planet titan = Navigation.catalog().planet("neo_titan");
        report.append(String.format(java.util.Locale.ROOT, " back=(%.0f,%.0f,%.0f)", e.getX(), e.getY(), e.getZ()));
        if (e.getY() < titan.y() + titan.size * 0.5) fail("retour : position " + e.position());
        ServerLevel r = dim(NavCatalog.RETHIUM_DIMENSION);
        if (r == null) {
            fail("dimension rethium absente");
            return;
        }
        r.setChunkForced(0, 0, true);
        e.changeDimension(new DimensionTransition(r, new Vec3(0.5, 70, 0.5), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
    }

    private void checkRethium() {
        ServerLevel r = dim(NavCatalog.RETHIUM_DIMENSION);
        Entity e = r == null ? null : r.getEntity(pig);
        boolean dead = e == null || !e.isAlive();
        report.append(" rethiumDead=").append(dead);
        if (!dead) fail("rethium : le cochon a survécu");
    }

    private UUID castaway;

    /** Le vaisseau est à Sol ; un cochon quitte Neo Titan (système Kronos) : il doit ressortir dans l'espace profond. */
    private void startStranded() {
        ServerLevel t = dim("rebirth:neo_titan"), deep = Navigation.deepLevel(server);
        if (t == null || deep == null) {
            fail("stranded : dimension absente deep=" + (deep != null));
            return;
        }
        NavCatalog.Planet titan = Navigation.catalog().planet("neo_titan");
        deep.setChunkForced((int) Math.floor(titan.x()) >> 4, (int) Math.floor(titan.z()) >> 4, true);
        Pig p = EntityType.PIG.create(t);
        p.moveTo(0.5, Navigation.exitHeight(t) + 10, 0.5, 0, 0);
        p.setInvulnerable(true);
        t.addFreshEntity(p);
        castaway = p.getUUID();
    }

    private Vec3 strandedAt;

    private void checkStranded() {
        ServerLevel deep = Navigation.deepLevel(server);
        Entity e = deep == null || castaway == null ? null : deep.getEntity(castaway);
        NavCatalog.StarSystem s = castaway == null ? null : Navigation.strandedSystem(castaway);
        report.append(" stranded=").append(e != null).append('/').append(s == null ? "-" : s.id);
        if (e == null || s == null || !"kronos".equals(s.id)) {
            fail("stranded : cochon pas dans l'espace profond (système " + (s == null ? null : s.id) + ")");
            return;
        }
        strandedAt = e.position();
        fr.wecraft.rebirth.nav.ShipMotion.reset(); // pose neutre : le repère du système coïncide avec le monde
        Navigation.setSystem("kronos"); // le vaisseau revient : récupération au même endroit
    }

    private void checkRescued() {
        if (strandedAt == null) return;
        Entity e = Navigation.spaceLevel(server).getEntity(castaway);
        report.append(" rescued=").append(e != null);
        if (e == null || Math.hypot(e.getX() - strandedAt.x, e.getZ() - strandedAt.z) > 4) fail("rescue : cochon " + (e == null ? "absent" : e.position() + " ≠ " + strandedAt));
        else e.discard();
    }

    private void checkJump() {
        if (!"rex_magna_1".equals(Navigation.currentSystem().id) || Navigation.placedPlanets().size() != 2) {
            fail("arrivée current=" + Navigation.currentSystem().id + " planets=" + Navigation.placedPlanets().size() + " jumping=" + Navigation.jumping());
            return;
        }
        Navigation.setFuelManual(10);
        fr.wecraft.rebirth.giant.JumpDrive.bypass = true;
        String far = Navigation.jump("alpha_centauri", "selftest");
        String near = Navigation.jump("kronos", "selftest");
        double fuel = Navigation.fuel();
        report.append(String.format(java.util.Locale.ROOT, " far=%s near=%s fuel=%.2f", far != null, near == null, fuel));
        if (far == null || near != null || Math.abs(fuel - (10 - 0.5 * Math.hypot(9, 4))) > 1e-6) fail("saut far=" + far + " near=" + near + " fuel=" + fuel);
        Hyperspace.stop(server);
    }
}
