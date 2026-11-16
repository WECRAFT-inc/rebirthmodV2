package fr.wecraft.rebirth.client.giant;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Sons en boucle des machines géantes : un en marche, un (plus doux) au repos. */
public final class GiantSounds {
    private GiantSounds() {}

    public static void tick(GiantCoreBlockEntity be) {
        String want = be.running() ? be.runSound() : be.idleSound();
        Loop cur = be.sound instanceof Loop l ? l : null;
        if (cur != null && !cur.isStopped() && cur.id.equals(want)) return;
        if (cur != null) cur.end();
        be.sound = null;
        if (want == null) return;
        var p = Minecraft.getInstance().player;
        if (p == null || p.distanceToSqr(be.getBlockPos().getCenter()) > 48 * 48) return;
        Loop l = new Loop(be, want);
        be.sound = l;
        Minecraft.getInstance().getSoundManager().play(l);
    }

    static final class Loop extends AbstractTickableSoundInstance {
        final GiantCoreBlockEntity be; final String id;
        Loop(GiantCoreBlockEntity be, String id) {
            super(SoundEvent.createVariableRangeEvent(RebirthMod.id(id)), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.be = be; this.id = id;
            looping = true; delay = 0; volume = 0.01f;
            x = be.getBlockPos().getX() + 0.5; y = be.getBlockPos().getY() + be.spec().h() / 2.0; z = be.getBlockPos().getZ() + 0.5;
            attenuation = SoundInstance.Attenuation.LINEAR;
        }
        void end() { stop(); }
        @Override public void tick() {
            if (be.isRemoved() || be.getLevel() == null || be.sound != this) { stop(); return; }
            float target = be.running() ? 0.35f + 0.65f * be.animLevel : 0.5f;
            volume += (target - volume) * 0.08f;
            pitch = be.running() ? 0.7f + 0.5f * be.animLevel : 1f;
        }
    }
}
