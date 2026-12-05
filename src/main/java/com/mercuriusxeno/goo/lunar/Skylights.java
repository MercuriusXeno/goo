package com.mercuriusxeno.goo.lunar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maria's lava tube skylights, as the blocks each lays round its origin on the ground's top: every skylight carves its
 * own straight tube under its opening, LavaTubes' radius, running off both ways along its axis, floors it in basalt and
 * sets native iron lodes and astral crystal clusters on that floor, then opens its varietal's way into it. A collapsed
 * pit drops a ragged hole 5 to 11 across down to the tube's level with a rubble cone under it; a chain opens three
 * small skylights along the tube; a sinkhole sinks a wide shallow bowl and runs a ramp of broken basalt down into the
 * tube's mouth; a lit skylight opens a small hole over a pool of molten iron ringed with crystal. Offsets run along
 * the tube, up from the ground's top and across the tube. A test reads the design without the game's registries.
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class Skylights {

    /** The tube's radius about its axis: lava tubes' own. */
    static final double TUBE_RADIUS = LavaTubes.TUBE_RADIUS;
    /** The tube's axis lies this far under the ground's top. */
    public static final int AXIS_DEPTH = 6;
    /** The tube's axis runs this far each way from the origin, its ends rounded past it. */
    public static final int TUBE_HALF_LENGTH = MariaSitePlan.SITE_REACH - (int) Math.ceil(TUBE_RADIUS);
    /** The top of the tube's basalt floor, under its lowest air. */
    public static final int FLOOR = -AXIS_DEPTH - (int) Math.floor(TUBE_RADIUS) - 1;
    /** The tube's highest air, under its roof. */
    public static final int CEILING = -AXIS_DEPTH + (int) Math.floor(TUBE_RADIUS);
    /** A collapsed pit's hole runs this far from the origin at least and at most, before its ragged edge. */
    static final int PIT_LEAST_RADIUS = 3;
    static final int PIT_MOST_RADIUS = 5;
    /** A ragged edge cuts the hole in by a block across this share of its eight sectors, of a thousand. */
    private static final int RAGGED_SHARE = 500;
    private static final int SECTORS = 8;
    /** The pit's rubble cone tops out a block under the ground's top, and falls two blocks for each across. */
    public static final int CONE_APEX = -1;
    static final int CONE_FALL = 2;
    /** A chain's skylights stand this far apart along the tube, and reach this far from their centres. */
    public static final int CHAIN_PITCH = 8;
    static final double CHAIN_RADIUS = 1.5;
    /** A sinkhole's bowl reaches this far from the origin, and sinks this deep at its centre. */
    public static final int SINK_RADIUS = 7;
    static final int SINK_DEPTH = 3;
    /** A sinkhole's ramp starts this far back along the tube from the origin, a block under the ground's top. */
    public static final int RAMP_START = -3;
    /** The ramp's top falls a block for each block along, from the bowl down to the tube's floor. */
    public static final int RAMP_TOP_AT_START = -2;
    /** The ramp runs this far across the tube each way. */
    static final int RAMP_HALF_WIDTH = 1;
    /** A lit skylight's hole reaches this far from the origin, and its molten pool this far along the tube. */
    static final double LIT_RADIUS = 2.0;
    static final int POOL_REACH = 1;
    /** The lit skylight's crystal clusters stand this far along the tube past the pool. */
    private static final int LIT_CRYSTAL_REACH = POOL_REACH + 1;
    /** Every skylight's sure lode and cluster stand this far along the tube from the origin, past its middle's works. */
    public static final int DEPOSIT_REACH = TUBE_HALF_LENGTH - 2;
    /** Past the middle, the tube rolls a further deposit this far along it each way. */
    private static final int EXTRA_DEPOSIT_REACH = DEPOSIT_REACH - 2;
    private static final long DEPOSITS = 0x1F83D9ABFB41BD6BL;
    private static final long PIT_SIZE = 0x5BE0CD19137E2179L;
    private static final long RAGGED = 0xCBBB9D5DC1059ED8L;
    private static final long BROKEN = 0x629A292A367CD507L;
    /** A rolled deposit draws bare floor, a lode or a cluster. */
    private static final int DEPOSIT_KINDS = 3;
    private static final int LODE_DRAW = 1;
    private static final int CRYSTAL_DRAW = 2;
    /** A chain holds a skylight over the origin and this many each way along the tube. */
    private static final int CHAIN_LINKS = 1;
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final int PER_MILLE = 1000;

    private Skylights() {
    }

    /**
     * What a skylight's block is.
     */
    public enum Part {
        /** Open air: the tube, the hole, the bowl. */
        AIR,
        /** The tube's basalt floor, and the lining under a pool. */
        FLOOR,
        /** The pit's cone of fallen rubble. */
        RUBBLE,
        /** The sinkhole's ramp of broken basalt, its columns' axes jumbled. */
        BROKEN_BASALT,
        /** A native iron lode set in the tube's floor. */
        NATIVE_IRON,
        /** An astral crystal cluster grown up from the tube's floor. */
        CRYSTAL,
        /** A pool of molten iron in the tube's floor. */
        MOLTEN_IRON
    }

    /**
     * One block of a skylight.
     *
     * @param along  its offset along the tube
     * @param dy     its offset up from the ground's top
     * @param across its offset across the tube
     * @param part   what it is
     * @param roll   its roll, which jumbles a broken basalt column's axis
     */
    public record Block(int along, int dy, int across, Part part, long roll) {
    }

    /**
     * Every block a skylight lays, each once: the tube, its floor and deposits, then its varietal's opening over them.
     *
     * @param kind the skylight
     * @param seed its seed, which sizes and dresses it
     * @return the blocks
     */
    public static List<Block> design(MariaSite kind, long seed) {
        Map<Key, Block> blocks = new LinkedHashMap<>();
        carveTube(blocks);
        setDeposits(blocks, seed);
        switch (kind) {
            case SKYLIGHT_PIT -> collapsePit(blocks, seed);
            case SKYLIGHT_CHAIN -> openChain(blocks);
            case SKYLIGHT_SINKHOLE -> sinkRamp(blocks, seed);
            case SKYLIGHT_LIT -> lightPool(blocks);
        }
        return new ArrayList<>(blocks.values());
    }

    /**
     * Carves the tube's air, every block within its radius of the axis's segment, and floors each column under its
     * lowest air in basalt.
     *
     * @param blocks the design so far
     */
    private static void carveTube(Map<Key, Block> blocks) {
        int reach = (int) Math.ceil(TUBE_RADIUS);
        for (int along = -TUBE_HALF_LENGTH - reach; along <= TUBE_HALF_LENGTH + reach; along++) {
            for (int across = -reach; across <= reach; across++) {
                int lowest = Integer.MAX_VALUE;
                for (int dy = FLOOR + 1; dy <= CEILING; dy++) {
                    double past = Math.max(0, Math.abs(along) - TUBE_HALF_LENGTH);
                    double fromAxis = Math.sqrt(past * past + across * across
                            + (double) (dy + AXIS_DEPTH) * (dy + AXIS_DEPTH));
                    if (fromAxis <= TUBE_RADIUS) {
                        put(blocks, along, dy, across, Part.AIR);
                        lowest = Math.min(lowest, dy);
                    }
                }
                if (lowest != Integer.MAX_VALUE) {
                    put(blocks, along, lowest - 1, across, Part.FLOOR);
                }
            }
        }
    }

    /**
     * Sets the tube floor's deposits: a sure native iron lode at one end and a sure astral crystal cluster at the other,
     * and a lode, a cluster or neither rolled at a spot nearer the middle each way.
     *
     * @param blocks the design so far
     * @param seed   the skylight's seed
     */
    private static void setDeposits(Map<Key, Block> blocks, long seed) {
        setLode(blocks, -DEPOSIT_REACH);
        growCrystal(blocks, DEPOSIT_REACH);
        for (int along : new int[] {-EXTRA_DEPOSIT_REACH, EXTRA_DEPOSIT_REACH}) {
            int deposit = (int) Math.floorMod(EldritchCityPlan.mix(seed ^ DEPOSITS, along, 0), (long) DEPOSIT_KINDS);
            if (deposit == LODE_DRAW) {
                setLode(blocks, along);
            } else if (deposit == CRYSTAL_DRAW) {
                growCrystal(blocks, along);
            }
        }
    }

    private static void setLode(Map<Key, Block> blocks, int along) {
        put(blocks, along, FLOOR, 0, Part.NATIVE_IRON);
        put(blocks, along, FLOOR - 1, 0, Part.NATIVE_IRON);
    }

    private static void growCrystal(Map<Key, Block> blocks, int along) {
        put(blocks, along, FLOOR + 1, 0, Part.CRYSTAL);
    }

    /**
     * Collapses a pit: a hole 3 to 5 blocks round the origin, each of its eight sectors cut a block in by its roll, is
     * opened from the ground's top down to the tube's floor, and a cone of rubble rises from that floor to a block under
     * the ground's top, falling two blocks for each across, which lunar's light gravity climbs.
     *
     * @param blocks the design so far
     * @param seed   the skylight's seed
     */
    private static void collapsePit(Map<Key, Block> blocks, long seed) {
        int radius = PIT_LEAST_RADIUS + (int) Math.floorMod(EldritchCityPlan.mix(seed ^ PIT_SIZE, 0, 0),
                (long) (PIT_MOST_RADIUS - PIT_LEAST_RADIUS + 1));
        digPit(blocks, seed, radius);
        heapCone(blocks);
    }

    /**
     * Opens the pit's ragged hole from the ground's top down to the tube's floor, floored in basalt.
     *
     * @param blocks the design so far
     * @param seed   the skylight's seed
     * @param radius the pit's radius before its ragged edge
     */
    private static void digPit(Map<Key, Block> blocks, long seed, int radius) {
        for (int along = -radius; along <= radius; along++) {
            for (int across = -radius; across <= radius; across++) {
                if (Math.hypot(along, across) <= raggedRadius(seed, radius, along, across)) {
                    for (int dy = FLOOR + 1; dy <= 0; dy++) {
                        put(blocks, along, dy, across, Part.AIR);
                    }
                    put(blocks, along, FLOOR, across, Part.FLOOR);
                }
            }
        }
    }

    /**
     * Heaps the pit's rubble cone into the air over the tube's floor, its apex a block under the ground's top.
     *
     * @param blocks the design so far
     */
    private static void heapCone(Map<Key, Block> blocks) {
        int coneReach = (CONE_APEX - FLOOR) / CONE_FALL;
        for (int along = -coneReach; along <= coneReach; along++) {
            for (int across = -coneReach; across <= coneReach; across++) {
                int top = CONE_APEX - (int) Math.round(CONE_FALL * Math.hypot(along, across));
                for (int dy = FLOOR + 1; dy <= top; dy++) {
                    fillAir(blocks, along, dy, across, Part.RUBBLE, 0L);
                }
            }
        }
    }

    /**
     * The pit's radius in the sector a column lies in: a block in where the sector's roll falls under the ragged share.
     *
     * @param seed   the skylight's seed
     * @param radius the pit's radius
     * @param along  the column's offset along the tube
     * @param across the column's offset across it
     * @return the radius there
     */
    static int raggedRadius(long seed, int radius, int along, int across) {
        double turn = (Math.atan2(across, along) + Math.PI) / FULL_TURN;
        int sector = Math.floorMod((int) Math.floor(turn * SECTORS), SECTORS);
        boolean ragged = Math.floorMod(EldritchCityPlan.mix(seed ^ RAGGED, sector, 0), (long) PER_MILLE) < RAGGED_SHARE;
        return ragged ? radius - 1 : radius;
    }

    /**
     * Opens a chain: three small skylights through the roof along the tube, one over the origin and one a pitch each
     * way.
     *
     * @param blocks the design so far
     */
    private static void openChain(Map<Key, Block> blocks) {
        for (int link = -CHAIN_LINKS; link <= CHAIN_LINKS; link++) {
            openHole(blocks, link * CHAIN_PITCH, CHAIN_RADIUS);
        }
    }

    /**
     * Sinks a sinkhole: a wide shallow bowl round the origin, and from the bowl's floor a ramp of broken basalt falling
     * a block for each block along the tube down to its floor, open to the sky over it, the tube's mouth.
     *
     * @param blocks the design so far
     * @param seed   the skylight's seed
     */
    private static void sinkRamp(Map<Key, Block> blocks, long seed) {
        sinkBowl(blocks);
        layRamp(blocks, seed);
    }

    /**
     * Sinks the sinkhole's bowl, deepest at the origin and meeting the ground's top at its rim.
     *
     * @param blocks the design so far
     */
    private static void sinkBowl(Map<Key, Block> blocks) {
        for (int along = -SINK_RADIUS; along <= SINK_RADIUS; along++) {
            for (int across = -SINK_RADIUS; across <= SINK_RADIUS; across++) {
                double reach = Math.hypot(along, across) / SINK_RADIUS;
                int depth = (int) Math.round(SINK_DEPTH * (1.0 - reach * reach));
                for (int dy = 1 - depth; dy <= 0; dy++) {
                    put(blocks, along, dy, across, Part.AIR);
                }
            }
        }
    }

    /**
     * Lays the sinkhole's ramp: broken basalt up to its top at each block along the tube, open air over it.
     *
     * @param blocks the design so far
     * @param seed   the skylight's seed, which jumbles the broken basalt
     */
    private static void layRamp(Map<Key, Block> blocks, long seed) {
        for (int along = RAMP_START; along <= rampEnd(); along++) {
            int top = rampTop(along);
            for (int across = -RAMP_HALF_WIDTH; across <= RAMP_HALF_WIDTH; across++) {
                for (int dy = FLOOR + 1; dy <= top; dy++) {
                    put(blocks, along, dy, across, Part.BROKEN_BASALT,
                            EldritchCityPlan.mix(seed ^ BROKEN, along, dy * SECTORS + across));
                }
                for (int dy = top + 1; dy <= 0; dy++) {
                    put(blocks, along, dy, across, Part.AIR);
                }
            }
        }
    }

    /**
     * The ramp's last block along the tube, where its top meets the tube's floor.
     *
     * @return the offset along the tube
     */
    public static int rampEnd() {
        return RAMP_START + RAMP_TOP_AT_START - FLOOR;
    }

    /**
     * The top of the ramp's broken basalt at a block along the tube.
     *
     * @param along the offset along the tube
     * @return the top's offset up from the ground's top
     */
    public static int rampTop(int along) {
        return RAMP_TOP_AT_START - (along - RAMP_START);
    }

    /**
     * Lights a skylight: a small hole through the roof over the origin, under it a pool of molten iron set in the tube's
     * floor on a basalt lining, an astral crystal cluster at each end of the pool.
     *
     * @param blocks the design so far
     */
    private static void lightPool(Map<Key, Block> blocks) {
        openHole(blocks, 0, LIT_RADIUS);
        for (int along = -POOL_REACH; along <= POOL_REACH; along++) {
            put(blocks, along, FLOOR, 0, Part.MOLTEN_IRON);
            put(blocks, along, FLOOR - 1, 0, Part.FLOOR);
        }
        growCrystal(blocks, -LIT_CRYSTAL_REACH);
        growCrystal(blocks, LIT_CRYSTAL_REACH);
    }

    /**
     * Opens a round hole through the roof, from the ground's top down to the tube's highest air.
     *
     * @param blocks the design so far
     * @param centre the hole's centre along the tube
     * @param radius its radius
     */
    private static void openHole(Map<Key, Block> blocks, int centre, double radius) {
        int reach = (int) Math.ceil(radius);
        for (int along = -reach; along <= reach; along++) {
            for (int across = -reach; across <= reach; across++) {
                if (Math.hypot(along, across) <= radius) {
                    for (int dy = CEILING + 1; dy <= 0; dy++) {
                        put(blocks, centre + along, dy, across, Part.AIR);
                    }
                }
            }
        }
    }

    private static void put(Map<Key, Block> blocks, int along, int dy, int across, Part part) {
        put(blocks, along, dy, across, part, 0L);
    }

    private static void put(Map<Key, Block> blocks, int along, int dy, int across, Part part, long roll) {
        blocks.put(new Key(along, dy, across), new Block(along, dy, across, part, roll));
    }

    private static void fillAir(Map<Key, Block> blocks, int along, int dy, int across, Part part, long roll) {
        Block standing = blocks.get(new Key(along, dy, across));
        if (standing != null && standing.part() == Part.AIR) {
            put(blocks, along, dy, across, part, roll);
        }
    }

    /** A block's place, the map key the design's later parts overwrite earlier ones by. */
    private record Key(int along, int dy, int across) {
    }
}
