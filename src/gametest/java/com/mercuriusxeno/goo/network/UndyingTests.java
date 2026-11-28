package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.registry.GooMobEffects;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for Dire's Undying: a survival player holding Undying on the glove wears the dire held effect, takes a
 * lethal hit and stands at half a heart, and a player without Undying dies to the same hit.
 * decision undying-spends-dire-to-survive-a-killing-blow
 */
@RegistersGameTests
public final class UndyingTests {
    private static final String UNDYING_SURVIVES_LETHAL_DAMAGE = "undying_survives_lethal_damage";
    private static final String NO_UNDYING_DIES_TO_LETHAL_DAMAGE = "no_undying_dies_to_lethal_damage";
    private static final String UNDYING_SURVIVES_A_DEATH_NO_HIT_CAUSED = "undying_survives_a_death_no_hit_caused";
    private static final String SHOULD_OUTLIVE_THE_DEATH =
            "A player under Undying should outlive a death no hit caused at half a heart, alive %s at %.1f";
    private static final Identifier DIRE_UNDYING = Identifier.parse("goo:dire_undying");
    /** Far past a full bar of health. */
    private static final float LETHAL_HIT = 1000f;
    /** Half a heart, where Undying holds the player. */
    private static final float HALF_HEART = 1f;
    private static final String SHOULD_SURVIVE = "A player under Undying should stand at half a heart, alive %s at %.1f";
    private static final String SHOULD_WEAR_THE_HELD_EFFECT = "The player should wear the dire held effect, stands %s";
    private static final String SHOULD_DIE = "A player without Undying should die to the hit, alive %s at %.1f";

    private UndyingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, UNDYING_SURVIVES_LETHAL_DAMAGE, UndyingTests::undyingSurvivesLethalDamage);
        GooTestFunctions.registerTest(registrar, NO_UNDYING_DIES_TO_LETHAL_DAMAGE,
                UndyingTests::noUndyingDiesToLethalDamage);
        GooTestFunctions.registerTest(registrar, UNDYING_SURVIVES_A_DEATH_NO_HIT_CAUSED,
                UndyingTests::undyingSurvivesADeathNoHitCaused);
    }

    /**
     * A survival player holding Undying from the glove wears the dire held effect, takes a lethal hit and stands at
     * half a heart.
     *
     * @param helper the gametest helper
     */
    public static void undyingSurvivesLethalDamage(GameTestHelper helper) {
        ServerPlayer player = HeartOverlayTests.selfInvoked(helper, GooTypes.DIRE, DIRE_UNDYING);
        boolean wears = player.hasEffect(GooMobEffects.HELD_EFFECTS.get(GooTypes.DIRE));
        String standing = player.getActiveEffects().toString();
        player.hurtServer(helper.getLevel(), player.damageSources().generic(), LETHAL_HIT);
        boolean alive = player.isAlive();
        float health = player.getHealth();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(wears, String.format(SHOULD_WEAR_THE_HELD_EFFECT, standing));
        helper.assertTrue(alive && health == HALF_HEART, String.format(SHOULD_SURVIVE, alive, health));
        helper.succeed();
    }

    /**
     * A survival player holding Undying is killed outright, through no hit, as a kill that sets health would, and
     * stands at half a heart: Undying cancels the death itself, which a capped hit never reaches.
     *
     * @param helper the gametest helper
     */
    public static void undyingSurvivesADeathNoHitCaused(GameTestHelper helper) {
        ServerPlayer player = HeartOverlayTests.selfInvoked(helper, GooTypes.DIRE, DIRE_UNDYING);
        player.die(player.damageSources().genericKill());
        boolean alive = player.isAlive();
        float health = player.getHealth();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(alive && health == HALF_HEART, String.format(SHOULD_OUTLIVE_THE_DEATH, alive, health));
        helper.succeed();
    }

    /**
     * A survival player holding dire goo who has invoked nothing dies to the same lethal hit.
     *
     * @param helper the gametest helper
     */
    public static void noUndyingDiesToLethalDamage(GameTestHelper helper) {
        ServerPlayer player = SelfDeliveryTests.invoker(helper, GooTypes.DIRE);
        player.setGameMode(GameType.SURVIVAL);
        player.connection.markClientLoaded();
        player.hurtServer(helper.getLevel(), player.damageSources().generic(), LETHAL_HIT);
        boolean alive = player.isAlive();
        float health = player.getHealth();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(!alive, String.format(SHOULD_DIE, alive, health));
        helper.succeed();
    }
}
