package com.mercuriusxeno.goo.block.alientech;

import com.mercuriusxeno.goo.block.BlockEntityTicks;
import com.mercuriusxeno.goo.registry.GooBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * The alien elevator: an alien tech force emitter pointing up or down, which pushes what stands in the column it
 * points along, four blocks of it for each level of the redstone signal it holds and sixty with none, its motes
 * streaming along it. Placed against a ceiling it points
 * down, and against a floor or a wall it points up.
 * decision alien-elevator-pushes-up-or-down-its-column
 * decision alien-elevator-reaches-four-blocks-per-redstone-level
 */
public class AlienElevatorBlock extends BaseEntityBlock {

    /** The way the elevator pushes, up or down its column. */
    public static final EnumProperty<Direction> FACING = EnumProperty.create("facing", Direction.class,
            Direction.UP, Direction.DOWN);
    /** The redstone signal the elevator holds, 0 to 15. */
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static final BlockEntityTicks<AlienElevatorBlockEntity> TICKS = BlockEntityTicks.bothSides(
            GooBlockEntities.ALIEN_ELEVATOR, AlienElevatorBlockEntity::serverTick,
            AlienElevatorBlockEntity::clientTick);

    /**
     * Creates the elevator, pointing up and unpowered.
     *
     * @param properties the block properties
     */
    public AlienElevatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(POWER, 0));
    }

    /**
     * The column an elevator's state pushes along from where it stands.
     *
     * @param pos   where the elevator stands
     * @param state the elevator's state
     * @return the column
     */
    public static ElevatorColumn columnOf(BlockPos pos, BlockState state) {
        return ElevatorColumn.of(pos, state.getValue(FACING), state.getValue(POWER));
    }

    /**
     * Sets the elevator's power to the strongest signal reaching it, where that differs from what it holds.
     *
     * @param level the level
     * @param pos   where the elevator stands
     * @param state the elevator's state
     * @return the elevator's state holding the signal
     */
    static BlockState takeUpSignal(Level level, BlockPos pos, BlockState state) {
        int signal = level.getBestNeighborSignal(pos);
        if (signal == state.getValue(POWER)) {
            return state;
        }
        BlockState powered = state.setValue(POWER, signal);
        level.setBlock(pos, powered, UPDATE_CLIENTS);
        return powered;
    }

    /**
     * The way an elevator placed against a face points: down from a ceiling, up from a floor or a wall.
     *
     * @param clicked the face clicked
     * @return the facing
     */
    static Direction facingFromClicked(Direction clicked) {
        return clicked == Direction.DOWN ? Direction.DOWN : Direction.UP;
    }

    @Override
    public BlockState getStateForPlacement(@NonNull BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, facingFromClicked(context.getClickedFace()))
                .setValue(POWER, context.getLevel().getBestNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(@NonNull BlockState state, @NonNull Level level, @NonNull BlockPos pos,
                                   @NonNull Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
        if (!level.isClientSide()) {
            takeUpSignal(level, pos, state);
        }
    }

    @Override
    protected @NonNull RenderShape getRenderShape(@NonNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return new AlienElevatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(@NonNull Level level,
                                                                           @NonNull BlockState state,
                                                                           @NonNull BlockEntityType<T> type) {
        return TICKS.tickerFor(level, type);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(FACING, POWER);
    }
}
