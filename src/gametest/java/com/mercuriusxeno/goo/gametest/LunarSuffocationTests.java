package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Gametests for running out of air in lunar: out of water the player takes goo:lunar_suffocation, which hurts with
 * the plain hurt sound and sits in every tag drown sits in but the drowning one, while under water, in lunar and in
 * the overworld, the player still drowns.
 * decision diagnose-and-correct-the-drowning-sound-on-moon-suffocation
 * decision astral-air-drains-as-underwater
 */
@RegistersGameTests
public final class LunarSuffocationTests {
    private static final String LUNAR_AIR_RUNS_OUT_AS_SUFFOCATION = "lunar_air_runs_out_as_suffocation";
    private static final String LUNAR_SUFFOCATION_HURTS_WITH_THE_PLAIN_SOUND =
            "lunar_suffocation_hurts_with_the_plain_sound";
    private static final String LUNAR_SUFFOCATION_SITS_IN_DROWNS_TAGS = "lunar_suffocation_sits_in_drowns_tags";
    private static final String WATER_STILL_DROWNS_IN_LUNAR_AND_THE_OVERWORLD =
            "water_still_drowns_in_lunar_and_the_overworld";
    private static final String NO_KNOCKBACK_KEEPS_GOOS_ENVIRONMENTAL_HARM =
            "no_knockback_keeps_goos_environmental_harm";

    private static final ResourceKey<Level> LUNAR = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar"));
    private static final ResourceKey<DamageType> LUNAR_SUFFOCATION = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_suffocation"));
    /** The goo damage types minecraft:no_knockback holds: holy's Wisps smite, molten iron and lunar suffocation. */
    private static final List<ResourceKey<DamageType>> KNOCK_NO_ONE_BACK = List.of(
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Goo.MODID, "holy")),
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Goo.MODID, "molten_iron")),
            LUNAR_SUFFOCATION);
    /** One tick before vanilla's out-of-air threshold of -20 air. */
    private static final int LAST_BREATH = -19;
    /** Ticks enough to cross the threshold once and breathe on past it. */
    private static final int TICKS_PAST_THE_THRESHOLD = 5;
    /** Where the tests stand a player high in lunar's open air, clear of any terrain and of LunarAirTests' site. */
    private static final int OPEN_AIR_X = 2088;
    private static final int WATER_COLUMN_X = 2104;
    private static final int SITE_Z = 8;
    private static final int SITE_UNDER_THE_TOP = 32;

    private static final String LUNAR_REQUIRED = "The server should hold goo:lunar";
    private static final String TYPE_REQUIRED = "The damage-type registry should hold %s";
    private static final String SUFFOCATES = "A player out of air in lunar, out of water, should take"
            + " goo:lunar_suffocation and no minecraft:drown, took %s";
    private static final String PLAIN_HURT = "goo:lunar_suffocation should hurt as DamageEffects.HURT with"
            + " SoundEvents.PLAYER_HURT, read %s with %s";
    private static final String BYPASSES_ARMOR = "minecraft:drown should sit in minecraft:bypasses_armor, sits in %s";
    private static final String SHARES_TAG = "goo:lunar_suffocation should sit in %s as minecraft:drown does";
    private static final String KNOCKS_NO_ONE_BACK = "%s should sit in minecraft:no_knockback";
    private static final String DROWNS ="A player out of air under water in %s should take minecraft:drown and no"
            + " goo:lunar_suffocation, took %s";

    private LunarSuffocationTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LUNAR_AIR_RUNS_OUT_AS_SUFFOCATION,
                LunarSuffocationTests::lunarAirRunsOutAsSuffocation);
        GooTestFunctions.registerTest(registrar, LUNAR_SUFFOCATION_HURTS_WITH_THE_PLAIN_SOUND,
                LunarSuffocationTests::lunarSuffocationHurtsWithThePlainSound);
        GooTestFunctions.registerTest(registrar, LUNAR_SUFFOCATION_SITS_IN_DROWNS_TAGS,
                LunarSuffocationTests::lunarSuffocationSitsInDrownsTags);
        GooTestFunctions.registerTest(registrar, WATER_STILL_DROWNS_IN_LUNAR_AND_THE_OVERWORLD,
                LunarSuffocationTests::waterStillDrownsInLunarAndTheOverworld);
        GooTestFunctions.registerTest(registrar, NO_KNOCKBACK_KEEPS_GOOS_ENVIRONMENTAL_HARM,
                LunarSuffocationTests::noKnockbackKeepsGoosEnvironmentalHarm);
    }

    /**
     * minecraft:no_knockback, as the server loaded it, holds goo:holy, goo:molten_iron and goo:lunar_suffocation, so
     * lunar suffocation joining the tag leaves a Wisps cell's holy smite knocking no undead back, as before.
     * decision undead-touching-wisps-goo-erupt-in-flames-and-take-holy-damage-by-fill
     *
     * @param helper the gametest helper
     */
    public static void noKnockbackKeepsGoosEnvironmentalHarm(GameTestHelper helper) {
        for (ResourceKey<DamageType> type : KNOCK_NO_ONE_BACK) {
            helper.assertTrue(damageType(helper, type).is(DamageTypeTags.NO_KNOCKBACK),
                    String.format(KNOCKS_NO_ONE_BACK, type.identifier()));
        }
        helper.succeed();
    }

    /**
     * A survival player standing in lunar's open air with its air at its last breath is ticked past vanilla's
     * out-of-air threshold; every hit it takes is goo:lunar_suffocation, and none is minecraft:drown.
     *
     * @param helper the gametest helper
     */
    public static void lunarAirRunsOutAsSuffocation(GameTestHelper helper) {
        ServerLevel lunar = lunarOf(helper);
        BlockPos feet = siteIn(lunar, OPEN_AIR_X);
        ServerPlayer player = placeInLunar(helper, lunar, feet);
        List<Identifier> taken = hitsPastTheThreshold(player);
        lunar.getServer().getPlayerList().remove(player);
        helper.assertTrue(taken.contains(LUNAR_SUFFOCATION.identifier())
                && !taken.contains(DamageTypes.DROWN.identifier()), String.format(SUFFOCATES, taken));
        helper.succeed();
    }

    /**
     * goo:lunar_suffocation, as the server loaded it, hurts as DamageEffects.HURT, whose sound is the plain player
     * hurt sound rather than the drowning one.
     *
     * @param helper the gametest helper
     */
    public static void lunarSuffocationHurtsWithThePlainSound(GameTestHelper helper) {
        DamageType suffocation = damageType(helper, LUNAR_SUFFOCATION).value();
        helper.assertTrue(suffocation.effects() == DamageEffects.HURT
                        && suffocation.effects().sound() == SoundEvents.PLAYER_HURT,
                String.format(PLAIN_HURT, suffocation.effects(), suffocation.effects().sound()));
        helper.succeed();
    }

    /**
     * Every damage-type tag the loaded minecraft:drown sits in, minecraft:is_drowning excluded as drowning's own,
     * holds goo:lunar_suffocation too; minecraft:bypasses_armor is among them.
     *
     * @param helper the gametest helper
     */
    public static void lunarSuffocationSitsInDrownsTags(GameTestHelper helper) {
        Holder<DamageType> drown = damageType(helper, DamageTypes.DROWN);
        Holder<DamageType> suffocation = damageType(helper, LUNAR_SUFFOCATION);
        List<TagKey<DamageType>> shared = drown.tags().filter(tag -> !tag.equals(DamageTypeTags.IS_DROWNING)).toList();
        helper.assertTrue(shared.contains(DamageTypeTags.BYPASSES_ARMOR), String.format(BYPASSES_ARMOR, shared));
        for (TagKey<DamageType> tag : shared) {
            helper.assertTrue(suffocation.is(tag), String.format(SHARES_TAG, tag.location()));
        }
        helper.succeed();
    }

    /**
     * A survival player with its eyes in water and its air at its last breath, once in lunar and once in the
     * overworld, takes minecraft:drown past the out-of-air threshold and no goo:lunar_suffocation.
     *
     * @param helper the gametest helper
     */
    public static void waterStillDrownsInLunarAndTheOverworld(GameTestHelper helper) {
        ServerLevel lunar = lunarOf(helper);
        BlockPos lunarFeet = siteIn(lunar, WATER_COLUMN_X);
        fillTheColumn(lunar, lunarFeet, true);
        ServerPlayer inLunar = placeInLunar(helper, lunar, lunarFeet);
        List<Identifier> lunarTaken = hitsPastTheThreshold(inLunar);
        lunar.getServer().getPlayerList().remove(inLunar);
        fillTheColumn(lunar, lunarFeet, false);
        helper.assertTrue(drowned(lunarTaken), String.format(DROWNS, LUNAR.identifier(), lunarTaken));

        ServerPlayer inOverworld = SurvivalPlayers.placeIn(helper);
        BlockPos overworldFeet = inOverworld.blockPosition();
        fillTheColumn(helper.getLevel(), overworldFeet, true);
        List<Identifier> overworldTaken = hitsPastTheThreshold(inOverworld);
        helper.getLevel().getServer().getPlayerList().remove(inOverworld);
        fillTheColumn(helper.getLevel(), overworldFeet, false);
        helper.assertTrue(drowned(overworldTaken), String.format(DROWNS, Level.OVERWORLD.identifier(), overworldTaken));
        helper.succeed();
    }

    private static boolean drowned(List<Identifier> taken) {
        return taken.contains(DamageTypes.DROWN.identifier()) && !taken.contains(LUNAR_SUFFOCATION.identifier());
    }

    /**
     * Sets the player's air to its last breath and runs its own base tick past the out-of-air threshold, as
     * LunarAirTests runs it, listing the damage type of each hit that took health.
     *
     * @param player the player
     * @return each hit's damage type, in order
     */
    private static List<Identifier> hitsPastTheThreshold(ServerPlayer player) {
        player.setAirSupply(LAST_BREATH);
        List<Identifier> taken = new ArrayList<>();
        for (int tick = 0; tick < TICKS_PAST_THE_THRESHOLD; tick++) {
            float before = player.getHealth();
            LunarAirTests.tick(player, 1);
            DamageSource last = player.getLastDamageSource();
            if (player.getHealth() < before && last != null) {
                last.typeHolder().unwrapKey().map(ResourceKey::identifier).ifPresent(taken::add);
            }
        }
        return taken;
    }

    private static ServerLevel lunarOf(GameTestHelper helper) {
        ServerLevel lunar = helper.getLevel().getServer().getLevel(LUNAR);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        return lunar;
    }

    /**
     * A spot high in lunar's open air, its chunk loaded, reading no terrain height.
     *
     * @param lunar goo:lunar
     * @param x     the spot's x
     * @return where the player's feet stand
     */
    private static BlockPos siteIn(ServerLevel lunar, int x) {
        lunar.getChunk(x >> 4, SITE_Z >> 4);
        return new BlockPos(x, lunar.getMaxY() - SITE_UNDER_THE_TOP, SITE_Z);
    }

    private static ServerPlayer placeInLunar(GameTestHelper helper, ServerLevel lunar, BlockPos feet) {
        ServerPlayer player = SurvivalPlayers.placeIn(helper);
        LunarAirTests.travel(player, new TeleportTransition(lunar, Vec3.atBottomCenterOf(feet), Vec3.ZERO, 0F, 0F,
                TeleportTransition.DO_NOTHING));
        return player;
    }

    /**
     * Fills the two blocks a standing player's feet and eyes take with water, or clears them back to air; the test
     * reads the player within one game tick, before the water can flow.
     *
     * @param level the level
     * @param feet  where the player's feet stand
     * @param water true for water, false for air
     */
    private static void fillTheColumn(ServerLevel level, BlockPos feet, boolean water) {
        for (BlockPos block : List.of(feet, feet.above())) {
            level.setBlockAndUpdate(block, (water ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        }
    }

    private static Holder<DamageType> damageType(GameTestHelper helper, ResourceKey<DamageType> key) {
        Optional<Holder.Reference<DamageType>> held = helper.getLevel().registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE).get(key);
        helper.assertTrue(held.isPresent(), String.format(TYPE_REQUIRED, key.identifier()));
        return held.orElseThrow();
    }
}
