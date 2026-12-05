package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alientech.AlienElevatorBlock;
import com.mercuriusxeno.goo.block.alientech.AttenuatorAmount;
import com.mercuriusxeno.goo.block.alientech.AttenuatorBlock;
import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for the attenuator plate: chained attenuators set an alien elevator at their front to an exact signal,
 * two adding 8s to 15 and an adding 8 into a subtracting 1 to 7, a reach of 28; and a click on the switch torch steps
 * the amount 1, 2, 4, 8 and back to 1 while a click on the button flips adding and subtracting.
 * decision redstone-device-sets-an-exact-signal-strength
 * decision attenuator-works-like-the-metronome
 */
@RegistersGameTests
public final class AttenuatorBlockTests {
    private static final String TWO_ADDING_EIGHTS_POWER_AN_ELEVATOR_FULLY =
            "attenuator_two_adding_eights_power_an_elevator_fully";
    private static final String EIGHT_LESS_ONE_POWERS_AN_ELEVATOR_TO_SEVEN =
            "attenuator_eight_less_one_powers_an_elevator_to_seven";
    private static final String CLICKS_STEP_THE_AMOUNT_AND_FLIP_THE_MODE =
            "attenuator_clicks_step_the_amount_and_flip_the_mode";

    /** Each plate's back faces west, so the chain runs east into the elevator. */
    private static final Direction BACK = Direction.WEST;
    private static final BlockPos FIRST = new BlockPos(1, 1, 2);
    private static final BlockPos SECOND = FIRST.relative(BACK.getOpposite());
    private static final BlockPos ELEVATOR = SECOND.relative(BACK.getOpposite());
    /** Ticks left for the chain's two delays and the elevator's update to settle. */
    private static final int SETTLE = 20;
    private static final int FULL = 15;
    private static final int SEVEN = 7;
    private static final double PIXEL = 1.0 / 16;
    /** The plate's top, where the button and the torch stand. */
    private static final double PLATE_TOP = 2 * PIXEL;
    /** The switch torch's top center at each amount's step, in pixels from the plate's center toward the front. */
    private static final int[] TORCH_TOWARD_FRONT = {0, 2, 4, 6};
    private static final int TORCH_HEIGHT = 5;
    /** The button's top center, in pixels from the plate's center toward the back. */
    private static final int BUTTON_TOWARD_BACK = 4;
    private static final int BUTTON_HEIGHT = 2;

    private static final String WRONG_CHAIN = "The chain's last attenuator should output %d, the elevator hold POWER %d"
            + " and reach %d; they read %d, %d and %.1f";
    private static final String WRONG_AMOUNT = "Click %d on the switch torch should step the amount to %s, read %s";
    private static final String WRONG_MODE = "Click %d on the button should leave subtracting %s, read %s";
    private static final String TORCH_FLIPPED = "A click on the switch torch should leave the mode be";
    private static final String BUTTON_STEPPED = "A click on the button should leave the amount be";

    private AttenuatorBlockTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, TWO_ADDING_EIGHTS_POWER_AN_ELEVATOR_FULLY,
                AttenuatorBlockTests::twoAddingEightsPowerAnElevatorFully);
        GooTestFunctions.registerTest(registrar, EIGHT_LESS_ONE_POWERS_AN_ELEVATOR_TO_SEVEN,
                AttenuatorBlockTests::eightLessOnePowersAnElevatorToSeven);
        GooTestFunctions.registerTest(registrar, CLICKS_STEP_THE_AMOUNT_AND_FLIP_THE_MODE,
                AttenuatorBlockTests::clicksStepTheAmountAndFlipTheMode);
    }

    /**
     * Two adding 8s chained output 15 into an elevator, which takes it up as its POWER, a reach of 60.
     *
     * @param helper the gametest helper
     */
    public static void twoAddingEightsPowerAnElevatorFully(GameTestHelper helper) {
        standChain(helper, false);
        helper.runAfterDelay(SETTLE, () -> assertChainSets(helper, FULL));
    }

    /**
     * An adding 8 into a subtracting 1 outputs 7 into an elevator, which takes it up as its POWER, a reach of 28.
     *
     * @param helper the gametest helper
     */
    public static void eightLessOnePowersAnElevatorToSeven(GameTestHelper helper) {
        standChain(helper, true);
        helper.runAfterDelay(SETTLE, () -> assertChainSets(helper, SEVEN));
    }

    /**
     * Four clicks on the switch torch step the amount from 1 to 2, 4, 8 and back to 1, leaving the mode be; two
     * clicks on the button flip it to subtracting and back, leaving the amount be.
     *
     * @param helper the gametest helper
     */
    public static void clicksStepTheAmountAndFlipTheMode(GameTestHelper helper) {
        helper.setBlock(FIRST.below(), Blocks.STONE);
        helper.setBlock(FIRST, plate(AttenuatorAmount.ONE, false));
        List<AttenuatorAmount> steps = List.of(AttenuatorAmount.TWO, AttenuatorAmount.FOUR, AttenuatorAmount.EIGHT,
                AttenuatorAmount.ONE);
        for (int click = 0; click < steps.size(); click++) {
            AttenuatorAmount before = helper.getBlockState(FIRST).getValue(AttenuatorBlock.AMOUNT);
            clickAt(helper, BACK.getOpposite(), TORCH_TOWARD_FRONT[before.ordinal()], TORCH_HEIGHT);
            BlockState after = helper.getBlockState(FIRST);
            helper.assertTrue(after.getValue(AttenuatorBlock.AMOUNT) == steps.get(click), String.format(WRONG_AMOUNT,
                    click + 1, steps.get(click), after.getValue(AttenuatorBlock.AMOUNT)));
            helper.assertFalse(after.getValue(AttenuatorBlock.SUBTRACTING), TORCH_FLIPPED);
        }
        for (int click = 1; click <= 2; click++) {
            clickAt(helper, BACK, BUTTON_TOWARD_BACK, BUTTON_HEIGHT);
            BlockState after = helper.getBlockState(FIRST);
            boolean subtracting = click % 2 == 1;
            helper.assertTrue(after.getValue(AttenuatorBlock.SUBTRACTING) == subtracting,
                    String.format(WRONG_MODE, click, subtracting, after.getValue(AttenuatorBlock.SUBTRACTING)));
            helper.assertTrue(after.getValue(AttenuatorBlock.AMOUNT) == AttenuatorAmount.ONE, BUTTON_STEPPED);
        }
        helper.succeed();
    }

    /**
     * Stands an adding 8 at the chain's back, then an 8 adding or a 1 subtracting, and an up elevator at its front,
     * each on stone.
     */
    private static void standChain(GameTestHelper helper, boolean lessOne) {
        for (BlockPos pos : new BlockPos[] {FIRST, SECOND, ELEVATOR}) {
            helper.setBlock(pos.below(), Blocks.STONE);
        }
        helper.setBlock(ELEVATOR, GooBlocks.ALIEN_ELEVATOR.get().defaultBlockState());
        helper.setBlock(FIRST, plate(AttenuatorAmount.EIGHT, false));
        helper.setBlock(SECOND, lessOne ? plate(AttenuatorAmount.ONE, true) : plate(AttenuatorAmount.EIGHT, false));
    }

    private static BlockState plate(AttenuatorAmount amount, boolean subtracting) {
        return GooBlocks.ATTENUATOR.get().defaultBlockState().setValue(AttenuatorBlock.FACING, BACK)
                .setValue(AttenuatorBlock.AMOUNT, amount).setValue(AttenuatorBlock.SUBTRACTING, subtracting);
    }

    /** Asserts the chain's last attenuator outputs the level and the elevator holds it, reaching four blocks a level. */
    private static void assertChainSets(GameTestHelper helper, int level) {
        BlockPos last = helper.absolutePos(SECOND);
        int output = helper.getLevel().getSignal(last, BACK);
        BlockState elevator = helper.getBlockState(ELEVATOR);
        int power = elevator.getValue(AlienElevatorBlock.POWER);
        double reach = AlienElevatorBlock.columnOf(helper.absolutePos(ELEVATOR), elevator).reach();
        int expectedReach = ElevatorColumn.reachOf(level);
        helper.assertTrue(output == level && power == level && reach == expectedReach,
                String.format(WRONG_CHAIN, level, level, expectedReach, output, power, reach));
        helper.succeed();
    }

    /**
     * Right-clicks the part standing {@code pixels} from the plate's center toward {@code side}, on its top
     * {@code height} pixels over the plate.
     */
    private static void clickAt(GameTestHelper helper, Direction side, int pixels, int height) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos abs = helper.absolutePos(FIRST);
        Vec3 at = Vec3.atBottomCenterOf(abs).add(side.getStepX() * pixels * PIXEL, PLATE_TOP + height * PIXEL,
                side.getStepZ() * pixels * PIXEL);
        helper.useBlock(FIRST, player, new BlockHitResult(at, Direction.UP, abs, false));
    }
}
