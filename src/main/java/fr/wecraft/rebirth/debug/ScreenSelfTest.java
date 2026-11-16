package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.screen.ScreenBlock;
import fr.wecraft.rebirth.screen.ScreenBlockEntity;
import fr.wecraft.rebirth.screen.ScreenFormation;
import fr.wecraft.rebirth.screen.ScreenRelayBlockEntity;
import fr.wecraft.rebirth.screen.Screens;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Écrans : fusion en grand écran, relais (texte puis par défaut), séparation quand on casse un bloc. */
final class ScreenSelfTest {
    private final ServerLevel level;
    private int tick;
    private boolean ok = true;
    private final StringBuilder report = new StringBuilder();
    private static final int X = 2000, Y = 120, Z = 2000;
    private fr.wecraft.rebirth.door.PressureDoorBlockEntity door;

    ScreenSelfTest(ServerLevel level) {
        this.level = level;
    }

    private void fail(String what) {
        ok = false;
        RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL screens {}", what);
    }

    private ScreenBlockEntity be(int x, int y) {
        return level.getBlockEntity(new BlockPos(x, y, Z)) instanceof ScreenBlockEntity s ? s : null;
    }

    boolean tick() {
        tick++;
        // Zone sans joueur : les blocs n'y sont pas animés, on fait avancer la porte à la main.
        if (door != null && !door.isRemoved()) fr.wecraft.rebirth.door.PressureDoorBlockEntity.serverTick(level, door.getBlockPos(), level.getBlockState(door.getBlockPos()), door);
        try {
            switch (tick) {
                case 1 -> {
                    // Mur 3×2 orienté nord : vu de face, la droite est l'ouest, donc le contrôleur est en x = X+2.
                    for (int x = X; x <= X + 2; x++)
                        for (int y = Y; y <= Y + 1; y++)
                            level.setBlock(new BlockPos(x, y, Z), ModBlocks.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH), 3);
                    ScreenFormation.recompute(level, new BlockPos(X, Y, Z));
                    level.setBlock(new BlockPos(X, Y - 1, Z + 1), ModBlocks.SCREEN_RELAY.get().defaultBlockState(), 3);
                }
                case 5 -> {
                    ScreenBlockEntity c = be(X + 2, Y);
                    if (c == null || !c.isController() || c.width() != 3 || c.height() != 2) fail("formation ctrl=" + (c == null ? null : c.controller()) + " w=" + (c == null ? 0 : c.width()));
                    ScreenBlockEntity m = be(X, Y + 1);
                    if (m == null || !m.controller().equals(new BlockPos(X + 2, Y, Z))) fail("member ctrl=" + (m == null ? null : m.controller()));
                    report.append(" wall=").append(c == null ? "?" : c.width() + "x" + c.height());
                    ScreenRelayBlockEntity r = (ScreenRelayBlockEntity) level.getBlockEntity(new BlockPos(X, Y - 1, Z + 1));
                    r.toggleScreen(new BlockPos(X, Y + 1, Z));
                    r.setMode("text", "", "SAUT IMMINENT", "");
                    if (c == null || !c.effectiveOverride().contains("SAUT IMMINENT")) fail("relay text ov=" + (c == null ? null : c.effectiveOverride()));
                    r.setMode("default", "", null, "");
                    if (!c.effectiveOverride().isEmpty()) fail("relay default ov=" + c.effectiveOverride());
                    r.setMode("page", "starmap", null, "00000000-0000-0000-0000-000000000000");
                    if (!c.effectiveOverride().contains("starmap")) fail("relay page");
                    report.append(" relay=ok");
                    // Bloc du milieu cassé : plus de rectangle, chaque écran redevient indépendant.
                    level.setBlock(new BlockPos(X + 1, Y, Z), Blocks.AIR.defaultBlockState(), 3);
                }
                case 10 -> {
                    ScreenBlockEntity a = be(X + 2, Y), b = be(X, Y + 1);
                    if (a == null || a.width() != 1 || !a.isController() || b == null || !b.isController()) fail("split a=" + (a == null ? 0 : a.width()));
                    report.append(" split=ok");
                }
                case 90 -> {
                    // Les contrôleurs se déclarent toutes les 2 s environ.
                    int n = Screens.count();
                    if (n < 4) fail("registry count=" + n);
                    report.append(" registry=").append(n);
                    // Scan de coque sur le mur d'écrans et le relais.
                    fr.wecraft.rebirth.meridian.HullScanner.startForTest(level, new BlockPos(X - 4, Y - 4, Z - 4), new BlockPos(X + 6, Y + 6, Z + 6));
                }
                case 120 -> {
                    int[] r = fr.wecraft.rebirth.meridian.HullScanner.lastResult;
                    if (r == null || r[0] < 3 || r[1] < 1) fail("hull " + java.util.Arrays.toString(r));
                    report.append(" hull=").append(r == null ? "?" : r[0] + "col/" + r[1] + "pont");
                    // Diffusion : un haut-parleur, une alerte de niveau 4, puis la fin d'alerte.
                    BlockPos sp = new BlockPos(X, Y + 3, Z);
                    level.setBlock(sp, ModBlocks.SPEAKER.get().defaultBlockState(), 3);
                    ModBlocks.SPEAKER.get().setPlacedBy(level, sp, level.getBlockState(sp), null, net.minecraft.world.item.ItemStack.EMPTY);
                    String id = ((fr.wecraft.rebirth.pa.PaDeviceBlockEntity) level.getBlockEntity(sp)).id();
                    com.google.gson.JsonObject st = com.google.gson.JsonParser.parseString("{\"type\":\"pa.state\",\"alert\":{\"level\":\"4\",\"speakers\":[\"" + id + "\"],\"message\":null},\"rooms\":{},\"disabled\":[],\"mics\":{}}").getAsJsonObject();
                    String err = fr.wecraft.rebirth.pa.PublicAddress.command(st);
                    String err2 = fr.wecraft.rebirth.pa.PublicAddress.command(com.google.gson.JsonParser.parseString("{\"type\":\"pa.play\",\"sound\":\"shift_change\",\"speakers\":[\"" + id + "\"]}").getAsJsonObject());
                    if (err != null || err2 != null) fail("pa " + err + " " + err2);
                }
                case 130 -> {
                    String d = fr.wecraft.rebirth.pa.PublicAddress.debugState();
                    if (!d.endsWith("/4") || d.startsWith("0/")) fail("pa state " + d);
                    fr.wecraft.rebirth.pa.PublicAddress.command(com.google.gson.JsonParser.parseString("{\"type\":\"pa.state\",\"alert\":null,\"rooms\":{},\"disabled\":[]}").getAsJsonObject());
                    report.append(" pa=").append(d);
                    // Porte 3×3 orientée nord-sud
                    door = fr.wecraft.rebirth.door.Doors.placeForTest(level, new BlockPos(X, Y + 10, Z + 20), 3, 3, Direction.SOUTH, Direction.EAST, Direction.UP);
                    BlockPos mid = new BlockPos(X + 1, Y + 11, Z + 20);
                    if (!fr.wecraft.rebirth.atmosphere.Airtightness.blocks(level, mid, level.getBlockState(mid), Direction.SOUTH)) fail("door not airtight closed");
                    if (!door.setOpen(true)) fail("door open refused");
                }
                case 200 -> {
                    BlockPos mid = new BlockPos(X + 1, Y + 11, Z + 20);
                    if (!level.getBlockState(mid).getValue(fr.wecraft.rebirth.door.PressureDoorBlock.OPEN)) fail("door parts not open");
                    if (fr.wecraft.rebirth.atmosphere.Airtightness.blocks(level, mid, level.getBlockState(mid), Direction.SOUTH)) fail("door airtight while open");
                    String e = fr.wecraft.rebirth.door.Doors.set(level.getServer(), door.doorId(), null, null, true);
                    if (e != null || !door.isLockedDown() || door.isOpen()) fail("door lockdown " + e);
                    if (door.setOpen(true)) fail("door opened while sealed");
                }
                case 280 -> {
                    BlockPos mid = new BlockPos(X + 1, Y + 11, Z + 20);
                    if (level.getBlockState(mid).getValue(fr.wecraft.rebirth.door.PressureDoorBlock.OPEN)) fail("door not closed after lockdown");
                    int n = fr.wecraft.rebirth.door.Doors.count(level.getServer());
                    com.google.gson.JsonArray st = fr.wecraft.rebirth.door.Doors.structure(level.getServer());
                    level.setBlock(new BlockPos(X + 2, Y + 12, Z + 20), Blocks.AIR.defaultBlockState(), 3);
                    if (!level.getBlockState(mid).isAir()) fail("door not destroyed whole");
                    if (fr.wecraft.rebirth.door.Doors.count(level.getServer()) != n - 1) fail("door registry");
                    report.append(" door=ok(").append(st.size()).append(")");
                    craft(level);
                    if (ok) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK screens{}", report);
                    return true;
                }
                default -> {}
            }
        } catch (Exception e) {
            fail(e.toString());
            return true;
        }
        return !ok;
    }

    /** Règles de fabrication : bâton interdit (recette vanilla bloquée), remplacement « terre au centre → 4 bâtons ». */
    private void craft(ServerLevel level) {
        net.neoforged.neoforge.common.util.FakePlayer fp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        com.google.gson.JsonObject rules = com.google.gson.JsonParser.parseString("{\"minecraft:stick\":{\"mode\":\"forbidden\",\"allow\":[],\"alts\":[{\"grid\":[\"\",\"\",\"\",\"\",\"minecraft:dirt\",\"\",\"\",\"\",\"\"],\"count\":4,\"all\":false,\"allow\":[\"" + fp.getUUID() + "\"]}]}}").getAsJsonObject();
        fr.wecraft.rebirth.craft.CraftRules.update(rules);
        try {
            net.minecraft.world.inventory.CraftingMenu menu = new net.minecraft.world.inventory.CraftingMenu(0, fp.getInventory(),
                    net.minecraft.world.inventory.ContainerLevelAccess.create(level, new BlockPos(X, Y, Z)));
            menu.getSlot(1).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS));
            menu.getSlot(4).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS));
            boolean blocked = menu.getSlot(0).getItem().isEmpty();
            menu.getSlot(1).set(net.minecraft.world.item.ItemStack.EMPTY);
            menu.getSlot(4).set(net.minecraft.world.item.ItemStack.EMPTY);
            menu.getSlot(5).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 2));
            net.minecraft.world.item.ItemStack res = menu.getSlot(0).getItem().copy();
            boolean alt = res.is(net.minecraft.world.item.Items.STICK) && res.getCount() == 4;
            if (alt) menu.getSlot(0).onTake(fp, menu.getSlot(0).remove(4));
            int left = menu.getSlot(5).getItem().getCount();
            report.append(" craft=").append(blocked).append('/').append(alt).append('/').append(left);
            if (!blocked || !alt || left != 1) fail("craft blocked=" + blocked + " alt=" + res + " dirtLeft=" + left);
            menu.removed(fp);
        } finally {
            fr.wecraft.rebirth.craft.CraftRules.update(new com.google.gson.JsonObject());
        }
    }
}
