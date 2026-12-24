package fr.wecraft.rebirth.nav;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.phys.Vec3;

/**
 * Balise de détresse : posée à découvert, elle apparaît sur la carte de la console comme une liaison com (« SOS · nom »),
 * prévient la passerelle toutes les cinq minutes et se voit de loin grâce à son feu.
 */
public class DistressBeacon extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("distress_beacon", 1, 2, 1);
    private String id = "", who = "";
    private boolean open;

    public DistressBeacon(BlockPos p, BlockState s) { super(ModBlockEntities.DISTRESS_BEACON.get(), p, s); running = true; }

    @Override public GiantSpec spec() { return SPEC; }
    @Override public String runSound() { return null; }

    public void owner(String n) { who = n; setChanged(); }

    @Override
    protected void serverTick(ServerLevel l) {
        if (ticks % 20 != 0) return;
        BlockPos top = worldPosition.above(2);
        open = l.canSeeSky(top) || l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, top.getX(), top.getZ()) <= top.getY();
        running = open; intensity = open ? 1 : 0;
        if (!open) return;
        if (id.isEmpty()) { id = String.format(Locale.ROOT, "SOS-%04X", l.random.nextInt(0x10000)); setChanged(); }
        Vec3 at = Vec3.atCenterOf(worldPosition);
        Navigation.updateComLink(id, "SOS · " + (who.isEmpty() ? "inconnu" : who), l, at, false);
        l.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 2.2, at.z, 6, 0.02, 1.8, 0.02, 0.01);
        if (ticks % 60 == 0) l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.4f, 1.7f);
        if (ticks % 6000 == 20) {
            String t = "Signal de détresse " + id + (who.isEmpty() ? "" : " de " + who) + " capté " + Navigation.placeName(l) + " (" + worldPosition.getX() + ", " + worldPosition.getZ() + ").";
            MeridianNav.event("DÉTRESSE", t);
            for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) if (p.level() == Navigation.spaceLevel(l.getServer())) {
                p.sendSystemMessage(Component.literal("[Passerelle] ").withStyle(ChatFormatting.AQUA).append(Component.literal(t).withStyle(ChatFormatting.GOLD)));
                p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.MASTER, 0.6f, 1.5f);
            }
        }
    }

    /** Feu à éclats : deux éclairs puis une pause. */
    @Override
    protected void clientTick() {
        super.clientTick();
        int k = ticks % 40;
        animLevel = running && (k < 4 || k >= 8 && k < 12) ? 1 : 0.02f;
    }

    @Override
    public InteractionResult use(Player player) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer p) p.displayClientMessage(Component.literal(open ? "Balise " + id + " : signal émis vers le Meridian." : "Balise muette : il faut le ciel dégagé au-dessus.").withStyle(open ? ChatFormatting.AQUA : ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    @Override protected void info(List<Component> lines) {}

    @Override protected void removed() { super.removed(); if (!id.isEmpty()) { Navigation.removeComLink(id); MeridianNav.changed(); } }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putString("sos", id); t.putString("who", who); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); id = t.getString("sos"); who = t.getString("who"); }
}
