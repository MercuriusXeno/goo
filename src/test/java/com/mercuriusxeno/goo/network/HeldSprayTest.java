package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.ability.Delivery;
import com.mercuriusxeno.goo.item.SprayerFlow;
import com.mercuriusxeno.goo.item.SprayerNozzle;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.type.GooTypes;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A sprayed coned stream under a nozzle takes the nozzle's cone and reach and nothing else: Wide's doubled goo and
 * Mist's one layer stay residual rules, so Wide and Mist trigger as often as Spray at one flow
 * (decision nozzles-scale-a-sprayed-abilitys-cone-and-reach). Petrify's delivery is its shipped file.
 */
class HeldSprayTest {

    private static final double NEAR = 1e-9;

    private final Delivery petrify = AbilityJson.decode("rock_petrify").delivery();

    @Test
    void wideAndMistTakeTheNozzlesConeAndReachAtSpraysCadence() {
        HeldSpray spray = sprayThrough(SprayerNozzle.SPRAY);

        for (SprayerNozzle nozzle : List.of(SprayerNozzle.WIDE, SprayerNozzle.MIST)) {
            HeldSpray through = sprayThrough(nozzle);

            assertEquals(spray.intervalDivisor(), through.intervalDivisor(), nozzle + "'s beats");
            assertEquals(nozzle.shape(petrify.coneDegrees()), through.shapeOf(petrify), nozzle + "'s cone");
            assertEquals(petrify.range() * nozzle.reachScale(), through.reaching(petrify).range(), NEAR,
                    nozzle + "'s reach");
        }
    }

    @Test
    void jetCarriesASprayedStreamItsReachMultipleFarther() {
        assertEquals(petrify.range() * SprayerNozzle.JET.reachScale(),
                sprayThrough(SprayerNozzle.JET).reaching(petrify).range(), NEAR);
        assertEquals(petrify.livingReach() * SprayerNozzle.JET.reachScale(),
                sprayThrough(SprayerNozzle.JET).reaching(petrify).livingReach(), NEAR);
    }

    private HeldSpray sprayThrough(SprayerNozzle nozzle) {
        return HeldSpray.ofSprayer(new SprayerSetting(Optional.of(GooTypes.ROCK), Optional.empty(),
                SprayerFlow.HIGH, nozzle), petrify);
    }
}
