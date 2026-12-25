package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sons du bord : alarmes des haut-parleurs, signaux de passerelle, portes. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, RebirthMod.MODID);

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        // Portée fixe de 64 blocs : les alarmes s'entendent dans toute la coursive.
        return SOUNDS.register(name, () -> SoundEvent.createFixedRangeEvent(RebirthMod.id(name), 64f));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM_1 = reg("alarm.level1");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM_2 = reg("alarm.level2");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM_3 = reg("alarm.level3");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM_4 = reg("alarm.level4");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM_5 = reg("alarm.level5");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMM_START = reg("alarm.comm_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMM_END = reg("alarm.comm_end");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIFT_CHANGE = reg("alarm.shift_change");
    public static final DeferredHolder<SoundEvent, SoundEvent> BIG_DOOR = reg("door.big");
    // Portes ordinaires (sons du jeu, rangés sous « door. » pour être réglés avec le volume des portes)
    public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN = SOUNDS.register("door.open", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("door.open")));
    public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_CLOSE = SOUNDS.register("door.close", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("door.close")));
    public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_SLIDE_OPEN = SOUNDS.register("door.slide_open", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("door.slide_open")));
    public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_SLIDE_CLOSE = SOUNDS.register("door.slide_close", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("door.slide_close")));
    static {
        // Sons des portes reprises de NTM Doors (LGPL-3.0)
        for (String n : new String[]{"door_garage_move", "door_garage_stop", "door_latch", "door_lever", "door_seal_open", "door_seal_stop", "door_sliding_opened", "door_sliding_opening", "door_sliding_shut", "door_transition_seal", "door_transition_seal_339", "door_transition_seal_240", "door_transition_seal_210", "door_transition_seal_170", "door_transition_seal_163", "door_transition_seal_94", "door_vault_scrape", "door_vault_thud", "door_wgh_big_start", "door_wgh_big_stop", "door_wgh_start", "door_wgh_stop"})
            SOUNDS.register("ntm." + n, () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("ntm." + n)));
    }
    /** Support des messages vocaux enregistrés (le flux réel est fourni par le client). */
    public static final DeferredHolder<SoundEvent, SoundEvent> PA_VOICE = reg("pa.voice");

    public static final DeferredHolder<SoundEvent, SoundEvent> HYPER_CHARGE = SOUNDS.register("hyperspace.charge", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("hyperspace.charge")));
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPER_LOOP = SOUNDS.register("hyperspace.loop", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("hyperspace.loop")));
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPER_EXIT = SOUNDS.register("hyperspace.exit", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("hyperspace.exit")));

    private ModSounds() {}

    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_PISTOL = reg("gun.pistol");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_SMG = reg("gun.smg");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_RIFLE = reg("gun.rifle");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_SHOTGUN = reg("gun.shotgun");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_SNIPER = reg("gun.sniper");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_BLASTER = reg("gun.blaster");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_BLASTER_FAR = reg("gun.blaster.far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_RELOAD = reg("gun.reload");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_EMPTY = reg("gun.empty");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_PISTOL_FAR = reg("gun.pistol.far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_SMG_FAR = reg("gun.smg.far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_RIFLE_FAR = reg("gun.rifle.far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_SHOTGUN_FAR = reg("gun.shotgun.far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_SNIPER_FAR = reg("gun.sniper.far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_CASING = reg("gun.casing");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_BOLT = reg("gun.bolt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_ALARM = reg("gate.alarm");

    // Salles des machines : interrupteur à cadre et arcs électriques
    public static final DeferredHolder<SoundEvent, SoundEvent> LAME_COURSE = SOUNDS.register("salle.lame_course", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("salle.lame_course")));
    public static final DeferredHolder<SoundEvent, SoundEvent> LAME_FERME = SOUNDS.register("salle.lame_ferme", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("salle.lame_ferme")));
    public static final DeferredHolder<SoundEvent, SoundEvent> LAME_OUVRE = SOUNDS.register("salle.lame_ouvre", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("salle.lame_ouvre")));
    public static final DeferredHolder<SoundEvent, SoundEvent> ARC = SOUNDS.register("salle.arc", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("salle.arc")));

    public static final DeferredHolder<SoundEvent, SoundEvent> COUGH = SOUNDS.register("health.cough", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("health.cough")));
    public static final DeferredHolder<SoundEvent, SoundEvent> BREAKER_TRIP = SOUNDS.register("power.trip", () -> SoundEvent.createVariableRangeEvent(RebirthMod.id("power.trip")));
}
