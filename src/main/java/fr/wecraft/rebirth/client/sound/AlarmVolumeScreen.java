package fr.wecraft.rebirth.client.sound;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

/** Réglage du volume des alarmes : un curseur, un bouton pour écouter, un bouton pour valider. */
public class AlarmVolumeScreen extends Screen {
    @Nullable private final Screen back;

    public AlarmVolumeScreen(@Nullable Screen back) { super(Component.literal("Volume des alarmes et des portes")); this.back = back; }

    private static Component doorsLinkLabel() { return Component.literal(AlarmVolume.doorsLinked() ? "Portes : liées" : "Portes : à part"); }
    private static Component doorLabel(double v) { return Component.literal("Portes : " + Math.round(v * 100) + " %" + (v <= 0.001 ? " (coupées)" : "")); }

    private static Component label(double v) { return Component.literal("Alarmes : " + Math.round(v * 100) + " %" + (v <= 0.001 ? " (coupées)" : "")); }

    @Override
    protected void init() {
        int w = 220, x = width / 2 - w / 2, y = height / 2 - 38;
        addRenderableWidget(new AbstractSliderButton(x, y, w, 20, label(AlarmVolume.get()), AlarmVolume.get()) {
            @Override protected void updateMessage() { setMessage(label(value)); }
            @Override protected void applyValue() { AlarmVolume.set((float) value); }
        });
        // Portes : comme les alarmes, ou réglées à part
        Button link = Button.builder(doorsLinkLabel(), b -> {
            AlarmVolume.setDoors(AlarmVolume.doorsLinked() ? AlarmVolume.get() : -1f);
            rebuildWidgets();
        }).bounds(x, y + 26, 84, 20).build();
        addRenderableWidget(link);
        AbstractSliderButton door = new AbstractSliderButton(x + 88, y + 26, w - 88, 20, doorLabel(AlarmVolume.doors()), AlarmVolume.doors()) {
            @Override protected void updateMessage() { setMessage(doorLabel(value)); }
            @Override protected void applyValue() { AlarmVolume.setDoors((float) value); }
        };
        door.active = !AlarmVolume.doorsLinked();
        addRenderableWidget(door);
        addRenderableWidget(Button.builder(Component.literal("Écouter"), b -> {
            if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.ALARM_4.get(), 1f, 1f));
        }).bounds(x, y + 52, w / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Terminé"), b -> onClose()).bounds(x + w / 2 + 2, y + 52, w / 2 - 2, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int w = Math.min(width - 20, font.width("Alarmes, klaxons et sirènes du vaisseau. Réglable plus tard dans le menu N › Aide, ou avec /alarmes.") + 24);
        fr.wecraft.rebirth.client.RebirthHud.panel(g, width / 2 - w / 2, height / 2 - 80, w, 130);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, height / 2 - 70, 0xFF62E6F2);
        g.drawCenteredString(font, Component.literal("Alarmes, klaxons et sirènes du vaisseau. Réglable plus tard dans le menu N › Aide, ou avec /alarmes."), width / 2, height / 2 - 56, 0xFFAAB4C0);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(back); }
}
