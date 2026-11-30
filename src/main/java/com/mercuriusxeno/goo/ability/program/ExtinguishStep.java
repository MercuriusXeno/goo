package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.frost.FrostFire;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * A stream's block pass that puts out every fire block inside its cone each
 * held tick, with the extinguish hiss and smoke, freezes the still water
 * inside it to ice and each still lava type to what the molten groups pair it
 * with, and clears the fire on
 * every burning living thing the cone reaches; Cold puts out the fire and
 * freezes the water and lava its wind reaches: {@code extinguish}.
 * frost-reach-extinguishes-fire-and-burning-mobs
 * nova-ring-and-cold-cone-freeze-water-and-lava
 *
 * @param fireCost the mB each fire block the step puts out pays, through the host's placement price; zero for a
 *                 fire the cost or the ticks held already pay for
 */
public record ExtinguishStep(Expr fireCost) implements Step {

    private static final String NAME = "extinguish";
    private static final String FIELD_FIRE_COST = "fire_cost";
    /** The fire cost of a step paying nothing of its own. */
    private static final Expr NO_FIRE_COST = Expr.literal(0);

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<ExtinguishStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            // cold-pays-per-foliage-fire-and-freezing-hit
            Expr.CODEC.validate(AbilityPrice::checkedUnitPrice).optionalFieldOf(FIELD_FIRE_COST, NO_FIRE_COST)
                    .forGetter(ExtinguishStep::fireCost)
    ).apply(inst, ExtinguishStep::new));

    /**
     * The registered type.
     */
    public static final StepType<ExtinguishStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * An extinguish step whose fires pay nothing of their own.
     */
    public ExtinguishStep() {
        this(NO_FIRE_COST);
    }

    @Override
    public StepType<ExtinguishStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        ChannelHost host = context.hostAs(ChannelHost.class);
        ServerLevel level = context.hostAs(FrostHost.class).level();
        PlacementPrice price = host.placementPrice();
        GooFraction perFire = price.priced(fireCost);
        host.channelAim().ifPresent(aim -> {
            List<BlockPos> cone = CalcifyStep.blocksInCone(host.eye(), aim.aimPoint(), aim.shape());
            for (BlockPos pos : cone) {
                BlockState state = level.getBlockState(pos);
                if (FrostFire.burns(state)) {
                    // cold-pays-per-foliage-fire-and-freezing-hit: a fire the player cannot pay for burns on
                    if (price.pay(perFire)) {
                        FrostFire.putOut(level, pos);
                    }
                } else {
                    // nova-ring-and-cold-cone-freeze-water-and-lava
                    FreezeBlocksStep.frozenForm(state, false).ifPresent(frozen -> level.setBlock(pos, frozen,
                            Block.UPDATE_ALL));
                }
            }
            host.forEachLivingIn(cone, Set.of(), reached -> reached.target().clearFire());
        });
        return true;
    }

    @Override
    public Stream<Expr> unitPrices() {
        return AbilityPrice.isNothing(fireCost) ? Stream.empty() : Stream.of(fireCost);
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL, HostCapability.FROST);
    }
}
