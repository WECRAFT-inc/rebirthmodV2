package fr.wecraft.rebirth.client.ui;

import fr.wecraft.rebirth.client.identity.MeridianPanel.MButton;
import fr.wecraft.rebirth.client.identity.MeridianPanel.Style;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.function.Consumer;

/**
 * Remplace {@code Button.builder} dans les écrans du mod : même écriture, mais boutons de verre de l'interface de bord.
 * La couleur du texte donne le rôle : cyan = principal, or = attention, rouge = danger.
 */
public final class UiButton {
    private final Component label;
    private final Consumer<MButton> press;
    private int x, y, w = 100, h = 20;

    private UiButton(Component label, Consumer<MButton> press) { this.label = label; this.press = press; }

    public static UiButton builder(Component label, Consumer<MButton> press) { return new UiButton(label, press); }

    public UiButton bounds(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; return this; }

    private boolean is(ChatFormatting f) { return TextColor.fromLegacyFormat(f).equals(label.getStyle().getColor()); }

    public MButton build() {
        Style s = is(ChatFormatting.RED) ? Style.DANGER : is(ChatFormatting.GOLD) ? Style.WARN : is(ChatFormatting.AQUA) ? Style.SOLID : Style.GHOST;
        MButton[] self = new MButton[1];
        self[0] = new MButton(x, y, w, h, label.getString(), s, () -> press.accept(self[0]));
        return self[0];
    }
}
