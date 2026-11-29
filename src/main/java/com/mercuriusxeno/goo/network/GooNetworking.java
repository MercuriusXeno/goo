package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers all network payloads for the Goo mod.
 * Uses mod event bus via {@code @EventBusSubscriber} to handle payload registration.
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class GooNetworking {

    /** Protocol version for network payload registration. */
    private static final String PROTOCOL_VERSION = "1";

    private GooNetworking() {}

    /**
     * Registers all network payloads for both directions.
     *
     * @param event the payload registration event
     */
    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar(Goo.MODID).versioned(PROTOCOL_VERSION);
        registerClientPayloads(r);
        registerServerPayloads(r);
    }

    /** Registers client-bound payloads by type and codec alone; their handlers register from
     * client.network.GooClientNetworking on Dist.CLIENT only
     * (decision diagnose-then-fix-server-link-and-value-race).
     *
     * @param r the payload registrar
     */
    private static void registerClientPayloads(PayloadRegistrar r) {
        r.playToClient(GooValueSyncPayload.TYPE, GooValueSyncPayload.STREAM_CODEC);
        r.playToClient(OpenNamingScreenPayload.TYPE, OpenNamingScreenPayload.STREAM_CODEC);
        r.playToClient(TunerFeedbackPayload.TYPE, TunerFeedbackPayload.STREAM_CODEC);
        r.playToClient(GooFlightPayload.TYPE, GooFlightPayload.STREAM_CODEC);
        r.playToClient(AbilitySyncPayload.TYPE, AbilitySyncPayload.STREAM_CODEC);
        r.playToClient(KnownItemsSyncPayload.TYPE, KnownItemsSyncPayload.STREAM_CODEC);
        r.playToClient(KnownItemLearnedPayload.TYPE, KnownItemLearnedPayload.STREAM_CODEC);
        r.playToClient(OpenValuesManagerPayload.TYPE, OpenValuesManagerPayload.STREAM_CODEC);
        r.playToClient(WorkbenchReplyPayload.TYPE, WorkbenchReplyPayload.STREAM_CODEC);
        r.playToClient(PortalsSyncPayload.TYPE, PortalsSyncPayload.STREAM_CODEC);
        r.playToClient(TunnelsSyncPayload.TYPE, TunnelsSyncPayload.STREAM_CODEC);
        r.playToClient(RoomEdgesSyncPayload.TYPE, RoomEdgesSyncPayload.STREAM_CODEC);
        r.playToClient(ConjuredDoorPayload.TYPE, ConjuredDoorPayload.STREAM_CODEC);
        r.playToClient(ListenerSoundPayload.TYPE, ListenerSoundPayload.STREAM_CODEC);
        r.playToClient(GateCarriedPayload.TYPE, GateCarriedPayload.STREAM_CODEC);
        r.playToClient(PartnerChunkPayload.TYPE, PartnerChunkPayload.STREAM_CODEC);
        r.playToClient(PartnerChunksDropPayload.TYPE, PartnerChunksDropPayload.STREAM_CODEC);
        r.playToClient(PortableHolesSyncPayload.TYPE, PortableHolesSyncPayload.STREAM_CODEC);
        r.playToClient(LunarCrossingPayload.TYPE, LunarCrossingPayload.STREAM_CODEC);
        registerAbilityVisualPayloads(r);
    }

    /**
     * Registers the client-bound payloads that draw an ability's visuals.
     *
     * @param r the payload registrar
     */
    private static void registerAbilityVisualPayloads(PayloadRegistrar r) {
        r.playToClient(ChainBurnoutPayload.TYPE, ChainBurnoutPayload.STREAM_CODEC);
        r.playToClient(BlastShardsPayload.TYPE, BlastShardsPayload.STREAM_CODEC);
        r.playToClient(SculkerHeardPayload.TYPE, SculkerHeardPayload.STREAM_CODEC);
        r.playToClient(SculkerVibrationPayload.TYPE, SculkerVibrationPayload.STREAM_CODEC);
        registerClientEffectPayloads(r);
    }

    /** Registers the client-bound payloads of the mob and self effects' visuals.
     *
     * @param r the payload registrar
     */
    private static void registerClientEffectPayloads(PayloadRegistrar r) {
        r.playToClient(MobHitPayload.TYPE, MobHitPayload.STREAM_CODEC);
        r.playToClient(AilmentPayload.TYPE, AilmentPayload.STREAM_CODEC);
        registerAbilityOwnVisualPayloads(r);
        r.playToClient(BlockTransformPayload.TYPE, BlockTransformPayload.STREAM_CODEC);
        r.playToClient(BlockExposurePayload.TYPE, BlockExposurePayload.STREAM_CODEC);
        r.playToClient(RedHotPayload.TYPE, RedHotPayload.STREAM_CODEC);
        r.playToClient(FallingDripPayload.TYPE, FallingDripPayload.STREAM_CODEC);
        r.playToClient(AfterimagePayload.TYPE, AfterimagePayload.STREAM_CODEC);
        r.playToClient(ScanWavePayload.TYPE, ScanWavePayload.STREAM_CODEC);
        r.playToClient(TransformationPayload.TYPE, TransformationPayload.STREAM_CODEC);
        r.playToClient(ModelShrinkPayload.TYPE, ModelShrinkPayload.STREAM_CODEC);
        r.playToClient(GooJoinPayload.TYPE, GooJoinPayload.STREAM_CODEC);
        r.playToClient(GhostTrailPayload.TYPE, GhostTrailPayload.STREAM_CODEC);
        r.playToClient(StreamHealedPayload.TYPE, StreamHealedPayload.STREAM_CODEC);
        r.playToClient(GnatSeekPayload.TYPE, GnatSeekPayload.STREAM_CODEC);
        r.playToClient(StreamMotesPayload.TYPE, StreamMotesPayload.STREAM_CODEC);
        r.playToClient(SprayMistPayload.TYPE, SprayMistPayload.STREAM_CODEC);
        r.playToClient(BlockAfterimagePayload.TYPE, BlockAfterimagePayload.STREAM_CODEC);
        r.playToClient(MortarCarryPayload.TYPE, MortarCarryPayload.STREAM_CODEC);
    }

    /**
     * Registers the client-bound payloads of the abilities' own visuals:
     * astral's Scry, glow's Laser, hex's leech and tomes, frost's Nova
     * rings and leaf's Reap swells.
     *
     * @param r the payload registrar
     */
    private static void registerAbilityOwnVisualPayloads(PayloadRegistrar r) {
        r.playToClient(HeldSweepPayload.TYPE, HeldSweepPayload.STREAM_CODEC);
        r.playToClient(LaserPayload.TYPE, LaserPayload.STREAM_CODEC);
        r.playToClient(LeechPayload.TYPE, LeechPayload.STREAM_CODEC);
        r.playToClient(SpikesRisePayload.TYPE, SpikesRisePayload.STREAM_CODEC);
        r.playToClient(TomePayload.TYPE, TomePayload.STREAM_CODEC);
        r.playToClient(NovaRingPayload.TYPE, NovaRingPayload.STREAM_CODEC);
        r.playToClient(GrudgeRingPayload.TYPE, GrudgeRingPayload.STREAM_CODEC);
        r.playToClient(ReapSlashPayload.TYPE, ReapSlashPayload.STREAM_CODEC);
        r.playToClient(OreRevealPayload.TYPE, OreRevealPayload.STREAM_CODEC);
        r.playToClient(OreSensePayload.TYPE, OreSensePayload.STREAM_CODEC);
        r.playToClient(MeteorScorchPayload.TYPE, MeteorScorchPayload.STREAM_CODEC);
        r.playToClient(GlassKnifePayload.TYPE, GlassKnifePayload.STREAM_CODEC);
        r.playToClient(StackFormedPayload.TYPE, StackFormedPayload.STREAM_CODEC);
        // blade-forms-a-bone-shotel-in-hand: every client draws the server's shotel
        r.playToClient(BoneBladePayload.TYPE, BoneBladePayload.STREAM_CODEC);
        r.playToClient(PalmBufferPayload.TYPE, PalmBufferPayload.STREAM_CODEC);
        r.playToClient(ArmPosePayload.TYPE, ArmPosePayload.STREAM_CODEC);
        r.playToClient(PalmBlobLiftPayload.TYPE, PalmBlobLiftPayload.STREAM_CODEC);
    }

    /** Registers server-bound payloads.
     *
     * @param r the payload registrar
     */
    private static void registerServerPayloads(PayloadRegistrar r) {
        r.playToServer(CanisterRenamePayload.TYPE, CanisterRenamePayload.STREAM_CODEC, CanisterRenameHandler::handle);
        r.playToServer(GooStreamPayload.TYPE, GooStreamPayload.STREAM_CODEC, GooStreamHandler::handle);
        r.playToServer(SprayerTickPayload.TYPE, SprayerTickPayload.STREAM_CODEC, SprayerTickPayload::handle);
        r.playToServer(SprayerSelectPayload.TYPE, SprayerSelectPayload.STREAM_CODEC, SprayerSelectPayload::handle);
        r.playToServer(CanisterUnlinkPayload.TYPE, CanisterUnlinkPayload.STREAM_CODEC, CanisterUnlinkHandler::handle);
        r.playToServer(GooThrowPayload.TYPE, GooThrowPayload.STREAM_CODEC, GooThrowHandler::handle);
        r.playToServer(GrabThrowPayload.TYPE, GrabThrowPayload.STREAM_CODEC, GrabThrowPayload::handle);
        r.playToServer(GooBuildPayload.TYPE, GooBuildPayload.STREAM_CODEC, GooBuildHandler::handle);
        r.playToServer(GooChargePayload.TYPE, GooChargePayload.STREAM_CODEC, GooThrowHandler::handleCharge);
        r.playToServer(GlovePosePayload.TYPE, GlovePosePayload.STREAM_CODEC, GooThrowHandler::handleGlovePose);
        r.playToServer(PalmBlobChargePayload.TYPE, PalmBlobChargePayload.STREAM_CODEC, PalmBlobChargePayload::handle);
        r.playToServer(KnivesHoldPayload.TYPE, KnivesHoldPayload.STREAM_CODEC, KnivesHoldHandler::handle);
        r.playToServer(KnivesThrowPayload.TYPE, KnivesThrowPayload.STREAM_CODEC, KnivesThrowHandler::handle);
        r.playToServer(GloveSelectPayload.TYPE, GloveSelectPayload.STREAM_CODEC, GloveSelectHandler::handle);
        r.playToServer(PlexerTargetPickPayload.TYPE, PlexerTargetPickPayload.STREAM_CODEC, PlexerTargetPickHandler::handle);
        r.playToServer(WorkbenchRequestPayload.TYPE, WorkbenchRequestPayload.STREAM_CODEC,
                WorkbenchRequestHandler::handle);
        r.playToServer(PortalShotPayload.TYPE, PortalShotPayload.STREAM_CODEC, PortalShotPayload::handle);
        r.playToServer(GateCrossedPayload.TYPE, GateCrossedPayload.STREAM_CODEC, GateCrossedPayload::handle);
        r.playToServer(LunarCrossingMovedPayload.TYPE, LunarCrossingMovedPayload.STREAM_CODEC,
                LunarCrossingMovedPayload::handle);
    }
}
