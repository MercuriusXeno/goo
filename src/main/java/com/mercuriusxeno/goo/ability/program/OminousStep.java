package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.dire.Ominous;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Mob;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Turns the host's target ominous for good and finishes: a mob grows stronger and harder by the step's shares,
 * wears the trial chamber's equipment where vanilla equips its kind, and rolls its loot table again on death; a mob
 * already ominous is left as it stands. Run under an {@code entities} step, it turns every mob in the radius.
 * decision ominous-turns-nearby-mobs-ominous-for-better-loot
 * decision dire-costs-and-values-are-spitballed-then-adjusted
 *
 * @param health    the share of base max health added
 * @param attack    the share of base attack damage added
 * @param armor     the armor points added
 * @param lootRolls the extra times the loot table rolls on death
 */
public record OminousStep(Expr health, Expr attack, Expr armor, Expr lootRolls) implements Step {

    private static final String NAME = "ominous";

    /**
     * Codec for the step's shares, armor and loot rolls.
     */
    public static final MapCodec<OminousStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf("health").forGetter(OminousStep::health),
            Expr.CODEC.fieldOf("attack").forGetter(OminousStep::attack),
            Expr.CODEC.fieldOf("armor").forGetter(OminousStep::armor),
            Expr.CODEC.fieldOf("loot_rolls").forGetter(OminousStep::lootRolls)
    ).apply(inst, OminousStep::new));

    /**
     * The registered type.
     */
    public static final StepType<OminousStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<OminousStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        if (context.hostAs(TargetHost.class).target() instanceof Mob mob) {
            Ominous.turn(mob, new Ominous.Strength(health.evaluate(context), attack.evaluate(context),
                    armor.evaluate(context), (int) lootRolls.evaluate(context)));
        }
        return true;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(health, attack, armor, lootRolls);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
