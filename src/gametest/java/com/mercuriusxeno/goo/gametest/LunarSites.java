package com.mercuriusxeno.goo.gametest;

/**
 * The x column of each gametest site laid high over goo:lunar's terrain on its z 8 row, one test to a column, 64
 * blocks apart. Every test in one server run shares one lunar world, so ground a test lays and chunks it forces and
 * frees stand under every other test there: a second test on a column bounces into the first one's ground or loses
 * its chunk when the first one frees it. A test taking a site takes a new column here.
 */
final class LunarSites {
    /** The row every site stands on. */
    static final int ROW_Z = 8;
    /** LunarAirTests' stone and Updraft cell. */
    static final int UPDRAFT_X = 2056;
    /** LunarAirGeyserTests' geyser that keeps its Updraft. */
    static final int GEYSER_KEEPS_X = 2120;
    /** LunarGooPocketTests' pocket ground. */
    static final int GOO_POCKET_X = 2248;
    /** GravityBounceTests' pads, under a lunar pig that bounces dozens of blocks over them. */
    static final int GRAVITY_BOUNCE_X = 2312;
    /** LunarAirGeyserTests' geyser that refills a player's air. */
    static final int GEYSER_REFILLS_X = 2376;
    /** AlienElevatorTests' three up shafts, each standing an elevator at its own signal. */
    static final int ELEVATOR_LIFT_X = 2504;
    /** AlienElevatorTests' down shaft and the open shaft beside it a pig falls down unaided. */
    static final int ELEVATOR_DESCENT_X = 2568;

    private LunarSites() {
    }
}
