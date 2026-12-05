package com.mercuriusxeno.goo.lunar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks each maria site lays round its origin on the ground's top, as its family designs them: offsets run along
 * the site's axis, up from the ground's top and across the axis. A block riding the ground stands its offset up from
 * its own column's ground, wherever that lies, rather than the origin's. A test reads a design without the game's
 * registries.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class MariaSites {

    /** A ruin lays eldritch ground's building parts, through MariaRuins, rather than a site design. */
    private static final String RUINS_LAY_APART = "A ruin lays its blocks through MariaRuins, not as a site design: ";

    private MariaSites() {
    }

    /**
     * What a site's block is.
     */
    public enum Part {
        /** Open air: a tube, a hole, a bowl, a trench. */
        AIR,
        /** Basalt: a tube's floor, a pool's lining, a crater's scorch. */
        FLOOR,
        /** A cone of fallen rubble. */
        RUBBLE,
        /** Broken basalt, its columns' axes jumbled. */
        BROKEN_BASALT,
        /** A native iron lode, or a meteorite's core. */
        NATIVE_IRON,
        /** An astral crystal cluster grown upward. */
        CRYSTAL,
        /** A pool of molten iron. */
        MOLTEN_IRON,
        /** A meteorite's shell, its chunks and its ejecta. */
        METEORIC_IRON,
        /** A meteorite's glass crust, and the glass its impact splashed. */
        IMPACT_GLASS
    }

    /**
     * One block of a site.
     *
     * @param along  its offset along the site's axis
     * @param dy     its offset up from the ground's top: the origin's, or its own column's where it rides the ground
     * @param across its offset across the axis
     * @param part   what it is
     * @param roll   its roll, which jumbles a broken basalt column's axis
     * @param riding whether it stands on its own column's ground
     */
    public record Block(int along, int dy, int across, Part part, long roll, boolean riding) {
    }

    /**
     * Every block a site lays, each once, as its family designs it.
     *
     * @param kind the site
     * @param seed its seed, which sizes and dresses it
     * @return the blocks
     */
    public static List<Block> design(MariaSite kind, long seed) {
        return switch (kind.family()) {
            case SKYLIGHT -> Skylights.design(kind, seed);
            case IMPACT -> ImpactSites.design(kind, seed);
            case RUIN -> throw new IllegalArgumentException(RUINS_LAY_APART + kind);
        };
    }

    /**
     * How far a site's blocks reach from its origin, along either axis, however it turns.
     *
     * @param kind the site
     * @param seed its seed
     * @return the reach
     */
    public static int reach(MariaSite kind, long seed) {
        if (kind.family() == MariaSite.Family.RUIN) {
            return MariaRuins.reach(kind, seed);
        }
        return design(kind, seed).stream().mapToInt(block -> Math.max(Math.abs(block.along()),
                Math.abs(block.across()))).max().orElse(0);
    }

    /**
     * A design being laid: each place holds one block, a later one overwriting an earlier.
     */
    static final class Layout {
        private final Map<Key, Block> blocks = new LinkedHashMap<>();

        void put(int along, int dy, int across, Part part) {
            put(along, dy, across, part, 0L);
        }

        void put(int along, int dy, int across, Part part, long roll) {
            blocks.put(new Key(along, dy, across, false), new Block(along, dy, across, part, roll, false));
        }

        /**
         * Lays a block on its own column's ground.
         *
         * @param along  its offset along the axis
         * @param dy     its offset up from its column's ground
         * @param across its offset across the axis
         * @param part   what it is
         */
        void ride(int along, int dy, int across, Part part) {
            blocks.put(new Key(along, dy, across, true), new Block(along, dy, across, part, 0L, true));
        }

        /**
         * Lays a block where the design holds air alone.
         *
         * @param along  its offset along the axis
         * @param dy     its offset up from the ground's top
         * @param across its offset across the axis
         * @param part   what it is
         */
        void fillAir(int along, int dy, int across, Part part) {
            Block standing = blocks.get(new Key(along, dy, across, false));
            if (standing != null && standing.part() == Part.AIR) {
                put(along, dy, across, part);
            }
        }

        List<Block> blocks() {
            return new ArrayList<>(blocks.values());
        }
    }

    /** A block's place, the key a later block overwrites an earlier one by. */
    private record Key(int along, int dy, int across, boolean riding) {
    }
}
