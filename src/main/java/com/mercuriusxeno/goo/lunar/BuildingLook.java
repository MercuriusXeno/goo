package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.PillarStyle;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What one hut is cut from, fixed for the whole building and drawn from its seed, never per block: its walls and their
 * glyphs from one material family, its floors, ramps and paths from a second, its pillars from a third in one carved
 * style, the look of its cache, and the alien tech it holds. No family is ever Seam, which stands only as a wall's one
 * seam line, and no cap, roof, trim, lintel or capstone is cut from Runic or Seam.
 * decision buildings-place-material-families-by-design-never-by-roll
 * decision alien-walls-are-capped-filler-stone
 *
 * @param walls   the family its filler walls, their glyphs and their end facings are cut from
 * @param floors  the family its floor tiles are cut from
 * @param pillars the family its pillars are cut from
 * @param style   the style every pillar is carved in
 * @param cache   its cache's look, glazed or hex cells
 * @param tech    the alien tech it holds where its design holds any
 */
public record BuildingLook(AlienMaterial walls, AlienMaterial floors, AlienMaterial pillars, PillarStyle style,
        AlienMaterial cache, AlienTech tech) {

    /** The families a look draws its walls, floors and pillars from: every material but Seam. */
    public static final AlienMaterial[] FAMILIES = Arrays.stream(AlienMaterial.values())
            .filter(material -> material != AlienMaterial.XENO_SEAM).toArray(AlienMaterial[]::new);
    private static final long WALLS = 0x2545F4914F6CDD1DL;
    private static final long FLOORS = 0x5851F42D4C957F2DL;
    private static final long PILLARS = 0x14057B7EF767814FL;
    private static final long STYLE = 0x1B873593L;
    private static final long CACHE = 0xCC9E2D51L;
    private static final long TECH = 0xE6546B64L;
    private static final AlienMaterial[] CACHE_LOOKS = {AlienMaterial.GLAZED, AlienMaterial.HEX_CELLS};
    /** What a capstone falls back to, in order, where its first choice would repeat a cap beside it. */
    private static final List<AlienMaterial> CAPSTONE_FALLBACKS = List.of(AlienMaterial.INLAID, AlienMaterial.EARTHEN,
            AlienMaterial.GLAZED, AlienMaterial.CHISELED);

    /**
     * The look a hut's seed draws.
     *
     * @param seed the building's seed
     * @return the look
     */
    public static BuildingLook of(long seed) {
        return new BuildingLook(wallsOf(seed), floorsOf(seed), pillarsOf(seed), styleOf(seed),
                pick(CACHE_LOOKS, seed, CACHE), pick(AlienTech.values(), seed, TECH));
    }

    /**
     * The carving style a seed draws a look's pillars in.
     *
     * @param seed the building's seed
     * @return the style
     */
    public static PillarStyle styleOf(long seed) {
        return pick(PillarStyle.values(), seed, STYLE);
    }

    /**
     * The carving style a pillar part is cut in this look: a pillar lying as a cap, a roof or a lintel is never Runed,
     * whose channel of runes reads as script spread along its length, and takes Banded in its place; an upright pillar
     * keeps the look's style.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param part the pillar part
     * @return the style
     */
    public PillarStyle styleOf(Part part) {
        boolean lying = part == Part.PILLAR_ALONG_X || part == Part.PILLAR_ALONG_Z || part == Part.LINTEL_ALONG_X
                || part == Part.LINTEL_ALONG_Z;
        return lying && style == PillarStyle.RUNED ? PillarStyle.BANDED : style;
    }

    /**
     * The family a seed draws a look's walls from.
     *
     * @param seed the building's seed
     * @return the family, never Seam
     */
    public static AlienMaterial wallsOf(long seed) {
        return pick(FAMILIES, seed, WALLS);
    }

    /**
     * The family a seed draws a look's floors from.
     *
     * @param seed the building's seed
     * @return the family, never Seam
     */
    public static AlienMaterial floorsOf(long seed) {
        return pick(FAMILIES, seed, FLOORS);
    }

    /**
     * The family a seed draws a look's pillars from.
     *
     * @param seed the building's seed
     * @return the family, never Seam
     */
    public static AlienMaterial pillarsOf(long seed) {
        return pick(FAMILIES, seed, PILLARS);
    }

    private static <T> T pick(T[] values, long seed, long part) {
        return values[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ part, 0, 0), (long) values.length)];
    }

    /**
     * Whether a material may top a wall: every material but Runic and Seam, whose runes and lines read badly spread
     * over a cap, a roof or a pillar's top.
     *
     * @param material the material
     * @return true where it may top a wall
     */
    public static boolean topsAWall(AlienMaterial material) {
        return material != AlienMaterial.XENO_RUNES && material != AlienMaterial.XENO_SEAM;
    }

    /**
     * The first of some materials that may top a wall, or Earthen where none may.
     *
     * @param preferred the material wanted
     * @param fallback  the material taken where it may not
     * @return the material
     */
    public static AlienMaterial topping(AlienMaterial preferred, AlienMaterial fallback) {
        if (topsAWall(preferred)) {
            return preferred;
        }
        return topsAWall(fallback) ? fallback : AlienMaterial.EARTHEN;
    }

    /**
     * The material a part of a building is cut from in this look: a floor in its floor family; a cap, roof or trim
     * tile, facing or glyph in its walls' family, or its floor family where that is Runic, or Earthen; a lying pillar in
     * its pillars' family on the same terms; a capstone in its floor family or Inlaid, whichever repeats no cap beside
     * it; a seam line in Seam; a Stacking end in Stacking; and every other part in its walls' family.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param part the part
     * @return the material
     */
    public AlienMaterial materialOf(Part part) {
        return switch (part) {
            case FLOOR -> floors;
            case TRIM, FACING_CAP, CAP_GLYPH -> capMaterial();
            case PILLAR_ALONG_X, PILLAR_ALONG_Z, LINTEL_ALONG_X, LINTEL_ALONG_Z -> lyingMaterial();
            case PILLAR, END_PILLAR -> pillars;
            case FLOOR_CAPSTONE_TILE, FLOOR_CAPSTONE_FACING -> capstoneMaterial(topping(floors, walls),
                    part == Part.FLOOR_CAPSTONE_FACING);
            case INLAID_CAPSTONE_TILE, INLAID_CAPSTONE_FACING -> capstoneMaterial(AlienMaterial.INLAID,
                    part == Part.INLAID_CAPSTONE_FACING);
            case SEAM -> AlienMaterial.XENO_SEAM;
            case STACKING_END -> AlienMaterial.FRAMED_PANELS;
            case GLOAM_STONE -> AlienMaterial.GLAZED;
            default -> walls;
        };
    }

    private AlienMaterial capMaterial() {
        return topping(walls, floors);
    }

    private AlienMaterial lyingMaterial() {
        return topping(pillars, walls);
    }

    /**
     * A capstone's material: the one wanted where it repeats neither the cap nor the lying cap beside it and may top a
     * wall, else the first fallback that does; a facing capstone takes only a material a facing is cut from.
     *
     * @param wanted the material wanted
     * @param facing whether the capstone is a facing
     * @return the material
     */
    private AlienMaterial capstoneMaterial(AlienMaterial wanted, boolean facing) {
        AlienMaterial cap = capMaterial();
        AlienMaterial lying = lyingMaterial();
        for (AlienMaterial candidate : candidates(wanted)) {
            boolean cuts = !facing || AlienLooks.isFacingMaterial(candidate);
            if (cuts && topsAWall(candidate) && candidate != cap && candidate != lying) {
                return candidate;
            }
        }
        return AlienMaterial.HEX_CELLS;
    }

    private static List<AlienMaterial> candidates(AlienMaterial wanted) {
        List<AlienMaterial> candidates = new ArrayList<>();
        candidates.add(wanted);
        candidates.addAll(CAPSTONE_FALLBACKS);
        return candidates;
    }
}
