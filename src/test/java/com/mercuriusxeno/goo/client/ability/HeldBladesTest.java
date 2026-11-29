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

    @Test
    void theShotelFormsAsTheHoldFillsBladesCharge() {
        Delivery delivery = mock(Delivery.class);
        when(delivery.chargeShare(BLADE_CHARGE_TICKS / 2)).thenReturn(0.5f);
        when(delivery.chargeShare(BLADE_CHARGE_TICKS)).thenReturn(1f);
        when(delivery.chargeShare(1)).thenReturn(0f);

        assertEquals(0.5f, HeldBlades.formingShare(true, delivery, BLADE_CHARGE_TICKS / 2), "half the hold");
        assertEquals(1f, HeldBlades.formingShare(true, delivery, BLADE_CHARGE_TICKS), "the whole hold");
        assertTrue(HeldBlades.formingShare(true, delivery, 1) > 0f, "the first held tick should show the hilt");
        assertEquals(0f, HeldBlades.formingShare(true, delivery, 0), "no hold");
        assertEquals(0f, HeldBlades.formingShare(false, delivery, BLADE_CHARGE_TICKS), "another selection");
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
