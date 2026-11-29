package com.mercuriusxeno.goo.client.ability;

import net.minecraft.util.Mth;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.Random;

/**
 * The slimy foot's drift: its target hops to a point drawn at random inside
 * a 30 degree cone about the line to the ore after each random wait of 5 to
 * 15 ticks, never circling; each tick the tip lerps toward the target and the
 * root, which the foot bends from, lerps more slowly toward the tip; and a
 * frame draws the lerp of the last two ticks by the frame's partial tick. A
 * point of the cone is held as its tilt off the line, the offset's length the
 * angle in radians and its direction the way it tilts, so a lerp between two
 * points of the cone stays in it. The randomness comes from a seeded source,
 * so a test replays a run.
 * decision slimy-foot-drifts-in-a-cone-toward-the-ore
 * decision slimy-foot-is-one-tapered-pseudopod
 */
public final class FootDrift {

    /** The fewest ticks the target waits before it hops: a quarter second. */
    static final int LEAST_WAIT_TICKS = 5;
    /** The most ticks the target waits before it hops: three quarters of a second. */
    static final int MOST_WAIT_TICKS = 15;
    /** The cone the target hops in about the line to the ore, its half angle in degrees. */
    static final double CONE_DEGREES = 30;
    /** The share of the way to the target the tip moves each tick. */
    private static final float TIP_LERP = 0.12f;
    /** The share of the way to the tip the root moves each tick, slower, so the foot bends as it drifts. */
    private static final float ROOT_LERP = 0.05f;
    /** The most ticks a frame catches up on; a longer gap starts the drift afresh where it stood. */
    private static final int MOST_CATCH_UP_TICKS = 40;
    /** A line this upright or more takes east, not up, to find the cone's sides by. */
    private static final float MOSTLY_UPRIGHT = 0.9f;
    private static final Vector3fc UP = new Vector3f(0f, 1f, 0f);
    private static final Vector3fc EAST = new Vector3f(1f, 0f, 0f);
    private static final double FULL_TURN = Math.PI * 2;

    /**
     * One hop of the target.
     *
     * @param waitTicks the ticks the target waits at its last place before this hop
     * @param target    where it hops to, as a tilt off the line to the ore
     */
    record Hop(int waitTicks, Vector2fc target) {
    }

    /**
     * The foot's bend at a moment: where its tip and its root point, each as a tilt off the line to the ore.
     *
     * @param tip  the tip's tilt
     * @param root the root's tilt
     */
    public record Bend(Vector2fc tip, Vector2fc root) {

        /** A foot at its drift's center, straight along the line to the ore. */
        public static final Bend CENTERED = new Bend(new Vector2f(), new Vector2f());
    }

    private final Random random;
    private final Vector2f target = new Vector2f();
    private final Vector2f tip = new Vector2f();
    private final Vector2f root = new Vector2f();
    private final Vector2f tipBefore = new Vector2f();
    private final Vector2f rootBefore = new Vector2f();
    private long tick;
    private int ticksToHop;
    private boolean started;

    /**
     * @param seed the seed the drift's randomness grows from
     */
    public FootDrift(long seed) {
        random = new Random(seed);
    }

    /**
     * The next hop of the target, drawn from the drift's source.
     *
     * @return the hop
     */
    Hop nextHop() {
        int wait = random.nextInt(LEAST_WAIT_TICKS, MOST_WAIT_TICKS + 1);
        // drawn evenly over the cone's cap: the cosine of the tilt runs evenly from the cone's edge to the line
        double tilt = Math.acos(1 - random.nextDouble() * (1 - Math.cos(Math.toRadians(CONE_DEGREES))));
        double round = random.nextDouble() * FULL_TURN;
        return new Hop(wait, new Vector2f((float) (tilt * Math.cos(round)), (float) (tilt * Math.sin(round))));
    }

    /**
     * The foot's bend at a moment, the ticks up to it stepped and the last
     * two lerped by the partial tick.
     *
     * @param time the game time, with the frame's partial tick
     * @return the bend
     */
    public Bend at(double time) {
        long now = (long) Math.floor(time);
        if (!started || now < tick || now - tick > MOST_CATCH_UP_TICKS) {
            started = true;
            tick = now;
            tipBefore.set(tip);
            rootBefore.set(root);
        }
        while (tick < now) {
            step();
        }
        float partial = (float) (time - now);
        return new Bend(new Vector2f(tipBefore).lerp(tip, partial), new Vector2f(rootBefore).lerp(root, partial));
    }

    private void step() {
        tipBefore.set(tip);
        rootBefore.set(root);
        if (--ticksToHop <= 0) {
            Hop hop = nextHop();
            target.set(hop.target());
            ticksToHop = hop.waitTicks();
        }
        tip.lerp(target, TIP_LERP);
        root.lerp(tip, ROOT_LERP);
        tick++;
    }

    /**
     * A direction tilted off a line: turned from the line by the tilt's
     * length, toward the side the tilt points.
     *
     * @param toward the line, of any length
     * @param tilt   the tilt, its length in radians
     * @return the direction, of unit length
     */
    public static Vector3f offTheLine(Vector3fc toward, Vector2fc tilt) {
        Vector3f line = new Vector3f(toward).normalize();
        float angle = tilt.length();
        if (angle == 0f) {
            return line;
        }
        Vector3f across = new Vector3f(Math.abs(line.y()) < MOSTLY_UPRIGHT ? UP : EAST).cross(line).normalize();
        Vector3f aside = new Vector3f(line).cross(across);
        Vector3f side = across.mul(tilt.x() / angle).add(aside.mul(tilt.y() / angle));
        return line.mul(Mth.cos(angle)).add(side.mul(Mth.sin(angle)));
    }
}
