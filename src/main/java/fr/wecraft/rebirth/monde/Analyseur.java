package fr.wecraft.rebirth.monde;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.nav.NavCatalog;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Analyseur de terrain : posé sur un monde, il fore le sol, goûte l'air, puis dit ce qu'il en coûterait de vivre là. Avant lui, personne ne
 * le sait : de loin, on ne lit d'un monde que sa gravité, sa température et les gaz de son ciel. Son relevé profite à tout l'équipage.
 */
public class Analyseur extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("analyseur_terrain", 3, 4, 3);
    /** Durée d'un relevé (ticks) : le forage d'abord, l'air ensuite. */
    public static final int DUREE = 1500, FORAGE = 1050;
    private int avance;
    private String air = "", par = "";

    public Analyseur(BlockPos p, BlockState s) { super(ModBlockEntities.ANALYSEUR_TERRAIN.get(), p, s); }
    @Override public GiantSpec spec() { return SPEC; }
    @Override public double powerDemand() { return 0; }
    @Override public String runSound() { return "giant.hum"; }
    @Override protected float spinSpeed() { return avance >= DUREE ? 0.6f : 2.2f; }

    public int avance() { return avance; }
    public boolean fini() { return avance >= DUREE; }
    public String air() { return air; }
    /** Mètres forés. */
    public double fond() { return 24.0 * Math.min(1, avance / (double) FORAGE); }
    /** Captures de contrôle : un relevé déjà rendu, ou à mi-chemin. */
    public void montrer(int a, String gaz) { avance = a; air = gaz; running = true; intensity = a >= DUREE ? 0.2f : 1; }

    private static String gaz(NavCatalog.Env e) {
        if (e == null || e.atm.isEmpty()) return "aucun"; double s = 0; for (Double v : e.atm.values()) s += v == null ? 0 : v; if (s < 0.05) return "traces";
        StringBuilder b = new StringBuilder(); double t = s; e.atm.entrySet().stream().filter(q -> q.getValue() != null && q.getValue() / t > 0.004).sorted((x, y) -> Double.compare(y.getValue(), x.getValue())).limit(4).forEach(q -> b.append(b.isEmpty() ? "" : "  ").append(q.getKey()).append(' ').append(String.format(Locale.FRANCE, q.getValue() / t < 0.01 ? "%.1f" : "%.0f", q.getValue() / t * 100)).append(" %"));
        return b.append(String.format(Locale.FRANCE, "  ·  %.0f kPa", s)).toString();
    }

    @Override
    protected void serverTick(ServerLevel l) {
        Mondes.Monde m = Mondes.de(l); if (m == null) { running = false; intensity = 0; if (avance != 0) { avance = 0; setChanged(); } return; }
        running = true; if (fini()) { intensity = 0.2f; return; }
        if (avance == 0) { var q = Navigation.catalog().planetForDimension(l.dimension().location().toString()); air = gaz(q == null ? null : q.env); if (Navigation.analyse(m.id)) { avance = DUREE; sync(l); return; } }
        avance++; intensity = 1; BlockPos c = at(0, 0, -1);
        if (avance < FORAGE) {   // la tarière mord : terre projetée, grondement
            BlockState sol = l.getBlockState(c.below()); if (avance % 3 == 0 && !sol.isAir()) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sol), c.getX() + 0.5, c.getY() + 0.15, c.getZ() + 0.5, 5, 0.22, 0.05, 0.22, 0.12);
            if (avance % 9 == 0) l.playSound(null, c, sol.isAir() ? SoundEvents.GRINDSTONE_USE : sol.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.55f, 0.5f + 0.1f * l.random.nextFloat());
            if (avance % 34 == 0) l.playSound(null, c, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.35f, 0.55f);
        } else {   // puis la tourelle aspire
            BlockPos t = at(-1, 2, -1); if (avance % 4 == 0) l.sendParticles(ParticleTypes.SMALL_GUST, t.getX() + 0.5, t.getY() + 0.2, t.getZ() + 0.5, 1, 0.5, 0.3, 0.5, 0);
            if (avance % 40 == 0) l.playSound(null, t, SoundEvents.BREEZE_INHALE, SoundSource.BLOCKS, 0.5f, 0.7f);
        }
        if (avance % 10 == 0) sync(l);
        if (fini()) conclure(l, m);
    }
    private void sync(ServerLevel l) { setChanged(); l.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS); }

    private void conclure(ServerLevel l, Mondes.Monde m) {
        boolean neuf = !Navigation.analyse(m.id); Player p = l.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, 64, false); par = p == null ? "l'équipage" : fr.wecraft.rebirth.identity.Identity.shipName((ServerPlayer) p);
        Navigation.analyser(m.id, par); sync(l); l.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.8f, 1.25f); if (!neuf) return;
        fr.wecraft.rebirth.comms.Comms.depuis(l, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), Component.literal("Relevé de terrain : " + m.planete + ". ").withStyle(ChatFormatting.AQUA).append(Component.literal("Habitabilité " + m.note + " sur 5. " + m.habitable + " Sa page est écrite dans le carnet d'exploration.").withStyle(ChatFormatting.GRAY)));
        for (ServerPlayer q : l.players()) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(q, new MondePayloads.Arrivee(m.id, true, true));
        var s = fr.wecraft.rebirth.meridian.MeridianService.get(); if (s != null && s.link() != null) s.link().event("Relevé de terrain", m.planete + " : habitabilité " + m.note + " sur 5, analysé par " + par + ".", "nav");
    }

    @Override
    public InteractionResult use(Player p) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS; Mondes.Monde m = Mondes.de(level);
        if (fini() && m != null && p instanceof ServerPlayer sp && Navigation.currentSystem() != null && Navigation.currentSystem().planets.stream().anyMatch(q -> q.id.equals(m.id))) { fr.wecraft.rebirth.nav.PlanetSheets.open(sp, m.id); return InteractionResult.CONSUME; }
        return super.use(p);
    }
    @Override
    protected void info(List<Component> l) {
        Mondes.Monde m = level == null ? null : Mondes.de(level);
        if (m == null) { l.add(Component.literal("À poser sur le sol d'une planète : il n'y a rien à forer ici.").withStyle(ChatFormatting.GRAY)); return; }
        if (!fini()) { l.add(Component.literal(avance < FORAGE ? String.format(Locale.FRANCE, "Forage : %.1f m sur 24.", fond()) : "Sol lu. Analyse de l'air en cours.")); l.add(Component.literal("Encore " + Math.max(1, (DUREE - avance) / 20) + " s.").withStyle(ChatFormatting.GRAY)); return; }
        l.add(Component.literal(m.planete + " · habitabilité " + m.note + " sur 5")); l.add(Component.literal(m.habitable).withStyle(ChatFormatting.GRAY)); l.add(Component.literal("Abonde : " + m.abonde).withStyle(ChatFormatting.GREEN)); l.add(Component.literal("Manque : " + m.manque).withStyle(ChatFormatting.GOLD)); l.add(Component.literal("Air : " + air).withStyle(ChatFormatting.GRAY));
    }
    @Override protected void saveClient(CompoundTag t) { t.putInt("avance", avance); t.putString("air", air); t.putString("par", par); }
    @Override protected void loadClient(CompoundTag t) { avance = t.getInt("avance"); air = t.getString("air"); par = t.getString("par"); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); saveClient(t); }
}
