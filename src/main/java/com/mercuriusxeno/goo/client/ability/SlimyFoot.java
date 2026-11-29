package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.program.DetectOreStep;
import com.mercuriusxeno.goo.client.throwing.BlobShape;
import com.mercuriusxeno.goo.client.throwing.GooFlightRenderer;
import com.mercuriusxeno.goo.network.OreSensePayload;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import java.util.Optional;

/**
 * The slimy foot the lifted palm blob reaches out of its cuboid toward the
 * nearest ore a held Glimmer or Magnet sensed: a row of goo cubes of the
 * blob's own type, shrinking from the blob to the foot's tip, drawn for the
 * local player in the hand's pass and in the level alike, and nothing while
 * no ore is sensed.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-senses-ore-out-to-thirty-two-blocks
 */
public final class SlimyFoot {

    /** Ticks a sense the server sent stays fresh: two of its senses, so one late arrival keeps the foot out. */
    static final int FRESH_TICKS = DetectOreStep.SENSE_EVERY * 2;
    /** How far the foot's tip reaches from the blob's center, in the blob's greatest half edges: out past its face. */
    static final float REACH_IN_HALF_EDGES = 2.2f;
    /** The cubes the foot is drawn as, from the one leaving the blob to the one at its tip. */
    private static final int SEGMENTS = 4;
    /** The foot's cube edge where it leaves the blob, against the blob's greatest half edge. */
    private static final float ROOT_EDGE = 0.9f;
    /** The foot's cube edge at its tip, against the blob's greatest half edge. */
    private static final float TIP_EDGE = 0.36f;
    /** A direction shorter than this, squared, points nowhere. */
    private static final float NO_LENGTH = 1e-12f;

    /** The ore the local player's hold last sensed, or null where it sensed none. */
    private static volatile @Nullable BlockPos sensed;
    /** The game time that sense arrived. */
    private static volatile long sensedAt;

    private SlimyFoot() {
    }

    /**
     * Takes the ore the local player's held sense found.
     *
     * @param gameTime the level's game time the sense arrived
     * @param nearest  the nearest ore, empty where none stands in reach
     */
    static void sensed(long gameTime, Optional<BlockPos> nearest) {
        sensed = nearest.orElse(null);
        sensedAt = gameTime;
    }

    /**
     * Handles a sense the server sent, on the client thread.
     *
     * @param payload the sense
     * @param context the network context
     */
    public static void onPayload(OreSensePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                sensed(mc.level.getGameTime(), payload.nearest());
            }
        });
    }

    /**
     * The ore the local player's foot reaches toward at a moment: the
     * center of the ore block last sensed, while that sense is fresh.
     *
     * @param now the game time, with the frame's partial tick
     * @return the ore's center, or null where no fresh sense found one
     */
    static @Nullable Vec3 oreSensedAt(double now) {
        BlockPos ore = sensed;
        return ore == null || now - sensedAt > FRESH_TICKS ? null : Vec3.atCenterOf(ore);
    }

    /** Forgets the sensed ore, as a disconnect does. */
    public static void forget() {
        sensed = null;
    }

    /**
     * A blob's greatest half edge at its shape, a flight shell's.
     *
     * @param shape the blob's box against a flight's cube
     * @return the half edge, in blocks of the space the blob draws in
     */
    public static float halfEdgeOf(BlobShape shape) {
        return GooFlightRenderer.SHELL_HW * Math.max(shape.width(), Math.max(shape.depth(), shape.height()));
    }

    /**
     * The foot's tip in a blob's own axes as the level draws it, turned
     * with its caster's look.
     *
     * @param place    where the blob stands in the world
     * @param ore      the ore sensed, or null for none
     * @param facing   the turn the level draws the blob in
     * @param halfEdge the blob's greatest half edge, in blocks
     * @return the tip, or null where no ore is sensed
     */
    static @Nullable Vector3f tipInTheLevel(Vec3 place, @Nullable Vec3 ore, Quaternionfc facing, float halfEdge) {
        if (ore == null) {
            return null;
        }
        return tipToward(new Quaternionf(facing).conjugate().transform(ore.subtract(place).toVector3f()), halfEdge);
    }

    /**
     * The foot's tip in a blob's own axes as the hand's pass draws it, in the
     * glove's model, the ore carried into that pass.
     *
     * @param toHandPass the glove's model onto the hand pass's camera-relative world axes
     * @param turn       the blob's turn in the model
     * @param blobInHand the blob's center in the hand pass's camera-relative world axes
     * @param oreInHand  the ore sensed in the same axes, or null for none
     * @param halfEdge   the blob's greatest half edge, in the model
     * @return the tip, or null where no ore is sensed
     */
    public static @Nullable Vector3f tipInTheHand(Matrix4fc toHandPass, Quaternionfc turn, Vector3fc blobInHand,
                                                  @Nullable Vec3 oreInHand, float halfEdge) {
        if (oreInHand == null) {
            return null;
        }
        Vector3f inTheModel = new Matrix4f(toHandPass).invert()
                .transformDirection(oreInHand.toVector3f().sub(blobInHand));
        return tipToward(new Quaternionf(turn).conjugate().transform(inTheModel), halfEdge);
    }

    /**
     * The foot's tip in a blob's own axes along a direction.
     *
     * @param towardInTheBlob the direction to the ore, in the blob's axes
     * @param halfEdge        the blob's greatest half edge
     * @return the tip, or null where the direction has no length
     */
    public static @Nullable Vector3f tipToward(Vector3fc towardInTheBlob, float halfEdge) {
        if (towardInTheBlob.lengthSquared() < NO_LENGTH) {
            return null;
        }
        return new Vector3f(towardInTheBlob).normalize(REACH_IN_HALF_EDGES * halfEdge);
    }

    /**
     * Emits the foot in a blob's pose: nothing with no tip.
     *
     * @param pose     the pose at the blob's center, in its own axes
     * @param c        a consumer of the translucent goo render type
     * @param type     the blob's goo type
     * @param tip      the foot's tip, or null for none
     * @param halfEdge the blob's greatest half edge
     */
    public static void emit(PoseStack.Pose pose, VertexConsumer c, ResourceKey<GooTypeDefinition> type,
                            @Nullable Vector3fc tip, float halfEdge) {
        if (tip == null) {
            return;
        }
        for (int segment = 1; segment <= SEGMENTS; segment++) {
            float along = (float) segment / SEGMENTS;
            float edge = Mth.lerp(along, ROOT_EDGE, TIP_EDGE) * halfEdge;
            GooFlightRenderer.emitCuboidAt(pose, c, type, new Vec3(new Vector3f(tip).mul(along)), edge);
        }
    }
}
