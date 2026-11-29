package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.typhoon.PneumaBreathing;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;

/**
 * Each breath a living thing takes, as NeoForge's breathe event hands it.
 * A player in lunar breathes as one whose eyes are under water: the air
 * drains a breath a tick, and when it runs out the player suffocates,
 * taking goo:lunar_suffocation where drowning would land, on drowning's
 * cadence, with the plain hurt sound and its own death message; under
 * water, in lunar too, drowning stands as vanilla's. Water breathing, a
 * turtle helmet and an invulnerable player hold the air as they do
 * underwater; a mount carries its rider across lunar, since only a real
 * fluid dismounts. A player's Pneuma answers each breath taken while the
 * player cannot breathe, before the vanilla air does.
 * decision astral-air-drains-as-underwater
 * decision diagnose-and-correct-the-drowning-sound-on-moon-suffocation
 * pneuma-overfills-the-air-meter-with-a-brief-airless-immunity
 * decision minecraft-26-3-update-is-a-port-to-parity
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class LunarBreathing {

    /**
     * Lunar suffocation's own damage type, in every tag drown sits in but drowning's own, so its sound is the plain
     * hurt and its death message reads "suffocated in the void".
     * decision diagnose-and-correct-the-drowning-sound-on-moon-suffocation
     */
    public static final ResourceKey<DamageType> LUNAR_SUFFOCATION_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_suffocation"));

    private LunarBreathing() {
    }

    /**
     * Drains a lunar player's air as under water, then lets Pneuma cover the breath.
     *
     * @param event the breathe event
     */
    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        LivingEntity living = event.getEntity();
        if (Lunar.isAirless(living)) {
            boolean holds = holdsTheAirUnderwater(living);
            event.setCanBreathe(holds);
            if (holds) {
                event.setRefillAirAmount(0);
            }
        }
        if (!event.canBreathe() && living instanceof Player player && PneumaBreathing.coversBreath(player)) {
            event.setConsumeAirAmount(0);
        }
    }

    /**
     * Deals the hit of a lunar player out of air, its eyes out of any fluid it drowns in, as goo:lunar_suffocation
     * in drown's place, the same amount on the same tick; NeoForge then resets the air as it does for drowning.
     * decision diagnose-and-correct-the-drowning-sound-on-moon-suffocation
     *
     * @param event the drown event
     */
    @SubscribeEvent
    public static void onDrown(LivingDrownEvent event) {
        LivingEntity living = event.getEntity();
        if (!hurtsThisTick(event) || !suffocates(living) || !(living.level() instanceof ServerLevel level)) {
            return;
        }
        float damage = event.getDamageAmount();
        event.setDamageAmount(0);
        living.hurtServer(level, living.damageSources().source(LUNAR_SUFFOCATION_DAMAGE), damage);
    }

    // The drown event hits only on the tick the air crosses the threshold, and not where a listener zeroed the hit.
    private static boolean hurtsThisTick(LivingDrownEvent event) {
        return event.isDrowning() && event.getDamageAmount() > 0;
    }

    // Out of air in lunar with its eyes out of water, a player suffocates rather than drowns.
    private static boolean suffocates(LivingEntity living) {
        return Lunar.isAirless(living) && !eyesInADrowningFluid(living);
    }

    // NeoForge's own test of whether eyes under water keep their air.
    private static boolean holdsTheAirUnderwater(LivingEntity living) {
        return MobEffectUtil.hasWaterBreathing(living) || !living.canDrownInFluidType(NeoForgeMod.WATER_TYPE.value())
                || living instanceof Player player && player.getAbilities().invulnerable;
    }

    // NeoForge's own test of whether a thing out of air is drowning in the fluid at its eyes.
    private static boolean eyesInADrowningFluid(LivingEntity living) {
        return living.getFluidInteraction().isEyeInFluidMatching(living,
                (entity, fluid, height) -> entity.canDrownInFluidType(fluid));
    }
}
