package com.mercuriusxeno.goo.ability.typhoon;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.data.GooValueTable;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pneuma's loaded ability definition charges 1 goo for each tick it is held.
 * pneuma-costs-one-goo-per-tick-to-fill-the-air
 */
class PneumaAbilityTest {

    private static final String PNEUMA = "typhoon_pneuma";

    @Test
    void pneumaChargesOneGooForEachTickHeld() {
        AbilityDefinition pneuma = AbilityJson.decode(PNEUMA);

        double perTick = (double) pneuma.cost().in(GooValueTable.EMPTY) / pneuma.delivery().ticksPerCharge();

        assertEquals(1.0, perTick, 1e-9);
    }
}
