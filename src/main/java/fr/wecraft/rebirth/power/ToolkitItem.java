package fr.wecraft.rebirth.power;

import java.util.List;

import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Trousse à outils : répare (avaries, compteurs), colmate, renseigne sur l'état électrique d'un appareil, relie les diffuseurs à un
 * tuyau proche, le panneau d'un sas à ses portes et bouches. Accroupi + clic droit sur un panneau : le réparer.
 * Accroupi + clic droit sur le dessus d'un bloc ordinaire : poser la trousse (décor).
 */
public class ToolkitItem extends BlockItem {
    public ToolkitItem(Properties p) { super(ModBlocks.TOOLKIT.get(), p); }

    /** Tenue en main : toutes les secondes, on envoie les liaisons proches pour les dessiner (câbles en surbrillance). */
    @Override
    public void inventoryTick(ItemStack st, Level level, net.minecraft.world.entity.Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof net.minecraft.server.level.ServerPlayer p) || p.tickCount % 20 != 0) return;
        if (!selected && p.getOffhandItem() != st) return;
        StringBuilder sb = new StringBuilder();
        for (BlockPos[] l : PowerGrid.get(p.server).linksNear(level, p.blockPosition(), 32)) append(sb, l[0], l[1], 0);
        CompoundTag t = sel(st);
        if (t.contains("p")) {
            BlockPos from = BlockPos.of(t.getLong("p"));
            if (level.getBlockEntity(from) instanceof ToolLinkable tl) for (BlockPos to : tl.toolLinks()) append(sb, from, to, 1);
            append(sb, from, from, 2);
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new PowerPayloads.Links(sb.toString()));
    }

    private static void append(StringBuilder sb, BlockPos a, BlockPos b, int kind) {
        if (sb.length() > 200_000) return;
        sb.append(a.getX()).append(' ').append(a.getY()).append(' ').append(a.getZ()).append(' ').append(b.getX()).append(' ').append(b.getY()).append(' ').append(b.getZ()).append(' ').append(kind).append(';');
    }

    private static CompoundTag sel(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
    private static void setSel(ItemStack s, String type, BlockPos pos) {
        CompoundTag t = new CompoundTag();
        if (type != null) { t.putString("t", type); t.putLong("p", pos.asLong()); }
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    /** Une machine géante se branche par son cœur, quel que soit le bloc visé. */
    static BlockPos coreOf(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof fr.wecraft.rebirth.giant.GiantPartBlockEntity gp && gp.core() != null ? gp.core() : pos;
    }

    /** Avant l'interaction du bloc (sinon une machine qui ouvre son interface « mange » le clic et rien n'est branché). */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = coreOf(ctx.getLevel(), ctx.getClickedPos());
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        boolean target = st.getBlock() instanceof PowerPanelBlock || be instanceof PowerNode || st.is(PowerGrid.APPLIANCES) || be instanceof ToolLinkable
                || be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity || be instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity
                || st.getBlock() instanceof fr.wecraft.rebirth.block.GasPipeBlock
                || (!sel(stack).isEmpty() && (st.getBlock() instanceof fr.wecraft.rebirth.chip.ShipLightBlock || st.getBlock() instanceof fr.wecraft.rebirth.local.ExteriorShutterBlock || st.getBlock() instanceof fr.wecraft.rebirth.window.WindowBlock));
        if (!level.isClientSide && level instanceof ServerLevel sl0 && ctx.getPlayer() instanceof ServerPlayer sp0) {
            InteractionResult r = damageUse(sl0, sp0, ctx, pos);
            if (r != null) return r;
        }
        if (!target) return InteractionResult.PASS;
        return useOn(ctx);
    }

    /**
     * Avaries : ouvrir un panneau extérieur (clic droit), réparer ou colmater (accroupi), plaquer un trou de coque
     * (accroupi, sur le bord du trou). Renvoie null si le clic ne concerne pas une avarie.
     */
    @javax.annotation.Nullable
    private InteractionResult damageUse(ServerLevel sl, ServerPlayer sp, UseOnContext ctx, BlockPos core) {
        var dmg = fr.wecraft.rebirth.damage.Damage.get(sl.getServer());
        BlockPos clicked = ctx.getClickedPos();
        BlockPos pos = dmg.broken(sl, clicked) ? clicked : core;
        var f = dmg.at(sl, pos);
        boolean sneak = sp.isShiftKeyDown();
        if (f != null) {
            if (sp.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
            if (f.kind.exterior() && !sneak) {
                String m = dmg.openPanel(sl, pos, ctx.getClickedFace());
                if (m != null) msg(sp, m, false);
                sp.getCooldowns().addCooldown(this, 10);
                return InteractionResult.CONSUME;
            }
            if (sneak) {
                boolean[] done = {false};
                String m = dmg.repairStep(sl, pos, sp, done);
                sp.getCooldowns().addCooldown(this, 16);
                if (m != null) msg(sp, m, true);
                return InteractionResult.CONSUME;
            }
            if (!f.kind.machine()) {
                msg(sp, f.label + " : " + f.kind.label.toLowerCase(java.util.Locale.ROOT) + " (" + f.cause + "). Accroupi + clic droit pour "
                        + (f.kind == fr.wecraft.rebirth.damage.Damage.Kind.CRACK ? "colmater" : "réparer") + (f.kind == fr.wecraft.rebirth.damage.Damage.Kind.HULL ? " (1 module de coque)." : " (1 lot de pièces de rechange)."), false);
                return InteractionResult.CONSUME;
            }
            return null;
        }
        if (sneak && fr.wecraft.rebirth.damage.Scorch.get(sl.getServer()).scorched(sl, clicked)) {
            if (sp.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
            sp.getCooldowns().addCooldown(this, 16);
            if (!fr.wecraft.rebirth.damage.Damage.takeParts(sp, 1)) { msg(sp, "Il faut un lot de pièces de rechange pour remettre en état ces blocs brûlés.", true); return InteractionResult.CONSUME; }
            int n = fr.wecraft.rebirth.damage.Scorch.get(sl.getServer()).clean(sl, clicked, 1);
            sl.playSound(null, clicked, net.minecraft.sounds.SoundEvents.BRUSH_GENERIC, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, clicked.getX() + .5, clicked.getY() + 1, clicked.getZ() + .5, 8, .5, .2, .5, 0.01);
            msg(sp, n + " bloc(s) brûlé(s) remis en état.", true);
            return InteractionResult.CONSUME;
        }
        if (sneak) {
            BlockPos hole = clicked.relative(ctx.getClickedFace());
            if (sl.getBlockState(hole).canBeReplaced() && fr.wecraft.rebirth.atmosphere.CompartmentManager.get(sl).isBreachHole(hole)) {
                if (sp.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
                sp.getCooldowns().addCooldown(this, 12);
                if (!fr.wecraft.rebirth.damage.Damage.takeParts(sp, 1)) { msg(sp, "Il faut un lot de pièces de rechange pour plaquer ce trou.", true); return InteractionResult.CONSUME; }
                sl.setBlockAndUpdate(hole, fr.wecraft.rebirth.registry.ModBlocks.HULL_PATCH.get().defaultBlockState());
                sl.playSound(null, hole, net.minecraft.sounds.SoundEvents.ANVIL_USE, net.minecraft.sounds.SoundSource.BLOCKS, .6f, 1.3f);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, hole.getX() + .5, hole.getY() + .5, hole.getZ() + .5, 4, .3, .3, .3, 0);
                msg(sp, "Trou plaqué.", true);
                return InteractionResult.CONSUME;
            }
        }
        return null;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = coreOf(ctx.getLevel(), ctx.getClickedPos());
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        boolean target = st.getBlock() instanceof PowerPanelBlock || be instanceof PowerNode || st.is(PowerGrid.APPLIANCES) || be instanceof ToolLinkable
                || be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity || be instanceof fr.wecraft.rebirth.blockentity.VentBlockEntity
                || st.getBlock() instanceof fr.wecraft.rebirth.block.GasPipeBlock
                || st.getBlock() instanceof fr.wecraft.rebirth.chip.ShipLightBlock || st.getBlock() instanceof fr.wecraft.rebirth.local.ExteriorShutterBlock
                || st.getBlock() instanceof fr.wecraft.rebirth.window.WindowBlock;
        // Sas mal verrouillé : accroupi, trois passes, une pièce de rechange pour commencer
        if (be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity pd && pd.controller() != null && pd.controller().loose() && player != null && player.isShiftKeyDown()) {
            if (level.isClientSide || !(player instanceof ServerPlayer sp0)) return InteractionResult.SUCCESS;
            if (player.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
            player.getCooldowns().addCooldown(this, 30);
            msg(sp0, pd.controller().tighten(sp0), true);
            return InteractionResult.CONSUME;
        }
        // Porte détruite à la thermite : accroupi, trois passes, deux pièces de rechange par passe
        if (be instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity pd && pd.controller() != null && pd.controller().breached()
                && player != null && player.isShiftKeyDown()) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (player.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
            var inv = player.getInventory();
            if (!player.getAbilities().instabuild) {
                int have = 0;
                for (ItemStack it : inv.items) if (it.is(fr.wecraft.rebirth.registry.ModItems.REPAIR_PARTS.get())) have += it.getCount();
                if (have < 2) { player.displayClientMessage(net.minecraft.network.chat.Component.literal("Il faut 2 pièces de rechange par passe.").withStyle(net.minecraft.ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
                int need = 2;
                for (ItemStack it : inv.items) if (need > 0 && it.is(fr.wecraft.rebirth.registry.ModItems.REPAIR_PARTS.get())) { int k = Math.min(need, it.getCount()); it.shrink(k); need -= k; }
            }
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ANVIL_USE, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.3f);
            player.getCooldowns().addCooldown(this, 30);
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(pd.controller().repairStep()).withStyle(net.minecraft.ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }
        boolean selecting = !sel(stack).isEmpty();
        // Poser la trousse : sur un bloc ordinaire, sans sélection en cours (ou accroupi, ce qui annule la sélection)
        if (!target && (!selecting || player != null && player.isShiftKeyDown())) {
            if (selecting) setSel(stack, null, BlockPos.ZERO);
            return super.useOn(ctx);
        }
        if (!target && !selecting) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        PowerGrid g = PowerGrid.get(sl.getServer());
        var dmg = fr.wecraft.rebirth.damage.Damage.get(sl.getServer());
        if (dmg.broken(sl, pos) && !"panel".equals(sel(stack).getString("t"))) {
            var f = dmg.at(sl, pos);
            msg(sp, f.label + " en panne : " + f.kind.label.toLowerCase(java.util.Locale.ROOT) + " (" + f.cause + "). Accroupi + clic droit pour réparer" + (f.needsParts() ? " (1 lot de pièces de rechange)." : "."), false);
        }
        CompoundTag s = sel(stack);
        String type = s.getString("t");
        BlockPos from = s.contains("p") ? BlockPos.of(s.getLong("p")) : null;

        if (st.getBlock() instanceof PowerPanelBlock pb) {
            var pn = g.panel(sl, pos);
            String id = pb.isDeckMeter() ? "deck:" + (pn == null ? "?" : pn.deck) : "room:" + PowerGrid.key(sl, pos);
            if (player.isShiftKeyDown()) {
                String err = g.reset(sl.getServer(), id, true);
                msg(sp, err == null ? "Compteur réparé et réarmé." : err, err == null);
            } else msg(sp, "Compteur : les appareils s'y rattachent tout seuls. Accroupi + clic droit à la trousse : réparer et réarmer.", true);
            return InteractionResult.CONSUME;
        }
        if ((type.equals("suppressor") || type.equals("airlock")) && from != null && sl.getBlockEntity(from) instanceof ToolLinkable tl) {
            String r = tl.toolLink(sl, pos);
            if (r != null) { msg(sp, r, true); return InteractionResult.CONSUME; }
        }
        if (be instanceof ToolLinkable tl && !(be instanceof PowerNode && "panel".equals(type))) {
            setSel(stack, tl instanceof fr.wecraft.rebirth.fire.FireSuppressorBlockEntity ? "suppressor" : "airlock", pos);   // « airlock » = toute liaison générique (sas, interrupteur)
            msg(sp, tl.toolHint(), true);
            return InteractionResult.CONSUME;
        }
        if (be instanceof PowerNode || st.is(PowerGrid.APPLIANCES)) {
            g.register(sl, pos);
            var sv = g.served(sl, pos);
            String feeder = g.linkOf(sl, pos);
            msg(sp, (g.isOn(sl, pos) ? "Allumé" : "Éteint") + " · " + (sv == null ? "en attente du calcul" : sv.fraction() > 0.5 ? "sous tension, " + PowerGrid.fmt(sv.demand()) : "hors tension")
                    + (feeder == null ? "" : feeder.startsWith("deck:") ? " · compteur du pont " + feeder.substring(5) : " · compteur de la pièce")
                    + (sv != null && sv.vital() ? " · survie" : ""), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && !sel(st).isEmpty()) {
            setSel(st, null, BlockPos.ZERO);
            if (!level.isClientSide) player.displayClientMessage(Component.literal("Sélection annulée.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
        return InteractionResultHolder.pass(st);
    }

    private static void msg(ServerPlayer p, String s, boolean ok) {
        p.displayClientMessage(Component.literal(s).withStyle(ok ? ChatFormatting.AQUA : ChatFormatting.RED), true);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Clic droit sur un appareil : son état électrique (le raccordement est automatique).").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Diffuseur → tuyau ; panneau de sas → portes et bouches.").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Accroupi + clic droit : réparer un panneau ou une machine en panne · poser la trousse.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
