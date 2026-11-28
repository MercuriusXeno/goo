package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.client.particle.HexWispParticle;
import com.mercuriusxeno.goo.network.LeechPayload;
import com.mercuriusxeno.goo.registry.GooParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Drained life's look, which Drain and Leech goo share: life drawn from a
 * victim to the one it heals as hex wisps. Every leech bursts a few orbs
 * out of the victim at once, one fixed count whatever it healed and
 * whichever drew it, each from a surface of its posed model the viewer can
 * see (DrainedLifeLayer), out in a random direction to a spot close to the
 * model, where it hangs fixed in anti-gravity for half a second; then they
 * set off a tick or so apart, pulled straight toward the healed one's chest
 * by a pull that grows each tick, so they start slow and speed up as they
 * close in. A burst outlasts Drain's strike interval, so the bursts of
 * back-to-back leeches overlap.
 * lifetap-trades-regen-for-leech
 * drain-field-heals-with-the-lifetap-visuals
 * drained-mobs-show-stream-burst-and-tether
 * drained-life-arcs-home-speeding-up
 * damage-dealt-to-a-mob-in-leech-goo-becomes-drained-life-for-its-source
 */
public final class LeechWisps {

    /** Orbs in one burst, a few, the same for every leech. */
    static final int WISPS_PER_BURST = 4;
    /** Ticks a burst orb takes to burst out to its hover spot. */
    static final int SCATTER_TICKS = 4;
    /** The fewest ticks a burst wisp lingers before it sets off home, half a second. */
    static final int FEWEST_HOVER_TICKS = 10;
    /** Ticks across which a burst's wisps set off home, one after another. */
    static final int SET_OFF_SPREAD = 4;
    private static final double BODY_CENTER = 0.5;
    /** How fast a shed wisp sets off upward at the least, blocks a tick; it sets off up to twice this. */
    private static final double SHED_RISE = 0.04;
    /** How far a shed wisp sways aside as it rises, blocks a tick, a gaussian's spread. */
    private static final double SHED_SWAY = 0.01;
    /** The fewest ticks a shed wisp drifts before it has faded. */
    private static final int SHED_TICKS = 14;
    /** The ticks beyond the fewest a shed wisp may drift. */
    private static final int SHED_VARIANCE = 8;
    private static final double CHEST = 0.7;
    /** The part name a mob's box takes when a burst falls back to it. */
    private static final String BOX_PART = "box";

    private LeechWisps() {
    }

    /**
     * One wisp of a burst's schedule, in ticks from the leech's arrival.
     *
     * @param spawnDelay   ticks before it shows
     * @param scatterTicks ticks it scatters off the body
     * @param hoverTicks   ticks it lingers before it sets off home
     */
    record BurstWisp(int spawnDelay, int scatterTicks, int hoverTicks) {
    }

    /**
     * The burst a leech plays: one fixed count of wisps, Drain's and Leech
     * goo's alike at any heal, every one showing on the arrival tick and
     * setting off home one after another across SET_OFF_SPREAD ticks.
     * drained-mobs-show-stream-burst-and-tether
     *
     * @param payload the leech payload
     * @return each wisp's schedule
     */
    static List<BurstWisp> burstOf(LeechPayload payload) {
        List<BurstWisp> burst = new ArrayList<>(WISPS_PER_BURST);
        for (int wisp = 0; wisp < WISPS_PER_BURST; wisp++) {
            int lateBy = wisp * SET_OFF_SPREAD / WISPS_PER_BURST;
            burst.add(new BurstWisp(0, SCATTER_TICKS, FEWEST_HOVER_TICKS + lateBy));
        }
        return burst;
    }

    /**
     * Plays a leech's burst on the client thread.
     *
     * @param payload the leech payload
     * @param context the network context
     */
    public static void handle(LeechPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null || !(level.getEntity(payload.victimId()) instanceof Entity victim)
                    || !(level.getEntity(payload.healedId()) instanceof Entity healed)) {
                return;
            }
            // touched-mobs-show-hearts-or-a-count-over-max
            TouchedMobs.CLIENT.touch(victim.getId(), level.getGameTime());
            DrainedLifeBursts.CLIENT.queue(new DrainedLifeBursts.Waiting(victim.getId(), healed.getId(),
                    level.getGameTime(), burstOf(payload)));
        });
    }

    /**
     * Whether a living thing sheds a hex wisp this tick: where it stands in
     * Leech goo and the shed interval comes due on its tick count.
     * hex-wisps-drift-off-mobs-standing-in-leech-goo
     *
     * @param standsInLeech whether the thing stands in Leech goo
     * @param tickCount     the thing's tick count
     * @param interval      the ticks between the wisps it sheds
     * @return true where it sheds a wisp this tick
     */
    static boolean sheds(boolean standsInLeech, int tickCount, int interval) {
        return standsInLeech && tickCount % interval == 0;
    }

    /**
     * Sheds one hex wisp off a living thing standing in Leech goo, from a
     * point on its body, drifting up and fading as it rises.
     * hex-wisps-drift-off-mobs-standing-in-leech-goo
     *
     * @param mc     the client
     * @param random the random source
     * @param living the thing standing in the goo
     */
    static void shed(Minecraft mc, RandomSource random, Entity living) {
        Vec3 at = living.position().add((random.nextDouble() - BODY_CENTER) * living.getBbWidth(),
                random.nextDouble() * living.getBbHeight(), (random.nextDouble() - BODY_CENTER) * living.getBbWidth());
        if (mc.particleEngine.createParticle(GooParticles.HEX_WISP.get(), at.x, at.y, at.z, 0, 0, 0)
                instanceof HexWispParticle wisp) {
            wisp.burst(new Vec3(random.nextGaussian() * SHED_SWAY, SHED_RISE + random.nextDouble() * SHED_RISE,
                    random.nextGaussian() * SHED_SWAY), SHED_TICKS + random.nextInt(SHED_VARIANCE));
        }
    }

    /**
     * Bursts a burst's orbs out from the points given, each to its hover
     * spot, to hang there and then be pulled home to the healed one's chest
     * on its schedule.
     * drained-mobs-show-stream-burst-and-tether
     * drained-life-arcs-home-speeding-up
     *
     * @param mc       the client
     * @param points   where the orbs emerge, on the mob's surface, in the world
     * @param spots    where each bursts out to and hangs, in the world
     * @param healed   the one the life goes to
     * @param schedule each orb's schedule
     */
    static void erupt(Minecraft mc, List<Vec3> points, List<Vec3> spots, Entity healed, List<BurstWisp> schedule) {
        for (int orb = 0; orb < schedule.size() && orb < points.size(); orb++) {
            Vec3 at = points.get(orb);
            BurstWisp scheduled = schedule.get(orb);
            if (mc.particleEngine.createParticle(GooParticles.HEX_WISP.get(), at.x, at.y, at.z, 0, 0, 0)
                    instanceof HexWispParticle particle) {
                particle.drainHome(spots.get(orb), scheduled.scatterTicks(), scheduled.hoverTicks(),
                        () -> healed.position().add(0, healed.getBbHeight() * CHEST, 0));
            }
        }
    }

    /**
     * Bursts a burst over a mob that drew no model for it, out of view or
     * invisible: each orb from a face of its box the viewer can see.
     * drained-mobs-show-stream-burst-and-tether
     *
     * @param mc       the client
     * @param victim   the mob drained
     * @param healed   the one the life goes to
     * @param schedule each orb's schedule
     */
    static void eruptOverBody(Minecraft mc, Entity victim, Entity healed, List<BurstWisp> schedule) {
        Vec3 low = new Vec3(victim.getBoundingBox().minX, victim.getBoundingBox().minY, victim.getBoundingBox().minZ);
        Vec3 high = new Vec3(victim.getBoundingBox().maxX, victim.getBoundingBox().maxY, victim.getBoundingBox().maxZ);
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        // Measured from the camera, so the box's floats keep their precision far from the world's origin.
        ModelRay.CubeBox box = new ModelRay.CubeBox(BOX_PART, new Matrix4f(), toVector(low.subtract(camera)),
                toVector(high.subtract(camera)));
        List<Vec3> points = new ArrayList<>(schedule.size());
        List<Vec3> spots = new ArrayList<>(schedule.size());
        for (DrainedLifeEruption.Emergence orb : DrainedLifeEruption.emergencesOf(List.of(box), new Vector3f(),
                schedule.size(), ThreadLocalRandom.current())) {
            points.add(camera.add(orb.at().x, orb.at().y, orb.at().z));
            spots.add(camera.add(orb.spot().x, orb.spot().y, orb.spot().z));
        }
        erupt(mc, points, spots, healed, schedule);
    }

    private static Vector3f toVector(Vec3 vec) {
        return new Vector3f((float) vec.x, (float) vec.y, (float) vec.z);
    }
}
