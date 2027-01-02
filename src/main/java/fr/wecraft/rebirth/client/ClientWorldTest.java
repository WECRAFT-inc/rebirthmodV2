package fr.wecraft.rebirth.client;

import java.util.Base64;

import org.joml.Vector3f;

import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.gravity.GravityZoneManager;
import fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/**
 * Test visuel CI : crée un monde, construit une pièce aux murs de couleurs différentes, met la gravité vers le mur
 * nord et capture l'écran à plusieurs moments. Les captures sont écrites en base64 dans le journal
 * (lignes REBIRTH_SHOT) avec l'orientation de la caméra, pour être analysées hors du jeu.
 */
public final class ClientWorldTest {
    /** La pièce de test est décalée pour ne pas écraser le sas d'apparition. */
    private static final int OX = 30;
    private static boolean started;
    private static int ticks = -1;

    /** Lance la création du monde de test (depuis l'écran titre). */
    public static void start(Minecraft mc) {
        started = true;
        LevelSettings settings = new LevelSettings("rebirth_selftest", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("rebirth_selftest", settings, new WorldOptions(1L, false, false),
                WorldPresets::createNormalWorldDimensions, mc.screen);
    }

    public static boolean isRunning() {
        return started;
    }

    /** Appelé à chaque tick client une fois le test lancé. */
    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        ticks++;
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return;
        if (late >= 0) { late(mc, server); return; }
        switch (ticks) {
            case 1 -> RebirthVisuals.forceForTest(0); // captures comparables : effets visuels testés à part (tick 458)
            case 40 -> server.execute(() -> buildRoom(server));
            case 80 -> capture(mc, "1_normal");
            case 90 -> server.execute(() -> GravityZoneManager.get(server.overworld()).put(server.overworld(),
                    GravityZone.of("selftest_wall", new BlockPos(OX - 4, 96, -4), new BlockPos(OX + 4, 105, 4), new Vec3(0, 0, -1), 1.0)));
            case 100 -> capture(mc, "2_falling");
            case 180 -> capture(mc, "3_landed");
            case 190 -> mc.player.setXRot(70.0F);
            case 200 -> capture(mc, "4_look_down");
            case 210 -> {
                mc.player.setXRot(0.0F);
                mc.player.setYRot(90.0F);
            }
            case 220 -> capture(mc, "5_turned");
            case 230 -> {
                RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK world");
                fr.wecraft.rebirth.client.wiki.WikiScreen.open("giant_machines");
            }
            case 250 -> {
                capture(mc, "6_wiki");
                int n = fr.wecraft.rebirth.client.wiki.WikiData.entries().size();
                boolean page = mc.screen instanceof fr.wecraft.rebirth.client.wiki.WikiScreen w && w.current() != null
                        && "giant_machines".equals(w.current().id());
                if (n >= 20 && page) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK wiki entries={}", n);
                else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL wiki entries={} page={}", n, page);
                fr.wecraft.rebirth.client.wiki.WikiScreen.open("central_air");
            }
            case 262 -> capture(mc, "7_wiki_loop");
            case 270 -> {
                mc.setScreen(null);
                // Vue sur la Terre (système solaire, planète de départ) depuis l'espace
                server.execute(() -> {
                    ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
                    pl.getAbilities().flying = true;
                    pl.onUpdateAbilities();
                    pl.teleportTo(server.overworld(), 1100.5, 100.0, 0.5, -161.6F, 2.0F); // Mercure, catalogue v2
                });
            }
            case 300 -> {
                var vis = fr.wecraft.rebirth.nav.ClientPlanets.current.planets();
                int stars = (int) vis.stream().filter(v -> "star".equals(v.style())).count(), n = vis.size() - stars;
                capture(mc, "8_planet");
                if (n == 8 && stars >= 1) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK planets count={} stars={}", n, stars);
                else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL planets count={} stars={}", n, stars);
            }
            case 310 -> server.execute(() -> buildScreens(server));
            case 370 -> {
                capture(mc, "9_screens");
                RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK screens_client mcef={}", fr.wecraft.rebirth.client.screen.ClientScreens.mcefPresent());
            }
            case 375 -> server.execute(() -> buildDoors(server));
            case 386 -> retryDoors = !capture(mc, "10_doors", true);
            case 387 -> { if (retryDoors) capture(mc, "10_doors"); }
            case 388 -> fr.wecraft.rebirth.client.identity.ClientIdentity.onPanel("menu",
                    "{\"rp\":\"Lt. Ada Okafor\",\"offers\":1,\"worn\":{\"serial\":4217,\"name\":\"Ada Okafor\",\"own\":true,\"valid\":true},"
                    + "\"chips\":[{\"serial\":4217,\"name\":\"Ada Okafor\"},{\"serial\":1093,\"name\":\"Marc Venn\"}],\"near\":[{\"name\":\"Marc Venn\"}],\"tickets\":[]}");
            case 390 -> RebirthMod.LOGGER.info("REBIRTH_STATE menu screen={}", mc.screen == null ? "aucun" : mc.screen.getClass().getSimpleName());
            case 400 -> capture(mc, "11_menu");
            case 406 -> { mc.setScreen(null); server.execute(() -> buildFittings(server)); }
            case 424 -> capture(mc, "12_fittings");
            case 426 -> {
                // Emplacement « puce » en créatif : le client envoie l'emplacement, le serveur doit le garder.
                net.minecraft.world.item.ItemStack chip = new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.CHIP.get());
                mc.gameMode.handleCreativeModeItemAdd(chip, fr.wecraft.rebirth.suit.Gear.firstMenuSlot + fr.wecraft.rebirth.suit.Gear.CHIP);
            }
            case 429, 440, 449 -> server.execute(() -> {   // plusieurs essais : avec un pack de shaders, le serveur traite parfois le paquet plus tard
                if (gearSeen) return;
                gearSeen = !fr.wecraft.rebirth.suit.Gear.chip(server.getPlayerList().getPlayers().get(0)).isEmpty();
                if (gearSeen) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK gearslot");
                else if (++gearTries == 3) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL gearslot : la puce posée en créatif n'est pas arrivée côté serveur");
            });
            case 432 -> server.execute(() -> buildPrefabAirlock(server));
            case 450 -> retryAirlock = !capture(mc, "13_prefab_airlock", true);
            case 462 -> { if (retryAirlock) capture(mc, "13_prefab_airlock"); }
            case 452 -> RebirthVisuals.forceForTest(0);
            case 456 -> capture(mc, "14_visuals_off");
            case 458 -> RebirthVisuals.forceForTest(2);
            case 466 -> {
                capture(mc, "15_visuals_high");
                if (RebirthVisuals.active() && !RebirthVisuals.failed()) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK visuals");
                else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL visuals active={} failed={}", RebirthVisuals.active(), RebirthVisuals.failed());
                RebirthVisuals.forceForTest(-1);
            }
            case 468 -> {
                server.execute(() -> {
                    var sp = server.getPlayerList().getPlayers().get(0);
                    sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.EVA_HELMET.get()));
                    sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.EVA_SUIT.get()));
                    sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.EVA_LEGGINGS.get()));
                    sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.EVA_BOOTS.get()));
                    var jp = new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.JETPACK.get());
                    fr.wecraft.rebirth.suit.JetpackItem.setFuel(jp, 5000);
                    fr.wecraft.rebirth.suit.Gear.of(sp).setStackInSlot(fr.wecraft.rebirth.suit.Gear.LIFEPACK, jp);
                    sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    fr.wecraft.rebirth.suit.Suit.toggleLamp(sp);
                });
            }
            case 470 -> {
                // Tunnel d'hyperespace (faux saut côté client, en pleine boucle) et jauges Rebirth
                fr.wecraft.rebirth.space.ClientHyperspace.update(new fr.wecraft.rebirth.space.HyperspacePayload(true, 60, 12000, net.minecraft.core.Direction.SOUTH));
                mc.player.setYRot(0f); mc.player.setXRot(-10f);
                // vitre teintée devant le trou de ver : on doit le voir au travers
                server.execute(() -> {
                    var sp = server.getPlayerList().getPlayers().get(0);
                    var w = fr.wecraft.rebirth.window.WindowItem.place(sp.serverLevel(), sp.blockPosition().offset(1, 0, 4), fr.wecraft.rebirth.window.WindowKind.HEX_3,
                            net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.UP);
                    if (w != null) w.setTint(0x3AB3DA);
                });
            }
            case 474 -> capture(mc, "16_hyperspace");
            // Trou de ver : formation puis approche (temps du saut figé pour la capture)
            case 475 -> fr.wecraft.rebirth.space.ClientHyperspace.freezeForTest(2600);
            case 478 -> capture(mc, "16a_hyperspace_portal_form");
            case 479 -> fr.wecraft.rebirth.space.ClientHyperspace.freezeForTest(6000);
            case 482 -> capture(mc, "16b_hyperspace_portal_approach");
            case 483 -> {
                fr.wecraft.rebirth.space.ClientHyperspace.freezeForTest(-1);
                fr.wecraft.rebirth.space.ClientHyperspace.clear();
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            }
            case 484 -> fr.wecraft.rebirth.client.hud.VitalsHud.testHollows = new Object[]{0.62f, "gravite", 0.45f, "jour"};
            case 489 -> capture(mc, "17b_hollows");
            case 492 -> {
                capture(mc, "17_suit_hud");
                var look = ClientSuit.look(mc.player);
                if (look.jetpack() && look.lamp()) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK suit"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL suit jetpack={} lamp={}", look.jetpack(), look.lamp());
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            }
            case 493 -> fr.wecraft.rebirth.client.hud.VitalsHud.testHollows = null;
            case 494 -> server.execute(() -> {
                // Ceinture principale du Système solaire : r ≈ 72 000 × 2,7^0,6 blocs de l'étoile
                ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
                pl.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                pl.getAbilities().flying = true;
                pl.onUpdateAbilities();
                pl.teleportTo(server.overworld(), 0.5, 100.0, -57600 + 72000 * Math.pow(2.7, 0.6), 90f, 5f);
                try { fr.wecraft.rebirth.nav.ShipMotion.reset(); } catch (Throwable t) { RebirthMod.LOGGER.warn("ShipMotion.reset", t); }
                RebirthMod.LOGGER.info("REBIRTH_STATE asteroid_tp pos={}", pl.position());
            });
            case 580 -> {
                capture(mc, "18_asteroids");
                RebirthMod.LOGGER.info("REBIRTH_STATE asteroids belts={} system={} drawn={} why={} pos={}", AsteroidBelts.count(), fr.wecraft.rebirth.nav.ClientPlanets.current.system(), AsteroidBelts.lastDrawn, AsteroidBelts.lastWhy, mc.player.position());
            }
            case 584 -> {
                // Retour près du point de départ (l'arrêt du serveur intégré traîne loin de l'origine). Avec Iris + Sodium
                // (CI lente), les tronçons se construisent tard : on revient sur le sas et on attend.
                server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), 910.5, 119, 695.5, 135.0F, 18.0F));
            }
            case 588 -> server.execute(() -> server.getPlayerList().getPlayers().get(0).setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
            case 575 -> server.execute(() -> { var f = server.getPlayerList().getPlayers().get(0).getFoodData(); f.setFoodLevel(15); f.setSaturation(9f); });
            case 589 -> fr.wecraft.rebirth.client.hud.VitalsHud.testHollows = new Object[]{0.3f, "batterie", 0.8f, "nuit"};
            case 591 -> { capture(mc, "17c_hollows"); fr.wecraft.rebirth.client.hud.VitalsHud.testHollows = null; }
            case 592 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            case 597 -> capture(mc, "21_inventory");
            case 599 -> mc.setScreen(null);
            case 600 -> { fr.wecraft.rebirth.shield.ForceField.testHold = true; server.execute(fr.wecraft.rebirth.shield.ForceField::forceCharge); }
            // le bouclier entoure la zone du vaisseau (ici autour de l'origine) : on va le regarder de l'extérieur
            case 612 -> server.execute(() -> { var z = fr.wecraft.rebirth.shield.ForceField.shape(server); var sp = server.getPlayerList().getPlayers().get(0); sp.teleportTo(server.overworld(), z.c().x - z.r().z * 1.1, z.c().y + z.r().z * 0.55, z.c().z - z.r().z * 0.9, -48f, 22f); });
            case 637 -> server.execute(() -> { var z = fr.wecraft.rebirth.shield.ForceField.shape(server); server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), z.c().x, z.c().y + 2, z.c().z - z.r().z * 0.3, 0f, -12f); });
            case 641 -> { capture(mc, "22b_shield_inside"); fr.wecraft.rebirth.shield.ForceField.testHold = false; }
            case 642 -> server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), 910.5, 119, 695.5, 135.0F, 18.0F));
            case 633 -> RebirthMod.LOGGER.info("REBIRTH_STATE shield up={} {}", ShieldRenderer.up(), ShieldRenderer.debug());
            case 635 -> ShieldRenderer.testShow(0.5f, 1, false);
            case 636 -> capture(mc, "22_shield");
            case 640 -> ShieldRenderer.testShow(1, 0, false);
            case 638 -> ShieldRenderer.testShow(0.62f, 1, true);
            case 639 -> capture(mc, "22c_shield_off");
            case 644 -> EntryCinematic.start(new fr.wecraft.rebirth.nav.EntryPayload("Mars", 0xd08a5a, false, 140));
            case 724 -> capture(mc, "23_entry_heat");
            case 850 -> capture(mc, "24_entry_open");
            case 852 -> mc.setScreen(new fr.wecraft.rebirth.client.identity.IdentitySheetScreen(com.google.gson.JsonParser.parseString(
                    "{\"first\":\"Ada\",\"last\":\"Okafor\",\"minCm\":150,\"maxCm\":200,\"minAge\":18,\"maxAge\":80}").getAsJsonObject()));
            case 854 -> ((fr.wecraft.rebirth.client.identity.IdentitySheetScreen) mc.screen).demoOther("Non-binaire");
            case 856 -> { capture(mc, "25_idsheet"); server.execute(() -> { ServerPlayer p = server.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.setInvulnerable(true); }); }   // la suite se joue sans réserve d'air
            case 858 -> {
                net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
                t.putString("first", "Ada"); t.putString("last", "Okafor"); t.putString("sex", "A"); t.putString("sexText", "Non-binaire"); t.putInt("age", 34);
                t.putInt("height", 168); t.putInt("build", 0); t.putString("place", "Station Hélios"); t.putInt("number", 230588);
                t.putString("issued", "2026-12-15");
                if (mc.player != null) t.putUUID("owner", mc.player.getUUID());
                mc.setScreen(new fr.wecraft.rebirth.client.identity.IdCardScreen(t));
            }
            case 861 -> capture(mc, "26_idcard");
            case 862 -> mc.setScreen(new fr.wecraft.rebirth.client.security.HackScreen(net.minecraft.core.BlockPos.ZERO, com.google.gson.JsonParser.parseString(
                    "{\"seconds\":30,\"level\":2,\"seed\":7,\"title\":\"Coffre-fort\"}").getAsJsonObject()));
            case 865 -> { capture(mc, "27_hack"); mc.setScreen(null); }
            case 866 -> mc.setScreen(fr.wecraft.rebirth.client.identity.MenuScreen.forTest(MENU_DEMO(), 7, 0));
            case 869 -> capture(mc, "28_menu_help");
            case 870 -> mc.setScreen(fr.wecraft.rebirth.client.identity.MenuScreen.forTest(MENU_DEMO(), 3, 2));
            case 873 -> capture(mc, "29_menu_guide");
            case 874 -> mc.setScreen(fr.wecraft.rebirth.client.identity.MenuScreen.forTest(MENU_DEMO(), 6, 0));
            case 877 -> capture(mc, "30_menu_settings");
            case 878 -> mc.setScreen(fr.wecraft.rebirth.client.identity.MenuScreen.forTest(MENU_DEMO(), 0, 0));
            case 881 -> capture(mc, "31_menu_status");
            case 882 -> mc.setScreen(new fr.wecraft.rebirth.client.identity.FaceScreen(com.google.gson.JsonParser.parseString("{\"target\":\"" + mc.player.getUUID() + "\",\"name\":\"Victor Mare\",\"alias\":false,\"introduced\":false}").getAsJsonObject()));
            case 885 -> capture(mc, "32_face");
            case 886 -> mc.setScreen(new fr.wecraft.rebirth.client.identity.FaceScreen(com.google.gson.JsonParser.parseString("{\"target\":\"" + mc.player.getUUID() + "\",\"name\":\"Victor Mare\",\"alias\":true,\"introduced\":true}").getAsJsonObject()));
            case 889 -> capture(mc, "32b_face_alias");
            case 890 -> mc.setScreen(fr.wecraft.rebirth.client.identity.WorkScreen.forTest(WORK_DEMO(mc), 0));
            case 893 -> capture(mc, "34_work_job");
            case 894 -> mc.setScreen(new SystemsScreen(net.minecraft.core.BlockPos.ZERO, SYSTEMES("normal")));
            case 897 -> capture(mc, "35_systemes");
            case 898 -> mc.setScreen(new SystemsScreen(net.minecraft.core.BlockPos.ZERO, SYSTEMES("plombs")));
            case 901 -> capture(mc, "36_systemes_plombs");
            case 902 -> mc.setScreen(fr.wecraft.rebirth.client.identity.WorkScreen.forTest(WORK_DEMO(mc), 1));
            case 905 -> capture(mc, "37_work_groups");
            case 906 -> chipShot(mc, "HOME"); case 909 -> capture(mc, "40_chip_home");
            case 910 -> chipShot(mc, "MSG"); case 913 -> capture(mc, "41_chip_msg");
            case 914 -> chipShot(mc, "BANK"); case 917 -> capture(mc, "42_chip_bank");
            case 918 -> chipShot(mc, "STORE"); case 921 -> capture(mc, "43_chip_store");
            case 922 -> chipShot(mc, "FEED"); case 925 -> capture(mc, "44_chip_feed");
            case 926 -> chipShot(mc, "SETTINGS"); case 929 -> capture(mc, "45_chip_settings");
            case 930 -> chipShot(mc, "CALC"); case 933 -> capture(mc, "46_chip_calc");
            case 938 -> chipShot(mc, "CHANNELS"); case 941 -> capture(mc, "48_chip_channels");
            case 942 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.threeRows(1, mc.player.getInventory(), new net.minecraft.world.SimpleContainer(27)), mc.player.getInventory(), net.minecraft.network.chat.Component.literal("Caisse de soute")));
            case 945 -> capture(mc, "49_chest");
            case 946 -> { for (String t : new String[]{"<Lina Okafor> La navette est au quai 2.", "<Noé Brun> J'arrive avec les palettes, comptez dix minutes le temps de passer le sas.", "Relève dans dix minutes."}) mc.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal(t)); mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")); }
            case 949 -> { capture(mc, "50_chat"); mc.setScreen(null); }
            case 951 -> capture(mc, "51_chat_widget");
            case 952 -> mc.setScreen(new fr.wecraft.rebirth.client.BridgeScreen(net.minecraft.core.BlockPos.ZERO, fr.wecraft.rebirth.bridge.BridgeStation.SENSORS));
            case 955 -> capture(mc, "52_bridge");
            case 956 -> fr.wecraft.rebirth.client.wiki.WikiScreen.open("breathing");
            case 959 -> capture(mc, "53_wiki");
            case 960 -> { mc.setScreen(null); fr.wecraft.rebirth.client.chip.ChipScreen.testPhoto(0); }
            case 962 -> { fr.wecraft.rebirth.client.chip.ChipScreen.testPhoto(1); }
            case 964 -> { capture(mc, "54_viewfinder"); fr.wecraft.rebirth.client.chip.ChipScreen.testPhoto(2); }
            case 967 -> chipShot(mc, "GALLERY");
            case 984 -> {
                capture(mc, "55_gallery");
                fr.wecraft.rebirth.client.chip.ChipScreen.testPhoto(4); mc.setScreen(null);
            }
            case 996 -> {   // la photo est enregistrée en tâche de fond : on lui laisse le temps
                int n = fr.wecraft.rebirth.client.chip.ChipScreen.testPhoto(3);
                if (n > 0) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK photo {}", n); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL photo non prise");
                capture(mc, "56_overlay"); fr.wecraft.rebirth.client.chip.ChipScreen.testPhoto(5); }
            case 998 -> { mc.setScreen(null); if (!net.neoforged.fml.ModList.get().isLoaded("iris")) late = 0; }
            case 1001 -> capture(mc, "19_airlock_late");
            case 1003 -> server.execute(() -> buildLightScene(server));
            case 1100 -> capture(mc, "20_rt_scene");
            case 1104 -> {   // avec le pack de shaders : une vingtaine de mondes et les salles
                java.util.Set<String> V = java.util.Set.of("alpha_centauri", "proxima_b", "ross_128_b", "teegarden_b", "teegarden_c", "trappist_1b", "trappist_1f", "kepler_1649_b", "gliese_1061_c", "k2_18_b", "tau_ceti_e", "cancri_55_f", "lhs_1140_c", "lhs_1140_b", "mercure", "kepler_62_f", "wasp_12_b", "luyten_b", "kepler_186_d", "kepler_442b", "toi_700_e", "wolf_1061_d", "gj_1214_b", "hd_188753_ab", "venus", "tau_ceti_f");
                shots(); LATE.removeIf(x -> !(x.name.startsWith("M_") && V.contains(x.name.substring(2)) || x.name.startsWith("A_alpha") || x.name.matches("S_(atlas|reacteur|saut|vie)_[02]_.*")));
                LATE.replaceAll(x -> new Shot(x.name, x.setup, x.hold * 3 / 2)); late = 0;
            }
            default -> {}
        }
    }

    /** Suite des captures : une vue toutes les cinq images du jeu, puis arrêt. Ajouter une ligne suffit. */
    private static int late = -1;
    /** Corps d'essai : tête et bras touchés, jambe cassée, manque d'air. */
    private static final String CORPS = "{\"name\":\"Victor Mare\",\"parts\":[{\"hp\":3.1,\"max\":8,\"bleed\":true,\"fracture\":false,\"splint\":false,\"hs\":false,\"soin\":false},{\"hp\":11.5,\"max\":14,\"bleed\":false,\"fracture\":false,\"splint\":false,\"hs\":false,\"soin\":true},{\"hp\":7,\"max\":7,\"bleed\":false,\"fracture\":false,\"splint\":false,\"hs\":false,\"soin\":false},"
            + "{\"hp\":0,\"max\":7,\"bleed\":false,\"fracture\":false,\"splint\":false,\"hs\":true,\"soin\":false},{\"hp\":3.6,\"max\":8,\"bleed\":false,\"fracture\":true,\"splint\":false,\"hs\":false,\"soin\":false},{\"hp\":7.8,\"max\":8,\"bleed\":false,\"fracture\":true,\"splint\":true,\"hs\":false,\"soin\":false}],\"asphyxie\":0.46,\"pression\":0.12,\"morphine\":0,\"sain\":false}";

    private record Shot(String name, java.util.function.BiConsumer<Minecraft, MinecraftServer> setup, int hold) {}
    private static final java.util.List<Shot> LATE = new java.util.ArrayList<>();

    private static void shots() {
        LATE.add(new Shot("60_feed", (mc, s) -> chipShot(mc, "FEED"), 5));
        LATE.add(new Shot("61_compose", (mc, s) -> { chipShot(mc, "FEED"); ((fr.wecraft.rebirth.client.chip.ChipScreen) mc.screen).testCompose(); }, 14));
        LATE.add(new Shot("61_profil", (mc, s) -> { chipShot(mc, "FEED"); ((fr.wecraft.rebirth.client.chip.ChipScreen) mc.screen).testProfile("Noé Brun", false); }, 8));
        LATE.add(new Shot("61_profil_moi", (mc, s) -> { chipShot(mc, "FEED"); ((fr.wecraft.rebirth.client.chip.ChipScreen) mc.screen).testProfile("Victor Mare", false); }, 8));
        LATE.add(new Shot("61_trouver", (mc, s) -> { chipShot(mc, "FEED"); ((fr.wecraft.rebirth.client.chip.ChipScreen) mc.screen).testProfile("", true); }, 8));
        LATE.add(new Shot("62_group", (mc, s) -> chipShot(mc, "GROUP"), 5));
        LATE.add(new Shot("63_ticket", (mc, s) -> { chipShot(mc, "CHANNELS"); ((fr.wecraft.rebirth.client.chip.ChipScreen) mc.screen).testTicket(); }, 5));
        LATE.add(new Shot("70_store_parcels", (mc, s) -> { chipShot(mc, "STORE"); ((fr.wecraft.rebirth.client.chip.ChipScreen) mc.screen).testStoreTab(3); }, 5));
        LATE.add(new Shot("71_relay_screen", (mc, s) -> mc.setScreen(new fr.wecraft.rebirth.client.chip.RelayScreen(json("{'name':'Meridian Locker 2','locker':true,'pos':0,'list':[" + PARCELS() + "]}"))), 5));
        LATE.add(new Shot("72_points", (mc, s) -> { mc.setScreen(null); mc.gui.getChat().clearMessages(true); s.execute(() -> buildParcel(s)); }, 90));
        LATE.add(new Shot("73_drone", (mc, s) -> s.execute(() -> s.getPlayerList().getPlayers().get(0).teleportTo(s.overworld(), 1201.2, 117.4, 1207.6, 160f, 24f)), 14));
        LATE.add(new Shot("74_drone_view", (mc, s) -> { for (var e : mc.level.entitiesForRendering()) if (e instanceof fr.wecraft.rebirth.drone.DroneEntity d && !d.courier()) { fr.wecraft.rebirth.client.drone.DroneView.forTest(d); break; } }, 8));
        LATE.add(new Shot("75_jump_call", (mc, s) -> {
            fr.wecraft.rebirth.client.drone.DroneView.forTest(null);
            fr.wecraft.rebirth.client.ClientJump.on(json("{'left':187,'to':'Kepler-22','out':true}"));
            s.execute(() -> {
                buildScreens(s);
                var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.setInvulnerable(true); p.getInventory().armor.clear(); p.getAbilities().flying = true; p.onUpdateAbilities();
                var at = net.minecraft.core.BlockPos.containing(p.getX() + 2, p.getY(), p.getZ() - 3); var b = fr.wecraft.rebirth.registry.ModBlocks.DISTRESS_BEACON.get();
                l.setBlock(at.below(), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                var st = b.defaultBlockState().setValue(fr.wecraft.rebirth.giant.GiantCoreBlock.FACING, net.minecraft.core.Direction.SOUTH); l.setBlock(at, st, 3); b.setPlacedBy(l, at, st, null, net.minecraft.world.item.ItemStack.EMPTY);
            });
        }, 30));
        LATE.add(new Shot("77_ai_uniform", (mc, s) -> { fr.wecraft.rebirth.client.ClientJump.clear(); mc.player.getInventory().clearContent(); mc.options.hideGui = true; mc.options.fov().set(34); aiLook(mc, "ia_bord"); }, 8));
        LATE.add(new Shot("78_ai_holo", (mc, s) -> aiLook(mc, "ia_holo"), 8));
        LATE.add(new Shot("78_ai_rouge", (mc, s) -> { fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(1, -1, -1, false); aiLook(mc, "ia_holo"); }, 8));
        LATE.add(new Shot("78_ai_retour", (mc, s) -> { fr.wecraft.rebirth.client.atlas.ClientAtlas.clear(); mc.options.hideGui = false; mc.options.fov().set(70); }, 4));
        LATE.add(new Shot("79_ai_cast", (mc, s) -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); fr.wecraft.rebirth.client.uniform.AiCast.forTest(mc.player, "A.T.L.A.S."); }, 14));
        LATE.add(new Shot("76_stranded", (mc, s) -> { fr.wecraft.rebirth.client.ClientJump.clear(); fr.wecraft.rebirth.client.identity.ClientIdentity.onPanel("stranded", "{\"system\":\"Kepler-22\",\"place\":\"Vespera\"}"); }, 5));
        LATE.add(new Shot("64_mod_flags", (mc, s) -> mod(mc, "flags"), 5));
        LATE.add(new Shot("65_mod_convs", (mc, s) -> mod(mc, "convs"), 5));
        LATE.add(new Shot("66_mod_words", (mc, s) -> mod(mc, "words"), 5));
        LATE.add(new Shot("67_mod_staff", (mc, s) -> mod(mc, "staff"), 5));
        LATE.add(new Shot("80_planet_sheet", (mc, s) -> { mc.setScreen(null); s.execute(() -> fr.wecraft.rebirth.nav.PlanetSheets.open(s.getPlayerList().getPlayers().get(0), "mars")); }, 12));
        LATE.add(new Shot("81_planet_sheet", (mc, s) -> { for (int i = 0; i < 3; i++) mc.screen.keyPressed(264, 0, 0); }, 6));
        var none = net.minecraft.world.inventory.ContainerLevelAccess.NULL;
        java.util.Map<String, java.util.function.Function<net.minecraft.world.entity.player.Inventory, net.minecraft.client.gui.screens.Screen>> vanilla = new java.util.LinkedHashMap<>();
        vanilla.put("furnace", v -> new net.minecraft.client.gui.screens.inventory.FurnaceScreen(new net.minecraft.world.inventory.FurnaceMenu(0, v), v, net.minecraft.network.chat.Component.literal("Four")));
        vanilla.put("anvil", v -> new net.minecraft.client.gui.screens.inventory.AnvilScreen(new net.minecraft.world.inventory.AnvilMenu(0, v), v, net.minecraft.network.chat.Component.literal("Enclume")));
        vanilla.put("smithing", v -> new net.minecraft.client.gui.screens.inventory.SmithingScreen(new net.minecraft.world.inventory.SmithingMenu(0, v), v, net.minecraft.network.chat.Component.literal("Table de forge")));
        vanilla.put("stonecutter", v -> new net.minecraft.client.gui.screens.inventory.StonecutterScreen(new net.minecraft.world.inventory.StonecutterMenu(0, v, none), v, net.minecraft.network.chat.Component.literal("Scie à pierre")));
        vanilla.put("enchant", v -> new net.minecraft.client.gui.screens.inventory.EnchantmentScreen(new net.minecraft.world.inventory.EnchantmentMenu(0, v), v, net.minecraft.network.chat.Component.literal("Enchanter")));
        vanilla.put("brewing", v -> new net.minecraft.client.gui.screens.inventory.BrewingStandScreen(new net.minecraft.world.inventory.BrewingStandMenu(0, v), v, net.minecraft.network.chat.Component.literal("Alambic")));
        vanilla.put("loom", v -> new net.minecraft.client.gui.screens.inventory.LoomScreen(new net.minecraft.world.inventory.LoomMenu(0, v), v, net.minecraft.network.chat.Component.literal("Métier à tisser")));
        vanilla.put("cartography", v -> new net.minecraft.client.gui.screens.inventory.CartographyTableScreen(new net.minecraft.world.inventory.CartographyTableMenu(0, v), v, net.minecraft.network.chat.Component.literal("Cartographie")));
        vanilla.forEach((n, f) -> LATE.add(new Shot("82_" + n, (mc, s) -> mc.setScreen(f.apply(mc.player.getInventory())), 4)));
        LATE.add(new Shot("82_beacon", (mc, s) -> mc.setScreen(beacon(mc.player.getInventory(), 4)), 24));
        LATE.add(new Shot("82_beacon_vide", (mc, s) -> mc.setScreen(beacon(mc.player.getInventory(), 2)), 24));
        LATE.add(new Shot("82_merchant", (mc, s) -> mc.setScreen(merchant(mc)), 24));
        LATE.add(new Shot("82_merchant_choix", (mc, s) -> { mc.screen.keyPressed(264, 0, 0); mc.screen.keyPressed(264, 0, 0); }, 8));
        LATE.add(new Shot("82_merchant_fin", (mc, s) -> { for (int i = 0; i < 9; i++) mc.screen.keyPressed(264, 0, 0); }, 12));
        // galerie des modèles : machines centrales à l'arrêt puis en marche, petits blocs, appareils muraux, objets
        String[][] big = {{"fusion_reactor", "gravity_core", "jump_drive"}, {"antimatter_synth", "industrial_electrolyzer", "ammonia_cracker"}, {"water_tank", "biomass_tank", "waste_compactor"}, {"atmo_recycler", "hvac", "battery_bank", "fuel_cell"}};
        for (int k = 0; k < big.length; k++) {
            int n = k; LATE.add(new Shot("9" + k + "_giants", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); fr.wecraft.rebirth.client.uniform.AiCast.clear(); s.execute(() -> gallery(s, n, java.util.List.of(big[n]), n == 0 ? 9 : n == 3 ? 5 : 7, n == 0 ? 9.5 : 7.5, 4.2, 16)); }, 34));
            LATE.add(new Shot("9" + k + "_giants_on", (mc, s) -> { for (var p : net.minecraft.core.BlockPos.betweenClosed(mc.player.blockPosition().offset(-24, -8, -24), mc.player.blockPosition().offset(24, 8, 4))) if (mc.level.getBlockEntity(p) instanceof fr.wecraft.rebirth.giant.GiantCoreBlockEntity g) g.demo(); }, 40));
        }
        String[][] neuves = {{"cuve_gaz", "cuve_cryo", "cuve_noire"}, {"catalyseur_ergol", "projecteur_bouclier"}, {"antenne_relais"}};
        for (int k = 0; k < 3; k++) {
            int n = k; LATE.add(new Shot("93_reserves_" + k, (mc, s) -> s.execute(() -> gallery(s, 20 + n, java.util.List.of(neuves[n]), n == 0 ? 5 : 8, n == 2 ? 7.8 : 7.2, n == 2 ? 3.9 : 3.4, 8)), 34));
            LATE.add(new Shot("93_reserves_" + k + "_on", (mc, s) -> { for (var p : net.minecraft.core.BlockPos.betweenClosed(mc.player.blockPosition().offset(-24, -8, -24), mc.player.blockPosition().offset(24, 8, 4))) if (mc.level.getBlockEntity(p) instanceof fr.wecraft.rebirth.giant.GiantCoreBlockEntity g) g.demo(); }, 40));
        }
        // avaries : noyau d'A.T.L.A.S., extinction vue par l'équipage puis par l'ordinateur, réacteur en surchauffe, coque enfoncée
        LATE.add(new Shot("94_atlas", (mc, s) -> { fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(0, -1, -1, false); s.execute(() -> gallery(s, 5, java.util.List.of("atlas_core"), 5, 3.4, 1.7, 16)); }, 34));
        LATE.add(new Shot("94_atlas_modules", (mc, s) -> { mc.options.hideGui = false; fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(0b010011, -1, -1, false); }, 40));
        LATE.add(new Shot("94_atlas_compte", (mc, s) -> fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(63, 84_000, -1, false), 40));
        LATE.add(new Shot("94_atlas_eteint", (mc, s) -> fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(63, -1, 47_000, false), 40));
        LATE.add(new Shot("94_moi_debut", (mc, s) -> fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(0b000101, -1, -1, true), 6));
        LATE.add(new Shot("94_moi_compte", (mc, s) -> fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(63, 112_000, -1, true), 6));
        LATE.add(new Shot("94_moi_fin", (mc, s) -> fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(63, 9_000, -1, true), 6));
        LATE.add(new Shot("94_moi_reveil", (mc, s) -> fr.wecraft.rebirth.client.atlas.ClientAtlas.demo(63, -1, 12_000, true), 6));
        LATE.add(new Shot("94_reacteur", (mc, s) -> { fr.wecraft.rebirth.client.atlas.ClientAtlas.clear(); s.execute(() -> gallery(s, 5, java.util.List.of("fusion_reactor"), 9, 6.2, 3.2, 16)); }, 34));
        LATE.add(new Shot("94_coque", (mc, s) -> { mc.options.hideGui = true; s.execute(() -> gallery(s, 5, java.util.List.of(), 4, 3.6, 1.2, 0)); }, 30));
        LATE.add(new Shot("94_coque_dent", (mc, s) -> { var h = mc.player.pick(12, 1, false); if (h instanceof net.minecraft.world.phys.BlockHitResult b) fr.wecraft.rebirth.client.damage.ClientPanels.demoDent(b.getBlockPos(), b.getDirection()); }, 8));
        LATE.add(new Shot("95_signal", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = false; if (!fr.wecraft.rebirth.client.chip.ClientChip.overlay()) fr.wecraft.rebirth.client.chip.ClientChip.toggleOverlay(); fr.wecraft.rebirth.client.chip.ClientChip.onApp("signal", "{\"q\":0.07,\"via\":\"faible\",\"lat\":10.8}"); }, 6));
        LATE.add(new Shot("95_signal_espace", (mc, s) -> { fr.wecraft.rebirth.client.chip.ClientChip.toggleOverlay(); fr.wecraft.rebirth.client.chip.ClientChip.onApp("signal", "{\"q\":0.55,\"via\":\"espace\",\"lat\":3.6}"); }, 6));
        LATE.add(new Shot("95_corps_hud", (mc, s) -> { mc.options.hideGui = false; fr.wecraft.rebirth.client.health.BodyHud.essai = true; fr.wecraft.rebirth.client.health.ClientHealth.update(mc.player.getId(), CORPS); }, 6));
        LATE.add(new Shot("95_corps", (mc, s) -> { fr.wecraft.rebirth.client.health.BodyHud.essai = false; mc.player.getInventory().setItem(3, new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.BANDAGE.get(), 5)); mc.player.getInventory().setItem(4, new net.minecraft.world.item.ItemStack(fr.wecraft.rebirth.registry.ModItems.MEDKIT.get(), 2));
            fr.wecraft.rebirth.client.health.ClientHealth.update(mc.player.getId(), CORPS); mc.setScreen(new fr.wecraft.rebirth.client.identity.BodyScreen(mc.player.getId(), 0)); }, 6));
        LATE.add(new Shot("95_compteur", (mc, s) -> mc.setScreen(new fr.wecraft.rebirth.client.identity.PowerPanelScreen(net.minecraft.core.BlockPos.ZERO, "{\"room\":\"P1-R4\",\"deck\":\"P1\",\"deckMeter\":false,\"mode\":\"plombs\",\"blown\":true,\"why\":\"surtension par les trappes extérieures\",\"chain\":[{\"id\":\"room:x\",\"name\":\"Pièce P1-R4\",\"open\":false,\"closed\":true,\"health\":1},{\"id\":\"deck:P1\",\"name\":\"Pont P1\",\"open\":true,\"closed\":false,\"health\":1}],\"devices\":[{\"label\":\"Poste ingénieur\",\"f\":1,\"vital\":true,\"on\":true},{\"label\":\"Four\",\"f\":0,\"vital\":false,\"on\":true},{\"label\":\"Écran\",\"f\":0,\"vital\":false,\"on\":false}]}")), 6));
        LATE.add(new Shot("95_soins_objets", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = false; for (int i = 0; i < 4; i++) mc.player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(java.util.List.of(fr.wecraft.rebirth.registry.ModItems.BANDAGE, fr.wecraft.rebirth.registry.ModItems.SPLINT, fr.wecraft.rebirth.registry.ModItems.MEDKIT, fr.wecraft.rebirth.registry.ModItems.MORPHINE).get(i).get())); }, 8));
        String[] small = {"incubator assay_bench compressor condenser bottler ergol_catalyst lifepack_compressor", "centrifuge depressurizer gas_tank cryo_tank antimatter_tank", "microscope blood_analyzer pharma_synthesizer morgue biowaste", "comlink screen_relay toolkit safe safe_biometric force_field_generator",
                "bridge_command_chair bridge_navigation bridge_engines bridge_sensors helm", "bridge_comms bridge_tactical bridge_holotable workstation_ingenieur workstation_medecin_console", "camera card_reader_unlinked card_reader_managed light_switch ship_light fire_detector fire_suppressor", "speaker microphone power_panel deck_meter fe_converter workstation_pilote_wall", "heater cooler airlock_panel vent transfer_grille gas_pipe"};
        for (int k = 0; k < small.length; k++) { int n = k; boolean wall = k >= 6; LATE.add(new Shot("95_" + (char) ('a' + k) + "_blocks", (mc, s) -> s.execute(() -> gallery(s, 6 + n, java.util.List.of(small[n].split(" ")), wall ? 1 : 2, wall ? 3.6 : 5.2, wall ? 0.4 : 1.1, wall ? 6 : 20)), 26)); }
        LATE.add(new Shot("99_items", (mc, s) -> { mc.options.hideGui = false;
            var box = new net.minecraft.world.SimpleContainer(54); int i = 0;
            for (var it : fr.wecraft.rebirth.registry.ModItems.ITEMS.getEntries()) { String id = it.getId().getPath(); if (i >= 54) break; if (id.matches("(window|pressure_door|ammo|workstation|giant|exterior|airlock_g|door_p|ship_sign|memorial).*") || it.get() instanceof net.minecraft.world.item.BlockItem) continue; box.setItem(i++, new net.minecraft.world.item.ItemStack(it.get())); }
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(0, mc.player.getInventory(), box), mc.player.getInventory(), net.minecraft.network.chat.Component.literal("Objets")));
        }, 8));
        for (String id : new String[]{"ar7", "p9", "breacher", "horizon", "hull_cutter"})
            LATE.add(new Shot("99_hand_" + id, (mc, s) -> { mc.setScreen(null); var it = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RebirthMod.id(id))); s.execute(() -> s.getPlayerList().getPlayers().get(0).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, it)); }, 14));
        LATE.add(new Shot("98_suit_eva", (mc, s) -> suitLook(mc, s, "eva", "medecin", "bar", 3, false), 16));
        LATE.add(new Shot("98_suit_eva_dos", (mc, s) -> suitLook(mc, s, "eva", "medecin", "bar", 3, true), 10));
        LATE.add(new Shot("98_suit_hazmat", (mc, s) -> suitLook(mc, s, "hazmat", "securite", "chevron", 2, false), 16));
        LATE.add(new Shot("98_suit_hazmat_dos", (mc, s) -> suitLook(mc, s, "hazmat", "securite", "chevron", 2, true), 10));
        LATE.add(new Shot("98_suit_et", (mc, s) -> suitLook(mc, s, "et", "explorateur", "star", 2, false), 16));
        LATE.add(new Shot("98_suit_et_dos", (mc, s) -> suitLook(mc, s, "et", "explorateur", "star", 2, true), 10));
        LATE.add(new Shot("87_votes", (mc, s) -> { chipShot(mc, "VOTES"); fr.wecraft.rebirth.client.chip.ChipScreen.testVotes("V1", false, false); }, 6));
        LATE.add(new Shot("87_votes_multi", (mc, s) -> { chipShot(mc, "VOTES"); fr.wecraft.rebirth.client.chip.ChipScreen.testVotes("V2", false, false); }, 6));
        LATE.add(new Shot("87_votes_cache", (mc, s) -> { chipShot(mc, "VOTES"); fr.wecraft.rebirth.client.chip.ChipScreen.testVotes("V3", false, false); }, 6));
        LATE.add(new Shot("87_votes_clos", (mc, s) -> { chipShot(mc, "VOTES"); fr.wecraft.rebirth.client.chip.ChipScreen.testVotes("V4", true, false); }, 6));
        LATE.add(new Shot("87_votes_ouvrir", (mc, s) -> { chipShot(mc, "VOTES"); fr.wecraft.rebirth.client.chip.ChipScreen.testVotes("", false, true); }, 6));
        LATE.add(new Shot("87_votes_libre", (mc, s) -> { chipShot(mc, "VOTES"); fr.wecraft.rebirth.client.chip.ChipScreen.testVotes("libre", false, true); }, 6));
        LATE.add(new Shot("86_zoo_faune", (mc, s) -> { chipShot(mc, "BESTIARY"); fr.wecraft.rebirth.client.chip.ChipScreen.testZoo(0, "mastodonte"); }, 8));
        LATE.add(new Shot("86_zoo_inconnue", (mc, s) -> fr.wecraft.rebirth.client.chip.ChipScreen.testZoo(0, "crabe_diamant"), 5));
        LATE.add(new Shot("86_zoo_flore", (mc, s) -> fr.wecraft.rebirth.client.chip.ChipScreen.testZoo(1, "campanule_froide"), 5));
        LATE.add(new Shot("86_zoo_monde", (mc, s) -> fr.wecraft.rebirth.client.chip.ChipScreen.testZoo(2, "venus"), 5));
        LATE.add(new Shot("86_zoo_a_analyser", (mc, s) -> fr.wecraft.rebirth.client.chip.ChipScreen.testZoo(2, "proxima_b"), 5));
        salles();
        LATE.add(new Shot("A_alpha_jour", (mc, s) -> alpha(mc, s, 586.5, 88.8, 43.5, 27.6f, -17f, 3000), 260));
        LATE.add(new Shot("A_alpha_nuit", (mc, s) -> alpha(mc, s, 586.5, 88.8, 43.5, 27.6f, -17f, 17000), 70));
        LATE.add(new Shot("A_alpha_ciel", (mc, s) -> alpha(mc, s, 332.5, 86.8, -176.5, Float.NaN, Float.NaN, 14500), 200));
        LATE.add(new Shot("A_alpha_marais", (mc, s) -> alpha(mc, s, 265.5, 77.8, 324.5, -79.9f, -23.5f, 18000), 220));
        LATE.add(new Shot("A_alpha_iles", (mc, s) -> alpha(mc, s, 466.5, 232.8, 3.5, -52.6f, 8f, 1500), 240));
        for (String id : fr.wecraft.rebirth.monde.Mondes.MONDES.keySet()) LATE.add(new Shot("M_" + id, (mc, s) -> monde(mc, s, id), 40));
        // l'analyseur de terrain posé sur un monde vivant : au travail, puis son verdict, page par page
        LATE.add(new Shot("A_analyse_fore", (mc, s) -> { monde(mc, s, "ross_128_b"); s.execute(() -> analyseur(s, 700, "")); }, 90));
        LATE.add(new Shot("A_analyse_verdict", (mc, s) -> s.execute(() -> analyseur(s, 1500, "N2 76 %  O2 21 %  CO2 1 %  ·  104 kPa")), 40));
        LATE.add(new Shot("A_analyse_page", (mc, s) -> {}, 130));
        // formes de vie rangées par encombrement : autant qu'il en tient dans douze blocs, de près
        for (int i = 0; i < 12; i++) { int k = i; LATE.add(new Shot("96_betes_" + i, (mc, s) -> { mc.options.hideGui = true; mc.options.fov().set(48); var r = rangees(); if (k < r.size()) { var l = r.get(k); s.execute(() -> betes(s, 31 + k, l)); } }, i == 0 ? 110 : 34)); }
        String[] J = {"equipage", "officier", "armee", "armee_officier", "securite", "colon", "ingenieur", "medecin", "pilote", "explorateur", "scientifique", "chercheur", "agronome", "cuisinier", "logistique", "communications", "administration", "accueil", "technicien", "medecin_bord", "infirmier", "pompier", "mineur", "raffineur", "constructeur", "entretien"};
        for (int i = 0; i < J.length; i += 6) { int k = i; LATE.add(new Shot("97_tenues_" + i / 6, (mc, s) -> tenues(mc, s, java.util.Arrays.copyOfRange(J, k, Math.min(J.length, k + 6)), false), 30)); LATE.add(new Shot("97_tenues_" + i / 6 + "_dos", (mc, s) -> tenues(mc, s, java.util.Arrays.copyOfRange(J, k, Math.min(J.length, k + 6)), true), 8)); }
        LATE.add(new Shot("97_manche", (mc, s) -> { mc.options.hideGui = false; mc.options.fov().set(70); for (var m : MANNEQUINS) mc.level.removeEntity(m.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED); MANNEQUINS.clear(); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); fr.wecraft.rebirth.client.uniform.ClientUniforms.onSync(new fr.wecraft.rebirth.identity.Uniforms.Sync("{\"" + mc.player.getUUID() + "\":{\"t\":\"officier\",\"k\":\"bar\",\"n\":3,\"c\":\"#e8c04a\",\"nm\":\"\"}}")); s.execute(() -> { var p = s.getPlayerList().getPlayers().get(0); p.getInventory().armor.clear(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); }); }, 14));
        java.util.List<String> AN = java.util.List.of("microscope+", "blood_analyzer+", "incubator+", "assay_bench+", "pharma_synthesizer+", "cooler+", "depressurizer+", "force_field_generator+", "antimatter_tank", "comlink", "helm", "bridge_sensors", "bridge_tactical", "workstation_pilote", "vent");
        LATE.add(new Shot("99_anim_a", (mc, s) -> {
            mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.fov().set(44); s.execute(() -> gallery(s, 30, AN.subList(0, 8), 2, 10.5, 1.4, 6f));
            String err = fr.wecraft.rebirth.client.giant.AnimatedBlocks.selfTest();
            if (err == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK animations {} états", fr.wecraft.rebirth.client.giant.AnimatedBlocks.size()); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL animations {}", err);
        }, 60));
        LATE.add(new Shot("99_anim_b", (mc, s) -> {}, 14));
        LATE.add(new Shot("99_anim_c", (mc, s) -> s.execute(() -> gallery(s, 40, AN.subList(8, 15), 2, 9.5, 1.6, 4f)), 60));
        LATE.add(new Shot("99_anim_d", (mc, s) -> {}, 14));
        LATE.add(new Shot("98_suit_sans_uniforme", (mc, s) -> suitLook(mc, s, "et", null, "none", 0, false), 16));
    }

    /** Le joueur en combinaison complète, de face ou de dos ; template null : sans uniforme. */
    private static final java.util.List<net.minecraft.client.player.RemotePlayer> MANNEQUINS = new java.util.ArrayList<>();
    /** Six tenues côte à côte, portées par des mannequins. */
    private static void tenues(Minecraft mc, MinecraftServer server, String[] jobs, boolean back) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.fov().set(38);
        for (var m : MANNEQUINS) mc.level.removeEntity(m.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED); MANNEQUINS.clear();
        String[] kinds = {"bar", "star", "chevron"}; StringBuilder js = new StringBuilder("{");
        for (int i = 0; i < jobs.length; i++) {
            var id = java.util.UUID.nameUUIDFromBytes(jobs[i].getBytes()); var m = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(id, "?")) { @Override public boolean shouldShowName() { return false; } };
            m.setId(-88_000 - i); double x = 1402 + i * 1.7; m.moveTo(x, 116, 1400 + 6 * 60 + 4, back ? 180 : 0, 0); m.yBodyRot = m.yBodyRotO = m.yHeadRot = m.yHeadRotO = back ? 150 : -20; m.setYRot(back ? 150 : -20); m.setOldPosAndRot(); mc.level.addEntity(m); MANNEQUINS.add(m);
            js.append(i == 0 ? "" : ",").append("\"" + id + "\":{\"t\":\"" + jobs[i] + "\",\"k\":\"" + kinds[i % 3] + "\",\"n\":" + (1 + i % 4) + ",\"c\":\"" + (i % 2 == 0 ? "#e8c04a" : "#d8e0e8") + "\",\"nm\":\"Ada Okafor\"}");
        }
        fr.wecraft.rebirth.client.uniform.ClientUniforms.onSync(new fr.wecraft.rebirth.identity.Uniforms.Sync(js + "}"));
        server.execute(() -> { var p = server.getPlayerList().getPlayers().get(0); p.closeContainer(); p.getAbilities().flying = false; p.onUpdateAbilities(); p.teleportTo(server.overworld(), 1406.2, 116, 1400 + 6 * 60 + 11.4, 180f, 4f); });
    }

    /** Six bêtes alignées, immobiles, dans une salle claire. */
    private static java.util.List<java.util.List<String>> rangees() {
        java.util.List<java.util.List<String>> r = new java.util.ArrayList<>(); float libre = 0;
        for (var e : fr.wecraft.rebirth.monde.Mondes.ESPECES.values().stream().sorted(java.util.Comparator.comparingDouble(x -> x.taille)).toList()) {
            float w = large(e.id); if (r.isEmpty() || w > libre) { r.add(new java.util.ArrayList<>()); libre = 12.4f; }
            r.get(r.size() - 1).add(e.id); libre -= w;
        }
        return r;
    }
    private static float large(String id) { var m = fr.wecraft.rebirth.client.giant.GiantMesh.get("bete_" + id); return m == null ? 2 : m.extent()[2] * 1.7f * fr.wecraft.rebirth.monde.Mondes.ESPECES.get(id).taille / 16f + 0.5f; }
    private static void betes(MinecraftServer server, int k, java.util.List<String> ids) {
        float tout = 0; for (String id : ids) tout += large(id);
        gallery(server, k, java.util.Collections.nCopies(3, "-"), 5, 9.5, 1.7, 5f); var l = server.overworld(); double x = 1407.5 - tout / 2;
        for (int i = 0; i < ids.size(); i++) {
            var b = fr.wecraft.rebirth.registry.ModEntities.BETE.get().create(l); b.espece(ids.get(i)); b.setNoAi(true); b.setNoGravity(true); b.setPersistenceRequired(); float w = large(ids.get(i));
            b.moveTo(x + w / 2, b.espece().vole() || b.espece().nage() ? 116.9 : 116, 1400 + k * 60, i % 2 == 0 ? 35 : -35, 0); b.yBodyRot = b.yHeadRot = b.getYRot(); l.addFreshEntity(b); x += w;
        }
    }

    /* ---- salles préfabriquées : les quatre, montées l'une à côté de l'autre, vues de l'intérieur ; l'aperçu du module ; l'interrupteur */
    private static BlockPos salleO(int i) { return new BlockPos(5000 + 60 * i, 150, 5000); }
    private static void salleVue(Minecraft mc, MinecraftServer s, int i, double[] c, double[] v, int fov) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.fov().set(fov);
        s.execute(() -> {
            fr.wecraft.rebirth.chip.ShipLights.essai = true; var l = s.overworld(); BlockPos o = salleO(i); var ch = fr.wecraft.rebirth.salle.Chantiers.de(l); var plan = fr.wecraft.rebirth.salle.Salle.de(fr.wecraft.rebirth.salle.Salle.IDS.get(i));
            if (ch.a(o.offset(0, 1, -3)) == null) ch.finir(l, ch.commencer(l, plan, new fr.wecraft.rebirth.salle.Salle.Lieu(o, net.minecraft.core.Direction.NORTH), false, "essai", new java.util.UUID(1, 1)));
            var p = s.getPlayerList().getPlayers().get(0); p.closeContainer(); p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities();
            double dx = v[0] - c[0], dy = v[1] - c[1], dz = v[2] - c[2]; p.teleportTo(l, o.getX() + c[0], o.getY() + c[1] - 1.62, o.getZ() + c[2], (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        });
    }
    private static fr.wecraft.rebirth.chip.ShipLights.Regime regime(String k) {
        return switch (k) {
            case "jour" -> new fr.wecraft.rebirth.chip.ShipLights.Regime(fr.wecraft.rebirth.chip.ShipLightBlock.Ambiance.JOUR, null, 0, k); case "nuit" -> new fr.wecraft.rebirth.chip.ShipLights.Regime(fr.wecraft.rebirth.chip.ShipLightBlock.Ambiance.NUIT, null, 0, k);
            case "feu" -> fr.wecraft.rebirth.chip.ShipLights.FEU; case "fuite" -> fr.wecraft.rebirth.chip.ShipLights.FUITE; case "secours" -> fr.wecraft.rebirth.chip.ShipLights.SECOURS; case "atlas" -> fr.wecraft.rebirth.chip.ShipLights.REBELLE; case "manuel" -> fr.wecraft.rebirth.chip.ShipLights.MANUEL;
            default -> fr.wecraft.rebirth.chip.ShipLights.alerte(k.substring(1));
        };
    }
    private static void onglet(Minecraft mc, String id) {
        mc.options.hideGui = false; mc.gameMode.setLocalMode(GameType.CREATIVE);
        var R = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB; net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
        if (id.equals("main")) {
            java.util.Map<net.minecraft.world.item.Item, String> ou = new java.util.HashMap<>(); java.util.List<String> doubles = new java.util.ArrayList<>(), hors = new java.util.ArrayList<>(); StringBuilder n = new StringBuilder();
            for (var e : R.entrySet()) { if (!e.getKey().location().getNamespace().equals(RebirthMod.MODID)) continue; String t = e.getKey().location().getPath(); n.append(t).append('=').append(e.getValue().getDisplayItems().size()).append(' '); for (var st : e.getValue().getDisplayItems()) { String q = ou.put(st.getItem(), t); if (q != null && !q.equals(t)) doubles.add(st.getItem() + ":" + q + "+" + t); } }
            for (var it : net.minecraft.core.registries.BuiltInRegistries.ITEM) if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it).getNamespace().equals(RebirthMod.MODID) && !ou.containsKey(it)) hors.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it).getPath());
            RebirthMod.LOGGER.info("REBIRTH_ONGLETS {}| doubles {} | sans onglet {}", n, doubles, hors);
        }
        try { var f = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredField("selectedTab"); f.setAccessible(true); f.set(null, R.get(RebirthMod.id(id))); } catch (ReflectiveOperationException e) { RebirthMod.LOGGER.warn("onglet {}", id, e); }
        mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false));
    }
    private static BlockPos base;
    private static void baseMars(Minecraft mc, MinecraftServer s, boolean dedans) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.fov().set(80); fr.wecraft.rebirth.client.monde.MondeClient.muet = true;
        s.execute(() -> {
            var l = s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, RebirthMod.id("mars"))); Vec3 a = fr.wecraft.rebirth.monde.Lois.arrivee(l, new Vec3(900, 100, 900)); var P = fr.wecraft.rebirth.monde.terrain.Planete.de(l); int h = 0; for (int x = -20; x <= 20; x += 5) for (int z = -40; z <= 4; z += 4) h = Math.max(h, P.sol((int) a.x + x, (int) a.z + z, false)); BlockPos o = dedans && base != null ? base : BlockPos.containing(a.x, h + 1, a.z); base = o; var ch = fr.wecraft.rebirth.salle.Chantiers.de(l); var N = net.minecraft.core.Direction.NORTH;
            if (!dedans) { Object[][] B = {{"base_sas", o, N}, {"base_noeud", o.north(7), N}, {"base_habitat", o.north(11).west(4), net.minecraft.core.Direction.WEST}, {"base_serre", o.north(11).east(4), net.minecraft.core.Direction.EAST}, {"base_tunnel", o.north(15), N}, {"base_energie", o.north(22), N}}; for (Object[] b : B) ch.finir(l, ch.commencer(l, fr.wecraft.rebirth.salle.Salle.de((String) b[0]), new fr.wecraft.rebirth.salle.Salle.Lieu((BlockPos) b[1], (net.minecraft.core.Direction) b[2]), false, "essai", new java.util.UUID(1, 1))); }
            s.overworld().setDayTime(4000); var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities(); if (dedans) p.teleportTo(l, o.getX() + .5, o.getY() + .1, o.getZ() - 7.6, 180, 4); else p.teleportTo(l, o.getX() + 19, o.getY() + 11, o.getZ() + 9, 140, 26);
        });
    }
    /** Déco posée par le code même du jeu (getStateForPlacement), comme à la main. */
    private static void decoPlanche(Minecraft mc, MinecraftServer s, int k) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.fov().set(70);
        s.execute(() -> {
            var l = s.overworld(); BlockPos o = new BlockPos(6200, 150, 5000 + 40 * k); var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(l, o.getX() + 14.5, o.getY() + 6.5, o.getZ() + 15.5, 180, 24);
            for (int x = -2; x <= 31; x++) for (int z = -10; z <= 12; z++) l.setBlock(o.offset(x, -1, z), fr.wecraft.rebirth.registry.ModBlocks.PLANCHER_BORD.get().defaultBlockState().setValue(fr.wecraft.rebirth.salle.Habillage.PX, Math.floorMod(x, 3)).setValue(fr.wecraft.rebirth.salle.Habillage.PZ, Math.floorMod(z, 3)), 2);
            var L = new java.util.ArrayList<>(fr.wecraft.rebirth.deco.Deco.TOUS.values()); L.removeIf(b -> k == 0 != java.util.Set.of("mur", "sol", "plafond", "vitre", "guide", "lumineux", "dalle", "escalier").contains(b.g));
            if (k == 0) {   // une travée de quatre blocs de large par matière, posée du milieu vers les bords
                for (int i = 0; i < L.size(); i++) { var b = fr.wecraft.rebirth.deco.Deco.BLOCS.get(L.get(i).id).get(); int x0 = (i % 9) * 3 + 1, z0 = -(i / 9) * 4; for (int[] c : new int[][]{{1, 0}, {0, 0}, {2, 0}, {1, 1}, {2, 1}, {0, 1}, {1, 2}, {0, 2}, {2, 2}}) if (z0 > -9 || c[1] < 3) pose(l, p, b, o.offset(x0 + c[0], c[1] + (i / 9) * 3, z0), net.minecraft.core.Direction.NORTH); }
                return;
            }
            int n = (L.size() + 2) / 3; for (int i = (k - 1) * n; i < Math.min(L.size(), k * n); i++) { var b = L.get(i); int j = i - (k - 1) * n, x = (j % 9) * 3 + 1, z = 6 - (j / 9) * 5; var bl = fr.wecraft.rebirth.deco.Deco.BLOCS.get(b.id).get(); boolean mur = b.g.equals("mural") || b.g.equals("rang_mural"), rang = b.g.startsWith("rang") || b.g.equals("tuyau") || b.g.equals("garde");
                if (mur) for (int q = 0; q < 2; q++) for (int y = 0; y < 2; y++) l.setBlock(o.offset(x + q, y, z - 1), fr.wecraft.rebirth.registry.ModBlocks.PAROI_BORD.get().defaultBlockState(), 2);
                pose(l, p, bl, o.offset(x, mur ? 1 : 0, z), net.minecraft.core.Direction.NORTH); if (rang) pose(l, p, bl, o.offset(x + 1, mur ? 1 : 0, z), net.minecraft.core.Direction.NORTH); if (b.g.equals("colonne")) { pose(l, p, bl, o.offset(x, 1, z), net.minecraft.core.Direction.NORTH); pose(l, p, bl, o.offset(x, 2, z), net.minecraft.core.Direction.NORTH); } }
        });
    }
    private static void pose(net.minecraft.server.level.ServerLevel l, net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.block.Block b, BlockPos at, net.minecraft.core.Direction regard) {
        p.setYRot(regard.toYRot()); var st = new net.minecraft.world.item.ItemStack(b); boolean mural = b.getStateDefinition().getProperty("facing") != null && l.getBlockState(at.north()).isSolid(); var face = mural ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.UP;
        var c = new net.minecraft.world.item.context.BlockPlaceContext(l, p, net.minecraft.world.InteractionHand.MAIN_HAND, st, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), face, at, false)) { @Override public BlockPos getClickedPos() { return at; } };
        BlockState e = b.getStateForPlacement(c); if (e != null) { l.setBlock(at, e, 3); b.setPlacedBy(l, at, e, p, st); }
    }
    /** Toutes les machines alentour en marche, comme si le bord avait tout son courant. */
    private static void enMarche(Minecraft mc) { for (var b : fr.wecraft.rebirth.giant.GiantCoreBlockEntity.CHARGEES) if (b.getLevel() == mc.level && b.getBlockPos().closerThan(mc.player.blockPosition(), 48)) b.demo(); }
    /* ---- colonie : le cœur s'ouvre sur Mars, la pièce se monte ; son écran ; la colonie déclarée ouverte */
    private static BlockPos colonie;
    private static ServerLevel mars(MinecraftServer s) { return s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, RebirthMod.id("mars"))); }
    private static void colonieVue(MinecraftServer s, double x, double y, double z, double vx, double vy, double vz) { var p = s.getPlayerList().getPlayers().get(0); double dx = vx - x, dy = vy - y, dz = vz - z; p.teleportTo(mars(s), colonie.getX() + x, colonie.getY() + y - 1.62, colonie.getZ() + z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))); }
    private static fr.wecraft.rebirth.monde.Colonie coeur(MinecraftServer s) { return mars(s).getBlockEntity(colonie.offset(0, 0, -8)) instanceof fr.wecraft.rebirth.monde.Colonie c ? c : null; }
    private static void geste(MinecraftServer s, String op, String v) { var o = new com.google.gson.JsonObject(); o.addProperty("op", "col." + op); o.addProperty("v", v); fr.wecraft.rebirth.monde.Colonie.action(s.getPlayerList().getPlayers().get(0), colonie.offset(0, 0, -8), o); }
    private static void colonies() {
        LATE.add(new Shot("C_eclosion_0", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.fov().set(80); fr.wecraft.rebirth.client.monde.MondeClient.muet = true; s.execute(() -> {
            var l = mars(s); Vec3 a = fr.wecraft.rebirth.monde.Lois.arrivee(l, new Vec3(1500, 100, 1500)); int h = l.getMinBuildHeight(); for (int x = -12; x <= 12; x += 3) for (int z = -21; z <= 0; z += 3) { l.getChunk(((int) a.x + x) >> 4, ((int) a.z + z) >> 4); h = Math.max(h, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) a.x + x, (int) a.z + z)); }
            colonie = new BlockPos((int) a.x, h, (int) a.z); s.overworld().setDayTime(4000); var p = s.getPlayerList().getPlayers().get(0); p.closeContainer(); p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities(); colonieVue(s, 20, 15, 11, 0, 3, -10); }); }, 120));
        LATE.add(new Shot("C_eclosion_1", (mc, s) -> s.execute(() -> fr.wecraft.rebirth.salle.Chantiers.de(mars(s)).eclore(mars(s), fr.wecraft.rebirth.salle.Salle.de("colonie_centre"), new fr.wecraft.rebirth.salle.Salle.Lieu(colonie, net.minecraft.core.Direction.NORTH), "essai", new java.util.UUID(1, 1))), 70));
        LATE.add(new Shot("C_eclosion_2", (mc, s) -> {}, 110)); LATE.add(new Shot("C_eclosion_3", (mc, s) -> {}, 100)); LATE.add(new Shot("C_eclosion_4", (mc, s) -> {}, 150));
        LATE.add(new Shot("C_piece", (mc, s) -> s.execute(() -> { colonieVue(s, .5, 1.8, -1.2, .5, 3.4, -10); if (coeur(s) == null) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL colonie sans cœur"); }), 60));
        LATE.add(new Shot("C_galerie", (mc, s) -> s.execute(() -> colonieVue(s, -7.4, 7.6, -3, 3, 4, -13)), 40)); LATE.add(new Shot("C_poste", (mc, s) -> s.execute(() -> colonieVue(s, 4.4, 7.2, -14.4, -4, 5.8, -19.4)), 40)); LATE.add(new Shot("C_coeur", (mc, s) -> s.execute(() -> colonieVue(s, 3.6, 2, -4, 0, 3, -10)), 40));
        LATE.add(new Shot("C_ecran", (mc, s) -> s.execute(() -> { var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.SURVIVAL); var I = net.minecraft.world.item.Items.IRON_INGOT; for (var e : java.util.Map.of(I, 180, net.minecraft.world.item.Items.QUARTZ, 40, net.minecraft.world.item.Items.GLOWSTONE_DUST, 12, net.minecraft.world.item.Items.COPPER_INGOT, 20).entrySet()) for (int n = e.getValue(); n > 0; n -= 64) p.getInventory().add(new net.minecraft.world.item.ItemStack(e.getKey(), Math.min(64, n)));
            colonieVue(s, .5, 1.62, -4.4, .5, 1.6, -9); if (coeur(s) != null) { fr.wecraft.rebirth.client.monde.ColonieScreen.choisir("base", "base_garage"); coeur(s).ouvrir(p); } }), 30));
        LATE.add(new Shot("C_ecran_domes", (mc, s) -> { fr.wecraft.rebirth.client.monde.ColonieScreen.choisir("dome", "dome_foret"); if (mc.screen instanceof fr.wecraft.rebirth.client.monde.ColonieScreen e) e.resize(mc, e.width, e.height); }, 20));
        LATE.add(new Shot("C_ecran_fabrique", (mc, s) -> s.execute(() -> { fr.wecraft.rebirth.client.monde.ColonieScreen.choisir("vaisseau", "couloir"); geste(s, "faire", "couloir"); }), 60));
        LATE.add(new Shot("C_ouverte", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = false; s.execute(() -> { s.getPlayerList().getPlayers().get(0).setGameMode(GameType.CREATIVE); geste(s, "ouvrir", ""); s.getPlayerList().getPlayers().get(0).closeContainer(); }); }, 14));
        LATE.add(new Shot("C_ouverte_titre", (mc, s) -> mc.setScreen(null), 40));
        // le panneau de la base : ce que la console reçoit, et ce qu'elle peut ordonner
        LATE.add(new Shot("C_alerte", (mc, s) -> { mc.options.hideGui = false; s.execute(() -> { String e = panneauBase(s); if (e == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK bases"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL bases : {}", e); colonieVue(s, .5, 1.8, -1.2, .5, 3.4, -10); }); }, 110));
        LATE.add(new Shot("C_domes", (mc, s) -> { mc.options.hideGui = true; s.execute(() -> { ordreBase(s, "base.set", o -> o.addProperty("alerte", 0)); var ch = fr.wecraft.rebirth.salle.Chantiers.de(mars(s)); var W = net.minecraft.core.Direction.WEST; var E = net.minecraft.core.Direction.EAST;
            for (Object[] b : new Object[][]{{"dome_jardin", colonie.offset(-10, 0, -10), W}, {"dome_habitat", colonie.offset(10, 0, -10), E}}) ch.finir(mars(s), ch.commencer(mars(s), fr.wecraft.rebirth.salle.Salle.de((String) b[0]), new fr.wecraft.rebirth.salle.Salle.Lieu((BlockPos) b[1], (net.minecraft.core.Direction) b[2]), false, "essai", new java.util.UUID(1, 1))); colonieVue(s, 27, 24, 24, 0, 5, -8); }); }, 160));
        LATE.add(new Shot("C_module", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = true; s.execute(() -> { var c = s.getPlayerList().getPlayers().get(0); c.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fr.wecraft.rebirth.registry.ModItems.module("base_mess").getDefaultInstance()); colonieVue(s, .5, 1.8, -15, .5, 1.4, -20); }); }, 100));
        LATE.add(new Shot("C_baguette", (mc, s) -> { mc.options.hideGui = false; s.execute(() -> { var p = s.getPlayerList().getPlayers().get(0); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fr.wecraft.rebirth.registry.ModItems.ZONE_WAND.get().getDefaultInstance()); fr.wecraft.rebirth.zone.Protected.get(s).add(mars(s), colonie.offset(-10, -1, -20), colonie.offset(10, 12, 0), "Colonie", true); colonieVue(s, 21, 19, 14, 0, 3, -10); }); }, 20));
        LATE.add(new Shot("C_baguette_choix", (mc, s) -> fr.wecraft.rebirth.client.ZoneView.essai(colonie.offset(11, -1, 4), colonie.offset(17, 3, -3)), 10));
    }
    private static void ordreBase(MinecraftServer s, String t, java.util.function.Consumer<com.google.gson.JsonObject> f) { var e = demande(s, t, f); if (e != null) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL bases : {}", e); }
    private static String demande(MinecraftServer s, String t, java.util.function.Consumer<com.google.gson.JsonObject> f) { var o = new com.google.gson.JsonObject(); o.addProperty("type", t); o.addProperty("base", "mars"); o.addProperty("by", "Essai"); f.accept(o); return fr.wecraft.rebirth.monde.Bases.commande(s, o); }
    private static String panneauBase(MinecraftServer s) {
        var a = fr.wecraft.rebirth.monde.Bases.telemetry(s); if (a.size() != 1) return a.size() + " bases annoncées"; var b = a.get(0).getAsJsonObject(); if (b.has("veille") || !b.get("id").getAsString().equals("mars") || !b.get("ouverte").getAsBoolean() || b.getAsJsonArray("modules").isEmpty() || !b.has("dehors") || !b.has("reserves")) return "état incomplet : " + b;
        String e = demande(s, "base.set", o -> o.addProperty("nom", "Ares")); if (e != null) return e; if (!coeur(s).nom().equals("Ares")) return "nom refusé"; String k = b.getAsJsonArray("modules").get(0).getAsJsonObject().get("k").getAsString(); if (demande(s, "base.demonter", o -> o.addProperty("module", k)) == null) return "la pièce centrale s'est démontée";
        e = demande(s, "base.annonce", o -> o.addProperty("text", "Essai du panneau.")); if (e != null) return e; e = demande(s, "base.set", o -> o.addProperty("alerte", 2)); return e;
    }
    /** Les grandes pièces de décor, en rangs, en marche. */
    private static void grands(Minecraft mc, MinecraftServer s, int k) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.fov().set(70);
        s.execute(() -> {
            var l = s.overworld(); BlockPos o = new BlockPos(6800, 150, 5000 + 60 * k); var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(l, o.getX() + 17.5, o.getY() + 7, o.getZ() + 17, 180, 12);
            for (int x = -4; x <= 40; x++) for (int z = -10; z <= 8; z++) l.setBlock(o.offset(x, -1, z), fr.wecraft.rebirth.registry.ModBlocks.PLANCHER_BORD.get().defaultBlockState().setValue(fr.wecraft.rebirth.salle.Habillage.PX, Math.floorMod(x, 3)).setValue(fr.wecraft.rebirth.salle.Habillage.PZ, Math.floorMod(z, 3)), 2);
            var L = new java.util.ArrayList<>(fr.wecraft.rebirth.deco.Grands.BLOCS.values()); int x = 0; for (int i = k * 6; i < Math.min(L.size(), k * 6 + 6); i++) { var b = L.get(i).get(); x += b.spec.w() / 2; b.poser(l, o.offset(x, 0, 0), net.minecraft.core.Direction.SOUTH); x += b.spec.w() / 2 + 2; }
        });
    }
    /* ---- piquets de périmètre et ascenseur, sur une dalle à part */
    private static final BlockPos PERI = new BlockPos(6800, 150, 5500);
    private static int cabine;
    private static void dalle(ServerLevel l, int r) { for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) l.setBlock(PERI.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2); }
    private static void rate(String t) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL {}", t); }
    private static void vueDe(MinecraftServer s, double x, double y, double z, double vx, double vy, double vz) { var p = s.getPlayerList().getPlayers().get(0); double dx = vx - x, dy = vy - y, dz = vz - z; p.teleportTo(s.overworld(), PERI.getX() + x, PERI.getY() + y - 1.62, PERI.getZ() + z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))); }
    private static void outils() {
        LATE.add(new Shot("P_perimetre", (mc, s) -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.fov().set(80); s.execute(() -> {
            var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); vueDe(s, 15, 9, 20, 0, 1, 0); dalle(l, 20); fr.wecraft.rebirth.perimetre.PiquetBlockEntity.essai = true;
            for (int[] q : new int[][]{{-10, -8}, {9, -9}, {12, 2}, {2, 11}, {-9, 9}, {-13, 0}}) pose(l, p, fr.wecraft.rebirth.registry.ModBlocks.PIQUET.get(), PERI.offset(q[0], 0, q[1]), net.minecraft.core.Direction.NORTH);
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(l); z.moveTo(PERI.getX() + .5, PERI.getY(), PERI.getZ() + 15.5); z.setPersistenceRequired(); l.addFreshEntity(z); }); }, 130));
        LATE.add(new Shot("P_perimetre_pres", (mc, s) -> s.execute(() -> {
            vueDe(s, 9, 1.8, 14, 7, 2, 6); var l = s.overworld(); var g = fr.wecraft.rebirth.perimetre.Perimetres.get(l).groupe(PERI.offset(12, 0, 2)); var c = fr.wecraft.rebirth.registry.ModBlocks.CHAMP_PERIMETRE.get().defaultBlockState(); var z = l.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, new net.minecraft.world.phys.AABB(PERI).inflate(40));
            if (g == null || g.tour.size() != 6 || !g.ferme || !g.actif()) { rate("périmètre : boucle absente"); return; } if (!fr.wecraft.rebirth.perimetre.Perimetres.protege(l, PERI.getX(), PERI.getZ()) || fr.wecraft.rebirth.perimetre.Perimetres.protege(l, PERI.getX() + 18, PERI.getZ())) { rate("périmètre : intérieur mal compris"); return; }
            int n = 0; for (BlockPos q : BlockPos.betweenClosed(PERI.offset(-14, 0, -10), PERI.offset(13, 0, 12))) if (l.getBlockState(q).is(c.getBlock())) n++; if (n < 60) { rate("périmètre : " + n + " cases de champ"); return; }
            if (!z.isEmpty() && (c.getCollisionShape(l, PERI, net.minecraft.world.phys.shapes.CollisionContext.of(z.get(0))).isEmpty() || !c.getCollisionShape(l, PERI, net.minecraft.world.phys.shapes.CollisionContext.of(s.getPlayerList().getPlayers().get(0))).isEmpty())) { rate("périmètre : mauvais passage"); return; } RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK perimetre {} cases", n); }), 30));
        LATE.add(new Shot("P_ascenseur", (mc, s) -> { s.execute(() -> {
            var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); BlockPos o = PERI.offset(0, 0, -3); var P = fr.wecraft.rebirth.registry.ModBlocks.PAROI_BORD.get().defaultBlockState(); var S = fr.wecraft.rebirth.registry.ModBlocks.PLANCHER_BORD.get().defaultBlockState();
            for (int y = 0; y < 15; y++) for (int x = -2; x <= 2; x++) { l.setBlock(o.offset(x, y, -2), P, 2); if (Math.abs(x) == 2) for (int z = -1; z <= 1; z++) l.setBlock(o.offset(x, y, z), P, 2); }
            for (int e = 1; e < 3; e++) for (int x = -2; x <= 2; x++) for (int z = 2; z <= 5; z++) l.setBlock(o.offset(x, e * 5 - 1, z), S, 2);
            for (int e = 0; e < 3; e++) { l.setBlock(o.offset(3, e * 5 + 1, 2), P, 2); l.setBlock(o.offset(2, e * 5 + 1, 2), P, 2); l.setBlock(o.offset(2, e * 5 + 1, 3), fr.wecraft.rebirth.registry.ModBlocks.BORNE_PALIER.get().defaultBlockState().setValue(fr.wecraft.rebirth.ascenseur.BorneBlock.FACING, net.minecraft.core.Direction.SOUTH), 3); }
            cabine = fr.wecraft.rebirth.ascenseur.Ascenseur.poser(l, new net.minecraft.world.phys.Vec3(o.getX() + .5, o.getY() - fr.wecraft.rebirth.ascenseur.Ascenseur.SOL + .001, o.getZ() + .5), 0).getId(); vueDe(s, 4.5, 4, 8, 0, 4, -3); }); }, 60));
        LATE.add(new Shot("P_ascenseur_dedans", (mc, s) -> s.execute(() -> {
            var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); var a = (fr.wecraft.rebirth.ascenseur.Ascenseur) l.getEntity(cabine); p.getAbilities().flying = false; p.onUpdateAbilities(); vueDe(s, .5, 1.7, -3.2, .5, 1.6, 6); var q = a.paliers(); if (q.size() != 3) { rate("ascenseur : " + q.size() + " paliers"); return; } a.demander(l, q.get(2).y(), p); if (!a.roule()) rate("ascenseur : il ne part pas"); }), 34));
        LATE.add(new Shot("P_ascenseur_haut", (mc, s) -> s.execute(() -> { var a = (fr.wecraft.rebirth.ascenseur.Ascenseur) s.overworld().getEntity(cabine); var p = s.getPlayerList().getPlayers().get(0); double d = p.getY() - a.getY() - fr.wecraft.rebirth.ascenseur.Ascenseur.SOL; if (Math.abs(d) > 0.9 || a.getY() < PERI.getY() + 1.5) rate("ascenseur : passager à " + d + ", cabine à " + (a.getY() - PERI.getY())); }), 70));
        LATE.add(new Shot("P_ascenseur_choix", (mc, s) -> s.execute(() -> { var a = (fr.wecraft.rebirth.ascenseur.Ascenseur) s.overworld().getEntity(cabine); var p = s.getPlayerList().getPlayers().get(0); double d = p.getY() - PERI.getY() - 10; if (Math.abs(d) > 0.3 || !s.overworld().getBlockState(PERI.offset(2, 11, 0)).getValue(fr.wecraft.rebirth.ascenseur.BorneBlock.LA)) rate("ascenseur : arrivée à " + d); else RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK ascenseur"); a.ouvrir(p); }), 20));
        LATE.add(new Shot("P_bacs", (mc, s) -> { mc.setScreen(null); s.execute(() -> {
            var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); p.getAbilities().flying = true; p.onUpdateAbilities(); fr.wecraft.rebirth.perimetre.PiquetBlockEntity.essai = false; vueDe(s, -14, 3.2, 20, -14, 1.2, 14); String[] T = {"bac_plantes", "bac_plantes", "bac_plantes", "plante_bord", "arbuste_bord", "bac_tomates", "bac_tomates", "mini_serre"}; var V = new net.minecraft.world.level.block.state.BlockState[]{Blocks.FERN.defaultBlockState(), Blocks.AZALEA.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(), Blocks.FERN.defaultBlockState(), Blocks.FLOWERING_AZALEA.defaultBlockState(), ((net.minecraft.world.level.block.CropBlock) Blocks.CARROTS).getStateForAge(7), ((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).getStateForAge(7), null};
            for (int i = 0; i < T.length; i++) { BlockPos q = PERI.offset(-18 + i, 0, 16); pose(l, p, fr.wecraft.rebirth.deco.Deco.BLOCS.get(T[i]).get(), q, net.minecraft.core.Direction.NORTH); if (V[i] != null) l.setBlock(q.above(), V[i], 3); if (V[i] != null && !l.getBlockState(q.above()).canSurvive(l, q.above())) rate("bac " + T[i] + " : la plante ne tient pas"); }
            for (int x = 0; x < 2; x++) { l.setBlock(PERI.offset(-16 + x, 0, 13), fr.wecraft.rebirth.registry.ModBlocks.PAROI_BORD.get().defaultBlockState(), 2); pose(l, p, fr.wecraft.rebirth.deco.Deco.BLOCS.get("mur_vegetal").get(), PERI.offset(-16 + x, 0, 14), net.minecraft.core.Direction.NORTH); }
            fr.wecraft.rebirth.deco.Bacs.arbre(l, PERI.offset(-14, 0, 9)); }); }, 60));
        LATE.add(new Shot("P_cameleons", (mc, s) -> s.execute(() -> {
            var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); vueDe(s, 8, 4.6, 21, 8, .6, 14.5); BlockState[] M = {Blocks.OAK_PLANKS.defaultBlockState(), Blocks.SPRUCE_LOG.defaultBlockState(), fr.wecraft.rebirth.registry.ModBlocks.PAROI_BORD.get().defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState()}; int i = 0;
            for (var b : fr.wecraft.rebirth.cameleon.Cameleon.TOUS.values()) { BlockPos q = PERI.offset(2 + i % 7 * 2, 0, 16 - i / 7 * 3); pose(l, p, b.get(), q, net.minecraft.core.Direction.NORTH); if (l.getBlockEntity(q) instanceof fr.wecraft.rebirth.cameleon.CameleonBlockEntity c) { if (i != 13) c.montrer(M[i % 4]); } else rate("caméléon sans entité : " + b.getId()); i++; }
            RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK cameleons {}", i); }), 60));
    }
    private static void salles() {
        colonies(); outils(); for (int i = 0; i < 4; i++) { int k = i; LATE.add(new Shot("G_grands_" + i, (mc, s) -> grands(mc, s, k), 80)); }
        double[][][][] V = {{{{.5, 1.7, .4}, {.5, 2.4, -9}}, {{-4.5, 1.7, -2.6}, {2, 2, -9}}, {{-5.6, 1.8, -13.6}, {3, 2.2, -5}}, {{5.5, 6.6, -2.5}, {-1, 1.5, -10}}, {{-3.4, -1.9, -4.4}, {3, -1.2, -12}}},
                {{{.5, 1.7, .4}, {.5, 2.6, -11}}, {{.5, 7.8, -2.2}, {.5, 3.5, -13}}, {{-8.5, 7.8, -19}, {4, 3, -8}}, {{8.2, 1.7, -4}, {-2, 3, -12}}}, {{{.5, 1.7, .4}, {.5, 3, -12}}, {{-7.6, 5.8, -8}, {4, 2.6, -17}}, {{7.6, 5.8, -22.6}, {-3, 3, -10}}},
                {{{.5, 1.7, .4}, {.5, 2, -10}}, {{7.5, 1.8, -2.2}, {-4, 1.8, -10}}}};
        // les autres : une vue chacune, deux quand il y a de quoi
        java.util.Map<String, double[][]> N = new java.util.LinkedHashMap<>();
        N.put("gravite", new double[][]{{.5, 1.7, 1.2}, {.5, 2.6, -9}}); N.put("energie", new double[][]{{-7.4, 1.8, -5.4}, {4, 1.4, -6.5}}); N.put("matiere_noire", new double[][]{{.5, 1.7, .8}, {.5, 2.2, -9}}); N.put("bouclier", new double[][]{{.5, 1.7, 1.2}, {.5, 3.2, -9}}); N.put("ergols", new double[][]{{.5, 1.7, .8}, {.5, 2, -9}}); N.put("recyclage", new double[][]{{.5, 1.7, .8}, {.5, 1.8, -8}});
        N.put("mess", new double[][]{{-7.2, 2, -2}, {4, .8, -12.5}}); N.put("quartiers", new double[][]{{.5, 1.7, .5}, {.5, 1.4, -9}}); N.put("infirmerie", new double[][]{{.5, 1.7, .6}, {.5, 1, -9}}); N.put("commandement", new double[][]{{.5, 1.9, .6}, {.5, 1.4, -11}}); N.put("soute", new double[][]{{.5, 1.8, .8}, {.5, 1.8, -12}}); N.put("laboratoire", new double[][]{{.5, 1.7, .5}, {.5, 1, -8}}); N.put("reunion", new double[][]{{.5, 1.8, .4}, {.5, 1, -9}});
        N.put("securite", new double[][]{{.5, 1.7, .4}, {-1, 1, -8}}); N.put("serre", new double[][]{{.5, 1.8, .4}, {.5, 1, -11}}); N.put("sanitaires", new double[][]{{.5, 1.7, .4}, {.5, 1, -8}}); N.put("couloir", new double[][]{{.5, 1.7, 1.4}, {.5, 1.5, -8}}); N.put("base_sas", new double[][]{{.5, 1.7, 5}, {.5, 1.6, 0}}); N.put("base_habitat", new double[][]{{.5, 1.8, .4}, {.5, 1, -9}}); N.put("base_serre", new double[][]{{.5, 1.8, .4}, {.5, 1.4, -9}}); N.put("base_energie", new double[][]{{.5, 1.8, .4}, {.5, 1.4, -9}});
        N.put("colonie_centre", new double[][]{{-6.2, 4.6, -2}, {2, 1, -9}}); N.put("base_garage", new double[][]{{.5, 1.9, .6}, {.5, 2, -13}}); N.put("base_place", new double[][]{{.5, 1.8, .4}, {.5, 1.6, -9}}); N.put("base_observatoire", new double[][]{{.5, 1.8, .4}, {.5, 1.8, -9}}); N.put("base_dortoir", new double[][]{{.5, 1.8, .4}, {.5, 1, -9}}); N.put("salon", new double[][]{{.5, 1.8, .4}, {.5, 1, -10}}); N.put("sport", new double[][]{{.5, 1.8, .4}, {.5, 1, -9}}); N.put("cabine", new double[][]{{-.8, 1.8, .4}, {.2, 1, -9}}); N.put("atelier", new double[][]{{.5, 1.9, .4}, {.5, 1.1, -9}});
        N.put("colonie_centre", new double[][]{{.5, 1.8, -.4}, {.5, 3.6, -12}}); for (String k : new String[]{"dome_jardin", "dome_cultures", "dome_habitat", "dome_planetarium"}) N.put(k, new double[][]{{.5, 1.9, -1}, {.5, 2.6, -9}}); for (String k : new String[]{"dome_foret", "dome_place", "dome_industrie"}) N.put(k, new double[][]{{.5, 1.9, -1}, {.5, 3, -13}});
        for (String k : new String[]{"base_commandement", "base_reunion", "base_securite", "base_salon", "base_cabines", "base_logement", "base_bar", "base_ecole", "cinema", "observatoire", "base_reacteur", "base_ergols"}) N.put(k, new double[][]{{.5, 1.8, .4}, {.5, 1.4, -10}}); N.put("base_tour", new double[][]{{-2.2, 11.8, -1.4}, {2, 10.8, -6}}); N.put("base_piste", new double[][]{{.5, 6, 3}, {.5, 0, -12}}); N.put("base_solaire", new double[][]{{.5, 4, 3}, {.5, 1, -9}}); N.put("base_forage", new double[][]{{.5, 4, 4}, {.5, 3, -8}});
        for (var e : N.entrySet()) { int a = fr.wecraft.rebirth.salle.Salle.IDS.indexOf(e.getKey()); boolean m = fr.wecraft.rebirth.salle.Salle.de(e.getKey()) != null && !fr.wecraft.rebirth.salle.Salle.de(e.getKey()).machines.isEmpty(); LATE.add(new Shot("R_" + e.getKey(), (mc, s) -> salleVue(mc, s, a, e.getValue()[0], e.getValue()[1], 88), 80)); if (m) LATE.add(new Shot("R_" + e.getKey() + "_marche", (mc, s) -> enMarche(mc), 50)); }
        // la lumière du bord : une même salle dans chaque régime, puis les éclairages de déco pendant une alerte
        String lt = fr.wecraft.rebirth.client.Lueurs.autoTest(); if (lt == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK lueurs"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL lueurs : {}", lt);
        for (String k : new String[]{"jour", "nuit", "a1", "a3", "a5", "feu", "fuite", "secours", "atlas", "manuel"}) LATE.add(new Shot("L_" + k, (mc, s) -> { fr.wecraft.rebirth.chip.ShipLights.force = regime(k); salleVue(mc, s, fr.wecraft.rebirth.salle.Salle.IDS.indexOf("commandement"), N.get("commandement")[0], N.get("commandement")[1], 88); }, 70));
        LATE.add(new Shot("L_deco_a4", (mc, s) -> { fr.wecraft.rebirth.chip.ShipLights.force = regime("a4"); decoPlanche(mc, s, 1); }, 70)); LATE.add(new Shot("L_deco_jour", (mc, s) -> { fr.wecraft.rebirth.chip.ShipLights.force = null; decoPlanche(mc, s, 1); }, 60));
        // une base entière sur Mars : sas, nœud, habitat, serre, énergie, vue du dehors puis du nœud
        LATE.add(new Shot("R_base_mars", (mc, s) -> baseMars(mc, s, false), 160)); LATE.add(new Shot("R_base_mars_dedans", (mc, s) -> baseMars(mc, s, true), 40));
        // les onglets créatifs : un objet, un onglet
        for (String t : new String[]{"main", "armory", "portes", "deco", "salles", "branding"}) LATE.add(new Shot("O_" + t, (mc, s) -> onglet(mc, t), 30));
        // tous les blocs de déco, posés à la main comme un joueur : planches de mobilier, mur prolongé dans les deux sens
        LATE.add(new Shot("R_deco_0", (mc, s) -> decoPlanche(mc, s, 0), 60)); for (int i = 1; i < 4; i++) { int k = i; LATE.add(new Shot("R_deco_" + i, (mc, s) -> decoPlanche(mc, s, k), 40)); }
        for (int i = 0; i < V.length; i++) for (int k = 0; k < V[i].length; k++) {
            int a = i, b = k; String n = "S_" + fr.wecraft.rebirth.salle.Salle.IDS.get(i) + "_" + k;
            LATE.add(new Shot(n + "_repos", (mc, s) -> salleVue(mc, s, a, V[a][b][0], V[a][b][1], 84), k == 0 ? 110 : 34)); if (k == 0 && i > 0) LATE.add(new Shot(n + "_marche0", (mc, s) -> enMarche(mc), 40)); LATE.add(new Shot(n + "_marche", (mc, s) -> enMarche(mc), k == 0 ? 60 : 26));
        }
        // l'interrupteur du réacteur : fermé, en main, ouvert
        LATE.add(new Shot("S_lame_ferme", (mc, s) -> salleVue(mc, s, 1, new double[]{-2.2, 1.5, -.6}, new double[]{-3.6, 1.0, -3.2}, 60), 30));
        LATE.add(new Shot("S_lame_course", (mc, s) -> s.execute(() -> lame(s, false)), 5));
        LATE.add(new Shot("S_lame_ouvre", (mc, s) -> s.execute(() -> lame(s, true)), 16));
        // le module en main devant un mur
        LATE.add(new Shot("S_apercu", (mc, s) -> { mc.options.hideGui = false; mc.options.fov().set(90); s.execute(() -> {
            var l = s.overworld(); BlockPos o = new BlockPos(5300, 150, 5000); for (int x = -14; x <= 14; x++) for (int y = -1; y <= 6; y++) for (int z = 0; z <= 9; z++) l.setBlock(o.offset(x, y, z), y == -1 ? fr.wecraft.rebirth.registry.ModBlocks.PLANCHER_BORD.get().defaultBlockState().setValue(fr.wecraft.rebirth.salle.Habillage.PX, Math.floorMod(x, 3)).setValue(fr.wecraft.rebirth.salle.Habillage.PZ, z % 3) : z == 0 && y < 5 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            var p = s.getPlayerList().getPlayers().get(0); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fr.wecraft.rebirth.registry.ModItems.module("atlas").getDefaultInstance()); p.teleportTo(l, 5300.5, 150, 5004.6, 180, 2); });
        }, 50));
        LATE.add(new Shot("S_chantier", (mc, s) -> { mc.options.hideGui = true; mc.options.fov().set(84); s.execute(() -> { var l = s.overworld(); var ch = fr.wecraft.rebirth.salle.Chantiers.de(l); ch.commencer(l, fr.wecraft.rebirth.salle.Salle.de("reacteur"), new fr.wecraft.rebirth.salle.Salle.Lieu(new BlockPos(5400, 150, 5000), net.minecraft.core.Direction.NORTH), false, "essai", new java.util.UUID(1, 1)); var p = s.getPlayerList().getPlayers().get(0); p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(l, 5418, 166, 5010, 140, 34); }); }, 46));
        LATE.add(new Shot("S_dehors", (mc, s) -> {}, 90));
        // compagnons d'épaule, de face, de dos, apeurés, endormis
        String[] A = fr.wecraft.rebirth.monde.Mondes.ESPECES.values().stream().filter(e -> !e.ami.isEmpty()).map(e -> e.id).toArray(String[]::new);
        for (int i = 0; i < A.length; i++) { int k = i; LATE.add(new Shot("E_" + A[i], (mc, s) -> { suitLook(mc, s, k % 3 == 0 ? "et" : k % 3 == 1 ? "" : "eva", k % 2 == 0 ? "medecin_bord" : "scientifique", "star", 2, k == 2 || k == 7); mc.options.fov().set(34); fr.wecraft.rebirth.client.monde.EpauleLayer.montrer(mc.player.getId(), A[k], k == 4 ? 1 : k == 5 ? 3 : k == 6 ? 2 : 0); }, k == 0 ? 30 : 18)); }
        LATE.add(new Shot("E_fouine_dort", (mc, s) -> { suitLook(mc, s, "", "scientifique", "star", 2, true); mc.options.fov().set(34); fr.wecraft.rebirth.client.monde.EpauleLayer.montrer(mc.player.getId(), "fouine_des_dunes", 3); }, 60));
        // l'ordinateur de bord projette ce qu'il veut, même un géant
        String[] AH = {"luminelle", "mastodonte", "raie_des_nuees", "poulpe_de_poche"}; for (int i = 0; i < AH.length; i++) { int k = i; if (!fr.wecraft.rebirth.monde.Mondes.ESPECES.containsKey(AH[k])) continue; LATE.add(new Shot("E_holo_" + AH[k], (mc, s) -> { suitLook(mc, s, "", k % 2 == 0 ? "ia_holo" : "ia_bord", "star", 2, k == 3); mc.options.fov().set(34); fr.wecraft.rebirth.client.monde.EpauleLayer.montrer(mc.player.getId(), AH[k], k == 2 ? 2 : 0, true); }, 20)); }
        // la rangée de l'inventaire, la fiche d'un petit, la projection
        LATE.add(new Shot("E_inventaire", (mc, s) -> { suitLook(mc, s, "", "scientifique", "star", 2, false); mc.options.hideGui = false; mc.options.fov().set(70); s.execute(() -> fr.wecraft.rebirth.monde.Compagnon.essai(s.getPlayerList().getPlayers().get(0))); mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); }, 26));
        LATE.add(new Shot("E_fiche", (mc, s) -> mc.setScreen(new fr.wecraft.rebirth.client.monde.CompagnonScreen(-1)), 14));
        LATE.add(new Shot("E_inventaire_ia", (mc, s) -> { s.execute(() -> s.getPlayerList().getPlayers().get(0).setGameMode(GameType.SURVIVAL)); mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); }, 12));
        LATE.add(new Shot("E_inventaire_ia2", (mc, s) -> { var t = new net.minecraft.nbt.CompoundTag(); t.putBoolean("ia", true); t.putString("holo", "fouine_des_dunes"); fr.wecraft.rebirth.client.monde.Compagnie.recevoir(t); }, 5));
        LATE.add(new Shot("E_planete_inconnue", (mc, s) -> s.execute(() -> { fr.wecraft.rebirth.nav.Navigation.oublier(""); fr.wecraft.rebirth.nav.PlanetSheets.open(s.getPlayerList().getPlayers().get(0), "mars"); }), 10));
        LATE.add(new Shot("E_planete_analysee", (mc, s) -> s.execute(() -> { fr.wecraft.rebirth.nav.Navigation.analyser("mars", "Lina Okafor"); fr.wecraft.rebirth.nav.PlanetSheets.open(s.getPlayerList().getPlayers().get(0), "mars"); }), 10));
        LATE.add(new Shot("E_charge", (mc, s) -> { mc.setScreen(null); s.execute(() -> { String e = fr.wecraft.rebirth.nav.Depart.monter(1, "essai"); if (e != null) RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL charge {}", e); }); }, 60));
        LATE.add(new Shot("E_charge_calme", (mc, s) -> s.execute(() -> fr.wecraft.rebirth.nav.Depart.calmer("essai")), 10));
        LATE.add(new Shot("G_mondes", (mc, s) -> { fr.wecraft.rebirth.client.monde.EpauleLayer.vider(); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.hideGui = true; mc.options.fov().set(60); s.execute(() -> gallery(s, 5, java.util.List.of("coeur_colonie", "analyseur_terrain", "couronne_atlas"), 6, 8.6, 1.7, 6)); }, 60));
        LATE.add(new Shot("G_salles", (mc, s) -> s.execute(() -> gallery(s, 6, java.util.List.of("interrupteur_lame", "bobine_tesla", "armoire_electrique", "baie_memoire", "passerelle", "passerelle_escalier", "chemin_de_cables", "cables_pendants"), 2, 8.4, 1.7, 6)), 50));
        LATE.add(new Shot("G_objets", (mc, s) -> { mc.options.hideGui = false; var box = new net.minecraft.world.SimpleContainer(54); int i = 0;
            for (var it : fr.wecraft.rebirth.registry.ModItems.objetsDesMondes()) box.setItem(i++, new net.minecraft.world.item.ItemStack(it.get())); i = 9; for (var it : fr.wecraft.rebirth.registry.ModItems.modules()) box.setItem(i++, new net.minecraft.world.item.ItemStack(it.get())); i = 18; for (var it : fr.wecraft.rebirth.registry.ModItems.SALLES) box.setItem(i++, new net.minecraft.world.item.ItemStack(it.get()));
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(net.minecraft.world.inventory.ChestMenu.sixRows(0, mc.player.getInventory(), box), mc.player.getInventory(), net.minecraft.network.chat.Component.literal("Salles et mondes"))); }, 10));
    }
    private static void lame(MinecraftServer s, boolean fin) {
        var l = s.overworld(); var p = s.getPlayerList().getPlayers().get(0); BlockPos at = salleO(1).offset(-4, 0, -3);
        if (l.getBlockEntity(at) instanceof fr.wecraft.rebirth.giant.Accessoires.Interrupteur i) { if (fin && i.machine() != null) i.basculer(l, i.machine(), false, "l'essai"); else i.use(p); }
    }

    /** Un point de vue de promeneur près de ce lieu : plutôt haut, dégagé devant, avec un lointain. Renvoie x, y, z et cap. */
    private static double[] belvedere(net.minecraft.server.level.ServerLevel l, String id, Vec3 o) {
        var p = fr.wecraft.rebirth.monde.terrain.Planete.de(id); boolean haut = id.equals("venus"); java.util.List<double[]> r = new java.util.ArrayList<>();
        for (int i = 0; i < 160; i++) {
            double a = i * 2.4, q = 9 * Math.sqrt(i); int x = (int) Math.floor(o.x + Math.cos(a) * q), z = (int) Math.floor(o.z + Math.sin(a) * q), y = p.sol(x, z, haut); if (y < 10 || y <= p.g.mer + 1 || haut && y < 150) continue;
            for (int k = 0; k < 12; k++) {
                double t = Math.toRadians(k * 30 + 90), s = 0;
                for (int d = 5; d <= 95; d += 6) { int h = p.sol((int) Math.floor(x + Math.cos(t) * d), (int) Math.floor(z + Math.sin(t) * d), haut); double e = (Math.max(h, y - 40) - y - 2.6) / d; s += d < 30 ? e > 0.05 ? -2.2 : e > -0.45 ? 0.35 : 0.1 : e > 0.55 ? -0.6 : e > 0.06 ? 0.75 : 0.25; }
                r.add(new double[]{x + 0.5, y + 2.4, z + 0.5, k * 30, s - i * 0.004});
            }
        }
        r.sort(java.util.Comparator.comparingDouble(q -> -q[4]));
        // la note vient du terrain nu ; les arbres et les cristaux, eux, se voient dans les vrais blocs : on veut le ciel au-dessus et vingt blocs libres devant
        for (int i = 0; i < Math.min(60, r.size()); i++) {
            double[] q = r.get(i); net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(q[0], q[1] + 1.6, q[2]); l.getChunk(b); if (!l.getBlockState(b).isAir() || !java.util.Set.of("trappist_1f", "kepler_1649_c").contains(id) && l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()) > b.getY()) continue;
            boolean libre = true; for (int k = -1; k <= 1 && libre; k++) { double t = Math.toRadians(q[3] + 90 + k * 24); Vec3 e = new Vec3(q[0], q[1] + 1.6, q[2]), f = e.add(Math.cos(t) * (k == 0 ? 22 : 11), -0.6, Math.sin(t) * (k == 0 ? 22 : 11)); for (int c = 0; c <= 22; c += 8) l.getChunk(net.minecraft.core.BlockPos.containing(e.lerp(f, c / 22.0))); libre = l.clip(new net.minecraft.world.level.ClipContext(e, f, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == net.minecraft.world.phys.HitResult.Type.MISS; }
            if (libre) return q;
        }
        return r.isEmpty() ? new double[]{o.x, o.y + 1.5, o.z, 30, 0} : r.get(0);
    }

    /** Un monde : on s'y pose, face à ses habitants. */
    /** Alpha du Centaure en promeneur, aux points de vue choisis dans l'aperçu ; cap NaN : vers la géante. */
    private static void alpha(Minecraft mc, MinecraftServer s, double x, double y, double z, float cap, float pente, long heure) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); fr.wecraft.rebirth.client.monde.MondeClient.muet = true;
        float[] g = fr.wecraft.rebirth.client.monde.Geante.regard(); float c = Float.isNaN(cap) ? g[0] : cap, i = Float.isNaN(pente) ? g[1] + 12 : pente;
        s.execute(() -> { s.overworld().setDayTime(heure); var l = s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, RebirthMod.id("alpha_centauri"))); var p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.getInventory().armor.clear(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); p.teleportTo(l, x, y - 1.6, z, c, i); p.getAbilities().flying = true; p.onUpdateAbilities(); });
    }

    private static void monde(Minecraft mc, MinecraftServer s, String id) {
        mc.options.renderDistance().set(10); mc.setScreen(null); mc.options.hideGui = !java.util.Set.of("mars", "gliese_581c", "luyten_b").contains(id); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        fr.wecraft.rebirth.client.monde.MondeClient.muet = !java.util.Set.of("mars", "gliese_581c").contains(id);
        s.execute(() -> {
            var l = s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, RebirthMod.id(id))); if (l == null) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL monde absent {}", id); return; }
            if (id.equals("mars")) fr.wecraft.rebirth.nav.Navigation.analyser(id, "Lina Okafor");
            long t0 = System.currentTimeMillis(); var p = s.getPlayerList().getPlayers().get(0); p.closeContainer(); p.getInventory().armor.clear(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); p.setGameMode(GameType.CREATIVE);
            Vec3 arr = fr.wecraft.rebirth.monde.Lois.arrivee(l, new Vec3(200, 100, 200)); double[] vu = belvedere(l, id, arr); long t1 = t0; float[] reg = fr.wecraft.rebirth.monde.Lois.regard(l, arr); long t2 = System.currentTimeMillis() - t1;   // ce que voit celui qui se pose : le point d'arrivée, face à la plus grande chose
            Vec3 at = reg == null ? new Vec3(vu[0], vu[1], vu[2]) : arr.add(0, 0.3, 0); float cap = reg == null ? (float) vu[3] : reg[0]; RebirthMod.LOGGER.info("REBIRTH_STATE géant de {} : {} en {} ms", id, reg == null ? "aucun" : Math.round(reg[1]), t2); p.teleportTo(l, at.x, at.y + (reg == null ? 1.2 : 0), at.z, cap, reg == null ? 6f : reg[1]); p.getAbilities().flying = true; p.onUpdateAbilities();
            int n = 0; for (var e : fr.wecraft.rebirth.monde.Mondes.ESPECES.values()) if (e.monde.equals(id)) { var b = fr.wecraft.rebirth.registry.ModEntities.BETE.get().create(l); double a = Math.toRadians(cap + 90 + (n % 2 == 0 ? -13 : 15)), d = 7 + e.taille * 3.4 + n * 2; double x = at.x + Math.cos(a) * d, z = at.z + Math.sin(a) * d; int y = fr.wecraft.rebirth.monde.terrain.Planete.de(l).sol((int) Math.floor(x), (int) Math.floor(z), id.equals("venus")); b.moveTo(x, e.vole() ? Math.max(y, at.y) + 2.6 : y, z, 240 - n * 60, 0); b.espece(e.id); b.setNoAi(true); l.addFreshEntity(b); n++; }
            RebirthMod.LOGGER.info("REBIRTH_STATE monde {} en {} ms à {}", id, System.currentTimeMillis() - t0, at);
        });
    }

    /** Pose l'analyseur devant le joueur, sur un sol aplani, puis avance son relevé. */
    private static void analyseur(MinecraftServer s, int a, String air) {
        ServerPlayer p = s.getPlayerList().getPlayers().get(0); var l = p.serverLevel(); var b = fr.wecraft.rebirth.registry.ModBlocks.ANALYSEUR_TERRAIN.get(); net.minecraft.core.Direction f = net.minecraft.core.Direction.SOUTH; BlockPos o = new BlockPos(p.blockPosition().getX(), l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().getX(), p.blockPosition().getZ()) + 14, p.blockPosition().getZ());
        if (air.isEmpty()) { for (int x = -9; x <= 9; x++) for (int z = -11; z <= 9; z++) for (int y = -3; y <= 7; y++) if (x * x + z * z < 110) l.setBlock(o.offset(x, y, z), y < 0 ? net.minecraft.world.level.block.Blocks.TERRACOTTA.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); var st = b.defaultBlockState().setValue(fr.wecraft.rebirth.giant.GiantCoreBlock.FACING, f); l.setBlock(o, st, 3); b.setPlacedBy(l, o, st, null, net.minecraft.world.item.ItemStack.EMPTY); p.teleportTo(l, o.getX() + 2.0, o.getY() + 0.9, o.getZ() + 3.2, 152f, 14f); ANALYSEUR = o; }
        if (ANALYSEUR != null && l.getBlockEntity(ANALYSEUR) instanceof fr.wecraft.rebirth.monde.Analyseur q) { q.montrer(a, air); l.sendBlockUpdated(ANALYSEUR, q.getBlockState(), q.getBlockState(), 2); } else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL analyseur absent");
    }
    private static BlockPos ANALYSEUR;

    private static void suitLook(Minecraft mc, MinecraftServer server, String suit, String template, String kind, int n, boolean back) {
        mc.setScreen(null); mc.options.hideGui = true; mc.options.fov().set(70);
        fr.wecraft.rebirth.client.uniform.ClientUniforms.onSync(new fr.wecraft.rebirth.identity.Uniforms.Sync(template == null ? "{}" : "{\"" + mc.player.getUUID() + "\":{\"t\":\"" + template + "\",\"k\":\"" + kind + "\",\"n\":" + n + ",\"c\":\"#e8c04a\",\"nm\":\"\"}}"));
        mc.options.setCameraType(back ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0); p.closeContainer();   // un conteneur resté ouvert ne transmet pas l'armure
            String[] ids = !suit.equals("hazmat") ? new String[]{suit + "_helmet", suit + "_suit", suit + "_leggings", suit + "_boots"} : new String[]{"hazmat_hood", "hazmat_suit", "hazmat_leggings", "hazmat_boots"};
            var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
            for (int i = 0; i < 4; i++) p.setItemSlot(slots[i], suit.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RebirthMod.id(ids[i]))));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RebirthMod.id(suit.equals("eva") ? "ar7" : "extinguisher"))));
            p.getAbilities().flying = false; p.onUpdateAbilities(); p.teleportTo(server.overworld(), 1406, 116, 1400 + 6 * 60 + 7, back ? 150f : 20f, 6f);
        });
    }

    /** Salle d'exposition n° k : les blocs demandés alignés contre un mur, façade vers le joueur. */
    private static void gallery(MinecraftServer server, int k, java.util.List<String> ids, int step, double back, double up, float pitch) {
        var l = server.overworld(); int y = 116, z0 = 1400 + k * 60, x0 = 1400, W = ids.size() * step + 4;
        var floor = net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(); var wall = net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(); var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(); var lit = net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState();
        for (int x = x0 - 3; x <= x0 + W; x++) for (int z = z0 - 12; z <= z0 + 16; z++) for (int yy = y - 1; yy <= y + 9; yy++)
            l.setBlock(new net.minecraft.core.BlockPos(x, yy, z), yy == y - 1 ? floor : yy == y + 9 ? ((x + z) % 4 == 0 ? lit : air) : z == (step < 5 ? z0 - 1 : z0 - 12) ? wall : air, 2);
        for (int i = 0; i < ids.size(); i++) {
            boolean on = ids.get(i).endsWith("+"); var b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(RebirthMod.id(ids.get(i).replace("+", ""))); if (b == net.minecraft.world.level.block.Blocks.AIR) { RebirthMod.LOGGER.warn("REBIRTH_STATE galerie sans {}", ids.get(i)); continue; }
            var at = new net.minecraft.core.BlockPos(x0 + i * step + step / 2, step == 1 ? y + 1 : y, z0); var st = b.defaultBlockState();
            for (var p : st.getProperties()) if (p.getName().equals("facing") && p instanceof net.minecraft.world.level.block.state.properties.DirectionProperty d && d.getPossibleValues().contains(net.minecraft.core.Direction.SOUTH)) st = st.setValue(d, net.minecraft.core.Direction.SOUTH);
            if (on) for (var p : st.getProperties()) if (p instanceof net.minecraft.world.level.block.state.properties.BooleanProperty q && java.util.List.of("lit", "powered", "active").contains(p.getName())) st = st.setValue(q, true);
            l.setBlock(at, st, 3); if (b instanceof fr.wecraft.rebirth.giant.GiantCoreBlock) b.setPlacedBy(l, at, st, null, net.minecraft.world.item.ItemStack.EMPTY);
        }
        ServerPlayer p = server.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); p.teleportTo(l, x0 + ids.size() * step / 2.0, y + up, z0 + back, 180f, pitch);
    }

    /** Le joueur vu de face, en tenue d'ordinateur de bord. */
    private static void aiLook(Minecraft mc, String template) {
        mc.setScreen(null);
        fr.wecraft.rebirth.client.uniform.ClientUniforms.onSync(new fr.wecraft.rebirth.identity.Uniforms.Sync("{\"" + mc.player.getUUID() + "\":{\"t\":\"" + template + "\",\"k\":\"star\",\"n\":3,\"c\":\"#40dcff\",\"nm\":\"\",\"ai\":true}}"));
        mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
    }

    private static void late(Minecraft mc, MinecraftServer server) {
        if (LATE.isEmpty()) shots();
        int t = late++;
        for (Shot s : LATE) {
            if (t == 0) { s.setup().accept(mc, server); return; }
            if (t == s.hold() - 1) { if (attendre(mc, s.name())) { late--; return; } capture(mc, s.name()); return; }
            if (t < s.hold()) return;
            t -= s.hold();
        }
        mc.setScreen(null);
        hangWatch(); mc.stop();
    }

    /** Vue d'un monde : on attend que le terrain soit chargé et dessiné, dix-huit secondes au plus. */
    private static long attente, calme;
    private static boolean attendre(Minecraft mc, String nom) {
        if (!nom.startsWith("M_") && !nom.startsWith("A_alpha")) return false; long t = System.currentTimeMillis(); if (attente == 0) attente = t; int r = mc.options.getEffectiveRenderDistance(); boolean pret = mc.level != null && mc.level.dimension().location().getPath().equals(nom.startsWith("A_") ? "alpha_centauri" : nom.substring(2)) && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen) && mc.level.getChunkSource().getLoadedChunksCount() >= 2.7 * r * r && mc.levelRenderer.hasRenderedAllSections();
        if (!pret) calme = 0; else if (calme == 0) calme = t;
        if (t - attente < 18_000 && (!pret || t - calme < (net.neoforged.fml.ModList.get().isLoaded("iris") ? 7_000 : 1_000))) return true; RebirthMod.LOGGER.info("REBIRTH_STATE vue {} : {} tronçons après {} ms{}", nom, mc.level == null ? 0 : mc.level.getChunkSource().getLoadedChunksCount(), t - attente, pret ? "" : ", incomplète"); attente = calme = 0; return false;
    }

    private static String PARCELS() {
        long t = System.currentTimeMillis();
        return "{'id':'C1','item':'minecraft:bread','count':4,'from':'Magasin de bord','eta':" + (t - 5000) + ",'ready':true,'here':true,'pt':'Meridian Locker 2'},"
                + "{'id':'C2','item':'minecraft:iron_pickaxe','count':1,'from':'Annonce de Tom Varga','eta':" + (t - 9000) + ",'ready':true,'here':true,'pt':'Meridian Locker 2'},"
                + "{'id':'C3','item':'minecraft:honey_bottle','count':1,'from':'Magasin de bord','eta':" + (t + 31000) + ",'ready':false,'here':false,'pt':'Meridian Relay 1'}";
    }

    /** Les deux points relais côte à côte, un drone posé et un drone de livraison en train de déposer un colis. */
    private static void buildParcel(MinecraftServer server) {
        net.minecraft.server.level.ServerLevel l = server.overworld();
        var B = net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState();
        for (int x = 1194; x <= 1208; x++) for (int z = 1199; z <= 1212; z++) { l.setBlock(new net.minecraft.core.BlockPos(x, 115, z), B, 2); for (int y = 116; y < 122; y++) l.setBlock(new net.minecraft.core.BlockPos(x, y, z), z == 1199 ? net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); }
        for (int k = 0; k < 2; k++) {
            var b = (k == 0 ? fr.wecraft.rebirth.registry.ModBlocks.MERIDIAN_LOCKER : fr.wecraft.rebirth.registry.ModBlocks.MERIDIAN_RELAY).get();
            var at = new net.minecraft.core.BlockPos(k == 0 ? 1198 : 1203, 116, 1201);
            var st = b.defaultBlockState().setValue(fr.wecraft.rebirth.giant.GiantCoreBlock.FACING, net.minecraft.core.Direction.SOUTH);
            l.setBlock(at, st, 3); b.setPlacedBy(l, at, st, null, net.minecraft.world.item.ItemStack.EMPTY);
        }
        var d = new fr.wecraft.rebirth.drone.DroneEntity(fr.wecraft.rebirth.registry.ModEntities.DRONE.get(), l);
        d.setPos(1200.5, 116, 1205); d.setYRot(30); d.battery(0.82f); d.code("K7Q2M"); l.addFreshEntity(d);
        var bread = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD);
        fr.wecraft.rebirth.drone.DroneEntity.courier(l, java.util.List.of(new net.minecraft.world.phys.Vec3(1204.5, 120, 1206), new net.minecraft.world.phys.Vec3(1203.5, 119.9, 1201.5), new net.minecraft.world.phys.Vec3(1203.5, 119.12, 1201.5)), bread, false, null, null);
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities();
        p.teleportTo(l, 1200.5, 116.6, 1209.5, 180f, 4f);
    }

    private static com.google.gson.JsonObject json(String s) { return com.google.gson.JsonParser.parseString(s.replace('\'', '"')).getAsJsonObject(); }

    private static void mod(Minecraft mc, String view) {
        long t = System.currentTimeMillis();
        String d = "{'view':'" + view + "','open':2,'perms':['messages','tickets','joueurs','reset','filtre','zones','outils','staff'],"
                + "'flags':[{'id':3,'t':" + (t - 120000) + ",'cat':'hrp','w':'staff','src':'message privé','n':'Tom Varga','mc':'Varga_T','x':'Tu crois que le staff regarde nos messages ?','k':'a|b','i':'m12','done':''},"
                + "{'id':2,'t':" + (t - 900000) + ",'cat':'insulte','w':'connard','src':'groupe Soute de nuit','n':'Noé Brun','mc':'noebrun','x':'Il m’a encore pris ma place au mess, quel connard.','k':'#G4','i':'m9','done':''},"
                + "{'id':1,'t':" + (t - 7200000) + ",'cat':'alerte','w':'triche','src':'chat','n':'Lina Okafor','mc':'LinaOk','x':'Pas de triche au jeu de cartes ce soir !','k':'','i':'','done':'Elit722'}],"
                + "'convs':[{'k':'a|b','n':'Lina Okafor et Tom Varga','c':42,'t':" + t + ",'g':false,'x':'Tu crois que le staff regarde nos messages ?'},{'k':'#G4','n':'Soute de nuit','c':128,'t':" + (t - 900000) + ",'g':true,'x':'Je prends le premier quart.'},{'k':'a|c','n':'Lina Okafor et Noé Brun','c':7,'t':" + (t - 9000000) + ",'g':false,'x':'Photo'}],"
                + "'k':'#G4','kn':'Soute de nuit','total':128,'conv':[{'i':'m1','f':'','n':'','x':'Victor Mare a créé le groupe.','t':" + (t - 9000000) + "},{'i':'m2','f':'a','n':'Lina Okafor','x':'Je prends le premier quart, Tom fait l’inventaire du pont 4 et on se retrouve au quai avec les deux palettes qui manquent.','t':" + (t - 1900000) + "},{'i':'m9','f':'c','n':'Noé Brun','x':'Il m’a encore pris ma place au mess, quel connard.','t':" + (t - 900000) + "}],"
                + "'words':{'insulte':['connard','salope','pute','encule','fdp','batard'],'hrp':['hrp','staff','admin','discord'],'alerte':['triche','cheat']},"
                + "'grades':[{'id':'resp','n':'Responsable','c':14702158,'p':['messages','tickets','joueurs','reset','filtre','zones','outils','staff']},{'id':'admin','n':'Administrateur','c':15905597,'p':['messages','tickets','joueurs','reset','filtre','zones','outils']},{'id':'modo','n':'Modérateur','c':4099824,'p':['messages','tickets','joueurs']},{'id':'aide','n':'Assistant','c':4177783,'p':['tickets']}],"
                + "'members':{'u1':{'n':'Elit722','g':'resp'},'u2':{'n':'Varga_T','g':'modo'}},'online':[{'u':'u1','n':'Elit722','op':true},{'u':'u9','n':'noebrun','op':false}]}";
        mc.setScreen(fr.wecraft.rebirth.client.chip.ModerationScreen.forTest(json(d), view, view.equals("convs") ? "#G4" : ""));
    }

    /** Photo de synthèse pour les captures du fil. */
    private static void fakePhoto(String id) {
        try {
            var b = new java.awt.image.BufferedImage(384, 480, java.awt.image.BufferedImage.TYPE_INT_RGB);
            var g = b.createGraphics();
            g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x1B2A4A), 0, 480, new java.awt.Color(0xC9764E))); g.fillRect(0, 0, 384, 480);
            g.setColor(new java.awt.Color(0xF2D9A0)); g.fillOval(190, 90, 130, 130);
            g.setColor(new java.awt.Color(0x141A26)); g.fillPolygon(new int[]{0, 120, 210, 384, 384, 0}, new int[]{360, 260, 330, 230, 480, 480}, 6);
            g.dispose();
            var o = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(b, "jpg", o);
            fr.wecraft.rebirth.client.chip.ChipPhotos.onRemote(id, o.toByteArray());
        } catch (Exception ignored) {}
    }

    private static com.google.gson.JsonObject MENU_DEMO() {
        return com.google.gson.JsonParser.parseString("{\"rp\":\"Ada Okafor\",\"role\":\"Ingénieure de bord\",\"rank\":\"Lieutenant\",\"group\":\"Ingénierie\",\"level\":3,"
                + "\"hp\":14,\"maxHp\":20,\"worn\":{\"name\":\"Ada Okafor\",\"serial\":230588,\"own\":true,\"valid\":true},"
                + "\"chips\":[{\"name\":\"Ada Okafor\",\"serial\":230588,\"own\":true}],\"near\":[],\"offers\":0}").getAsJsonObject();
    }

    /** Sas préfabriqué « drone » à section voûtée, porte latérale ouverte et rampe abaissée, vu de trois quarts. */
    private static void buildPrefabAirlock(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel lvl = server.overworld();
        int y = 116, z = 680;
        for (int x = 880; x <= 920; x++) for (int zz = z - 4; zz <= z + 20; zz++) {
            lvl.setBlock(new net.minecraft.core.BlockPos(x, y - 2, zz), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 3);
            for (int yy = y - 1; yy <= y + 9; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, zz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        var geo = new fr.wecraft.rebirth.airlock.AirlockGeo(new net.minecraft.core.BlockPos(896, y - 1, z), net.minecraft.core.Direction.EAST,
                net.minecraft.core.Direction.UP, net.minecraft.core.Direction.SOUTH, 5, 4, 5, fr.wecraft.rebirth.airlock.AirlockShape.VAULT);
        String err = fr.wecraft.rebirth.airlock.AirlockKitItem.build(lvl, geo, true);
        if (err != null) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL prefab_client {}", err); return; }
        if (lvl.getBlockEntity(geo.cell(0, 0, 0)) instanceof fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity core) {
            core.installGate(lvl, geo.cell(3, 2, geo.D() - 1), net.minecraft.core.Direction.SOUTH, fr.wecraft.rebirth.airlock.GateType.RAMP, null);
            core.installGate(lvl, geo.cell(geo.W() - 1, 2, 3), net.minecraft.core.Direction.EAST, fr.wecraft.rebirth.airlock.GateType.LATERAL, null);
            core.installGate(lvl, geo.cell(3, geo.H() - 1, 3), net.minecraft.core.Direction.UP, fr.wecraft.rebirth.airlock.GateType.LIFT_UP, null);
            for (var g : core.gates()) if (lvl.getBlockEntity(g.door()) instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity d && !g.type().lift()) d.setOpen(true);
            RebirthMod.LOGGER.info("REBIRTH_STATE prefab gates={}", core.gates().size());
        }
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.teleportTo(lvl, 910.5, y + 3, z + 15.5, 135.0F, 18.0F);
    }

    /** Pièce d'essai du pack de shaders : sol poli, murs colorés, bassin, métal, verre et lampes. */
    private static void buildLightScene(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel lvl = server.overworld();
        int x0 = 940, y = 116, z0 = 650;
        for (int x = x0; x <= x0 + 10; x++) for (int z = z0; z <= z0 + 12; z++) for (int yy = y - 1; yy <= y + 6; yy++) {
            net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(x, yy, z);
            net.minecraft.world.level.block.state.BlockState st = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            if (yy == y - 1) st = net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState();
            else if (yy == y + 6) st = (x + z) % 3 == 0 ? net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState() : net.minecraft.world.level.block.Blocks.WHITE_CONCRETE.defaultBlockState();
            else if (x == x0) st = net.minecraft.world.level.block.Blocks.RED_CONCRETE.defaultBlockState();
            else if (x == x0 + 10) st = net.minecraft.world.level.block.Blocks.CYAN_CONCRETE.defaultBlockState();
            else if (z == z0) st = (yy == y + 2 && x % 2 == 0) ? net.minecraft.world.level.block.Blocks.GLOWSTONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState();
            lvl.setBlock(p, st, 2);
        }
        for (int x = x0 + 3; x <= x0 + 7; x++) for (int z = z0 + 3; z <= z0 + 6; z++)
            lvl.setBlock(new net.minecraft.core.BlockPos(x, y - 1, z), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2);
        for (int yy = y; yy <= y + 3; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x0 + 8, yy, z0 + 4), net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), 2);
        lvl.setBlock(new net.minecraft.core.BlockPos(x0 + 2, y, z0 + 3), net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        pl.getAbilities().flying = true;
        pl.onUpdateAbilities();
        pl.teleportTo(lvl, x0 + 5.5, y + 2.2, z0 + 11.5, 180.0F, 22.0F);
    }

    /** Mur avec une porte 4×3 qui s'ouvre et une trappe 1×1. */
    private static void buildDoors(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel lvl = server.overworld();
        int z = 614, y = 116;
        for (int x = 893; x <= 907; x++)
            for (int yy = y - 1; yy <= y + 5; yy++) {
                net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(x, yy, z);
                lvl.setBlock(p, ((x + yy) % 4 == 0 ? net.minecraft.world.level.block.Blocks.SEA_LANTERN : net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ).defaultBlockState(), 3);
            }
        for (int x = 893; x <= 907; x++) for (int zz = z; zz <= z + 8; zz++)
            lvl.setBlock(new net.minecraft.core.BlockPos(x, y - 1, zz), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 3);
        for (int x = 898; x <= 901; x++) for (int yy = y; yy <= y + 2; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        fr.wecraft.rebirth.door.PressureDoorBlockEntity d = fr.wecraft.rebirth.door.Doors.placeForTest(lvl, new net.minecraft.core.BlockPos(898, y, z), 4, 3,
                net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.UP);
        d.setOpen(true);
        // plaque de porte à droite, sur un mur qui avance d'un bloc devant le cadre
        var plate = fr.wecraft.rebirth.sign.SignData.of(fr.wecraft.rebirth.sign.SignData.Kind.NOM);
        plate.title = "Ada Okafor"; plate.sub = "Officier de pont"; plate.side = 1;
        d.setPlate(plate, null);
        for (int yy = y; yy <= y + 2; yy++) for (int x = 896; x <= 897; x++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z + 1), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 3);
        lvl.setBlock(new net.minecraft.core.BlockPos(904, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        fr.wecraft.rebirth.door.Doors.placeForTest(lvl, new net.minecraft.core.BlockPos(904, y, z), 1, 1,
                net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.UP);
        // Modèles 3D repris de NTM Doors : confinement 3×3 (fermé) et porte de bureau 1×2 (ouverte)
        for (int x = 893; x <= 895; x++) for (int yy = y; yy <= y + 2; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        fr.wecraft.rebirth.door.Doors.placeForTest(lvl, new net.minecraft.core.BlockPos(893, y, z), 3, 3,
                net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.UP).applyStyle("ntm:qe_containment");
        for (int yy = y; yy <= y + 1; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(906, yy, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        var office = fr.wecraft.rebirth.door.Doors.placeForTest(lvl, new net.minecraft.core.BlockPos(906, y, z), 1, 2,
                net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.UP);
        office.applyStyle("ntm:office_door_2");
        office.setOpen(true);
        // Fenêtres (dans le champ de la vue des portes) : hexagonale 3×3 au-dessus de la grande porte, à croisillons 2×2 rideau baissé
        for (int x = 898; x <= 900; x++) for (int yy = y + 3; yy <= y + 5; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        for (int x = 902; x <= 903; x++) for (int yy = y; yy <= y + 1; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        var hexw = fr.wecraft.rebirth.window.WindowItem.place(lvl, new net.minecraft.core.BlockPos(898, y + 3, z), fr.wecraft.rebirth.window.WindowKind.HEX_3,
                net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.UP);
        if (hexw != null) hexw.setTint(0x3AB3DA);
        var win = fr.wecraft.rebirth.window.WindowItem.place(lvl, new net.minecraft.core.BlockPos(902, y, z), fr.wecraft.rebirth.window.WindowKind.CABINE,
                net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.UP);
        if (win != null) win.setOpen(false);
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.teleportTo(lvl, 900.0, y, z + 7.5, 180.0F, 5.0F);
    }

    /** Fenêtres à rideaux extérieurs (un tablier fermé 3×2, un ouvert 2×2), un interrupteur, une table d'autopsie occupée. */
    private static void buildFittings(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel lvl = server.overworld();
        int z = 640, y = 116;
        for (int x = 893; x <= 907; x++) {
            for (int yy = y - 1; yy <= y + 5; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 3);
            for (int zz = z; zz <= z + 8; zz++) lvl.setBlock(new net.minecraft.core.BlockPos(x, y - 1, zz), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 3);
            for (int zz = z + 1; zz <= z + 8; zz++) for (int yy = y; yy <= y + 5; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, zz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        java.util.List<net.minecraft.core.BlockPos> sh = new java.util.ArrayList<>();
        for (int x = 895; x <= 897; x++) for (int yy = y + 1; yy <= y + 2; yy++) sh.add(new net.minecraft.core.BlockPos(x, yy, z));
        for (int x = 902; x <= 903; x++) for (int yy = y + 1; yy <= y + 2; yy++) sh.add(new net.minecraft.core.BlockPos(x, yy, z));
        for (var w : sh) {
            lvl.setBlock(w, net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), 3);
            lvl.setBlock(w.south(), fr.wecraft.rebirth.registry.ModBlocks.EXTERIOR_SHUTTER.get().defaultBlockState()
                    .setValue(fr.wecraft.rebirth.local.ExteriorShutterBlock.FACING, net.minecraft.core.Direction.SOUTH)
                    .setValue(fr.wecraft.rebirth.local.ExteriorShutterBlock.OPEN, w.getX() > 900), 3);
        }
        for (var w : sh) { var p = w.south(); lvl.setBlock(p, fr.wecraft.rebirth.local.ExteriorShutterBlock.connect(lvl, p, lvl.getBlockState(p)), 3); }
        // Verrière au sol : rideau posé à plat (vers le haut), caisson côté nord
        java.util.List<net.minecraft.core.BlockPos> flat = new java.util.ArrayList<>();
        for (int x = 898; x <= 901; x++) for (int zz = z + 5; zz <= z + 6; zz++) flat.add(new net.minecraft.core.BlockPos(x, y, zz));
        for (var p : flat) {
            lvl.setBlock(p.below(), net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), 3);
            lvl.setBlock(p, fr.wecraft.rebirth.registry.ModBlocks.EXTERIOR_SHUTTER.get().defaultBlockState()
                    .setValue(fr.wecraft.rebirth.local.ExteriorShutterBlock.FACING, net.minecraft.core.Direction.UP)
                    .setValue(fr.wecraft.rebirth.local.ExteriorShutterBlock.ROLL, net.minecraft.core.Direction.NORTH)
                    .setValue(fr.wecraft.rebirth.local.ExteriorShutterBlock.COVER, p.getX() >= 900 ? 2 : 4), 3);
        }
        for (var p : flat) lvl.setBlock(p, fr.wecraft.rebirth.local.ExteriorShutterBlock.connect(lvl, p, lvl.getBlockState(p)), 3);
        lvl.setBlock(new net.minecraft.core.BlockPos(900, y + 1, z + 1), fr.wecraft.rebirth.registry.ModBlocks.LIGHT_SWITCH.get().defaultBlockState()
                .setValue(fr.wecraft.rebirth.local.LightSwitchBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        var t = fr.wecraft.rebirth.registry.ModBlocks.AUTOPSY_TABLE.get().defaultBlockState()
                .setValue(fr.wecraft.rebirth.coroner.AutopsyTableBlock.FACING, net.minecraft.core.Direction.EAST)
                .setValue(fr.wecraft.rebirth.coroner.AutopsyTableBlock.OCCUPIED, true);
        lvl.setBlock(new net.minecraft.core.BlockPos(898, y, z + 3), t.setValue(fr.wecraft.rebirth.coroner.AutopsyTableBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 3);
        lvl.setBlock(new net.minecraft.core.BlockPos(899, y, z + 3), t.setValue(fr.wecraft.rebirth.coroner.AutopsyTableBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 3);
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.teleportTo(lvl, 900.0, y + 0.5, z + 8.5, 180.0F, 12.0F);
    }

    /** Mur d'écrans (4×2 avec texte de relais, écran plat, écran transparent sur fond de pierre) face au joueur. */
    private static void buildScreens(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel lvl = server.overworld();
        int z = 595, y = 118, dx = 900 - 3000;
        for (int x = 2993 + dx; x <= 3005 + dx; x++)
            for (int yy = y - 2; yy <= y + 3; yy++) lvl.setBlock(new net.minecraft.core.BlockPos(x, yy, z - 1), ((x + yy) % 3 == 0 ? net.minecraft.world.level.block.Blocks.SEA_LANTERN : net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ).defaultBlockState(), 3);
        java.util.function.BiConsumer<net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block> put = (p, b) ->
                lvl.setBlock(p, b.defaultBlockState().setValue(fr.wecraft.rebirth.screen.ScreenBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        for (int x = 2998 + dx; x <= 3001 + dx; x++)
            for (int yy = y; yy <= y + 1; yy++) put.accept(new net.minecraft.core.BlockPos(x, yy, z), fr.wecraft.rebirth.registry.ModBlocks.SCREEN.get());
        put.accept(new net.minecraft.core.BlockPos(3003 + dx, y + 1, z), fr.wecraft.rebirth.registry.ModBlocks.FLATSCREEN.get());
        put.accept(new net.minecraft.core.BlockPos(2995 + dx, y + 1, z), fr.wecraft.rebirth.registry.ModBlocks.TRANSPARENT_SCREEN.get());
        put.accept(new net.minecraft.core.BlockPos(2996 + dx, y + 1, z), fr.wecraft.rebirth.registry.ModBlocks.TRANSPARENT_SCREEN.get());
        fr.wecraft.rebirth.screen.ScreenFormation.recompute(lvl, new net.minecraft.core.BlockPos(2998 + dx, y, z));
        fr.wecraft.rebirth.screen.ScreenFormation.recompute(lvl, new net.minecraft.core.BlockPos(3003 + dx, y + 1, z));
        fr.wecraft.rebirth.screen.ScreenFormation.recompute(lvl, new net.minecraft.core.BlockPos(2995 + dx, y + 1, z));
        net.minecraft.core.BlockPos relay = new net.minecraft.core.BlockPos(3000 + dx, y - 1, z + 1);
        lvl.setBlock(relay, fr.wecraft.rebirth.registry.ModBlocks.SCREEN_RELAY.get().defaultBlockState(), 3);
        if (lvl.getBlockEntity(relay) instanceof fr.wecraft.rebirth.screen.ScreenRelayBlockEntity r) {
            r.toggleScreen(new net.minecraft.core.BlockPos(2999 + dx, y, z));
            r.setMode("text", "", "SAUT HYPERSPATIAL DANS 30 s\nAccrochez-vous", "");
        }
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.teleportTo(lvl, 900.0, y - 0.5, z + 6.5, 180.0F, 0.0F);
    }

    /**
     * Pièce intérieure x,z ∈ [-4,4], y ∈ [96,105]. Sol (y=95) planches, plafond laine blanche, mur nord pierre,
     * sud verre, est laine rouge, ouest laine bleue : chaque direction est reconnaissable sur les captures.
     */
    private static void buildRoom(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (int x = OX - 5; x <= OX + 5; x++) {
            for (int y = 95; y <= 106; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockState state;
                    if (y == 95) state = Blocks.OAK_PLANKS.defaultBlockState();
                    else if (y == 106) state = Blocks.WHITE_WOOL.defaultBlockState();
                    else if (z == -5) state = Blocks.STONE.defaultBlockState();
                    else if (z == 5) state = Blocks.GLASS.defaultBlockState();
                    else if (x == OX + 5) state = Blocks.RED_WOOL.defaultBlockState();
                    else if (x == OX - 5) state = Blocks.BLUE_WOOL.defaultBlockState();
                    else state = Blocks.AIR.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_ALL);
                }
            }
        }
        level.setBlock(new BlockPos(OX, 101, -5), Blocks.GLOWSTONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(level, OX + 0.5, 96.0, 0.5, 180.0F, 0.0F);
    }

    private static boolean retryAirlock;
    private static boolean gearSeen; private static int gearTries;

    private static boolean retryDoors;

    private static void capture(Minecraft mc, String name) { capture(mc, name, false); }

    /** soft : une vue sombre n'est qu'un avertissement (on recapture plus tard, le rendu des tronçons peut traîner). Renvoie false si trop sombre. */
    private static boolean capture(Minecraft mc, String name, boolean soft) {
        boolean lit = true;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vector3f look = camera.getLookVector(), up = camera.getUpVector();
        RebirthMod.LOGGER.info("REBIRTH_STATE {} gravity={} pos={} onGround={} yRot={} xRot={} look=({},{},{}) up=({},{},{})",
                name, GravityChangerAPI.getGravityDirection(mc.player), mc.player.position(), mc.player.onGround(),
                mc.player.getYRot(), mc.player.getXRot(), r(look.x), r(look.y), r(look.z), r(up.x), r(up.y), r(up.z));
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            // Luminosité moyenne (zone centrale, hors HUD) : une vue « dans le mur » est quasi noire
            long sum = 0;
            int count = 0;
            for (int y = image.getHeight() / 4; y < image.getHeight() * 3 / 4; y += 4) {
                for (int x = image.getWidth() / 4; x < image.getWidth() * 3 / 4; x += 4) {
                    int c = image.getPixelRGBA(x, y);
                    sum += (c & 0xFF) + ((c >> 8) & 0xFF) + ((c >> 16) & 0xFF);
                    count += 3;
                }
            }
            double luminance = count == 0 ? 0 : sum / (double) count;
            boolean mustBeLit = !name.startsWith("2_") && !name.startsWith("94_moi") && !name.startsWith("75_") && !name.startsWith("77_") && !name.startsWith("78_") && !name.startsWith("S_") && !name.contains("wiki") && !name.contains("planet") && !name.contains("menu")
                    && !name.contains("hyperspace") && !name.contains("inventory") && !name.contains("asteroids") && !name.contains("late") && !name.contains("shield") && !name.contains("entry") && !name.contains("hack") && !name.contains("visuals_off") && !name.contains("work") && !name.contains("hollows");
            if (mustBeLit && luminance < (name.startsWith("M_") && fr.wecraft.rebirth.monde.Mondes.MONDES.containsKey(name.substring(2)) && fr.wecraft.rebirth.monde.Mondes.MONDES.get(name.substring(2)).nuit ? 5 : name.startsWith("M_") || name.startsWith("A_alpha") ? 9 : 25)) {   // des mondes de charbon et de nuit : sombres, mais pas noirs
                lit = false;
                if (soft) RebirthMod.LOGGER.warn("REBIRTH_VIEW {} encore sombre (luminosité {}), nouvel essai plus tard", name, Math.round(luminance));
                else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL view {} trop sombre (luminosité {})", name, Math.round(luminance));
            } else {
                RebirthMod.LOGGER.info("REBIRTH_VIEW {} luminosité={}", name, Math.round(luminance));
            }
            String data = Base64.getEncoder().encodeToString(image.asByteArray());
            int chunk = 6000, n = (data.length() + chunk - 1) / chunk;
            for (int i = 0; i < n; i++) {
                RebirthMod.LOGGER.info("REBIRTH_SHOT {} {} {} {}", name, i, n, data.substring(i * chunk, Math.min(data.length(), (i + 1) * chunk)));
            }
        } catch (Exception e) {
            RebirthMod.LOGGER.error("Capture impossible", e);
        }
        return lit;
    }

    private static String r(float v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    private ClientWorldTest() {}

    /** Arrêt bloqué (vu par intermittence sur « Saving worlds ») : au bout de 60 s, on journalise toutes les piles. */
    private static void hangWatch() {
        Thread t = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException e) { return; }
            StringBuilder sb = new StringBuilder("REBIRTH_HANG arrêt bloqué depuis 60 s, piles :\n");
            for (var e : Thread.getAllStackTraces().entrySet()) {
                Thread th = e.getKey();
                sb.append("--- ").append(th.getName()).append(" (").append(th.getState()).append(")\n");
                for (StackTraceElement el : e.getValue()) sb.append("    at ").append(el).append('\n');
            }
            fr.wecraft.rebirth.RebirthMod.LOGGER.error(sb.toString());
            // Le test est fini (tout est journalisé) : on n'attend pas la fin de la sauvegarde du monde de test.
            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(0);
        }, "rebirth-hang-watch");
        t.setDaemon(true);
        t.start();
    }

    /** Écran de puce avec des données de démonstration. */
    private static void chipShot(Minecraft mc, String app) {
        long t = System.currentTimeMillis();
        String state = "{'chip':true,'sched':{},'services':{'med':'Médical','sec':'Sécurité','tech':'Technique'},'me':{'id':'me','n':'Victor Mare','job':'Chef de soute','team':'jour','only':'','grp':'Équipage','crew':true,'op':false,'duty':false,'vol':false},"
                + "'general':[{'from':'Passerelle','text':'Escale prévue dans deux heures, préparez les listes de chargement.'},{'from':'Habitat','text':'Eau chaude rétablie au pont 3 depuis la relève.'}],"
                + "'crew':[{'from':'Capitaine','text':'Exercice d’évacuation à la fin du quart. Présence obligatoire.'},{'from':'Soute','text':'Il manque deux palettes de rations.'}],'tk':[{'id':14,'ty':'Bug','st':'claimed','x':'La porte du pont 4 reste ouverte après une alerte.'},{'id':9,'ty':'Question','st':'closed','x':'Comment changer de poste ?'}],'mob':[],'calls':[],'board':[],"
                + "'contacts':[{'id':'a','n':'Lina Okafor','on':true},{'id':'b','n':'Tom Varga','on':false},{'id':'c','n':'Noé Brun','on':true}],'bal':3480,'sym':'cr','bills':1,'unread':2,"
                + "'lastMsg':{'n':'Lina Okafor','x':'Les rations sont arrivées.','t':" + (t - 240000) + "},'lastPost':{'n':'Noé Brun','x':'Concert ce soir au mess !','t':" + (t - 3600000) + "}}";
        String key = null, data = "{}", with = "a";
        switch (app) {
            case "MSG" -> { key = "msg"; data = "{'with':'a','list':[{'id':'a','n':'Lina Okafor','on':true,'last':'Les rations sont arrivées.','t':" + (t - 240000) + ",'new':0},{'id':'c','n':'Noé Brun','on':true,'last':'Tu viens ce soir ?','t':" + (t - 5000000) + ",'new':2},{'id':'b','n':'Tom Varga','on':false}],"
                    + "'conv':[{'f':'me','x':'Tu as des nouvelles de la livraison ?','t':" + (t - 900000) + "},{'f':'a','x':'Oui, la navette est au quai depuis dix minutes. Je fais l’inventaire avec Tom et je te dis.','t':" + (t - 700000) + "},{'f':'me','x':'Parfait, merci.','t':" + (t - 600000) + "},{'f':'a','x':'Les rations sont arrivées.','t':" + (t - 240000) + "}]}"; }
            case "BANK" -> { key = "bank"; data = "{'bal':3480,'sym':'cr','cur':'crédits','tier':'Aisé','tierCol':6994080,'near':[{'id':'c','n':'Noé Brun'}],'bills':[{'id':'F1','n':'Lina Okafor','a':120,'x':'Repas du mess'}],"
                    + "'groups':[{'id':'G1','n':'Coopérative de la Soute','sigle':'COOP','color':6481650,'caisse':1200,'out':true}],"
                    + "'log':[{'a':3000,'x':'Ouverture du compte','t':" + (t - 90000000) + "},{'a':-48,'x':'Magasin de bord · 4 × Pain','t':" + (t - 9000000) + "},{'a':600,'x':'Prime de quart','t':" + (t - 4000000) + "},{'a':-72,'x':'Virement à Noé Brun · Billet','t':" + (t - 800000) + "}]}"; }
            case "STORE" -> { key = "store"; data = "{'bal':3480,'sym':'cr','parcels':[" + PARCELS() + "],'shops':[{'n':'Magasin de bord','items':[{'k':'0:0','item':'minecraft:bread','count':4,'price':12,'left':-1},{'k':'0:1','item':'minecraft:baked_potato','count':4,'price':10,'left':6},{'k':'0:2','item':'minecraft:cooked_chicken','count':2,'price':18,'left':-1},{'k':'0:3','item':'minecraft:honey_bottle','count':1,'price':9,'left':0},{'k':'0:4','item':'minecraft:cookie','count':8,'price':8,'left':-1}]}],'ads':[],'groups':[]}"; }
            case "FEED" -> {
                fakePhoto("Pdemo");
                key = "feed"; data = "{'follow':[{'n':'Noé Brun'}],'comOf':'M2','com':[{'id':'C1','n':'Lina Okafor','x':'J’y serai ! Tu joues le morceau de la dernière fois ?','t':" + (t - 1800000) + ",'own':false},{'id':'C2','n':'Victor Mare','x':'Gardez-moi une place.','t':" + (t - 600000) + ",'own':true}],"
                        + "'posts':[{'id':'M2','n':'Noé Brun','job':'Musicien de bord','dept':19,'x':'Concert ce soir au mess, à la relève. Il reste des places au premier rang.','t':" + (t - 3600000) + ",'nl':7,'nc':2,'p':'Pdemo','r':80,'s':'minecraft:otherside','liked':true,'own':false,'me':false,'fol':true,'sav':true},"
                        + "{'id':'M1','n':'Victor Mare','job':'Chef de soute','dept':7,'x':'Inventaire terminé. Merci à toute l’équipe de nuit.','t':" + (t - 9000000) + ",'nl':3,'nc':0,'liked':false,'own':true,'me':true,'fol':false,'sav':false}]}";
            }
            case "BESTIARY" -> { fakePhoto("Pdemo"); key = "bestiaire"; data = "{'especes':{'mastodonte':{'by':'Lina Okafor','t':" + (t - 90000000) + ",'c':3},'traqueur_d_ombre':{'by':'Noé Brun','t':" + (t - 80000000) + ",'c':1,'p':'Pdemo'},'marcheur_sourd':{'by':'Victor Mare','t':" + (t - 70000000) + ",'c':2},'campanule_froide':{'by':'Victor Mare','t':" + (t - 70000000) + ",'c':1}},'mondes':{'mars':{'by':'Lina Okafor','t':" + (t - 99000000) + "},'venus':{'by':'Lina Okafor','t':" + (t - 99000000) + "},'proxima_b':{'by':'Noé Brun','t':" + (t - 99000000) + "},'ross_128_b':{'by':'Noé Brun','t':" + (t - 99000000) + "}},'an':{'venus':'Lina Okafor','mars':'Noé Brun','ross_128_b':'Noé Brun','kepler_22_b':'Victor Mare','kepler_442b':'Victor Mare','lhs_1140_b':'Lina Okafor'}}"; }
            case "VOTES" -> { key = "votes"; data = "{'can':true,'min':4,'dept':0,'deptN':'Commandement','now':" + t + ",'list':["
                    + "{'id':'V1','n':'Élise Vautrin','job':'Commandant en second','k':'pc','q':'Dérouter le Meridian vers Proxima b ?','d':'Six jours de trajet en plus, réserves d’eau suffisantes.','o':['Pour','Contre','Abstention'],'max':1,'secret':true,'live':true,'quorum':50,'aud':'Tout l’équipage','t':" + (t - 400000) + ",'end':" + (t + 512000) + ",'own':true,'in':true,'mine':[0],'voted':true,'nv':31,'ne':48,'res':[17,9,5]},"
                    + "{'id':'V2','n':'Marta Ruiz','job':'Cuisinier','k':'libre','q':'Quel repas pour le banquet de Noël ?','d':'','o':['Ragoût de la serre','Poisson de Kepler','Buffet froid','Crêpes'],'max':4,'secret':false,'live':true,'quorum':0,'aud':'Tout l’équipage','t':" + (t - 900000) + ",'end':0,'own':false,'in':true,'nv':12,'ne':48,'res':[7,5,2,9],'who':['Lina Okafor, Noé Brun, Tom Varga','Aïcha Benali, Hugo Marchand','Victor Mare','Lina Okafor, Iris Kane, Noé Brun']},"
                    + "{'id':'V3','n':'Aïcha Benali','job':'Médecin-chef','k':'on','q':'Fermer le mess pendant la quarantaine ?','d':'','o':['Oui','Non'],'max':1,'secret':true,'live':false,'quorum':0,'aud':'Niveau 3 et plus','t':" + (t - 90000) + ",'end':" + (t + 7400000) + ",'own':false,'in':true,'nv':6,'ne':14},"
                    + "{'id':'V4','n':'Élise Vautrin','job':'Commandant en second','k':'pc','q':'Autoriser les armes sur le pont 3 ?','d':'','o':['Pour','Contre','Abstention'],'max':1,'secret':false,'live':false,'quorum':50,'aud':'Tout l’équipage','t':" + (t - 90000000) + ",'end':" + (t - 80000000) + ",'closed':" + (t - 80000000) + ",'verdict':'Rejeté','win':1,'ok':0,'own':false,'in':true,'mine':[1],'voted':true,'nv':39,'ne':46,'res':[11,24,4],'who':['Tom Varga','Lina Okafor','Noé Brun']}]}"; }
            case "GROUP" -> { app = "MSG"; with = "#G4"; key = "msg"; data = "{'with':'#G4','who':['Vous','Lina Okafor','Noé Brun'],'list':[{'id':'#G4','n':'Soute de nuit','g':true,'on':false,'last':'Je prends le premier quart.','t':" + (t - 240000) + ",'new':0},{'id':'a','n':'Lina Okafor','on':true,'last':'Les rations sont arrivées.','t':" + (t - 5000000) + ",'new':1}],"
                    + "'conv':[{'f':'','x':'Victor Mare a créé le groupe.','t':" + (t - 900000) + "},{'f':'a','n':'Lina Okafor','x':'Je prends le premier quart.','t':" + (t - 700000) + "},{'f':'c','n':'Noé Brun','x':'Et moi le dernier, je préviens Tom pour les palettes du pont 4.','t':" + (t - 600000) + "},{'f':'me','n':'Victor Mare','x':'Parfait.','t':" + (t - 240000) + "}]}"; }
            default -> {}
        }
        mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
        mc.setScreen(fr.wecraft.rebirth.client.chip.ChipScreen.forTest(fr.wecraft.rebirth.client.chip.ChipScreen.App.valueOf(app),
                com.google.gson.JsonParser.parseString(state.replace('\'', '"')).getAsJsonObject(), key, com.google.gson.JsonParser.parseString(data.replace('\'', '"')).getAsJsonObject(), with));
    }

    /** Données de démonstration de l'écran Travail (rh : vue des RH avec candidatures). */
    /** État du vaisseau d'essai : tout va bien, ou plombs sautés, recycleur en panne et trappes ouvertes. */
    static com.google.gson.JsonObject SYSTEMES(String mode) {
        boolean ok = mode.equals("normal");
        return com.google.gson.JsonParser.parseString(("{'mode':'" + mode + "','why':'surtension','reactor':" + ok + ",'reactors':1,'fuel':" + (ok ? .72 : .18) + ",'fuelMin':" + (ok ? 173 : 43) + ",'hatch':" + !ok + ",'air':" + ok + ",'oxy':" + ok + ",'co2':" + ok + ",'leaks':0,"
                + "'o2':" + (ok ? 1 : .46) + ",'o2Min':" + (ok ? 60 : 28) + ",'o2Why':'" + (ok ? "elle se refait" : "le recycleur de CO₂ est arrêté") + "','rooms':34,'starved':0,'water':" + (ok ? 174000 : 21000) + ",'waterCap':256000,'waterMin':" + (ok ? 367 : 44) + ",'ergol':41000,'ergolCap':64000,'am':3.4,'amCap':20,'n2':1,'frozen':false,'played':5400,"
                + "'wear':" + (ok ? .82 : .31) + ",'fireAt':.4,'fires':" + (ok ? "[]" : "[{'id':'x','room':'Cuisine','sec':48,'on':false,'can':true},{'id':'y','room':'Serre haute','sec':130,'on':true,'can':true}]") + ","
                + "'machines':[{'id':'a','name':'Climatisation centrale','room':'P1-R2','st':'" + (ok ? "marche" : "arret") + "'},{'id':'b','name':'Électrolyseur industriel','room':'P1-R1','st':'" + (ok ? "marche" : "arret") + "'},{'id':'c','name':'Générateur de gravité central','room':'P1-R4','st':'marche'},{'id':'d','name':'Moteur de saut','room':'P0-R1','st':'eteinte'},"
                + "{'id':'e','name':'Réacteur à fusion','room':'P0-R2','st':'" + (ok ? "marche" : "arret") + "'},{'id':'f','name':'Recycleur atmosphérique','room':'P1-R1','st':'" + (ok ? "marche" : "panne") + "'}]}").replace('\'', '"')).getAsJsonObject();
    }

    static com.google.gson.JsonObject WORK_DEMO(Minecraft mc) {
        String me = mc.player == null ? "00000000-0000-0000-0000-000000000001" : mc.player.getUUID().toString();
        return com.google.gson.JsonParser.parseString(("{'chip':true,'staff':false,'link':true,"
                + "'me':{'job':'Chef de soute','team':'jour','service':'Soute','category':'Équipage','level':5,'chief':true,'shift':'jour','place':'Soute',"
                + "'desc':'Vous dirigez la soute et tout ce qui y entre ou en sort.','tasks':['Répartir les chargements.','Organiser le chargement des navettes.','Contrôler les accès aux réserves.'],'tags':['soute']},"
                + "'chiefs':[],'mates':[{'n':'Lina Okafor','job':'Magasinier','on':true},{'n':'Tom Varga','job':'Magasinier','on':false}],"
                + "'groups':[{'id':'G1','name':'Coopérative de la Soute','sigle':'COOP','kind':'entreprise','color':6481650,'rank':'chef','caisse':120,"
                + "'members':[{'uuid':'" + me + "','n':'Victor Mare','rank':'chef','on':true},{'uuid':'a','n':'Lina Okafor','rank':'adjoint','on':true},{'uuid':'b','n':'Tom Varga','rank':'membre','on':false}],"
                + "'chat':[{'n':'','x':'Lina Okafor rejoint le groupe.'},{'n':'Lina Okafor','x':'Livraison de rations prévue au pont 3.'},{'n':'Victor Mare','x':'Parfait, je préviens le mess.'}]},"
                + "{'id':'G3','name':'Club astronomie','sigle':'ASTRO','kind':'groupe','color':11046399,'rank':'membre','caisse':0,'members':[{'uuid':'" + me + "','n':'Victor Mare','rank':'membre','on':true}],'chat':[]}],"
                + "'invites':[{'id':'G2','name':'Chorale du Meridian','sigle':'CHOR'}],'near':[{'uuid':'c','name':'Noé Brun'}]}").replace('\'', '"')).getAsJsonObject();
    }

    /** Balise d'essai : quatre étages, un pouvoir choisi et payé ; à deux étages, rien de choisi. */
    private static net.minecraft.client.gui.screens.Screen beacon(net.minecraft.world.entity.player.Inventory v, int levels) {
        var m = new net.minecraft.world.inventory.BeaconMenu(0, v);
        m.setData(0, levels);
        if (levels == 4) {
            int fx = net.minecraft.world.inventory.BeaconMenu.encodeEffect(net.minecraft.world.effect.MobEffects.DIG_SPEED);
            m.setData(1, fx); m.setData(2, fx);
            m.getSlot(0).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD));
        }
        return new net.minecraft.client.gui.screens.inventory.BeaconScreen(m, v, net.minecraft.network.chat.Component.literal("Balise"));
    }

    /** Armurier d'essai : prix baissé, second paiement, offre bientôt épuisée, offre épuisée, liste plus longue que l'écran. */
    private static net.minecraft.client.gui.screens.Screen merchant(net.minecraft.client.Minecraft mc) {
        var v = mc.player.getInventory();
        var face = new net.minecraft.world.entity.npc.Villager(net.minecraft.world.entity.EntityType.VILLAGER, mc.level);
        face.setVillagerData(new net.minecraft.world.entity.npc.VillagerData(net.minecraft.world.entity.npc.VillagerType.SNOW, net.minecraft.world.entity.npc.VillagerProfession.ARMORER, 3));
        fr.wecraft.rebirth.client.ui.EchangeScreen.demo = face;
        var em = net.minecraft.world.item.Items.EMERALD;
        var o = new net.minecraft.world.item.trading.MerchantOffers();
        java.util.function.BiFunction<net.minecraft.world.level.ItemLike, Integer, net.minecraft.world.item.trading.ItemCost> c = (i, n) -> new net.minecraft.world.item.trading.ItemCost(i, n);
        o.add(new net.minecraft.world.item.trading.MerchantOffer(c.apply(net.minecraft.world.item.Items.COAL, 15), new net.minecraft.world.item.ItemStack(em), 16, 2, 0.05f));
        o.add(new net.minecraft.world.item.trading.MerchantOffer(c.apply(em, 7), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS), 12, 1, 0.2f));
        o.get(1).setSpecialPriceDiff(-3);
        o.add(new net.minecraft.world.item.trading.MerchantOffer(c.apply(em, 9), java.util.Optional.of(c.apply(net.minecraft.world.item.Items.BOOK, 1)), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD), 3, 5, 0.2f));
        o.add(new net.minecraft.world.item.trading.MerchantOffer(c.apply(em, 21), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE), 3, 30, 0.2f));
        o.get(3).setToOutOfStock();
        for (var i : new net.minecraft.world.level.ItemLike[]{net.minecraft.world.item.Items.BELL, net.minecraft.world.item.Items.DIAMOND_BOOTS, net.minecraft.world.item.Items.DIAMOND_HELMET, net.minecraft.world.item.Items.CHAINMAIL_BOOTS, net.minecraft.world.item.Items.DIAMOND_LEGGINGS})
            o.add(new net.minecraft.world.item.trading.MerchantOffer(c.apply(em, 13), new net.minecraft.world.item.ItemStack(i), 12, 15, 0.2f));
        var m = new net.minecraft.world.inventory.MerchantMenu(0, v);
        m.setOffers(o); m.setXp(105); m.setMerchantLevel(3); m.setShowProgressBar(true); m.setCanRestock(true);
        m.getSlot(0).set(new net.minecraft.world.item.ItemStack(em, 12));
        return new net.minecraft.client.gui.screens.inventory.MerchantScreen(m, v, net.minecraft.network.chat.Component.literal("Armurier"));
    }
}
