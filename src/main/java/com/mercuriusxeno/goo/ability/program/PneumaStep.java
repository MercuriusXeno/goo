package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.typhoon.Breath;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Runs one held tick of typhoon Pneuma on the host's target and finishes: the
 * target's air rises by the refill, the air past its meter banks in the
 * reserve up to the cap, and the airless immunity window opens. Run every held
 * tick of the channel, the window closes its length after the hold lets go.
 * Pneuma is {@code pneuma refill=30 reserve_cap=300 immunity=60}: a reserve
 * of one more full meter, ten bubbles behind the air bar.
 * pneuma-overfills-the-air-meter-with-a-brief-airless-immunity
 *
 * @param refill     the air one held tick refills, in ticks of breath
 * @param reserveCap the most air the reserve banks, in ticks of breath
 * @param immunity   the ticks the airless immunity stands after a held tick
 */
public record PneumaStep(Expr refill, Expr reserveCap, Expr immunity) implements Step {

    /** The ability whose pneuma step names the reserve and the immunity residual air goo fills. */
    public static final Identifier ABILITY = Identifier.fromNamespaceAndPath(Goo.MODID, "typhoon_pneuma");

    private static final String NAME = "pneuma";
    private static final String FIELD_REFILL = "refill";
    private static final String FIELD_RESERVE_CAP = "reserve_cap";
    private static final String FIELD_IMMUNITY = "immunity";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<PneumaStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_REFILL).forGetter(PneumaStep::refill),
            Expr.CODEC.fieldOf(FIELD_RESERVE_CAP).forGetter(PneumaStep::reserveCap),
            Expr.CODEC.fieldOf(FIELD_IMMUNITY).forGetter(PneumaStep::immunity)
    ).apply(inst, PneumaStep::new));

    /**
     * The registered type.
     */
    public static final StepType<PneumaStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * The pneuma step the loaded typhoon_pneuma ability carries, so a column
     * of residual air goo banks the reserve Pneuma names for any player,
     * whether or not they have held Pneuma.
     * residual-air-goo-fills-any-players-pneuma-reserve
     *
     * @param level the level whose server loads the abilities
     * @return the pneuma step, empty where typhoon_pneuma does not load or carries none
     */
    public static Optional<PneumaStep> loadedIn(Level level) {
        AbilityDefinition pneuma = AbilityRegistry.of(level).getAbility(ABILITY);
        return pneuma == null ? Optional.empty() : pneuma.behaviors().stream()
                .filter(PneumaStep.class::isInstance).map(PneumaStep.class::cast).findFirst();
    }

    /**
     * One tick of residual air goo breathed in, as though Pneuma were held:
     * the vanilla air rises by the column's refill up to its meter, the rest
     * banks in the reserve up to this step's cap, and the immunity window
     * restarts from now with this step's immunity.
     * residual-air-goo-fills-any-players-pneuma-reserve
     *
     * @param breath the player's breath now
     * @param air    the player's vanilla air now, in ticks
     * @param maxAir the vanilla meter's full air, in ticks
     * @param refill the air the column refills a tick
     * @param now    the game time
     * @return the vanilla air after the tick and the breath it leaves
     */
    public Breath.Refilled breathedIn(Breath breath, int air, int maxAir, int refill, long now) {
        return breath.refilled(air, maxAir, refill, reserveCap.evaluateInt(Variables.NONE),
                immunity.evaluateInt(Variables.NONE), now);
    }

    @Override
    public StepType<PneumaStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        LivingEntity target = context.hostAs(TargetHost.class).target();
        Breath.Refilled refilled = target.getData(GooAttachments.BREATH).refilled(target.getAirSupply(),
                target.getMaxAirSupply(), refill.evaluateInt(context), reserveCap.evaluateInt(context),
                immunity.evaluateInt(context), target.level().getGameTime());
        target.setAirSupply(refilled.air());
        target.setData(GooAttachments.BREATH, refilled.breath());
        return true;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(refill, reserveCap, immunity);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
