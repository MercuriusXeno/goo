package com.mercuriusxeno.goo.block.ability;

import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Dregs' cell binding holds Dire's goo, laid by dire_dregs.
 * decision dregs-is-dires-residual-a-passive-doom
 */
class DregsCellBindingTest {

    @Test
    void dregsBindsDireGooToDireDregs() {
        assertEquals(GooTypes.DIRE, CellBinding.DREGS.gooType());
        assertEquals(Identifier.fromNamespaceAndPath("goo", "dire_dregs"), CellBinding.DREGS.layingAbility());
    }
}
