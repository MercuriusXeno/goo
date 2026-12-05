package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alientech.AttenuatorAmount;
import net.minecraft.core.Direction;
import java.util.function.UnaryOperator;

/**
 * The redstone a building's block is laid with, since worldgen places with no neighbour update: the signal it holds,
 * an up elevator's level or an attenuator's output, and for an attenuator the back its input reads and the dial set
 * on it.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 *
 * @param signal      the signal the block holds, 0 to 15
 * @param back        an attenuator's back, facing south in its building's design until the building is turned
 * @param amount      an attenuator's amount
 * @param subtracting whether an attenuator subtracts its amount
 */
public record Wiring(int signal, Direction back, AttenuatorAmount amount, boolean subtracting) {

    /** A block laid with no signal. */
    public static final Wiring NONE = new Wiring(0, Direction.SOUTH, AttenuatorAmount.ONE, false);

    /**
     * An up elevator held at a level.
     *
     * @param level the level, 1 to 15
     * @return its wiring
     */
    static Wiring elevator(int level) {
        return new Wiring(level, Direction.SOUTH, AttenuatorAmount.ONE, false);
    }

    /**
     * The wiring with its back turned as its building turns.
     *
     * @param turn the turn its building takes
     * @return the turned wiring
     */
    Wiring turned(UnaryOperator<Direction> turn) {
        return new Wiring(signal, turn.apply(back), amount, subtracting);
    }
}
