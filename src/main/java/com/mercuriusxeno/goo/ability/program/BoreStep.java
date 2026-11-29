package com.mercuriusxeno.goo.ability.program;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Rock bore's step, run each held tick of the stream: it drills whatever its
 * drill's cross section intersects, the ellipse its drill cone, set once in
 * the JSON ({@link BoreDrillShape}), cuts in the plane square to the look,
 * centered where the eye line meets the first breakable block within the
 * stream's reach, whatever the stream's cone, never wider than a block, never
 * every block the drill touches ({@link BorePick}). Each block picked
 * progresses toward broken each tick through the hold's gradual break at the
 * pace its JSON names, and the block behind each at half speed, its JSON
 * slowdown of 2, out of view; once the pick breaks the cross section lands on
 * the blocks behind, already cracking, so the tunnel goes one block deep at a
 * time and moves smoothly. A solid block outside the tag on the eye line stops
 * the bore there. Each tick the strike steps run on every living entity whose
 * body overlaps the cells the eye line crosses out to the cross section and
 * that every where filter keeps, so a mob in the tunnel takes Bore's damage
 * and one behind the stopping block takes none (decision bore-vortex-with-a-worldspace-shake).
 * decision bore-breaks-what-the-drill-cross-section-intersects
 * decision bore-drill-dimensions-drive-the-visuals-and-the-break
 * decision bore-breaks-the-block-at-the-point-and-its-surroundings
 * decision bore-block-behind-progresses-at-half-speed
 * decision bore-breaks-what-is-in-the-vortex
 * decision bore-drills-the-eye-line-with-steady-progress
 * decision bore-and-flatten-json-carry-two-pace-values
 * decision bore-pays-per-block-broken-and-hit
 *
 * @param breaks      the block tag naming the blocks bore may break
 * @param pace        how fast the picked blocks progress toward broken, and how many times slower the blocks behind
 * @param shape       the drill cone, set once: its width, length, angle and length past the crosshair's plane;
 *                    the drawn drill and the break both read it
 * @param where       the filters an entity in the tunnel must pass to be struck
 * @param strike      the steps run on each struck entity; empty strikes nothing
 */
public record BoreStep(TagKey<Block> breaks, BreakPace pace, BoreDrillShape shape, List<EntityFilter> where,
                       List<Step> strike) implements Step {

    private static final String NAME = "bore";
    private static final String FIELD_BREAKS = "breaks";
    private static final String FIELD_WHERE = "where";
    private static final String FIELD_STRIKE = "strike";
    /** The distance between samples along the look, fine enough to visit every block it crosses. */
    private static final double SAMPLE_STEP = 0.05;

    /**
     * Codec for the step's params. The strike list codec is read lazily
     * because {@link StepTypes} registers this type while building it.
     */
    public static final MapCodec<BoreStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            TagKey.codec(Registries.BLOCK).fieldOf(FIELD_BREAKS).forGetter(BoreStep::breaks),
            BreakPace.CODEC.forGetter(BoreStep::pace),
            // bore-drill-dimensions-drive-the-visuals-and-the-break
            BoreDrillShape.CODEC.forGetter(BoreStep::shape),
            EntityFilter.CODEC.listOf().optionalFieldOf(FIELD_WHERE, List.of()).forGetter(BoreStep::where),
            Codec.lazyInitialized(() -> StepTypes.LIST_CODEC).optionalFieldOf(FIELD_STRIKE, List.of())
                    .forGetter(BoreStep::strike)
    ).apply(inst, BoreStep::new));

    /**
     * The registered type.
     */
    public static final StepType<BoreStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * A bore that strikes nothing in its tunnel.
     *
     * @param breaks the block tag naming the blocks bore may break
     * @param pace   how fast the picked blocks progress toward broken
     */
    public BoreStep(TagKey<Block> breaks, BreakPace pace) {
        this(breaks, pace, List.of(), List.of());
    }

    /**
     * A bore with rock_bore.json's drill, striking what its where filters keep.
     *
     * @param breaks the block tag naming the blocks bore may break
     * @param pace   how fast the picked blocks progress toward broken
     * @param where  the filters an entity in the tunnel must pass to be struck
     * @param strike the steps run on each struck entity
     */
    public BoreStep(TagKey<Block> breaks, BreakPace pace, List<EntityFilter> where, List<Step> strike) {
        this(breaks, pace, BoreDrillShape.SHIPPED, where, strike);
    }

    @Override
    public StepType<BoreStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        ChannelHost host = context.hostAs(ChannelHost.class);
        Predicate<BlockPos> breakable = pos -> host.blockIn(pos, breaks);
        host.channelAim().ifPresent(aim -> {
            BorePick pick = BorePick.of(host.eye(), shape, host.gloveOnTheRight(), aim, host::airAt, breakable);
            PlacementPrice price = host.placementPrice();
            host.gradualBreak().progress(pace.ratesByGroup(List.of(pick.blocks())), host,
                    pos -> breakPaidFor(host, price, pos));
            strikeIn(host, pick.tunnel());
        });
        return true;
    }

    /**
     * Breaks a block Bore finished once the player pays its price, the
     * ability's cost; a block the player cannot pay for stands.
     * decision bore-pays-per-block-broken-and-hit
     *
     * @param host  the host breaking it
     * @param price what the block pays as it breaks
     * @param pos   the block
     */
    private static void breakPaidFor(BlockBreakHost host, PlacementPrice price, BlockPos pos) {
        if (price.pay(1)) {
            breakWithItsSound(host, pos);
        }
    }

    /**
     * Breaks a block Bore finished, with no break particles, since Bore's
     * particles spit from where its drill meets the block, and plays the
     * block's own break sound at its cell over Bore's rumble.
     * decision each-block-bore-breaks-plays-its-own-break-sound
     * decision bore-shows-a-big-drill-from-the-glove
     *
     * @param host the host breaking it
     * @param pos  the block
     */
    private static void breakWithItsSound(BlockBreakHost host, BlockPos pos) {
        BlockState broken = host.stateAt(pos);
        host.breakBlockQuietly(pos);
        host.playBreakSound(pos, broken);
    }

    /**
     * The blocks the bore is progressing while the aim holds: the pick its
     * tick hands the gradual break, so a client shakes exactly the blocks the
     * server is cracking.
     * decision only-the-blocks-about-to-break-shake-briefly-and-gently
     * decision bore-breaks-what-the-drill-cross-section-intersects
     *
     * @param eye        the eye the line runs from
     * @param shape      the drill cone whose cross section the pick reads
     * @param gloveRight whether the glove is in the right hand, the side the cross section's long axis lies
     * @param aim        the stream's aim: its reach along the look
     * @param air        whether a cell holds air
     * @param breakable  whether a cell holds a block in the tag
     * @return the blocks the cross section intersects, the aimed block first
     */
    public static List<BlockPos> progressing(Vec3 eye, BoreDrillShape shape, boolean gloveRight, ChannelAim aim,
                                             Predicate<BlockPos> air, Predicate<BlockPos> breakable) {
        return BorePick.of(eye, shape, gloveRight, aim, air, breakable).blocks();
    }

    /**
     * Where the bore's cross section lands on a breakable block it picks:
     * its center on the eye line at the depth the tube sets, and the first
     * block it picks.
     * decision bore-drill-point-floats-along-the-crosshair-to-the-aimed-block
     *
     * @param eye        the eye the tube runs from
     * @param reachEnd   the end of the reach along the look
     * @param shape      the drill cone
     * @param gloveRight whether the glove is in the right hand
     * @param air        whether a cell holds air
     * @param breakable  whether a cell holds a block in the tag
     * @return the landing, empty where the cross section picks no block
     */
    public static Optional<BorePoint> pointOf(Vec3 eye, Vec3 reachEnd, BoreDrillShape shape, boolean gloveRight,
                                              Predicate<BlockPos> air, Predicate<BlockPos> breakable) {
        return BorePick.pointOf(eye, reachEnd, shape, gloveRight, air, breakable);
    }

    /**
     * Where the bore's cross section stands: on the eye line at the depth the
     * tube of rays sets, a breakable block and a solid block outside the tag
     * alike, or at the end of the reach, so a drill drawn to it never runs
     * into a block it does not break.
     * decision bore-tube-rays-set-the-depth-of-the-cross-section
     *
     * @param eye        the eye the tube runs from
     * @param reachEnd   the end of the reach along the look
     * @param shape      the drill cone whose cross section sizes the tube
     * @param gloveRight whether the glove is in the right hand
     * @param air        whether a cell holds air
     * @param breakable  whether a cell holds a block in the tag
     * @return the cross section's center
     */
    public static Vec3 stopOf(Vec3 eye, Vec3 reachEnd, BoreDrillShape shape, boolean gloveRight,
                              Predicate<BlockPos> air, Predicate<BlockPos> breakable) {
        return BorePick.stopOf(eye, reachEnd, shape, gloveRight, air, breakable);
    }

    /**
     * Runs the strike steps on every living entity in the tunnel that the
     * where filters keep.
     *
     * @param host   the channel host
     * @param tunnel the tunnel's cells
     */
    private void strikeIn(ChannelHost host, List<BlockPos> tunnel) {
        if (!strike.isEmpty()) {
            host.forEachLivingIn(tunnel, Set.copyOf(where), struck -> new ProgramBehavior(strike).tick(struck));
        }
    }

    /**
     * The blocks a line crosses, nearest its start first, each once.
     *
     * @param from the line's start
     * @param to   the line's end
     * @return the blocks crossed
     */
    static List<BlockPos> blocksAlong(Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        int samples = (int) Math.ceil(line.length() / SAMPLE_STEP);
        List<BlockPos> cells = new ArrayList<>();
        for (int i = 0; i <= samples; i++) {
            BlockPos cell = BlockPos.containing(samples == 0 ? from : from.add(line.scale((double) i / samples)));
            if (cells.isEmpty() || !cells.getLast().equals(cell)) {
                cells.add(cell);
            }
        }
        return cells;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL);
    }

    @Override
    public Stream<Step> children() {
        return strike.stream();
    }

    @Override
    public boolean takesEntity(Entity entity) {
        return Step.takenThrough(where, strike, entity);
    }

    @Override
    public Stream<HostedStep> hostedChildren(HostKind host) {
        return strike.stream().map(child -> new HostedStep(child, HostKind.ENTITY));
    }
}
