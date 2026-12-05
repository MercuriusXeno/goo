package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.MariaSites.Part;
import java.util.List;

/**
 * Maria's meteorite impact sites, as the blocks each lays round its origin on the ground's top. Each holds the fallen
 * meteorite's lump, a meteoric iron shell round a native iron lode at its heart: a fresh impact rests it in a shallow
 * scorched blast and splashes impact glass and meteoric iron ejecta out past the blast's rim; a buried meteorite shows
 * only its top at the ground, a stepped dig running down beside it to its core; a shattered meteorite lies broken into
 * chunks strewn along a skid trench, its lode in the last and largest; and a crystal meteorite rests in the blast with
 * astral crystal growing out of the cracks in its upper face.
 * decision maria-impact-sites-come-as-fresh-buried-shattered-and-crystal
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class ImpactSites {

    /** A blast's radius; a fresh impact's glass and ejecta land past it. */
    public static final int BLAST_RADIUS = 6;
    /** A blast's depth under the ground's top at its middle, where the lump rests. */
    public static final int BLAST_DEPTH = 2;
    /** A resting lump's centre stands this far over the floor under it. */
    private static final int LUMP_LIFT = 2;
    /** A lump resting in a blast stands its centre this far over the blast's floor at its middle: at the ground's top. */
    private static final int RESTING_CENTRE = LUMP_LIFT - BLAST_DEPTH;
    /** A buried meteorite's lump stands its centre this far under the ground's top, its top at the ground. */
    public static final int BURIED_DEPTH = 2;
    /** The buried meteorite's dig starts this far along from the lump's centre, cutting its shell to the core. */
    public static final int DIG_START = 2;
    /** The dig's floor at its deep end, at the core's height. */
    public static final int DIG_FLOOR = -3;
    /** A shattered meteorite breaks into this many chunks along its trench. */
    public static final int SHATTERED_CHUNKS = 4;
    /** A shattered meteorite's trench runs this far across its axis each way. */
    public static final int TRENCH_HALF_WIDTH = 1;
    /** The skid trench runs from here along the axis to its end, where the meteorite's largest chunk came to rest. */
    public static final int TRENCH_START = -11;
    public static final int TRENCH_END = 6;
    /** The trench deepens from its shallow start to its deep end here. */
    public static final int TRENCH_DEEPENS_AT = -4;
    private static final int SHALLOW_TRENCH = 1;
    private static final int DEEP_TRENCH = 2;
    /** Each chunk's place along the trench, the last the largest, holding the lode. */
    private static final int[] CHUNK_ALONGS = {-8, -3, 1, 4};
    private static final double CHUNK_RADIUS = 1.0;
    private static final double LARGEST_CHUNK_RADIUS = 1.5;
    /** How deep the scorched basalt runs under a blast's or a trench's floor. */
    private static final int SCORCH_DEPTH = 2;
    /** The lump's radius, and its native iron lode's. */
    private static final double LUMP_RADIUS = 2.5;
    private static final double LODE_RADIUS = 1.2;
    /** The crust keeps past this distance from the centre, so no glass touches the lode. */
    private static final double CRUST_FROM = LODE_RADIUS + 1;
    /** Every third block of the lump's upper shell crusts to glass. */
    private static final int CRUST_SPACING = 3;
    /** A fresh impact splashes this many rays of glass, each running this far past the blast's rim. */
    private static final int SPLASH_RAYS = 8;
    private static final int SPLASH_LENGTH = 4;
    /** A splash ray's angle strays up to this far from its even share of the turn, in radians. */
    private static final double RAY_STRAY = 0.3;
    /** One in this many of a ray's blocks past its first stays bare ground, so the glass lies splashed. */
    private static final int SPLASH_GAPS = 3;
    /** A crystal meteorite's upper face cracks at one column in this many, a cluster growing out of each crack. */
    private static final int CRACK_SPACING = 3;
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final double HALF = 0.5;
    /** A ray strays either way of its share, so its stray spans twice its most. */
    private static final double RAY_SPREAD = 2 * RAY_STRAY;
    private static final int PER_MILLE = 1000;
    private static final long RAYS = 0x3C6EF372FE94F82BL;
    private static final long SPLASH = 0xA54FF53A5F1D36F1L;
    private static final long CRACKS = 0x510E527FADE682D1L;
    private static final String NOT_AN_IMPACT = "ImpactSites design impact sites alone, not ";

    private ImpactSites() {
    }

    /**
     * Every block an impact site lays, each once.
     *
     * @param kind the impact site
     * @param seed its seed, which dresses it
     * @return the blocks
     */
    public static List<MariaSites.Block> design(MariaSite kind, long seed) {
        MariaSites.Layout blocks = new MariaSites.Layout();
        switch (kind) {
            case IMPACT_FRESH -> {
                sinkBlast(blocks);
                restLump(blocks, RESTING_CENTRE, true);
                splash(blocks, seed);
            }
            case IMPACT_BURIED -> {
                restLump(blocks, -BURIED_DEPTH, true);
                dig(blocks);
            }
            case IMPACT_SHATTERED -> strewChunks(blocks);
            case IMPACT_CRYSTAL -> {
                sinkBlast(blocks);
                restLump(blocks, RESTING_CENTRE, false);
                growCrystals(blocks, seed);
            }
            default -> throw new IllegalArgumentException(NOT_AN_IMPACT + kind);
        }
        return blocks.blocks();
    }

    /**
     * A shattered meteorite's chunk's place along its trench.
     *
     * @param index the chunk, from the trench's start
     * @return its offset along the axis
     */
    public static int chunkAlong(int index) {
        return CHUNK_ALONGS[index];
    }

    /**
     * How far up from the ground's top a shattered meteorite's chunk centres: a block over the trench's floor.
     *
     * @param along the chunk's offset along the axis
     * @return its centre's offset up from the ground's top
     */
    public static int chunkRest(int along) {
        return 1 - trenchDepth(along);
    }

    /**
     * How deep the skid trench runs under the ground's top at a place along it.
     *
     * @param along the offset along the axis
     * @return the depth of its floor
     */
    public static int trenchDepth(int along) {
        return along < TRENCH_DEEPENS_AT ? SHALLOW_TRENCH : DEEP_TRENCH;
    }

    /**
     * Sinks the blast's bowl, deepest at the middle and meeting the ground's top at its rim, its floor scorched to
     * basalt.
     *
     * @param blocks the design so far
     */
    private static void sinkBlast(MariaSites.Layout blocks) {
        for (int along = -BLAST_RADIUS; along <= BLAST_RADIUS; along++) {
            for (int across = -BLAST_RADIUS; across <= BLAST_RADIUS; across++) {
                double reach = Math.hypot(along, across) / BLAST_RADIUS;
                if (reach > 1.0) {
                    continue;
                }
                int depth = (int) Math.round(BLAST_DEPTH * (1.0 - reach * reach));
                for (int dy = 1 - depth; dy <= 0; dy++) {
                    blocks.put(along, dy, across, Part.AIR);
                }
                for (int dy = -depth - SCORCH_DEPTH; dy <= -depth; dy++) {
                    blocks.put(along, dy, across, Part.FLOOR);
                }
            }
        }
    }

    /**
     * Lays the meteorite's lump round a centre on the site's axis: a meteoric iron shell round a native iron lode,
     * crusted with glass on its upper face where crusted.
     *
     * @param blocks  the design so far
     * @param centre  its centre's offset up from the ground's top
     * @param crusted whether its upper face crusts to glass
     */
    private static void restLump(MariaSites.Layout blocks, int centre, boolean crusted) {
        int reach = (int) Math.ceil(LUMP_RADIUS);
        for (int along = -reach; along <= reach; along++) {
            for (int up = -reach; up <= reach; up++) {
                for (int across = -reach; across <= reach; across++) {
                    double distance = Math.sqrt(along * along + up * up + across * across);
                    if (distance <= LUMP_RADIUS) {
                        blocks.put(along, centre + up, across, lumpPart(along, up, across, distance, crusted));
                    }
                }
            }
        }
    }

    private static Part lumpPart(int along, int up, int across, double distance, boolean crusted) {
        if (distance <= LODE_RADIUS) {
            return Part.NATIVE_IRON;
        }
        boolean crust = crusted && up > 0 && distance > CRUST_FROM
                && Math.floorMod(along + up + across, CRUST_SPACING) == 0;
        return crust ? Part.IMPACT_GLASS : Part.METEORIC_IRON;
    }

    /**
     * Splashes the fresh impact's glass out past the blast's rim in rays, each on its own column's ground, a chunk of
     * meteoric iron ejecta resting at each ray's end.
     *
     * @param blocks the design so far
     * @param seed   the site's seed, which turns and gaps the rays
     */
    private static void splash(MariaSites.Layout blocks, long seed) {
        for (int ray = 0; ray < SPLASH_RAYS; ray++) {
            double stray = (Math.floorMod(EldritchCityPlan.mix(seed ^ RAYS, ray, 0), (long) PER_MILLE)
                    / (double) PER_MILLE - HALF) * RAY_SPREAD;
            double angle = ray * FULL_TURN / SPLASH_RAYS + stray;
            for (int step = 1; step <= SPLASH_LENGTH; step++) {
                boolean gap = step > 1 && Math.floorMod(EldritchCityPlan.mix(seed ^ SPLASH, ray, step),
                        (long) SPLASH_GAPS) == 0;
                if (!gap) {
                    rideOnRay(blocks, angle, BLAST_RADIUS + step, 0, Part.IMPACT_GLASS);
                }
            }
            rideOnRay(blocks, angle, BLAST_RADIUS + SPLASH_LENGTH + 1, 1, Part.METEORIC_IRON);
        }
    }

    private static void rideOnRay(MariaSites.Layout blocks, double angle, int distance, int dy, Part part) {
        blocks.ride((int) Math.round(Math.cos(angle) * distance), dy, (int) Math.round(Math.sin(angle) * distance),
                part);
    }

    /**
     * Digs the buried meteorite's dig beside it, three wide along the axis: its floor at the core's height where it cuts
     * the shell, then stepping up a block at a time to the ground's top, so a player walks down it to the lode.
     *
     * @param blocks the design so far
     */
    private static void dig(MariaSites.Layout blocks) {
        for (int along = DIG_START; along <= DIG_START + 1 - DIG_FLOOR; along++) {
            int floor = Math.min(0, DIG_FLOOR + Math.max(0, along - DIG_START - 1));
            for (int across = -TRENCH_HALF_WIDTH; across <= TRENCH_HALF_WIDTH; across++) {
                for (int dy = floor + 1; dy <= 0; dy++) {
                    blocks.put(along, dy, across, Part.AIR);
                }
            }
        }
    }

    /**
     * Cuts the skid trench and strews the meteorite's chunks along it, each resting on the floor, the last and largest
     * holding the lode.
     *
     * @param blocks the design so far
     */
    private static void strewChunks(MariaSites.Layout blocks) {
        cutTrench(blocks);
        for (int index = 0; index < SHATTERED_CHUNKS; index++) {
            boolean largest = index == SHATTERED_CHUNKS - 1;
            layChunk(blocks, chunkAlong(index), largest ? LARGEST_CHUNK_RADIUS : CHUNK_RADIUS, largest);
        }
    }

    /**
     * Cuts the skid trench along the axis, shallow at its start and deeper toward its end, its floor scorched to
     * basalt.
     *
     * @param blocks the design so far
     */
    private static void cutTrench(MariaSites.Layout blocks) {
        for (int along = TRENCH_START; along <= TRENCH_END; along++) {
            int depth = trenchDepth(along);
            for (int across = -TRENCH_HALF_WIDTH; across <= TRENCH_HALF_WIDTH; across++) {
                for (int dy = 1 - depth; dy <= 0; dy++) {
                    blocks.put(along, dy, across, Part.AIR);
                }
                for (int dy = -depth - SCORCH_DEPTH + 1; dy <= -depth; dy++) {
                    blocks.put(along, dy, across, Part.FLOOR);
                }
            }
        }
    }

    /**
     * Lays one chunk resting on the trench's floor: meteoric iron within its radius, a native iron lode at its centre
     * where it holds the lode.
     *
     * @param blocks    the design so far
     * @param along     its centre's offset along the axis
     * @param radius    its radius
     * @param holdsLode whether it holds the lode
     */
    private static void layChunk(MariaSites.Layout blocks, int along, double radius, boolean holdsLode) {
        int rest = chunkRest(along);
        int reach = (int) Math.ceil(radius);
        for (int dAlong = -reach; dAlong <= reach; dAlong++) {
            for (int up = -reach; up <= reach; up++) {
                layChunkRow(blocks, along + dAlong, rest + up, Math.hypot(dAlong, up), radius, holdsLode);
            }
        }
    }

    private static void layChunkRow(MariaSites.Layout blocks, int along, int dy, double off, double radius,
            boolean holdsLode) {
        int reach = (int) Math.ceil(radius);
        for (int across = -reach; across <= reach; across++) {
            double distance = Math.hypot(off, across);
            if (distance <= radius) {
                blocks.put(along, dy, across, holdsLode && distance == 0 ? Part.NATIVE_IRON : Part.METEORIC_IRON);
            }
        }
    }

    /**
     * Grows astral crystal out of the cracks in the crystal meteorite's upper face: over every cracked column of the
     * lump, its top always among them, a cluster stands on the lump's top block.
     *
     * @param blocks the design so far
     * @param seed   the site's seed, which picks the cracks
     */
    private static void growCrystals(MariaSites.Layout blocks, long seed) {
        int centre = RESTING_CENTRE;
        int reach = (int) Math.floor(LUMP_RADIUS);
        for (int along = -reach; along <= reach; along++) {
            for (int across = -reach; across <= reach; across++) {
                double flat = along * along + across * across;
                if (flat > LUMP_RADIUS * LUMP_RADIUS) {
                    continue;
                }
                boolean cracked = flat == 0 || Math.floorMod(EldritchCityPlan.mix(seed ^ CRACKS, along, across),
                        (long) CRACK_SPACING) == 0;
                if (cracked) {
                    int top = centre + (int) Math.floor(Math.sqrt(LUMP_RADIUS * LUMP_RADIUS - flat));
                    blocks.put(along, top + 1, across, Part.CRYSTAL);
                }
            }
        }
    }
}
