package fr.wecraft.rebirth.zone;

import java.util.List;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.staff.Staff;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Super baguette (staff) : deux coins choisis de loin, et plus rien ne s'y casse hors du mode créatif, pas même au découpeur d'ingénieur. */
public class BaguetteItem extends Item {
    public BaguetteItem(Properties p) { super(p); }

    /** Client → serveur. quoi : 0 coin choisi, 1 protéger la sélection, 2 retirer la zone visée. */
    public record Geste(int quoi, BlockPos a, BlockPos b) implements CustomPacketPayload {
        public static final Type<Geste> TYPE = new Type<>(RebirthMod.id("zone_wand"));
        public static final StreamCodec<ByteBuf, Geste> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Geste::quoi, BlockPos.STREAM_CODEC, Geste::a, BlockPos.STREAM_CODEC, Geste::b, Geste::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static void dire(ServerPlayer p, String s, ChatFormatting c) { p.displayClientMessage(Component.literal(s).withStyle(c), true); }

    public static void geste(ServerPlayer p, Geste g) {
        if (!(p.getMainHandItem().getItem() instanceof BaguetteItem)) return;
        if (!Staff.can(p, "zones")) { dire(p, "Baguette réservée au staff.", ChatFormatting.RED); return; }
        Level l = p.level(); BlockPos a = BlockPos.min(g.a(), g.b()), b = BlockPos.max(g.a(), g.b()); int x = b.getX() - a.getX() + 1, y = b.getY() - a.getY() + 1, z = b.getZ() - a.getZ() + 1;
        switch (g.quoi()) {
            case 0 -> { dire(p, x == 1 && y == 1 && z == 1 ? "Coin en " + a.toShortString() + ". Choisissez l'autre." : x + " × " + y + " × " + z + " blocs. Accroupi + clic droit : protéger.", ChatFormatting.AQUA); p.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4f, 1.5f); }
            case 1 -> { Protected.Zone q = Protected.get(p.server).add(l, a, b, "", true); dire(p, q.name() + " : " + q.size() + " blocs incassables hors du mode créatif.", ChatFormatting.GREEN); l.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5f, 1.6f); }
            default -> {
                Protected.Zone q = Protected.zoneTotale(l, g.a()); if (q == null) q = Protected.zone(l, g.a());
                if (q == null) { dire(p, "Aucune zone ici. Clic gauche : un coin ; clic droit : l'autre.", ChatFormatting.GRAY); return; }
                Protected.get(p.server).remove(q.id()); dire(p, "« " + q.name() + " » retirée : ses blocs redeviennent cassables.", ChatFormatting.GOLD); l.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5f, 1.6f);
            }
        }
    }

    @Override public boolean canAttackBlock(BlockState s, Level l, BlockPos p, Player j) { return false; }
    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Outil du staff · protection totale").withStyle(ChatFormatting.LIGHT_PURPLE));
        l.add(Component.literal("Clic gauche : un coin. Clic droit : l'autre, jusqu'à 256 blocs.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Accroupi + clic droit : protéger ; sans sélection, retirer la zone visée.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Hors du mode créatif, rien ne s'y casse, même au découpeur.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
