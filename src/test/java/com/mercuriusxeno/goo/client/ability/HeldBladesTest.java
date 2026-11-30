package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.Delivery;
import com.mercuriusxeno.goo.item.GooGloveItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The glove a player casts from grips Blade's shotel while the server holds one latched for that player, so its item
 * model draws the hand gripping the shotel; another stack, another player's glove, or the glove once the shotel
 * dissolves draws as it did.
 * decision blade-forms-a-bone-shotel-in-hand
 */
class HeldBladesTest {

    private static final int CASTER = 41;
    private static final int OTHER = 42;
    /** Blade's charge in ticks, osseous_blade.json's max_ticks. */
    private static final int BLADE_CHARGE_TICKS = 20;
    /** The game tick a whole Blade hold is let go. */
    private static final long RELEASED_AT = 1_000L;

    private final Player caster = mock(Player.class);
    private final Player other = mock(Player.class);
    private final ItemStack glove = gloveStack();
    private final ItemStack otherGlove = gloveStack();
    private final ItemStack sword = mock(ItemStack.class);

    private static ItemStack gloveStack() {
        ItemStack stack = mock(ItemStack.class);
        when(stack.getItem()).thenReturn(mock(GooGloveItem.class));
        return stack;
    }

    @BeforeEach
    void eachPlayerHoldsAGlove() {
        when(caster.getId()).thenReturn(CASTER);
        when(caster.getMainHandItem()).thenReturn(glove);
        when(caster.getOffhandItem()).thenReturn(sword);
        when(other.getId()).thenReturn(OTHER);
        when(other.getMainHandItem()).thenReturn(otherGlove);
        when(other.getOffhandItem()).thenReturn(sword);
        HeldBlades.standing(CASTER, true);
    }

    @AfterEach
    void forgetTheShotels() {
        HeldBlades.clear();
    }

    @Test
    void theGloveHoldingTheShotelGripsIt() {
        assertTrue(HeldBlades.bladedIn(caster, glove));
    }

    @Test
    void anotherStackOfTheCastersGripsNothing() {
        assertFalse(HeldBlades.bladedIn(caster, sword));
    }

    @Test
    void anotherPlayersGloveGripsNothing() {
        assertFalse(HeldBlades.bladedIn(other, otherGlove));
    }

    @Test
    void theGloveGripsNothingOnceTheShotelDissolves() {
        HeldBlades.standing(CASTER, false);
        assertFalse(HeldBlades.bladedIn(caster, glove));
    }

    @Test
    void aStackWithNoHolderGripsNothing() {
        assertFalse(HeldBlades.bladedIn(null, glove));
    }

    private static Delivery chargingFor(int chargeTicks) {
        Delivery delivery = mock(Delivery.class);
        when(delivery.charges()).thenReturn(true);
        when(delivery.chargeTicks()).thenReturn(chargeTicks);
        return delivery;
    }

    // blade-shotel-grows-diagonally-out-of-its-handle: the share advances every rendered frame, not once a tick
    @Test
    void theShotelFormsEveryFrameAsTheHoldFillsBladesCharge() {
        Delivery blade = chargingFor(BLADE_CHARGE_TICKS);
        for (int heldTicks : new int[] {1, 10, 19}) {
            for (float partialTick : new float[] {0f, 0.5f, 0.99f}) {
                assertEquals((heldTicks + partialTick) / BLADE_CHARGE_TICKS,
                        HeldBlades.formingShare(true, blade, heldTicks, partialTick), 1e-6f,
                        "held " + heldTicks + " ticks and " + partialTick + " of the next");
            }
        }
        assertEquals(1f, HeldBlades.formingShare(true, blade, BLADE_CHARGE_TICKS, 0.5f), "the whole hold");
        assertEquals(0f, HeldBlades.formingShare(true, blade, 0, 0.5f), "no hold");
        assertEquals(0f, HeldBlades.formingShare(false, blade, BLADE_CHARGE_TICKS, 0f), "another selection");
    }

    @Test
    void theFirstHeldFrameShowsTheHilt() {
        assertEquals(HeldBlades.FIRST_SLIVER, HeldBlades.formingShare(true, chargingFor(1_000), 1, 0f),
                "a hold's first frame should show at least the sliver of the hilt");
    }

    @Test
    void aWholeHoldAwaitingTheLatchReadsWholeMidFrame() {
        HeldBlades.releasedWhole(RELEASED_AT);
        assertEquals(1f, HeldBlades.shownFormedAt(HeldBlades.formingShare(true, chargingFor(BLADE_CHARGE_TICKS), 0,
                0.5f), RELEASED_AT + 1), "a whole hold let go should show the shotel whole until the latch");
    }

    // defect 59: the hold let go read no shotel until the server's latch came back, and the glove showed its blob
    @Test
    void aWholeHoldLetGoShowsTheShotelWholeUntilTheLatchComesBack() {
        HeldBlades.releasedWhole(RELEASED_AT);

        assertEquals(1f, HeldBlades.shownFormedAt(0f, RELEASED_AT + 1),
                "the tick after a whole hold is let go, before the server's latch, should show the shotel whole");
        assertEquals(0f, HeldBlades.shownFormedAt(0f, RELEASED_AT + HeldBlades.LATCH_WAIT_TICKS + 1),
                "a latch the server never sent should show no shotel once the wait runs out");
    }

    @Test
    void theLatchComingBackEndsTheWait() {
        HeldBlades.releasedWhole(RELEASED_AT);
        HeldBlades.latchAnswered();

        assertEquals(0f, HeldBlades.shownFormedAt(0f, RELEASED_AT + 1),
                "once the server answers, its latch alone should show the shotel");
    }
}
