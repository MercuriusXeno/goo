package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.TickPriority;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The attenuator: a plate like a repeater whose front outputs the signal at its back plus or minus the amount dialed
 * on it, held to 0 to 15, so a chain of them sets an exact signal strength. FACING holds its back, the side its input
 * reads, as a repeater's does. The switch torch steps the amount through 1, 2, 4 and 8; the button flips adding and
 * subtracting. With nothing at its back an adding attenuator outputs its amount and a subtracting one outputs 0.
 * decision redstone-device-sets-an-exact-signal-strength
 * decision attenuator-works-like-the-metronome
 */
public class AttenuatorBlock extends DiodeBlock {

    /** The levels the attenuator adds or removes, stepped by its switch torch. */
    public static final EnumProperty<AttenuatorAmount> AMOUNT = EnumProperty.create("amount", AttenuatorAmount.class);
    /** Whether the button has flipped the attenuator to removing its amount. */
    public static final BooleanProperty SUBTRACTING = BooleanProperty.create("subtracting");
    /**
     * The signal the front outputs, held in the state so a change of strength while the front stays on reaches the
     * block in front of it, as a comparator holds its own in its block entity.
     */
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    /** The ticks between a change at the back and the front taking it up: one redstone tick, as a comparator's. */
    private static final int DELAY = 2;

    /**
     * Creates the block, placed on adding 1 and unpowered until its first tick.
     *
     * @param properties the block properties
     */
    public AttenuatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(AMOUNT, AttenuatorAmount.ONE).setValue(SUBTRACTING, false).setValue(POWER, 0)
                .setValue(POWERED, false));
    }

    /**
     * The state outputting a signal, its POWERED lit while that signal is above 0.
     *
     * @param state  the attenuator's state
     * @param output the signal its front outputs, 0 to 15
     * @return the state holding that output
     */
    public static BlockState withOutput(BlockState state, int output) {
        return state.setValue(POWER, output).setValue(POWERED, output > 0);
    }

    /**
     * The shape its model draws, the switch torch and the button standing on the plate, which a look lands on.
     * operator ruling 2026-11-28: the model is what a click hits
     */
    @Override
    protected @NonNull VoxelShape getShape(@NonNull BlockState state, @NonNull BlockGetter level,
                                           @NonNull BlockPos pos, @NonNull CollisionContext context) {
        return AttenuatorShape.of(state.getValue(FACING), state.getValue(AMOUNT));
    }

    /**
     * The plate alone, which a walker stands on, as a repeater's is.
     */
    @Override
    protected @NonNull VoxelShape getCollisionShape(@NonNull BlockState state, @NonNull BlockGetter level,
                                                    @NonNull BlockPos pos, @NonNull CollisionContext context) {
        return super.getShape(state, level, pos, context);
    }

    @Override
    protected int getDelay(@NonNull BlockState state) {
        return DELAY;
    }

    @Override
    protected int getOutputSignal(@NonNull BlockGetter level, @NonNull BlockPos pos, @NonNull BlockState state) {
        return state.getValue(POWER);
    }

    @Override
    protected boolean shouldTurnOn(@NonNull Level level, @NonNull BlockPos pos, @NonNull BlockState state) {
        return outputFor(level, pos, state) > 0;
    }

    /**
     * Schedules the front to take up a new output where the signal at the back changes it.
     */
    @Override
    protected void checkTickOnNeighbor(@NonNull Level level, @NonNull BlockPos pos, @NonNull BlockState state) {
        if (outputFor(level, pos, state) != state.getValue(POWER)
                && !level.getBlockTicks().willTickThisTick(pos, this)) {
            TickPriority priority = shouldPrioritize(level, pos, state) ? TickPriority.HIGH : TickPriority.NORMAL;
            level.scheduleTick(pos, this, DELAY, priority);
        }
    }

    @Override
    protected void tick(@NonNull BlockState state, @NonNull ServerLevel level, @NonNull BlockPos pos,
                        @NonNull RandomSource random) {
        refreshOutput(level, pos, state);
    }

    /**
     * A newly placed attenuator schedules its first output, so an adding one with nothing at its back outputs its
     * amount.
     */
    @Override
    protected void onPlace(@NonNull BlockState state, @NonNull Level level, @NonNull BlockPos pos,
                           @NonNull BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            checkTickOnNeighbor(level, pos, state);
        }
    }

    /**
     * Steps the amount on a click on the switch torch, or flips adding and subtracting on a click on the button.
     */
    @Override
    protected @NonNull InteractionResult useWithoutItem(@NonNull BlockState state, @NonNull Level level,
                                                        @NonNull BlockPos pos, @NonNull Player player,
                                                        @NonNull BlockHitResult hitResult) {
        if (!player.getAbilities().mayBuild) {
            return InteractionResult.PASS;
        }
        BlockState dialed = PlatePart.hitBy(state.getValue(FACING), pos, hitResult.getLocation())
                == PlatePart.SWITCH_TORCH ? state.cycle(AMOUNT) : state.cycle(SUBTRACTING);
        level.setBlock(pos, dialed, UPDATE_CLIENTS);
        refreshOutput(level, pos, dialed);
        return InteractionResult.SUCCESS;
    }

    /**
     * Sets the front's output to what the signal at the back and the dial give, telling the block in front where it
     * changes.
     *
     * @param level the level holding the attenuator
     * @param pos   its position
     * @param state its state
     */
    private void refreshOutput(Level level, BlockPos pos, BlockState state) {
        int output = outputFor(level, pos, state);
        if (output != state.getValue(POWER)) {
            BlockState outputting = withOutput(state, output);
            level.setBlock(pos, outputting, UPDATE_CLIENTS);
            updateNeighborsInFront(level, pos, outputting);
        }
    }

    /**
     * The output the signal at the back and the dial give.
     *
     * @param level the level holding the attenuator
     * @param pos   its position
     * @param state its state
     * @return the output, 0 to 15
     */
    private int outputFor(Level level, BlockPos pos, BlockState state) {
        return AttenuatorSignal.outputOf(getInputSignal(level, pos, state), state.getValue(AMOUNT).levels(),
                state.getValue(SUBTRACTING));
    }

    /**
     * Dust joins the attenuator at its back and its front, as it does a repeater.
     */
    @Override
    protected boolean shouldRedstoneWireConnectTo(@NonNull BlockState state, @NonNull BlockGetter level,
                                                  @NonNull BlockPos pos, @Nullable Direction direction) {
        return direction != null && direction.getAxis() == state.getValue(FACING).getAxis();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(FACING, AMOUNT, SUBTRACTING, POWER, POWERED);
    }
}
