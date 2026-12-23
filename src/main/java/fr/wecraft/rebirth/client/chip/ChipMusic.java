package fr.wecraft.rebirth.client.chip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.JukeboxSong;

import java.util.List;

/** Lecteur de musique de la puce : les disques du jeu et des mods, entendus par le porteur seulement. */
final class ChipMusic {
    private ChipMusic() {}

    static int current = -1;
    static long startedAt;
    static boolean loop;
    private static SoundInstance playing;

    static List<JukeboxSong> songs() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? List.of() : mc.level.registryAccess().registryOrThrow(Registries.JUKEBOX_SONG).stream().toList();
    }

    static String title(JukeboxSong s) { return s.description().getString(); }
    static boolean on() { return playing != null; }
    static float elapsed() { return on() ? (System.currentTimeMillis() - startedAt) / 1000f : 0; }

    static void play(int i) {
        stop();
        List<JukeboxSong> l = songs();
        if (l.isEmpty()) return;
        current = Math.floorMod(i, l.size());
        playing = new SimpleSoundInstance(l.get(current).soundEvent().value().getLocation(), SoundSource.RECORDS, 0.7f, 1f, RandomSource.create(), false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        Minecraft.getInstance().getSoundManager().play(playing);
        startedAt = System.currentTimeMillis();
    }

    static void stop() {
        if (playing != null) Minecraft.getInstance().getSoundManager().stop(playing);
        playing = null;
    }

    /** Morceau fini : le suivant, ou le même en boucle. */
    static void tick() {
        if (playing == null) return;
        List<JukeboxSong> l = songs();
        if (l.isEmpty() || current < 0 || current >= l.size()) { stop(); return; }
        if (elapsed() > l.get(current).lengthInSeconds() + 1) play(loop ? current : current + 1);
    }
}
