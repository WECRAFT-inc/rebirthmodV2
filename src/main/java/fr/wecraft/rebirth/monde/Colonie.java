package fr.wecraft.rebirth.monde;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Cœur de colonie : une graine faite des quatre essences récoltées en route. Posée sur une planète, elle ouvre un dôme de vingt-quatre
 * blocs où l'on respire et où la loi du monde s'arrête : c'est ainsi que l'équipage dit « ici ».
 */
public class Colonie extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("coeur_colonie", 3, 4, 3);
    public static final int RAYON = 24;
    private record Zone(String nom, long vu) {}
    private static final Map<ResourceKey<Level>, Map<BlockPos, Zone>> ZONES = new HashMap<>();
    private String nom = "";
    private long jour = -1;
    private int gens;

    public Colonie(BlockPos p, BlockState s) { super(ModBlockEntities.COEUR_COLONIE.get(), p, s); }
    @Override public GiantSpec spec() { return SPEC; }
    @Override public double powerDemand() { return 0; }
    @Override public String runSound() { return "giant.hum"; }
    @Override protected float spinSpeed() { return 3f; }

    private static BlockPos zone(ServerLevel l, BlockPos p) {
        Map<BlockPos, Zone> z = ZONES.get(l.dimension()); if (z == null || z.isEmpty()) return null;
        for (var e : z.entrySet()) if (l.getGameTime() - e.getValue().vu() < 80 && e.getKey().distSqr(p) <= RAYON * RAYON) return e.getKey();
        return null;
    }
    /** Vrai sous le dôme d'une colonie : l'air y est bon, la loi du monde n'y entre pas. */
    public static boolean dans(ServerLevel l, BlockPos p) { return zone(l, p) != null; }
    static String nom(ServerLevel l, BlockPos p) { BlockPos z = zone(l, p); return z == null ? "" : ZONES.get(l.dimension()).get(z).nom(); }
    @SubscribeEvent public static void onStop(ServerStoppedEvent e) { ZONES.clear(); }

    @Override
    protected void serverTick(ServerLevel l) {
        if (ticks % 20 != 1) return;
        Mondes.Monde m = Mondes.de(l); running = m != null; intensity = running ? 1 : 0; if (!running) return;
        if (nom.isEmpty()) nom = "Colonie de " + m.planete;
        if (jour < 0) { jour = l.getServer().overworld().getDayTime() / 24000 + 1; setChanged(); annoncer(l, m); }
        ZONES.computeIfAbsent(l.dimension(), k -> new HashMap<>()).put(worldPosition.immutable(), new Zone(nom, l.getGameTime()));
        gens = (int) l.players().stream().filter(p -> !p.isSpectator() && p.blockPosition().distSqr(worldPosition) <= RAYON * RAYON).count();
        // la limite du dôme : un cercle de lueurs au sol, vu de près
        for (ServerPlayer p : l.players()) { double d = Math.sqrt(p.blockPosition().distSqr(worldPosition)); if (Math.abs(d - RAYON) < 9) for (int i = 0; i < 10; i++) { double a = Math.atan2(p.getZ() - worldPosition.getZ() - 0.5, p.getX() - worldPosition.getX() - 0.5) + (l.random.nextDouble() - 0.5) * 0.9, x = worldPosition.getX() + 0.5 + Math.cos(a) * RAYON, z = worldPosition.getZ() + 0.5 + Math.sin(a) * RAYON; l.sendParticles(p, ParticleTypes.END_ROD, true, x, p.getY() + 0.2 + l.random.nextDouble() * 2.4, z, 1, 0, 0, 0, 0.004); } }
    }

    private void annoncer(ServerLevel l, Mondes.Monde m) {
        for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(20, 120, 40)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(m.planete + " · jour " + jour).withStyle(ChatFormatting.AQUA))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(nom).withStyle(ChatFormatting.WHITE)));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8f, 0.8f);
        }
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get(); if (svc != null && svc.link() != null) svc.link().event("Colonie", nom + " est fondée sur " + m.planete + ".", "ok");
        l.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 3, worldPosition.getZ() + 0.5, 300, 6, 3, 6, 0.12);
    }

    @Override
    public InteractionResult use(Player p) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack h = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (h.is(Items.NAME_TAG) && h.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) { nom = h.getHoverName().getString(); h.consume(1, p); setChanged(); p.sendSystemMessage(Component.literal("La colonie s'appelle désormais " + nom + ".").withStyle(ChatFormatting.AQUA)); return InteractionResult.CONSUME; }
        return super.use(p);
    }
    @Override
    protected void info(List<Component> l) {
        if (!running) { l.add(Component.literal("La graine dort. Posez-la sur une planète : elle ne s'ouvre pas à bord.").withStyle(ChatFormatting.GRAY)); return; }
        l.add(Component.literal(nom + " · fondée le jour " + jour + " · " + gens + (gens > 1 ? " habitants présents" : " habitant présent")));
        l.add(Component.literal("Dôme de " + RAYON + " blocs : l'air y est bon, la loi du monde s'arrête à sa limite.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Une étiquette nommée lui donne un nom.").withStyle(ChatFormatting.DARK_GRAY));
    }
    @Override protected void removed() { super.removed(); if (level != null) { var z = ZONES.get(level.dimension()); if (z != null) z.remove(worldPosition); } }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putString("nom", nom); t.putLong("jour", jour); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); nom = t.getString("nom"); jour = t.contains("jour") ? t.getLong("jour") : -1; }
}
