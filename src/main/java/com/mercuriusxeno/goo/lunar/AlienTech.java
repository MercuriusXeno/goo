package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alientech.MetronomeBlock;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The alien tech lunar's buildings hold, and the one placement every building stands it by: switched on and doing its
 * job as its block does once a player places and powers it. A light beacon, a relay, a reflector and an oculus stand on
 * the floor beneath them, their block entities shining, linking and holding their rails from their first tick; a
 * metronome is set ticking at its first beat, since generation never runs the start a player's placement does. Each
 * drops itself when mined, so a player takes it home to melt in a crucible.
 * decision alien-tech-in-buildings-runs-and-can-be-mined
 * decision utility-blocks-found-in-lunar-are-learned-and-recreated-at-will
 */
public enum AlienTech {
    /** The metronome, pulsing out its front. */
    METRONOME,
    /** The reflector, carrying light along its rails. */
    REFLECTOR,
    /** The light beacon, shining its column. */
    LIGHT_BEACON,
    /** The relay, carrying a signal through its network. */
    RELAY,
    /** The oculus, the node Blink snaps to. */
    OCULUS;

    /** The ticks before a placed metronome's first beat, a player's placement's. */
    private static final int FIRST_BEAT = 1;

    /**
     * The tech's block.
     *
     * @return the block
     */
    public Block block() {
        return switch (this) {
            case METRONOME -> GooBlocks.METRONOME.get();
            case REFLECTOR -> GooBlocks.REFLECTOR.get();
            case LIGHT_BEACON -> GooBlocks.LIGHT_BEACON.get();
            case RELAY -> GooBlocks.RELAY.get();
            case OCULUS -> GooBlocks.OCULUS.get();
        };
    }

    /**
     * Stands a tech block switched on where a building holds it: sets it, standing on the floor beneath it, and sets a
     * metronome beating.
     *
     * @param level the level being built in
     * @param pos   where the tech stands
     * @param state the tech's block state
     * @param flags the block flags the building places with
     */
    public static void stand(LevelAccessor level, BlockPos pos, BlockState state, int flags) {
        level.setBlock(pos, state, flags);
        if (state.getBlock() instanceof MetronomeBlock metronome) {
            level.scheduleTick(pos, metronome, FIRST_BEAT);
        }
    }
}
