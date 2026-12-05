package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.MariaSite;
import com.mercuriusxeno.goo.lunar.MariaSitePiece;
import com.mercuriusxeno.goo.lunar.Skylights;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for maria's lava tube skylights, each varietal built by its piece on flat basalt ground in goo:lunar: each
 * carves its own tube under its opening with native iron and astral crystal on its floor; the collapsed pit opens 5 to
 * 12 across over a rubble cone reaching the tube's floor; the chain opens three skylights on its one tube; the sinkhole
 * runs a walkable ramp of broken basalt down to the tube's floor; and the lit skylight glows under its opening.
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
@RegistersGameTests
public final class MariaSkylightTests {
    private static final String COLLAPSED_PIT_OPENS_OVER_A_RUBBLE_CONE = "maria_skylight_pit_opens_over_a_rubble_cone";
    private static final String SKYLIGHT_CHAIN_OPENS_ON_ONE_TUBE = "maria_skylight_chain_opens_on_one_tube";
    private static final String SINKHOLE_RAMPS_INTO_THE_TUBE = "maria_skylight_sinkhole_ramps_into_the_tube";
    private static final String LIT_SKYLIGHT_GLOWS_UNDER_ITS_OPENING = "maria_skylight_lit_glows_under_its_opening";

    /** Each varietal is built on its own pad along this row, far from the other lunar tests' ground. */
    private static final int ROW_X = 2800;
    private static final int ROW_Z = 2800;
    private static final int PAD_PITCH = 64;
    private static final int GROUND_Y = 110;
    /** The pad reaches past every skylight's blocks, and runs this deep under its top. */
    private static final int PAD_REACH = 16;
    private static final int PAD_DEPTH = 14;
    /** The air over the pad is cleared this high, over the tallest hut. */
    private static final int AIR_HEIGHT = 8;
    private static final long SEED = 7L;
    private static final int LEAST_ACROSS = 5;
    private static final int MOST_ACROSS = 12;
    private static final int CHAIN_LINKS = 1;

    private static final String TUBE_CARVED = "The %s's tube should run open along its axis at %s, holds %s";
    private static final String FLOOR_LAID = "The %s's tube should stand on a solid floor at %s, holds %s";
    private static final String DEPOSIT = "The %s's tube floor should hold %s in its box %s";
    private static final String OPENING_ACROSS = "The collapsed pit's opening should run %d to %d blocks %s, runs %d";
    private static final String CONE_COURSE = "The collapsed pit's rubble cone should hold rubble %d over the ground's "
            + "top, from the tube's floor up to under the opening, holds none in its box %s";
    private static final String CHAIN_OPEN = "The chain's skylight at %s should stand open from the ground's top down "
            + "into its tube, holds %s at %s";
    private static final String RAMP_TOP = "The sinkhole's ramp at %s should top out with broken basalt at y %d under "
            + "open air, holds %s with %s over it";
    private static final String SINK_WIDE = "The sinkhole's bowl should open the ground's top at %s, holds %s";
    private static final String TUBE_PAST_RAMP = "The sinkhole's tube should run on past its ramp at %s, holds %s";
    private static final String GLOWS = "The lit skylight should hold a light-emitting block under its opening, first "
            + "meets %s at %s";

    private MariaSkylightTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, COLLAPSED_PIT_OPENS_OVER_A_RUBBLE_CONE,
                MariaSkylightTests::collapsedPitOpensOverARubbleCone);
        GooTestFunctions.registerTest(registrar, SKYLIGHT_CHAIN_OPENS_ON_ONE_TUBE,
                MariaSkylightTests::skylightChainOpensOnOneTube);
        GooTestFunctions.registerTest(registrar, SINKHOLE_RAMPS_INTO_THE_TUBE,
                MariaSkylightTests::sinkholeRampsIntoTheTube);
        GooTestFunctions.registerTest(registrar, LIT_SKYLIGHT_GLOWS_UNDER_ITS_OPENING,
                MariaSkylightTests::litSkylightGlowsUnderItsOpening);
    }

    /**
     * The collapsed pit carves its tube with deposits, opens 5 to 12 blocks across at the ground's top along the tube
     * and across it, and stands a rubble cone in every course from the tube's floor up to under the opening.
     *
     * @param helper the gametest helper
     */
    public static void collapsedPitOpensOverARubbleCone(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.SKYLIGHT_PIT);
        assertTubeWithDeposits(helper, lunar, MariaSite.SKYLIGHT_PIT, origin);
        assertOpeningAcross(helper, lunar, origin, 1, 0, "along the tube");
        assertOpeningAcross(helper, lunar, origin, 0, 1, "across the tube");
        BoundingBox box = boxOf(MariaSite.SKYLIGHT_PIT, origin);
        for (int dy = Skylights.FLOOR + 1; dy <= Skylights.CONE_APEX; dy++) {
            helper.assertTrue(courseHolds(lunar, box, origin.getY() + dy, GooBlocks.BRECCIA.get()),
                    String.format(CONE_COURSE, dy, box));
        }
        helper.succeed();
    }

    /**
     * The chain carves its tube with deposits, and each of its three skylights stands open from the ground's top down
     * to its tube's air, all three over the one tube's axis.
     *
     * @param helper the gametest helper
     */
    public static void skylightChainOpensOnOneTube(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.SKYLIGHT_CHAIN);
        assertTubeWithDeposits(helper, lunar, MariaSite.SKYLIGHT_CHAIN, origin);
        for (int link = -CHAIN_LINKS; link <= CHAIN_LINKS; link++) {
            BlockPos skylight = origin.east(link * Skylights.CHAIN_PITCH);
            for (int dy = 0; dy >= -Skylights.AXIS_DEPTH; dy--) {
                BlockState stands = lunar.getBlockState(skylight.above(dy));
                helper.assertTrue(stands.isAir(), String.format(CHAIN_OPEN, skylight, stands, skylight.above(dy)));
            }
        }
        helper.succeed();
    }

    /**
     * The sinkhole carves its tube with deposits, opens a wide bowl at the ground's top, and runs its ramp down the
     * tube a block a step: each column's top is broken basalt with open air over it, from the bowl down to the tube's
     * floor, and the tube runs on open past it.
     *
     * @param helper the gametest helper
     */
    public static void sinkholeRampsIntoTheTube(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.SKYLIGHT_SINKHOLE);
        assertTubeWithDeposits(helper, lunar, MariaSite.SKYLIGHT_SINKHOLE, origin);
        BlockPos bowlEdge = origin.south(Skylights.SINK_RADIUS - 2);
        helper.assertTrue(lunar.getBlockState(bowlEdge).isAir(), String.format(SINK_WIDE, bowlEdge,
                lunar.getBlockState(bowlEdge)));
        for (int along = Skylights.RAMP_START; along <= Skylights.rampEnd(); along++) {
            BlockPos top = origin.east(along).above(Skylights.rampTop(along));
            BlockState ramp = lunar.getBlockState(top);
            BlockState over = lunar.getBlockState(top.above());
            helper.assertTrue(ramp.is(Blocks.BASALT) && over.isAir(), String.format(RAMP_TOP, top,
                    top.getY(), ramp, over));
        }
        BlockPos past = origin.east(Skylights.rampEnd() + 1).above(Skylights.FLOOR + 2);
        helper.assertTrue(lunar.getBlockState(past).isAir(), String.format(TUBE_PAST_RAMP, past,
                lunar.getBlockState(past)));
        helper.succeed();
    }

    /**
     * The lit skylight carves its tube with deposits, and the first block straight under its opening emits light.
     *
     * @param helper the gametest helper
     */
    public static void litSkylightGlowsUnderItsOpening(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.SKYLIGHT_LIT);
        assertTubeWithDeposits(helper, lunar, MariaSite.SKYLIGHT_LIT, origin);
        BlockPos at = origin;
        while (at.getY() > origin.getY() + Skylights.FLOOR - 1 && lunar.getBlockState(at).isAir()) {
            at = at.below();
        }
        BlockState first = lunar.getBlockState(at);
        helper.assertTrue(lunar.getLightEmission(at) > 0, String.format(GLOWS, first, at));
        helper.succeed();
    }

    /**
     * Lays a flat basalt pad at the varietal's spot, clears the air over it, and builds the varietal's piece on it, its
     * tube along x.
     *
     * @param lunar goo:lunar
     * @param kind  the varietal
     * @return the skylight's origin, the pad's top block at its centre
     */
    static BlockPos build(ServerLevel lunar, MariaSite kind) {
        BlockPos origin = pad(lunar, kind);
        MariaSitePiece piece = new MariaSitePiece(kind, origin, true, SEED);
        piece.postProcess(lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(),
                RandomSource.create(SEED), piece.getBoundingBox(), ChunkPos.containing(origin), origin);
        return origin;
    }

    /**
     * Lays a flat basalt pad at a varietal's spot along the row and clears the air over it.
     *
     * @param lunar goo:lunar
     * @param kind  the varietal
     * @return the pad's top block at its centre
     */
    static BlockPos pad(ServerLevel lunar, MariaSite kind) {
        BlockPos origin = new BlockPos(ROW_X + kind.ordinal() * PAD_PITCH, GROUND_Y, ROW_Z);
        ChunkPos.rangeClosed(ChunkPos.containing(origin.offset(-PAD_REACH, 0, -PAD_REACH)),
                ChunkPos.containing(origin.offset(PAD_REACH, 0, PAD_REACH))).forEach(chunk ->
                lunar.getChunk(chunk.x(), chunk.z()));
        BlockState basalt = Blocks.BASALT.defaultBlockState();
        for (BlockPos at : BlockPos.betweenClosed(origin.offset(-PAD_REACH, -PAD_DEPTH, -PAD_REACH),
                origin.offset(PAD_REACH, AIR_HEIGHT, PAD_REACH))) {
            lunar.setBlock(at, at.getY() <= origin.getY() ? basalt : Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS);
        }
        return origin;
    }

    private static BoundingBox boxOf(MariaSite kind, BlockPos origin) {
        return new MariaSitePiece(kind, origin, true, SEED).getBoundingBox();
    }

    /**
     * Asserts the tube runs open along its axis to both ends, on a solid floor, and its floor holds native iron and
     * astral crystal.
     */
    private static void assertTubeWithDeposits(GameTestHelper helper, ServerLevel lunar, MariaSite kind,
            BlockPos origin) {
        for (int end = -1; end <= 1; end += 2) {
            BlockPos axis = origin.east(end * Skylights.TUBE_HALF_LENGTH).below(Skylights.AXIS_DEPTH);
            helper.assertTrue(lunar.getBlockState(axis).isAir(), String.format(TUBE_CARVED, kind.spoken(), axis,
                    lunar.getBlockState(axis)));
            BlockPos floor = axis.atY(origin.getY() + Skylights.FLOOR);
            helper.assertTrue(!lunar.getBlockState(floor).isAir(), String.format(FLOOR_LAID, kind.spoken(), floor,
                    lunar.getBlockState(floor)));
        }
        BoundingBox box = boxOf(kind, origin);
        helper.assertTrue(courseHolds(lunar, box, origin.getY() + Skylights.FLOOR, GooBlocks.NATIVE_IRON.get()),
                String.format(DEPOSIT, kind.spoken(), GooBlocks.NATIVE_IRON.get(), box));
        helper.assertTrue(courseHolds(lunar, box, origin.getY() + Skylights.FLOOR + 1, GooBlocks.ASTRAL_CRYSTAL.get()),
                String.format(DEPOSIT, kind.spoken(), GooBlocks.ASTRAL_CRYSTAL.get(), box));
    }

    /**
     * Asserts the run of open air through the origin at the ground's top, along one way, spans 5 to 12 blocks.
     */
    private static void assertOpeningAcross(GameTestHelper helper, ServerLevel lunar, BlockPos origin, int stepX,
            int stepZ, String way) {
        int span = 1;
        for (int side = -1; side <= 1; side += 2) {
            BlockPos at = origin.offset(side * stepX, 0, side * stepZ);
            while (lunar.getBlockState(at).isAir() && span <= MOST_ACROSS) {
                span++;
                at = at.offset(side * stepX, 0, side * stepZ);
            }
        }
        helper.assertTrue(lunar.getBlockState(origin).isAir() && span >= LEAST_ACROSS && span <= MOST_ACROSS,
                String.format(OPENING_ACROSS, LEAST_ACROSS, MOST_ACROSS, way, span));
    }

    /** Whether one course of a box holds a block. */
    private static boolean courseHolds(ServerLevel lunar, BoundingBox box, int y, Block block) {
        for (BlockPos at : BlockPos.betweenClosed(box.minX(), y, box.minZ(), box.maxX(), y, box.maxZ())) {
            if (lunar.getBlockState(at).is(block)) {
                return true;
            }
        }
        return false;
    }
}
