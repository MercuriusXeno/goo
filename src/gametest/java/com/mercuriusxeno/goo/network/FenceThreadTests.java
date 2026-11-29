package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.registry.GooServerState;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for a throw along a sight line passing between a fence's rails onto a cow penned behind it, with no aim
 * solved for it: Spear's javelin, Dart's javelin and Knives' knife each go where the sight line meets the cow and
 * thread the rails, rather than flying parallel to the sight line from where they hovered and lodging in the fence.
 * decision knives-and-dart-function-as-projectiles
 * decision ability-goes-where-the-look-intersects
 * defect 60: every throw aimed at a point 64 blocks along the look and lodged in the fence
 */
@RegistersGameTests
public final class FenceThreadTests {
    private static final String SPEAR_THREADS_A_FENCE = "spear_threads_a_fence_onto_a_penned_cow";
    private static final String DART_THREADS_A_FENCE = "dart_threads_a_fence_onto_a_penned_cow";
    private static final String KNIVES_THREADS_A_FENCE = "knives_threads_a_fence_onto_a_penned_cow";
    private static final String OSSEOUS_SPEAR = "goo:osseous_spear";
    private static final String METAL_DART = "goo:metal_dart";
    private static final String CRYSTAL_KNIVES = "goo:crystal_knives";

    /** The column of the stone a javelin's penned cow stands on, seven blocks east of the thrower. */
    private static final int JAVELIN_PEN_X = 7;
    /**
     * The column of the stone a knife's penned cow stands on, three blocks east: a knife flies at 1.5 blocks a tick
     * and drops like an arrow, about a fifth of a block over six, more than the rails' gap, so a level throw through
     * the gap meets the lower rail far off as an arrow would.
     * decision knives-and-javelins-drop-like-an-arrow
     */
    private static final int KNIFE_PEN_X = 3;
    /** The stone the penned cow stands on is a block up, raising the pen above the thrower's floor. */
    private static final int PEN_FLOOR_Y = 1;
    private static final int PEN_FLOOR_Z = 3;
    /** The fence's row, a block west of the cow, runs north to south across the bay, its rails crossing the sight line. */
    private static final int FENCE_Y = 2;
    private static final int FENCE_NORTH_Z = 0;
    private static final int FENCE_SOUTH_Z = 6;
    /**
     * Where the thrower stands, relative: west of the cow on a slab's rise, its eye 1.62 up at 2.68, midway between
     * the fence's rails 2.5625 and 2.75 up, and just inside the cow's north side, so the sight line and the line from
     * each launch slot, half a block right of the eye, both cross the fence's rails between its posts at 2.5 and 3.5.
     */
    private static final Vec3 PEN_STAND = new Vec3(0.5, 1.06, 3.1);
    /** The yaw looking east, along +x. */
    private static final float LOOK_EAST = -90f;
    /** The ticks the slowest hold, Spear's and Dart's, takes to form its first javelin, which a throw takes. */
    private static final int FIRST_FORMED_TICKS = 10;
    /** Ticks past a throw by which it has struck the cow. */
    private static final int FLIGHT_TICKS = 10;
    /** The thousands of mB of the throw's goo the thrower holds, its cost four times over. */
    private static final int HELD_GOO = 4;
    /** How far along the look the sight line is traced to the cow, in blocks. */
    private static final double SIGHT_REACH = 64;
    /** The least cosine between the launch heading and the line to the aimed point: within a degree of it. */
    private static final double AT_THE_AIMED_POINT = 0.9998;
    private static final String SHOULD_THREAD = "A %s thrown between a fence's rails at a penned cow should take its"
            + " health from %.1f, stands at %.1f";
    private static final String SHOULD_FLY = "A %s thrown from its hold should fly";
    private static final String SHOULD_HEAD_AT_THE_AIM = "A %s leaving %s should head at %s, where the sight line"
            + " meets the cow, and heads along %s";

    private FenceThreadTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, SPEAR_THREADS_A_FENCE,
                helper -> threadsAFenceOntoAPennedCow(helper, GooTypes.OSSEOUS, OSSEOUS_SPEAR, JAVELIN_PEN_X));
        GooTestFunctions.registerTest(registrar, DART_THREADS_A_FENCE,
                helper -> threadsAFenceOntoAPennedCow(helper, GooTypes.METAL, METAL_DART, JAVELIN_PEN_X));
        GooTestFunctions.registerTest(registrar, KNIVES_THREADS_A_FENCE,
                helper -> threadsAFenceOntoAPennedCow(helper, GooTypes.CRYSTAL, CRYSTAL_KNIVES, KNIFE_PEN_X));
    }

    /**
     * A throw of a held ability along a sight line passing between a fence's rails onto a cow penned behind it
     * threads the rails and takes the cow's health.
     *
     * @param helper  the gametest helper
     * @param gooType the ability's goo type
     * @param ability the held ability thrown
     * @param penX    the column the penned cow stands in, the fence a block west of it
     */
    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static void threadsAFenceOntoAPennedCow(GameTestHelper helper, ResourceKey<GooTypeDefinition> gooType,
                                                    String ability, int penX) {
        BlockPos penFloor = new BlockPos(penX, PEN_FLOOR_Y, PEN_FLOOR_Z);
        helper.setBlock(penFloor, Blocks.STONE);
        for (int z = FENCE_NORTH_Z; z <= FENCE_SOUTH_Z; z++) {
            helper.setBlock(new BlockPos(penX - 1, FENCE_Y, z), Blocks.OAK_FENCE);
        }
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, penFloor.above());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = helper.absoluteVec(PEN_STAND);
        player.setPos(stand.x, stand.y, stand.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(gooType, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, AbilityRegistry.of(helper.getLevel()).getAbility(Identifier.parse(ability)));
        KnivesHoldHandler.hold(player, new KnivesHoldPayload(true, GooTypes.id(gooType), ability));
        helper.runAfterDelay(FIRST_FORMED_TICKS, () -> {
            float before = cow.getHealth();
            lookLevelEast(player);
            Vec3 eye = player.getEyePosition();
            Vec3 aimed = cow.getBoundingBox().clip(eye, eye.add(player.getViewVector(1f).scale(SIGHT_REACH)))
                    .orElseThrow();
            KnivesThrowHandler.throwKnife(player);
            List<ThrownKnives.Flight> flying = GooServerState.of(helper.getLevel().getServer()).thrownKnives()
                    .flyingFrom(player);
            helper.assertTrue(!flying.isEmpty(), String.format(SHOULD_FLY, ability));
            Vec3 start = flying.getFirst().position();
            Vec3 heading = flying.getFirst().velocity().normalize();
            helper.assertTrue(heading.dot(aimed.subtract(start).normalize()) > AT_THE_AIMED_POINT,
                    String.format(SHOULD_HEAD_AT_THE_AIM, ability, start, aimed, heading));
            helper.runAfterDelay(FLIGHT_TICKS, () -> {
                helper.getLevel().getServer().getPlayerList().remove(player);
                helper.assertTrue(cow.getHealth() < before,
                        String.format(SHOULD_THREAD, ability, before, cow.getHealth()));
                helper.succeed();
            });
        });
    }

    // Turns the player's look, body and head, level along +x, as a client's look reaches the server.
    private static void lookLevelEast(ServerPlayer player) {
        player.setYRot(LOOK_EAST);
        player.yRotO = LOOK_EAST;
        player.setYHeadRot(LOOK_EAST);
        player.yHeadRotO = LOOK_EAST;
        player.setXRot(0f);
        player.xRotO = 0f;
    }
}
