package fr.wecraft.rebirth.client.pa;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import javax.sound.sampled.AudioFormat;

import fr.wecraft.rebirth.pa.PaAudio;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.lwjgl.BufferUtils;

/** Messages vocaux des haut-parleurs : reçus une fois du serveur, joués comme un son positionné. */
public final class ClientVoice {
    private ClientVoice() {}

    private static final Map<String, byte[]> PCM = new HashMap<>();
    private static final Map<String, byte[][]> PARTS = new HashMap<>();
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 16, 1, true, false);

    public static void onData(PaAudio.Data d) {
        byte[][] parts = PARTS.computeIfAbsent(d.id(), k -> new byte[Math.max(1, d.total())][]);
        if (d.index() < 0 || d.index() >= parts.length) return;
        parts[d.index()] = d.bytes();
        for (byte[] b : parts) if (b == null) return;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] b : parts) out.writeBytes(b);
        PCM.put(d.id(), out.toByteArray());
        PARTS.remove(d.id());
    }

    public static void onPlay(PaAudio.Play p) {
        byte[] pcm = PCM.get(p.id());
        Minecraft mc = Minecraft.getInstance();
        if (pcm == null || mc.player == null) return;
        List<Double> pos = p.pos();
        for (int i = 0; i + 2 < pos.size(); i += 3) mc.getSoundManager().play(new Voice(pcm, pos.get(i), pos.get(i + 1), pos.get(i + 2)));
    }

    public static void clear() {
        PCM.clear();
        PARTS.clear();
    }

    /** Son positionné dont le flux vient de la mémoire (le fichier du sons.json ne sert que de support). */
    static final class Voice extends AbstractSoundInstance {
        private final byte[] pcm;

        Voice(byte[] pcm, double x, double y, double z) {
            super(ModSounds.PA_VOICE.get(), SoundSource.BLOCKS, RandomSource.create());
            this.pcm = pcm;
            this.x = x;
            this.y = y;
            this.z = z;
            this.volume = 1f;
            this.attenuation = SoundInstance.Attenuation.LINEAR;
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
            return CompletableFuture.completedFuture(new Stream(pcm));
        }
    }

    static final class Stream implements AudioStream {
        private final byte[] pcm;
        private int at;

        Stream(byte[] pcm) { this.pcm = pcm; }

        @Override public AudioFormat getFormat() { return FORMAT; }

        @Override
        public ByteBuffer read(int size) {
            int n = Math.max(0, Math.min(size, pcm.length - at)) & ~1;
            ByteBuffer b = BufferUtils.createByteBuffer(n);
            b.put(pcm, at, n);
            b.flip();
            at += n;
            return b;
        }

        @Override public void close() {}
    }
}
