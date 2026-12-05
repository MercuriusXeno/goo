package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchSpires;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.LongPredicate;

/**
 * Gametests for riding a hollow spire's up shaft: a spire at its shortest and at its tallest height, each built on a
 * flat floor in a forced chunk of goo:lunar, lifts a player-sized villager standing on its up elevator until it comes
 * to rest standing on the chamber floor's course, at the floor's edge with headroom under the roof, rather than held
 * against the roof.
 * decision building-shaft-heights-are-increments-of-four
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 */
@RegistersGameTests
public final class EldritchElevatorRideTests {

    private static final String SHORTEST_HOLLOW_SPIRE_RESTS_ITS_RIDER_ON_ITS_CHAMBER_FLOOR =
            "shortest_hollow_spire_rests_its_rider_on_its_chamber_floor";
    private static final String TALLEST_HOLLOW_SPIRE_RESTS_ITS_RIDER_ON_ITS_CHAMBER_FLOOR =
            "tallest_hollow_spire_rests_its_rider_on_its_chamber_floor";

    /** Each ride's floor, in chunks of their own apart from every other lunar test's ground. */
    private static final BlockPos SHORTEST_FLOOR_CORNER = new BlockPos(6704, 100, 6192);
    private static final BlockPos TALLEST_FLOOR_CORNER = new BlockPos(6704, 100, 6288);
    private static final int FLOOR_SIZE = 15;
    private static final int FLOOR_THICKNESS = 4;
    private static final int SPIRE_IN = 8;
    /** The up shaft stands a block north of the spire's origin. */
    private static final int SHAFT_NORTH = -1;
    private static final int CHAMBER_DEPTH = 4;
    private static final int ENTITY_TICKING_REACH = 2;
    /** The most seeds searched for a spire of the shortest and of the tallest height. */
    private static final long SEEDS_SEARCHED = 400L;
    /** The ticks a rider is given to come to rest: the tallest rise at the elevator's pace, and slack. */
    private static final int RIDE_TICKS = 400;
    /**
     * A rider at rest keeps its feet within this span over this many ticks running: one held at its column's top bobs
     * by hundredths of a block.
     */
    private static final double SETTLED = 0.05;
    private static final int STILL_TICKS = 20;
    /** How near the chamber floor's top a resting rider's feet stand. */
    private static final double ON_THE_FLOOR = 0.1;

    private static final String NOT_RESTING = "A rider on the %d high hollow spire at %s should come to rest standing on"
            + " its chamber floor at y %d with headroom under its roof at y %d; its feet stand at %.2f after %d ticks"
            + ", its feet's span over the last ticks %.4f, the blocks at its feet and head %s and %s";
    private static final String NO_SEED = "Some seed should roll a hollow spire %d high";

    private EldritchElevatorRideTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, SHORTEST_HOLLOW_SPIRE_RESTS_ITS_RIDER_ON_ITS_CHAMBER_FLOOR,
                helper -> ride(helper, SHORTEST_FLOOR_CORNER, true));
        GooTestFunctions.registerTest(registrar, TALLEST_HOLLOW_SPIRE_RESTS_ITS_RIDER_ON_ITS_CHAMBER_FLOOR,
                helper -> ride(helper, TALLEST_FLOOR_CORNER, false));
    }

    /**
     * Builds a hollow spire of the shortest or the tallest height its seeds roll and rides its up shaft.
     *
     * @param helper   the gametest helper
     * @param corner   its floor's corner
     * @param shortest whether to build the shortest spire rather than the tallest
     */
    private static void ride(GameTestHelper helper, BlockPos corner, boolean shortest) {
        long seed = seedOfHeight(helper, shortest);
        int height = EldritchSpires.hollowHeight(seed);
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, corner, FLOOR_SIZE, FLOOR_SIZE, FLOOR_THICKNESS);
        BlockPos spire = corner.offset(SPIRE_IN, 0, SPIRE_IN);
        EldritchCityTests.build(lunar, BuildingVarietal.HOLLOW, spire, seed, 1);
        int chunkX = spire.getX() >> 4;
        int chunkZ = spire.getZ() >> 4;
        lunar.setChunkForced(chunkX, chunkZ, true);
        for (int dx = -ENTITY_TICKING_REACH; dx <= ENTITY_TICKING_REACH; dx++) {
            for (int dz = -ENTITY_TICKING_REACH; dz <= ENTITY_TICKING_REACH; dz++) {
                lunar.getChunk(chunkX + dx, chunkZ + dz);
            }
        }
        int chamberFloorTop = spire.getY() + height - CHAMBER_DEPTH + 1;
        int roof = spire.getY() + height;
        Villager[] rider = {null};
        int[] ridden = {0};
        Deque<Double> recent = new ArrayDeque<>();
        helper.onEachTick(() -> {
            if (rider[0] == null) {
                if (lunar.isPositionEntityTicking(spire)) {
                    rider[0] = riderOn(lunar, spire.offset(0, 1, SHAFT_NORTH));
                }
                return;
            }
            double feet = rider[0].getY();
            recent.addLast(feet);
            if (recent.size() > STILL_TICKS) {
                recent.removeFirst();
            }
            double span = recent.stream().mapToDouble(Double::doubleValue).max().orElse(0)
                    - recent.stream().mapToDouble(Double::doubleValue).min().orElse(0);
            boolean resting = recent.size() == STILL_TICKS && span < SETTLED && feet > spire.getY() + 2;
            if (!resting && ++ridden[0] < RIDE_TICKS) {
                return;
            }
            double top = feet + rider[0].getBbHeight();
            BlockPos feetBlock = BlockPos.containing(rider[0].position());
            String atFeet = lunar.getBlockState(feetBlock).toString();
            String atHead = lunar.getBlockState(feetBlock.above()).toString();
            boolean headroom = lunar.getBlockState(feetBlock).isAir() && lunar.getBlockState(feetBlock.above()).isAir();
            rider[0].discard();
            lunar.setChunkForced(chunkX, chunkZ, false);
            helper.assertTrue(resting && Math.abs(feet - chamberFloorTop) < ON_THE_FLOOR
                    && top < roof && headroom, String.format(NOT_RESTING, height, spire, chamberFloorTop, roof, feet,
                    ridden[0], span, atFeet, atHead));
            helper.succeed();
        });
    }

    /** A seed rolling the shortest, or the tallest, hollow spire among the seeds searched. */
    private static long seedOfHeight(GameTestHelper helper, boolean shortest) {
        int wanted = shortest ? Integer.MAX_VALUE : Integer.MIN_VALUE;
        for (long seed = 0; seed < SEEDS_SEARCHED; seed++) {
            int height = EldritchSpires.hollowHeight(seed);
            wanted = shortest ? Math.min(wanted, height) : Math.max(wanted, height);
        }
        int target = wanted;
        LongPredicate rolls = seed -> EldritchSpires.hollowHeight(seed) == target;
        for (long seed = 0; seed < SEEDS_SEARCHED; seed++) {
            if (rolls.test(seed)) {
                return seed;
            }
        }
        helper.fail(String.format(NO_SEED, target));
        return 0L;
    }

    private static Villager riderOn(ServerLevel lunar, BlockPos feet) {
        Villager villager = EntityTypes.VILLAGER.create(lunar, EntitySpawnReason.COMMAND);
        villager.setPos(Vec3.atBottomCenterOf(feet));
        villager.removeFreeWill();
        villager.setPersistenceRequired();
        lunar.addFreshEntity(villager);
        return villager;
    }
}
