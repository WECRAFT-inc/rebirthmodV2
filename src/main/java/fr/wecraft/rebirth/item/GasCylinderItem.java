package fr.wecraft.rebirth.item;

import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.block.GasPipeBlock;
import fr.wecraft.rebirth.chem.GasMix;
import fr.wecraft.rebirth.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Bouteille de gaz sous pression (n'importe quel mélange, jusqu'à la pression max du compresseur). */
public class GasCylinderItem extends Item {
    public GasCylinderItem(Properties properties) {
        super(properties);
    }

    public static double volume() {
        return RebirthConfig.GAS_CYLINDER_VOLUME_M3.get();
    }

    public static GasMix getGas(ItemStack stack) {
        CompoundTag tag = stack.get(ModDataComponents.GAS.get());
        return tag == null ? new GasMix() : GasMix.load(tag);
    }

    public static void setGas(ItemStack stack, GasMix gas) {
        if (gas.isEmpty()) stack.remove(ModDataComponents.GAS.get());
        else stack.set(ModDataComponents.GAS.get(), gas.save());
    }

    public static double pressureKPa(ItemStack stack) {
        return getGas(stack).pressureKPa(volume());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(ModDataComponents.GAS.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * Math.min(1.0, pressureKPa(stack) / RebirthConfig.COMPRESSOR_MAX_KPA.get()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x6FA8DC;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        GasMix gas = getGas(stack);
        tooltip.add(Component.translatable("tooltip.rebirth.cylinder",
                String.format(Locale.ROOT, "%.0f", gas.pressureKPa(volume())),
                String.format(Locale.ROOT, "%.1f", gas.total())).withStyle(ChatFormatting.GRAY));
        if (!gas.isEmpty()) tooltip.add(Component.literal(GasPipeBlock.composition(gas)).withStyle(ChatFormatting.DARK_AQUA));
    }
}
