package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alientech.AttenuatorAmount;
import com.mercuriusxeno.goo.block.alientech.AttenuatorSignal;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import net.minecraft.core.Direction;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Under each up elevator of the hollow spire, the twin towers and the shaft bunker runs a hidden chain of attenuators
 * into the block beneath it: read back to front through the attenuator's output function, the chain outputs the
 * elevator's level, each attenuator holds the output it gives, the chain is as short as a brute-force search over
 * 1, 2, 4 and 8, adding and subtracting, finds for that level, and a part stands over every attenuator, hiding it.
 * The laid states, no redstone block among them, are read in world by EldritchElevatorChainTests.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 */
class EldritchElevatorChainsTest {

    private static final long[] SEEDS = LongStream.range(0, 48).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    private static final int LONGEST_SEARCHED = 4;
    private static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST);

    @ParameterizedTest
    @EnumSource(value = BuildingVarietal.class, names = {"HOLLOW", "TWIN", "SHAFT"})
    void everyUpElevatorIsHeldAtItsLevelByTheFewestHiddenAttenuators(BuildingVarietal varietal) {
        for (long seed : SEEDS) {
            List<Block> design = EldritchBuildings.design(varietal, seed, 1);
            Map<List<Integer>, Block> blocks = new HashMap<>();
            design.forEach(block -> blocks.put(spot(block.dx(), block.dy(), block.dz()), block));
            for (Block up : design.stream().filter(block -> block.part() == Part.ELEVATOR_UP).toList()) {
                assertChainHolds(varietal + " seed " + seed, blocks, up);
            }
        }
    }

    private static void assertChainHolds(String building, Map<List<Integer>, Block> blocks, Block up) {
        String elevator = building + " up elevator at " + spot(up.dx(), up.dy(), up.dz());
        int level = up.wiring().signal();
        assertTrue(level > 0, elevator + " should hold a level");
        Block beneath = blocks.get(spot(up.dx(), up.dy() - 1, up.dz()));
        assertNotNull(beneath, elevator + " should stand on a block the chain feeds");
        assertNotEquals(Part.AIR, beneath.part(), elevator + " should stand on a solid block");
        List<Block> chain = chainInto(blocks, beneath);
        int output = 0;
        for (Block attenuator : chain) {
            Block over = blocks.get(spot(attenuator.dx(), attenuator.dy() + 1, attenuator.dz()));
            assertTrue(over != null && over.part() != Part.AIR, elevator + " attenuator at " + spot(attenuator.dx(),
                    attenuator.dy(), attenuator.dz()) + " should be hidden under a part, stands under " + over);
            output = AttenuatorSignal.outputOf(output, attenuator.wiring().amount().levels(),
                    attenuator.wiring().subtracting());
            assertEquals(output, attenuator.wiring().signal(), elevator + " attenuator at " + spot(attenuator.dx(),
                    attenuator.dy(), attenuator.dz()) + " should hold the output it gives");
        }
        assertEquals(level, output, elevator + "'s chain of " + chain.size() + " should output its level");
        assertEquals(fewestFor(level), chain.size(), elevator + "'s chain should be the fewest for level " + level);
    }

    /** The attenuators feeding a block, back to front: each one's front meets the next, the last's meets the block. */
    private static List<Block> chainInto(Map<List<Integer>, Block> blocks, Block fed) {
        List<Block> frontToBack = new ArrayList<>();
        Block front = fed;
        for (Block feeding = feeding(blocks, front); feeding != null; feeding = feeding(blocks, front)) {
            frontToBack.add(feeding);
            front = feeding;
        }
        List<Block> backToFront = new ArrayList<>(frontToBack);
        Collections.reverse(backToFront);
        return backToFront;
    }

    /** The attenuator beside a block whose front faces it, if one does. */
    private static Block feeding(Map<List<Integer>, Block> blocks, Block fed) {
        for (Direction side : SIDES) {
            Block beside = blocks.get(spot(fed.dx() + side.getStepX(), fed.dy(), fed.dz() + side.getStepZ()));
            if (beside != null && beside.part() == Part.ATTENUATOR && beside.wiring().back() == side) {
                return beside;
            }
        }
        return null;
    }

    /** The fewest attenuators, each 1, 2, 4 or 8, adding or subtracting, that chained from no signal output a level. */
    private static int fewestFor(int level) {
        List<Integer> reached = List.of(0);
        for (int length = 1; length <= LONGEST_SEARCHED; length++) {
            List<Integer> next = new ArrayList<>();
            for (int input : reached) {
                for (AttenuatorAmount amount : AttenuatorAmount.values()) {
                    for (boolean subtracting : new boolean[] {false, true}) {
                        next.add(AttenuatorSignal.outputOf(input, amount.levels(), subtracting));
                    }
                }
            }
            if (next.contains(level)) {
                return length;
            }
            reached = next;
        }
        return Integer.MAX_VALUE;
    }

    private static List<Integer> spot(int dx, int dy, int dz) {
        return List.of(dx, dy, dz);
    }
}
