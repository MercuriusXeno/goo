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
import java.util.List;
import java.util.Optional;

/**
 * The slimy foot the lifted palm blob reaches out of its cuboid toward the
 * nearest ore a held Glimmer or Magnet sensed: a row of goo cubes of the
 * blob's own type, shrinking from the blob to the foot's tip, wobbling round
 * a cone about the line to the ore so it peeks past the cuboid whichever way
 * the ore lies, drawn for the local player in the hand's pass and in the
 * level alike, and nothing while no ore is sensed.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-senses-ore-out-to-thirty-two-blocks
 * decision slimy-foot-drifts-in-a-cone-toward-the-ore
 * decision slimy-foot-points-every-direction-and-clears-the-cuboid
 */
public final class SlimyFoot {

    /** Ticks a sense the server sent stays fresh: two of its senses, so one late arrival keeps the foot out. */
    static final int FRESH_TICKS = DetectOreStep.SENSE_EVERY * 2;
    /** Ticks one drift takes round its cone: two seconds. */
    static final double DRIFT_CYCLE_TICKS = 40;
    /** The cone the foot drifts in about the line to the ore, its half angle in degrees. */
    private static final double CONE_DEGREES = 30;
    /** The least share of the cone the drift tilts off the line as it wobbles. */
    private static final double LEAST_SHARE_OF_THE_CONE = 0.55;
    /** Times a drift cycle the tilt wobbles out to the cone's edge and back: three, so a cycle centers on the ore. */
    private static final int WOBBLES_A_CYCLE = 3;
    /** Ticks behind its target the tip lerps from. */
    private static final double TRAILING_TICKS = 4;
    /** The share of the way from the target's earlier place to its place now the tip stands at. */
    private static final float TRAILING_LERP = 0.5f;
    /** A line this upright or more takes east, not up, to find the cone's sides by. */
    private static final float MOSTLY_UPRIGHT = 0.9f;
    private static final Vector3fc UP = new Vector3f(0f, 1f, 0f);
    private static final Vector3fc EAST = new Vector3f(1f, 0f, 0f);
    /** A blob's own three axes. */
    private static final List<Vector3fc> BLOB_AXES = List.of(EAST, UP, new Vector3f(0f, 0f, 1f));
    private static final double FULL_TURN = Math.PI * 2;
    private static final double HALF = 0.5;
    /**
     * How far the foot's tip reaches from the blob's center, in the blob's
     * greatest half edges: far enough that the drift carries it past the
     * cuboid's outline above the hand, the ore on the sight line included,
     * and that the drift centers of the view's 26 directions stand a tenth of
     * the cuboid's width apart on the screen, which they first do at 4.2.
     * decision slimy-foot-points-every-direction-and-clears-the-cuboid
     */
    static final float REACH_IN_HALF_EDGES = 4.5f;
    /** The cubes the foot is drawn as, from the one leaving the blob to the one at its tip, each touching the next. */
    private static final int SEGMENTS = 6;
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
     * @param time     the game time, with the frame's partial tick
     * @return the tip, or null where no ore is sensed
     */
    static @Nullable Vector3f tipInTheLevel(Vec3 place, @Nullable Vec3 ore, Quaternionfc facing, float halfEdge,
                                            double time) {
        if (ore == null) {
            return null;
        }
        return tipToward(new Quaternionf(facing).conjugate().transform(driftAt(ore.subtract(place).toVector3f(),
                time)), halfEdge);
    }

    /**
     * The direction the foot points at a moment: lerped halfway from where
     * its drifting target stood a moment back toward where it stands now, so
     * the tip trails the target round the cone without a jump, and stays in
     * the cone, since the arc between two directions within it lies within it.
     * decision slimy-foot-drifts-in-a-cone-toward-the-ore
     *
     * @param toward the direction from the blob to the ore
     * @param time   the game time, with the frame's partial tick
     * @return the drifted direction, of unit length
     */
    static Vector3f driftAt(Vector3fc toward, double time) {
        return driftTargetAt(toward, time - TRAILING_TICKS).lerp(driftTargetAt(toward, time), TRAILING_LERP)
                .normalize();
    }

    /**
     * Where the foot's drifting target stands at a moment: circling the line
     * to the ore once a drift cycle, its tilt off the line wobbling between
     * part of the cone and the whole of it {@value #WOBBLES_A_CYCLE} times a
     * cycle, so the foot wanders with a vague inaccuracy and over a cycle
     * centers on the ore.
     * decision slimy-foot-drifts-in-a-cone-toward-the-ore
     *
     * @param toward the direction from the blob to the ore
     * @param time   the game time, with the frame's partial tick
     * @return the target's direction, of unit length
     */
    static Vector3f driftTargetAt(Vector3fc toward, double time) {
        Vector3f line = new Vector3f(toward).normalize();
        Vector3f across = new Vector3f(Math.abs(line.y()) < MOSTLY_UPRIGHT ? UP : EAST).cross(line).normalize();
        Vector3f aside = new Vector3f(line).cross(across);
        double round = FULL_TURN * time / DRIFT_CYCLE_TICKS;
        double wobble = HALF + HALF * Math.sin(WOBBLES_A_CYCLE * round);
        double tilt = Math.toRadians(CONE_DEGREES) * Mth.lerp(wobble, LEAST_SHARE_OF_THE_CONE, 1);
        Vector3f off = across.mul((float) Math.cos(round)).add(aside.mul((float) Math.sin(round)));
        return line.mul((float) Math.cos(tilt)).add(off.mul((float) Math.sin(tilt)));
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
     * @param time       the game time, with the frame's partial tick
     * @return the tip, or null where no ore is sensed
     */
    public static @Nullable Vector3f tipInTheHand(Matrix4fc toHandPass, Quaternionfc turn, Vector3fc blobInHand,
                                                  @Nullable Vec3 oreInHand, float halfEdge, double time) {
        if (oreInHand == null) {
            return null;
        }
        return tipAlongInTheHand(toHandPass, turn, driftAt(oreInHand.toVector3f().sub(blobInHand), time), halfEdge);
    }

    /**
     * The foot's tip in a blob's own axes in the glove's model, reaching along
     * a direction of the hand pass as far as the hand pass draws it: the
     * glove's display transform scales the model unevenly, so the reach is
     * measured where the eye sees it, in the blob's greatest half edge as that
     * pass draws it, and carried back into the model.
     * decision slimy-foot-points-every-direction-and-clears-the-cuboid
     *
     * @param toHandPass the glove's model onto the hand pass's camera-relative world axes
     * @param turn       the blob's turn in the model
     * @param alongHand  the direction the foot points, in the hand pass's axes
     * @param halfEdge   the blob's greatest half edge, in the model
     * @return the tip, or null where the direction has no length
     */
    public static @Nullable Vector3f tipAlongInTheHand(Matrix4fc toHandPass, Quaternionfc turn, Vector3fc alongHand,
                                                       float halfEdge) {
        Vector3f inTheHand = tipToward(alongHand, drawnHalfEdge(toHandPass, turn, halfEdge));
        if (inTheHand == null) {
            return null;
        }
        Vector3f inTheModel = new Matrix4f(toHandPass).invert().transformDirection(inTheHand);
        return new Quaternionf(turn).conjugate().transform(inTheModel);
    }

    /**
     * A blob's greatest half edge as the hand pass draws it: the longest of
     * its three half edges carried out of the model.
     *
     * @param toHandPass the glove's model onto the hand pass's camera-relative world axes
     * @param turn       the blob's turn in the model
     * @param halfEdge   the blob's greatest half edge, in the model
     * @return the half edge, in the hand pass's blocks
     */
    static float drawnHalfEdge(Matrix4fc toHandPass, Quaternionfc turn, float halfEdge) {
        float greatest = 0f;
        for (Vector3fc axis : BLOB_AXES) {
            Vector3f edge = turn.transform(new Vector3f(axis).mul(halfEdge));
            greatest = Math.max(greatest, toHandPass.transformDirection(edge).length());
        }
        return greatest;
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
