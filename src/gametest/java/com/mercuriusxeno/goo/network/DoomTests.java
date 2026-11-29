package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.dire.DoomBonus;
import com.mercuriusxeno.goo.ability.dire.DoomMark;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.network.GooEffectScheduler.PendingEffect;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for Dire's Doom: a doomed zombie's first hit deals the base damage plus the bonus its time doomed earned
 * and clears the mark, its second deals the base alone, and an undoomed zombie loses the base each time.
 * decision doom-makes-the-next-hit-deal-bonus-by-time-doomed
 */
@RegistersGameTests
public final class DoomTests {
    private static final String DOOMED_ZOMBIE_TAKES_THE_BONUS_ONCE = "doomed_zombie_takes_the_bonus_once";
    private static final String UNDOOMED_ZOMBIE_TAKES_THE_BASE = "undoomed_zombie_takes_the_base";
    private static final Identifier DIRE_DOOM = Identifier.parse("goo:dire_doom");
    private static final BlockPos ZOMBIE_POS = new BlockPos(2, 1, 2);
    /** The ticks the zombie carries doom before it is struck. */
    private static final int TICKS_DOOMED = 60;
    /** The ticks between the first hit and the second, past a mob's hurt immunity. */
    private static final int TICKS_BETWEEN_HITS = 20;
    /** Each hit's damage, through armor, so the zombie's two armor points take none of it. */
    private static final float BASE_HIT = 2f;
    private static final float DELTA = 0.01f;
    private static final String ABILITIES_REQUIRED = "dire_doom should be registered";
    private static final String NOT_DOOMED = "Doom should mark the zombie";
    private static final String FIRST_HIT = "The doomed zombie's first hit should deal %.2f, dealt %.2f";
    private static final String SECOND_HIT = "The second hit should deal the base %.2f, dealt %.2f";
    private static final String MARK_STANDS = "The first hit should clear the doom mark";
    private static final String CONTROL_HIT = "An undoomed zombie should lose the base %.2f each hit, lost %.2f then %.2f";

    private DoomTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, DOOMED_ZOMBIE_TAKES_THE_BONUS_ONCE,
                DoomTests::doomedZombieTakesTheBonusOnce);
        GooTestFunctions.registerTest(registrar, UNDOOMED_ZOMBIE_TAKES_THE_BASE, DoomTests::undoomedZombieTakesTheBase);
    }

    /**
     * A zombie doomed, left doomed a set time and struck twice loses the base plus the bonus, then the base.
     *
     * @param helper the gametest helper
     */
    public static void doomedZombieTakesTheBonusOnce(GameTestHelper helper) {
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.DIRE);
        Zombie zombie = helmeted(helper);
        AbilityDefinition ability = AbilityRegistry.of(helper.getLevel()).getAbility(DIRE_DOOM);
        helper.assertTrue(ability != null, ABILITIES_REQUIRED);
        GooEffectScheduler.applyEffect(new PendingEffect(0, helper.getLevel(), caster, ability.gooType(),
                zombie.getId(), zombie.blockPosition(), Direction.UP, DIRE_DOOM.toString()));
        helper.assertTrue(zombie.hasData(GooAttachments.DOOMED), NOT_DOOMED);
        DoomMark mark = zombie.getData(GooAttachments.DOOMED);
        helper.runAfterDelay(TICKS_DOOMED, () -> {
            float bonus = DoomBonus.of(helper.getLevel().getGameTime() - mark.laidAt(), mark.perSecond(), mark.cap());
            float first = struck(helper, zombie);
            boolean cleared = !zombie.hasData(GooAttachments.DOOMED);
            helper.runAfterDelay(TICKS_BETWEEN_HITS, () -> {
                float second = struck(helper, zombie);
                helper.getLevel().getServer().getPlayerList().remove(caster);
                helper.assertTrue(Math.abs(first - (BASE_HIT + bonus)) < DELTA,
                        String.format(FIRST_HIT, BASE_HIT + bonus, first));
                helper.assertTrue(cleared, MARK_STANDS);
                helper.assertTrue(Math.abs(second - BASE_HIT) < DELTA, String.format(SECOND_HIT, BASE_HIT, second));
                helper.succeed();
            });
        });
    }

    /**
     * An undoomed zombie struck twice the same way loses the base each time.
     *
     * @param helper the gametest helper
     */
    public static void undoomedZombieTakesTheBase(GameTestHelper helper) {
        Zombie zombie = helmeted(helper);
        helper.runAfterDelay(TICKS_DOOMED, () -> {
            float first = struck(helper, zombie);
            helper.runAfterDelay(TICKS_BETWEEN_HITS, () -> {
                float second = struck(helper, zombie);
                helper.assertTrue(Math.abs(first - BASE_HIT) < DELTA && Math.abs(second - BASE_HIT) < DELTA,
                        String.format(CONTROL_HIT, BASE_HIT, first, second));
                helper.succeed();
            });
        });
    }

    private static Zombie helmeted(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, ZOMBIE_POS);
        // the bay stands open to the sky, and a bare-headed zombie's sunburn would pass for a hit
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    private static float struck(GameTestHelper helper, Zombie zombie) {
        float before = zombie.getHealth();
        zombie.setInvulnerableTime(0);
        zombie.hurtServer(helper.getLevel(), zombie.damageSources().magic(), BASE_HIT);
        return before - zombie.getHealth();
    }
}
