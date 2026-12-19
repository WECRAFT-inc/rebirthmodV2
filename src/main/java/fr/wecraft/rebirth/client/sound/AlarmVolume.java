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

    /** Familles de sons du mod, réglées chacune à part, sous un volume général. */
    public enum Mix {
        GENERAL("Général", "Tous les sons du mod", 1f),
        ALARMES("Alarmes", "Alarmes, klaxons, sirènes, relève", 0.5f),
        PORTES("Portes", "Portes, sas, trappes, verrous", -1f),
        COMMS("Communications", "Appels, annonces des haut-parleurs, bips de com", 1f),
        VAISSEAU("Vaisseau", "Hyperespace, moteurs, réacteur, électricité", 0.8f),
        ARMES("Armes", "Tirs, rechargements, douilles", 1f),
        CORPS("Équipage", "Toux, respiration, combinaison", 1f);

        public final String label, hint;
        final float def;
        Mix(String label, String hint, float def) { this.label = label; this.hint = hint; this.def = def; }
    }

    private static final float[] VALUES = new float[Mix.values().length];
    private static boolean loaded;

    private static Path file() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("rebirth-client.properties"); }

    private static void load() {
        if (loaded) return;
        loaded = true;
        for (Mix m : Mix.values()) VALUES[m.ordinal()] = m.def;
        try (Reader r = Files.newBufferedReader(file())) {
            Properties p = new Properties(); p.load(r);
            // anciens réglages
            VALUES[Mix.ALARMES.ordinal()] = clamp(Float.parseFloat(p.getProperty("alarmVolume", "0.5")), 0);
            VALUES[Mix.PORTES.ordinal()] = clamp(Float.parseFloat(p.getProperty("doorVolume", "-1")), -1);
            for (Mix m : Mix.values()) {
                String v = p.getProperty("volume." + m.name().toLowerCase(java.util.Locale.ROOT));
                if (v != null) VALUES[m.ordinal()] = clamp(Float.parseFloat(v), m == Mix.PORTES ? -1 : 0);
            }
        } catch (IOException | RuntimeException ignored) {}
    }

    private static float clamp(float v, float lo) { return Math.max(lo, Math.min(1, v)); }

    /** Réglage brut d'une famille (portes : -1 = comme les alarmes). */
    public static float raw(Mix m) { load(); return VALUES[m.ordinal()]; }

    /** Volume effectif d'une famille (sans le général). */
    public static float of(Mix m) {
        load();
        if (m == Mix.PORTES && VALUES[m.ordinal()] < 0) return VALUES[Mix.ALARMES.ordinal()];
        return VALUES[m.ordinal()];
    }

    public static void set(Mix m, float v) { load(); VALUES[m.ordinal()] = clamp(v, m == Mix.PORTES ? -1 : 0); save(); }

    /** Volume des alarmes (ancien réglage unique). */
    public static float get() { return of(Mix.ALARMES); }
    public static void set(float v) { set(Mix.ALARMES, v); }
    /** Volume effectif des portes. */
    public static float doors() { return of(Mix.PORTES); }
    /** true si les portes suivent le volume des alarmes. */
    public static boolean doorsLinked() { return raw(Mix.PORTES) < 0; }
    public static void setDoors(float v) { set(Mix.PORTES, v < 0 ? -1f : v); }

    private static void save() {
        try {
            Files.createDirectories(file().getParent());
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file())) { p.load(r); } catch (IOException ignored) {}
            for (Mix m : Mix.values()) p.setProperty("volume." + m.name().toLowerCase(java.util.Locale.ROOT), String.valueOf(VALUES[m.ordinal()]));
            p.setProperty("alarmVolume", String.valueOf(VALUES[Mix.ALARMES.ordinal()]));
            p.setProperty("doorVolume", String.valueOf(VALUES[Mix.PORTES.ordinal()]));
            try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "Rebirth : réglages du joueur"); }
        } catch (IOException e) { RebirthMod.LOGGER.warn("Réglage des volumes non enregistré", e); }
    }

    /** Famille d'un son du mod, null pour les sons des autres mods et de Minecraft. */
    @javax.annotation.Nullable
    public static Mix family(ResourceLocation id) {
        if (id == null || !id.getNamespace().equals(RebirthMod.MODID)) return null;
        String p = id.getPath();
        if (p.startsWith("door.") || p.startsWith("ntm.") || p.startsWith("airlock")) return Mix.PORTES;
        if (p.startsWith("alarm.comm") || p.startsWith("pa.") || p.startsWith("pa/") || p.startsWith("chip") || p.startsWith("comm")) return Mix.COMMS;
        if (p.startsWith("alarm") || p.contains("alarm") || p.contains("siren") || p.contains("klaxon")) return Mix.ALARMES;
        if (p.startsWith("gun.")) return Mix.ARMES;
        if (p.startsWith("health.") || p.startsWith("suit") || p.startsWith("breath")) return Mix.CORPS;
        return Mix.VAISSEAU;
    }

    /** Multiplicateur appliqué à un son du mod : volume général × volume de sa famille. */
    public static float factor(ResourceLocation id) {
        Mix m = family(id);
        if (m == null) return 1f;
        return of(Mix.GENERAL) * of(m);
    }

    /** Sons des portes du mod (portes dessinées, grandes portes, modèles NTM). */
    public static boolean isDoor(ResourceLocation id) { return family(id) == Mix.PORTES; }

    /** Sons concernés : alarmes, klaxons, sirènes du mod. */
    public static boolean isAlarm(ResourceLocation id) { return family(id) == Mix.ALARMES; }

    public static void onPlaySound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null) return;
        // Dans le vide (ou presque), les sons ne portent plus : seul ce qui touche la combinaison s'entend.
        float m = fr.wecraft.rebirth.client.RebirthHud.muffle(s);
        if (m < 0.999f) {
            s = s instanceof TickableSoundInstance t ? new TickScaled(t, m) : new Scaled(s, m);
            e.setSound(s);
        }
        if (factor(s.getLocation()) <= 0.001f) e.setSound(null);   // coupé : on ne le joue pas du tout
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
