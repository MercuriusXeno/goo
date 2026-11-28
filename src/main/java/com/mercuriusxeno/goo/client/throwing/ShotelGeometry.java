package com.mercuriusxeno.goo.client.throwing;

import com.mercuriusxeno.goo.client.GooRenderUtil;
import com.mercuriusxeno.goo.client.RenderContext;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Blade's bone shotel as a solid weapon in an item's model, laid out as a sword's sprite lies so the held-sword
 * transforms hold it as a sword is held: a grip low in the sprite, its pommel toward the corner and its guard
 * toward the blade, and a blade one pixel thick rising out of the guard along the sprite's diagonal, curving
 * forward over itself like a sickle and narrowing to its point, all in bone.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public final class ShotelGeometry {

    /** Pixels in a block, the units the layout is written in. */
    static final float PIXELS = 16f;
    /** Where the grip's middle stands in the sprite, in pixels, as a sword's grip stands. */
    static final Vector3fc GRIP_CENTER = new Vector3f(4.5f, 4.5f, 8f);
    /** The way the blade leaves the grip: up the sprite's diagonal, toward a sword's point. */
    static final Vector3fc ALONG = new Vector3f(1f, 1f, 0f).normalize();
    /** The way the blade's edge faces and the blade hooks: forward, away from the holder's elbow. */
    static final Vector3fc FORWARD = new Vector3f(-1f, 1f, 0f).normalize();
    /** The way the blade's flat faces. */
    static final Vector3fc FLAT = new Vector3f(0f, 0f, 1f);
    /** Half the grip's length, its width and its thickness, in pixels. */
    static final float GRIP_HALF_LENGTH = 2.5f;
    static final float GRIP_HALF_WIDTH = 0.75f;
    /** Half the guard's span across the grip, its depth along it and its thickness, in pixels. */
    static final float GUARD_HALF_SPAN = 2f;
    static final float GUARD_HALF_DEPTH = 0.5f;
    static final float GUARD_HALF_THICKNESS = 1f;
    /** Half the blade's thickness, in pixels. */
    static final float BLADE_HALF_THICKNESS = 0.5f;
    /** The radius of the circle the blade's spine follows, in pixels. */
    static final float CURVE_RADIUS = 6.5f;
    /** How far round its circle the blade sweeps, in radians: past a quarter turn, so the point hooks forward. */
    static final float SWEEP = (float) (Math.PI * 0.8);
    /** The blade's half width by the guard and at the point, in pixels. */
    static final float ROOT_HALF_WIDTH = 1.25f;
    static final float POINT_HALF_WIDTH = 0.1f;
    /** The segments the blade's curve is cut into. */
    static final int SEGMENTS = 16;
    private static final float HALF = 0.5f;

    private ShotelGeometry() {
    }

    /**
     * Where the blade leaves the guard, in pixels.
     *
     * @return the hilt
     */
    static Vector3f hilt() {
        return new Vector3f(ALONG).mul(GRIP_HALF_LENGTH + GUARD_HALF_DEPTH + GUARD_HALF_DEPTH).add(GRIP_CENTER);
    }

    /**
     * Where the blade's spine stands a share of the way along it, in pixels: on a circle leaving the hilt along the
     * grip and bending forward over itself.
     *
     * @param share 0 at the hilt, 1 at the point
     * @return the point on the spine
     */
    static Vector3f spineAt(float share) {
        Vector3f center = new Vector3f(FORWARD).mul(CURVE_RADIUS).add(hilt());
        return outwardAt(share).mul(CURVE_RADIUS).add(center);
    }

    /**
     * The blade's half width a share of the way along it, in pixels.
     *
     * @param share 0 at the hilt, 1 at the point
     * @return the half width
     */
    static float halfWidthAt(float share) {
        return ROOT_HALF_WIDTH + (POINT_HALF_WIDTH - ROOT_HALF_WIDTH) * share;
    }

    /**
     * Emits the shotel in the item's model, in blocks, wearing a sprite laid across the sprite's own square.
     *
     * @param ctx the render context, at the item's model
     * @param uv  the sprite's rectangle
     */
    public static void emit(RenderContext ctx, GooRenderUtil.UvRect uv) {
        emitBox(ctx, uv, new Vector3f(GRIP_CENTER), GRIP_HALF_LENGTH, GRIP_HALF_WIDTH, GRIP_HALF_WIDTH);
        emitBox(ctx, uv, new Vector3f(ALONG).mul(GRIP_HALF_LENGTH + GUARD_HALF_DEPTH).add(GRIP_CENTER),
                GUARD_HALF_DEPTH, GUARD_HALF_SPAN, GUARD_HALF_THICKNESS);
        for (int segment = 0; segment < SEGMENTS; segment++) {
            emitBladeSegment(ctx, uv, (float) segment / SEGMENTS, (float) (segment + 1) / SEGMENTS);
        }
        Vector3f point = spineAt(1f);
        Vector3f across = outwardAt(1f).mul(halfWidthAt(1f));
        Vector3f thick = new Vector3f(FLAT).mul(BLADE_HALF_THICKNESS);
        Vector3f tangent = tangentAt(1f);
        emitFacing(ctx, uv, tangent, new Vector3f(point).sub(across).sub(thick), new Vector3f(point).add(across)
                .sub(thick), new Vector3f(point).add(across).add(thick), new Vector3f(point).sub(across).add(thick));
    }

    // The unit direction from the spine's circle's center to its point a share of the way along.
    private static Vector3f outwardAt(float share) {
        double angle = SWEEP * share;
        return new Vector3f(FORWARD).mul((float) -Math.cos(angle)).add(new Vector3f(ALONG).mul((float) Math.sin(angle)));
    }

    // The unit direction the spine runs a share of the way along.
    private static Vector3f tangentAt(float share) {
        double angle = SWEEP * share;
        return new Vector3f(FORWARD).mul((float) Math.sin(angle)).add(new Vector3f(ALONG).mul((float) Math.cos(angle)));
    }

    // One slice of the blade: its two flats, its outer and inner edges.
    private static void emitBladeSegment(RenderContext ctx, GooRenderUtil.UvRect uv, float from, float to) {
        Vector3f thick = new Vector3f(FLAT).mul(BLADE_HALF_THICKNESS);
        Vector3f outA = new Vector3f(outwardAt(from)).mul(halfWidthAt(from)).add(spineAt(from));
        Vector3f inA = new Vector3f(outwardAt(from)).mul(-halfWidthAt(from)).add(spineAt(from));
        Vector3f outB = new Vector3f(outwardAt(to)).mul(halfWidthAt(to)).add(spineAt(to));
        Vector3f inB = new Vector3f(outwardAt(to)).mul(-halfWidthAt(to)).add(spineAt(to));
        emitFacing(ctx, uv, FLAT, plus(inA, thick), plus(outA, thick), plus(outB, thick), plus(inB, thick));
        emitFacing(ctx, uv, new Vector3f(FLAT).negate(), minus(inA, thick), minus(outA, thick), minus(outB, thick),
                minus(inB, thick));
        Vector3f outward = outwardAt((from + to) * HALF);
        emitFacing(ctx, uv, outward, minus(outA, thick), plus(outA, thick), plus(outB, thick), minus(outB, thick));
        emitFacing(ctx, uv, new Vector3f(outward).negate(), minus(inA, thick), plus(inA, thick), plus(inB, thick),
                minus(inB, thick));
        if (from == 0f) {
            emitFacing(ctx, uv, new Vector3f(tangentAt(0f)).negate(), minus(inA, thick), plus(inA, thick),
                    plus(outA, thick), minus(outA, thick));
        }
    }

    // A box about a center, its half extents along the grip, forward and across the flat, every face outward.
    private static void emitBox(RenderContext ctx, GooRenderUtil.UvRect uv, Vector3f center, float alongHalf,
                                float forwardHalf, float flatHalf) {
        Vector3fc[] axes = {new Vector3f(ALONG).mul(alongHalf), new Vector3f(FORWARD).mul(forwardHalf),
                new Vector3f(FLAT).mul(flatHalf)};
        for (int axis = 0; axis < axes.length; axis++) {
            Vector3fc first = axes[(axis + 1) % axes.length];
            Vector3fc second = axes[(axis + axes.length - 1) % axes.length];
            for (Vector3fc normal : new Vector3fc[]{axes[axis], new Vector3f(axes[axis]).negate()}) {
                Vector3f face = new Vector3f(normal).add(center);
                emitFacing(ctx, uv, normal, minus(minus(face, first), second), minus(plus(face, first), second),
                        plus(plus(face, first), second), plus(minus(face, first), second));
            }
        }
    }

    private static Vector3f plus(Vector3fc point, Vector3fc offset) {
        return new Vector3f(point).add(offset);
    }

    private static Vector3f minus(Vector3fc point, Vector3fc offset) {
        return new Vector3f(point).sub(offset);
    }

    // One quad wound to face its normal, its corners in pixels, the sprite laid by each corner's place in the sprite.
    private static void emitFacing(RenderContext ctx, GooRenderUtil.UvRect uv, Vector3fc normal, Vector3f... corners) {
        Vector3f winding = new Vector3f(corners[1]).sub(corners[0])
                .cross(new Vector3f(corners[corners.length - 1]).sub(corners[0]));
        Vector3f unit = new Vector3f(normal).normalize();
        boolean reversed = winding.dot(unit) < 0f;
        for (int index = 0; index < corners.length; index++) {
            Vector3f at = corners[reversed ? corners.length - 1 - index : index];
            ctx.vertexColored(GooRenderUtil.OPAQUE_WHITE, at.x / PIXELS, at.y / PIXELS, at.z / PIXELS,
                    uv.u0() + (uv.u1() - uv.u0()) * spriteShare(at.x), uv.v0() + (uv.v1() - uv.v0())
                            * (1f - spriteShare(at.y)), unit.x, unit.y, unit.z);
        }
    }

    // A pixel coordinate's share across the sprite, held inside it.
    private static float spriteShare(float pixel) {
        return Math.clamp(pixel / PIXELS, 0f, 1f);
    }
}
