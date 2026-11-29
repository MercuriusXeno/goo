package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.blockmap.BlockMap;
import com.mercuriusxeno.goo.ability.blockmap.BlockMaps;
import com.mercuriusxeno.goo.network.HoldMarks;
import com.mercuriusxeno.goo.throwing.ConeShape;
import com.mercuriusxeno.goo.throwing.StreamCone;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Rock petrify's block step, run each held tick of the stream: every block
 * the fog reaches that faces open air builds exposure toward the next rung of
 * the block map the JSON names, and steps that rung once it has stood in the
 * fog the JSON's ticks, the next block mingling in as it builds; a block the
 * fog leaves decays back to its last rung
 * (decision petrify-stone-encasement-and-calcify-map). A position the hold
 * has stepped once it passes over, so gravel becomes cobblestone and goes no
 * further until the next activation
 * (decision block-powers-step-each-block-once-per-activation).
 *
 * @param map   the id of the block map the blocks step along
 * @param ticks the ticks of fog a block takes to step one rung
 */
public record CalcifyStep(Identifier map, int ticks) implements TakesNoEntity {

    private static final String NAME = "calcify";
    private static final String FIELD_MAP = "map";
    private static final String FIELD_TICKS = "ticks";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<CalcifyStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Identifier.CODEC.fieldOf(FIELD_MAP).forGetter(CalcifyStep::map),
            Codec.INT.fieldOf(FIELD_TICKS).forGetter(CalcifyStep::ticks)
    ).apply(inst, CalcifyStep::new));

    /**
     * The registered type.
     */
    public static final StepType<CalcifyStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<CalcifyStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        ChannelHost host = context.hostAs(ChannelHost.class);
        Optional<BlockMap> steps = BlockMaps.get(map);
        host.channelAim().ifPresent(aim -> steps.ifPresent(found -> calcifyCone(host, aim, found::next, 1f / ticks)));
        return true;
    }

    /**
     * Builds each fogged block's exposure toward its next rung, stepping the
     * rung once the share is full and the player pays the block's price, the
     * ability's cost, and passing over every position the hold already
     * stepped; a block the player cannot pay for stays as it stood.
     * petrify-pays-per-block-calcified-and-gauge-point
     *
     * @param host  the channel host
     * @param aim   the stream's aim, its reach along the look
     * @param steps the block map's next rung for a block, empty at its top
     * @param rate  the share one tick of fog builds
     */
    static void calcifyCone(ChannelHost host, ChannelAim aim, Function<Block, Optional<Block>> steps, float rate) {
        HoldMarks marks = host.holdMarks();
        PlacementPrice price = host.placementPrice();
        for (BlockPos pos : blocksInCone(host.eye(), aim.aimPoint(), aim.shape())) {
            Optional<Block> next = nextRung(host, steps, marks, pos);
            if (next.isPresent() && host.exposeBlock(pos, next.get().defaultBlockState(), rate) >= 1f) {
                if (price.pay(1)) {
                    host.transformBlock(pos, next.get().defaultBlockState());
                }
                marks.noteStepped(pos);
            }
        }
    }

    /**
     * The rung a fogged position builds toward this tick.
     *
     * @param host  the channel host
     * @param steps the block map's next rung for a block, empty at its top
     * @param marks the hold's marks
     * @param pos   the block
     * @return the next rung, or empty where the position is air, faces no air,
     *         tops the map or was stepped this hold
     */
    private static Optional<Block> nextRung(ChannelHost host, Function<Block, Optional<Block>> steps, HoldMarks marks,
                                            BlockPos pos) {
        if (host.airAt(pos) || marks.stepped(pos) || !facesAir(host, pos)) {
            return Optional.empty();
        }
        return steps.apply(host.blockAt(pos));
    }

    /**
     * Whether a block faces open air on any side, so the stream can reach it.
     *
     * @param host the channel host
     * @param pos  the block
     * @return true where a neighbor is air
     */
    static boolean facesAir(ChannelHost host, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (host.airAt(pos.relative(side))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The blocks whose centers stand inside a cone, nearest the apex first.
     *
     * decision cone-style-abilities-are-reviewed-for-consistency
     *
     * @param apex       the cone's apex
     * @param reachPoint the end of the cone's axis, its reach along the look
     * @param shape      the cone's widths across and up and down
     * @return the blocks inside the cone
     */
    static List<BlockPos> blocksInCone(Vec3 apex, Vec3 reachPoint, ConeShape shape) {
        Vec3 line = reachPoint.subtract(apex);
        double range = line.length();
        List<BlockPos> inside = new ArrayList<>();
        if (range == 0) {
            return inside;
        }
        Vec3 axis = line.scale(1 / range);
        BlockPos from = BlockPos.containing(apex.subtract(range, range, range));
        BlockPos to = BlockPos.containing(apex.add(range, range, range));
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (StreamCone.contains(apex, axis, range, shape, Vec3.atCenterOf(pos))) {
                inside.add(pos.immutable());
            }
        }
        inside.sort((a, b) -> Double.compare(Vec3.atCenterOf(a).distanceToSqr(apex),
                Vec3.atCenterOf(b).distanceToSqr(apex)));
        return inside;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL);
    }
}
