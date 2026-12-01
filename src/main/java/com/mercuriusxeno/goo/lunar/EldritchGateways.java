package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Area;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Eldritch ground's gateways, standing over the city's roads where a building's door path crosses its wall line: a
 * plain alien arch, an arch with a switched-on light beacon hung in its keystone, and a broken gateway with one leg
 * fallen and its arch pieces lying across the road. Each arch is laid along its run, across the path, at offsets from
 * the path's cell on the ground's top. A test reads the gateways without the game's registries.
 * decision eldritch-gateways-come-as-plain-tech-and-broken
 */
public final class EldritchGateways {

    /** An arch's legs stand this far either side of the path, this many courses high, its span on them. */
    public static final int LEG_OUT = 2;
    public static final int LEG_TOP = 4;
    public static final int SPAN_COURSE = LEG_TOP + 1;
    /** A tech arch's crown stands over its keystone, holding the beacon hung under it. */
    private static final int CROWN_COURSE = SPAN_COURSE + 1;
    private static final int CROWN_REACH = 1;
    /** One building in three stands a gateway over its door path. */
    private static final int GATEWAY_EVERY = 3;
    private static final long GATEWAY_ROLL = 0x6C8E9CF570932BD5L;

    private EldritchGateways() {
    }

    /**
     * The three gateways.
     */
    public enum Kind {
        /** A plain alien arch. */
        PLAIN,
        /** An arch with a light beacon hung switched on in its keystone. */
        TECH,
        /** A gateway with one leg fallen and its arch pieces lying across the road. */
        BROKEN;

        /**
         * The gateway's name as a sign reads it.
         *
         * @return the name, lower case
         */
        public String spoken() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Where a gateway stands: the path's cell on its building's wall line, and whether the arch runs along x, across a
     * path running north or south.
     *
     * @param x      the cell's x
     * @param z      the cell's z
     * @param alongX whether the arch runs along x
     */
    public record Span(int x, int z, boolean alongX) {
    }

    /**
     * The gateway a building stands over its door path, if any: one in three, its kind drawn from the building's roll; a
     * row of huts, whose path runs along its front, stands none.
     *
     * @param building the building
     * @return the gateway's kind, or none
     */
    public static Optional<Kind> kindFor(Building building) {
        long roll = EldritchCityPlan.mix(building.seed() ^ GATEWAY_ROLL, 0, 0);
        if (building.varietal() == BuildingVarietal.ROW || Math.floorMod(roll, (long) GATEWAY_EVERY) != 0) {
            return Optional.empty();
        }
        Kind[] kinds = Kind.values();
        return Optional.of(kinds[(int) Math.floorMod(roll >>> Integer.SIZE, (long) kinds.length)]);
    }

    /**
     * Where a building's gateway stands: its door path's cell one in from its area's edge, the arch running across the
     * path.
     *
     * @param building the building
     * @return the span
     */
    public static Span spanFor(Building building) {
        Direction door = building.door();
        EldritchCityPlan.Path front = building.doorFront();
        Area area = building.area();
        if (door.getAxis() == Direction.Axis.Z) {
            int z = door.getStepZ() > 0 ? area.maxZ() - 1 : area.minZ() + 1;
            return new Span(front.fromX(), z, true);
        }
        int x = door.getStepX() > 0 ? area.maxX() - 1 : area.minX() + 1;
        return new Span(x, front.fromZ(), false);
    }

    /**
     * A gateway's blocks laid along x, across a path running north and south at offset 0, shaped into alien walls in
     * the style its building's seed draws: its legs filler stone under the cap its span lays, its glyph marked in a leg
     * beside the path.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param kind the gateway
     * @param seed its building's seed, which draws its wall style
     * @return its blocks
     */
    public static List<Block> design(Kind kind, long seed) {
        return AlienWalls.shape(arch(kind), 0, WallStyle.of(seed));
    }

    private static List<Block> arch(Kind kind) {
        List<Block> blocks = new ArrayList<>();
        addLeg(blocks, -LEG_OUT);
        if (kind == Kind.BROKEN) {
            addBrokenSpan(blocks);
            return blocks;
        }
        addLeg(blocks, LEG_OUT);
        for (int dx = -LEG_OUT; dx <= LEG_OUT; dx++) {
            blocks.add(new Block(dx, SPAN_COURSE, 0, dx == 0 ? keystone(kind) : Part.WALL));
        }
        if (kind == Kind.TECH) {
            for (int dx = -CROWN_REACH; dx <= CROWN_REACH; dx++) {
                blocks.add(new Block(dx, CROWN_COURSE, 0, Part.TRIM));
            }
        }
        return blocks;
    }

    /**
     * Adds a broken gateway's span: a stub of the arch left on its standing leg, the rest lying across the road.
     *
     * @param blocks the gateway's blocks so far
     */
    private static void addBrokenSpan(List<Block> blocks) {
        blocks.add(new Block(-LEG_OUT, SPAN_COURSE, 0, Part.WALL));
        blocks.add(new Block(-LEG_OUT + 1, SPAN_COURSE, 0, Part.WALL));
        for (int dx = 0; dx <= LEG_OUT; dx++) {
            blocks.add(new Block(dx, 1, 0, Part.WALL));
        }
    }

    private static Part keystone(Kind kind) {
        return kind == Kind.TECH ? Part.HUNG_BEACON : Part.TRIM;
    }

    private static void addLeg(List<Block> blocks, int dx) {
        for (int dy = 1; dy <= LEG_TOP; dy++) {
            blocks.add(new Block(dx, dy, 0, Part.WALL));
        }
    }

    /**
     * A gateway's blocks turned to its span's run: along x as designed, or along z.
     *
     * @param kind   the gateway
     * @param alongX whether the arch runs along x
     * @param seed   its building's seed, which draws its wall style
     * @return its blocks, at offsets from its span's cell
     */
    public static List<Block> laid(Kind kind, boolean alongX, long seed) {
        return alongX ? design(kind, seed) : design(kind, seed).stream()
                .map(block -> new Block(block.dz(), block.dy(), block.dx(), EldritchBuildings.quarterTurned(block.part())))
                .toList();
    }
}
