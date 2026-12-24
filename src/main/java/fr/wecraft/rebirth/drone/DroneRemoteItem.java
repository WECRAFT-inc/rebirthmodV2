package fr.wecraft.rebirth.drone;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Télécommande : liée à un drone d'un clic dessus, elle en prend ensuite les commandes et la caméra. */
public class DroneRemoteItem extends Item {
    public DroneRemoteItem(Properties p) { super(p); }

    static String code(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString("drone"); }

    static void link(ItemStack s, DroneEntity d) {
        CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        t.putString("drone", d.code());
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer p) {
            String c = code(s), err = c.isEmpty() ? "Télécommande non liée : cliquez d'abord sur un drone." : DronePilots.start(p, c);
            if (err != null) p.displayClientMessage(Component.literal(err).withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override public boolean isFoil(ItemStack s) { return !code(s).isEmpty(); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
        String c = code(s);
        l.add(Component.literal(c.isEmpty() ? "Non liée · clic droit sur un drone" : "Liée au drone " + c).withStyle(ChatFormatting.AQUA));
        l.add(Component.literal("Clic droit : piloter (portée " + DroneEntity.RANGE + " blocs). Échap : rendre la main.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
