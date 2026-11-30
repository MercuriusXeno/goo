package com.mercuriusxeno.goo.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for where the game test server stands each test: every test on a
 * site of its own, so nothing a neighbouring test leaves reaches it.
 */
@RegistersGameTests
public final class SiteIsolationTests {
    private static final String SITE_STANDS_ALONE = "site_stands_alone";

    private static final int CHUNK_WIDTH = 16;
    /** Two empty chunks: past the 15 blocks block light reaches. */
    private static final int EMPTY_GAP = 2 * CHUNK_WIDTH;
    /** Chunks scanned each way from the site, wide enough to reach a padded gallery site's test block. */
    private static final int SCAN_CHUNKS = 8;

    private static final String NEIGHBOUR_TOO_CLOSE =
            "The test site at %s stands %d blocks from this test's padded bounds, inside the %d-block gap";
    private static final String CORNER_OFF_CHUNK = "This test's site corner %s should sit on a chunk boundary";
    private static final String OWN_SITE_MISSING = "This test's own test instance block should stand in a loaded chunk";

    private SiteIsolationTests() {}

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, SITE_STANDS_ALONE, SiteIsolationTests::siteStandsAlone);
    }

    /**
     * This test's site corner sits on a chunk boundary, and every other test
     * instance block in a loaded chunk nearby has padded bounds at least two
     * chunks from this test's own.
     *
     * <p>Red under Minecraft's StructureGridSpawner, which stands the next site
     * 5 blocks past the last one's padded bounds.
     *
     * @param helper the gametest helper
     */
    public static void siteStandsAlone(GameTestHelper helper) {
        AABB ownStructure = helper.getBounds();
        AABB ownPadded = helper.getBoundsWithPadding();
        ServerLevel level = helper.getLevel();
        ChunkPos centre = ChunkPos.containing(BlockPos.containing(ownPadded.getCenter()));
        boolean ownSiteFound = false;
        for (int chunkX = centre.x() - SCAN_CHUNKS; chunkX <= centre.x() + SCAN_CHUNKS; chunkX++) {
            for (int chunkZ = centre.z() - SCAN_CHUNKS; chunkZ <= centre.z() + SCAN_CHUNKS; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk != null) {
                    ownSiteFound |= assertSitesInChunkStandApart(helper, chunk, ownStructure, ownPadded);
                }
            }
        }
        helper.assertTrue(ownSiteFound, OWN_SITE_MISSING);
        helper.succeed();
    }

    /**
     * Asserts each test instance block in the chunk is this test's own, on a
     * chunk-aligned corner, or another test's whose padded bounds keep the gap.
     *
     * @return whether the chunk holds this test's own test instance block
     */
    private static boolean assertSitesInChunkStandApart(GameTestHelper helper, LevelChunk chunk,
                                                        AABB ownStructure, AABB ownPadded) {
        boolean ownSiteFound = false;
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (blockEntity instanceof TestInstanceBlockEntity site) {
                BlockPos corner = site.getBlockPos();
                if (site.getStructureBounds().equals(ownStructure)) {
                    ownSiteFound = true;
                    boolean aligned = Math.floorMod(corner.getX(), CHUNK_WIDTH) == 0
                            && Math.floorMod(corner.getZ(), CHUNK_WIDTH) == 0;
                    helper.assertTrue(aligned, String.format(CORNER_OFF_CHUNK, corner.toShortString()));
                } else {
                    int gap = horizontalGap(ownPadded, site.getTestBounds());
                    helper.assertTrue(gap >= EMPTY_GAP,
                            String.format(NEIGHBOUR_TOO_CLOSE, corner.toShortString(), gap, EMPTY_GAP));
                }
            }
        }
        return ownSiteFound;
    }

    /**
     * The empty blocks between two boxes along x or z, whichever separates them
     * more; boxes overlapping on both axes read negative.
     */
    private static int horizontalGap(AABB first, AABB second) {
        double gapX = Math.max(second.minX - first.maxX, first.minX - second.maxX);
        double gapZ = Math.max(second.minZ - first.maxZ, first.minZ - second.maxZ);
        return (int) Math.floor(Math.max(gapX, gapZ));
    }
}
