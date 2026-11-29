package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.program.UpdraftStep;
import com.mercuriusxeno.goo.block.ability.CellBinding;
import com.mercuriusxeno.goo.block.ability.UpdraftCellBlock;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.jspecify.annotations.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Updraft's look: frost's wind lines without snowflakes rise from each
 * Updraft cell in every chunk the client holds, up through its column, as
 * tall as the cell holds layers and as wide as the updraft step names, about
 * three a second within 64 blocks of the camera and fewer by distance squared
 * past it, never more than one line a tick however many frames draw it.
 * updraft-blob-stands-a-column-of-wind
 * updraft-goo-lifts-one-block-per-layer
 * updraft-cell-blows-three-to-four-wind-lines-a-second
 * updraft-wind-lines-blow-to-render-distance-thinned-far-away
 */
@EventBusSubscriber(modid = Goo.MODID, value = Dist.CLIENT)
public final class UpdraftWind {

    /** The game time each standing column last blew a line, so a tick drawn over many frames blows once. */
    private static final Map<BlockPos, Long> BLOWN_AT = new ConcurrentHashMap<>();
    /** Ticks a column goes unseen before its record is dropped. */
    private static final long FORGET_AFTER_TICKS = 40;
    /** The game time the unseen columns were last dropped, so every loaded chunk's cells drop them once a tick. */
    private static final AtomicLong SWEPT_AT = new AtomicLong(Long.MIN_VALUE);
    /** The Updraft cells in the chunks the client holds, each blowing up its column while it stands. */
    private static final Set<BlockPos> CELLS = ConcurrentHashMap.newKeySet();
    /**
     * The ticks between a cell's lines within 64 blocks of the camera, about three a second.
     * updraft-cell-blows-three-to-four-wind-lines-a-second
     */
    static final int WIND_EVERY_TICKS = 6;
    /**
     * The distance from the camera, squared, past which a cell's lines thin by distance squared.
     * updraft-wind-lines-blow-to-render-distance-thinned-far-away
     */
    private static final double FULL_WIND_WITHIN_SQUARED = 64.0 * 64.0;
    /** The blocks along each edge of a chunk section. */
    private static final int SECTION_SPAN = 16;

    private UpdraftWind() {
    }

    /**
     * A column's size.
     *
     * @param radius the column's half width in blocks
     * @param height the column's height in blocks
     */
    record Column(double radius, double height) {
    }

    /**
     * The column an Updraft cell blows its wind through: as tall in blocks
     * as the cell holds layers, and as wide as the updraft step names.
     * updraft-goo-lifts-one-block-per-layer
     *
     * @param updraft the updraft step
     * @param layers  the cell's layers
     * @return the column
     */
    static Column columnOf(UpdraftStep updraft, int layers) {
        return new Column(updraft.halfWidth(), UpdraftStep.heightOver(layers));
    }

    /**
     * Notes an Updraft cell the client draws, so its wind blows up its
     * column each tick from then on.
     *
     * @param cell the Updraft cell
     */
    public static void seeCell(BlockPos cell) {
        CELLS.add(cell.immutable());
    }

    /**
     * Notes a block the client changes, so an Updraft cell placed in a chunk
     * already loaded blows however far from the camera it stands.
     * updraft-wind-lines-blow-to-render-distance-thinned-far-away
     *
     * @param pos   the block
     * @param state the block standing there now
     */
    public static void blockChanged(BlockPos pos, BlockState state) {
        if (isUpdraftCell(state)) {
            seeCell(pos);
        }
    }

    /**
     * Notes every Updraft cell in a chunk the client loads.
     * updraft-wind-lines-blow-to-render-distance-thinned-far-away
     *
     * @param event the chunk load
     */
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel().isClientSide() && event.getChunk() instanceof LevelChunk chunk) {
            loadChunk(chunk);
        }
    }

    /**
     * Drops the Updraft cells of a chunk the client unloads.
     *
     * @param event the chunk unload
     */
    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            unloadChunk(event.getChunk().getPos());
        }
    }

    /**
     * Notes every Updraft cell a chunk holds, skipping each section whose
     * palette holds no Updraft cell.
     *
     * @param chunk the loaded chunk
     */
    static void loadChunk(LevelChunk chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (!section.hasOnlyAir() && section.maybeHas(UpdraftWind::isUpdraftCell)) {
                seeCellsIn(section, chunk.getPos().getBlockAt(0,
                        SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index)), 0));
            }
        }
    }

    private static void seeCellsIn(LevelChunkSection section, BlockPos corner) {
        for (int y = 0; y < SECTION_SPAN; y++) {
            for (int z = 0; z < SECTION_SPAN; z++) {
                for (int x = 0; x < SECTION_SPAN; x++) {
                    if (isUpdraftCell(section.getBlockState(x, y, z))) {
                        CELLS.add(corner.offset(x, y, z));
                    }
                }
            }
        }
    }

    /**
     * Drops every noted cell standing in a chunk.
     *
     * @param chunk the unloaded chunk
     */
    static void unloadChunk(ChunkPos chunk) {
        CELLS.removeIf(cell -> SectionPos.blockToSectionCoord(cell.getX()) == chunk.x()
                && SectionPos.blockToSectionCoord(cell.getZ()) == chunk.z());
    }

    /**
     * The noted Updraft cells.
     *
     * @return a copy of the cells
     */
    static Set<BlockPos> cells() {
        return Set.copyOf(CELLS);
    }

    private static boolean isUpdraftCell(BlockState state) {
        return state.getBlock() instanceof UpdraftCellBlock;
    }

    /**
     * Blows this tick's line up the column of every noted Updraft cell,
     * forgetting a cell no longer standing.
     *
     * @param event the client tick event
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused() || CELLS.isEmpty()) {
            return;
        }
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        CELLS.removeIf(cell -> !isUpdraftCell(level.getBlockState(cell)));
        AbilitySyncHandler.ClientAbility ability = AbilitySyncHandler.findAbility(
                CellBinding.UPDRAFT.layingAbility().toString());
        Optional<UpdraftStep> updraft = ability == null ? Optional.empty() : UpdraftStep.in(ability.behaviors());
        updraft.ifPresent(step -> CELLS.forEach(cell -> blowUp(level, cell, step, camera)));
    }

    /**
     * Whether a cell blows its line on this tick: once in every
     * {@value #WIND_EVERY_TICKS} ticks within 64 blocks of the camera, and
     * past it that many times the distance over 64 squared, at a tick its
     * position picks, so the cells of a patch blow at their own times rather
     * than all at once.
     * updraft-cell-blows-three-to-four-wind-lines-a-second
     * updraft-wind-lines-blow-to-render-distance-thinned-far-away
     *
     * @param cell            the Updraft cell
     * @param gameTime        the game time
     * @param distanceSquared the cell's distance from the camera, squared
     * @return true on the cell's tick of the cadence
     */
    static boolean blowsOnCadence(BlockPos cell, long gameTime, double distanceSquared) {
        long everyTicks = Math.round(WIND_EVERY_TICKS * Math.max(1.0, distanceSquared / FULL_WIND_WITHIN_SQUARED));
        return Math.floorMod(gameTime + cell.hashCode(), everyTicks) == 0;
    }

    /**
     * Blows one line up a cell's column from its top, on the cell's tick of
     * the cadence, the first time the cell is seen that tick.
     *
     * @param level  the client level
     * @param cell   the Updraft cell
     * @param step   the updraft step sizing its column
     * @param camera the camera's position
     */
    private static void blowUp(ClientLevel level, BlockPos cell, UpdraftStep step, Vec3 camera) {
        long now = level.getGameTime();
        if (!blowsOnCadence(cell, now, camera.distanceToSqr(Vec3.atCenterOf(cell))) || !blowsNow(cell, now)) {
            return;
        }
        BlockState state = level.getBlockState(cell);
        int layers = VolumeCellBlock.layersOf(state);
        Column column = columnOf(step, layers);
        Vec3 top = Vec3.atBottomCenterOf(cell).add(0, (double) layers / VolumeCellBlock.MAX_LAYERS, 0);
        WindLines.CLIENT.rise(level.getRandom(), top, column.radius(), column.height(), now);
    }

    /**
     * Whether a column blows its line on this tick: the first time it is
     * seen on a tick, never again on the same tick.
     *
     * @param pos      the column's block
     * @param gameTime the game time
     * @return true the first time this tick
     */
    static boolean blowsNow(BlockPos pos, long gameTime) {
        if (SWEPT_AT.getAndSet(gameTime) != gameTime) {
            BLOWN_AT.values().removeIf(seen -> gameTime - seen > FORGET_AFTER_TICKS);
        }
        @Nullable Long last = BLOWN_AT.put(pos, gameTime);
        return last == null || last != gameTime;
    }

    /** Drops every column, as a disconnect does. */
    public static void clear() {
        BLOWN_AT.clear();
        CELLS.clear();
    }
}
