package com.mercuriusxeno.goo.block.alientech;

import com.mercuriusxeno.goo.ISidedProxy;
import com.mercuriusxeno.goo.registry.GooBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;

/**
 * The alien elevator's ticks. Each server tick the elevator takes up the signal reaching it, so one a structure laid
 * without neighbor updates powers all the same, then pushes every entity standing in its column but a player and
 * clears every one's fall. A player's own client moves it, so each client tick pushes the local player standing in
 * the column, and streams the elevator's motes along it.
 * decision alien-elevator-pushes-up-or-down-its-column
 * decision alien-elevator-reaches-four-blocks-per-redstone-level
 */
public class AlienElevatorBlockEntity extends BlockEntity {

    /**
     * Creates the elevator's block entity.
     *
     * @param pos   where it stands
     * @param state the elevator's state
     */
    public AlienElevatorBlockEntity(BlockPos pos, BlockState state) {
        super(GooBlockEntities.ALIEN_ELEVATOR.get(), pos, state);
    }

    /**
     * Takes up the signal reaching the elevator and pushes what stands in its column, players aside.
     *
     * @param level    the server level
     * @param pos      where the elevator stands
     * @param state    the elevator's state
     * @param elevator the block entity
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, AlienElevatorBlockEntity elevator) {
        BlockState powered = AlienElevatorBlock.takeUpSignal(level, pos, state);
        ElevatorColumn column = AlienElevatorBlock.columnOf(pos, powered);
        for (Entity entity : level.getEntities((Entity) null, column.box(), entity -> !entity.isSpectator())) {
            if (!column.holds(entity.position())) {
                continue;
            }
            entity.resetFallDistance();
            if (entity instanceof Player) {
                continue;
            }
            Vec3 now = entity.getDeltaMovement();
            column.pushed(now, entity.position(), entity.isShiftKeyDown()).filter(pushed -> !pushed.equals(now))
                    .ifPresent(pushed -> {
                        entity.setDeltaMovement(pushed);
                        entity.syncVelocity = true;
                    });
        }
    }

    /**
     * Streams the elevator's motes along its column, and pushes the local player where it stands in the column and
     * moves on its own, out of creative flight, water, lava, a mount and elytra flight.
     * decision alien-elevator-streams-its-own-motes-along-its-push
     *
     * @param level    the client level
     * @param pos      where the elevator stands
     * @param state    the elevator's state
     * @param elevator the block entity
     */
    public static void clientTick(Level level, BlockPos pos, BlockState state, AlienElevatorBlockEntity elevator) {
        ElevatorColumn column = AlienElevatorBlock.columnOf(pos, state);
        ISidedProxy.get().streamElevatorMotes(level, pos, column);
        for (Player player : level.getEntitiesOfClass(Player.class, column.box(), Player::isLocalPlayer)) {
            if (movesOnItsOwn(player)) {
                Optional<Vec3> pushed = column.pushed(player.getDeltaMovement(), player.position(),
                        player.isShiftKeyDown());
                pushed.ifPresent(player::setDeltaMovement);
            }
        }
    }

    private static boolean movesOnItsOwn(Player player) {
        boolean swims = player.isInWater() || player.isInLava();
        return !player.getAbilities().flying && !swims && !player.isPassenger() && !player.isFallFlying();
    }
}
