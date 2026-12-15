package fr.wecraft.rebirth.client.sound;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Volume des alarmes du vaisseau, propre à chaque joueur (50 % par défaut). Réglable dans le menu N (Aide),
 * avec /alarmes, et proposé à la première connexion après le choix du nom.
 */
public final class AlarmVolume {
    private AlarmVolume() {}

    private static float volume = 0.5f;
    /** Volume des portes : -1 = le même que les alarmes (par défaut), sinon réglé à part. */
    private static float doors = -1f;
    private static boolean loaded;

    private static Path file() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("rebirth-client.properties"); }

    public static float get() {
        if (!loaded) {
            loaded = true;
            try (Reader r = Files.newBufferedReader(file())) {
                Properties p = new Properties(); p.load(r);
                volume = Math.max(0, Math.min(1, Float.parseFloat(p.getProperty("alarmVolume", "0.5"))));
                doors = Math.max(-1, Math.min(1, Float.parseFloat(p.getProperty("doorVolume", "-1"))));
            } catch (IOException | RuntimeException ignored) {}
        }
        return volume;
    }

    /** Volume effectif des portes. */
    public static float doors() { get(); return doors < 0 ? volume : doors; }
    /** true si les portes suivent le volume des alarmes. */
    public static boolean doorsLinked() { get(); return doors < 0; }

    public static void setDoors(float v) { get(); doors = v < 0 ? -1f : Math.min(1, v); save(); }

    public static void set(float v) {
        get();
        volume = Math.max(0, Math.min(1, v));
        save();
    }

    private static void save() {
        loaded = true;
        try {
            Files.createDirectories(file().getParent());
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file())) { p.load(r); } catch (IOException ignored) {}
            p.setProperty("alarmVolume", String.valueOf(volume));
            p.setProperty("doorVolume", String.valueOf(doors));
            try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "Rebirth : réglages du joueur"); }
        } catch (IOException e) { RebirthMod.LOGGER.warn("Réglage du volume des alarmes non enregistré", e); }
    }

    /** Sons des portes du mod (portes dessinées, grandes portes, modèles NTM). */
    public static boolean isDoor(ResourceLocation id) {
        return id.getNamespace().equals(RebirthMod.MODID) && (id.getPath().startsWith("door.") || id.getPath().startsWith("ntm."));
    }

    /** Sons concernés : alarmes, klaxons, sirènes du mod. */
    public static boolean isAlarm(ResourceLocation id) {
        return id.getNamespace().equals(RebirthMod.MODID) && (id.getPath().startsWith("alarm.") || id.getPath().contains("alarm") || id.getPath().contains("siren") || id.getPath().contains("klaxon"));
    }

    public static void onPlaySound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null) return;
        // Dans le vide (ou presque), les sons ne portent plus : seul ce qui touche la combinaison s'entend.
        float m = fr.wecraft.rebirth.client.RebirthHud.muffle(s);
        if (m < 0.999f) {
            s = s instanceof TickableSoundInstance t ? new TickScaled(t, m) : new Scaled(s, m);
            e.setSound(s);
        }
        float v;
        if (isDoor(s.getLocation())) v = doors();
        else if (isAlarm(s.getLocation())) v = get();
        else return;
        if (v <= 0.001f) { e.setSound(null); return; }
        if (v >= 0.999f) return;
        e.setSound(s instanceof TickableSoundInstance t ? new TickScaled(t, v) : new Scaled(s, v));
    }

    public static void onClientCommands(RegisterClientCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("alarmes").executes(c -> {
            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> mc.setScreen(new AlarmVolumeScreen(null)));
            return 1;
        }));
        // /interface : jauges, positions, barre d'outils escamotable
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("interface").executes(c -> {
            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> mc.setScreen(new fr.wecraft.rebirth.client.HudLayoutScreen()));
            return 1;
        }));
        // /effets [0|1|2] : effets visuels Rebirth (aucun, légers, complets)
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("effets")
                .executes(c -> {
                    int l = fr.wecraft.rebirth.client.RebirthVisuals.level();
                    Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("Effets visuels : "
                            + (fr.wecraft.rebirth.client.RebirthVisuals.shaderPacks() ? "désactivés (Iris / Oculus présent)" : new String[]{"aucun", "légers", "complets"}[l])
                            + " — /effets 0, 1 ou 2"));
                    return 1;
                })
                .then(net.minecraft.commands.Commands.argument("niveau", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 2)).executes(c -> {
                    int l = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "niveau");
                    fr.wecraft.rebirth.client.RebirthVisuals.set(l);
                    Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("Effets visuels : " + new String[]{"aucun", "légers", "complets"}[l]));
                    return 1;
                })));
    }

    /** Son délégué dont le volume est multiplié. */
    static class Scaled implements SoundInstance {
        final SoundInstance d; final float k;
        Scaled(SoundInstance d, float k) { this.d = d; this.k = k; }
        @Override public ResourceLocation getLocation() { return d.getLocation(); }
        @Override public WeighedSoundEvents resolve(SoundManager m) { return d.resolve(m); }
        @Override public Sound getSound() { return d.getSound(); }
        @Override public SoundSource getSource() { return d.getSource(); }
        @Override public boolean isLooping() { return d.isLooping(); }
        @Override public boolean isRelative() { return d.isRelative(); }
        @Override public int getDelay() { return d.getDelay(); }
        @Override public float getVolume() { return d.getVolume() * k; }
        @Override public float getPitch() { return d.getPitch(); }
        @Override public double getX() { return d.getX(); }
        @Override public double getY() { return d.getY(); }
        @Override public double getZ() { return d.getZ(); }
        @Override public Attenuation getAttenuation() { return d.getAttenuation(); }
        @Override public boolean canStartSilent() { return d.canStartSilent(); }
        @Override public boolean canPlaySound() { return d.canPlaySound(); }
    }

    static final class TickScaled extends Scaled implements TickableSoundInstance {
        TickScaled(TickableSoundInstance d, float k) { super(d, k); }
        @Override public boolean isStopped() { return ((TickableSoundInstance) d).isStopped(); }
        @Override public void tick() { ((TickableSoundInstance) d).tick(); }
    }
}
