package fr.wecraft.rebirth.power;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Appareils ordinaires branchés au réseau : fours, tables d'artisanat, alambic… Ils se rattachent tout seuls au
 * compteur de leur pièce (ou de leur pont), ont un bouton marche/arrêt dans leur interface, et ne marchent que sous
 * tension. Les fours deviennent électriques : plus de combustible.
 */
public final class Appliances {
    private Appliances() {}

    /** Puissance demandée (W). */
    public static double demand(ServerLevel level, BlockPos pos, BlockState st, BlockEntity be) {
        if (be instanceof AbstractFurnaceBlockEntity f) {
            boolean cooking = !f.getItem(0).isEmpty();
            double full = st.is(Blocks.BLAST_FURNACE) ? 2500 : st.is(Blocks.SMOKER) ? 1200 : 1800;
            return cooking ? full : 15;
        }
        if (be instanceof BrewingStandBlockEntity b) return b.getItem(3).isEmpty() ? 5 : 400;
        if (st.is(Blocks.ENCHANTING_TABLE)) return 250;
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
        switch (id) {
            case "meridian_computer": return 300;
            case "screen_relay": return 120;
            case "screen", "flatscreen", "transparentscreen", "hanging_display": return 40;
            case "speaker", "microphone", "comlink": return 15;
            case "camera": return 10;
            case "security_gate": return 80;
            case "fire_detector": return 5;
            default: break;
        }
        return 60; // tables de travail : éclairage, outillage
    }

    /** Four : autorisé à tourner ? (électrique : sous tension seulement) */
    public static boolean furnacePowered(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl)) return true;
        return PowerGrid.get(sl.getServer()).powered(level, pos);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        // Trousse en main : c'est l'outil qui agit (liaison, réparation), jamais l'interface du bloc visé
        if (e.getItemStack().getItem() instanceof ToolkitItem) {
            BlockState ts = e.getLevel().getBlockState(e.getPos());
            if (!(ts.getBlock() instanceof ToolkitBlock)) { e.setUseBlock(net.neoforged.neoforge.common.util.TriState.FALSE); return; }
        }
        if (!(e.getLevel() instanceof ServerLevel sl) || !(e.getEntity() instanceof ServerPlayer p)) return;
        BlockState st = sl.getBlockState(e.getPos());
        BlockEntity be = sl.getBlockEntity(e.getPos());
        boolean appliance = st.is(PowerGrid.APPLIANCES);
        if (!appliance && !(be instanceof PowerNode)) return;
        if (p.getMainHandItem().getItem() instanceof ToolkitItem) return;
        if (p.isShiftKeyDown() && !p.getMainHandItem().isEmpty()) return; // poser un bloc contre
        PowerGrid g = PowerGrid.get(sl.getServer());
        g.register(sl, e.getPos());
        if (appliance) {
            boolean on = g.isOn(sl, e.getPos());
            PowerGrid.Served s = g.served(sl, e.getPos());
            boolean ok = on && (s == null || s.fraction() > 0.5);
            // Une table de craft (survie) s'ouvre toujours ; les autres appareils hors tension non, sauf pour les rallumer.
            if (on && !ok && !p.isCreative() && !st.is(PowerGrid.SURVIVAL)) {
                e.setCanceled(true);
                p.displayClientMessage(Component.literal("⚡ Hors tension : plomb sauté, pièce coupée ou délestage.").withStyle(ChatFormatting.RED), true);
            }
        }
        send(p, sl, e.getPos());
    }

    /** Bandeau électrique (et bouton marche/arrêt) de l'interface de l'appareil. */
    public static void send(ServerPlayer p, ServerLevel sl, BlockPos pos) {
        PowerGrid g = PowerGrid.get(sl.getServer());
        PowerGrid.Served s = g.served(sl, pos);
        String link = g.linkOf(sl, pos);
        String where = link == null ? "" : Character.toUpperCase(g.meterText(sl, pos).charAt(0)) + g.meterText(sl, pos).substring(1);
        boolean on = g.isOn(sl, pos);
        double w = s == null ? demand(sl, pos, sl.getBlockState(pos), sl.getBlockEntity(pos)) : s.demand();
        PacketDistributor.sendToPlayer(p, new PowerPayloads.Appliance(pos, on, on && (s == null || s.fraction() > 0.5), where, w));
    }

    /** /courant x y z : bouton marche/arrêt cliquable dans le chat (machines sans interface). */
    @SubscribeEvent
    public static void onCommands(net.neoforged.neoforge.event.RegisterCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("courant")
                .then(net.minecraft.commands.Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            toggle(p, net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(c, "pos"));
                            return 1;
                        })));
    }

    /** Ligne de chat « ⚡ état · [Éteindre] » pour un appareil sans interface. */
    public static Component chatLine(ServerLevel sl, BlockPos pos, double demandW) {
        PowerGrid g = PowerGrid.get(sl.getServer());
        PowerGrid.Served s = g.served(sl, pos);
        boolean on = g.isOn(sl, pos);
        String link = g.linkOf(sl, pos);
        String where = link == null ? "" : " · " + g.meterText(sl, pos);
        net.minecraft.network.chat.MutableComponent c = Component.literal(!on ? "⏻ Éteint" + where
                : "⚡ " + PowerGrid.fmt(demandW) + " · " + (s == null ? "—" : s.fraction() > 0.5 ? "alimenté" : "hors tension") + where + (s != null && s.vital() ? " · survie" : ""))
                .withStyle(!on ? ChatFormatting.GRAY : s != null && s.fraction() <= 0.5 ? ChatFormatting.RED : ChatFormatting.GRAY);
        c.append(Component.literal(on ? "  [Éteindre]" : "  [Allumer]").withStyle(st -> st.withColor(on ? ChatFormatting.GOLD : ChatFormatting.GREEN)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/courant " + pos.getX() + " " + pos.getY() + " " + pos.getZ()))));
        return c;
    }

    /** Bouton marche/arrêt d'une interface. */
    public static void toggle(ServerPlayer p, BlockPos pos) {
        if (!(p.level() instanceof ServerLevel sl) || p.distanceToSqr(pos.getCenter()) > 64) return;
        BlockState st = sl.getBlockState(pos);
        if (!st.is(PowerGrid.APPLIANCES) && !(sl.getBlockEntity(pos) instanceof PowerNode)) return;
        BlockPos core = sl.getBlockEntity(pos) instanceof fr.wecraft.rebirth.giant.GiantPartBlockEntity gp && gp.core() != null ? gp.core() : pos;
        if (!core.equals(pos)) pos = core;
        boolean on = PowerGrid.get(sl.getServer()).toggle(sl, pos);
        sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_ON, net.minecraft.sounds.SoundSource.BLOCKS, .5f, on ? 1.2f : .8f);
        p.displayClientMessage(Component.literal(fr.wecraft.rebirth.util.Noms.de(st) + (on ? " allumé." : " éteint.")).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
        send(p, sl, pos);
    }

    /** Étincelles et départ de feu près d'un panneau. */
    public static void sparkFireAt(ServerLevel lv, BlockPos pos, RandomSource rnd) { sparkFire(lv, pos, rnd); }

    static void sparkFire(ServerLevel lv, BlockPos pos, RandomSource rnd) {
        for (int i = 0; i < 6; i++) {
            BlockPos t = pos.relative(Direction.getRandom(rnd)).offset(rnd.nextInt(3) - 1, rnd.nextInt(2), rnd.nextInt(3) - 1);
            if (fr.wecraft.rebirth.fire.ShipFires.tryIgnite(lv, t)) {
                RebirthMod.LOGGER.info("Court-circuit : départ de feu en {}", t);
                return;
            }
        }
    }

    /** Met à jour le voyant d'un panneau. */
    static void refreshPanel(ServerLevel lv, BlockPos pos) {
        BlockState s = lv.getBlockState(pos);
        if (!(s.getBlock() instanceof PowerPanelBlock)) return;
        PowerGrid.Panel pn = PowerGrid.get(lv.getServer()).panel(lv, pos);
        PowerGrid.Breaker b = PowerGrid.get(lv.getServer()).breaker(pn != null && pn.deckMeter ? "deck:" + pn.deck : "room:" + PowerGrid.key(lv, pos));
        int v = b == null ? 0 : b.tripped || b.health <= 0 ? 1 : b.manualOpen ? 2 : 0;
        if (s.getValue(PowerPanelBlock.STATE) != v) lv.setBlock(pos, s.setValue(PowerPanelBlock.STATE, v), 3);
    }
}
