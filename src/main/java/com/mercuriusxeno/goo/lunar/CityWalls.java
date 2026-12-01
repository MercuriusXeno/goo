package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Area;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The broken stretches of alien wall standing a block in from a lot's road, laid at each column of its wall line at
 * world x and z, each block's height a rise over its column's ground top. A test reads the wall without the game's
 * registries.
 * decision eldritch-walls-and-roads-link-the-buildings-into-one-city
 * decision alien-walls-are-capped-filler-stone
 */
public final class CityWalls {

    /** A wall stretch runs four blocks along the wall line before the next is drawn. */
    static final int STRETCH = 4;
    /** Two stretches in three stand; the third lies broken away. */
    private static final int STRETCH_ODDS = 3;
    /** A standing stretch rises one or two courses of filler over the ground. */
    private static final int TALLEST_WALL = 2;
    private static final long STRETCHES = 0x27D4EB2F165667C5L;
    private static final long WALL_FAMILY = 0x7F4A7C159E3779B9L;
    /** Keeps the city's road family's roll apart from its buildings'. */
    private static final long ROAD_FAMILY = 0x1F83D9ABFB41BD6BL;

    private CityWalls() {
    }

    /**
     * Every block of a lot's wall, at world x and z, its height a rise over its column's ground top: each standing
     * stretch's courses of filler under the cap its building's wall style draws, ended on that style's end at every
     * corner, path, broken stretch and change of height.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param seed  the building's seed, which draws its stretches and its wall style
     * @param area  the lot's area
     * @param paths the building's paths, which break the wall where they cross its line
     * @return the wall's blocks
     */
    public static List<Block> wall(long seed, Area area, List<Path> paths) {
        List<Block> blocks = new ArrayList<>();
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                int height = wallHeight(seed, x, z);
                if (area.onWallLine(x, z) && !isRoad(area, paths, x, z) && height > 0) {
                    for (int rise = 1; rise <= height + 1; rise++) {
                        blocks.add(new Block(x, rise, z, Part.WALL));
                    }
                }
            }
        }
        return AlienWalls.capAndEdge(blocks, WallStyle.of(seed));
    }

    /**
     * The family a building's city wall is cut from, drawn from its seed, never Seam.
     *
     * @param seed the building's seed
     * @return the family
     */
    public static AlienMaterial wallFamily(long seed) {
        AlienMaterial[] families = BuildingLook.FAMILIES;
        return families[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ WALL_FAMILY, 0, 0), (long) families.length)];
    }

    /**
     * The family a world's city roads are cut from, one for the whole city, drawn from the world's seed, never Seam,
     * which stands only as a wall's one seam line.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param seed the world's seed
     * @return the family
     */
    public static AlienMaterial roadFamily(long seed) {
        AlienMaterial[] families = BuildingLook.FAMILIES;
        return families[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ ROAD_FAMILY, 0, 0), (long) families.length)];
    }

    /**
     * Whether a column of an area is road: its edge, or a path from its building's door.
     *
     * @param area  the area
     * @param paths its building's paths
     * @param x     the column's x
     * @param z     the column's z
     * @return true on the road
     */
    static boolean isRoad(Area area, List<Path> paths, int x, int z) {
        return area.onEdge(x, z) || paths.stream().anyMatch(path -> path.holds(x, z));
    }

    /**
     * How many courses of filler a column of the wall line stands: its stretch's roll leaves two stretches in three
     * standing one or two courses high, the third broken away to nothing.
     *
     * @param seed the building's seed
     * @param x    the column's x
     * @param z    the column's z
     * @return the wall's filler courses over the ground, zero where it lies broken away
     */
    static int wallHeight(long seed, int x, int z) {
        long roll = EldritchCityPlan.mix(seed ^ STRETCHES, Math.floorDiv(x, STRETCH), Math.floorDiv(z, STRETCH));
        if (Math.floorMod(roll, (long) STRETCH_ODDS) == 0) {
            return 0;
        }
        return 1 + (int) Math.floorMod(roll >>> Integer.SIZE, (long) TALLEST_WALL);
    }
}
