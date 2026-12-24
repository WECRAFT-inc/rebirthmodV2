package fr.wecraft.rebirth.atmosphere;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.item.LifepackItem;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.suit.SuitKind;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.gravity.GravityField;
import fr.wecraft.rebirth.network.EnvironmentPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Applique l'environnement aux joueurs une fois par seconde : respiration, hypoxie, décompression,
 * CO2, effets des fortes gravités, et synchronisation du HUD.
 * (L'attribut de gravité lui-même est mis à jour chaque tick par {@link GravityField}.)
 */
public final class LifeSupport {
    public static final ResourceKey<DamageType> ASPHYXIA = ResourceKey.create(Registries.DAMAGE_TYPE, RebirthMod.id("asphyxia"));
    public static final ResourceKey<DamageType> DECOMPRESSION = ResourceKey.create(Registries.DAMAGE_TYPE, RebirthMod.id("decompression"));
    public static final ResourceKey<DamageType> G_FORCE = ResourceKey.create(Registries.DAMAGE_TYPE, RebirthMod.id("g_force"));

    private static final int EFFECT_TICKS = 50;

    /** Appelé toutes les 20 ticks pour chaque joueur côté serveur. */
    public static void tickPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        Environment env = Environment.at(level, eyes);
        Vec3 gravity = player.isSpectator() ? null : GravityField.vectorAt(level, player);

        boolean exempt = player.isCreative() || player.isSpectator();

        // Combinaison complète et étanche : enveloppe, réserve d'O₂ au torse (EVA, E.T) puis lifepacks (seule source en Hazmat).
        // Lifepack seul : la respiration est assurée, mais le corps reste exposé (vide = quelques secondes).
        SuitKind kind = exempt ? null : SuitKind.worn(player);
        boolean bad = env.managed() && !breathable(env);
        // Vide spatial (hors planète) : l'E.T s'y perce en cinq minutes, la Hazmat en quatre, l'EVA tient
        if (kind != null && kind.vacuum > 0 && env.managed() && env.pressureKPa() < RebirthConfig.DECOMPRESSION_KPA.get() && !fr.wecraft.rebirth.nav.PlanetEnv.isPlanet(level)) vacuumWear(player, kind);
        boolean suit = kind != null && SuitKind.integrity(player) > 0;
        boolean lifepack = false, suitAir = false;
        double rate = RebirthConfig.LIFEPACK_O2_MOL_PER_SECOND.get();
        if (!exempt && player.isAlive() && bad) {
            if (suit) suitAir = EvaSuitItem.breathe(player, rate) || LifepackItem.breathe(player, rate);
            else lifepack = LifepackItem.breathe(player, rate);
        }

        // Batterie de la combinaison : régulation thermique, communications, lampe
        boolean suitPowered = fr.wecraft.rebirth.suit.Suit.tickPower(player, suit, bad, env.compartment() != null && !bad);
        if (suit && bad && !suitPowered && !exempt && player.isAlive()) temperatureEffects(player, -40);
        fr.wecraft.rebirth.suit.Suit.syncIfChanged(player);

        // Respiration : consomme l'O2 du compartiment (ou du lifepack) et rejette du CO2 dans la pièce
        Compartment c = env.compartment();
        if (c != null && player.isAlive()) {
            Thermal.addJoules(c, 100); // un corps ≈ 100 W
            if (!exempt && !suit && !isProtected(player)) temperatureEffects(player, c.temperature() + fr.wecraft.rebirth.food.Rations.thermalBias(player));
        }
        if (c != null && !exempt && player.isAlive() && !(suit && bad)) {
            double used = lifepack ? rate : Math.min(RebirthConfig.O2_CONSUMPTION_MOL_PER_SECOND.get(), c.o2Moles());
            if (!lifepack) c.addO2(-used);
            c.addCo2(used * RebirthConfig.RESPIRATORY_QUOTIENT.get());
        }

        if (!exempt && !isProtected(player)) {
            if (env.managed()) {
                if (suit) { if (bad && !suitAir) suffocate(player); }
                else if (lifepack) bodyExposure(player, env);
                else applyAtmosphereEffects(player, env);
            }
            if (gravity != null) applyGForceEffects(player, gravity.length());
        }

        // Alerte de réserve basse (toutes les 10 s)
        if (suit && bad && (player.tickCount / 20) % 10 == 0) {
            double f = EvaSuitItem.fraction(player);
            if (f >= 0 && f < 0.2)
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(String.format(java.util.Locale.ROOT,
                        "%s : O₂ %d %% — regagnez un sas.", kind.label, Math.round(f * 100))).withStyle(net.minecraft.ChatFormatting.RED), true);
        }

        PacketDistributor.sendToPlayer(player, EnvironmentPayload.of(env, gravity, player.serverLevel()));
    }

    private static void vacuumWear(ServerPlayer p, SuitKind k) {
        double before = SuitKind.integrity(p);
        SuitKind.wear(p, 1.0 / k.vacuum);
        double now = SuitKind.integrity(p);
        for (double step : new double[]{0.75, 0.5, 0.25, 0.1}) if (before > step && now <= step) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal(k.label + " : le vide la ronge, étanchéité " + Math.round(now * 100) + " % (environ " + Math.round(now * k.vacuum) + " s).")
                    .withStyle(step <= 0.25 ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GOLD), true);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1.7f);
        }
        if (before > 0 && now <= 0) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal(k.label + " percée : vous êtes exposé au vide !").withStyle(net.minecraft.ChatFormatting.RED), false);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.7f);
        }
    }

    /** Air respirable sans assistance : assez d'O₂ et de pression. */
    public static boolean breathable(Environment env) {
        return env.o2KPa() >= RebirthConfig.HYPOXIA_KPA.get() && env.pressureKPa() >= RebirthConfig.LOW_PRESSURE_KPA.get()
                && env.co2KPa() <= RebirthConfig.CO2_TOXIC_KPA.get();
    }

    /** Point d'extension : combinaisons spatiales, casques, etc. (à venir). */
    public static boolean isProtected(ServerPlayer player) {
        return false;
    }

    /** Froid et chaleur ambiants. */
    private static void temperatureEffects(ServerPlayer p, double t) {
        if (t < 0) {
            p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + (t < -30 ? 60 : 30)));
            effect(p, MobEffects.MOVEMENT_SLOWDOWN, t < -30 ? 1 : 0);
        } else if (t > 45) {
            p.causeFoodExhaustion(t > 60 ? 1.2f : 0.4f);
            effect(p, MobEffects.WEAKNESS, 0);
            if (t > 60) p.hurt(p.damageSources().hotFloor(), (float) Math.min(4, (t - 60) / 10 + 1));
        }
    }

    /** Combinaison étanche sans O₂ : asphyxie. */
    private static void suffocate(ServerPlayer player) {
        player.hurt(source(player, ASPHYXIA), 2.0f);
        effect(player, MobEffects.MOVEMENT_SLOWDOWN, 2);
        effect(player, MobEffects.CONFUSION, 0);
    }

    /** Lifepack sans combinaison : on respire, mais le corps subit la décompression. */
    private static void bodyExposure(ServerPlayer player, Environment env) {
        double total = env.pressureKPa();
        if (total < RebirthConfig.DECOMPRESSION_KPA.get()) {
            player.hurt(source(player, DECOMPRESSION), RebirthConfig.LIFEPACK_VACUUM_DAMAGE.get().floatValue());
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 1);
        } else if (total < RebirthConfig.LOW_PRESSURE_KPA.get()) {
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 0);
        }
    }

    private static void applyAtmosphereEffects(ServerPlayer player, Environment env) {
        double pO2 = env.o2KPa();
        double total = env.pressureKPa();
        double pCo2 = env.co2KPa();

        // Oxygène
        if (pO2 < RebirthConfig.ASPHYXIA_KPA.get()) {
            player.hurt(source(player, ASPHYXIA), 2.0f);
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 2);
            effect(player, MobEffects.CONFUSION, 0);
        } else if (pO2 < RebirthConfig.SEVERE_HYPOXIA_KPA.get()) {
            player.hurt(source(player, ASPHYXIA), 1.0f);
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 1);
            effect(player, MobEffects.WEAKNESS, 1);
            effect(player, MobEffects.CONFUSION, 0);
        } else if (pO2 < RebirthConfig.HYPOXIA_KPA.get()) {
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 0);
            effect(player, MobEffects.DIG_SLOWDOWN, 0);
        }

        // Pression totale
        if (total < RebirthConfig.DECOMPRESSION_KPA.get()) {
            player.hurt(source(player, DECOMPRESSION), 3.0f);
        } else if (total < RebirthConfig.LOW_PRESSURE_KPA.get()) {
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 0);
        }

        // CO2
        if (pCo2 > RebirthConfig.CO2_TOXIC_KPA.get()) {
            player.hurt(source(player, ASPHYXIA), 1.0f);
            effect(player, MobEffects.CONFUSION, 0);
            effect(player, MobEffects.WEAKNESS, 1);
        } else if (pCo2 > RebirthConfig.CO2_WARNING_KPA.get()) {
            effect(player, MobEffects.WEAKNESS, 0);
        }
    }

    /**
     * Effets d'une gravité soutenue sur l'organisme :
     *  > heavy    : corps lourd — lenteur, faim accrue
     *  > strain   : effort intense — lenteur II, minage ralenti, faiblesse
     *  > greyout  : voile gris — assombrissement, lenteur III, dégâts légers
     *  > blackout : perte de connaissance — cécité, dégâts importants
     */
    private static void applyGForceEffects(ServerPlayer player, double g) {
        if (g > 1.0) {
            player.causeFoodExhaustion((float) ((g - 1.0) * RebirthConfig.G_EXHAUSTION_PER_G.get()));
        }
        if (g > RebirthConfig.G_BLACKOUT.get()) {
            effect(player, MobEffects.BLINDNESS, 0);
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 3);
            effect(player, MobEffects.DIG_SLOWDOWN, 2);
            effect(player, MobEffects.WEAKNESS, 2);
            player.hurt(source(player, G_FORCE), 3.0f);
        } else if (g > RebirthConfig.G_GREYOUT.get()) {
            effect(player, MobEffects.DARKNESS, 0);
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 2);
            effect(player, MobEffects.DIG_SLOWDOWN, 1);
            effect(player, MobEffects.WEAKNESS, 1);
            player.hurt(source(player, G_FORCE), 1.0f);
        } else if (g > RebirthConfig.G_STRAIN.get()) {
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 1);
            effect(player, MobEffects.DIG_SLOWDOWN, 0);
            effect(player, MobEffects.WEAKNESS, 0);
        } else if (g > RebirthConfig.G_HEAVY.get()) {
            effect(player, MobEffects.MOVEMENT_SLOWDOWN, 0);
        }
    }

    /** Retire tous les modificateurs Rebirth (déconnexion, changement de dimension...). */
    public static void clear(ServerPlayer player) {
        GravityField.clear(player);
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, false, false, true));
    }

    private static DamageSource source(ServerPlayer player, ResourceKey<DamageType> key) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    private LifeSupport() {}
}
