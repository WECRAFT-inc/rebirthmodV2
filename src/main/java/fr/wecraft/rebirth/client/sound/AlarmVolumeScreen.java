package fr.wecraft.rebirth.client.sound;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.client.sound.AlarmVolume.Mix;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;

/** Volumes des sons du mod : général, puis chaque famille (alarmes, portes, communications, vaisseau, armes, équipage). */
public class AlarmVolumeScreen extends Screen {
    @Nullable private final Screen back;
    private static final int ROW = 24;

    public AlarmVolumeScreen(@Nullable Screen back) { super(Component.literal("Sons du vaisseau")); this.back = back; }

    private static Component label(Mix m, double v) {
        return Component.literal(m.label + " : " + Math.round(v * 100) + " %" + (v <= 0.001 ? " (coupé)" : ""));
    }

    private int top() { return height / 2 - (Mix.values().length * ROW + 40) / 2; }

    @Override
    protected void init() {
        font = fr.wecraft.rebirth.client.ui.UiFont.get();
        int w = 260, x = width / 2 - w / 2, y = top() + 30;
        for (Mix m : Mix.values()) {
            final int yy = y;
            if (m == Mix.PORTES) {
                addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal(AlarmVolume.doorsLinked() ? "Comme alarmes" : "À part"), b -> {
                    AlarmVolume.setDoors(AlarmVolume.doorsLinked() ? AlarmVolume.get() : -1f);
                    rebuildWidgets();
                }).bounds(x, yy, 84, 20).build());
                fr.wecraft.rebirth.client.ui.UiSlider s = new fr.wecraft.rebirth.client.ui.UiSlider(x + 88, yy, w - 88 - 24, 20, label(m, AlarmVolume.of(m)), AlarmVolume.of(m)) {
                    @Override protected void updateMessage() { setMessage(label(m, value)); }
                    @Override protected void applyValue() { AlarmVolume.set(m, (float) value); }
                };
                s.active = !AlarmVolume.doorsLinked();
                addRenderableWidget(s);
            } else {
                addRenderableWidget(new fr.wecraft.rebirth.client.ui.UiSlider(x, yy, w - 24, 20, label(m, AlarmVolume.of(m)), AlarmVolume.of(m)) {
                    @Override protected void updateMessage() { setMessage(label(m, value)); }
                    @Override protected void applyValue() { AlarmVolume.set(m, (float) value); }
                });
            }
            SoundEvent sample = sample(m);
            if (sample != null) addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("♪"), b -> {
                if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sample, 1f, 1f));
            }).bounds(x + w - 20, yy, 20, 20).build());
            y += ROW;
        }
        addRenderableWidget(fr.wecraft.rebirth.client.ui.UiButton.builder(Component.literal("Terminé"), b -> onClose()).bounds(width / 2 - 60, y + 6, 120, 20).build());
    }

    @Nullable
    private static SoundEvent sample(Mix m) {
        try {
            return switch (m) {
                case GENERAL, ALARMES -> ModSounds.ALARM_4.get();
                case PORTES -> ModSounds.DOOR_OPEN.get();
                case COMMS -> ModSounds.COMM_START.get();
                case VAISSEAU -> ModSounds.HYPER_CHARGE.get();
                case ARMES -> ModSounds.GUN_PISTOL.get();
                case CORPS -> ModSounds.COUGH.get();
            };
        } catch (RuntimeException e) { return null; }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x20000000, 0x50000000);
        int h = Mix.values().length * ROW + 66;
        fr.wecraft.rebirth.client.ui.Hud.window(g, width / 2 - 150, top() - 8, 300, h + 2);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, top() + 2, 0xFF62E6F2);
        g.drawCenteredString(font, Component.literal("Le général s'applique à tous. Aussi : menu N › Aide, ou /alarmes."), width / 2, top() + 14, 0xFFAAB4C0);
        // aide de la ligne survolée
        int x = width / 2 - 130, y = top() + 30;
        for (Mix m : Mix.values()) {
            if (mx >= x && mx < x + 260 && my >= y && my < y + 20) g.renderTooltip(font, Component.literal(m.hint), mx, my);
            y += ROW;
        }
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(back); }
}
