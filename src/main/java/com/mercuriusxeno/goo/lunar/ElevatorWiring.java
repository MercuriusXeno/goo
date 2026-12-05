package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alientech.AttenuatorChain;
import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wires a shaped building's up elevators: each is held at the level whose reach meets the floor its rider steps off
 * onto, four blocks a level, by the fewest attenuators hidden under its floor. They run north into a breccia block
 * beneath the elevator, each resting on breccia, and every one is laid holding the output its chain gives, since
 * worldgen places with no neighbour update. Down elevators keep no wiring and run unpowered at full strength.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 * decision building-shaft-heights-are-increments-of-four
 */
final class ElevatorWiring {

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private ElevatorWiring() {
    }

    /**
     * The building with its up elevators wired.
     *
     * @param blocks the shaped building's blocks
     * @return its blocks, each up elevator held at its level over its hidden chain
     */
    static List<Block> wire(List<Block> blocks) {
        Map<Spot, Block> laid = new LinkedHashMap<>();
        blocks.forEach(block -> laid.put(Spot.of(block), block));
        blocks.stream().filter(block -> block.part() == Part.ELEVATOR_UP).forEach(up -> wireUp(laid, up));
        return new ArrayList<>(laid.values());
    }

    /**
     * Holds one up elevator at its level and lays its chain under it, the chain's back farthest south.
     *
     * @param laid every block laid so far, by spot
     * @param up   the up elevator
     */
    private static void wireUp(Map<Spot, Block> laid, Block up) {
        int level = riseOf(laid, up) / ElevatorColumn.BLOCKS_PER_LEVEL;
        List<AttenuatorChain.Step> chain = AttenuatorChain.fewestFor(level);
        if (chain.isEmpty()) {
            return;
        }
        int under = up.dy() - 1;
        lay(laid, new Block(up.dx(), up.dy(), up.dz(), Part.ELEVATOR_UP, Wiring.elevator(level)));
        lay(laid, new Block(up.dx(), under, up.dz(), Part.BRECCIA));
        for (int link = 0; link < chain.size(); link++) {
            AttenuatorChain.Step step = chain.get(link);
            int output = AttenuatorChain.outputOf(chain.subList(0, link + 1));
            int dz = up.dz() + chain.size() - link;
            lay(laid, new Block(up.dx(), under, dz, Part.ATTENUATOR,
                    new Wiring(output, Direction.SOUTH, step.amount(), step.subtracting())));
            lay(laid, new Block(up.dx(), under - 1, dz, Part.BRECCIA));
        }
    }

    private static void lay(Map<Spot, Block> laid, Block block) {
        laid.put(Spot.of(block), block);
    }

    /**
     * How far an up elevator lifts its rider: from its top face to the course its rider's feet stand on stepping off,
     * the highest course of open air over it beside which a floor stands with open air over it.
     *
     * @param laid every block laid, by spot
     * @param up   the up elevator
     * @return the rise in blocks, zero where no floor stands beside its shaft
     */
    static int riseOf(Map<Spot, Block> laid, Block up) {
        int top = up.dy() + 1;
        while (partAt(laid, up.dx(), top + 1, up.dz()) == Part.AIR) {
            top++;
        }
        for (int course = top; course > up.dy(); course--) {
            if (stepsOffAt(laid, up, course)) {
                return course - (up.dy() + 1);
            }
        }
        return 0;
    }

    private static boolean stepsOffAt(Map<Spot, Block> laid, Block up, int course) {
        for (int[] side : SIDES) {
            int x = up.dx() + side[0];
            int z = up.dz() + side[1];
            Part under = partAt(laid, x, course - 1, z);
            Part over = partAt(laid, x, course + 1, z);
            boolean floor = under != null && under != Part.AIR;
            if (floor && partAt(laid, x, course, z) == Part.AIR && (over == null || over == Part.AIR)) {
                return true;
            }
        }
        return false;
    }

    private static Part partAt(Map<Spot, Block> laid, int dx, int dy, int dz) {
        Block block = laid.get(new Spot(dx, dy, dz));
        return block == null ? null : block.part();
    }

    /**
     * A block's place in its building.
     *
     * @param dx its offset east
     * @param dy its offset up
     * @param dz its offset south
     */
    record Spot(int dx, int dy, int dz) {

        static Spot of(Block block) {
            return new Spot(block.dx(), block.dy(), block.dz());
        }
    }
}
