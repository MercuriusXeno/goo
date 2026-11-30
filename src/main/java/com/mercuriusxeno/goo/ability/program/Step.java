package com.mercuriusxeno.goo.ability.program;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * One step of a step program: an immutable definition read by its
 * {@link StepType}'s codec and shared by every marker running the ability.
 * Per-run state lives in the {@link ProgramBehavior} that ticks it, so a
 * step reads its progress from the {@link StepContext} rather than fields.
 */
public interface Step {

    /**
     * Returns the type whose codec wrote this step, which the dispatch
     * codec writes under {@code "type"}.
     *
     * @return the step type
     */
    StepType<? extends Step> type();

    /**
     * Runs one tick of the step. An instant step acts and answers true on
     * its first tick; a waiting step answers false until its condition
     * holds. The runtime starts the next step the same tick a step
     * finishes.
     *
     * @param context the host, counters and variable scope for this tick
     * @return true when the step is finished
     */
    boolean tick(StepContext context);

    /**
     * Streams every expression the step evaluates, for load-time checks
     * of the variables a host must bind.
     *
     * @return the expressions
     */
    Stream<Expr> expressions();

    /**
     * Names the capabilities the step needs of its host; a host lacking
     * one refuses the program at load.
     *
     * @return the required capabilities
     */
    Set<HostCapability> requires();

    /**
     * Streams the price fields the step charges for its own units through its
     * host's placement price, beside the ability's cost, each priced as the
     * cost is; the petal and the cost text fill each after the cost.
     * decay-pays-per-block-degraded-and-bite
     *
     * @return the step's unit prices, none for a step charging nothing of its own
     */
    default Stream<Expr> unitPrices() {
        return Stream.empty();
    }

    /**
     * Whether the ability running this step costs nothing for a caster
     * standing in a level; a step changing no price keeps this default.
     *
     * @param casterIn the level the caster stands in
     * @return true where the ability is free there
     */
    default boolean freeIn(ResourceKey<Level> casterIn) {
        return false;
    }

    /**
     * Streams the child steps a container step holds, so the load check
     * reaches every step of the tree; a leaf step streams nothing.
     *
     * @return the child steps
     */
    default Stream<Step> children() {
        return Stream.empty();
    }

    /**
     * Streams each child step with the host kind it runs on, which the
     * load check holds it to. A container running its children on its own
     * host keeps this default; one handing them a host bound to a selected
     * entity names that host's kind.
     *
     * @param host the kind of host this step runs on
     * @return each child with its host kind
     */
    default Stream<HostedStep> hostedChildren(HostKind host) {
        return children().map(child -> new HostedStep(child, host));
    }

    /**
     * Streams each expression with the host kind whose variables it reads,
     * which the load check holds it to. A step evaluating every expression
     * on its own host keeps this default; one evaluating an expression on
     * a selected entity names that host's kind.
     *
     * @param host the kind of host this step runs on
     * @return each expression with its host kind
     */
    default Stream<HostedExpr> hostedExpressions(HostKind host) {
        return expressions().map(expr -> new HostedExpr(expr, host));
    }

    /**
     * Answers whether the step can act on its host now; a self ability runs
     * and drains only when every step admits, so Transmit aimed at no
     * connected mycelium costs nothing (decision transmit-reaches-only-connected-mycelial-blocks-you-touch).
     *
     * @param context the host and variable scope the step would run in
     * @return true when the step can act
     */
    default boolean admits(StepContext context) {
        return true;
    }

    /**
     * The sound a self ability plays when this step refuses it; Fuse with
     * no pair to fuse fizzles (decision fuse-two-books-for-hex-goo).
     *
     * @return the refusal sound, or empty for a silent refusal
     */
    default Optional<SoundCue> refusal() {
        return Optional.empty();
    }

    /**
     * Whether the step acts on an entity, read alike by the server and by
     * the glove's aim, which outlines only what the selected ability takes.
     * A container takes what any of its children take; any other step takes
     * a living entity unless it names a narrower rule, or none where it acts
     * on no entity.
     * decision steps-declare-the-entities-they-take
     *
     * @param entity the candidate
     * @return true where the step acts on it
     */
    default boolean takesEntity(Entity entity) {
        List<Step> children = children().toList();
        return children.isEmpty() ? entity instanceof LivingEntity : takenByAny(children, entity);
    }

    /**
     * Whether any step of a program takes an entity: an ability's answer is
     * the union of its steps.
     * decision steps-declare-the-entities-they-take
     *
     * @param program the steps
     * @param entity  the candidate
     * @return true where a step acts on it
     */
    static boolean takenByAny(List<Step> program, Entity entity) {
        return program.stream().anyMatch(step -> step.takesEntity(entity));
    }

    /**
     * Whether the step refuses an entity for a caster, a question
     * {@link #takesEntity} cannot answer since it knows no caster: Charm
     * refuses a led mob and another player's charmed one, Lead a
     * charmed mob and another caster's led one. A container refuses
     * what any of its children refuse; any other step refuses nothing.
     * refused-rally-or-charm-spends-no-goo
     *
     * @param caster the caster the step would act for
     * @param entity the candidate
     * @return true where the step leaves the entity untouched for the caster
     */
    default boolean refusesFor(Entity caster, Entity entity) {
        return refusedByAny(children().toList(), caster, entity);
    }

    /**
     * Whether any step of a program refuses an entity for a caster, read
     * alike by the server's throw and the glove's aim, so a refused cast is
     * neither outlined, locked nor paid for.
     * refused-rally-or-charm-spends-no-goo
     *
     * @param program the steps
     * @param caster  the caster the program would act for
     * @param entity  the candidate
     * @return true where a step refuses the entity for the caster
     */
    static boolean refusedByAny(List<Step> program, Entity caster, Entity entity) {
        return program.stream().anyMatch(step -> step.refusesFor(caster, entity));
    }

    /**
     * Plays the visible failure of a step that takes an entity yet can act on it no further, as Regress fizzles
     * at a mob already shrinking into its egg, so a cast can stop there before anything is paid. A container
     * fizzles where any of its children does; any other step fizzles on nothing.
     * revert-charges-no-cast-that-lays-no-step
     * revert-counts-its-casts-already-in-flight
     *
     * @param entity        the entity the step would act on
     * @param castsInFlight the casts of the same ability already flying at the entity, each acting on it first
     * @return true where the step fizzled on it
     */
    default boolean fizzleOn(Entity entity, int castsInFlight) {
        return fizzledOnAny(children().toList(), entity, castsInFlight);
    }

    /**
     * Plays the failure of the first step of a program that fizzles on an entity.
     * revert-charges-no-cast-that-lays-no-step
     *
     * @param program       the steps
     * @param entity        the entity the program would act on
     * @param castsInFlight the casts of the same ability already flying at the entity
     * @return true where a step fizzled on it
     */
    static boolean fizzledOnAny(List<Step> program, Entity entity, int castsInFlight) {
        return program.stream().anyMatch(step -> step.fizzleOn(entity, castsInFlight));
    }

    /**
     * The steps of a program that act on the entity the glove aims at. A
     * channel delivered to its caster, as Grab, Pneuma and Nova are, runs
     * its steps on the caster, so only a step reaching past the caster to
     * the aimed entity counts; a program thrown or streamed acts where it
     * lands, so every step counts.
     * decision steps-declare-the-entities-they-take
     *
     * @param program         the ability's steps
     * @param runsOnTheCaster whether the ability is delivered to its caster
     * @return the steps whose answer the aim reads
     */
    static List<Step> reachingTheAim(List<Step> program, boolean runsOnTheCaster) {
        return runsOnTheCaster ? program.stream().filter(ReachesTheAim.class::isInstance).toList() : program;
    }

    /**
     * Whether a container filtering its selection takes an entity: one
     * every filter keeps and a child step takes. A container running no
     * child names only what it takes, as Shulk's does for the mob its
     * shulker bullet homes on, so it takes what its filters keep.
     * decision steps-declare-the-entities-they-take
     * decision charm-like-abilities-lock-the-highlighted-mob-on-right-click
     *
     * @param where  the container's filters
     * @param steps  the children run on what the filters keep
     * @param entity the candidate
     * @return true where the container acts on it
     */
    static boolean takenThrough(List<EntityFilter> where, List<Step> steps, Entity entity) {
        return EntityScan.passes(entity, Set.copyOf(where), null)
                && (steps.isEmpty() ? entity instanceof LivingEntity : takenByAny(steps, entity));
    }
}
