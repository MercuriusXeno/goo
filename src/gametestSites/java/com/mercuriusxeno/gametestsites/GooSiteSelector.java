package com.mercuriusxeno.gametestsites;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Stands each game test on a site of its own: the next site from one counter
 * per dimension, its north-west corner on a chunk boundary, two empty chunks
 * past every earlier site's padded bounds, and never handed out twice, so the
 * light, fluid and entities a finished test leaves reach no other test.
 *
 * <p>Decision goo-site-selector-spaces-every-gametest.
 */
public final class GooSiteSelector implements GameTestRunner.StructureSpawner {
    private static final int CHUNK_WIDTH = 16;
    /** Two empty chunks: past the 15 blocks block light reaches. */
    private static final int EMPTY_GAP = 2 * CHUNK_WIDTH;
    private static final int SITES_PER_ROW = 8;

    private final BlockPos firstCorner;
    private final Map<ResourceKey<Level>, SiteRows> rowsByDimension = new HashMap<>();

    /**
     * @param startPos the position the game test server picked for its first test
     */
    public GooSiteSelector(BlockPos startPos) {
        this.firstCorner = new BlockPos(alignToChunk(startPos.getX()), startPos.getY(), alignToChunk(startPos.getZ()));
    }

    @Override
    public Optional<GameTestInfo> spawnStructure(GameTestInfo testInfo) {
        SiteRows rows = rowsByDimension.computeIfAbsent(testInfo.getLevel().dimension(),
                dimension -> new SiteRows(firstCorner));
        testInfo.setTestBlockPos(rows.nextCorner());
        GameTestInfo placed = testInfo.prepareTestStructure();
        if (placed == null) {
            return Optional.empty();
        }
        placed.startExecution(1);
        rows.claim(testInfo.getTestInstanceBlockEntity().getTestBounds());
        return Optional.of(testInfo);
    }

    /** The first multiple of a chunk's width at or past the coordinate. */
    private static int alignToChunk(int coordinate) {
        return Math.ceilDiv(coordinate, CHUNK_WIDTH) * CHUNK_WIDTH;
    }

    /**
     * One dimension's sites, laid east along a row and rows laid south, each
     * corner past the gap from every padded bounds claimed before it.
     */
    private static final class SiteRows {
        private final int firstX;
        private final int y;
        private int x;
        private int z;
        private int rowSouthEdge = Integer.MIN_VALUE;
        private int sitesInRow;

        private SiteRows(BlockPos firstCorner) {
            this.firstX = firstCorner.getX();
            this.y = firstCorner.getY();
            this.x = firstX;
            this.z = firstCorner.getZ();
        }

        private BlockPos nextCorner() {
            return new BlockPos(x, y, z);
        }

        private void claim(AABB paddedBounds) {
            x = alignToChunk((int) Math.ceil(paddedBounds.maxX) + EMPTY_GAP);
            rowSouthEdge = Math.max(rowSouthEdge, (int) Math.ceil(paddedBounds.maxZ));
            if (++sitesInRow >= SITES_PER_ROW) {
                sitesInRow = 0;
                x = firstX;
                z = alignToChunk(rowSouthEdge + EMPTY_GAP);
                rowSouthEdge = Integer.MIN_VALUE;
            }
        }
    }
}
