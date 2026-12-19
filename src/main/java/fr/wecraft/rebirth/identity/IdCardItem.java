package fr.wecraft.rebirth.identity;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Carte d'identité du registre de bord. Clic droit : la regarder (photo, nom, numéro, signalement). */
public class IdCardItem extends Item {
    public IdCardItem(Properties p) { super(p.stacksTo(1)); }

    public static CompoundTag data(ItemStack st) {
        CustomData d = st.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    @Override
    public Component getName(ItemStack st) {
        CompoundTag t = data(st);
        return t.contains("first") ? Component.literal("Carte d'identité — " + t.getString("first") + " " + t.getString("last")) : super.getName(st);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (level.isClientSide) Client.open(data(st));
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    /** Fonction (métier attribué dans la console) tenue à jour sur la carte du titulaire. */
    @Override
    public void inventoryTick(ItemStack st, Level level, net.minecraft.world.entity.Entity e, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 100 != 0) return;
        CompoundTag t = data(st);
        if (!t.hasUUID("owner")) return;
        java.util.UUID ship = e instanceof net.minecraft.server.level.ServerPlayer sp && sp.getUUID().equals(t.getUUID("owner"))
                ? fr.wecraft.rebirth.identity.Identity.shipIdentity(sp) : null;
        if (ship == null) return;
        var me = fr.wecraft.rebirth.chip.ChipData.person(ship.toString());
        String job = fr.wecraft.rebirth.chip.ChipData.str(me, "job", "");
        if (!job.equals(t.getString("job"))) {
            t.putString("job", job);
            st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        }
    }

    private static final class Client {
        static void open(CompoundTag t) { net.minecraft.client.Minecraft.getInstance().setScreen(new fr.wecraft.rebirth.client.identity.IdCardScreen(t)); }
    }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext c, List<Component> tip, TooltipFlag f) {
        CompoundTag t = data(st);
        if (!t.contains("number")) { tip.add(Component.literal("Vierge.").withStyle(ChatFormatting.DARK_GRAY)); return; }
        tip.add(Component.literal("N° " + t.getInt("number") + " · " + ("F".equals(t.getString("sex")) ? "F" : "H") + " · " + t.getInt("age") + " ans").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal(String.format(java.util.Locale.FRANCE, "%.2f m · %s", t.getInt("height") / 100.0, new String[]{"mince", "moyenne", "forte"}[Math.max(0, Math.min(2, t.getInt("build")))])).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Clic droit : regarder la carte.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
