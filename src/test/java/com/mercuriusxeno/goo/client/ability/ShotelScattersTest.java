package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.network.BoneBladePayload;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A dismissed shotel scatters into bone along its length, the bone drifts a moment, then pulls in to the palm where
 * the palm stands each frame, and the palm blob swells back in from nothing as the bone arrives.
 * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
 */
class ShotelScattersTest {

    private static final double DELTA = 1e-6;
    private static final int CASTER = 41;
    private static final long DISMISSED_AT = 1_000L;
    private static final Vec3 GRIP = new Vec3(2, 64, 3);
    private static final Vec3 TIP = new Vec3(2.6, 64.6, 3.2);

    @AfterEach
    void forgetTheScatters() {
        ShotelScatters.clear();
    }

    @Nested
    class TheDismissal {

        @Test
        void aDissolvedShotelStartsAScatterForItsCasterAndHand() {
            ShotelScatters.take(new BoneBladePayload(CASTER, false, false), DISMISSED_AT);

            ShotelScatters.Scatter scatter = ShotelScatters.scatterOf(CASTER).orElseThrow();
            assertEquals(DISMISSED_AT, scatter.startedAt());
            assertEquals(false, scatter.rightHand(), "the scatter should keep the hand the shotel stood in");
        }

        @Test
        void aLatchedShotelStartsNoScatter() {
            ShotelScatters.take(new BoneBladePayload(CASTER, true, true), DISMISSED_AT);

            assertTrue(ShotelScatters.scatterOf(CASTER).isEmpty());
        }

        @Test
        void theBoneSpawnsAlongTheShotelFromGripToTip() {
            List<Vec3> spawns = ShotelScatters.spawnsAlong(GRIP, TIP);
            Vec3 blade = TIP.subtract(GRIP);
            double length = blade.length();
            double least = Double.MAX_VALUE;
            double most = -Double.MAX_VALUE;
            for (Vec3 spawn : spawns) {
                Vec3 fromGrip = spawn.subtract(GRIP);
                double along = fromGrip.dot(blade) / length;
                assertTrue(along >= -DELTA && along <= length + DELTA, spawn + " should lie between grip and tip");
                assertEquals(0, fromGrip.subtract(blade.scale(along / length)).length(), 1e-9,
                        spawn + " should lie on the shotel's line");
                least = Math.min(least, along);
                most = Math.max(most, along);
            }
            assertTrue(most - least >= 0.8 * length, "the bone should span the shotel's length, spans "
                    + (most - least) + " of " + length);
        }
    }

    @Nested
    class TheBonesPath {

        private final Vec3 spawn = new Vec3(2.3, 64.3, 3.1);
        private final Vec3 outward = new Vec3(0, 0, 1);
        private final Vec3 palm = new Vec3(1.8, 63.9, 3.3);
        private final double arrival = ShotelScatters.arrivalAgeOf(5);

        @Test
        void itDriftsAwayFromWhereItSpawned() {
            double last = 0;
            for (double age = 0.5; age <= ShotelScatters.DRIFT_TICKS; age += 0.5) {
                double away = ShotelScatters.pathAt(spawn, outward, palm, age, arrival).distanceTo(spawn);
                assertTrue(away > last, "at age " + age + " the bone should stand farther from its spawn");
                last = away;
            }
        }

        @Test
        void itThenPullsInAndArrivesAtThePalm() {
            double last = Double.MAX_VALUE;
            for (double age = ShotelScatters.DRIFT_TICKS + 0.5; age < arrival; age += 0.5) {
                double left = ShotelScatters.pathAt(spawn, outward, palm, age, arrival).distanceTo(palm);
                assertTrue(left < last, "at age " + age + " the bone should stand nearer the palm");
                last = left;
            }
            assertEquals(0, ShotelScatters.pathAt(spawn, outward, palm, arrival, arrival).distanceTo(palm), DELTA);
        }

        @Test
        void itArrivesWhereThePalmHasMoved() {
            Vec3 moved = palm.add(0.7, 0.1, -0.4);
            double midPull = (ShotelScatters.DRIFT_TICKS + arrival) / 2;
            Vec3 before = ShotelScatters.pathAt(spawn, outward, palm, midPull, arrival);
            Vec3 after = ShotelScatters.pathAt(spawn, outward, moved, midPull, arrival);

            assertTrue(after.distanceTo(before) > DELTA, "the palm moving mid-pull should move the bone with it");
            assertEquals(0, ShotelScatters.pathAt(spawn, outward, moved, arrival, arrival).distanceTo(moved), DELTA);
        }
    }

    @Test
    void thePalmBlobSwellsBackInAsTheBoneArrives() {
        assertEquals(0f, ShotelScatters.swellAt(0), "the palm blob should show nothing at the dismissal");
        float last = 0f;
        for (int tick = 0; tick <= ShotelScatters.LAST_ARRIVAL_TICKS + 4; tick++) {
            for (float partialTick : new float[] {0f, 0.25f, 0.5f, 0.75f}) {
                double age = tick + partialTick;
                float swell = ShotelScatters.swellAt(age);
                assertTrue(swell >= last, "the swell should never step back, at age " + age);
                assertTrue(swell <= 1f, "the swell should never pass the rest size, at age " + age);
                if (age >= ShotelScatters.LAST_ARRIVAL_TICKS) {
                    assertEquals(1f, swell, "the palm blob should stand at its rest size once the bone has arrived");
                }
                last = swell;
            }
        }
        assertTrue(ShotelScatters.swellAt(ShotelScatters.arrivalAgeOf(ShotelScatters.BONES / 2)) > 0f
                && ShotelScatters.swellAt(ShotelScatters.arrivalAgeOf(ShotelScatters.BONES / 2)) < 1f,
                "the swell should rise while the bone arrives, not pop in");
    }
}
