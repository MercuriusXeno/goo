package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.item.GooGloveItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
}
