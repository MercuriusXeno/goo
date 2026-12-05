package com.mercuriusxeno.goo.block.alientech;

import java.util.ArrayList;
import java.util.List;

/**
 * The fewest attenuators that chained back to front from no signal output a level, subtracting where that takes
 * fewer: 7 as an adding 8 into a subtracting 1 rather than 4, 2 and 1 adding.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 */
public final class AttenuatorChain {

    /** The longest chain searched, which every level 1 to 15 is reached within. */
    private static final int LONGEST = 4;
    /** Each attenuator's settings in the order a tie between chains of one length is broken: adding first, big first. */
    private static final List<Step> STEPS = steps();

    private AttenuatorChain() {
    }

    /**
     * One attenuator in a chain: its amount and whether it subtracts.
     *
     * @param amount      its amount
     * @param subtracting whether it subtracts
     */
    public record Step(AttenuatorAmount amount, boolean subtracting) {
    }

    /**
     * The fewest attenuators whose chain outputs a level, and among those the one subtracting least.
     *
     * @param level the level, 1 to 15
     * @return the chain, back to front, empty for a level no chain reaches
     */
    public static List<Step> fewestFor(int level) {
        for (int length = 1; length <= LONGEST; length++) {
            List<Step> best = null;
            for (List<Step> chain : chainsOf(length)) {
                if (outputOf(chain) == level && (best == null || subtractions(chain) < subtractions(best))) {
                    best = chain;
                }
            }
            if (best != null) {
                return best;
            }
        }
        return List.of();
    }

    /**
     * The signal a chain outputs from no signal at its back.
     *
     * @param chain the chain, back to front
     * @return its output, 0 to 15
     */
    public static int outputOf(List<Step> chain) {
        int output = 0;
        for (Step step : chain) {
            output = AttenuatorSignal.outputOf(output, step.amount().levels(), step.subtracting());
        }
        return output;
    }

    private static long subtractions(List<Step> chain) {
        return chain.stream().filter(Step::subtracting).count();
    }

    private static List<List<Step>> chainsOf(int length) {
        List<List<Step>> chains = List.of(List.of());
        for (int link = 0; link < length; link++) {
            List<List<Step>> longer = new ArrayList<>();
            for (List<Step> chain : chains) {
                for (Step step : STEPS) {
                    List<Step> extended = new ArrayList<>(chain);
                    extended.add(step);
                    longer.add(extended);
                }
            }
            chains = longer;
        }
        return chains;
    }

    private static List<Step> steps() {
        List<Step> steps = new ArrayList<>();
        for (boolean subtracting : new boolean[] {false, true}) {
            for (int index = AttenuatorAmount.values().length - 1; index >= 0; index--) {
                steps.add(new Step(AttenuatorAmount.values()[index], subtracting));
            }
        }
        return List.copyOf(steps);
    }
}
