package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.AbilityTags;
import com.mercuriusxeno.goo.ability.Delivery;
import com.mercuriusxeno.goo.ability.HealReport;
import com.mercuriusxeno.goo.ability.HeldRoute;
import com.mercuriusxeno.goo.ability.StreamSound;
import com.mercuriusxeno.goo.ability.end.EndAvailability;
import com.mercuriusxeno.goo.ability.end.EndWayBack;
import com.mercuriusxeno.goo.ability.kinetic.GrabEvents;
import com.mercuriusxeno.goo.ability.program.ChannelAim;
import com.mercuriusxeno.goo.ability.program.ChannelHost;
import com.mercuriusxeno.goo.ability.program.DripLanding;
import com.mercuriusxeno.goo.ability.program.EntityHost;
import com.mercuriusxeno.goo.ability.program.FloorReach;
import com.mercuriusxeno.goo.ability.program.GrabStep;
import com.mercuriusxeno.goo.ability.program.HoldBeat;
import com.mercuriusxeno.goo.ability.program.HoldCadence;
import com.mercuriusxeno.goo.ability.program.HostKind;
import com.mercuriusxeno.goo.ability.program.LeafStep;
import com.mercuriusxeno.goo.ability.program.LeafSteps;
import com.mercuriusxeno.goo.ability.program.LevelStep;
import com.mercuriusxeno.goo.ability.program.MiasmaVortexStep;
import com.mercuriusxeno.goo.ability.program.PlacementPrice;
import com.mercuriusxeno.goo.ability.program.PlayerHost;
import com.mercuriusxeno.goo.ability.program.ProgramBehavior;
import com.mercuriusxeno.goo.ability.program.ProgramLoadException;
import com.mercuriusxeno.goo.ability.program.SoundCue;
import com.mercuriusxeno.goo.ability.program.SoundKind;
import com.mercuriusxeno.goo.ability.program.SoundPlays;
import com.mercuriusxeno.goo.ability.program.Step;
import com.mercuriusxeno.goo.ability.program.StepHost;
import com.mercuriusxeno.goo.ability.program.TartarusStep;
import com.mercuriusxeno.goo.ability.spray.SprayPrograms;
import com.mercuriusxeno.goo.ability.tartarus.TartarusCast;
import com.mercuriusxeno.goo.ability.tartarus.TartarusHolds;
import com.mercuriusxeno.goo.block.ability.FluidFooting;
import com.mercuriusxeno.goo.block.ability.SlickLayPace;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.item.CanisterItem;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.ReagentScanner;
import com.mercuriusxeno.goo.item.SprayerItem;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.registry.GooServerState;
import com.mercuriusxeno.goo.throwing.CoatRay;
import com.mercuriusxeno.goo.throwing.ConeShape;
import com.mercuriusxeno.goo.throwing.ConvergingCone;
import com.mercuriusxeno.goo.throwing.DripArc;
import com.mercuriusxeno.goo.throwing.LookAim;
import com.mercuriusxeno.goo.throwing.StreamCone;
import com.mercuriusxeno.goo.throwing.ThrowArc;
import com.mercuriusxeno.goo.throwing.VortexCone;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Server side of a stream delivery: each tick the glove's use stays down,
 * one share of the ability's cost drains and its programs run on every
 * living entity inside the cone; a hold stops when the use releases or the
 * goo runs out (decision stream-delivery-held-cone). A channel, a self
 * ability wearing the channeled badge, drains the same share and runs its
 * programs on the player, carrying the tick's aim
 * (decision flatten-disc-cursor-breaks-above-the-plane). A stream whose
 * program needs the channel runs a block pass instead of striking entities:
 * its programs run on the player, aimed at the end of its reach along the
 * look, Bore's reach being its own range, three blocks, whatever its caster's block reach, since
 * rock_bore.json sets no reaches_block_reach (decision bore-vortex-with-a-worldspace-shake; operator ruling
 * 2026-11-14, replacing decision bore-reaches-as-far-as-your-block-reach).
 */
public final class GooStreamHandler {

    private static final String LOG_PROGRAM_REFUSED = "Ability {} refused on its held pass's host: {}";
    /** Log: one held tick reached the server, so a hold that does nothing shows where it stops. */
    private static final String LOG_HELD_TICK = "Held tick of {} for {}: hold tick {}";
    /**
     * Launch speed per block of the stream's range: a mote slowing by a tenth
     * each tick carries ten times its launch speed, so it reaches the cone's end.
     */
    public static final double LAUNCH_SPEED_PER_BLOCK = 0.1;
    /** Below this squared gap the crosshair sits on the hand and the look aims instead. */
    private static final double MIN_AIM_LENGTH_SQUARED = 1e-6;
    /** The drips a tick of motes off the arc carries: none. */
    private static final int NO_DRIPS = 0;
    /**
     * How far Mist's mist reaches from the eye, in blocks: short, a tuning value.
     * operator ruling 2026-11-18: Mist is short range
     */
    static final double MIST_REACH = 5;
    /** Spots a mister's mist reaches a tick for each drip the residual throws a tick at that flow. */
    private static final int MIST_SPOTS_PER_DRIP = 4;
    /** Rays the spray casts each tick to find the floors it lands on. */
    private static final int FLOOR_RAYS_PER_TICK = 12;
    /** Reads which living things a tick's program healed. */
    private static final HealReport<LivingEntity> HEALS =
            new HealReport<>(LivingEntity::getHealth, LivingEntity::getId);

    private GooStreamHandler() {
    }

    /**
     * Handles a stream tick on the server thread.
     *
     * @param payload the stream tick
     * @param context the network context
     */
    public static void handle(GooStreamPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                streamTick(player, payload);
            }
        });
    }

    /**
     * Runs one tick of a held ability: a stream or channel of the type, held
     * in a glove, drains its share for this tick of the hold, then a stream
     * strikes its cone and a channel runs on the player.
     *
     * @param player  the streaming player
     * @param payload the stream tick
     */
    public static void streamTick(ServerPlayer player, GooStreamPayload payload) {
        ResourceKey<GooTypeDefinition> gooType = GooTypes.known(payload.gooTypeId());
        if (gooType == null || !GooThrowHandler.validateCaster(player, gooType)) {
            return;
        }
        AbilityDefinition ability = heldAbility(player, payload, gooType);
        int held = ability == null ? 0 : drainShare(player, gooType, ability);
        Goo.LOGGER.debug(LOG_HELD_TICK, payload.abilityId(), player.getName().getString(), held);
        if (held == 0) {
            return;
        }
        setDownLevelsCarryUnless(player, ability);
        runHeldTick(player, payload, ability, held);
        // every-ability-casts-from-the-lifted-palm-blob: each held tick the server runs keeps the blob lifted
        PalmBlobChargePayload.sendLift(player);
        // mycosis-spore-stream-buds-and-poisons
        ability.delivery().sound().filter(sound -> sound.playsOn(held))
                .ifPresent(sound -> playStreamSound(player, sound, player.getEyePosition()));
    }

    /**
     * Runs one tick of a sprayer's hold: the ability picked on its wheel, a residual or a channeled coned stream of
     * a goo its fitted canister holds, sprays through the path the glove's streams run, paying from that canister
     * alone. A channeled stream keeps the checks the glove's hold makes: its recipe lock, End's availability and its
     * reagents; a residual requires no item, so the sprayer sprays it with no glove and nothing learned.
     * decision spray-item-sprays-residuals-beside-the-glove
     * decision sprayer-holds-a-canister-sideways-like-a-caulk-gun
     * decision if-it-sprays-the-sprayer-sprays-it
     * decision sprayed-ability-pays-from-the-canister-alone
     *
     * @param player the spraying player
     * @param origin the sprayer's nozzle end, where the drips leave
     */
    public static void sprayerTick(ServerPlayer player, Vec3 origin) {
        ItemStack sprayer = SprayerItem.heldSprayer(player);
        SprayerSetting setting = SprayerItem.settingOf(sprayer);
        Optional<AbilityDefinition> sprayed = SprayerItem.sprayedAbility(
                CanisterItem.getFluidContent(SprayerItem.fittedCanister(sprayer)), setting,
                AbilityRegistry.of(player.level())).filter(ability -> castableBy(player, ability));
        if (sprayed.isEmpty()) {
            return;
        }
        AbilityDefinition ability = sprayed.get();
        HeldSpray spray = HeldSpray.ofSprayer(setting, ability.delivery());
        int held = sprayerShare(player, ability, spray.intervalDivisor());
        if (Goo.LOGGER.isDebugEnabled()) {
            Goo.LOGGER.debug(LOG_HELD_TICK, ability.id(), player.getName().getString(), held);
        }
        if (held == 0) {
            return;
        }
        setDownLevelsCarryUnless(player, ability);
        strikeCone(player, origin, ability, held, spray);
        // if-it-sprays-the-sprayer-sprays-it: the sprayed stream sounds from the nozzle end
        ability.delivery().sound().filter(sound -> sound.playsOn(held))
                .ifPresent(sound -> playStreamSound(player, sound, origin));
    }

    /**
     * Advances a sprayer's hold and pays this tick's share from its canister, a share for each beat of the tick, so
     * a faster flow pays for each beat it runs; an ability draining on placement takes nothing for the tick, paying
     * as what it does happens.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step
     *
     * @param player  the spraying player
     * @param ability the sprayed ability
     * @param divisor the beats each tick splits into
     * @return the hold's tick count, or 0 for a second tick in one server tick, a hold without its reagents or a
     *         share the canister cannot pay
     */
    private static int sprayerShare(ServerPlayer player, AbilityDefinition ability, int divisor) {
        MinecraftServer server = player.level().getServer();
        int held = GooServerState.of(server).streamHolds().advance(player.getUUID(), server.getTickCount());
        if (held == 0 || !paysReagents(player, ability, held)) {
            return 0;
        }
        if (ability.delivery().drainsOnPlacement()) {
            return held;
        }
        AbilityPrice cost = ability.cost().forCasterIn(player.level().dimension(), ability.behaviors());
        GooFraction exact = cost.exactIn(GooValues.of(player.level()));
        int share = HoldCadence.beatsOf(divisor).stream().mapToInt(beat -> StreamHolds.shareAt(exact,
                ability.delivery().ticksPerCharge(), HoldCadence.beatHeld(held, beat))).sum();
        return AbilityCharges.charge(player, PaysFrom.SPRAYER_CANISTER, ability.gooType(), GooFraction.of(share))
                ? held : 0;
    }

    /**
     * Sets down the Mortar Level's disc carries once the hold runs an ability
     * that is no Level: a hold continues across a change of ability, so this
     * tick is Level let go, as a lapse is.
     * carried-mortar-stops-being-a-block-on-the-level-plane
     *
     * @param player  the holding player
     * @param ability the ability this held tick runs
     */
    private static void setDownLevelsCarryUnless(ServerPlayer player, AbilityDefinition ability) {
        if (ability.behaviors().stream().noneMatch(LevelStep.class::isInstance)) {
            GooServerState.of(player.level().getServer()).streamHolds().marks(player.getUUID()).mortarCarry()
                    .release();
        }
    }

    /**
     * Runs a paid tick of a held ability: a channel runs on the player, and
     * a stream strikes its cone.
     *
     * @param player  the holding player
     * @param payload the held tick
     * @param ability the held ability
     * @param held    the hold's tick count, 1 on its first tick
     */
    private static void runHeldTick(ServerPlayer player, GooStreamPayload payload, AbilityDefinition ability,
                                    int held) {
        if (HeldRoute.channelsOnSelf(ability.delivery(), ability.badge())) {
            channelOnPlayer(player, new ChannelAim(payload.aimPoint(), payload.plane(), 0, held, true,
                    payload.targetEntityId()), ability);
        } else {
            strikeCone(player, payload.origin(), ability, held, HeldSpray.GLOVE);
        }
    }

    /**
     * The glove hand a stream's cone opens from: the hand the client sent,
     * kept within the player's reach.
     *
     * @param player the streaming player
     * @param origin the glove hand the client sent
     * @return the cone's apex
     */
    static Vec3 coneApex(ServerPlayer player, Vec3 origin) {
        return ThrowArc.clampToReach(player.getEyePosition(), origin, ThrowArc.HAND_REACH * player.getScale());
    }

    /**
     * Where a stream's cone opens and the way it runs.
     *
     * @param apex the cone's apex
     * @param axis the cone's unit axis
     */
    record StrikeLine(Vec3 apex, Vec3 axis) {
    }

    /**
     * The line a stream's cone strikes along: from the origin the client
     * sent, kept within reach, along the look, or, for a stream drawing the
     * vortex, along the drawn vortex's axis at what the look intersects, so
     * the server drains what the vortex is drawn reaching.
     *
     * @param ability  the stream ability
     * @param origin   where the client sent the cast leaving
     * @param eye      the caster's eye
     * @param look     the caster's unit look
     * @param scale    the caster's scale, which widens the hand's reach
     * @param delivery the stream's delivery as it reaches for the caster this tick
     * @param clip     what the look can meet
     * @return the strike line
     */
    static StrikeLine strikeLineOf(AbilityDefinition ability, Vec3 origin, Vec3 eye, Vec3 look, double scale,
                                   Delivery delivery, LookAim.LookClip clip) {
        Vec3 apex = ThrowArc.clampToReach(eye, origin, ThrowArc.HAND_REACH * scale);
        if (!MiasmaVortexStep.drawnIn(ability.behaviors())) {
            return new StrikeLine(apex, look);
        }
        // ability-goes-where-the-look-intersects
        return new StrikeLine(apex, VortexCone.aimed(apex, eye, look, delivery.range(), delivery.coneDegrees(), clip)
                .axis());
    }

    /**
     * Plays one beat of the held ability's sound where the stream leaves, its
     * pitch strayed a little: everyone near hears it there, the glove holder's
     * eye or the sprayer's nozzle end, and the holder hears it at the
     * listener, or, for a looped sound, hears their own fading loop instead.
     *
     * @param player the streaming player
     * @param sound  the stream's sound
     * @param at     where the stream leaves
     */
    private static void playStreamSound(ServerPlayer player, StreamSound sound, Vec3 at) {
        SoundCue cue = new SoundCue(sound.sound(), SoundKind.PLAYERS, sound.volume(),
                sound.pitchFor(player.getRandom().nextFloat()));
        if (sound.loop()) {
            // decay-gnats-degrade-each-block-once
            SoundPlays.playExcept(player.level(), player, at, cue);
        } else {
            // diagnose-and-correct-the-spray-squelch-playing-in-one-ear
            SoundPlays.playAtListener(player.level(), player, at, cue);
        }
    }

    /**
     * The ability the payload names, where the player may use it, it stands available to them and it runs while
     * held: End grayed out in the End runs nothing and drains nothing.
     *
     * @param player  the holding player
     * @param payload the held tick
     * @param gooType the ability's goo type
     * @return the ability, or null for one the player cannot use or one that does not run while held
     */
    private static @Nullable AbilityDefinition heldAbility(ServerPlayer player, GooStreamPayload payload,
                                                            ResourceKey<GooTypeDefinition> gooType) {
        AbilityDefinition ability = GooThrowHandler.usableAbility(player, payload.abilityId(), gooType);
        return ability != null && castableBy(player, ability)
                && HeldRoute.runsWhileHeld(ability.delivery(), ability.badge()) ? ability : null;
    }

    /**
     * Whether a player may cast an ability here: they know every item it requires and it stands available to them,
     * End grayed out in the End casting nothing.
     * decision ability-hidden-until-recipes-known
     * decision end-is-grayed-out-in-the-end-unless-you-came-by-the-ability
     *
     * @param player  the casting player
     * @param ability the ability
     * @return true where the player may cast it
     */
    private static boolean castableBy(ServerPlayer player, AbilityDefinition ability) {
        return ability.isKnownTo(PlayerKnowledge.of(player)) && !EndAvailability.graysOut(ability.behaviors(),
                player.level().dimension(), EndWayBack.heldBy(player).stands());
    }

    /**
     * Runs a channel's programs on the player for this tick of the hold,
     * logging a program the player host refuses.
     *
     * @param player  the channeling player
     * @param aim     the hold's aim this tick
     * @param ability the channel ability
     */
    private static void channelOnPlayer(ServerPlayer player, ChannelAim aim, AbilityDefinition ability) {
        // flatten-pays-per-block-broken: a self-delivered hold draining on placement pays as each unit happens
        runSteps(PlayerHost.channeling(player.level(), player, aim,
                        placementPrice(player, ability, HeldSpray.GLOVE.paysFrom())), HostKind.PLAYER,
                ability.behaviors(), new CastOn(player.level(), player, ability.id()));
    }

    /**
     * Drains this tick's share of the ability's cost; a stream draining on
     * placement takes nothing for the tick, paying as what it lays lands.
     * goop-drains-per-cubic-meter-of-slime-placed
     *
     * @param player  the streaming player
     * @param gooType the ability's goo type
     * @param ability the stream ability
     * @return the hold's tick count, or 0 when the tick runs nothing: a second stream tick in one
     *         server tick, a share the player cannot pay, which stops the stream, or a Tartarus hold
     *         its first tick refused, which drains and consumes nothing
     */
    private static int drainShare(ServerPlayer player, ResourceKey<GooTypeDefinition> gooType,
                                      AbilityDefinition ability) {
        MinecraftServer server = player.level().getServer();
        int held = GooServerState.of(server).streamHolds().advance(player.getUUID(), server.getTickCount());
        if (held == 0) {
            return 0;
        }
        // decision tartarus-sets-you-on-the-nearest-safe-floor-at-the-scaled-spot-or-refuses
        Optional<TartarusCast> tartarus = TartarusStep.in(ability.behaviors())
                .map(step -> TartarusHolds.castFor(player, step.reach(), held));
        if (tartarus.filter(TartarusCast::refused).isPresent() || !paysReagents(player, ability, held)) {
            return 0;
        }
        if (ability.delivery().drainsOnPlacement()) {
            return held;
        }
        // decision end-gate-in-the-end-is-free-and-returns-you-where-you-portalled-in
        AbilityPrice cost = ability.cost().forCasterIn(player.level().dimension(), ability.behaviors());
        int tickShare = StreamHolds.shareAt(cost.exactIn(GooValues.of(player.level())),
                ability.delivery().ticksPerCharge(), held);
        int share = tartarus.map(cast -> cast.charged(tickShare)).orElse(tickShare);
        return paidShare(player, gooType, ability, share) ? held : 0;
    }

    /**
     * Pays a held tick's share where the player holds it. A Grab holding nothing owes no share, yet runs only where
     * the player holds the share it would owe once it takes a body, so a Grab that cannot pay takes nothing.
     * grab-pays-per-second-something-is-held
     * grab-takes-no-body-it-cannot-pay-for
     *
     * @param player  the holding player
     * @param gooType the ability's goo type
     * @param ability the held ability
     * @param share   the tick's share of the cost
     * @return true where the tick may run
     */
    private static boolean paidShare(ServerPlayer player, ResourceKey<GooTypeDefinition> gooType,
                                     AbilityDefinition ability, int share) {
        if (!GooSourceScanner.hasEnough(player, gooType, share)) {
            return false;
        }
        if (!grabHoldsNothing(player, ability)) {
            GooSourceScanner.deplete(player, gooType, share);
        }
        return true;
    }

    /**
     * Whether a held Grab holds no body this tick, neither a mob in its hold nor an item its press locked: Grab
     * pays its per-second price only while it holds something, so reaching for nothing, or the ticks between a
     * throw and the next pick, drain nothing.
     * grab-pays-per-second-something-is-held
     *
     * @param player  the holding player
     * @param ability the held ability
     * @return true where the ability is a Grab holding nothing
     */
    private static boolean grabHoldsNothing(ServerPlayer player, AbilityDefinition ability) {
        return ability.behaviors().stream().anyMatch(GrabStep.class::isInstance) && GrabEvents.heldBy(player) == null
                && GrabEvents.lockedItemsOf(player).isEmpty();
    }

    /**
     * Whether a hold has its reagents: a held ability consuming items takes
     * one of each on the hold's first tick, and a hold that could not pay
     * then runs nothing until a new hold starts; one consuming nothing pays
     * nothing (decision ability-json-names-its-reagent).
     *
     * @param player  the holding player
     * @param ability the held ability
     * @param held    the hold's tick count, 1 on its first tick
     * @return true when the hold may run this tick
     */
    private static boolean paysReagents(ServerPlayer player, AbilityDefinition ability, int held) {
        if (ability.consumes().isEmpty()) {
            return true;
        }
        StreamHolds holds = GooServerState.of(player.level().getServer()).streamHolds();
        if (held == ChannelAim.FIRST_TICK && ReagentScanner.holdsEvery(player, ability.consumes())) {
            ReagentScanner.consumeOneOfEach(player, ability.consumes());
            holds.markPaid(player.getUUID());
        }
        return holds.paid(player.getUUID());
    }

    /**
     * Sprays the cone from the glove hand along the player's look, runs the
     * block pass on the player and the entity pass on every living entity
     * inside the cone.
     *
     * @param player  the streaming player
     * @param origin  the glove hand the client sent
     * @param ability the stream ability
     * @param held    the hold's tick count, 1 on its first tick
     * @param spray   where what the tick lays pays from and how much it throws
     */
    private static void strikeCone(ServerPlayer player, Vec3 origin, AbilityDefinition ability, int held,
                                   HeldSpray spray) {
        ServerLevel level = player.level();
        // a stream setting reaches_block_reach reaches its caster's block reach; Bore sets none, so keeps its range
        // nozzles-scale-a-sprayed-abilitys-cone-and-reach: a sprayer's nozzle carries the reach its multiple farther
        Delivery delivery = spray.reaching(ability.delivery().reachingTo(player.blockInteractionRange()));
        StrikeLine line = strikeLineOf(ability, origin, player.getEyePosition(), player.getLookAngle(),
                player.getScale(), delivery, LookAim.blocksAndLivingSeenBy(player));
        ConeStrike strike = new ConeStrike(new CastOn(level, player, ability.id(), spray), ability, delivery, line,
                placementPrice(player, ability, spray.paysFrom()), new TickHeals(new ArrayList<>(), new ArrayList<>()));
        // flow-halves-a-sprayed-abilitys-interval-each-step: each beat of the tick runs the stream's effects once
        for (HoldBeat beat : HoldCadence.beatsOf(spray.intervalDivisor())) {
            strikeBeat(strike, held, beat);
        }
        tellWhoTheTickHealed(player, line.apex(), strike.heals());
    }

    /**
     * One tick's strike through a stream's cone, which each beat of the tick runs again.
     *
     * @param cast     the tick's cast
     * @param ability  the stream ability
     * @param delivery the stream's delivery as it reaches for the caster this tick
     * @param line     where the cone opens and the way it runs
     * @param price    what each thing the stream does pays
     * @param heals    who the tick's beats healed and touched
     */
    private record ConeStrike(CastOn cast, AbilityDefinition ability, Delivery delivery, StrikeLine line,
                              PlacementPrice price, TickHeals heals) {
    }

    /**
     * Runs one beat of a stream's strike: the block pass, the entity pass on every living thing the cone strikes
     * and the floors its rays land on, then the caster of a stream tagged self; a stream reaching nothing runs on
     * its caster alone. The tick's first beat shows the motes.
     * reserve-hearts-sit-behind-the-bar
     * decision flow-halves-a-sprayed-abilitys-interval-each-step
     *
     * @param strike the tick's strike
     * @param held   the hold's tick count, 1 on its first tick
     * @param beat   the beat of the tick
     */
    private static void strikeBeat(ConeStrike strike, int held, HoldBeat beat) {
        CastOn cast = strike.cast();
        ServerPlayer player = cast.player();
        Delivery delivery = strike.delivery();
        List<Step> entitySteps = channelSteps(strike.ability().behaviors(), false);
        if (delivery.range() > 0 || delivery.throwsDrips()) {
            List<LivingEntity> struck = sprayAndStrike(cast, strike.line(), strike.ability(), delivery,
                    new BeatOf(held, beat));
            boolean heal = heals(entitySteps);
            for (LivingEntity living : struck) {
                // decay-pays-per-block-degraded-and-bite
                HEALS.runNoting(living, strike.heals().healed(), () -> runSteps(EntityHost.paying(cast.level(),
                        living, player, strike.price(), beat), HostKind.ENTITY, entitySteps, cast));
                if (heal) {
                    // touched-mobs-show-hearts-or-a-count-over-max: a mob already at full life shows its life too
                    strike.heals().touched().add(living.getId());
                }
            }
            sprayFloors(cast, strike.line(), strike.ability(), delivery);
        }
        strikeCaster(cast, strike.ability(), entitySteps, strike, beat);
    }

    /**
     * A beat of a hold tick: the tick's count and the beat within it.
     *
     * @param held the hold's tick count, 1 on its first tick
     * @param beat the beat of the tick
     */
    private record BeatOf(int held, HoldBeat beat) {

        /**
         * @return the hold's count of this beat, which the stream's held steps count
         */
        int beatHeld() {
            return HoldCadence.beatHeld(held, beat);
        }

        /**
         * @return whether this is the tick's first beat, which alone shows the tick's motes
         */
        boolean showsTheTick() {
            return beat.beat() == 1;
        }
    }

    /**
     * Who one held tick's heal reached: those whose health rose, and every
     * mob in the cone the heal ran on.
     *
     * @param healed  the ids of the living whose health rose
     * @param touched the ids of the mobs in the cone the heal ran on
     */
    private record TickHeals(List<Integer> healed, List<Integer> touched) {
    }

    /**
     * Whether a program heals: a heal step runs somewhere in it.
     *
     * @param steps the program
     * @return true where a heal step stands among the steps or their children
     */
    private static boolean heals(List<Step> steps) {
        return steps.stream().flatMap(GooStreamHandler::withDescendants)
                .anyMatch(step -> step instanceof LeafStep<?> leaf && leaf.leaf() == LeafSteps.HEAL);
    }

    private static Stream<Step> withDescendants(Step step) {
        return Stream.concat(Stream.of(step), step.children().flatMap(GooStreamHandler::withDescendants));
    }

    /**
     * Runs the stream's block pass on a beat, shows its motes on the tick's first beat, and answers the living its
     * entity pass strikes: a mob-first stream's swarm converges on the mob it chases or the block under the
     * crosshair, biting the mob once its gnats arrive; any other stream sprays its particle onto the point the
     * crosshair lands on.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step: the beats run the effects, the tick shows them
     *
     * @param cast     the tick's cast
     * @param line     the cone's apex and axis
     * @param ability  the stream ability
     * @param delivery the stream's delivery as it reaches for the caster this tick
     * @param beat     the beat of the hold's tick
     * @return the living the entity pass strikes
     */
    private static List<LivingEntity> sprayAndStrike(CastOn cast, StrikeLine line, AbilityDefinition ability,
                                                     Delivery delivery, BeatOf beat) {
        ServerPlayer player = cast.player();
        Vec3 apex = line.apex();
        if (delivery.throwsDrips()) {
            // goop-wobbles-a-mob-its-drip-strikes: a stream throwing drips strikes the living its drips strike, not
            // the living in its cone
            sprayResidual(cast, apex, line.axis(), ability, delivery, beat.held());
            return List.of();
        }
        // decay-gnats-degrade-each-block-once: what the stream strikes follows the look; only its motes
        // fly from the hand, a mob-first swarm's converging on the mob it chases or the block it paints
        BlockHitResult crosshair = crosshairHit(player, delivery.range());
        Vec3 aim = aimFrom(apex, crosshair.getLocation(), line.axis());
        List<LivingEntity> struck = runPasses(cast, apex, line.axis(), ability, delivery, beat.beatHeld());
        boolean mobFirst = ability.hasTag(AbilityTags.MOB_FIRST);
        if (beat.showsTheTick()) {
            showTheTick(cast, new StrikeLine(apex, aim), delivery, mobFirst ? struck : null, crosshair);
        }
        return mobFirst ? SwarmStrike.reached(player, apex, struck, beat.held()) : struck;
    }

    /**
     * Shows a tick of a stream through the cone it strikes: a mob-first stream's swarm converging on the mob it
     * chases or the block under the crosshair, or any other stream's particle sprayed onto the point the crosshair
     * lands on.
     * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach: the gnats and the spores carry the nozzle's cone
     *
     * @param cast      the tick's cast
     * @param aimed     the cone's apex and the heading from it onto the crosshair
     * @param delivery  the stream's delivery as the spray carries it
     * @param chased    the mob a mob-first swarm chases, alone, or none; null for a stream that is no swarm
     * @param crosshair where the crosshair lands
     */
    private static void showTheTick(CastOn cast, StrikeLine aimed, Delivery delivery,
                                    @Nullable List<LivingEntity> chased, BlockHitResult crosshair) {
        ServerPlayer player = cast.player();
        Vec3 apex = aimed.apex();
        ConeShape shape = cast.spray().shapeOf(delivery);
        if (chased != null) {
            SwarmStrike.send(player, new SwarmStrike.SwarmCast(player.getId(), apex, aimed.axis(), shape,
                    delivery.livingReach()), chased, crosshair);
            return;
        }
        sprayParticles(player, apex, aimed.axis(), delivery, new SprayedCone(shape,
                crosshairReach(delivery.range(), apex.distanceTo(crosshair.getLocation()))));
    }

    /**
     * Throws a stream's drips into flight from the blob, as many as the
     * delivery throws a tick, each onto its share's spot of the cone at the
     * exit speed alone; each lands what the program's landing step lays where
     * its arc strikes, during the hold or after it, and a drip of a program
     * striking the living ends on the first living thing it meets.
     * goop-and-slick-coat-lands-where-each-drip-arc-strikes
     * goop-drains-per-cubic-meter-of-slime-placed: the spray's pace is how many drips land a tick, each a layer
     * goop-wobbles-a-mob-its-drip-strikes
     * goop-and-slick-drips-add-none-of-the-players-movement
     *
     * @param cast    the tick's cast, naming who sprays and where they pay from
     * @param apex    where the drips leave, the lifted blob
     * @param cone    the cone the drips land in
     * @param ability the stream ability
     * @param held    the hold's tick count, which picks the tick's places in the cone
     * @return true where the drips strike the living they meet
     */
    private static boolean throwDrips(CastOn cast, Vec3 apex, ConvergingCone cone, AbilityDefinition ability,
                                      int held) {
        ServerPlayer player = cast.player();
        Optional<DripLanding> landing = DripLanding.in(channelSteps(ability.behaviors(), true));
        boolean strikesLiving = !channelSteps(ability.behaviors(), false).isEmpty();
        if (landing.isEmpty() && !strikesLiving) {
            return false;
        }
        DripFlights.Thrower thrower = new DripFlights.Thrower(player.level().dimension(), player.getUUID(),
                player.getId(), ability, landing, strikesLiving, cast.spray().paysFrom());
        Delivery delivery = ability.delivery();
        DripFlights flights = GooServerState.of(player.level().getServer()).dripFlights();
        // spray-item-takes-different-nozzles-doing-different-things: the sprayer's nozzle shapes the cone
        flightsOf(thrower, new DripThrow(apex, cone, exitSpeedOf(cast, delivery),
                DripArc.gravityIn(player.level().dimension())), cast.spray().shapeOf(delivery),
                CoatRay.scatteredShares(held, dripsThisTick(player, delivery, landing, held, cast.spray().dripRate())))
                .forEach(flights::launch);
        return strikesLiving;
    }

    /**
     * Sprays a stream throwing drips: a mister's mist lays and shows over the cone, and any other spray runs its
     * block pass, throws its drips and shows them.
     *
     * @param cast    the tick's cast
     * @param apex    where the drips leave, the lifted blob
     * @param axis    the look
     * @param ability  the stream ability
     * @param delivery the stream's delivery as it reaches for the caster this tick
     * @param held     the hold's tick count
     */
    private static void sprayResidual(CastOn cast, Vec3 apex, Vec3 axis, AbilityDefinition ability, Delivery delivery,
                                      int held) {
        ServerPlayer player = cast.player();
        // residual-spray-cone-centers-on-the-look-from-the-blob: the drips, the block pass and the drawn drips
        // all leave the blob onto one cone centered on the look, whatever block the crosshair meets
        // nectar-is-sprayed-goo-with-a-guided-throw-near-a-mob: an aim near a mob centers the cone on it
        double exitSpeed = exitSpeedOf(cast, delivery);
        DripArc.Flight flight = dripFlightIn(player.level(), ability);
        ConvergingCone cone = NectarThrows.guidedCone(player, channelSteps(ability.behaviors(), true))
                .orElseGet(() -> ConvergingCone.along(player.getEyePosition(), axis, exitSpeed, flight));
        if (cast.spray().mists()) {
            // mister-draws-mist-and-lays-one-layer-on-bare-spots: the mist lays and shows, no drip flies
            layMist(cast, cone, ability, held);
            sprayDrips(cast, apex, cone, ability, false, held);
            return;
        }
        runBlockPass(cast, dripsEnd(apex, cone, delivery, exitSpeed, flight), delivery, ability, held, true);
        sprayDrips(cast, apex, cone, ability, throwDrips(cast, apex, cone, ability, held), held);
    }

    /**
     * Lays a mister's tick: the cone's rays reach out from the eye as far as the mist reaches, and each cell a ray
     * meets that holds no layer takes one through the residual's own landing, paid for as it lands, so a covered
     * spot takes nothing and costs nothing, and adhesion, cohesion and the residual's own cell stay its own. The
     * flow scales how many spots a tick the mist reaches.
     * mister-draws-mist-and-lays-one-layer-on-bare-spots
     * mister-nozzle-applies-one-layer-at-most
     *
     * @param cast    the tick's cast
     * @param cone    the cone the mist covers, from the eye along the look
     * @param ability the sprayed residual
     * @param held    the hold's tick count, which picks the tick's spots in the cone
     */
    private static void layMist(CastOn cast, ConvergingCone cone, AbilityDefinition ability, int held) {
        Optional<DripLanding> landing = DripLanding.in(channelSteps(ability.behaviors(), true));
        if (landing.isEmpty()) {
            return;
        }
        ServerPlayer player = cast.player();
        ServerLevel level = cast.level();
        Delivery delivery = ability.delivery();
        ConeShape shape = cast.spray().shapeOf(delivery);
        ChannelHost host = PlayerHost.paying(level, player, placementPrice(player, ability, cast.spray().paysFrom()));
        CoatRay.BlockClip clip = CoatRay.clippingFor(level, landing.get().fluidFooting());
        int spots = MIST_SPOTS_PER_DRIP * dripsThisTick(player, delivery, landing, held, cast.spray().dripRate());
        for (CoatRay.ConeShare share : CoatRay.scatteredShares(held, spots)) {
            Vec3 ray = StreamCone.launchDirection(cone.axis(), shape, share.tilt(), share.turn());
            clip.firstHit(cone.eye(), cone.eye().add(ray.scale(MIST_REACH)))
                    .flatMap(strike -> landing.get().cellFed(host, strike))
                    .filter(fed -> VolumeCellBlock.layersOf(level.getBlockState(fed.cell())) == 0)
                    .ifPresent(fed -> landing.get().feed(host, fed));
        }
    }

    /**
     * Where a tick's drips leave and what they are thrown onto.
     *
     * @param apex      where the drips leave, the lifted blob
     * @param cone      the cone they land in
     * @param exitSpeed their exit speed, blocks per tick
     * @param gravity   the pull on them each tick
     */
    public record DripThrow(Vec3 apex, ConvergingCone cone, double exitSpeed, double gravity) {
    }

    /**
     * A tick's drip flights: each leaves the blob at its share's launch.
     * residual-spray-cone-centers-on-the-look-from-the-blob: every drip leaves the blob
     *
     * @param thrower  who threw them
     * @param thrown   where they leave and what they are thrown onto
     * @param delivery the stream delivery
     * @param shares   the tick's places in the cone, one a drip
     * @return the flights, one a share
     */
    static List<DripFlights.Flight> flightsOf(DripFlights.Thrower thrower, DripThrow thrown, Delivery delivery,
                                              List<CoatRay.ConeShare> shares) {
        return flightsOf(thrower, thrown, ConeShape.round(delivery.coneDegrees()), shares);
    }

    /**
     * A tick's drip flights in a cone of a shape.
     * spray-item-takes-different-nozzles-doing-different-things
     *
     * @param thrower who threw them
     * @param thrown  where they leave and what they are thrown onto
     * @param shape   the cone's widths across and up and down
     * @param shares  the tick's places in the cone, one a drip
     * @return the flights, one a share
     */
    static List<DripFlights.Flight> flightsOf(DripFlights.Thrower thrower, DripThrow thrown, ConeShape shape,
                                              List<CoatRay.ConeShare> shares) {
        return shares.stream().map(share -> new DripFlights.Flight(thrower, thrown.apex(),
                dripLaunch(thrown, shape, share))).toList();
    }

    /**
     * One server drip's launch velocity for its share of the cone, the
     * launch its drawn drip takes from the same blob onto the same cone.
     * residual-spray-cone-centers-on-the-look-from-the-blob
     *
     * @param thrown   where the drip leaves and what it is thrown onto
     * @param delivery the stream delivery
     * @param share    the drip's place in the cone
     * @return the launch velocity, blocks per tick
     */
    public static Vec3 dripLaunch(DripThrow thrown, Delivery delivery, CoatRay.ConeShare share) {
        return dripLaunch(thrown, ConeShape.round(delivery.coneDegrees()), share);
    }

    /**
     * One server drip's launch for its share of a cone of a shape, the launch its drawn drip takes.
     * spray-item-takes-different-nozzles-doing-different-things
     *
     * @param thrown where the drip leaves and what it is thrown onto
     * @param shape  the cone's widths across and up and down
     * @param share  the drip's place in the cone
     * @return the launch velocity, blocks per tick
     */
    public static Vec3 dripLaunch(DripThrow thrown, ConeShape shape, CoatRay.ConeShare share) {
        return thrown.cone().launchFrom(thrown.apex(), shape, share, thrown.exitSpeed(), thrown.gravity());
    }

    /**
     * What a stream's drips fly against in a level: its blocks, stopping at
     * the fluid sources the drips' landing names, under the level's gravity.
     * rime-drips-stop-at-a-water-or-lava-surface
     *
     * @param level   the level the drips fly in
     * @param ability the stream ability
     * @return the flight, meeting no living thing
     */
    private static DripArc.Flight dripFlightIn(ServerLevel level, AbilityDefinition ability) {
        FluidFooting footing = DripLanding.in(channelSteps(ability.behaviors(), true))
                .map(DripLanding::fluidFooting).orElse(FluidFooting.NONE);
        return new DripArc.Flight(CoatRay.clippingFor(level, footing), DripArc.NO_LIVING,
                DripFlights.airspaceOf(level), DripArc.gravityIn(level.dimension()));
    }

    /**
     * Runs a stream's entity steps on a living thing one of its drips struck,
     * its caster as their source. Each strike runs them again, so a mob the
     * drips keep striking has its wobble refreshed by each, as the cone
     * refreshed it each tick it stood there.
     * goop-wobbles-a-mob-its-drip-strikes
     *
     * @param level   the level the drip struck in
     * @param caster  the player who threw the drip
     * @param living  the living thing struck
     * @param ability  the stream ability
     * @param paysFrom where the drip's thrower pays from
     */
    static void strikeLiving(ServerLevel level, ServerPlayer caster, LivingEntity living, AbilityDefinition ability,
                             PaysFrom paysFrom) {
        runSteps(EntityHost.paying(level, living, caster, placementPrice(caster, ability, paysFrom)),
                HostKind.ENTITY, channelSteps(ability.behaviors(), false), new CastOn(level, caster, ability.id()));
    }

    /**
     * Where a stream's block pass reaches along the look: the end of its range.
     *
     * @param player   the streaming player
     * @param axis     the look
     * @param delivery the stream's delivery
     * @return the point the block pass aims at
     */
    private static Vec3 rangeEnd(ServerPlayer player, Vec3 axis, Delivery delivery) {
        return player.getEyePosition().add(axis.scale(delivery.range()));
    }

    /**
     * Where a stream throwing drips aims its block pass: where the arc of
     * the drip thrown from the blob onto the cone's axis ends.
     * goop-and-slick-coat-lands-where-each-drip-arc-strikes
     * residual-spray-cone-centers-on-the-look-from-the-blob
     *
     * @param apex      where the drips leave, the lifted blob
     * @param cone      the cone the drips land in
     * @param delivery  the stream's delivery
     * @param exitSpeed the drips' exit speed, blocks per tick
     * @param flight    what a drip's flight runs against
     * @return the point the block pass aims at
     */
    private static Vec3 dripsEnd(Vec3 apex, ConvergingCone cone, Delivery delivery, double exitSpeed,
                                 DripArc.Flight flight) {
        return DripArc.flyToItsEnd(apex, cone.launchFrom(apex, delivery.coneDegrees(), CoatRay.coneFan().getFirst(),
                exitSpeed, flight.gravity()), flight).position();
    }


    /**
     * Runs the entity pass on the caster of a stream tagged self, on one beat of the tick.
     *
     * @param cast        the tick's cast
     * @param ability     the stream ability
     * @param entitySteps the entity pass's steps
     * @param strike      the tick's strike, whose heals the caster joins and whose price each hit pays
     * @param beat        the beat of the tick
     */
    private static void strikeCaster(CastOn cast, AbilityDefinition ability, List<Step> entitySteps,
                                     ConeStrike strike, HoldBeat beat) {
        ServerPlayer player = cast.player();
        if (ability.hasTag(AbilityTags.SELF)) {
            HEALS.runNoting(player, strike.heals().healed(),
                    () -> runSteps(PlayerHost.paying(cast.level(), player, strike.price(), beat), HostKind.PLAYER,
                            entitySteps, cast));
        }
    }

    /**
     * Tells the watchers who a tick healed, each once however many of its beats healed them
     * (decision vitality-waves-regenerate-and-court).
     *
     * @param player the streaming player
     * @param apex   the cone's apex
     * @param heals  who the tick healed and touched
     */
    private static void tellWhoTheTickHealed(ServerPlayer player, Vec3 apex, TickHeals heals) {
        if (!heals.healed().isEmpty() || !heals.touched().isEmpty()) {
            // the client homes goo to each healed thing and stars it, and shows each touched mob's life
            EntityVisuals.sendToWatchers(player, new StreamHealedPayload(player.getId(), apex,
                    heals.healed().stream().distinct().toList(), heals.touched().stream().distinct().toList()));
        }
    }

    /**
     * One tick's cast of a stream or channel: where it runs, who holds it,
     * and which ability.
     *
     * @param level     the server level
     * @param player    the holding player
     * @param abilityId the ability's id, for a refusal's log
     * @param spray     where what the tick lays pays from and how much it throws
     */
    private record CastOn(ServerLevel level, ServerPlayer player, Identifier abilityId, HeldSpray spray) {

        /**
         * A glove's cast, paying from the goo the inventory carries.
         *
         * @param level     the server level
         * @param player    the holding player
         * @param abilityId the ability's id
         */
        CastOn(ServerLevel level, ServerPlayer player, Identifier abilityId) {
            this(level, player, abilityId, HeldSpray.GLOVE);
        }
    }

    /**
     * Where the crosshair lands within a stream's reach: the first block the
     * player's look meets, or a miss at the end of the reach along the look.
     *
     * @param player the streaming player
     * @param range  the stream's reach in blocks
     * @return the hit, its location the struck face's point or the reach's end
     */
    private static BlockHitResult crosshairHit(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        return player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
    }

    /**
     * The direction from the cone's apex to the crosshair's point, so a stream
     * opening from the hand still meets the crosshair rather than running
     * beside its line.
     *
     * @param apex     the cone's apex, the glove hand
     * @param target   where the crosshair lands
     * @param fallback the look, for a target on the apex itself
     * @return the unit axis
     */
    static Vec3 aimFrom(Vec3 apex, Vec3 target, Vec3 fallback) {
        Vec3 line = target.subtract(apex);
        return line.lengthSqr() < MIN_AIM_LENGTH_SQUARED ? fallback : line.normalize();
    }

    /**
     * Runs the stream's {@code on_blocks} steps on the floors its rays land on, through the cone the cast strikes
     * (decisions mycosis-spore-stream-buds-and-poisons, nozzles-scale-a-sprayed-abilitys-cone-and-reach).
     *
     * @param cast     the tick's cast
     * @param line     the cone's apex and axis
     * @param ability  the stream ability
     * @param delivery the stream's delivery as it reaches for the caster this tick
     */
    private static void sprayFloors(CastOn cast, StrikeLine line, AbilityDefinition ability, Delivery delivery) {
        if (ability.onBlocks().isEmpty()) {
            return;
        }
        ServerLevel level = cast.level();
        SprayPrograms.runOnFloors(level, FloorReach.struckInCone(level, cast.player(), line.apex(), line.axis(),
                delivery.range(), cast.spray().shapeOf(delivery), FLOOR_RAYS_PER_TICK, level.getRandom()),
                line.apex(), ability);
    }

    /**
     * Runs a stream's block pass once this tick on the player, aimed at the
     * end of the reach along the look, where the stream's program holds steps
     * needing the channel
     * (decisions bore-vortex-with-a-worldspace-shake, petrify-stone-encasement-and-calcify-map).
     *
     * @param cast     the tick's cast
     * @param reachEnd the point the pass aims at
     * @param delivery the stream's delivery this tick
     * @param ability  the stream ability
     * @param held     the hold's tick count, which a wave front grows by
     * @param reaching whether the pass reaches new blocks, false while a mob-first stream bites
     */
    private static void runBlockPass(CastOn cast, Vec3 reachEnd, Delivery delivery, AbilityDefinition ability,
                                     int held, boolean reaching) {
        List<Step> blockSteps = channelSteps(ability.behaviors(), true);
        if (blockSteps.isEmpty()) {
            return;
        }
        ServerPlayer player = cast.player();
        // nozzles-scale-a-sprayed-abilitys-cone-and-reach: the block pass works the cone the cast strikes
        ChannelAim aim = new ChannelAim(reachEnd, null, cast.spray().shapeOf(delivery), held, reaching);
        runSteps(PlayerHost.channeling(player.level(), player, aim, placementPrice(player, ability, cast.spray().paysFrom())),
                HostKind.PLAYER, blockSteps, cast);
    }

    /**
     * What each thing a stream does pays as it happens: for a stream draining
     * on placement, a share of its cost for each thing it lays and a step's
     * own price for each hit it lands; for any other, nothing.
     * goop-drains-per-cubic-meter-of-slime-placed
     * decay-pays-per-block-degraded-and-bite
     *
     * @param player   the streaming player
     * @param ability  the stream ability
     * @param paysFrom where the price is paid from
     * @return the placement price
     */
    static PlacementPrice placementPrice(ServerPlayer player, AbilityDefinition ability, PaysFrom paysFrom) {
        return ability.delivery().drainsOnPlacement() ? new StreamPrice(player, ability, paysFrom)
                : PlacementPrice.FREE;
    }

    /**
     * A stream program's top-level steps split by the pass they run in: those
     * needing the channel or working the cone's blocks run once a tick on the
     * player over the cone's blocks (decisions bore-vortex-with-a-worldspace-shake,
     * petrify-stone-encasement-and-calcify-map),
     * and the rest run on every entity in the cone, and on the caster of a
     * stream tagged self.
     *
     * @param behaviors the stream's top-level steps
     * @param channel   true for the block pass's steps, false for the entity pass's
     * @return the steps of that pass, in program order
     */
    static List<Step> channelSteps(List<Step> behaviors, boolean channel) {
        return ChannelHost.passSteps(behaviors, channel);
    }

    /**
     * Runs a pass's steps on its host, logging a program the host refuses.
     *
     * @param host  the pass's host
     * @param kind  the host's kind
     * @param steps the pass's steps
     * @param cast  the tick's cast
     */
    private static void runSteps(StepHost host, HostKind kind, List<Step> steps, CastOn cast) {
        try {
            ProgramBehavior.forHost(steps, kind).tick(host);
        } catch (ProgramLoadException e) {
            Goo.LOGGER.error(LOG_PROGRAM_REFUSED, cast.abilityId(), e.getMessage());
        }
    }

    /**
     * The living entities the stream reaches, the streaming player aside:
     * those inside the cone sprayed from the glove, and those the crosshair
     * finds, inside the same cone cast from the eye.
     * rewind-fills-while-held: the glove's cone runs parallel to the look a hand's width aside, so a
     * narrow cone alone misses the mob under the crosshair
     *
     * @param level  the server level
     * @param player the streaming player
     * @param apex   the cone's apex at the glove
     * @param axis   the cone's axis
     * @param shape  the cone's widths across and up and down
     * @param reach  how far the stream reaches the living
     * @return the entities the stream reaches
     */
    static List<LivingEntity> livingInCone(ServerLevel level, ServerPlayer player, Vec3 apex, Vec3 axis,
                                           ConeShape shape, double reach) {
        Vec3 eye = player.getEyePosition();
        AABB around = new AABB(apex, apex).inflate(reach).minmax(new AABB(eye, eye).inflate(reach));
        return level.getEntitiesOfClass(LivingEntity.class, around, entity -> entity != player && entity.isAlive()
                && (inCone(apex, axis, shape, reach, entity) || inCone(eye, axis, shape, reach, entity)));
    }

    /**
     * Whether a living entity stands inside the stream's cone cast from an
     * apex, out to how far the stream reaches the living, or crosses the
     * cone's axis within that reach.
     * decision cone-style-abilities-are-reviewed-for-consistency: the cone is the shape handed, by the shared test
     *
     * @param apex   the cone's apex
     * @param axis   the cone's axis
     * @param shape  the cone's widths across and up and down
     * @param reach  how far the stream reaches the living
     * @param living the candidate
     * @return true when the stream reaches the entity from the apex
     */
    static boolean inCone(Vec3 apex, Vec3 axis, ConeShape shape, double reach, LivingEntity living) {
        return StreamCone.containsTheMiddleOf(apex, axis, reach, shape, living.getBoundingBox())
                || living.getBoundingBox().clip(apex, apex.add(axis.normalize().scale(reach))).isPresent();
    }

    /**
     * The cone the glove's stream strikes through: the round cone of its delivery's angle, so each coned stream
     * strikes from the glove what it struck before, a nozzle's shape coming in its place.
     * decision cone-style-abilities-are-reviewed-for-consistency
     *
     * @param delivery the stream's delivery
     * @return the cone's shape
     */
    static ConeShape gloveShapeOf(Delivery delivery) {
        return ConeShape.round(delivery.coneDegrees());
    }

    /**
     * Runs the stream's block pass this tick and answers the living its
     * entity pass strikes: every living thing in the cone, beside the block
     * pass; or, for a mob-first stream, the nearest mob, while the block pass
     * reaches no new block but keeps working the ones already reached, and
     * the block pass alone when no mob stands in the cone.
     *
     * @param cast     the tick's cast
     * @param apex     the cone's apex
     * @param axis     the cone's axis
     * @param ability  the stream ability
     * @param delivery the stream's delivery
     * @param held     the hold's tick count, which a wave front grows by
     * @return the living the entity pass strikes this tick
     */
    private static List<LivingEntity> runPasses(CastOn cast, Vec3 apex, Vec3 axis, AbilityDefinition ability,
                                                Delivery delivery, int held) {
        // decay-gnats-degrade-each-block-once: a stream may seek the living past the blocks it works
        // nozzles-scale-a-sprayed-abilitys-cone-and-reach: the living are struck in the cone the cast strikes
        List<LivingEntity> inCone = livingInCone(cast.level(), cast.player(), apex, axis,
                cast.spray().shapeOf(delivery), delivery.livingReach());
        // decay-gnats-degrade-each-block-once: a mob in the cone takes the swarm, else the blocks do;
        // the operator's ruling: blocks already painted keep stepping while the swarm bites
        boolean mobFirst = ability.hasTag(AbilityTags.MOB_FIRST);
        List<LivingEntity> struck = mobFirst ? mostAlignedMob(inCone, cast.player().getEyePosition(), axis) : inCone;
        runBlockPass(cast, rangeEnd(cast.player(), axis, delivery), delivery, ability, held,
                !mobFirst || struck.isEmpty());
        return struck;
    }

    /**
     * The mob a mob-first stream strikes among the living it reaches: the
     * one lying nearest the cone's axis, the smallest angle off the look from
     * the eye, so the swarm goes where the player aims rather than for the
     * mob that happens to stand closest (decision decay-gnats-degrade-each-block-once).
     *
     * @param living the living entities in the cone
     * @param eye    the streaming player's eye
     * @param axis   the look
     * @return the most aligned mob alone, or none when no mob stands in the cone
     */
    static List<LivingEntity> mostAlignedMob(List<LivingEntity> living, Vec3 eye, Vec3 axis) {
        Vec3 look = axis.normalize();
        return living.stream().filter(Mob.class::isInstance)
                .max(Comparator.comparingDouble(entity -> look.dot(entity.getBoundingBox().getCenter().subtract(eye)
                        .normalize())))
                .map(List::of).orElse(List.of());
    }

    /**
     * Tells the caster's watchers to launch this tick's motes of the
     * delivery's particle from the glove. A stream throwing drips flies each
     * along one of its drips' arcs, so the drips land where the coat lands
     * (decisions goop-and-slick-coat-lands-where-each-drip-arc-strikes,
     * goop-and-slick-spray-follows-the-coat); any other flies each out along
     * its own heading inside the cone at the speed given, coming to rest as
     * far off as the crosshair lands (decision mycosis-spore-stream-buds-and-poisons).
     * The clients launch them, naming the caster, so each mote swings with its own
     * caster's glove (decision glove-stream-motes-swing-with-the-glove-at-launch).
     *
     * @param player   the spraying player
     * @param apex     the cone's apex
     * @param axis     the cone's axis
     * @param delivery the stream delivery, whose particle the motes are
     * @param cone     the cone the motes fly through and how far off they rest
     */
    static void sprayParticles(ServerPlayer player, Vec3 apex, Vec3 axis, Delivery delivery, SprayedCone cone) {
        delivery.particle().ifPresent(particle -> EntityVisuals.sendToWatchers(player, motesOf(player.getId(), apex,
                axis, particle, cone, exitSpeedOf(player, delivery))));
    }

    /**
     * The cone a stream's motes fly through, its shape and reach together, so a mote launches inside the shape and
     * rests at the reach.
     * decision cone-style-abilities-are-reviewed-for-consistency
     *
     * @param shape the cone's widths across and up and down
     * @param reach how far off the motes rest, in blocks
     */
    public record SprayedCone(ConeShape shape, double reach) {
    }

    /**
     * Tells the caster's watchers to draw this tick's drips, the very drips
     * the server threw this tick, each on its own arc onto the cone, naming
     * whether a drawn drip ends on a living thing it meets.
     * goop-wobbles-a-mob-its-drip-strikes
     * residual-spray-cone-centers-on-the-look-from-the-blob
     * operator UAT 2026-11-17: every drawn drip lands; a drip you see splat lays its layer where it splats
     *
     * @param cast          the tick's cast, naming who sprays and how much a tick
     * @param apex          where the drips leave, the lifted blob
     * @param cone          the cone the drips land in
     * @param ability       the stream ability
     * @param strikesLiving whether the stream's drips end on the living they meet
     * @param held          the hold's tick count, which seeds the tick's drips' places in the cone
     */
    private static void sprayDrips(CastOn cast, Vec3 apex, ConvergingCone cone, AbilityDefinition ability,
                                   boolean strikesLiving, int held) {
        ServerPlayer player = cast.player();
        Delivery delivery = ability.delivery();
        int drips = dripsThisTick(player, delivery, DripLanding.in(channelSteps(ability.behaviors(), true)), held,
                cast.spray().dripRate());
        delivery.particle().ifPresent(particle -> EntityVisuals.sendToWatchers(player, sprayPayloadOf(player.getId(),
                apex, cone, particle, new DrawnDrips(exitSpeedOf(cast, delivery), strikesLiving, held,
                        drips, cast.spray().shapeOf(delivery)), cast.spray().mists(), ability.gooType())));
    }

    /**
     * What a tick's spray shows the watchers: a mister's mist over the cone in the goo's colours, or the drips any
     * other spray threw, each on its own arc.
     * mister-draws-mist-and-lays-one-layer-on-bare-spots
     *
     * @param casterId the caster's entity id
     * @param apex     where the drips leave, the lifted blob
     * @param cone     the cone the spray lands in
     * @param particle the goo's spray particle
     * @param drawn    how the tick's drawn drips fly, in the cone's shape
     * @param mists    whether the spray mists
     * @param gooType  the sprayed goo type
     * @return the payload
     */
    static CustomPacketPayload sprayPayloadOf(int casterId, Vec3 apex, ConvergingCone cone, Identifier particle,
                                              DrawnDrips drawn, boolean mists,
                                              ResourceKey<GooTypeDefinition> gooType) {
        return mists ? new SprayMistPayload(casterId, apex, cone.axis(), drawn.shape(), particle, gooType,
                MIST_REACH) : dripMotesOf(casterId, apex, cone, particle, drawn);
    }

    /**
     * How a tick's drawn drips fly.
     *
     * @param exitSpeed     a drawn drip's exit speed, blocks per tick
     * @param strikesLiving whether a drawn drip ends on the living it meets
     * @param held          the hold's tick count, which seeds the tick's drips' places in the cone
     * @param drips         the drips the server threw this tick
     * @param shape         the cone the drips are thrown in, the sprayer's nozzle's shape
     */
    record DrawnDrips(double exitSpeed, boolean strikesLiving, int held, int drips, ConeShape shape) {
    }

    /**
     * The payload that draws a tick's drips for a stream throwing them: each
     * drawn drip leaves the blob onto its spot of the cone at the exit
     * speed, its heading speed unused.
     * residual-spray-cone-centers-on-the-look-from-the-blob
     *
     * @param casterId the caster's entity id
     * @param apex     where the drips leave, the lifted blob
     * @param cone     the cone the drips land in
     * @param particle the drip's particle
     * @param drawn    how the tick's drawn drips fly, in the cone's shape
     * @return the payload
     */
    static StreamMotesPayload dripMotesOf(int casterId, Vec3 apex, ConvergingCone cone, Identifier particle,
                                          DrawnDrips drawn) {
        return new StreamMotesPayload(casterId, apex, cone.axis(), particle, drawn.shape(), 0,
                drawn.exitSpeed(), drawn.strikesLiving(), drawn.held(), drawn.drips(), cone.eye(), cone.lands());
    }

    /**
     * The payload that launches a tick's drawn motes off the arc about an axis.
     *
     * decision cone-style-abilities-are-reviewed-for-consistency: the motes fly the cone's shape and rest at its reach
     *
     * @param casterId  the caster's entity id
     * @param apex      the cone's apex
     * @param axis      the cone's axis
     * @param particle  the mote's particle
     * @param cone      the cone the motes fly through and how far off they rest
     * @param exitSpeed a drawn drip's exit speed, blocks per tick
     * @return the payload
     */
    public static StreamMotesPayload motesOf(int casterId, Vec3 apex, Vec3 axis, Identifier particle,
                                             SprayedCone cone, double exitSpeed) {
        return new StreamMotesPayload(casterId, apex, axis, particle, cone.shape(), restingSpeed(cone.reach()),
                exitSpeed, false, 0, NO_DRIPS, apex, 0);
    }

    /**
     * The drips a stream throws this tick: its delivery's drips a tick, or,
     * for a landing whose drips come faster with speed, that many times the
     * caster's horizontal speed over their base walking speed, never fewer,
     * so it lays the same goo per block the caster covers.
     * slick-resolves-faster-by-speed-over-unadjusted-speed
     *
     * @param player   the streaming player
     * @param delivery the stream delivery
     * @param landing  what the stream's drips lay, empty where they lay nothing
     * @param held     the hold's tick count
     * @param flowRate the multiple of the delivery's drips the spray throws, one for the glove
     * @return the tick's drips
     */
    static int dripsThisTick(ServerPlayer player, Delivery delivery, Optional<DripLanding> landing, int held,
                             double flowRate) {
        // spray-item-sprays-more-or-less-per-tick: the sprayer's flow scales the tick's drips, the glove's is one
        if (landing.filter(DripLanding::throwsFasterBySpeed).isEmpty()) {
            return SlickLayPace.dripsThisTick(delivery.dripsPerTick(), flowRate, held);
        }
        double walk = SlickLayPace.unadjustedSpeed(player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
        double factor = SlickLayPace.factor(player.getKnownMovement().horizontalDistance(), walk);
        return SlickLayPace.dripsThisTick(delivery.dripsPerTick(), factor * flowRate, held);
    }

    /**
     * The speed a tick's drips leave at, the nozzle carrying them farther.
     * operator ruling 2026-11-18: Thin goes farther and Jet farther still
     *
     * @param cast     the tick's cast, naming the caster and the nozzle
     * @param delivery the stream delivery
     * @return the exit speed, blocks per tick
     */
    private static double exitSpeedOf(CastOn cast, Delivery delivery) {
        return exitSpeedOf(cast.player(), delivery) * cast.spray().reachScale();
    }

    /**
     * The speed a stream's drips leave a caster at: the delivery's throw
     * speed plus the horizontal speed the caster's client reports, since the
     * server leaves a player's delta movement at rest, so a running caster
     * never outruns the goo they lay; the drawn drips leave at the same.
     * goop-and-slick-drips-leave-at-one-exit-speed
     *
     * @param player   the streaming player
     * @param delivery the stream delivery
     * @return the exit speed, blocks per tick
     */
    static double exitSpeedOf(ServerPlayer player, Delivery delivery) {
        return delivery.exitSpeedAt(player.getKnownMovement().horizontalDistance());
    }

    /**
     * The launch speed that rests a mote a distance off: a mote slowing by a
     * tenth each tick coasts ten times its launch speed.
     *
     * @param reach how far the mote flies, in blocks
     * @return the launch speed, blocks per tick
     */
    public static double restingSpeed(double reach) {
        return reach * LAUNCH_SPEED_PER_BLOCK;
    }

    /**
     * How far off a mote rests: as far off as the crosshair lands, or at the stream's range past it
     * (decision mycosis-spore-stream-buds-and-poisons).
     *
     * @param range             the stream's reach in blocks
     * @param crosshairDistance the distance from the glove to where the crosshair lands
     * @return the distance the mote rests at, in blocks
     */
    static double crosshairReach(double range, double crosshairDistance) {
        return Math.min(range, crosshairDistance);
    }

    /**
     * One mote's launch velocity for its share of the cone: its heading
     * inside the cone at the payload's speed.
     *
     * @param motes the tick's motes
     * @param share the mote's place in the cone
     * @return the launch velocity, blocks per tick
     */
    public static Vec3 moteLaunch(StreamMotesPayload motes, CoatRay.ConeShare share) {
        return moteLaunch(StreamCone.launchDirection(motes.axis(), motes.coneShape(), share.tilt(), share.turn()),
                motes.speed());
    }

    /**
     * A glove mote's launch velocity: its heading inside the cone at its
     * launch speed alone, however the player spraying it moves.
     * glove-stream-motes-carry-the-players-travel-velocity
     *
     * @param heading the mote's unit heading inside the cone
     * @param speed   the mote's launch speed, blocks per tick
     * @return the launch velocity, blocks per tick
     */
    public static Vec3 moteLaunch(Vec3 heading, double speed) {
        return heading.scale(speed);
    }
}
