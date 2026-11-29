package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.GlowQueue;
import com.mercuriusxeno.goo.client.GooRenderTypes;
import com.mercuriusxeno.goo.client.GooSubmitter;
import com.mercuriusxeno.goo.client.TranslucentVisual.LevelFrame;
import com.mercuriusxeno.goo.client.TranslucentVisual.SortedDraw;
import com.mercuriusxeno.goo.client.TranslucentVisualPath;
import com.mercuriusxeno.goo.client.ability.ChargeMotes;
import com.mercuriusxeno.goo.client.ability.GloveGlow;
import com.mercuriusxeno.goo.client.ability.HeldBlades;
import com.mercuriusxeno.goo.client.ability.LiftedPalmBlob;
import com.mercuriusxeno.goo.client.ability.PalmBlobHop;
import com.mercuriusxeno.goo.client.ability.PhaseLook;
import com.mercuriusxeno.goo.client.ability.PhasedHands;
import com.mercuriusxeno.goo.client.ability.PortalView;
import com.mercuriusxeno.goo.client.ability.ShotelScatters;
import com.mercuriusxeno.goo.client.ability.SlimyFoot;
import com.mercuriusxeno.goo.client.ability.SpraySource;
import com.mercuriusxeno.goo.client.ability.StackInHand;
import com.mercuriusxeno.goo.client.throwing.BlobShape;
import com.mercuriusxeno.goo.client.throwing.GloveUseTracker;
import com.mercuriusxeno.goo.client.throwing.GooFlightRenderer;
import com.mercuriusxeno.goo.client.zone.RoomBodyCopyRenderer;
import com.mercuriusxeno.goo.item.GooCasters;
import com.mercuriusxeno.goo.item.GooGloveItem;
import com.mercuriusxeno.goo.item.GooItem;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Special item renderer for glove items. Renders the glove body model
 * (arm sheath) and draws the charge blob in the palm area when a goo
 * type is selected. Shared by glove, glove_netherite, and glove_exorite tiers.
 * Raw goo held in a hand draws through it too, as the glove without its
 * model part: the palm blob in the goo's own type on the glove's palm, over
 * the player's bare arm in first person and the body's own arm in third.
 * decision raw-goo-items-work-bare-handed-for-the-held-type
 */
public class GloveSpecialRenderer implements SpecialModelRenderer<GloveSpecialRenderer.GloveData> {

    // --- Goo center capture for arc rendering ---
    /**
     * Smoothing factor per frame (lower = more smoothing).
     */
    private static final float ARC_SMOOTH_FACTOR = 0.15f;
    /**
     * Pixels per block for coordinate conversion.
     */
    private static final float BLOCK_PIXELS = 16f;
    /**
     * Fully opaque white for untinted rendering.
     */
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    /**
     * Center X of the goo in model pixels.
     */
    private static final float GOO_CX_PX = 8f;
    /**
     * Where the palm blob's edge toward the fingers sits along the palm in
     * model pixels: a quarter pixel past the finger plate's top face, so the
     * shell never shares that face and spreads up the palm rather than
     * through the fingers.
     */
    static final float PALM_FLOOR_PX = 1.25f;
    /**
     * The palm's face in model pixels: the hand body's north face, which the
     * first-person glove turns up toward the eye.
     */
    static final float PALM_FACE_Z_PX = 5f;
    /**
     * The gap between the palm and the face of the blob resting on it, in
     * model pixels: enough that the two never share a plane.
     */
    static final float PALM_CLEARANCE_PX = 0.1f;
    /**
     * The turn that stands a blob on the palm: its up, the axis it presses
     * flat along and stretches up along, onto the palm's normal (-z), and its
     * depth along the palm toward the cuff (+y).
     * palm-blob-rests-pressed-and-stands-into-the-cube: pressed against the palm, not the fingers
     */
    static final Quaternionfc STANDING_ON_THE_PALM = new Quaternionf().rotationX((float) (-Math.PI / 2));
    private static final float QUARTER_TURN = (float) (Math.PI / 2);
    private static final float HALF_TURN = (float) Math.PI;
    private static final int QUARTER_TURNS_IN_A_TURN = 4;
    /** The turns that carry a cube onto itself, which a lifted cube may take to square to the look. */
    private static final List<Quaternionfc> CUBE_SYMMETRIES = cubeSymmetries();
    /**
     * Half-width of the shell at rest in model pixels, a flight blob's own.
     */
    private static final float SHELL_HW_PX = GooFlightRenderer.SHELL_HW * 16f;
    /**
     * The palm blob's size at rest against itself, the size it lifts off at.
     */
    private static final float REST_SCALE = 1f;
    /**
     * Minimum extent X in model pixels.
     */
    private static final float EXTENT_MIN_X_PX = 4.5f;
    /**
     * Minimum extent Y in model pixels.
     */
    private static final float EXTENT_MIN_Y_PX = -1f;
    /**
     * Minimum extent Z in model pixels.
     */
    private static final float EXTENT_MIN_Z_PX = 4f;
    /**
     * Maximum extent X in model pixels.
     */
    private static final float EXTENT_MAX_X_PX = 11.5f;
    /**
     * Maximum extent Y in model pixels.
     */
    private static final float EXTENT_MAX_Y_PX = 11f;
    /**
     * Maximum extent Z in model pixels.
     */
    private static final float EXTENT_MAX_Z_PX = 11.5f;
    /**
     * Camera-relative position of the held goo's center, captured during
     * item rendering. The arc renderer adds camera.position() to get world space.
     */
    private static volatile Vec3 gooCenterCamRel;
    /**
     * Smoothed goo center for arc origin - filters out swing jitter.
     */
    private static volatile Vec3 smoothedGooCenter;
    /** The held glow channels' light drawn in the level, queued for the shared path. */
    private static final GlowQueue QUEUED = new GlowQueue();

    /**
     * Returns the last captured camera-relative goo center. No age
     * check - once captured, the value is always valid. The position
     * updates every frame the glove's held goo renders, so staleness
     * is at most one frame (~16ms at 60fps). Returns null only if the
     * item renderer has never fired (first frame after world load,
     * before the glove has ever been held - in practice unreachable
     * because the arc handler only runs when you're holding the glove).
     *
     * @return camera-relative goo center, or null if never captured
     */
    /** Whether this renderer draws the hand gripping Blade's shotel, under a held sword's transforms. */
    private final boolean bladed;
    /** Whether the gripping hand draws in first person, its forearm leaving the frame. */
    private final boolean firstPerson;

    /**
     * Creates a glove special renderer.
     */
    public GloveSpecialRenderer() {
        this(false, false);
    }

    /**
     * Creates a glove special renderer, drawing the hand gripping Blade's shotel or casting.
     *
     * @param bladed      whether the hand grips the shotel
     * @param firstPerson whether the gripping hand draws in first person
     */
    public GloveSpecialRenderer(boolean bladed, boolean firstPerson) {
        this.bladed = bladed;
        this.firstPerson = firstPerson;
    }

    /**
     * Returns the raw captured goo center (includes swing).
     *
     * @return camera-relative goo center, or null if never captured
     */
    public static @Nullable Vec3 getLastGooCenterCamRel() {
        return gooCenterCamRel;
    }

    /**
     * Returns the smoothed goo center for arc origin (swing filtered out).
     *
     * @return smoothed camera-relative goo center, or null if never captured
     */
    public static @Nullable Vec3 getSmoothedGooCenterCamRel() {
        return smoothedGooCenter;
    }

    /**
     * Submits the baked glove body model (arm sheath geometry) for the given
     * tier, opaque with its wrist opening cut out, so the palm hides the
     * part of the core held inside the hand whatever order the shell's
     * faces sort in (decision diagnose-and-correct-the-palm-core-cull).
     *
     * @param poseStack     the pose stack for rendering
     * @param nodeCollector the render node collector
     * @param packedLight   the packed light value
     * @param gloveItem     the glove item instance
     */
    private static void submitGloveBody(PoseStack poseStack,
                                        SubmitNodeCollector nodeCollector, int packedLight, Item gloveItem) {
        QuadCollection model = GloveBodyModels.getModel(gloveItem);
        // phased-things-draw-as-a-ghostly-image: a phased player's own held glove draws under the phase fade
        boolean ghost = PhasedHands.ghosting();
        nodeCollector.submitCustomGeometry(poseStack, ghost ? GooSubmitter.renderType() : bodyType(),
                (pose, c) -> {
                    QuadInstance qi = new QuadInstance();
                    qi.setColor(ghost ? PhaseLook.ownTint(COLOR_WHITE) : COLOR_WHITE);
                    qi.setLightCoords(packedLight);
                    qi.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                    for (BakedQuad quad : model.getAll()) {
                        c.putBakedQuad(pose, quad, qi);
                    }
                });
    }

    /**
     * Submits the local player's own arm where the glove body stands, for raw
     * goo held in first person, where vanilla draws no arm under a held item:
     * the skin's arm and sleeve, its hand end at the glove's fingers and its
     * width filling the glove body's, so the palm blob rests on the palm as it
     * does on the glove. In third person the body's own arm already holds it.
     * decision raw-goo-items-work-bare-handed-for-the-held-type
     *
     * @param data          the held goo's render data
     * @param poseStack     the pose stack, at the item's model
     * @param nodeCollector the render node collector
     * @param packedLight   packed light value
     */
    private static void submitBareArm(@Nullable GloveData data, PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                      int packedLight) {
        LocalPlayer player = data == null ? null : bareArmHolder(data);
        if (player == null) {
            return;
        }
        var skin = player.getSkin();
        GloveArmLayer.BareArm arm = GloveArmLayer.bareArm(data.handArm(), skin.model() == PlayerModelType.SLIM);
        // phased-things-draw-as-a-ghostly-image: a phased player's own bare arm draws under the phase fade
        boolean ghost = PhasedHands.ghosting();
        Identifier texture = skin.body().texturePath();
        RenderType type = bareArmType(texture, ghost);
        int tint = ghost ? PhaseLook.ownTint(COLOR_WHITE) : COLOR_WHITE;
        poseStack.pushPose();
        arm.standInGloveBody(poseStack);
        nodeCollector.submitModelPart(arm.arm(), poseStack, type, packedLight, OverlayTexture.NO_OVERLAY, null, tint);
        nodeCollector.submitModelPart(arm.sleeve(), poseStack, type, packedLight, OverlayTexture.NO_OVERLAY, null,
                tint);
        poseStack.popPose();
    }

    /**
     * The render type the bare arm submits on: cutout on the skin, opaque, so
     * the hand pass draws it with the solid geometry before any translucent
     * face, as the glove body does; on a translucent type the lifted blob,
     * beating between two sizes, sorted ahead of the sleeve on some frames and
     * hid it (decision diagnose-and-correct-the-palm-core-cull). A phased arm
     * keeps the phase fade.
     *
     * @param skin  the skin's texture
     * @param ghost whether the arm draws under the phase fade
     * @return the render type
     */
    static RenderType bareArmType(Identifier skin, boolean ghost) {
        return ghost ? PhaseLook.bodyType(skin) : GooSubmitter.cutoutOn(skin);
    }

    /**
     * The local player whose bare arm held raw goo draws on: only before the
     * eyes in first person, and in no portal view or body copy.
     *
     * @param data the held goo's render data
     * @return the local player, or null where no bare arm draws
     */
    private static @Nullable LocalPlayer bareArmHolder(GloveData data) {
        if (!data.heldInView() || PortalView.drawing() || RoomBodyCopyRenderer.drawingCopies()) {
            return null;
        }
        return Minecraft.getInstance().player;
    }

    /**
     * The render type the glove body submits on: cutout on the block atlas,
     * opaque, so the hand pass draws it before any translucent face
     * (decision diagnose-and-correct-the-palm-core-cull).
     *
     * @return entityCutout on the block atlas
     */
    static RenderType bodyType() {
        return GooSubmitter.cutoutOnBlockAtlas();
    }

    /**
     * The render type the palm blob's core submits on, ahead of its shell: the translucent goo type.
     * slime-core-draws-translucent-at-the-shells-opacity
     *
     * @return entityTranslucent on the block atlas
     */
    static RenderType coreType() {
        return GooSubmitter.renderType();
    }

    /**
     * Draws the held goo in the palm as the charge blob, a pulsing
     * translucent core inside a translucent tinted shell, both fullbright and pressed
     * flat, resting on the fingers with its back in the hand. A charge swells
     * both layers from that floor and back, so the blob grows up and out of
     * the palm. First person, another player's hand and the inventory slot
     * all draw the palm blob here.
     * decision palm-blob-draws-as-the-charge-blob
     * decision charge-swells-the-palm-blob
     * palm-blob-rests-pressed-and-stands-into-the-cube
     *
     * @param poseStack     the pose stack for rendering
     * @param nodeCollector the render node collector
     * @param type          the goo type
     * @param blobScale     the blob's size against its rest size
     */
    private static void submitHeldGoo(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                      ResourceKey<GooTypeDefinition> type, float blobScale) {
        BlobShape shape = palmShape(blobScale);
        Vector3f center = palmCenter(shape);
        captureGooCenter(poseStack, center.x(), center.y(), center.z());
        submitBlob(poseStack, nodeCollector, type, center, shape, STANDING_ON_THE_PALM);
    }

    /**
     * The palm blob's shape at a size: pressed flat on the palm, a charge
     * swelling its width, depth and height alike.
     * palm-blob-rests-pressed-and-stands-into-the-cube
     * decision charge-swells-the-palm-blob
     *
     * @param blobScale the blob's size against its rest size
     * @return the shape against the rest cube
     */
    private static BlobShape palmShape(float blobScale) {
        return PalmBlobHop.pressed().scaled(blobScale);
    }

    /**
     * Where the palm blob's center sits in the model for its shape: its
     * bottom on the palm's face, just clear of it, and its edge against the
     * fingers, so it lies spread over the palm and grows up off it, never
     * into the hand.
     * palm-blob-rests-pressed-and-stands-into-the-cube
     *
     * @param shape the palm blob's shape
     * @return the center in block coords
     */
    /**
     * Where the resting palm blob's center sits in the glove's model, the
     * point a third-person caster's drawn palm is read at.
     * decision third-person-blob-stands-above-the-drawn-palm
     *
     * @return the center in block coords
     */
    public static Vector3f restingPalmCenter() {
        return palmCenter(palmShape(REST_SCALE));
    }

    private static Vector3f palmCenter(BlobShape shape) {
        return new Vector3f(GOO_CX_PX / BLOCK_PIXELS, (PALM_FLOOR_PX + SHELL_HW_PX * shape.depth()) / BLOCK_PIXELS,
                (PALM_FACE_Z_PX - PALM_CLEARANCE_PX - SHELL_HW_PX * shape.height()) / BLOCK_PIXELS);
    }

    /**
     * Submits the charge-style blob, its core in its shell, about a point of
     * the glove's model, turned with the glove.
     * decision palm-blob-draws-as-the-charge-blob
     *
     * @param poseStack     the pose stack for rendering
     * @param nodeCollector the render node collector
     * @param type          the goo type
     * @param center        the blob's center in the model, in block coords
     * @param shape         the blob's box against the palm blob's rest cube
     * @param turn          the blob's turn in the model
     */
    private static void submitBlob(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                   ResourceKey<GooTypeDefinition> type, Vector3fc center, BlobShape shape,
                                   Quaternionfc turn) {
        float gameTime = gameTime();
        poseStack.pushPose();
        poseStack.translate(center.x(), center.y(), center.z());
        poseStack.rotate(turn);
        nodeCollector.submitCustomGeometry(poseStack, coreType(),
                (pose, c) -> GooFlightRenderer.emitCore(pose, c, type, gameTime, shape));
        nodeCollector.submitCustomGeometry(poseStack, GooSubmitter.renderType(),
                (pose, c) -> GooFlightRenderer.emitShell(pose, c, type, shape));
        poseStack.popPose();
    }

    /**
     * Submits the local first-person player's lifted blob in the hand's pass,
     * so it draws over the glove and turns with it: from the palm blob's own
     * center, size and pressed shape it hops, its bottom on the palm as it
     * stands up, then eases toward the spray source as the hand's pass shows
     * it, growing to the lifted size and settling into the cube.
     * palm-blob-lifts-as-the-spray-source
     * palm-blob-rests-pressed-and-stands-into-the-cube
     * every-lift-begins-with-a-hop
     *
     * @param poseStack     the pose stack, at the glove's model
     * @param nodeCollector the render node collector
     * @param type          the goo type
     * @param lift          the local player's lift
     */
    private static void submitLiftedGoo(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                        ResourceKey<GooTypeDefinition> type, LiftedPalmBlob.HandLift lift) {
        Matrix4f toHandPass = new Matrix4f(poseStack.last().pose());
        Quaternionf turn = liftedTurn(toHandPass, FirstPersonSwing.unswung(toHandPass), lift);
        LiftedPlace place = liftedPlace(toHandPass, lift);
        if (lift.javelin() < 1f) {
            BlobShape shape = lift.shape().scaled(1f - lift.javelin());
            submitBlob(poseStack, nodeCollector, type, place.inModel(), shape, turn);
            float halfEdge = SlimyFoot.halfEdgeOf(shape);
            SlimyFoot.Spine spine = SlimyFoot.inTheHand(toHandPass, turn, place.inHand(), lift.oreInHand(), halfEdge,
                    SlimyFoot.localBendAt(gameTime()));
            // slimy-foot-grows-out-while-held-and-retracts-on-release
            submitFoot(poseStack, nodeCollector, type, place.inModel(), turn,
                    spine == null ? null : spine.reaching(lift.footReach()), halfEdge);
        }
        if (lift.javelin() > 0f && lift.facing() != null) {
            submitJavelin(poseStack, nodeCollector, type, place.inModel(), turn,
                    lookInTheBlob(toHandPass, turn, lift.facing()), lift);
        }
        submitBlobWisps(poseStack, nodeCollector, place.inHand());
    }

    /**
     * Submits the slimy foot a lifted blob reaches toward a sensed ore, about
     * the blob's center and in its turn: nothing with no spine.
     * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
     *
     * @param poseStack     the pose stack, at the glove's model
     * @param nodeCollector the render node collector
     * @param type          the goo type
     * @param center        the blob's center in the model, in block coords
     * @param turn          the blob's turn in the model
     * @param spine         the foot's spine in the blob's axes, or null for none
     * @param halfEdge      the blob's greatest half edge in the model
     */
    private static void submitFoot(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                   ResourceKey<GooTypeDefinition> type, Vector3fc center, Quaternionfc turn,
                                   SlimyFoot.@Nullable Spine spine, float halfEdge) {
        if (spine == null) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(center.x(), center.y(), center.z());
        poseStack.rotate(turn);
        nodeCollector.submitCustomGeometry(poseStack, GooSubmitter.renderType(),
                (pose, c) -> SlimyFoot.emit(pose, c, type, spine, halfEdge));
        poseStack.popPose();
    }

    /**
     * Submits the travel form a lifted blob becomes in the hand, Dart's
     * javelin, about the blob's center and pointed along the look.
     * shriek-bloom-portal-mitosis-and-dart-still-throw-a-blob
     *
     * @param poseStack     the pose stack, at the glove's model
     * @param nodeCollector the render node collector
     * @param type          the goo type
     * @param center        the blob's center in the model, in block coords
     * @param turn          the blob's turn in the model
     * @param along         the look, in the blob's own axes
     * @param lift          the local player's lift
     */
    private static void submitJavelin(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                      ResourceKey<GooTypeDefinition> type, Vector3fc center, Quaternionfc turn,
                                      Vec3 along, LiftedPalmBlob.HandLift lift) {
        poseStack.pushPose();
        poseStack.translate(center.x(), center.y(), center.z());
        poseStack.rotate(turn);
        nodeCollector.submitCustomGeometry(poseStack, GooSubmitter.renderType(),
                (pose, c) -> GooFlightRenderer.emitTravelForm(pose, c, type, lift.form(), along, lift.javelin()));
        poseStack.popPose();
    }

    /**
     * The look in a lifted blob's own axes: the facing's front carried out of
     * the hand pass's world axes into the glove's model, then out of the
     * blob's turn there.
     *
     * @param toHandPass the glove's model onto the hand pass's camera-relative world axes
     * @param turn       the blob's turn in the model
     * @param facing     the turn facing the look, in the hand pass's world axes
     * @return the look, in the blob's axes
     */
    static Vec3 lookInTheBlob(Matrix4fc toHandPass, Quaternionfc turn, Quaternionfc facing) {
        Vector3f look = facing.transform(new Vector3f(0f, 0f, 1f));
        Quaternionf modelInHand = toHandPass.getUnnormalizedRotation(new Quaternionf()).normalize();
        Vector3f inModel = modelInHand.conjugate().transform(look);
        return new Vec3(new Quaternionf(turn).conjugate().transform(inModel));
    }

    /**
     * Where the lifted blob stands: in the glove's model, where it submits,
     * and in the hand pass's camera-relative world axes, where its wisps gather.
     *
     * @param inModel the blob's center in the glove's model, in block coords
     * @param inHand  the blob's center in the hand pass's camera-relative world axes
     */
    record LiftedPlace(Vector3fc inModel, Vector3fc inHand) {
    }

    /**
     * Where the local first-person blob stands as it lifts: from the palm
     * blob's own center, standing up off the palm, toward the spray source as
     * the hand's pass shows it.
     *
     * @param toHandPass the glove's model onto the hand pass's camera-relative world axes
     * @param lift       the local player's lift
     * @return the blob's place in the model and in the hand pass
     */
    static LiftedPlace liftedPlace(Matrix4fc toHandPass, LiftedPalmBlob.HandLift lift) {
        Vector3f standing = palmCenter(palmShape(REST_SCALE)).add(0f, 0f, -lift.stand() * SHELL_HW_PX / BLOCK_PIXELS);
        Vector3f palm = toHandPass.transformPosition(standing, new Vector3f());
        Vector3f lifted = palm.lerp(lift.sourceInHand().toVector3f(), lift.share());
        // the model point takes its own vector: transformPosition rewrites its argument, and the wisps need the hand's
        return new LiftedPlace(new Matrix4f(toHandPass).invert().transformPosition(lifted, new Vector3f()), lifted);
    }

    /**
     * Submits the wisps a Blast charge draws in to the local first-person
     * blob, beside it in the hand's pass, so they depth test against it rather
     * than landing behind it as the level's would.
     * decision blast-charge-pulls-green-motes-into-the-shell-and-the-blob
     *
     * @param poseStack     the pose stack, its output the hand pass's camera-relative world axes
     * @param nodeCollector the render node collector
     * @param blob          the blob's center in the hand pass's camera-relative world axes
     */
    private static void submitBlobWisps(PoseStack poseStack, SubmitNodeCollector nodeCollector, Vector3fc blob) {
        for (ChargeMotes.HandWisp wisp : ChargeMotes.blobWispsInTheHandPass(gameTime())) {
            poseStack.pushPose();
            poseStack.last().pose().translation(blob.x() + (float) wisp.offset().x, blob.y() + (float) wisp.offset().y,
                    blob.z() + (float) wisp.offset().z);
            nodeCollector.submitCustomGeometry(poseStack, GooRenderTypes.GLOW_SHELL_TYPE,
                    (pose, c) -> ChargeMotes.emitWisp(pose, c, wisp.haloHalf(), wisp.share()));
            poseStack.popPose();
        }
    }

    /**
     * The turn a lifted blob draws in, in the glove's model: standing on the
     * palm and turned with the glove as it stands unswung, easing out of
     * vanilla's swing as it leaves the palm, or, for a lift facing the look, easing
     * as it leaves the palm onto the look's square, the glove's own turn
     * undone. A cube looks the same a quarter turn round any axis, so of the
     * cube's turns squared to the look it eases onto the one nearest its turn
     * on the palm, and never spins round to the look's own.
     * knives-blob-floats-ahead-of-the-hand-and-spews-the-knives: facing forward with the look, not the hand
     * operator ruling 2026-11-14: no spin as the blob leaves the palm for its charge
     *
     * @param toHandPass         the glove's model onto the hand pass's camera-relative world axes
     * @param unswungToHandPass  the same had vanilla's swing not turned the hand
     * @param lift               the local player's lift
     * @return the turn, in the glove's model
     */
    static Quaternionf liftedTurn(Matrix4fc toHandPass, Matrix4fc unswungToHandPass, LiftedPalmBlob.HandLift lift) {
        Quaternionf gloveTurnUndone = toHandPass.getUnnormalizedRotation(new Quaternionf()).conjugate();
        if (lift.facing() == null) {
            // blob-holds-its-angle-through-a-throws-swing
            Quaternionf unswungStanding = gloveTurnUndone.mul(unswungToHandPass.getUnnormalizedRotation(
                    new Quaternionf())).mul(STANDING_ON_THE_PALM);
            return new Quaternionf(STANDING_ON_THE_PALM).slerp(unswungStanding, lift.share());
        }
        Quaternionf facingInTheModel = gloveTurnUndone.mul(lift.facing());
        return new Quaternionf(STANDING_ON_THE_PALM).slerp(nearestSquaring(facingInTheModel, STANDING_ON_THE_PALM),
                lift.share());
    }

    /**
     * Of the cube's turns squared to a facing, the one nearest a turn.
     *
     * @param facing the facing a cube squares to
     * @param near   the turn to stay nearest
     * @return the facing turned by the cube's quarter-turn symmetry nearest the turn
     */
    static Quaternionf nearestSquaring(Quaternionfc facing, Quaternionfc near) {
        Quaternionf nearest = new Quaternionf(facing);
        float closest = Math.abs(nearest.dot(new Quaternionf(near)));
        for (Quaternionfc symmetry : CUBE_SYMMETRIES) {
            Quaternionf squared = new Quaternionf(facing).mul(symmetry);
            float closeness = Math.abs(squared.dot(new Quaternionf(near)));
            if (closeness > closest) {
                closest = closeness;
                nearest = squared;
            }
        }
        return nearest;
    }

    /**
     * The 24 turns that carry a cube onto itself: each of its six faces
     * turned up, at each of four quarter turns about the up.
     *
     * @return the turns
     */
    private static List<Quaternionfc> cubeSymmetries() {
        List<Quaternionf> faceUp = List.of(new Quaternionf(), new Quaternionf().rotationX(HALF_TURN),
                new Quaternionf().rotationX(QUARTER_TURN), new Quaternionf().rotationX(-QUARTER_TURN),
                new Quaternionf().rotationZ(QUARTER_TURN), new Quaternionf().rotationZ(-QUARTER_TURN));
        List<Quaternionfc> symmetries = new ArrayList<>();
        for (Quaternionf up : faceUp) {
            for (int turns = 0; turns < QUARTER_TURNS_IN_A_TURN; turns++) {
                symmetries.add(new Quaternionf(up).rotateY(turns * QUARTER_TURN));
            }
        }
        return List.copyOf(symmetries);
    }

    /**
     * The level's game time with the frame's partial tick, zero with no
     * level so the inventory slot still draws the blob.
     *
     * @return the game time in ticks
     */
    static float gameTime() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0f
                : mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    /**
     * Submits the light breathing around the held goo while a glow channel
     * holds, in the hand's own pass so the glove never hides it. A glove drawn
     * in the level queues it for the shared path instead, which draws it after
     * the clouds (operator ruling 2026-11-18).
     * operator ruling 2026-10-10: a light glow around the hand marks a held glow channel
     *
     * @param poseStack     the pose stack for rendering
     * @param nodeCollector the render node collector
     * @param strength      how strongly it glows, zero for no glow
     */
    private static void submitChannelGlow(PoseStack poseStack, SubmitNodeCollector nodeCollector, float strength) {
        if (strength <= 0f) {
            return;
        }
        float time = gameTime();
        Vector3f center = palmCenter(palmShape(REST_SCALE));
        poseStack.pushPose();
        poseStack.translate(center.x(), center.y(), center.z());
        SubmitNodeCollector.CustomGeometryRenderer shells =
                (pose, c) -> GloveGlow.emitShells(pose, c, SHELL_HW_PX / BLOCK_PIXELS, strength, time);
        Vec3 camera = TranslucentVisualPath.submittingLevelCamera();
        if (camera == null) {
            // The hand's pass and the GUI draw after the clouds already, over the frame.
            nodeCollector.submitCustomGeometry(poseStack, GooRenderTypes.GLOW_SHELL_TYPE, shells);
        } else {
            Vector3f fromCamera = poseStack.last().pose().transformPosition(new Vector3f());
            QUEUED.queue(poseStack.last().copy(), camera.add(fromCamera.x(), fromCamera.y(), fromCamera.z()),
                    GooRenderTypes.GLOW_SHELL_TYPE, shells);
        }
        poseStack.popPose();
    }

    /**
     * Hands the shared path one draw for each held glow channel's light a
     * glove drawn in the level queued this frame, on a body in third person,
     * in a portal's view or on a Zone room's copy, each sorted by the
     * camera's distance to the light's center, then empties the queue. The
     * first-person hand and the GUI draw theirs as before.
     * decision diagnose-and-correct-translucent-goo-visuals-that-depth-sort-wrong
     * decision translucent-goo-visuals-draw-through-one-checked-sorting-path
     *
     * @param frame the frame being drawn
     * @param draws where each light's draw goes
     */
    public static void collect(LevelFrame frame, Consumer<SortedDraw> draws) {
        QUEUED.drain(frame, draws);
    }

    /**
     * Transforms the goo center through the current PoseStack to get
     * camera-relative coordinates and stores them for the arc renderer.
     *
     * @param poseStack the pose stack for rendering
     * @param cx        the center X in block coords
     * @param cy        the center Y in block coords
     * @param cz        the center Z in block coords
     */
    static void captureGooCenter(PoseStack poseStack,
                                          float cx, float cy, float cz) {
        // portals-link-by-looking-through-portal-vision: a glove drawn on the player's body in a view through a
        // portal stands where that view's camera sees it, not before the player's eyes, so it leaves the aim line's
        // hand where the first-person glove put it.
        // decision room-tiles-to-render-distance-held-to-the-picture: so does a glove on the player's copy in an
        // Zone room's copies, which stands a room's width or more away
        if (PortalView.drawing() || RoomBodyCopyRenderer.drawingCopies()) {
            return;
        }
        Vector4f pos = new Vector4f(cx, cy, cz, 1.0f);
        poseStack.last().pose().transform(pos);
        Vec3 raw = new Vec3(pos.x(), pos.y(), pos.z());
        gooCenterCamRel = raw;
        Vec3 prev = smoothedGooCenter;
        smoothedGooCenter = prev == null ? raw : prev.lerp(raw, ARC_SMOOTH_FACTOR);
    }

    /**
     * Extracts the selected goo type from the glove item stack.
     *
     * @param stack the glove item stack
     * @return render data, or null if the item is not a glove
     */
    @Override
    public @Nullable GloveData extractArgument(ItemStack stack) {
        if (stack.getItem() instanceof GooItem) {
            return heldGooOf(stack);
        }
        if (!(stack.getItem() instanceof GooGloveItem)) {
            return null;
        }
        ResourceKey<GooTypeDefinition> type = GooGloveItem.getSelectedType(stack);
        // Suppress the held goo visual when the player has no goo of that type
        if (type != null && !GloveUseTracker.isSelectedTypeAvailable()) {
            type = null;
        }
        int caster = HeldBlades.casterOfStack(stack);
        return new GloveData(stack.getItem(), type, channelGlowOf(type, stack), restingBlobScaleOf(stack, caster),
                // palm-blob-lifts-as-the-spray-source
                type != null && LiftedPalmBlob.liftedFrom(stack), LiftedPalmBlob.heldInView(stack), HumanoidArm.RIGHT,
                HeldBlades.formedInStack(stack), caster);
    }

    /**
     * The palm blob's size against its rest size: its fill's, swelling back in from nothing as a dismissed shotel's
     * bone arrives.
     * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
     *
     * @param stack  the caster stack
     * @param caster the entity id of the player casting from it, or {@link HeldBlades#NO_CASTER}
     * @return the share of the rest size
     */
    private static float restingBlobScaleOf(ItemStack stack, int caster) {
        return LiftedPalmBlob.restingShareOf(stack) * ShotelScatters.palmSwellOf(caster);
    }

    /**
     * The render data of raw goo held in a hand: its own type always shows
     * on the palm, lifted while a cast held from it stands.
     * decision raw-goo-items-work-bare-handed-for-the-held-type
     *
     * @param stack the raw goo stack
     * @return the render data, its type null for a stack carrying none
     */
    private static GloveData heldGooOf(ItemStack stack) {
        ResourceKey<GooTypeDefinition> type = GooStacks.keyOf(stack);
        LocalPlayer player = Minecraft.getInstance().player;
        HumanoidArm handArm = HumanoidArm.RIGHT;
        if (player != null) {
            handArm = GooCasters.drawnInMainHand(player, stack) ? player.getMainArm() : player.getMainArm().getOpposite();
        }
        int caster = HeldBlades.casterOfStack(stack);
        return new GloveData(stack.getItem(), type, channelGlowOf(type, stack), restingBlobScaleOf(stack, caster),
                type != null && LiftedPalmBlob.liftedFrom(stack), LiftedPalmBlob.heldInView(stack), handArm,
                HeldBlades.formedInStack(stack), caster);
    }

    /**
     * How strongly the light around a glove's goo glows: by the held glow
     * channel's fade for glow goo, none for any other.
     *
     * @param type  the goo shown in the glove, or null for none
     * @param stack the glove
     * @return the strength, zero to one
     */
    private static float channelGlowOf(@Nullable ResourceKey<GooTypeDefinition> type, ItemStack stack) {
        return type == GooTypes.GLOW ? GloveGlow.strengthFor(stack) : 0f;
    }

    /**
     * Renders the glove body and optional held goo overlay.
     *
     * @param data          extracted glove data (may be null)
     * @param poseStack     the current pose stack
     * @param nodeCollector the render node collector
     * @param packedLight   packed light value
     * @param packedOverlay packed overlay value
     * @param hasFoil       whether the item has enchantment foil
     * @param outlineColor  outline color for selected items
     */
    @Override
    public void submit(@Nullable GloveData data,
                       PoseStack poseStack, SubmitNodeCollector nodeCollector,
                       int packedLight, int packedOverlay, boolean hasFoil, int outlineColor) {
        poseStack.pushPose();
        if (bladed) {
            submitGripping(data, poseStack, nodeCollector, packedLight, firstPerson);
            poseStack.popPose();
            return;
        }

        submitHand(data, poseStack, nodeCollector, packedLight);

        if (data != null && data.selectedType() != null) {
            submitPalm(data, poseStack, nodeCollector);
        }

        poseStack.popPose();
    }

    // The glove body, or the bare arm under held raw goo.
    private static void submitHand(@Nullable GloveData data, PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                   int packedLight) {
        Item gloveItem = data != null ? data.item() : GooItems.GOO_GLOVE.get();
        if (gloveItem instanceof GooItem) {
            submitBareArm(data, poseStack, nodeCollector, packedLight);
        } else {
            submitGloveBody(poseStack, nodeCollector, packedLight, gloveItem);
        }
    }

    /**
     * Submits the hand gripping Blade's shotel, under a held sword's transforms: the glove, or the bare arm under
     * raw goo, turned from its palm-up casting pose to close round the grip, and the operator's bone_shotel sprite
     * in the grip at full size, drawn from its handle up to the growth front as far as the hold has formed it and
     * whole once it latches. The goo the palm held is the shotel now, so no palm blob draws.
     * decision blade-forms-a-bone-shotel-in-hand
     * decision blade-shotel-grows-diagonally-out-of-its-handle
     *
     * @param data          the held caster's render data
     * @param poseStack     the pose stack, at the item's model under the held sword's transforms
     * @param nodeCollector the render node collector
     * @param packedLight   packed light value
     * @param firstPerson   whether the hand draws in first person
     */
    private static void submitGripping(@Nullable GloveData data, PoseStack poseStack,
                                       SubmitNodeCollector nodeCollector, int packedLight, boolean firstPerson) {
        poseStack.pushPose();
        ShotelGrip.turnTheHandOntoTheGrip(poseStack, firstPerson);
        submitHand(data, poseStack, nodeCollector, packedLight);
        poseStack.popPose();
        float formed = data == null ? 1f : data.shotelFormed();
        if (formed <= 0f) {
            return;
        }
        QuadCollection shotel = GloveBodyModels.shotel();
        if (shotel.getAll().isEmpty()) {
            return;
        }
        poseStack.pushPose();
        ShotelGrip.turnTheHookForward(poseStack);
        if (data != null) {
            recordTheDrawnShotel(data, poseStack, firstPerson);
        }
        // blade-shotel-grows-diagonally-out-of-its-handle: pixel by pixel through connected bone, handle first
        boolean[][] shown = formed >= 1f ? null
                : ShotelPixels.shownOf(shotel.getAll().getFirst().materialInfo().sprite().contents(), formed);
        nodeCollector.submitCustomGeometry(poseStack,
                shotel.getAll().getFirst().materialInfo().itemRenderType(), (pose, c) -> {
                    QuadInstance qi = new QuadInstance();
                    qi.setColor(COLOR_WHITE);
                    qi.setLightCoords(packedLight);
                    qi.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                    for (BakedQuad quad : shotel.getAll()) {
                        if (shown == null) {
                            c.putBakedQuad(pose, quad, qi);
                        } else {
                            ShotelPixels.drawShownPart(pose, c, quad, shown, packedLight);
                        }
                    }
                });
        poseStack.popPose();
    }

    /**
     * Records where a caster's shotel draws this frame in the world, which its dismissal scatters bone along: out of
     * the hand's pass for the local player's shotel before the eyes, and off the level's camera otherwise. A shotel
     * drawn in a portal's view or on a Zone room's copy stands away from its caster, so it records none.
     * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
     *
     * @param data        the held caster's render data
     * @param poseStack   the pose stack, at the shotel's own model
     * @param firstPerson whether the hand draws in first person
     */
    private static void recordTheDrawnShotel(GloveData data, PoseStack poseStack, boolean firstPerson) {
        if (data.caster() == HeldBlades.NO_CASTER || PortalView.drawing() || RoomBodyCopyRenderer.drawingCopies()) {
            return;
        }
        Vec3 grip = new Vec3(ShotelGrip.drawnAt(poseStack, ShotelGrip.GRIP));
        Vec3 tip = new Vec3(ShotelGrip.drawnAt(poseStack, ShotelGrip.TIP));
        if (firstPerson && data.heldInView()) {
            ShotelScatters.recordDrawnInTheHandPass(data.caster(), grip, tip);
            return;
        }
        Vec3 camera = TranslucentVisualPath.submittingLevelCamera();
        if (camera != null) {
            ShotelScatters.recordDrawn(data.caster(), camera.add(grip), camera.add(tip));
        }
    }

    /**
     * Submits the palm's goo and its glow, or, while the palm blob stands
     * lifted at the spray source, only the palm's place for the aim line.
     * palm-blob-lifts-as-the-spray-source
     * decision charge-swells-the-palm-blob
     *
     * @param data          extracted glove data with a goo type selected
     * @param poseStack     the current pose stack
     * @param nodeCollector the render node collector
     */
    private static void submitPalm(GloveData data, PoseStack poseStack, SubmitNodeCollector nodeCollector) {
        boolean beforeTheEyes = data.heldInView() && !PortalView.drawing() && !RoomBodyCopyRenderer.drawingCopies();
        Vector3f palm = palmCenter(palmShape(REST_SCALE));
        if (beforeTheEyes) {
            // palm-blob-lifts-as-the-spray-source: the lifted blob stands straight above where this palm rests
            SpraySource.recordRestingPalm(poseStack.last().pose(), palm);
            // knives-hover-above-the-blob-cube-over-the-hand: the stack draws in this pass, with the blob it hovers over
            StackInHand.submit(poseStack, nodeCollector);
        }
        if (data.palmLifted()) {
            captureGooCenter(poseStack, palm.x(), palm.y(), palm.z());
            if (beforeTheEyes) {
                LiftedPalmBlob.liftHeldInView().ifPresent(lift -> submitLiftedGoo(poseStack, nodeCollector,
                        data.selectedType(), lift));
            }
            return;
        }
        submitHeldGoo(poseStack, nodeCollector, data.selectedType(), data.blobScale());
        submitChannelGlow(poseStack, nodeCollector, data.channelGlow());
    }

    /**
     * Reports the geometric extents of the glove for GUI rendering.
     * Covers the full glove volume including cuff and finger plate.
     *
     * @param output consumer for extent corner vertices
     */
    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(EXTENT_MIN_X_PX / BLOCK_PIXELS, EXTENT_MIN_Y_PX / BLOCK_PIXELS, EXTENT_MIN_Z_PX / BLOCK_PIXELS));
        output.accept(new Vector3f(EXTENT_MAX_X_PX / BLOCK_PIXELS, EXTENT_MAX_Y_PX / BLOCK_PIXELS, EXTENT_MAX_Z_PX / BLOCK_PIXELS));
    }

    /**
     * Extracted render data from the glove item stack.
     *
     * @param item         the glove item instance (determines tier/body model)
     * @param selectedType the selected goo type, or null if none selected
     * @param channelGlow  how strongly the light around the held goo glows while a glow channel holds, zero to one
     * @param blobScale    the palm blob's size against its rest size
     * @param palmLifted   whether the palm blob stands lifted at the holder's spray source, leaving the palm none
     * @param heldInView   whether the local player holds this glove before the eyes in first person, so the
     *                     hand's pass draws its lifted blob
     * @param handArm      the arm whose hand holds the stack before the eyes, which held raw goo draws bare
     * @param shotelFormed how far Blade's shotel has formed in the stack's grip, 0 none to 1 whole
     * @param caster       the entity id of the player casting from the stack, or {@link HeldBlades#NO_CASTER}
     */
    public record GloveData(Item item, @Nullable ResourceKey<GooTypeDefinition> selectedType, float channelGlow,
                            float blobScale, boolean palmLifted, boolean heldInView, HumanoidArm handArm,
                            float shotelFormed, int caster) {

        /**
         * Render data for a stack forming no shotel.
         *
         * @param item         the glove item instance
         * @param selectedType the selected goo type, or null if none selected
         * @param channelGlow  how strongly the light around the held goo glows
         * @param blobScale    the palm blob's size against its rest size
         * @param palmLifted   whether the palm blob stands lifted
         * @param heldInView   whether the local player holds this glove before the eyes in first person
         * @param handArm      the arm whose hand holds the stack before the eyes
         */
        public GloveData(Item item, @Nullable ResourceKey<GooTypeDefinition> selectedType, float channelGlow,
                         float blobScale, boolean palmLifted, boolean heldInView, HumanoidArm handArm) {
            this(item, selectedType, channelGlow, blobScale, palmLifted, heldInView, handArm, 0f, HeldBlades.NO_CASTER);
        }

        /**
         * Render data for a stack held in the right hand.
         *
         * @param item         the glove item instance
         * @param selectedType the selected goo type, or null if none selected
         * @param channelGlow  how strongly the light around the held goo glows
         * @param blobScale    the palm blob's size against its rest size
         * @param palmLifted   whether the palm blob stands lifted
         * @param heldInView   whether the local player holds this glove before the eyes in first person
         */
        public GloveData(Item item, @Nullable ResourceKey<GooTypeDefinition> selectedType, float channelGlow,
                         float blobScale, boolean palmLifted, boolean heldInView) {
            this(item, selectedType, channelGlow, blobScale, palmLifted, heldInView, HumanoidArm.RIGHT);
        }
    }


    /**
     * Unbaked factory for the glove special renderer. Registered as
     * "goo:glove_goo" in the special model renderer registry; "bladed" true
     * draws the hand gripping Blade's shotel, and "first_person" true grips it
     * with the forearm leaving the frame.
     *
     * @param bladed      whether the hand grips Blade's shotel
     * @param firstPerson whether the gripping hand draws in first person
     */
    public record Unbaked(boolean bladed, boolean firstPerson) implements SpecialModelRenderer.Unbaked<GloveData> {

        /**
         * Codec for data-driven item model deserialization.
         */
        public static final MapCodec<GloveSpecialRenderer.Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(Codec.BOOL.optionalFieldOf("bladed", false)
                        .forGetter(GloveSpecialRenderer.Unbaked::bladed), Codec.BOOL.optionalFieldOf("first_person",
                        false).forGetter(GloveSpecialRenderer.Unbaked::firstPerson)).apply(instance,
                        GloveSpecialRenderer.Unbaked::new));

        @Override
        public MapCodec<GloveSpecialRenderer.Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public SpecialModelRenderer<GloveData> bake(SpecialModelRenderer.BakingContext context) {
            return new GloveSpecialRenderer(bladed, firstPerson);
        }
    }
}
