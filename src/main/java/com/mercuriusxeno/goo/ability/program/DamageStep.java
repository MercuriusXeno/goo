package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.GooHitCredit;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Hurts the host's target and finishes. On the struck entity host the
 * target is the entity the goo hit, so the metal Dart is one
 * {@code damage amount=8 source=magic} step. Spikes' impale is
 * {@code damage amount=6 source=stalagmite knockback=false}, pinning the
 * mob where the metal goo's spikes caught it; the Shatter cloud's shred is
 * {@code damage amount=1 source=cactus invulnerable_ticks=1}, leaving the
 * target open to the next shred a tick later, beside a crit particles
 * step that shows each shred land. The step clears the
 * target's damage immunity before it hurts, so a goo hit lands through a
 * hit just taken.
 *
 * @param amount            the damage, evaluated when the step runs
 * @param source            the damage source
 * @param knockback         whether the hit may push the target
 * @param invulnerableTicks the immunity ticks the hit leaves, when set; none otherwise
 * @param iFrames           whether the hit respects the target's i-frames, landing only as vanilla lets a hit land
 *                          and leaving vanilla's immunity behind, rather than clearing it on both sides
 * @param healsUndead       whether an undead target is healed by the amount instead, as Decay's bite heals
 *                          it; a hit respecting i-frames heals no faster than it would land, and a
 *                          living caster the hit reaches takes nothing
 * @param hitCost           the mB each hit that lands pays, a heal in its place included, through the host's
 *                          placement price; zero for a hit the cost or the ticks held already pay for
 * @param onHit             the steps run on the target each time the hit lands, paid for by the hit's price, as
 *                          Cold's freeze lands with its hit
 */
public record DamageStep(Expr amount, DamageKind source, boolean knockback,
                         Optional<Expr> invulnerableTicks, boolean iFrames, boolean healsUndead, Expr hitCost,
                         List<Step> onHit)
        implements Step {

    /**
     * Spikes' impale, goo's own copy of vanilla's stalagmite carrying its
     * death message. Vanilla's is_fall tag holds minecraft:stalagmite, so
     * every mob in the fall_damage_immune tag, a chicken, a cat, a bee, a
     * blaze, would take the impale and no damage; goo:stalagmite stands in no
     * fall tag.
     * urchin-rests-bristled-and-spears
     */
    public static final ResourceKey<DamageType> STALAGMITE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Goo.MODID, "stalagmite"));

    private static final String NAME = "damage";
    private static final String FIELD_AMOUNT = "amount";
    private static final String FIELD_SOURCE = "source";
    private static final String FIELD_KNOCKBACK = "knockback";
    private static final String FIELD_INVULNERABLE_TICKS = "invulnerable_ticks";
    private static final String FIELD_I_FRAMES = "i_frames";
    private static final String FIELD_HEALS_UNDEAD = "heals_undead";
    private static final String FIELD_HIT_COST = "hit_cost";
    private static final String FIELD_ON_HIT = "on_hit";
    /** The hit cost of a hit paying nothing of its own. */
    private static final Expr NO_HIT_COST = Expr.literal(0);

    /**
     * Codec for the step's params. The child list codec is read lazily
     * because {@link StepTypes} registers this type while building it.
     */
    public static final MapCodec<DamageStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_AMOUNT).forGetter(DamageStep::amount),
            DamageKind.CODEC.optionalFieldOf(FIELD_SOURCE, DamageKind.MAGIC).forGetter(DamageStep::source),
            Codec.BOOL.optionalFieldOf(FIELD_KNOCKBACK, true).forGetter(DamageStep::knockback),
            Expr.CODEC.optionalFieldOf(FIELD_INVULNERABLE_TICKS).forGetter(DamageStep::invulnerableTicks),
            Codec.BOOL.optionalFieldOf(FIELD_I_FRAMES, false).forGetter(DamageStep::iFrames),
            Codec.BOOL.optionalFieldOf(FIELD_HEALS_UNDEAD, false).forGetter(DamageStep::healsUndead),
            // decay-pays-per-block-degraded-and-bite
            Expr.CODEC.validate(AbilityPrice::checkedUnitPrice).optionalFieldOf(FIELD_HIT_COST, NO_HIT_COST)
                    .forGetter(DamageStep::hitCost),
            // cold-pays-per-foliage-fire-and-freezing-hit
            Codec.lazyInitialized(() -> StepTypes.LIST_CODEC).optionalFieldOf(FIELD_ON_HIT, List.of())
                    .forGetter(DamageStep::onHit)
    ).apply(inst, DamageStep::new));

    /**
     * The registered type.
     */
    public static final StepType<DamageStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * Creates a damage step whose hit may push the target and leaves the
     * source's own immunity, the defaults the JSON reads when both fields
     * are absent.
     *
     * @param amount the damage, evaluated when the step runs
     * @param source the damage source
     */
    public DamageStep(Expr amount, DamageKind source) {
        this(amount, source, true, Optional.empty());
    }

    /**
     * Creates a damage step that clears the target's immunity on both sides of its hit.
     *
     * @param amount            the damage, evaluated when the step runs
     * @param source            the damage source
     * @param knockback         whether the hit may push the target
     * @param invulnerableTicks the immunity ticks the hit leaves, when set; none otherwise
     */
    public DamageStep(Expr amount, DamageKind source, boolean knockback, Optional<Expr> invulnerableTicks) {
        this(amount, source, knockback, invulnerableTicks, false, false);
    }

    /**
     * Creates a damage step whose hits pay nothing of their own.
     *
     * @param amount            the damage, evaluated when the step runs
     * @param source            the damage source
     * @param knockback         whether the hit may push the target
     * @param invulnerableTicks the immunity ticks the hit leaves, when set; none otherwise
     * @param iFrames           whether the hit respects the target's i-frames
     * @param healsUndead       whether an undead target is healed by the amount instead
     */
    public DamageStep(Expr amount, DamageKind source, boolean knockback, Optional<Expr> invulnerableTicks,
                      boolean iFrames, boolean healsUndead) {
        this(amount, source, knockback, invulnerableTicks, iFrames, healsUndead, NO_HIT_COST);
    }

    /**
     * Creates a damage step running nothing beside its hit.
     *
     * @param amount            the damage, evaluated when the step runs
     * @param source            the damage source
     * @param knockback         whether the hit may push the target
     * @param invulnerableTicks the immunity ticks the hit leaves, when set; none otherwise
     * @param iFrames           whether the hit respects the target's i-frames
     * @param healsUndead       whether an undead target is healed by the amount instead
     * @param hitCost           the mB each hit that lands pays
     */
    public DamageStep(Expr amount, DamageKind source, boolean knockback, Optional<Expr> invulnerableTicks,
                      boolean iFrames, boolean healsUndead, Expr hitCost) {
        this(amount, source, knockback, invulnerableTicks, iFrames, healsUndead, hitCost, List.of());
    }

    @Override
    public StepType<DamageStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        TargetHost host = context.hostAs(TargetHost.class);
        PlacementPrice price = host.placementPrice();
        GooFraction perHit = price.priced(hitCost);
        // decay-pays-per-block-degraded-and-bite: a hit the player cannot pay for does not land
        if (!price.affords(perHit)) {
            return true;
        }
        if (landed(host, context)) {
            price.pay(perHit);
            // cold-pays-per-foliage-fire-and-freezing-hit: what lands with the hit lands only where the hit did
            new ProgramBehavior(onHit).tick(context.host());
        }
        return true;
    }

    /**
     * Lands the hit on the host's target, or a heal in its place on an undead target.
     *
     * @param host    the target's host
     * @param context the tick's scope
     * @return true where the hit or the heal landed
     */
    private boolean landed(TargetHost host, StepContext context) {
        LivingEntity target = host.target();
        if (healsUndead && (UndeadInversion.inverts(target) || UndeadInversion.sparesCaster(target, host.thrower()))) {
            return healedInPlace(target, context);
        }
        return hurt(host, context);
    }

    /**
     * Heals an undead target in place of the hit, or leaves a living caster
     * the hit reached as it stands.
     * decision decay-and-hive-heal-an-undead-target
     * decision undead-player-counts-as-undead-for-heal-and-decay
     *
     * @param target  the undead target, or the living caster the hit reached
     * @param context the tick's scope
     * @return true where a heal landed
     */
    private boolean healedInPlace(LivingEntity target, StepContext context) {
        return UndeadInversion.inverts(target)
                && UndeadInversion.healUndead(target, amount.evaluateFloat(context), iFrames);
    }

    /**
     * Hurts the host's target by the amount, naming the entity behind the hit.
     *
     * @param host    the target's host
     * @param context the tick's scope
     * @return true where the hurt landed
     */
    private boolean hurt(TargetHost host, StepContext context) {
        LivingEntity target = host.target();
        // A goo hit clears damage immunity on both sides, so it lands in full through a hit the target just
        // took, a melee hit or another goo hit; a held bite respecting i-frames leaves it be.
        // decision attack-key-touches-plus-punches
        // decision decay-gnats-degrade-each-block-once
        if (!iFrames) {
            target.damageCooldownTime = 0;
        }
        Vec3 before = target.getDeltaMovement();
        boolean hurt = target.hurtServer((ServerLevel) target.level(), damageSource(target, causeOf(host)),
                amount.evaluateFloat(context));
        if (!knockback) {
            // An attacker's hit knocks back on the server, so no knockback restores the motion the hit found.
            target.setDeltaMovement(before);
            target.syncVelocity = false;
        }
        if (!iFrames) {
            target.damageCooldownTime = invulnerableTicks.map(ticks -> ticks.evaluateInt(context)).orElse(0);
        }
        return hurt;
    }

    /**
     * The entity the step's hit names: the player a hit of its kind credits,
     * a standing field's placer among them, or, for an attack, the thrower
     * alone, since an attack naming a placer would turn a generic hit into
     * that player's attack.
     * standing-goo-thing-credits-whoever-placed-it
     * goo-hit-keeps-its-kind-and-names-the-player-behind-it
     *
     * @param host the host bound to the target
     * @return the entity behind the hit, or null for none
     */
    private @Nullable Entity causeOf(TargetHost host) {
        return source == DamageKind.ATTACK ? host.thrower() : host.creditedTo();
    }

    /**
     * Maps the step's damage kind to the target's damage source: the
     * thrower's attack, or the kind's own type naming the player who threw.
     * direct-goo-hit-credits-its-caster
     * goo-hit-keeps-its-kind-and-names-the-player-behind-it
     *
     * @param target  the entity being hurt
     * @param thrower the entity that threw the goo, or null
     * @return the damage source
     */
    private DamageSource damageSource(LivingEntity target, @Nullable Entity thrower) {
        DamageSources sources = target.damageSources();
        if (source == DamageKind.ATTACK) {
            return attackBy(sources, thrower);
        }
        Optional<ResourceKey<DamageType>> owned = gooTypeOf(source);
        DamageSource uncredited = owned.isPresent()
                ? new DamageSource(target.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                        .getOrThrow(owned.get()))
                : sourceOfItsOwn(sources);
        return GooHitCredit.credit(uncredited, target, thrower);
    }

    /**
     * The damage type goo owns for a kind, read from the level's registry
     * when the step hurts; a kind vanilla's damage sources answer owns none.
     *
     * @param kind the step's damage kind
     * @return goo's damage type key, or empty for a vanilla kind
     */
    static Optional<ResourceKey<DamageType>> gooTypeOf(DamageKind kind) {
        return switch (kind) {
            case STALAGMITE -> Optional.of(STALAGMITE);
            case MAGIC, FREEZE, CACTUS, FORCE, ATTACK -> Optional.empty();
        };
    }

    /**
     * The source of a vanilla kind, naming no one.
     *
     * @param sources the level's damage sources
     * @return the damage source
     */
    private DamageSource sourceOfItsOwn(DamageSources sources) {
        return switch (source) {
            case MAGIC -> sources.magic();
            case FREEZE -> sources.freeze();
            case CACTUS -> sources.cactus();
            case FORCE, ATTACK, STALAGMITE -> sources.generic();
        };
    }

    /**
     * The thrower's attack: a player's where a player threw, a mob's where a
     * mob did, generic where none stands.
     *
     * @param sources the level's damage sources
     * @param thrower the entity that threw the goo, or null
     * @return the damage source
     */
    private static DamageSource attackBy(DamageSources sources, @Nullable Entity thrower) {
        if (thrower instanceof Player player) {
            return sources.playerAttack(player);
        }
        return thrower instanceof LivingEntity mob ? sources.mobAttack(mob) : sources.generic();
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.concat(Stream.of(amount), invulnerableTicks.stream());
    }

    @Override
    public Stream<Expr> unitPrices() {
        return AbilityPrice.isNothing(hitCost) ? Stream.empty() : Stream.of(hitCost);
    }

    @Override
    public Stream<Step> children() {
        return onHit.stream();
    }

    @Override
    public Set<HostCapability> requires() {
        Set<HostCapability> needs = new HashSet<>(Set.of(HostCapability.TARGET));
        children().forEach(child -> needs.addAll(child.requires()));
        return needs;
    }
}
