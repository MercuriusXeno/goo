package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.PillarStyle;

/**
 * What one hut is cut from, fixed for the whole building and drawn from its seed, never per block: its walls, their
 * tile caps and the glyph beside its door from one material family, its floors, ramps and paths from a second, its
 * pillars from a third in one carved style, the look of its cache, and the alien tech it holds.
 * decision buildings-place-material-families-by-design-never-by-roll
 *
 * @param walls   the family its filler walls, their tile caps and trim, and its glyph are cut from
 * @param floors  the family its floor tiles are cut from
 * @param pillars the family its pillars are cut from
 * @param style   the style every pillar is carved in
 * @param cache   its cache's look, glazed or hex cells
 * @param tech    the alien tech it holds where its design holds any
 */
public record BuildingLook(AlienMaterial walls, AlienMaterial floors, AlienMaterial pillars, PillarStyle style,
        AlienMaterial cache, AlienTech tech) {

    private static final long WALLS = 0x2545F4914F6CDD1DL;
    private static final long FLOORS = 0x5851F42D4C957F2DL;
    private static final long PILLARS = 0x14057B7EF767814FL;
    private static final long STYLE = 0x1B873593L;
    private static final long CACHE = 0xCC9E2D51L;
    private static final long TECH = 0xE6546B64L;
    private static final AlienMaterial[] CACHE_LOOKS = {AlienMaterial.GLAZED, AlienMaterial.HEX_CELLS};

    /**
     * The look a hut's seed draws.
     *
     * @param seed the building's seed
     * @return the look
     */
    public static BuildingLook of(long seed) {
        return new BuildingLook(pick(AlienMaterial.values(), seed, WALLS), pick(AlienMaterial.values(), seed, FLOORS),
                pick(AlienMaterial.values(), seed, PILLARS), pick(PillarStyle.values(), seed, STYLE),
                pick(CACHE_LOOKS, seed, CACHE), pick(AlienTech.values(), seed, TECH));
    }

    private static <T> T pick(T[] values, long seed, long part) {
        return values[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ part, 0, 0), (long) values.length)];
    }
}
