package fr.wecraft.rebirth.client.chip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.JukeboxSong;

import java.util.ArrayList;
import java.util.List;

/** Musique des publications du fil : les disques du jeu et des mods, joués en boucle pour celui qui regarde. */
final class ChipMusic {
    private ChipMusic() {}

    static String current = "";
    private static long startedAt;
    private static SoundInstance playing;

    static JukeboxSong song(String id) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation l = ResourceLocation.tryParse(id);
        return mc.level == null || l == null || id.isEmpty() ? null : mc.level.registryAccess().registryOrThrow(Registries.JUKEBOX_SONG).get(l);
    }

    static List<String> songs() {
        Minecraft mc = Minecraft.getInstance();
        List<String> l = new ArrayList<>();
        if (mc.level != null) for (var k : mc.level.registryAccess().registryOrThrow(Registries.JUKEBOX_SONG).keySet()) l.add(k.toString());
        l.sort((a, b) -> title(a).compareToIgnoreCase(title(b)));
        return l;
    }

    static String title(String id) { JukeboxSong s = song(id); return s == null ? "Audio indisponible" : s.description().getString(); }
    static boolean on() { return playing != null; }

    /** Joue ce morceau ; ne reprend pas du début s'il est déjà en cours. Vide : silence. */
    static void want(String id) {
        if (id.equals(current)) return;
        stop();
        JukeboxSong s = song(id);
        if (s == null) return;
        current = id;
        startedAt = System.currentTimeMillis();
        playing = new SimpleSoundInstance(s.soundEvent().value().getLocation(), SoundSource.RECORDS, 0.6f, 1f, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        Minecraft.getInstance().getSoundManager().play(playing);
    }

    static void stop() {
        if (playing != null) Minecraft.getInstance().getSoundManager().stop(playing);
        playing = null;
        current = "";
    }

    static void tick() {
        if (playing == null) return;
        JukeboxSong s = song(current);
        if (s == null) { stop(); return; }
        if ((System.currentTimeMillis() - startedAt) / 1000f > s.lengthInSeconds() + 1) { String c = current; stop(); want(c); }
    }
}
