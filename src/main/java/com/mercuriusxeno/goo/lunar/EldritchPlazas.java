package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's three plazas, each an open tiled square laid in the ground's top at offsets from its
 * origin, round its centrepiece: an obelisk ring, a switched-on alien machine, or a basin of xeno world goo.
 * decision eldritch-plazas-center-an-obelisk-ring-a-machine-or-a-goo-fountain
 */
public final class EldritchPlazas {

    /** A plaza's square reaches this far round its centre: nine by nine. */
    public static final int SQUARE_REACH = 4;
    /** The machine stands on a glyph plinth three by three, pillars at the corners round it this high. */
    private static final int PLINTH_REACH = 1;
    public static final int MACHINE_COURSE = 2;
    public static final int CORNER = 2;
    private static final int CORNER_TOP = 3;
    /** The fountain's basin: a stone rim round a pit three by three of xeno goo over a tile floor. */
    private static final int RIM = 2;
    private static final int BASIN_FLOOR = -1;
    /** A plaza's front, where its path starts, south of its origin. */
    private static final int PLAZA_FRONT = SQUARE_REACH + 1;

    private EldritchPlazas() {
    }

    /**
     * The design of one plaza.
     *
     * @param varietal the plaza's varietal
     * @param seed     the building's seed, which sets what an obelisk ring's centre holds
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, long seed) {
        List<Block> blocks = square();
        switch (varietal) {
            case RING_PLAZA -> blocks.addAll(EldritchObelisks.design(BuildingVarietal.RING, seed));
            case MACHINE_PLAZA -> addMachine(blocks);
            default -> addFountain(blocks);
        }
        return blocks;
    }

    /**
     * How far south of a plaza's origin the cell past its square lies, where its path starts.
     *
     * @return the distance south
     */
    static int front() {
        return PLAZA_FRONT;
    }

    private static List<Block> square() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -SQUARE_REACH; dx <= SQUARE_REACH; dx++) {
            for (int dz = -SQUARE_REACH; dz <= SQUARE_REACH; dz++) {
                blocks.add(new Block(dx, 0, dz, Part.FLOOR));
            }
        }
        return blocks;
    }

    /**
     * Adds a machine plaza's centrepiece: a plinth of glyphs holding the building's alien tech switched on, alien
     * pillars standing at its corners.
     *
     * @param blocks the plaza's blocks so far
     */
    private static void addMachine(List<Block> blocks) {
        for (int dx = -PLINTH_REACH; dx <= PLINTH_REACH; dx++) {
            for (int dz = -PLINTH_REACH; dz <= PLINTH_REACH; dz++) {
                blocks.add(new Block(dx, 1, dz, Part.TRIM));
            }
        }
        blocks.add(new Block(0, MACHINE_COURSE, 0, Part.TECH));
        for (int dx = -CORNER; dx <= CORNER; dx += CORNER + CORNER) {
            for (int dz = -CORNER; dz <= CORNER; dz += CORNER + CORNER) {
                for (int dy = 1; dy <= CORNER_TOP; dy++) {
                    blocks.add(new Block(dx, dy, dz, Part.PILLAR));
                }
            }
        }
    }

    /**
     * Adds a fountain plaza's centrepiece: a rim of plain stone round a basin where xeno world goo wells up, its cells
     * standing in a pit over a tile floor.
     *
     * @param blocks the plaza's blocks so far
     */
    private static void addFountain(List<Block> blocks) {
        for (int dx = -RIM; dx <= RIM; dx++) {
            for (int dz = -RIM; dz <= RIM; dz++) {
                boolean rim = Math.abs(dx) == RIM || Math.abs(dz) == RIM;
                if (rim) {
                    blocks.add(new Block(dx, 1, dz, Part.WALL));
                } else {
                    blocks.add(new Block(dx, BASIN_FLOOR, dz, Part.FLOOR));
                    blocks.add(new Block(dx, 0, dz, Part.XENO_GOO));
                }
            }
        }
    }
}
