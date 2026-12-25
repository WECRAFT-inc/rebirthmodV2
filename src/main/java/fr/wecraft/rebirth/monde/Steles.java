package fr.wecraft.rebirth.monde;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cristaux mémoire de Kepler-186 f : la pierre allume ses quatre côtés dans un ordre, on les touche dans le même ordre. Quatre manches
 * de trois à six signes ouvrent la cache ; une erreur réveille deux gardiens et referme le cristal une minute.
 */
final class Steles {
    private Steles() {}
    private static final class Partie { int[] suite; int manche, rang; long lit, ferme, vu; }
    private static final Map<BlockPos, Partie> PARTIES = new HashMap<>();
    private static final Direction[] COTES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int[] NOTES = {0, 4, 7, 12};
    static void clear() { PARTIES.clear(); }

    interface Affiche { void show(String titre, double v, String texte, int c); }

    static void jauge(ServerPlayer p, ServerLevel l, Affiche a) {
        Partie q = null; double d = 100;
        for (var e : PARTIES.entrySet()) { double k = e.getKey().distSqr(p.blockPosition()); if (k < d && l.getGameTime() - e.getValue().vu < 1200) { d = k; q = e.getValue(); } }
        long t = l.getGameTime();
        if (q == null) a.show("Cristaux mémoire", 0, "Touchez un cristal mémoire pour l'éveiller", Lois.CALME);
        else if (q.manche >= 4) a.show("Cristal ouvert", 1, "Il se refermera dans vingt minutes", Lois.BON);
        else if (t < q.ferme) a.show("Cristal fermé", (q.ferme - t) / 1200.0, "Mauvais ordre. Éloignez les gardiens", Lois.DANGER);
        else a.show("Manche " + (q.manche + 1) + " sur 4", q.rang / (double) (q.manche + 3), t < q.lit ? "Regardez l'ordre des faces" : "À vous : " + (q.manche + 3 - q.rang) + " à toucher", t < q.lit ? Lois.VIF : Lois.BON);
    }

    static void toucher(ServerPlayer p, BlockPos b, BlockState s, Direction f) {
        ServerLevel l = p.serverLevel(); long t = l.getGameTime();
        Partie q = PARTIES.get(b);
        if (s.getValue(MondeBloc.ACTIF)) { Lois.info(p, "Le cristal est ouvert, il a déjà donné."); return; }
        if (q == null || q.manche >= 4 || t - q.vu > 1200) { q = new Partie(); PARTIES.put(b.immutable(), q); q.vu = t; tirer(l, q); montrer(l, b, q, 20); return; }
        q.vu = t;
        if (t < q.ferme) { Lois.info(p, "Le cristal reste muet."); return; }
        if (t < q.lit) return;
        int k = -1; for (int i = 0; i < 4; i++) if (COTES[i] == f) k = i;
        if (k < 0) { Lois.info(p, "Touchez l'un des quatre côtés."); return; }
        signe(l, b, k);
        if (k != q.suite[q.rang]) {
            q.ferme = t + 1200; q.manche = 0; q.rang = 0; tirer(l, q);
            l.playSound(null, b, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.BLOCKS, 0.7f, 0.6f);
            Bete.appeler(l, "gardien_de_stele", p, 2, 6, 1200);
            Lois.info(p, "Mauvaise face : deux gardiens se lèvent.");
            return;
        }
        if (++q.rang < q.manche + 3) return;
        q.rang = 0; q.manche++;
        if (q.manche < 4) { tirer(l, q); montrer(l, b, q, 24); return; }
        l.setBlock(b, s.setValue(MondeBloc.ACTIF, true), 3); l.scheduleTick(b, s.getBlock(), 24000);
        l.playSound(null, b, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.2f, 0.7f); l.playSound(null, b, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.7f, 0.9f);
        l.sendParticles(ParticleTypes.END_ROD, b.getX() + 0.5, b.getY() + 1.2, b.getZ() + 0.5, 60, 0.3, 0.5, 0.3, 0.08);
        for (ItemStack st : butin(l)) Block.popResource(l, b.above(), st);
        Lois.info(p, "Le cristal se fend et s'ouvre.");
    }

    private static void tirer(ServerLevel l, Partie q) { q.suite = new int[6]; int last = -1; for (int i = 0; i < 6; i++) { int k; do k = l.random.nextInt(4); while (k == last && l.random.nextInt(3) > 0); q.suite[i] = last = k; } }
    private static void montrer(ServerLevel l, BlockPos b, Partie q, int delai) {
        int n = q.manche + 3, pas = 16 - q.manche * 2;
        q.lit = l.getGameTime() + delai + (long) n * pas;
        for (int i = 0; i < n; i++) { int k = q.suite[i]; Lois.plusTard(l, delai + i * pas, () -> signe(l, b, k)); }
    }
    /** Une face s'allume et sonne. */
    private static void signe(ServerLevel l, BlockPos b, int k) {
        l.playSound(null, b, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2f, (float) Math.pow(2, (NOTES[k] - 8) / 12.0));
        PacketDistributor.sendToPlayersNear(l, null, b.getX(), b.getY(), b.getZ(), 40, new MondePayloads.Signal("stele", b, COTES[k].get3DDataValue()));
    }
    private static java.util.List<ItemStack> butin(ServerLevel l) {
        var o = new java.util.ArrayList<ItemStack>(); var r = l.random;
        o.add(new ItemStack(Mondes.bloc("monolithe"), 4 + r.nextInt(5)));
        ItemStack[] tas = {new ItemStack(Items.DIAMOND, 2 + r.nextInt(3)), new ItemStack(Items.NETHERITE_SCRAP, 1 + r.nextInt(2)), new ItemStack(Items.GOLD_INGOT, 8 + r.nextInt(9)), new ItemStack(Items.EMERALD, 4 + r.nextInt(6)), new ItemStack(Items.ENDER_PEARL, 2 + r.nextInt(3)), new ItemStack(Mondes.bloc("cristal_chronal")), new ItemStack(Items.AMETHYST_SHARD, 12)};
        for (int i = 0; i < 3; i++) o.add(tas[r.nextInt(tas.length)].copy());
        return o;
    }
}
