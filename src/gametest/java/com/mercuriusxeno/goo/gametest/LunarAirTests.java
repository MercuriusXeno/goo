package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.typhoon.Breath;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.network.UpdraftTests;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for lunar's airlessness: a player in goo:lunar loses one air a tick as underwater, is hurt when the air
 * runs out, and keeps it under water breathing, while a player outside lunar refills as vanilla does; a
 * player an Updraft cell lifts in lunar gains air while one beside the column loses it.
 * decision astral-air-drains-as-underwater
 * decision updraft-refills-the-air-of-entities-it-propels
 */
@RegistersGameTests
public final class LunarAirTests {
    private static final String LUNAR_AIR_DRAINS_AS_UNDERWATER = "lunar_air_drains_as_underwater";
    private static final String UPDRAFT_REFILLS_AIR_IN_LUNAR = "updraft_refills_air_in_lunar";

    private static final ResourceKey<Level> LUNAR = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar"));
    /** Vanilla takes one air a tick from a breath held underwater, and refills four a tick in open air. */
    private static final int TICKS = 20;
    private static final int AIR_TAKEN_A_TICK = 1;
    private static final int AIR_REFILLED_A_TICK = 4;
    private static final int PART_FULL_AIR = 100;
    /** One tick before vanilla's out-of-air threshold of -20 air. */
    private static final int LAST_BREATH = -19;
    private static final int WATER_BREATHING_TICKS = 600;

    private static final String LUNAR_REQUIRED = "The server should hold goo:lunar";
    private static final String DRAINS = "A player in lunar's %s should lose %d air over %d ticks, %d to %d";
    private static final String NO_SPOT = "No spot within the search lies deep in %s";
    private static final String HURTS = "A player out of air in lunar should be hurt, health %s to %s";
    private static final String HELD = "Water breathing should hold a player's air in lunar, %d to %d";
    private static final String REFILLS = "A player outside lunar should refill %d air a tick, %d to %d";

    /**
     * Where the test lays its own stone and Updraft cell in lunar, far from the drain test's ground and high over
     * any terrain, so the site stands as the test builds it.
     */
    private static final int UPDRAFT_SITE_X = 2056;
    private static final int UPDRAFT_SITE_Z = 8;
    private static final int UPDRAFT_SITE_UNDER_THE_TOP = 32;
    private static final int UPDRAFT_LAYERS = 6;
    /** The chunks each way of the site that stand loaded before its own chunk's entities tick. */
    private static final int ENTITY_TICKING_REACH = 2;
    /** How far east of the cell the player outside the column stands. */
    private static final int OUTSIDE_OFFSET = 5;
    private static final String COLUMN_REFILLS = "In lunar the player the Updraft cell lifts should gain air and the one"
            + " outside its column lose it, from %d: inside %d, outside %d";

    private static final String UPDRAFT_RESERVE_CARRIES_A_PLAYER_OUT = "updraft_reserve_carries_a_player_out";
    /** Where the reserve test lays its cell, apart from the refill test's and every other lunar site. */
    private static final int RESERVE_SITE_X = 2440;
    /** The reserve the player banks in the column before the test moves it out. */
    private static final int BANKED_BEFORE_LEAVING = 100;
    /** The ticks past the immunity by which the reserve must have started to fall. */
    private static final int DRAW_SLACK_TICKS = 2;
    private static final String HELD_THROUGH_IMMUNITY = "A player leaving an Updraft column in lunar should keep its air"
            + " %d and reserve %d for %d ticks, %d ticks out reads air %d reserve %d";
    private static final String RESERVE_NOT_DRAWN = "After Pneuma's immunity a player out of the Updraft column should"
            + " draw on its reserve %d before its air %d, reads air %d reserve %d";
    private static final String NEVER_BANKED = "A player on the Updraft cell in lunar should bank %d reserve air, banked"
            + " %d";
    /** The ticks the reserve test lets the player bank before it reads the reserve as never banked. */
    private static final int BANK_WATCH_TICKS = 60;

    private LunarAirTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LUNAR_AIR_DRAINS_AS_UNDERWATER, LunarAirTests::lunarAirDrainsAsUnderwater);
        GooTestFunctions.registerTest(registrar, UPDRAFT_REFILLS_AIR_IN_LUNAR, LunarAirTests::updraftRefillsAirInLunar);
        GooTestFunctions.registerTest(registrar, UPDRAFT_RESERVE_CARRIES_A_PLAYER_OUT,
                LunarAirTests::updraftReserveCarriesAPlayerOut);
    }

    /**
     * A survival player who has never held Pneuma stands on an Updraft cell high in lunar until it banks reserve air,
     * then is moved out of the column: for Pneuma's immunity ticks its air and reserve stand as they were, and then
     * the reserve falls while the vanilla air stays full. The site stands as the refill test's does.
     * residual-air-goo-fills-any-players-pneuma-reserve
     *
     * @param helper the gametest helper
     */
    public static void updraftReserveCarriesAPlayerOut(GameTestHelper helper) {
        ServerLevel lunar = helper.getLevel().getServer().getLevel(LUNAR);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        int chunkX = RESERVE_SITE_X >> 4;
        int chunkZ = UPDRAFT_SITE_Z >> 4;
        lunar.setChunkForced(chunkX, chunkZ, true);
        for (int dx = -ENTITY_TICKING_REACH; dx <= ENTITY_TICKING_REACH; dx++) {
            for (int dz = -ENTITY_TICKING_REACH; dz <= ENTITY_TICKING_REACH; dz++) {
                lunar.getChunk(chunkX + dx, chunkZ + dz);
            }
        }
        BlockPos cell = new BlockPos(RESERVE_SITE_X, lunar.getMaxY() - UPDRAFT_SITE_UNDER_THE_TOP, UPDRAFT_SITE_Z);
        layWalledCell(lunar, cell);
        Vec3 onTheGoo = Vec3.atBottomCenterOf(cell).add(0, (double) UPDRAFT_LAYERS / VolumeCellBlock.MAX_LAYERS, 0);
        ServerPlayer player = placeInLunar(helper, lunar, onTheGoo);
        player.setData(GooAttachments.BREATH, Breath.NONE);
        int immunity = UpdraftTests.pneumaImmunity(helper);
        int full = player.getMaxAirSupply();
        int[] banking = {0};
        int[] out = {-1};
        int[] banked = {0};
        helper.onEachTick(() -> {
            if (out[0] < 0 && !lunar.isPositionEntityTicking(cell)) {
                return;
            }
            if (out[0] < 0 && banking[0] == 0) {
                player.setAirSupply(full);
            }
            player.baseTick();
            int air = player.getAirSupply();
            int reserve = player.getData(GooAttachments.BREATH).reserve();
            if (out[0] < 0) {
                banking[0]++;
                if (reserve < BANKED_BEFORE_LEAVING) {
                    helper.assertTrue(banking[0] < BANK_WATCH_TICKS,
                            String.format(NEVER_BANKED, BANKED_BEFORE_LEAVING, reserve));
                    return;
                }
                banked[0] = reserve;
                out[0] = 0;
                Vec3 outside = onTheGoo.add(OUTSIDE_OFFSET, 0, 0);
                player.setPos(outside.x, outside.y, outside.z);
                return;
            }
            out[0]++;
            // the cell's last tick may fall in the tick before the move, so the window may close a tick early
            if (out[0] < immunity - 1) {
                helper.assertTrue(air == full && reserve == banked[0], String.format(HELD_THROUGH_IMMUNITY, full,
                        banked[0], immunity, out[0], air, reserve));
                return;
            }
            if (out[0] < immunity + DRAW_SLACK_TICKS) {
                return;
            }
            lunar.getServer().getPlayerList().remove(player);
            lunar.setChunkForced(chunkX, chunkZ, false);
            helper.assertTrue(air == full && reserve < banked[0],
                    String.format(RESERVE_NOT_DRAWN, banked[0], full, air, reserve));
            helper.succeed();
        });
    }

    /**
     * In each of goo:lunar's four surface biomes a survival player's air drains one a tick
     * (decision lunar-surface-has-maria-highlands-shadowed-basins-and-eldritch-ground), a hit lands when it runs out,
     * water breathing holds it, and a player in the overworld refills four a tick.
     *
     * @param helper the gametest helper
     */
    public static void lunarAirDrainsAsUnderwater(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel lunar = overworld.getServer().getLevel(LUNAR);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        ServerPlayer player = SurvivalPlayers.placeIn(helper);
        for (ResourceKey<Biome> biome : LunarSurfaceBiomes.ALL) {
            BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, biome);
            helper.assertTrue(spot != null, String.format(NO_SPOT, biome.identifier()));
            lunar.getChunk(spot.getX() >> 4, spot.getZ() >> 4);
            Vec3 openGround = new Vec3(spot.getX() + 0.5,
                    lunar.getHeight(Heightmap.Types.MOTION_BLOCKING, spot.getX(), spot.getZ()) + 1, spot.getZ() + 0.5);
            travel(player, new TeleportTransition(lunar, openGround, Vec3.ZERO, 0F, 0F, TeleportTransition.DO_NOTHING));
            int full = player.getMaxAirSupply();
            player.setAirSupply(full);
            tick(player, TICKS);
            helper.assertTrue(player.getAirSupply() == full - TICKS * AIR_TAKEN_A_TICK, String.format(DRAINS,
                    biome.identifier(), TICKS * AIR_TAKEN_A_TICK, TICKS, full, player.getAirSupply()));
        }

        player.setAirSupply(LAST_BREATH);
        float before = player.getHealth();
        tick(player, 1);
        helper.assertTrue(player.getHealth() < before, String.format(HURTS, before, player.getHealth()));

        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, WATER_BREATHING_TICKS));
        player.setAirSupply(PART_FULL_AIR);
        tick(player, TICKS);
        helper.assertTrue(player.getAirSupply() >= PART_FULL_AIR,
                String.format(HELD, PART_FULL_AIR, player.getAirSupply()));
        overworld.getServer().getPlayerList().remove(player);

        ServerPlayer outside = SurvivalPlayers.placeIn(helper);
        outside.setAirSupply(PART_FULL_AIR);
        tick(outside, 1);
        helper.assertTrue(outside.getAirSupply() == PART_FULL_AIR + AIR_REFILLED_A_TICK,
                String.format(REFILLS, AIR_REFILLED_A_TICK, PART_FULL_AIR, outside.getAirSupply()));
        overworld.getServer().getPlayerList().remove(outside);
        helper.succeed();
    }

    /**
     * The test lays its own stone and a six-layer Updraft cell high in lunar, reading no terrain height, and stands
     * one survival player on the cell and one beside the column: over the same ticks the first gains air and the
     * second loses it. The site's chunk is forced so the cell ticks, and the players breathe through their own base
     * tick, as the drain test runs them. The site's chunk ticks its entities only once the chunks around it stand,
     * which under a full suite took some three hundred ticks to generate, the cell's scan seeing no player all that
     * while; so the test generates them before it builds, and reads the air only from the tick the site's entities
     * tick.
     * decision updraft-refills-the-air-of-entities-it-propels
     *
     * @param helper the gametest helper
     */
    public static void updraftRefillsAirInLunar(GameTestHelper helper) {
        ServerLevel lunar = helper.getLevel().getServer().getLevel(LUNAR);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        int chunkX = UPDRAFT_SITE_X >> 4;
        int chunkZ = UPDRAFT_SITE_Z >> 4;
        lunar.setChunkForced(chunkX, chunkZ, true);
        for (int dx = -ENTITY_TICKING_REACH; dx <= ENTITY_TICKING_REACH; dx++) {
            for (int dz = -ENTITY_TICKING_REACH; dz <= ENTITY_TICKING_REACH; dz++) {
                lunar.getChunk(chunkX + dx, chunkZ + dz);
            }
        }
        BlockPos cell = new BlockPos(UPDRAFT_SITE_X, lunar.getMaxY() - UPDRAFT_SITE_UNDER_THE_TOP, UPDRAFT_SITE_Z);
        layWalledCell(lunar, cell);
        Vec3 onTheGoo = Vec3.atBottomCenterOf(cell).add(0, (double) UPDRAFT_LAYERS / VolumeCellBlock.MAX_LAYERS, 0);
        ServerPlayer inside = placeInLunar(helper, lunar, onTheGoo);
        ServerPlayer outside = placeInLunar(helper, lunar, onTheGoo.add(OUTSIDE_OFFSET, 0, 0));
        boolean[] read = {false};
        boolean[] started = {false};
        helper.onEachTick(() -> {
            if (read[0]) {
                return;
            }
            if (!started[0]) {
                if (!lunar.isPositionEntityTicking(cell)) {
                    return;
                }
                started[0] = true;
                inside.setAirSupply(PART_FULL_AIR);
                outside.setAirSupply(PART_FULL_AIR);
            }
            inside.baseTick();
            outside.baseTick();
            if (inside.getAirSupply() <= PART_FULL_AIR) {
                return;
            }
            read[0] = true;
            int insideAir = inside.getAirSupply();
            int outsideAir = outside.getAirSupply();
            lunar.getServer().getPlayerList().remove(inside);
            lunar.getServer().getPlayerList().remove(outside);
            lunar.setChunkForced(chunkX, chunkZ, false);
            helper.assertTrue(outsideAir < PART_FULL_AIR,
                    String.format(COLUMN_REFILLS, PART_FULL_AIR, insideAir, outsideAir));
            helper.succeed();
        });
    }

    /**
     * Lays a stone floor under an Updraft cell of the test's layers and stone on its four sides, so the cell stands
     * walled and pours none of its layers away.
     *
     * @param lunar goo:lunar
     * @param cell  where the cell stands
     */
    private static void layWalledCell(ServerLevel lunar, BlockPos cell) {
        BlockPos.betweenClosed(cell.offset(-1, -1, -1), cell.offset(1, -1, 1))
                .forEach(floor -> lunar.setBlockAndUpdate(floor.immutable(), Blocks.STONE.defaultBlockState()));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            lunar.setBlockAndUpdate(cell.relative(side), Blocks.STONE.defaultBlockState());
        }
        lunar.setBlockAndUpdate(cell, GooBlocks.TYPHOON_UPDRAFT.get().defaultBlockState()
                .setValue(VolumeCellBlock.LAYERS, UPDRAFT_LAYERS));
    }

    /**
     * Places a survival player in lunar with its feet at a point, its air part full.
     *
     * @param helper the gametest helper
     * @param lunar  goo:lunar
     * @param feet   where the player's feet stand
     * @return the player
     */
    private static ServerPlayer placeInLunar(GameTestHelper helper, ServerLevel lunar, Vec3 feet) {
        ServerPlayer player = SurvivalPlayers.placeIn(helper);
        travel(player, new TeleportTransition(lunar, feet, Vec3.ZERO, 0F, 0F, TeleportTransition.DO_NOTHING));
        player.setAirSupply(PART_FULL_AIR);
        return player;
    }

    /**
     * Carries the player to another level as a client would arrive: a real client acknowledges the dimension change
     * and reports itself loaded, and until both the server holds the player invulnerable.
     *
     * @param player     the player
     * @param transition where the player goes
     */
    static void travel(ServerPlayer player, TeleportTransition transition) {
        player.teleport(transition);
        player.hasChangedDimension();
        player.connection.markClientLoaded();
    }

    /**
     * Runs the player's own base tick, where vanilla's breath and NeoForge's breathe and drown events land.
     *
     * @param player the player
     * @param ticks  how many ticks
     */
    static void tick(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            player.baseTick();
        }
    }
}
