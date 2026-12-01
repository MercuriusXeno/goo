package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.GooHitCredit;
import com.mercuriusxeno.goo.ability.petrify.BlockExposures;
import com.mercuriusxeno.goo.block.ability.NitroCellBlock;
import com.mercuriusxeno.goo.block.ability.NitroContact;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.network.HoldMarks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Flames' held pass, run each held tick of the stream: every {@code every}
 * held ticks it casts a spray of {@link FlameRays} from the eye down the look
 * and burns each living thing a ray's line crosses, keeping it alight for the
 * JSON's seconds and dealing the JSON's fire damage, which waits out its
 * invulnerability window. A fire-immune thing is left alone, and no fire
 * block is placed. Each held tick the flame also heats what the player looks
 * at: foliage under the crosshair burns away, and a block under the crosshair
 * that melts or has a furnace result is painted and melts or cooks in place
 * once it has built the JSON's ticks of heat. Each block cooked or melted
 * pays the ability's cost, and each burn that damages pays the step's hit cost.
 * flames-burns-by-a-spray-of-rays
 * decision flames-pays-per-block-cooked-and-burn-hit
 * decision flames-absorbs-broil-and-cooks-blocks
 * decision flames-melts-vanilla-meltable-ice-and-snow-over-the-hold
 *
 * @param damage      the fire damage each burn deals, evaluated when it runs
 * @param every       the held ticks between burns
 * @param burnSeconds the seconds each burn keeps the thing alight
 * @param cookTicks   the ticks of heat a block takes to cook
 * @param burns       the blocks the heat burns away
 * @param hitCost     the mB each burn that damages a living thing pays, through the host's placement price; zero
 *                    for a burn the ticks held already pay for
 */
public record FlamesStep(Expr damage, int every, int burnSeconds, int cookTicks, TagKey<Block> burns, Expr hitCost)
        implements Step {

    private static final String NAME = "flames";
    private static final String FIELD_DAMAGE = "damage";
    private static final String FIELD_EVERY = "every";
    private static final String FIELD_BURN_SECONDS = "burn_seconds";
    private static final String FIELD_COOK_TICKS = "cook_ticks";
    private static final String FIELD_BURNS = "burns";
    private static final String FIELD_HIT_COST = "hit_cost";
    /** The hit cost of a burn paying nothing of its own. */
    private static final Expr NO_HIT_COST = Expr.literal(0);
    private static final double HALF = 0.5;

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<FlamesStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_DAMAGE).forGetter(FlamesStep::damage),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf(FIELD_EVERY).forGetter(FlamesStep::every),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf(FIELD_BURN_SECONDS).forGetter(FlamesStep::burnSeconds),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf(FIELD_COOK_TICKS).forGetter(FlamesStep::cookTicks),
            TagKey.codec(Registries.BLOCK).fieldOf(FIELD_BURNS).forGetter(FlamesStep::burns),
            // flames-pays-per-block-cooked-and-burn-hit
            Expr.CODEC.validate(AbilityPrice::checkedUnitPrice).optionalFieldOf(FIELD_HIT_COST, NO_HIT_COST)
                    .forGetter(FlamesStep::hitCost)
    ).apply(inst, FlamesStep::new));

    /**
     * The registered type.
     */
    public static final StepType<FlamesStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * A flames step whose burns pay nothing of their own.
     *
     * @param damage      the fire damage each burn deals, evaluated when it runs
     * @param every       the held ticks between burns
     * @param burnSeconds the seconds each burn keeps the thing alight
     * @param cookTicks   the ticks of heat a block takes to cook
     * @param burns       the blocks the heat burns away
     */
    public FlamesStep(Expr damage, int every, int burnSeconds, int cookTicks, TagKey<Block> burns) {
        this(damage, every, burnSeconds, cookTicks, burns, NO_HIT_COST);
    }

    @Override
    public StepType<FlamesStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        ChannelHost host = context.hostAs(ChannelHost.class);
        host.channelAim().ifPresent(aim -> {
            cookLookedAt(host, aim);
            if (pulsesOn(aim.held(), every)) {
                burnCrossed(host, aim, damage.evaluateFloat(context));
            }
        });
        return true;
    }

    /**
     * Heats the block under the crosshair, burning foliage away and painting
     * a block that melts or has a furnace result, then builds every block the
     * hold painted toward its melt or result, each finishing through
     * BlockCooking's one heated finish. Whether water evaporates is read at
     * the eye, the painted blocks standing within the stream's reach of it.
     * decision flames-absorbs-broil-and-cooks-blocks
     * decision flames-melts-vanilla-meltable-ice-and-snow-over-the-hold
     * molten-cooks-the-block-below-it-as-flames-cooks-blocks
     * flames-melts-obsidian-magma-and-iron-core-as-molten-does
     *
     * @param host the channel host
     * @param aim  the stream's aim
     */
    private void cookLookedAt(ChannelHost host, ChannelAim aim) {
        Function<Item, Optional<ItemStack>> results = BlockCooking.resultsIn(host.level());
        BlockPos eye = BlockPos.containing(host.eye());
        boolean waterEvaporates = BlockCooking.waterEvaporatesAt(host.level(), eye);
        BlockCooking.Meltables meltables = BlockCooking.Meltables.vanilla();
        Function<Block, Optional<Block>> moltenMelts = MoltenStep.meltsIn(host.level());
        Function<Block, Optional<Block>> melts = raw -> moltenMelts.apply(raw)
                .or(() -> BlockCooking.meltedBlock(raw, meltables, waterEvaporates));
        Function<Block, Optional<Block>> cooks = BlockCooking.heatedIntoAt(host.level(), moltenMelts, results, eye);
        HoldMarks marks = host.holdMarks();
        PaintedHold.lookedAtBlock(host, aim).ifPresent(looked -> {
            // nitro-explodes-when-touched-heated-shocked-pulsed-or-struck: the stream heats Nitro it plays on
            if (host.level().getBlockState(looked).getBlock() instanceof NitroCellBlock nitro) {
                nitro.actOn(host.level(), looked, NitroContact.HEAT);
            } else if (host.blockIn(looked, burns)) {
                host.level().destroyBlock(looked, false, host.breaker());
            } else {
                PaintedHold.paintSeen(host, List.of(looked), cooks, marks);
            }
        });
        PlacementPrice price = host.placementPrice();
        PaintedHold.buildPainted(host, cooks, marks, 1f / cookTicks, exposureMark(melts), (pos, raw, into) -> {
            // flames-pays-per-block-cooked-and-burn-hit: a block the player cannot pay for stays as it stood
            if (price.pay(1)) {
                BlockCooking.finishHeated(host, pos, raw, into, melts, results, Blocks.AIR.defaultBlockState());
            }
        });
    }

    /**
     * The mark each heating block's exposure carries to the clients: a
     * melting block carries the melt mark, so it shows nothing while it heats
     * and is eaten away once it melts, as Blaze's Molten eats obsidian; any other is
     * untinted, cooking as it always has.
     * decision flames-melts-vanilla-meltable-ice-and-snow-over-the-hold
     *
     * @param melts the block a block melts into, empty where it does not melt
     * @return the mark of each block, empty for untinted
     */
    static Function<Block, OptionalInt> exposureMark(Function<Block, Optional<Block>> melts) {
        return raw -> melts.apply(raw).isPresent() ? OptionalInt.of(BlockExposures.MELTS_AWAY) : OptionalInt.empty();
    }

    /**
     * Burns each living thing this pulse's spray of rays crosses, each burn
     * that damages paying the step's hit cost; a burn the player cannot pay
     * for does not happen.
     * flames-pays-per-block-cooked-and-burn-hit
     *
     * @param host   the channel host
     * @param aim    the stream's aim
     * @param amount the fire damage
     */
    private void burnCrossed(ChannelHost host, ChannelAim aim, float amount) {
        PlacementPrice price = host.placementPrice();
        GooFraction perBurn = price.priced(hitCost);
        List<TargetHost> inReach = new ArrayList<>();
        host.forEachLivingIn(cellsAround(host.eye(), aim), Set.of(), inReach::add);
        for (TargetHost crossed : FlameRays.crossed(sprayOf(host, aim), inReach,
                reached -> reached.target().getBoundingBox())) {
            if (price.affords(perBurn) && burn(host.level(), crossed.target(), amount, burnSeconds,
                    crossed.thrower())) {
                price.pay(perBurn);
            }
        }
    }

    /**
     * Whether a held beat pulses: the hold's first beat and every
     * {@code every} beats after it, as a stream's sound beats.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step: a sprayer's flow splits each tick into beats
     *
     * @param held  the hold's beat count, 1 on its first beat
     * @param every the held beats between pulses
     * @return true on a pulse
     */
    static boolean pulsesOn(int held, int every) {
        return HoldCadence.triggersOnBeat(held, every);
    }

    /**
     * Whether fire burns an entity: a living thing that is not fire-immune.
     *
     * @param entity the candidate
     * @return true where fire burns it
     */
    static boolean catchesFire(Entity entity) {
        return entity instanceof LivingEntity && !entity.fireImmune();
    }

    /**
     * This pulse's spray: rays from the eye down the look, inside the
     * stream's cone, each reaching as far as the aim does.
     *
     * @param host the channel host
     * @param aim  the stream's aim, its reach along the look
     * @return the rays
     */
    private static List<FlameRays.Ray> sprayOf(ChannelHost host, ChannelAim aim) {
        Vec3 eye = host.eye();
        Vec3 look = aim.aimPoint().subtract(eye);
        double range = look.length();
        Vec3 axis = range > 0 ? look.scale(1 / range) : new Vec3(0, 0, 1);
        return FlameRays.spray(eye, axis, aim.shape(), range, host.level().getRandom(),
                FlameRays.clipIn(host.level()));
    }

    /**
     * The cells around everything the spray can reach: the reach along the
     * look, widened by the cone's widest and a block, so every living thing
     * a ray may cross stands in one of them.
     *
     * @param eye the eye
     * @param aim the stream's aim
     * @return the cells
     */
    private static List<BlockPos> cellsAround(Vec3 eye, ChannelAim aim) {
        double range = aim.aimPoint().distanceTo(eye);
        // the corner of a band reaches farthest off the axis, so both half widths together bound any shape
        double widest = range * Math.hypot(Math.tan(Math.toRadians(aim.shape().sideDegrees() * HALF)),
                Math.tan(Math.toRadians(aim.shape().liftDegrees() * HALF))) + 1;
        AABB reach = new AABB(eye, aim.aimPoint()).inflate(widest);
        List<BlockPos> cells = new ArrayList<>();
        for (BlockPos cell : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ),
                BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
            cells.add(cell.immutable());
        }
        return cells;
    }

    /**
     * Sets one living thing alight and burns it, alight before the hit lands
     * so a killing burn drops cooked loot. The hit waits out the thing's
     * invulnerability window, so a burn lands at most once per half second.
     * A fire-immune thing is left alone. The burn names the player behind
     * the flame, keeping in_fire.
     * flames-and-heater-respect-i-frames
     * direct-goo-hit-credits-its-caster
     * goo-hit-keeps-its-kind-and-names-the-player-behind-it
     *
     * @param level       the server level
     * @param target      the living thing in the cone
     * @param amount      the fire damage
     * @param burnSeconds the seconds it stays alight
     * @param cause       the entity behind the flame, or null for none
     * @return true where the burn damaged the thing
     */
    static boolean burn(ServerLevel level, LivingEntity target, float amount, int burnSeconds,
                        @Nullable Entity cause) {
        if (!catchesFire(target)) {
            return false;
        }
        target.igniteForSeconds(burnSeconds);
        return target.hurtServer(level, GooHitCredit.credit(target.damageSources().inFire(), target, cause), amount);
    }

    /**
     * Flames takes a living thing that is not fire-immune, the one it burns.
     * decision steps-declare-the-entities-they-take
     *
     * @param entity the candidate
     * @return true where the step acts on it
     */
    @Override
    public boolean takesEntity(Entity entity) {
        return catchesFire(entity);
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(damage);
    }

    @Override
    public Stream<Expr> unitPrices() {
        return AbilityPrice.isNothing(hitCost) ? Stream.empty() : Stream.of(hitCost);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL);
    }
}
