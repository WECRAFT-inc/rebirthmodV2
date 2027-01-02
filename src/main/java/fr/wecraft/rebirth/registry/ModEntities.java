package fr.wecraft.rebirth.registry;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.coroner.CorpseEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private ModEntities() {}
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, RebirthMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<fr.wecraft.rebirth.drone.DroneEntity>> DRONE = ENTITIES.register("drone",
            () -> EntityType.Builder.<fr.wecraft.rebirth.drone.DroneEntity>of(fr.wecraft.rebirth.drone.DroneEntity::new, MobCategory.MISC).sized(0.8f, 0.5f).eyeHeight(0.2f).clientTrackingRange(8).updateInterval(1).build("drone"));
    public static final DeferredHolder<EntityType<?>, EntityType<fr.wecraft.rebirth.monde.Bete>> BETE = ENTITIES.register("bete",
            () -> EntityType.Builder.<fr.wecraft.rebirth.monde.Bete>of(fr.wecraft.rebirth.monde.Bete::new, net.minecraft.world.entity.MobCategory.CREATURE).sized(1f, 1f).clientTrackingRange(10).build("bete"));
    public static final DeferredHolder<EntityType<?>, EntityType<fr.wecraft.rebirth.ascenseur.Ascenseur>> ASCENSEUR = ENTITIES.register("ascenseur",
            () -> EntityType.Builder.<fr.wecraft.rebirth.ascenseur.Ascenseur>of(fr.wecraft.rebirth.ascenseur.Ascenseur::new, MobCategory.MISC).sized(fr.wecraft.rebirth.ascenseur.Ascenseur.COTE, fr.wecraft.rebirth.ascenseur.Ascenseur.SOL).fireImmune().clientTrackingRange(10).updateInterval(20).build("ascenseur"));
    public static final DeferredHolder<EntityType<?>, EntityType<CorpseEntity>> CORPSE = ENTITIES.register("corpse",
            () -> EntityType.Builder.<CorpseEntity>of(CorpseEntity::new, MobCategory.MISC).sized(1.8f, 0.35f).clientTrackingRange(10).fireImmune().build("corpse"));
    public static final DeferredHolder<EntityType<?>, EntityType<fr.wecraft.rebirth.glow.GlowstickEntity>> GLOWSTICK = ENTITIES.register("glowstick",
            () -> EntityType.Builder.<fr.wecraft.rebirth.glow.GlowstickEntity>of(fr.wecraft.rebirth.glow.GlowstickEntity::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(8).updateInterval(5).build("glowstick"));
    public static final DeferredHolder<EntityType<?>, EntityType<fr.wecraft.rebirth.bridge.SeatEntity>> SEAT = ENTITIES.register("seat",
            () -> EntityType.Builder.<fr.wecraft.rebirth.bridge.SeatEntity>of(fr.wecraft.rebirth.bridge.SeatEntity::new, MobCategory.MISC).sized(0.2f, 0.2f).noSummon().clientTrackingRange(8).build("seat"));
}
