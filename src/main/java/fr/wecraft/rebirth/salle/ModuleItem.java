package fr.wecraft.rebirth.salle;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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

/** Module préfabriqué : une salle entière avec sa machine. Clic sur un mur : elle se monte derrière ; clic au sol : devant soi. Accroupi : avec ou sans ses murs. */
public class ModuleItem extends Item {
    public final String salle;
    public ModuleItem(String salle, Properties p) { super(p); this.salle = salle; }

    public static boolean nue(ItemStack st) { return st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean("nue"); }
    private static void nue(ItemStack st, boolean v) { CompoundTag t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); t.putBoolean("nue", v); st.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); }

    /** Emplacement visé : derrière le mur cliqué, à hauteur des pieds ; ou, sur un sol, dans la direction du regard. */
    public static Salle.Lieu lieu(BlockPos clic, Direction face, Player p, Salle s) {
        if (s != null && s.clipse && face.getAxis().isHorizontal() && p.level().getBlockState(clic).getBlock() instanceof Habillage.Plaque) return new Salle.Lieu(clipser(p.level(), clic, face), face.getOpposite());
        if (face.getAxis().isHorizontal()) return new Salle.Lieu(new BlockPos(clic.getX(), p.blockPosition().getY(), clic.getZ()), face.getOpposite());
        return new Salle.Lieu(face == Direction.UP ? clic.above() : clic.below(3), p.getDirection());
    }

    /** Mur d'un module déjà posé : la suite se pose à la hauteur de son plancher, et au milieu du mur s'il n'est pas trop long. */
    private static BlockPos clipser(Level l, BlockPos clic, Direction face) {
        BlockPos b = clic; for (int i = 0; i < 24 && l.getBlockState(b.below()).getBlock() instanceof Habillage.Plaque; i++) b = b.below(); BlockPos sol = b.above(); Direction d = face.getClockWise(); int n = 0, m = 0;
        while (n < 24 && l.getBlockState(sol.relative(d, n + 1)).getBlock() instanceof Habillage.Plaque) n++; while (m < 24 && l.getBlockState(sol.relative(d, -m - 1)).getBlock() instanceof Habillage.Plaque) m++;
        return n + m + 1 <= 15 ? sol.relative(d, Math.floorDiv(n - m, 2)) : sol;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        if (!p.isShiftKeyDown()) return InteractionResultHolder.pass(st);
        if (!l.isClientSide) { nue(st, !nue(st)); p.displayClientMessage(Component.literal(nue(st) ? "Équipement seul : ni murs, ni plancher, ni plafond." : "Salle complète, murs compris.").withStyle(ChatFormatting.AQUA), true); l.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1.4f); }
        return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }
    /** Vrai si une autre salle préfabriquée tient déjà la place (deux salles peuvent partager une paroi). */
    public static boolean occupe(ServerLevel l, Salle s, Salle.Lieu g) { for (Chantiers.Pose q : Chantiers.de(l).poses()) if (q.salle.boite(q.lieu).deflate(1).intersects(s.boite(g).deflate(1))) return true; return false; }
    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer(); if (p == null) return InteractionResult.PASS;
        if (p.isShiftKeyDown()) return use(c.getLevel(), p, c.getHand()).getResult();
        if (!(c.getLevel() instanceof ServerLevel l) || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        Salle s = Salle.de(salle); if (s == null) return InteractionResult.FAIL;
        ItemStack st = c.getItemInHand(); boolean nue = nue(st); Salle.Lieu g = lieu(c.getClickedPos(), c.getClickedFace(), p, s);
        BlockPos b = Chantiers.gene(l, s, g, nue, sp.isCreative());
        if (b != null) { sp.displayClientMessage(Component.literal("Pas la place : il faut " + s.largeur + " × " + s.hauteur() + " × " + s.profondeur + " blocs libres. Première gêne en " + b.toShortString() + ".").withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }
        if (occupe(l, s, g)) { sp.displayClientMessage(Component.literal("Une autre salle préfabriquée occupe cette place.").withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }
        Chantiers.de(l).commencer(l, s, g, nue, sp.getGameProfile().getName(), sp.getUUID());
        if (!sp.getAbilities().instabuild) st.shrink(1);
        sp.displayClientMessage(Component.literal(s.nom + " : montage en cours…").withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }
    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> t, TooltipFlag f) {
        Salle s = Salle.de(salle); if (s == null) return;
        t.add(Component.literal(s.texte).withStyle(ChatFormatting.GRAY));
        t.add(Component.literal(s.largeur + " × " + s.hauteur() + " × " + s.profondeur + " blocs (largeur, hauteur, profondeur)" + (nue(st) ? " · équipement seul" : "")).withStyle(ChatFormatting.DARK_AQUA));
        t.add(Component.literal(s.clipse ? "Clic sur le mur d'un module : la suite se clipse au milieu. Clic au sol : devant soi." : "Clic sur un mur : la salle se monte derrière.").withStyle(ChatFormatting.DARK_GRAY));
        t.add(Component.literal("Accroupi + clic : avec ou sans les murs.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
