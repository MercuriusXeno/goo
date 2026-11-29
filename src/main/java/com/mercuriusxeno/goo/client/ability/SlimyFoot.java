package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.program.DetectOreStep;
import com.mercuriusxeno.goo.client.GooRenderUtil;
import com.mercuriusxeno.goo.client.GooSubmitter;
import com.mercuriusxeno.goo.client.RenderContext;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The slimy foot the lifted palm blob reaches out of its cuboid toward the
 * nearest ore a held Glimmer or Magnet sensed: one tapered pseudopod of the
 * blob's own goo along a spine from the blob's center to its tip, the spine
 * bending from a root that trails the tip as the foot drifts at random in a
 * cone about the line to the ore (FootDrift), drawn for the local player in
 * the hand's pass and in the level alike, and nothing while no ore is sensed.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-senses-ore-out-to-thirty-two-blocks
 * decision slimy-foot-drifts-in-a-cone-toward-the-ore
 * decision slimy-foot-points-every-direction-and-clears-the-cuboid
 * decision slimy-foot-is-one-tapered-pseudopod
 */
public final class SlimyFoot {

    /** Ticks a sense the server sent stays fresh: two of its senses, so one late arrival keeps the foot out. */
    static final int FRESH_TICKS = DetectOreStep.SENSE_EVERY * 2;
    /**
     * How far the foot's tip reaches from the blob's center, in the blob's
     * greatest half edges: far enough that the drift carries it past the
     * cuboid's outline above the hand, the ore on the sight line included,
     * and that the drift centers of the view's 26 directions stand a tenth of
     * the cuboid's width apart on the screen, which they first do at 4.2.
     * decision slimy-foot-points-every-direction-and-clears-the-cuboid
     */
    static final float REACH_IN_HALF_EDGES = 4.5f;
    /** The foot's width where it leaves the blob, against the blob's greatest half edge. */
    private static final float ROOT_EDGE = 0.9f;
    /** The foot's width where its rounded tip begins, against the blob's greatest half edge. */
    private static final float TIP_EDGE = 0.36f;
    /** The corners round each ring of the foot's tube. */
    private static final int RING_SIDES = 8;
    /** The rings along the foot's body, from its root to where its rounded tip begins. */
    private static final int BODY_RINGS = 10;
    /** The rings rounding the foot's tip off. */
    private static final int CAP_RINGS = 4;
    /** A spine this upright or more takes east, not up, to find its first ring's axes by. */
    private static final float MOSTLY_UPRIGHT = 0.9f;
    private static final float HALF = 0.5f;
    private static final double FULL_TURN = Math.PI * 2;
    /** A quadratic curve's middle weight, and the factor its derivative takes. */
    private static final float QUADRATIC = 2f;
    /** The share of the reach the spine's bend point stands out along the root's direction. */
    private static final float BEND_SHARE = 0.5f;
    /** A direction shorter than this, squared, points nowhere. */
    private static final float NO_LENGTH = 1e-12f;
    private static final Vector3fc UP = new Vector3f(0f, 1f, 0f);
    private static final Vector3fc EAST = new Vector3f(1f, 0f, 0f);
    /** A blob's own three axes. */
    private static final List<Vector3fc> BLOB_AXES = List.of(EAST, UP, new Vector3f(0f, 0f, 1f));
    /** The local player's foot's drift, seeded afresh each run. */
    private static final FootDrift LOCAL_DRIFT = new FootDrift(ThreadLocalRandom.current().nextLong());

    /** The local player's foot's reach. */
    private static final FootReach LOCAL_REACH = new FootReach();
    /** The last ore the local player's foot reached toward, which it retracts toward once the sense is lost. */
    private static volatile @Nullable Vec3 lastOre;
    /** The ore the local player's hold last sensed, or null where it sensed none. */
    private static volatile @Nullable BlockPos sensed;
    /** The game time that sense arrived. */
    private static volatile long sensedAt;

    private SlimyFoot() {
    }

    /**
     * The spine a foot draws along, in a blob's own axes: from the blob's
     * center through its bend toward its tip.
     *
     * @param tip  the tip
     * @param bend the point the spine bends toward, out along the root's direction
     */
    public record Spine(Vector3fc tip, Vector3fc bend) {

        /**
         * This spine grown or shrunk along its length from the blob's center.
         * decision slimy-foot-grows-out-while-held-and-retracts-on-release
         *
         * @param reach the share of its length it reaches
         * @return the spine at that reach
         */
        public Spine reaching(float reach) {
            return new Spine(new Vector3f(tip).mul(reach), new Vector3f(bend).mul(reach));
        }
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

    /**
     * The local player's foot at a moment: the ore it reaches toward and how
     * far out it reaches, growing while the hold runs and senses an ore and
     * retracting once either stops, toward the last ore sensed.
     * decision slimy-foot-grows-out-while-held-and-retracts-on-release
     *
     * @param now     the game time, with the frame's partial tick
     * @param holding whether the local player's hold runs now
     * @return the foot, or null where it has retracted or no ore was ever sensed
     */
    static @Nullable LocalFoot localFootAt(double now, boolean holding) {
        Vec3 fresh = oreSensedAt(now);
        if (fresh != null) {
            lastOre = fresh;
        }
        float reach = LOCAL_REACH.at(now, holding && fresh != null);
        Vec3 ore = lastOre;
        return reach > 0f && ore != null ? new LocalFoot(ore, reach) : null;
    }

    /**
     * The local player's foot as a frame draws it.
     *
     * @param ore   the ore it reaches toward
     * @param reach the share of its length it reaches, above 0 to 1
     */
    record LocalFoot(Vec3 ore, float reach) {
    }

    /**
     * The local player's foot's bend at a moment.
     * decision slimy-foot-drifts-in-a-cone-toward-the-ore
     *
     * @param now the game time, with the frame's partial tick
     * @return the bend
     */
    public static FootDrift.Bend localBendAt(double now) {
        return LOCAL_DRIFT.at(now);
    }

    /** Forgets the sensed ore, as a disconnect does. */
    public static void forget() {
        sensed = null;
        lastOre = null;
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
     * The foot's spine in a blob's own axes as the level draws it, turned
     * with its caster's look.
     *
     * @param place    where the blob stands in the world
     * @param ore      the ore sensed, or null for none
     * @param facing   the turn the level draws the blob in
     * @param halfEdge the blob's greatest half edge, in blocks
     * @param bend     the foot's bend off the line to the ore
     * @return the spine, or null where no ore is sensed
     */
    static @Nullable Spine inTheLevel(Vec3 place, @Nullable Vec3 ore, Quaternionfc facing, float halfEdge,
                                      FootDrift.Bend bend) {
        if (ore == null) {
            return null;
        }
        Quaternionf intoTheBlob = new Quaternionf(facing).conjugate();
        Vector3f toward = ore.subtract(place).toVector3f();
        Vector3f tip = tipToward(intoTheBlob.transform(FootDrift.offTheLine(toward, bend.tip())), halfEdge);
        Vector3f root = intoTheBlob.transform(FootDrift.offTheLine(toward, bend.root()));
        return tip == null ? null : new Spine(tip, root.mul(BEND_SHARE * REACH_IN_HALF_EDGES * halfEdge));
    }

    /**
     * The foot's spine in a blob's own axes as the hand's pass draws it, in
     * the glove's model, the ore carried into that pass.
     *
     * @param toHandPass the glove's model onto the hand pass's camera-relative world axes
     * @param turn       the blob's turn in the model
     * @param blobInHand the blob's center in the hand pass's camera-relative world axes
     * @param oreInHand  the ore sensed in the same axes, or null for none
     * @param halfEdge   the blob's greatest half edge, in the model
     * @param bend       the foot's bend off the line to the ore
     * @return the spine, or null where no ore is sensed
     */
    public static @Nullable Spine inTheHand(Matrix4fc toHandPass, Quaternionfc turn, Vector3fc blobInHand,
                                            @Nullable Vec3 oreInHand, float halfEdge, FootDrift.Bend bend) {
        if (oreInHand == null) {
            return null;
        }
        Vector3f toward = oreInHand.toVector3f().sub(blobInHand);
        Vector3f tip = tipAlongInTheHand(toHandPass, turn, FootDrift.offTheLine(toward, bend.tip()), halfEdge);
        Vector3f root = tipAlongInTheHand(toHandPass, turn, FootDrift.offTheLine(toward, bend.root()), halfEdge);
        return tip == null || root == null ? null : new Spine(tip, root.mul(BEND_SHARE));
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
     * Emits the foot in a blob's pose as one tapered pseudopod: a tube of the
     * blob's own goo along the spine, closed at the blob's center, narrowing
     * from its root width to its tip width and rounding off in a half sphere
     * whose crown is the tip; nothing with no spine.
     * decision slimy-foot-is-one-tapered-pseudopod
     *
     * @param pose     the pose at the blob's center, in its own axes
     * @param c        a consumer of the translucent goo render type
     * @param type     the blob's goo type
     * @param spine    the foot's spine, or null for none
     * @param halfEdge the blob's greatest half edge
     */
    public static void emit(PoseStack.Pose pose, VertexConsumer c, ResourceKey<GooTypeDefinition> type,
                            @Nullable Spine spine, float halfEdge) {
        if (spine == null) {
            return;
        }
        List<Ring> rings = ringsOf(spine, halfEdge);
        RenderContext ctx = new RenderContext(pose, c, GooSubmitter.fullbrightLight());
        int color = GooFlightRenderer.shellColorOf(type);
        GooRenderUtil.UvRect uv = GooFlightRenderer.spriteUvOf(type);
        for (int band = 1; band < rings.size(); band++) {
            float near = (float) (band - 1) / (rings.size() - 1);
            float far = (float) band / (rings.size() - 1);
            for (int side = 0; side < RING_SIDES; side++) {
                Ring from = rings.get(band - 1);
                Ring to = rings.get(band);
                emitCorner(ctx, color, uv, from, side, near);
                emitCorner(ctx, color, uv, from, side + 1, near);
                emitCorner(ctx, color, uv, to, side + 1, far);
                emitCorner(ctx, color, uv, to, side, far);
            }
        }
    }

    /**
     * One ring of the pseudopod's tube: its center, its radius and the two
     * axes across the spine it spans.
     *
     * @param center the ring's center
     * @param radius the ring's radius
     * @param across one axis across the spine
     * @param aside  the other, a quarter turn on from the first about the spine
     */
    private record Ring(Vector3fc center, float radius, Vector3fc across, Vector3fc aside) {

        /**
         * The way out from the ring's center to one of its corners.
         *
         * @param side the corner, counted round the ring from the first axis toward the second
         * @return the outward direction, of unit length, the corner's normal
         */
        Vector3f outward(int side) {
            double round = FULL_TURN * side / RING_SIDES;
            return new Vector3f(across).mul((float) Math.cos(round))
                    .add(new Vector3f(aside).mul((float) Math.sin(round)));
        }
    }

    /**
     * The pseudopod's rings from root to tip: a point closing it at the
     * blob's center, the body's rings along the spine's curve narrowing from
     * root to tip width, and the half sphere's rings closing at the tip. Each
     * ring's axes are carried from the last ring's, so the tube never twists.
     *
     * @param spine    the foot's spine
     * @param halfEdge the blob's greatest half edge
     * @return the rings
     */
    private static List<Ring> ringsOf(Spine spine, float halfEdge) {
        float rootRadius = ROOT_EDGE * HALF * halfEdge;
        float tipRadius = TIP_EDGE * HALF * halfEdge;
        float tipSpeed = tangentAt(spine, 1f).length();
        float capFrom = Math.max(HALF, 1f - tipRadius / tipSpeed);
        List<Ring> rings = new ArrayList<>();
        Vector3f tangent = tangentAt(spine, 0f).normalize();
        Vector3f across = new Vector3f(Math.abs(tangent.y()) < MOSTLY_UPRIGHT ? UP : EAST).cross(tangent).normalize();
        rings.add(new Ring(new Vector3f(), 0f, new Vector3f(across), new Vector3f(tangent).cross(across)));
        for (int body = 0; body <= BODY_RINGS; body++) {
            float share = (float) body / BODY_RINGS;
            float along = capFrom * share;
            tangent = tangentAt(spine, along).normalize();
            across = carried(across, tangent);
            rings.add(new Ring(pointAt(spine, along), Mth.lerp(share, rootRadius, tipRadius), new Vector3f(across),
                    new Vector3f(tangent).cross(across)));
        }
        Vector3f capCenter = pointAt(spine, capFrom);
        for (int cap = 1; cap <= CAP_RINGS; cap++) {
            double angle = HALF * Math.PI * cap / CAP_RINGS;
            rings.add(new Ring(new Vector3f(tangent).mul(tipRadius * (float) Math.sin(angle)).add(capCenter),
                    tipRadius * (float) Math.cos(angle), new Vector3f(across), new Vector3f(tangent).cross(across)));
        }
        return rings;
    }

    /**
     * An axis across the spine carried onto the next ring's tangent, so it
     * stays square to the spine without a twist.
     *
     * @param across  the axis across the spine at the last ring
     * @param tangent the spine's direction at the next ring, of unit length
     * @return the axis at the next ring, of unit length
     */
    private static Vector3f carried(Vector3fc across, Vector3fc tangent) {
        Vector3f square = new Vector3f(across).sub(new Vector3f(tangent).mul(across.dot(tangent)));
        return square.lengthSquared() < NO_LENGTH ? new Vector3f(across) : square.normalize();
    }

    /**
     * Where the spine stands a share of the way along: a quadratic curve from
     * the blob's center, drawn toward its bend, to its tip.
     *
     * @param spine the foot's spine
     * @param along the share of the way along, 0 at the blob's center to 1 at the tip
     * @return the point
     */
    private static Vector3f pointAt(Spine spine, float along) {
        return new Vector3f(spine.bend()).mul(QUADRATIC * along * (1 - along))
                .add(new Vector3f(spine.tip()).mul(along * along));
    }

    /**
     * Which way and how fast the spine runs a share of the way along: the
     * quadratic curve's derivative.
     *
     * @param spine the foot's spine
     * @param along the share of the way along, 0 at the blob's center to 1 at the tip
     * @return the derivative, not of unit length
     */
    private static Vector3f tangentAt(Spine spine, float along) {
        return new Vector3f(spine.bend()).mul(QUADRATIC * (1 - QUADRATIC * along))
                .add(new Vector3f(spine.tip()).mul(QUADRATIC * along));
    }

    private static void emitCorner(RenderContext ctx, int color, GooRenderUtil.UvRect uv, Ring ring, int side,
                                   float along) {
        Vector3f normal = ring.outward(side);
        Vector3f at = new Vector3f(normal).mul(ring.radius()).add(ring.center());
        ctx.vertexColored(color, at.x(), at.y(), at.z(), Mth.lerp((float) side / RING_SIDES, uv.u0(), uv.u1()),
                Mth.lerp(along, uv.v0(), uv.v1()), normal.x(), normal.y(), normal.z());
    }
}
