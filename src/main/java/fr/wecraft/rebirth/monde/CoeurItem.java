package fr.wecraft.rebirth.monde;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.registry.ModItems;
import fr.wecraft.rebirth.salle.Chantiers;
import fr.wecraft.rebirth.salle.ModuleItem;
import fr.wecraft.rebirth.salle.Salle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/**
 * Le Cœur de colonie en main. Il ne se fabrique pas : l'équipage le reçoit une fois par monde, quand deux officiers ont décrété ce monde
 * apte à la colonisation. Posé là-bas, il monte autour de lui la pièce centrale de la colonie.
 */
public class CoeurItem extends BlockItem {
    public static final String SALLE = "colonie_centre";
    /** Niveau d'accès à partir duquel on décrète un monde, et on ouvre ou ferme une colonie (même seuil côté console : COLONY_LEVEL). */
    public static final int NIVEAU = 3;
    public CoeurItem(Block b, Properties p) { super(b, p); }

    /* ------------------------------------------------------------ décret */

    /** Niveau d'accès d'un joueur à bord ; les organisateurs passent partout. */
    public static int niveau(ServerPlayer p) {
        if (p.isCreative() || p.hasPermissions(2) || fr.wecraft.rebirth.identity.ShipAi.is(p)) return 99;
        UUID id = Identity.shipIdentity(p); var me = id == null ? null : ChipData.person(id.toString());
        return me != null && me.has("level") && me.get("level").isJsonPrimitive() ? me.get("level").getAsInt() : 0;
    }
    /** Enregistre le décret, prévient l'équipage, remet le cœur. Renvoie une erreur, ou null. */
    @Nullable public static String decreter(@Nullable MinecraftServer s, String planete, String par, String pour) {
        Mondes.Monde m = Mondes.MONDES.get(planete); if (m == null || s == null) return "Aucune colonie ne peut se fonder sur ce monde.";
        if (!Navigation.decreter(planete, par, pour)) return m.planete + " est déjà décrétée apte à la colonisation.";
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal(m.planete + " est décrétée apte à la colonisation").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD).append(Component.literal(par.isBlank() ? "." : " par " + par + ".").withStyle(ChatFormatting.GRAY)));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.6f, 1.1f);
        }
        remettre(s, true); return null;
    }
    /** Remet les cœurs en attente : à qui a saisi le second code, sinon au premier officier présent. Personne à bord : il attend. */
    static void remettre(MinecraftServer s, boolean tout) {
        for (var e : Navigation.coeurs().entrySet()) {
            ServerPlayer q = null; List<ServerPlayer> l = s.getPlayerList().getPlayers();
            for (ServerPlayer p : l) { UUID id = Identity.shipIdentity(p); if (e.getValue().equals(p.getUUID().toString()) || id != null && e.getValue().equals(id.toString())) q = p; }
            if (q == null && !tout) for (ServerPlayer p : l) if (!p.isSpectator() && niveau(p) >= NIVEAU) { q = p; break; }
            if (q == null) continue;
            Navigation.coeurRemis(e.getKey()); ItemStack st = ModItems.COEUR_COLONIE.get().getDefaultInstance(); if (!q.getInventory().add(st)) q.drop(st, false);
            Mondes.Monde m = Mondes.MONDES.get(e.getKey());
            q.sendSystemMessage(Component.literal("Le Cœur de colonie vous est confié. Posez-le sur " + (m == null ? "le monde décrété" : m.planete) + " : il y bâtira la pièce centrale.").withStyle(ChatFormatting.GOLD));
        }
    }

    /* ------------------------------------------------------------ pose */

    /** Où la pièce centrale se monterait : le cœur sur la case visée, l'entrée derrière le joueur. */
    @Nullable public static Salle.Lieu lieu(BlockPos clic, Direction face, Player p) {
        Salle s = Salle.de(SALLE); if (s == null || s.machines.isEmpty()) return null; Salle.Machine m = s.machines.get(0); Direction d = p.getDirection();
        return new Salle.Lieu(clic.relative(face == Direction.DOWN ? Direction.UP : face).relative(d, -m.p()).below(m.y()), d);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player j = c.getPlayer(); if (j == null || j.isCreative() && j.isShiftKeyDown()) return super.useOn(c);
        if (!(c.getLevel() instanceof ServerLevel l) || !(j instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        Mondes.Monde m = Mondes.de(l); boolean libre = p.isCreative();
        if (m == null && !libre) return non(p, "Le Cœur ne s'ouvre qu'à la surface d'une planète.");
        if (!libre && !Navigation.decrets().containsKey(m.id)) return non(p, m.planete + " n'est pas décrétée apte à la colonisation : il y faut les codes de deux officiers de niveau " + NIVEAU + " ou plus.");
        Salle s = Salle.de(SALLE); Salle.Lieu g = lieu(c.getClickedPos(), c.getClickedFace(), p); if (s == null || g == null) return InteractionResult.FAIL; Chantiers ch = Chantiers.de(l);
        // pièce déjà montée, cœur retiré : il reprend sa place
        Chantiers.Pose q = ch.a(c.getClickedPos().relative(c.getClickedFace())); Salle.Machine k = s.machines.get(0);
        if (q != null && q.salle == s) {
            BlockPos o = q.lieu.at(k.x(), k.y(), k.p()); for (BlockPos b : s.cases(q.lieu, k)) if (!l.getBlockState(b).isAir()) return non(p, "La place du cœur n'est pas libre, au centre de la pièce.");
            k.bloc().poser(l, o, s.facade(q.lieu, k)); c.getItemInHand().consume(1, p); return InteractionResult.CONSUME;
        }
        BlockPos b = Chantiers.gene(l, s, g, false, libre); if (b != null) return non(p, "Pas la place : il faut " + s.largeur + " × " + s.hauteur() + " × " + s.profondeur + " blocs de terrain naturel. Première gêne en " + b.toShortString() + ".");
        if (ModuleItem.occupe(l, s, g)) return non(p, "Une autre salle préfabriquée occupe cette place.");
        ch.eclore(l, s, g, p.getGameProfile().getName(), p.getUUID()); c.getItemInHand().consume(1, p);
        p.displayClientMessage(Component.literal("Le Cœur s'ouvre.").withStyle(ChatFormatting.AQUA), true); return InteractionResult.CONSUME;
    }
    private static InteractionResult non(ServerPlayer p, String s) { p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("Remis quand deux officiers décrètent un monde apte à la colonisation.").withStyle(ChatFormatting.GRAY));
        t.add(Component.literal("Posé là-bas, il monte la pièce centrale autour de lui.").withStyle(ChatFormatting.GRAY));
        t.add(Component.literal("Ne se fabrique pas.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
