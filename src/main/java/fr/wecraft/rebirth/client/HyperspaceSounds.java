package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.registry.ModSounds;
import fr.wecraft.rebirth.space.ClientHyperspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Sons du saut : charge à l'entrée, grondement en boucle pendant le voyage, souffle et impact à la sortie. */
public final class HyperspaceSounds {
    private static ClientHyperspace.Phase last = ClientHyperspace.Phase.NONE;
    private static Loop loop;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            last = ClientHyperspace.Phase.NONE;
            loop = null;
            return;
        }
        ClientHyperspace.Phase p = ClientHyperspace.phase(ClientHyperspace.elapsed());
        if (p != last) {
            if (p == ClientHyperspace.Phase.INTRO && last == ClientHyperspace.Phase.NONE)
                mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HYPER_CHARGE.get(), 1f, 0.9f));
            if (p == ClientHyperspace.Phase.ARRIVAL)
                mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HYPER_EXIT.get(), 1f, 1f));
            last = p;
        }
        // Le grondement démarre à la fin de la charge et s'éteint en fondu à la sortie.
        boolean travelling = p == ClientHyperspace.Phase.LOOP || (p == ClientHyperspace.Phase.INTRO && ClientHyperspace.elapsed() > 3200);
        if (travelling && (loop == null || loop.isStopped())) {
            loop = new Loop();
            mc.getSoundManager().play(loop);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private float fade = 0f;

        Loop() {
            super(ModSounds.HYPER_LOOP.get(), SoundSource.AMBIENT, RandomSource.create());
            looping = true;
            delay = 0;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.01f;
        }

        @Override
        public void tick() {
            ClientHyperspace.Phase p = ClientHyperspace.phase(ClientHyperspace.elapsed());
            boolean on = p == ClientHyperspace.Phase.LOOP || p == ClientHyperspace.Phase.INTRO;
            fade = on ? Math.min(1f, fade + 0.05f) : fade - 0.04f;
            volume = Math.max(0.01f, 0.6f * fade);
            if (fade <= 0f) stop();
        }
    }

    private HyperspaceSounds() {}
}
