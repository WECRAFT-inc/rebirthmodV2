package fr.wecraft.rebirth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Moment calme : l'interface s'efface, le regard monte vers le ciel, musique douce. N'importe quel mouvement rend la main. */
public final class StarWatch {
    private StarWatch() {}

    private static int t = -1;
    private static float yaw, pitch;
    private static SoundInstance music;

    public static boolean active() { return t >= 0; }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderHandEvent e) -> { if (active()) e.setCanceled(true); });
    }

    public static void start() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        t = 0; yaw = mc.player.getYRot(); pitch = mc.player.getXRot();
        music = new SimpleSoundInstance(SoundEvents.MUSIC_DISC_OTHERSIDE.value().getLocation(), SoundSource.MUSIC, 0.45f, 0.85f, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        mc.getMusicManager().stopPlaying();
        mc.getSoundManager().play(music);
    }

    private static void stop() {
        t = -1;
        if (music != null) Minecraft.getInstance().getSoundManager().stop(music);
        music = null;
    }

    private static void tick() {
        if (t < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { stop(); return; }
        t++;
        var o = mc.options;
        if (t > 30 && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown() || o.keyAttack.isDown() || o.keyUse.isDown() || mc.screen != null) || mc.player.hurtTime > 0) { stop(); return; }
        // montée lente vers le ciel, puis dérive presque immobile
        float k = Math.min(1, t / 160f);
        k = k * k * (3 - 2 * k);
        mc.player.setXRot(pitch + (-62 - pitch) * k);
        mc.player.setYRot(yaw + Math.max(0, t - 120) * 0.03f);
    }
}
