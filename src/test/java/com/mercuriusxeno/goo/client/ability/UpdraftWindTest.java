package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.ability.program.UpdraftStep;
import com.mercuriusxeno.goo.block.ability.UpdraftCellBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Updraft's rising wind: an Updraft cell's column stands a block tall for
 * each of its layers and as wide as the shipped updraft step names, a column
 * blows once a tick however many frames draw it, its lines leave the floor
 * inside its width and rise straight up through its height, every loaded
 * chunk's cells blow however far they stand, and a far cell blows fewer
 * lines by distance squared.
 * updraft-blob-stands-a-column-of-wind
 * updraft-goo-lifts-one-block-per-layer
 * updraft-wind-lines-blow-to-render-distance-thinned-far-away
 */
class UpdraftWindTest {

    private static final double EPSILON = 1e-9;
    private static final Vec3 BASE = new Vec3(2.5, 1, 2.5);
    /** The game ticks a cadence count runs over, a whole number of every thinned interval it reads. */
    private static final int CADENCE_SPAN_TICKS = 216;

    @AfterEach
    void forgetEveryCell() {
        UpdraftWind.clear();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 15})
    void aCellsColumnIsAsTallAsItsLayersAndAsWideAsTheStepNames(int layers) {
        UpdraftStep shipped = UpdraftStep.in(AbilityJson.decode("typhoon_updraft").behaviors()).orElseThrow();

        UpdraftWind.Column column = UpdraftWind.columnOf(shipped, layers);

        assertEquals(layers, column.height(), EPSILON);
        assertEquals(shipped.halfWidth(), column.radius(), EPSILON);
    }

    @ParameterizedTest
    @CsvSource({"32, 36", "64, 36", "128, 9", "192, 4"})
    void aCellBlowsByDistanceSquaredPastSixtyFourBlocks(double blocksAway, int lines) {
        for (BlockPos cell : new BlockPos[] {new BlockPos(0, 64, 0), new BlockPos(3, 70, -9), new BlockPos(-41, 5, 12)}) {
            int blown = 0;
            for (long tick = 1000; tick < 1000 + CADENCE_SPAN_TICKS; tick++) {
                blown += UpdraftWind.blowsOnCadence(cell, tick, blocksAway * blocksAway) ? 1 : 0;
            }

            assertEquals(lines, blown, cell + " at " + blocksAway + " blocks");
        }
    }

    @Test
    void aColumnBlowsOnceATickHoweverManyFramesSeeIt() {
        BlockPos pos = new BlockPos(40, 70, -12);

        assertTrue(UpdraftWind.blowsNow(pos, 100L));
        assertFalse(UpdraftWind.blowsNow(pos, 100L));
        assertTrue(UpdraftWind.blowsNow(pos, 101L));
    }

    @Test
    void aRisingLineLeavesTheFloorInsideTheWidthAndRisesTheColumnsHeight() {
        SprayCone gust = WindLines.riseGust(BASE, 1, 8, 1, -1);

        assertEquals(BASE.x + WindLines.RISE_INSET, gust.apex().x, EPSILON);
        assertEquals(BASE.z - WindLines.RISE_INSET, gust.apex().z, EPSILON);
        assertEquals(BASE.y, gust.apex().y, EPSILON);
        assertEquals(new Vec3(0, 1, 0), gust.axis());
        assertEquals(8, gust.reach(), EPSILON);
    }

    /** The cells the client finds, by chunk and by block change, however far from the camera they stand. */
    @Nested
    class FarCells {

        /** A chunk whose blocks start 144 blocks out, its cells about 150 blocks from a camera at the origin. */
        private final ChunkPos farChunk = new ChunkPos(9, 0);
        private final BlockState air = mock(BlockState.class);
        private final BlockState updraft = updraftState();

        @Test
        void aLoadingChunksUpdraftCellsBlowAndUnloadingDropsThem() {
            LevelChunkSection empty = section();
            LevelChunkSection holding = section();
            when(holding.maybeHas(any())).thenReturn(true);
            when(holding.getBlockState(6, 2, 3)).thenReturn(updraft);
            when(holding.getBlockState(0, 15, 15)).thenReturn(updraft);
            LevelChunk chunk = mock(LevelChunk.class);
            when(chunk.getPos()).thenReturn(farChunk);
            when(chunk.getSections()).thenReturn(new LevelChunkSection[] {empty, holding});
            when(chunk.getSectionYFromSectionIndex(anyInt())).thenAnswer(call -> call.<Integer>getArgument(0) + 3);
            List<BlockPos> cells = List.of(new BlockPos(150, 66, 3), new BlockPos(144, 79, 15));

            UpdraftWind.loadChunk(chunk);

            assertEquals(cells.size(), UpdraftWind.cells().size(), UpdraftWind.cells().toString());
            assertTrue(UpdraftWind.cells().containsAll(cells), UpdraftWind.cells().toString());

            UpdraftWind.unloadChunk(farChunk);

            assertTrue(UpdraftWind.cells().isEmpty(), UpdraftWind.cells().toString());
        }

        @Test
        void aCellPlacedInALoadedChunkBlows() {
            BlockPos placed = new BlockPos(150, 70, 0);

            UpdraftWind.blockChanged(placed, updraft);
            UpdraftWind.blockChanged(new BlockPos(151, 70, 0), air);

            assertEquals(Set.of(placed), UpdraftWind.cells());
        }

        private LevelChunkSection section() {
            LevelChunkSection section = mock(LevelChunkSection.class);
            when(section.getBlockState(anyInt(), anyInt(), anyInt())).thenReturn(air);
            return section;
        }

        private static BlockState updraftState() {
            BlockState state = mock(BlockState.class);
            when(state.getBlock()).thenReturn(mock(UpdraftCellBlock.class));
            return state;
        }
    }
}
