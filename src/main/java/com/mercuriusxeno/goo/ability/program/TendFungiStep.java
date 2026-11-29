package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.reap.Reaping;
import com.mercuriusxeno.goo.block.ability.FungalBudBlock;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Mycosis's block step, run each held tick of the stream: Growth's tick for
 * fungi. Every nether wart in the cone takes a random tick so it grows, and
 * every fungal bud ages at wart's pace, one held tick in ten, ripening
 * through its ages into its mushroom on its own rule; each wart standing at its full age is reaped, dropping its
 * loot settled against the wart it is replanted from and standing again at
 * age 0.
 * mycosis-grows-and-reaps-nether-wart
 *
 * @param tendCost the mB each fungus the step tends pays, through the host's placement price; zero for tending the
 *                 ticks held already pay for
 */
public record TendFungiStep(Expr tendCost) implements TakesNoEntity {

    private static final String NAME = "tend_fungi";
    private static final String FIELD_TEND_COST = "tend_cost";
    /** The tend cost of tending that pays nothing of its own. */
    private static final Expr NO_TEND_COST = Expr.literal(0);
    /**
     * A held bud ages on one tick in this many, nether wart's own pace, so a
     * bud the spray places ripens over a couple of seconds rather than at once.
     * mycosis-grows-and-reaps-nether-wart
     */
    static final int BUD_ODDS = 10;

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<TendFungiStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            // mycosis-pays-per-mob-infected-and-fungus-tended
            Expr.CODEC.validate(AbilityPrice::checkedUnitPrice).optionalFieldOf(FIELD_TEND_COST, NO_TEND_COST)
                    .forGetter(TendFungiStep::tendCost)
    ).apply(inst, TendFungiStep::new));

    /**
     * The registered type.
     */
    public static final StepType<TendFungiStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * A tend step whose tending pays nothing of its own.
     */
    public TendFungiStep() {
        this(NO_TEND_COST);
    }

    @Override
    public Stream<Expr> unitPrices() {
        return AbilityPrice.isNothing(tendCost) ? Stream.empty() : Stream.of(tendCost);
    }

    @Override
    public StepType<TendFungiStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        ChannelHost host = context.hostAs(ChannelHost.class);
        PlacementPrice price = host.placementPrice();
        GooFraction perTend = price.priced(tendCost);
        host.channelAim().ifPresent(aim -> {
            ServerLevel level = host.level();
            for (BlockPos pos : CalcifyStep.blocksInCone(host.eye(), aim.aimPoint(), aim.shape())) {
                // mycosis-pays-per-mob-infected-and-fungus-tended: a fungus the player cannot pay for is left as
                // it is, and a tick that changes it nothing pays nothing
                if (price.affords(perTend) && tendFungus(level, pos)) {
                    price.pay(perTend);
                }
            }
        });
        return true;
    }

    /**
     * Grows or reaps the fungus in a cell; a cell holding none is left as it is.
     *
     * @param level the server level
     * @param pos   the cell
     * @return true where the fungus was tended: a ripe wart reaped, or a wart or bud whose random tick changed it
     */
    private static boolean tendFungus(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        RandomSource random = TendingRandom.of(level);
        if (state.getBlock() instanceof NetherWartBlock) {
            if (ripeWart(state.getValue(NetherWartBlock.AGE))) {
                Reaping.replant(level, pos, state, state.setValue(NetherWartBlock.AGE, 0));
                return true;
            }
            state.randomTick(level, pos, random);
        } else if (state.getBlock() instanceof FungalBudBlock && budAges(random.nextInt(BUD_ODDS))) {
            state.randomTick(level, pos, random);
        }
        return level.getBlockState(pos) != state;
    }

    /**
     * Whether a bud ages this held tick, on the roll of one in {@link #BUD_ODDS}.
     *
     * @param roll a roll from zero below the odds
     * @return true on the one roll in the odds that ages the bud
     */
    static boolean budAges(int roll) {
        return roll == 0;
    }

    /**
     * Whether a nether wart stands at its full age, ripe for the reaping.
     *
     * @param age the wart's age
     * @return true for a ripe wart
     */
    static boolean ripeWart(int age) {
        return age >= NetherWartBlock.MAX_AGE;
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
