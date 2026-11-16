package fr.wecraft.rebirth.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.chem.Substance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;

/** Mise en forme lisible de l'état d'un compartiment (bouche de ventilation, commandes). */
public final class CompartmentInfo {

    public static List<Component> describe(Compartment c, ServerLevel level) {
        List<Component> lines = new ArrayList<>();
        ChatFormatting statusColor = switch (c.status()) {
            case SEALED -> ChatFormatting.GREEN;
            case BREACHED -> ChatFormatting.RED;
            case UNSCANNED -> ChatFormatting.GRAY;
        };
        lines.add(Component.translatable("info.rebirth.compartment.title", c.id.toString().substring(0, 8))
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        lines.add(Component.translatable("info.rebirth.compartment.status",
                Component.translatable("status.rebirth." + c.status().name().toLowerCase(Locale.ROOT)).withStyle(statusColor)));
        lines.add(Component.translatable("info.rebirth.compartment.volume", c.volume(), c.ventCount()));
        double total = c.pressureKPa();
        lines.add(line("info.rebirth.compartment.pressure", fmt(total), percent(total, 101.3)));
        lines.add(line("info.rebirth.compartment.o2", fmt(c.o2KPa()), share(c.o2KPa(), total)));
        lines.add(line("info.rebirth.compartment.n2", fmt(c.n2KPa()), share(c.n2KPa(), total)));
        lines.add(line("info.rebirth.compartment.co2", fmt(c.co2KPa()), share(c.co2KPa(), total)));
        for (Substance s : new Substance[] {Substance.H2, Substance.CH4, Substance.NH3}) {
            double p = c.kPa(s);
            if (p >= 0.005) lines.add(Component.translatable("info.rebirth.compartment.other", s.formula, fmt(p), share(p, total)));
        }
        lines.add(Component.translatable("info.rebirth.compartment.gravity",
                String.format(Locale.ROOT, "%.2f", c.gravity()),
                Component.translatable(c.isGravityGeneratorActive(level.getGameTime()) ? "info.rebirth.on" : "info.rebirth.off")));
        return lines;
    }

    private static MutableComponent line(String key, String a, String b) {
        return Component.translatable(key, a, b);
    }

    private static String fmt(double kPa) {
        return String.format(Locale.ROOT, "%.2f", kPa);
    }

    private static String share(double part, double total) {
        return total <= 0 ? "0.0" : String.format(Locale.ROOT, "%.1f", part / total * 100.0);
    }

    private static String percent(double v, double ref) {
        return String.format(Locale.ROOT, "%.0f", v / ref * 100.0);
    }

    private CompartmentInfo() {}
}
