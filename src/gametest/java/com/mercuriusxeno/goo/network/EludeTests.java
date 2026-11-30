package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.seal.EludeEvents;
import com.mercuriusxeno.goo.ability.seal.StandingColumn;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for ender's Elude held on the glove by a survival mock player:
 * a zombie's hit lands no damage and moves the player to a safe spot, and a
 * fall's hit lands and moves them nowhere.
 * elude-moves-you-to-a-random-safe-spot-on-mob-or-projectile-damage
 */
@RegistersGameTests
public final class EludeTests {
    private static final String ELUDE_ESCAPES_A_ZOMBIE = "elude_blinks_instead_of_damage";
    private static final String ELUDE_LETS_A_FALL_LAND = "elude_lets_a_fall_land";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELUDE_ESCAPES_A_ZOMBIE, EludeTests::eludeEscapesAZombiesHit);
        GooTestFunctions.registerTest(registrar, ELUDE_LETS_A_FALL_LAND, EludeTests::eludeLetsAFallLand);
    }

    private static final Identifier ENDER_ELUDE = Identifier.parse("goo:ender_elude");
    /** A hit of two hearts. */
    private static final float HIT = 4f;
    /** Where the zombie stands, beside the player. */
    private static final BlockPos ZOMBIE_POS = new BlockPos(2, 1, 1);
    private static final String SHOULD_MOVE = "A zombie's hit should move the player from %s, stands at %s";
    private static final String SHOULD_LAND_SAFE = "The player should land on a safe column, stands at %s";
    private static final String SHOULD_TAKE_THE_FALL = "A fall should land on a player under Elude: %.1f health, has %.1f";
    private static final String SHOULD_STAY = "A fall should move the player nowhere from %s, stands at %s";

    private EludeTests() {
    }

    /**
     * A player holding Elude takes a zombie's hit: the player stands somewhere
     * else, on a safe column.
     *
     * @param helper the gametest helper
     */
    public static void eludeEscapesAZombiesHit(GameTestHelper helper) {
        ServerPlayer player = HeartOverlayTests.selfInvoked(helper, GooTypes.ENDER, ENDER_ELUDE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, ZOMBIE_POS);
        Vec3 stood = player.position();
        List<BlockPos> laid = layEscapeGround(helper.getLevel(), player);

        HeartOverlayTests.hurt(helper, player, player.damageSources().mobAttack(zombie), HIT);

        Vec3 after = player.position();
        boolean safe = StandingColumn.at(helper.getLevel(), player.blockPosition()).safe();
        helper.getLevel().getServer().getPlayerList().remove(player);
        laid.forEach(at -> helper.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        helper.assertTrue(after.distanceTo(stood) > 0, String.format(SHOULD_MOVE, stood, after));
        helper.assertTrue(safe, String.format(SHOULD_LAND_SAFE, after));
        helper.succeed();
    }

    /**
     * Lays stone under every open column within the player's Elude radius, at the floor under their feet, so the
     * escape's random tries land on ground across the whole radius rather than on the test bay's floor alone, which
     * stands in open air and leaves its tries a small chance of missing every landable column.
     *
     * @param level  the test's level
     * @param player the player holding Elude
     * @return the blocks laid, to take up after the test
     */
    private static List<BlockPos> layEscapeGround(ServerLevel level, ServerPlayer player) {
        int reach = Mth.ceil(EludeEvents.standing(player).distance());
        BlockPos feet = player.blockPosition();
        List<BlockPos> laid = new ArrayList<>();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                BlockPos floor = feet.offset(dx, -1, dz);
                if (level.isLoaded(floor) && isOpenColumn(level, floor)) {
                    level.setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    laid.add(floor);
                }
            }
        }
        return laid;
    }

    private static boolean isOpenColumn(ServerLevel level, BlockPos floor) {
        return level.getBlockState(floor).isAir() && level.getBlockState(floor.above()).isAir()
                && level.getBlockState(floor.above(2)).isAir();
    }

    /**
     * A player holding Elude takes a fall's hit: the hit lands and the player
     * stands where they stood.
     *
     * @param helper the gametest helper
     */
    public static void eludeLetsAFallLand(GameTestHelper helper) {
        ServerPlayer player = HeartOverlayTests.selfInvoked(helper, GooTypes.ENDER, ENDER_ELUDE);
        Vec3 stood = player.position();
        float health = player.getHealth();

        HeartOverlayTests.hurt(helper, player, player.damageSources().fall(), HIT);

        Vec3 after = player.position();
        float healthAfter = player.getHealth();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(healthAfter < health, String.format(SHOULD_TAKE_THE_FALL, health, healthAfter));
        helper.assertTrue(after.equals(stood), String.format(SHOULD_STAY, stood, after));
        helper.succeed();
    }
}
