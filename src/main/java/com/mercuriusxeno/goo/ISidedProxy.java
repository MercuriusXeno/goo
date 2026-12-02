package com.mercuriusxeno.goo;

import com.mercuriusxeno.goo.ability.program.Step;
import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.entity.BlockHunk;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import java.util.List;

/**
 * Dist-safe proxy for operations that differ between client and server.
 * The client implementation is installed by {@link com.mercuriusxeno.goo.client.GooClientSetup}
 * (Dist.CLIENT only). Common-side code calls {@link #get()} and never
 * references client classes directly.
 */
public interface ISidedProxy {

    /** No-op server proxy. All methods return safe defaults. */
    ISidedProxy SERVER = new ISidedProxy() {};

    /** The active proxy instance. Client on client dist, SERVER on server. */
    ISidedProxy[] INSTANCE = { SERVER };

    /**
     * Returns the active proxy.
     *
     * @return the active proxy instance
     */
    static ISidedProxy get() {
        return INSTANCE[0];
    }

    /**
     * Returns the current crosshair hit result, or null.
     * Server: always null.
     *
     * @return the crosshair hit result, or null on server
     */
    default @Nullable HitResult getCrosshairHit() {
        return null;
    }

    /**
     * Starts a glove press on the client's input gate, which throws on a
     * short release and opens the radial on a hold. Server: does nothing,
     * since only the client aims (decision client-handlers-under-client-network).
     *
     * @param hand the hand holding the glove
     */
    default void pressGlove(InteractionHand hand) {
    }

    /**
     * The steps an ability the client holds synced runs, which a block
     * reads where it acts on the client's own player. Server: none, since
     * the server reads the ability registry through its level.
     * slick-coats-the-ground-with-kinetic-speed
     *
     * @param abilityId the ability resource id string
     * @return the synced ability's steps, empty where none was synced
     */
    default List<Step> syncedAbilityProgram(String abilityId) {
        return List.of();
    }

    /**
     * Begins drawing a hunk the client has seen strike something come apart
     * block by block. Server: does nothing, since only the client draws it
     * (decision rock-grabs-hunks-of-rock-goo-blocks-as-a-huckable-entity).
     *
     * @param hunk the shattering hunk
     */
    default void hunkShattered(BlockHunk hunk) {
    }

    /**
     * Notes an Updraft cell the client draws, so its wind blows up its
     * column each tick it stands. Server: does nothing, since only the client
     * draws wind.
     * updraft-blob-stands-a-column-of-wind
     *
     * @param cell the Updraft cell
     */
    default void seeUpdraftCell(BlockPos cell) {
    }

    /**
     * Blows an alien elevator's wind line along its column on its tick of
     * Updraft's cadence. Server: does nothing, since only the client draws wind.
     * decision alien-elevator-blows-updraft-wind-along-its-push
     *
     * @param level    the client level
     * @param elevator where the elevator stands
     * @param column   the column it pushes along
     */
    default void blowElevatorWind(Level level, BlockPos elevator, ElevatorColumn column) {
    }

    /**
     * Keeps a client loop sounding one more tick at a point, starting it when
     * none sounds for the key; a loop left unfed fades out. Server: does
     * nothing, since only the client plays sound
     * (decision spire-rumbles-like-a-dull-earthquake).
     *
     * @param key    what the loop belongs to
     * @param sound  the looped sound's id
     * @param source the mixer channel it plays on
     * @param volume the volume it swells to
     * @param at     where it plays
     */
    default void keepLoopAlive(Object key, Identifier sound, SoundSource source, float volume, Vec3 at) {
    }

    /**
     * Opens the known items menu for the plexer at a position. Server: does nothing, since the menu
     * is the client's and its pick reaches the server as a payload.
     * decision right-click-on-the-plexer-opens-the-known-items-menu
     *
     * @param plexer the plexer's position
     */
    default void openPlexerMenu(BlockPos plexer) {
    }
}
