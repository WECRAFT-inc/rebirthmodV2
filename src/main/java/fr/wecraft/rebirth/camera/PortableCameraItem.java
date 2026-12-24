package fr.wecraft.rebirth.camera;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Caméra portative : allumée, elle filme ce que voit son porteur, n'importe où dans l'inventaire. Son flux se consulte
 * sur la console Meridian ou dans l'application Surveillance de Mindows avec son code à 5 caractères.
 */
public class PortableCameraItem extends Item {
    public PortableCameraItem(Properties p) { super(p); }

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    static CompoundTag tag(ItemStack st) { return st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    public static String code(ItemStack st) { return tag(st).getString("camCode"); }
    public static boolean on(ItemStack st) { return tag(st).getBoolean("camOn"); }

    private static void put(ItemStack st, CompoundTag t) { st.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); }

    public static String ensureCode(ItemStack st, net.minecraft.util.RandomSource r) {
        String c = code(st);
        if (c.length() == 5) return c;
        StringBuilder sb = new StringBuilder();
        do {
            sb.setLength(0);
            for (int i = 0; i < 5; i++) sb.append(ALPHABET.charAt(r.nextInt(ALPHABET.length())));
        } while (sb.chars().noneMatch(Character::isDigit) || sb.chars().noneMatch(Character::isLetter));
        CompoundTag t = tag(st); t.putString("camCode", sb.toString()); put(st, t);
        return sb.toString();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer p) {
            String c = ensureCode(st, p.getRandom());
            CompoundTag t = tag(st); boolean on = !t.getBoolean("camOn"); t.putBoolean("camOn", on); put(st, t);
            p.displayClientMessage(Component.literal(on ? "Caméra portative allumée · code " + c : "Caméra portative éteinte").withStyle(on ? ChatFormatting.RED : ChatFormatting.GRAY), true);
            level.playSound(null, p.blockPosition(), on ? SoundEvents.UI_BUTTON_CLICK.value() : SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4f, on ? 1.6f : 0.8f);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack st, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof ServerPlayer p)) return;
        String c = ensureCode(st, p.getRandom());
        if (on(st)) PortableCams.seen(c, p);
    }

    @Override
    public boolean isFoil(ItemStack st) { return on(st); }

    @Override
    public void appendHoverText(ItemStack st, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        String c = code(st);
        lines.add(Component.literal("Code : " + (c.isEmpty() ? "attribué à la première utilisation" : c)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal(on(st) ? "● Allumée : filme ce que vous voyez" : "Éteinte · clic droit pour l'allumer").withStyle(on(st) ? ChatFormatting.RED : ChatFormatting.GRAY));
        lines.add(Component.literal("Flux visible sur la console ou dans Mindows › Surveillance avec ce code.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
