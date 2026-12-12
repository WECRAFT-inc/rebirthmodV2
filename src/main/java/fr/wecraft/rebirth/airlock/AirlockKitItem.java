package fr.wecraft.rebirth.airlock;

import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Kit de sas préfabriqué. Clic sur un mur, un sol ou un plafond : le sas se construit derrière (la couche cliquée
 * devient sa paroi d'entrée). Accroupi + clic dans le vide : réglage de la taille et de la forme. On ajoute ensuite
 * un panneau de sas à l'intérieur et des portes de sas sur les faces qui doivent s'ouvrir.
 */
public class AirlockKitItem extends Item {
    /** Tailles intérieures (largeur × hauteur × profondeur). */
    public enum Preset {
        HUMAN("humain", 3, 3, 3), DRONE("drone", 5, 4, 5), SHIP("vaisseau", 13, 8, 17);

        public final String label;
        public final int w, h, d;

        Preset(String label, int w, int h, int d) { this.label = label; this.w = w; this.h = h; this.d = d; }
    }

    public static final int MAX_W = 24, MAX_H = 16, MAX_D = 32;

    public final Preset preset;

    public AirlockKitItem(Preset preset, Properties p) {
        super(p);
        this.preset = preset;
    }

    /** Taille et forme réglées sur l'objet : {w, h, d, forme}. */
    public static int[] dims(ItemStack st) {
        Preset pr = st.getItem() instanceof AirlockKitItem k ? k.preset : Preset.HUMAN;
        CompoundTag t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!t.contains("w")) return new int[]{pr.w, pr.h, pr.d, 0};
        return new int[]{clamp(t.getInt("w"), 1, MAX_W), clamp(t.getInt("h"), 2, MAX_H), clamp(t.getInt("d"), 1, MAX_D), Math.floorMod(t.getInt("shape"), AirlockShape.values().length)};
    }

    public static void setDims(ItemStack st, int w, int h, int d, int shape) {
        CompoundTag t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        t.putInt("w", clamp(w, 1, MAX_W)); t.putInt("h", clamp(h, 2, MAX_H)); t.putInt("d", clamp(d, 1, MAX_D));
        t.putInt("shape", Math.floorMod(shape, AirlockShape.values().length));
        st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    static int clamp(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }

    public static AirlockGeo geo(ItemStack st, BlockPos clicked, Direction face, Player p) {
        int[] d = dims(st);
        return AirlockGeo.place(clicked, face, p, d[0], d[1], d[2], AirlockShape.byIndex(d[3]));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(st);
        if (level.isClientSide) fr.wecraft.rebirth.client.ClientAirlock.openKit(hand);
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (p == null) return InteractionResult.PASS;
        if (p.isShiftKeyDown()) {
            if (ctx.getLevel().isClientSide) fr.wecraft.rebirth.client.ClientAirlock.openKit(ctx.getHand());
            return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
        }
        if (!(ctx.getLevel() instanceof ServerLevel l) || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        AirlockGeo g = geo(ctx.getItemInHand(), ctx.getClickedPos(), ctx.getClickedFace(), p);
        String err = build(l, g, sp.isCreative());
        if (err != null) {
            sp.displayClientMessage(Component.literal(err).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!sp.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        sp.displayClientMessage(Component.literal("Sas " + g.w() + "×" + g.h() + "×" + g.d() + " construit. Ajoutez un panneau de sas à l'intérieur, puis cliquez les parois à ouvrir avec une porte de sas.")
                .withStyle(ChatFormatting.AQUA), false);
        return InteractionResult.CONSUME;
    }

    /** Vrai pour les blocs de structure d'un sas. */
    public static boolean isStructure(BlockState s) {
        return s.is(ModBlocks.AIRLOCK_HULL.get()) || s.is(ModBlocks.AIRLOCK_FRAME.get()) || s.is(ModBlocks.AIRLOCK_FLOOR.get())
                || s.is(ModBlocks.AIRLOCK_LIGHT.get()) || s.is(ModBlocks.AIRLOCK_PLATFORM.get()) || s.is(ModBlocks.AIRLOCK_CORE.get());
    }

    /**
     * Construit le sas. La paroi d'entrée remplace ce qu'il y avait (sauf les appareils) ; le reste du volume doit
     * être libre. Renvoie un message d'erreur, ou null.
     */
    @Nullable
    public static String build(ServerLevel l, AirlockGeo g, boolean creative) {
        int blocked = 0;
        BlockPos first = null;
        for (int k = 0; k < g.D(); k++) for (int j = 0; j < g.H(); j++) for (int i = 0; i < g.W(); i++) {
            BlockPos q = g.cell(i, j, k);
            BlockState s = l.getBlockState(q);
            if (!l.isInWorldBounds(q)) return "Le sas sort du monde.";
            if (l.getBlockEntity(q) != null) return "Un appareil gêne en " + q.toShortString() + ".";
            boolean free = s.isAir() || s.canBeReplaced() || k == 0;
            if (!free) { blocked++; if (first == null) first = q; }
        }
        if (blocked > 0) return "Pas la place : " + blocked + " bloc(s) gênent (premier en " + first.toShortString() + ").";
        BlockState hull = ModBlocks.AIRLOCK_HULL.get().defaultBlockState(), frame = ModBlocks.AIRLOCK_FRAME.get().defaultBlockState(),
                floor = ModBlocks.AIRLOCK_FLOOR.get().defaultBlockState(), light = ModBlocks.AIRLOCK_LIGHT.get().defaultBlockState(),
                air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        boolean upright = g.rise() == Direction.UP;
        for (int k = 0; k < g.D(); k++) for (int j = 0; j < g.H(); j++) for (int i = 0; i < g.W(); i++) {
            BlockPos q = g.cell(i, j, k);
            int edges = (i == 0 || i == g.W() - 1 ? 1 : 0) + (j == 0 || j == g.H() - 1 ? 1 : 0) + (k == 0 || k == g.D() - 1 ? 1 : 0);
            BlockState s;
            if (edges >= 2) s = frame;
            else if (edges == 1) {
                if (upright && j == 0) s = floor;
                else if (j == g.H() - 1 && i == (g.W() - 1) / 2 && k % 3 == 2) s = light;
                else s = hull;
            } else s = g.interior(i, j, k) ? air : hull;
            l.setBlock(q, s, 2 | Block.UPDATE_SUPPRESS_DROPS);
        }
        // Cœur dans le coin bas de la paroi d'entrée (jamais remplacé par une porte).
        BlockPos core = g.cell(0, 0, 0);
        l.setBlock(core, ModBlocks.AIRLOCK_CORE.get().defaultBlockState(), 3);
        if (l.getBlockEntity(core) instanceof AirlockCoreBlockEntity c) c.setup(g);
        // Mise à jour de l'étanchéité une fois tout posé.
        for (int k = 0; k < g.D(); k++) for (int j = 0; j < g.H(); j++) for (int i = 0; i < g.W(); i++) {
            BlockPos q = g.cell(i, j, k);
            l.sendBlockUpdated(q, air, l.getBlockState(q), 3);
            if (i == 0 || j == 0 || k == 0 || i == g.W() - 1 || j == g.H() - 1 || k == g.D() - 1) l.updateNeighborsAt(q, l.getBlockState(q).getBlock());
        }
        fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).markAllDirty();
        l.playSound(null, g.cell(g.W() / 2, 1, 1), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8f, 0.6f);
        return null;
    }

    @Override
    public Component getName(ItemStack st) {
        int[] d = dims(st);
        return Component.translatable("item.rebirth.airlock_kit", preset.label, d[0], d[1], d[2]);
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        int[] d = dims(st);
        tip.add(Component.literal("Intérieur " + d[0] + "×" + d[1] + "×" + d[2] + " · section " + AirlockShape.byIndex(d[3]).label.toLowerCase()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Clic sur un mur : construit le sas derrière.").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Accroupi + clic : taille et forme.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
