package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.program.BladeStep;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A self ability whose program plays its own sound plays no snowball throw on release, nothing having left the hand.
 */
class GooSelfHandlerTest {

    private static final float SHOTEL_DAMAGE = 7f;
    private static final int SHOTEL_DRAIN = 50;

    // defect 59: Blade's release played the snowball throw over the bone place its latch plays
    @Test
    void bladePlaysItsOwnSound() {
        assertTrue(GooSelfHandler.playsItsOwnSound(List.of(new BladeStep(SHOTEL_DAMAGE, SHOTEL_DRAIN))),
                "Blade's latch plays the bone place, so its release should play no throw");
    }

    @Test
    void aProgramWithNoSoundOfItsOwnPlaysTheThrow() {
        assertFalse(GooSelfHandler.playsItsOwnSound(List.of()), "a program with no sound step should play the throw");
    }
}
