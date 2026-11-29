package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.ability.program.WindStep;
import com.mercuriusxeno.goo.client.particle.SnowflakeParticle;
import com.mercuriusxeno.goo.throwing.ConeShape;
import com.mercuriusxeno.goo.throwing.StreamCone;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A wind line's path: it rushes straight along its axis, swaying slightly,
 * then curls out from the cone in a tight spiral facing back along the look,
 * its head slowing as it closes on the curl's center, which it reaches as
 * the line ends, the tail drawing in to meet it; and a blown line leaves
 * within the cone.
 */
class WindLinesTest {

    private static final double EPSILON = 1e-9;
    private static final int RGB = 0xFFFFFF;
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final double STRAIGHT = 6;
    private static final WindLines.Sway SWAYING = new WindLines.Sway(UP.scale(WindLines.SWAY),
            SOUTH.scale(WindLines.SWAY), 0.3, 1.1, 0.2, 0.15);

    /**
     * Every line and mote the wind blows stays inside the cone it is handed, a cone wider across than up and down as
     * a round one (decision spray-abilities-render-procedurally-bound-to-their-cone).
     */
    @Nested
    class BoundToTheCone {

        private static final int DRAWS = 300;
        private static final int FLAKE_DRAWS = 60;
        private final SprayCone flat = new SprayCone(new Vec3(2, 64, -3), new Vec3(1, -0.3, 0.4).normalize(),
                new ConeShape(50, 8, false), 7);

        private boolean inside(Vec3 point) {
            return StreamCone.contains(flat.apex(), flat.axis(), flat.reach() + EPSILON, flat.shape(), point);
        }

        @Test
        void everyColdAndGustLineStartsAndEndsInsideTheConeAndItsReach() {
            for (String ability : new String[] {"frost_cold", "typhoon_gust"}) {
                WindStep wind = Inward.windOf(ability);
                RandomSource random = RandomSource.create(4711L);
                for (int draw = 0; draw < DRAWS; draw++) {
                    WindLines.Line line = WindLines.lineIn(flat, random, wind, 0L);
                    for (double age = 0; age <= WindLines.lifeOf(line); age++) {
                        Vec3 at = WindLines.pathPoint(line, age);
                        assertTrue(inside(at), ability + " line " + draw + " at age " + age + " stands outside: " + at);
                    }
                }
            }
        }

        @Test
        void everySnowflakeAColdLineDropsFliesItsWholeLifeInsideTheConeAndItsReach() {
            WindStep wind = Inward.windOf("frost_cold");
            RandomSource random = RandomSource.create(4714L);
            for (int draw = 0; draw < FLAKE_DRAWS; draw++) {
                WindLines.Line line = WindLines.lineIn(flat, random, wind, 0L);
                float phase = random.nextFloat() * (float) (2 * Math.PI);
                for (int dropped = 0; dropped < WindLines.LIFE_TICKS; dropped++) {
                    SnowflakeParticle.Flight flight = WindLines.snowflakeDropOf(line, dropped);
                    for (int age = 0; age < SnowflakeParticle.LONGEST_LIFE; age++) {
                        flight = SnowflakeParticle.flown(flight, SnowflakeParticle.swingAt(phase, age), line.cone());
                        assertTrue(inside(flight.at()), "the flake line " + draw + " dropped at age " + dropped
                                + " stands outside at its age " + age + ": " + flight.at());
                    }
                }
            }
        }

        @Test
        void everyVacuumLineStartsInsideTheConeAndRunsTowardTheApex() {
            WindStep wind = Inward.windOf("void_vacuum");
            RandomSource random = RandomSource.create(4712L);
            for (int draw = 0; draw < DRAWS; draw++) {
                WindLines.Line line = WindLines.lineIn(flat, random, wind, 0L);
                Vec3 start = WindLines.pathPoint(line, 0);
                Vec3 end = WindLines.pathPoint(line, WindLines.arrivalTicks(line));
                assertTrue(inside(start), "line " + draw + " starts outside: " + start);
                assertTrue(end.distanceTo(flat.apex()) < start.distanceTo(flat.apex()),
                        "line " + draw + " should end nearer the apex than it starts");
                for (double age = -WindLines.TAIL_TICKS; age <= WindLines.lifeOf(line); age++) {
                    assertTrue(inside(WindLines.pathPoint(line, age)), "line " + draw + " leaves at age " + age);
                }
            }
        }

        @Test
        void everyVoidMoteStartsInsideTheConeAndItsReach() {
            RandomSource random = RandomSource.create(4713L);
            for (int draw = 0; draw < DRAWS; draw++) {
                Vec3 start = WindLines.moteStart(flat, random);
                assertTrue(inside(start), "mote " + draw + " starts outside: " + start);
            }
        }
    }

    /**
     * operator ruling: "the cold spray from the blob has the same problem that the decay and mycosis sprays had"
     * every-ability-casts-from-the-lifted-palm-blob: a line blown from the lifted blob leaves it where it stands
     */
    @Nested
    class LeavesTheBlobWhereItStands {

        private final Vec3 blownFrom = new Vec3(2, 65, 3);
        /** Where the blob stands a frame later, the caster having run on half a block. */
        private final Vec3 blobNow = new Vec3(2.5, 65, 3);

        private WindLines.Line blown() {
            return new WindLines.Line(blownFrom, EAST, SOUTH, EAST.cross(SOUTH), STRAIGHT, WindLines.Sway.NONE, 1, 0f,
                    true, 0L);
        }

        @Test
        void aFreshLineFromTheBlobStartsAtTheBlobWhereItStandsNow() {
            WindLines.Line line = blown().followingTheBlob();

            assertEquals(blobNow, blownFrom.add(WindLines.followShift(line, 0, blobNow)),
                    "a line just blown should start at the blob where it stands now");
        }

        @Test
        void partWayThroughItsFirstTickTheLineEasesFromTheBlobToWhereItWasBlown() {
            WindLines.Line line = blown().followingTheBlob();
            Vec3 start = blownFrom.add(WindLines.followShift(line, 0.5, blobNow));

            assertTrue(start.x > blownFrom.x && start.x < blobNow.x, "half a tick on the line's start " + start
                    + " should stand between where it was blown and the blob");
        }

        @Test
        void aTickOnTheLineFliesFreeWhereItWasBlown() {
            assertEquals(Vec3.ZERO, WindLines.followShift(blown().followingTheBlob(), 1, blobNow));
        }

        @Test
        void aLineNotFromTheBlobStaysWhereItWasBlown() {
            assertEquals(Vec3.ZERO, WindLines.followShift(blown(), 0, blobNow));
        }
    }

    /** A line blown straight along the look, twisting out south first. */
    private static WindLines.Line line(WindLines.Sway sway) {
        return new WindLines.Line(Vec3.ZERO, EAST, SOUTH, EAST.cross(SOUTH), STRAIGHT, sway, 1, 0f, true, 0L);
    }

    /**
     * Vacuum's wind runs inward: each line starts inside the cone and its head
     * closes on the blob, while every other wind still rushes out
     * (decision vacuum-streaks-wind-lines-inward-to-the-glove).
     */
    @Nested
    class Inward {

        private final WindLines.Line inward = new WindLines.Line(Vec3.ZERO, EAST, SOUTH, EAST.cross(SOUTH), STRAIGHT,
                SWAYING, 1, 0f, false, 0L, true);

        @Test
        void anInwardLinesHeadClosesOnTheBlobUntilItArrives() {
            double arrival = WindLines.arrivalTicks(inward);
            for (int tick = 1; tick <= arrival; tick++) {
                assertTrue(WindLines.pathPoint(inward, tick).length() < WindLines.pathPoint(inward, tick - 1).length(),
                        "tick " + tick + " should stand nearer the blob");
            }
            assertEquals(0, WindLines.pathPoint(inward, arrival).length(), EPSILON);
        }

        @Test
        void anOutwardLinesHeadDrawsAwayFromTheGloveAlongItsLife() {
            WindLines.Line outward = line(WindLines.Sway.NONE);
            for (int tick = 1; tick <= WindLines.LIFE_TICKS; tick++) {
                assertTrue(WindLines.pathPoint(outward, tick).length() > WindLines.pathPoint(outward, tick - 1).length(),
                        "tick " + tick + " should stand farther from the glove");
            }
        }

        @Test
        void theWindStepReadsInwardOnVacuumAlone() {
            assertTrue(windOf("void_vacuum").inward(), "Vacuum's wind runs inward");
            assertFalse(windOf("frost_cold").inward(), "Cold's wind runs out");
            assertFalse(windOf("typhoon_gust").inward(), "Gust's wind runs out");
        }

        // vacuum-wind-lines-run-straight-and-far-in-void-colors-with-motes
        @Test
        void anInwardLineRunsItsCourseWithNoSway() {
            WindLines.Line steady = new WindLines.Line(Vec3.ZERO, EAST, SOUTH, EAST.cross(SOUTH), STRAIGHT,
                    WindLines.Sway.NONE, 1, 0f, false, 0L, true);
            for (int tick = 0; tick <= WindLines.LIFE_TICKS; tick++) {
                assertEquals(0, WindLines.pathPoint(inward, tick).distanceTo(WindLines.pathPoint(steady, tick)),
                        EPSILON, "tick " + tick + " sways off course");
            }
        }

        @Test
        void anOutwardLineStillSways() {
            double most = 0;
            for (int tick = 0; tick <= WindLines.LIFE_TICKS; tick++) {
                most = Math.max(most, WindLines.pathPoint(line(SWAYING), tick)
                        .distanceTo(WindLines.pathPoint(line(WindLines.Sway.NONE), tick)));
            }
            assertTrue(most > EPSILON, "an outward line should sway off its course");
        }

        @Test
        void anInwardLineTurnsGentlyOneWayAboutTheConesAxis() {
            double about = 0.7;
            Vec3 outward = WindLines.radial(EAST, about);
            Vec3 across = EAST.cross(outward).normalize();
            WindLines.Line tilted = new WindLines.Line(Vec3.ZERO, WindLines.tilt(EAST, Math.toRadians(15), about),
                    outward, across, STRAIGHT, WindLines.Sway.NONE, 1, 0f, false, 0L, true);
            double start = angleAbout(tilted, 0, outward, across);
            double last = start;
            double direction = 0;
            for (int tick = 1; tick < WindLines.arrivalTicks(tilted); tick++) {
                double angle = angleAbout(tilted, tick, outward, across);
                double turned = angle - last;
                assertTrue(direction == 0 || Math.signum(turned) == direction, "tick " + tick + " turns back");
                direction = direction == 0 ? Math.signum(turned) : direction;
                last = angle;
            }
            double total = Math.abs(last - start);
            // operator ruling: twist just slightly less, a flatter curve
            assertTrue(total > 0 && total <= 0.12 * 2 * Math.PI, "the twist turns " + Math.toDegrees(total) + " degrees");
        }

        /**
         * Vacuum's streak is Gust's streak played toward the blob
         * (decision vacuum-wind-lines-are-gusts-streaks-flying-into-the-blob).
         */
        @Nested
        class GustsStreakIntoTheBlob {

            private static final double RANGE = 8;
            private static final double SPREAD = 0.3;
            private final Vec3 blob = new Vec3(2, 64, -3);
            private final WindLines.Line gusts = new WindLines.Line(blob, EAST, SOUTH, EAST.cross(SOUTH),
                    WindLines.runOf(RANGE, SPREAD), WindLines.Sway.NONE, 1, 0f, false, 0L);
            private final WindLines.Line vacuums = new WindLines.Line(blob, EAST, SOUTH, EAST.cross(SOUTH),
                    WindLines.runOf(RANGE, SPREAD), SWAYING, 1, 0f, false, 0L, true);

            private double gustsRun() {
                return gustsReachAt(WindLines.LIFE_TICKS);
            }

            /** How far along its axis Gust's head stands from the glove. */
            private double gustsReachAt(double age) {
                return WindLines.pathPoint(gusts, age).subtract(blob).dot(EAST);
            }

            /** Gust's pace as its head leaves the glove, in blocks a tick. */
            private double gustsLaunchPace() {
                double instant = 1e-6;
                return gustsReachAt(instant) / instant;
            }

            /** How far Vacuum's head stands from the blob it was blown from. */
            private double vacuumsReachAt(double age) {
                return WindLines.pathPoint(vacuums, age).distanceTo(blob);
            }

            // operator rulings: launch fast, hold pace into the blob, no weird delay; then 1.4 times as fast
            @Test
            void anInwardLineLeavesItsFarEndAtOnePointFourTimesGustsLaunchPaceAndHoldsItIntoTheBlob() {
                double arrival = WindLines.arrivalTicks(vacuums);
                assertEquals(gustsRun(), vacuumsReachAt(0), EPSILON, "Vacuum's streak should start as far out as Gust's ends");
                for (int tick = 1; tick <= arrival; tick++) {
                    assertEquals(1.4 * gustsLaunchPace(), vacuumsReachAt(tick - 1) - vacuumsReachAt(tick), 1e-4,
                            "tick " + tick + " should close on the blob at 1.4 times Gust's launch pace");
                }
                assertEquals(0, vacuumsReachAt(arrival), EPSILON, "Vacuum's head should land on the blob");
                assertTrue(WindLines.lifeOf(vacuums) > arrival, "the streak should live on past its head's arrival");
                assertEquals(0, vacuumsReachAt(WindLines.lifeOf(vacuums)), EPSILON, "the head stays on the blob");
            }

            // operator ruling: each streak's end follows the blob where it stands now
            @Test
            void anInwardLineShiftsOntoTheBlobWhereItStandsNow() {
                Vec3 blobNow = blob.add(0.6, 0.1, -0.4);
                WindLines.Line following = vacuums.followingTheBlob();
                for (double age : new double[] {0, 5, 20, WindLines.arrivalTicks(vacuums)}) {
                    assertEquals(blobNow.subtract(blob), WindLines.followShift(following, age, blobNow),
                            "at age " + age + " the streak should be drawn about the blob where it stands now");
                }
            }

            @Test
            void anInwardLineDrawsAtGustsLaunchBrightnessFromItsFirstTickWithItsTailWhole() {
                assertEquals(headAlpha(gusts, 0), headAlpha(vacuums, 0), "no faint start");
                assertEquals(WindLines.TAIL_TICKS, WindLines.tailLagOf(vacuums, 0), EPSILON, "its tail whole");
                assertTrue(vacuumsReachAt(-WindLines.TAIL_TICKS) > vacuumsReachAt(0),
                        "its tail should trail out beyond its far end on its first tick");
            }

            @Test
            void anInwardLineDrawsAtGustsWidth() {
                assertEquals(List.of(WindLines.LINE_WIDTH), drawnWidths(gusts, 10));
                assertEquals(List.of(WindLines.LINE_WIDTH), drawnWidths(vacuums, 10));
            }

            /** The distinct widths a line's vertices draw at, seen by a caster standing at the blob it leaves. */
            private static List<Float> drawnWidths(WindLines.Line line, double age) {
                RecordedLineVertices drawn = new RecordedLineVertices();
                WindLines.drawLine(drawn.lines(), line.origin(), line, age, Vec3.ZERO);
                return drawn.widths().stream().distinct().toList();
            }

            private static int headAlpha(WindLines.Line line, double age) {
                return WindLines.trailColor(line, (float) (age / WindLines.LIFE_TICKS), 0f) >>> 24;
            }
        }

        private static double angleAbout(WindLines.Line line, int tick, Vec3 outward, Vec3 across) {
            Vec3 head = WindLines.pathPoint(line, tick);
            return Math.atan2(head.dot(across), head.dot(outward));
        }

        @Test
        void aLineDrawsBetweenTheTwoColorsItCarries() {
            WindStep.LineColors voidPair = new WindStep.LineColors(0x7A52B0, 0xB48CE8);
            for (WindStep.LineColors colors : new WindStep.LineColors[] {WindStep.LineColors.WIND, voidPair}) {
                assertEquals(colors.light(), WindLines.trailColor(colored(0f, colors), 0f, 0f) & RGB);
                assertEquals(colors.dark(), WindLines.trailColor(colored(1f, colors), 0f, 0f) & RGB);
            }
        }

        @Test
        void vacuumsLinesCarryColorsOfTheirOwnAndColdsAndGustsTheWinds() {
            assertTrue(!WindStep.LineColors.WIND.equals(windOf("void_vacuum").colors()), "Vacuum draws the wind's white");
            assertEquals(WindStep.LineColors.WIND, windOf("frost_cold").colors());
            assertEquals(WindStep.LineColors.WIND, windOf("typhoon_gust").colors());
        }

        /** vacuum-motes-fly-loose-from-the-cone-to-the-blob */
        @Test
        void aVoidMoteStartsAtARandomPointInsideTheStreamsCone() {
            Vec3 blob = new Vec3(2, 64, -3);
            Vec3 look = new Vec3(1, -0.3, 0.4).normalize();
            SprayCone gust = new SprayCone(blob, look, ConeShape.round(40), 8);
            RandomSource random = RandomSource.create(1168L);
            double halfAngle = Math.toRadians(gust.shape().sideDegrees() / 2);
            Set<Vec3> drawn = new HashSet<>();
            for (int draw = 0; draw < 200; draw++) {
                Vec3 start = WindLines.moteStart(gust, random);
                Vec3 out = start.subtract(blob);
                assertTrue(out.length() > 0 && out.length() <= gust.reach() + EPSILON,
                        "mote " + draw + " starts " + out.length() + " blocks out");
                assertTrue(Math.acos(Math.clamp(out.normalize().dot(look), -1, 1)) <= halfAngle + EPSILON,
                        "mote " + draw + " starts outside the cone's half angle");
                drawn.add(start);
            }
            assertEquals(200, drawn.size(), "every draw should start somewhere new");
        }

        @Test
        void voidMotesRideVacuumsLinesAloneAndSnowflakesColdsAlone() {
            assertTrue(windOf("void_vacuum").voidMotes() && !windOf("void_vacuum").snowflakes());
            assertTrue(windOf("frost_cold").snowflakes() && !windOf("frost_cold").voidMotes());
            assertFalse(windOf("typhoon_gust").snowflakes() || windOf("typhoon_gust").voidMotes());
        }

        private static WindLines.Line colored(float gray, WindStep.LineColors colors) {
            return new WindLines.Line(Vec3.ZERO, EAST, SOUTH, EAST.cross(SOUTH), STRAIGHT, WindLines.Sway.NONE, 1,
                    gray, false, 0L, true, colors);
        }

        static WindStep windOf(String ability) {
            return AbilityJson.decode(ability).behaviors().stream().filter(WindStep.class::isInstance)
                    .map(WindStep.class::cast).findFirst().orElseThrow();
        }
    }

    @Nested
    class Path {

        @Test
        void theHeadRushesStraightAlongItsAxisFirst() {
            Vec3 head = WindLines.pathPoint(line(WindLines.Sway.NONE), WindLines.STRAIGHT_TICKS / 2);
            assertEquals(STRAIGHT * WindLines.launched(0.5), head.x, EPSILON);
            assertEquals(0, Math.hypot(head.y, head.z), EPSILON);
        }

        // cold-wind-thickens-launches-faster-and-roars
        @Test
        void theHeadLaunchesFasterThanItsAveragePaceThenSlows() {
            double step = 1e-6;
            assertEquals(1 + WindLines.LAUNCH_SURGE, WindLines.launched(step) / step, 1e-4);
            assertEquals(1, WindLines.launched(1), EPSILON);
            assertTrue(WindLines.launched(1) - WindLines.launched(1 - step) < step, "it slows before it curls");
        }

        /** The most the head's heading may turn from one tick to the next: no corner, only a gentle bend. */
        private static final double MOST_TURN_PER_TICK = Math.toRadians(8);
        /** The most the head's heading may stand off its axis anywhere: a slight twist, never square to it. */
        private static final double MOST_OFF_AXIS = Math.toRadians(45);

        @Test
        void theHeadNeverTurnsACorner() {
            WindLines.Line line = line(WindLines.Sway.NONE);
            for (int tick = 1; tick < WindLines.LIFE_TICKS; tick++) {
                Vec3 before = heading(line, tick - 1);
                Vec3 after = heading(line, tick);
                double turn = Math.acos(Math.clamp(before.dot(after), -1, 1));
                assertTrue(turn < MOST_TURN_PER_TICK, "tick " + tick + " turns " + Math.toDegrees(turn) + " degrees");
            }
        }

        @Test
        void theHeadKeepsHeadingAlongItsAxisAsItTwists() {
            WindLines.Line line = line(WindLines.Sway.NONE);
            for (int tick = 0; tick < WindLines.LIFE_TICKS; tick++) {
                double offAxis = Math.acos(Math.clamp(heading(line, tick).dot(EAST), -1, 1));
                assertTrue(offAxis < MOST_OFF_AXIS, "tick " + tick + " heads " + Math.toDegrees(offAxis) + " off");
            }
        }

        @Test
        void theTwistStaysSlight() {
            WindLines.Line line = line(WindLines.Sway.NONE);
            Vec3 end = WindLines.pathPoint(line, WindLines.LIFE_TICKS);
            assertEquals(WindLines.TWIST_RADIUS, Math.hypot(end.y, end.z), EPSILON);
            assertTrue(WindLines.TWIST_TURNS < 1, "less than a turn");
        }

        @Test
        void theHeadSlowsAsItTwistsButStillAdvances() {
            WindLines.Line line = line(WindLines.Sway.NONE);
            double rushing = WindLines.pathPoint(line, 2).distanceTo(WindLines.pathPoint(line, 1));
            double fading = WindLines.pathPoint(line, WindLines.LIFE_TICKS)
                    .distanceTo(WindLines.pathPoint(line, WindLines.LIFE_TICKS - 1));
            assertTrue(fading < rushing, "the head slows as it twists");
            assertTrue(WindLines.pathPoint(line, WindLines.LIFE_TICKS).x
                    > WindLines.pathPoint(line, WindLines.LIFE_TICKS - 1).x, "it still advances as it fades");
        }

        private static Vec3 heading(WindLines.Line line, double tick) {
            return WindLines.pathPoint(line, tick + 1).subtract(WindLines.pathPoint(line, tick)).normalize();
        }
    }

    @Nested
    class Sway {

        @Test
        void aLineLeavesTheGloveOnCourse() {
            assertEquals(0, WindLines.swayAt(line(SWAYING), 0).length(), EPSILON);
        }

        @Test
        void theSwayStaysSlight() {
            for (int tick = 0; tick <= WindLines.LIFE_TICKS; tick++) {
                assertTrue(WindLines.swayAt(line(SWAYING), tick).length() <= 2 * WindLines.SWAY + EPSILON);
            }
        }

        @Test
        void theSwayGrowsFromTheGlove() {
            double near = WindLines.swayAt(line(SWAYING), 1).length();
            double maxNear = 2 * WindLines.SWAY / WindLines.STRAIGHT_TICKS;
            assertTrue(near <= maxNear + EPSILON, "near the glove the sway is a sliver of its reach");
        }
    }

    @Nested
    class Tail {

        @Test
        void theTailTrailsWholeWhileTheLineRushesStraight() {
            assertEquals(WindLines.TAIL_TICKS, WindLines.tailLag(WindLines.STRAIGHT_TICKS), EPSILON);
        }

        @Test
        void theTailMeetsTheHeadAsTheLineEnds() {
            assertEquals(0, WindLines.tailLag(WindLines.LIFE_TICKS), EPSILON);
            assertTrue(WindLines.tailLag(WindLines.LIFE_TICKS - 2) < WindLines.TAIL_TICKS);
        }
    }

    @Test
    void aTiltedLineLeavesWithinItsAngleOfTheLook() {
        double off = Math.toRadians(8);
        Vec3 tilted = WindLines.tilt(EAST, off, 1.3);
        assertEquals(Math.cos(off), tilted.dot(EAST), EPSILON);
        assertEquals(1, tilted.length(), EPSILON);
    }

    // cold-wind-thins-slows-and-coils: few lines, a slow head, a tight coil at no faster a spin
    @Nested
    class Pace {

        /** The last spin: one turn over twelve ticks. */
        private static final double LAST_TURN_PER_TICK = 2 * Math.PI / 12;
        /** The earlier straight run: 60% of an 18-tick life, its head crossing it at an even pace. */
        private static final double EARLIER_STRAIGHT_TICKS = 18 * 0.6;

        @Test
        void aboutFourInTenHeldTicksBlowALine() {
            int blown = 0;
            for (long tick = 1; tick <= 100; tick++) {
                blown += WindLines.blowsOn(tick) ? 1 : 0;
            }
            assertEquals(45, blown);
        }

        // cold-wind-slows-down, cold-wind-thins-slows-and-coils
        @Test
        void theHeadTravelsSlowerEachTickThanTheEarlierEvenPace() {
            double earlierShareEachTick = 1 / EARLIER_STRAIGHT_TICKS;
            for (int tick = 0; tick < WindLines.STRAIGHT_TICKS; tick++) {
                double travelled = WindLines.launched((tick + 1) / WindLines.STRAIGHT_TICKS)
                        - WindLines.launched(tick / WindLines.STRAIGHT_TICKS);
                assertTrue(travelled < earlierShareEachTick, "tick " + tick + " travels " + travelled);
            }
        }

        @Test
        void aLineLivesFiftyTicks() {
            assertEquals(50, WindLines.LIFE_TICKS);
        }

        @Test
        void theTwistSpinsNoFasterThanTheLastCoil() {
            assertTrue(WindLines.TWIST_TURNS * 2 * Math.PI / WindLines.TWIST_TICKS <= LAST_TURN_PER_TICK,
                    "no faster a spin");
        }
    }

    // cold-wind-fades-on-release
    @Test
    void theWindFadesEvenlyToNothingOnceLetGo() {
        assertEquals(WindLines.WIND_VOLUME, WindLines.windVolume(0), 1e-6);
        assertEquals(WindLines.WIND_VOLUME * (1 - 5f / WindLines.WIND_FADE_TICKS), WindLines.windVolume(5), 1e-6);
        assertTrue(WindLines.windVolume(1) < WindLines.WIND_VOLUME && WindLines.windVolume(1) > 0);
        assertEquals(0, WindLines.windVolume(WindLines.WIND_FADE_TICKS), 1e-6);
    }

    /**
     * The vertices a line draws: its straight run in a few segments carrying its sway's bend, its curl at the
     * tail's spacing, and Vacuum's twisting line at that spacing its whole run.
     * wind-lines-draw-straight-runs-as-one-segment
     */
    @Nested
    class DrawnVertices {

        /** How near a drawn vertex stands to its path point, the float a vertex carries allowing. */
        private static final double VERTEX_EPSILON = 1e-4;
        private final RecordedLineVertices drawn = new RecordedLineVertices();

        @Test
        void aLineStillOnItsStraightRunDrawsFourSegmentsFadingAlongThem() {
            WindLines.Line line = line(SWAYING);
            double age = 10;
            float life = (float) (age / WindLines.LIFE_TICKS);
            double lag = WindLines.tailLag(age);

            WindLines.drawLine(drawn.lines(), Vec3.ZERO, line, age, Vec3.ZERO);

            assertEquals(2 * WindLines.STRAIGHT_SEGMENTS, drawn.positions().size());
            for (int vertex = 0; vertex < drawn.positions().size(); vertex++) {
                int point = (vertex + 1) / 2;
                float tail = (float) point / WindLines.STRAIGHT_SEGMENTS;
                assertNear(WindLines.pathPoint(line, age - tail * lag), drawn.positions().get(vertex), vertex);
                assertEquals(WindLines.trailColor(line, life, tail) >>> 24, drawn.colors().get(vertex) >>> 24,
                        "vertex " + vertex + " should fade to its point's tail share");
            }
        }

        @Test
        void aCurlingLineDrawsItsCurlAtTheTailsSpacingAndItsStraightPartInFourSegments() {
            WindLines.Line line = line(SWAYING);
            double age = WindLines.STRAIGHT_TICKS + 5;
            double lag = WindLines.tailLag(age);
            List<Vec3> expected = new ArrayList<>();
            int sample = 0;
            while (age - (double) sample / WindLines.TAIL_SAMPLES * lag > WindLines.STRAIGHT_TICKS) {
                expected.add(WindLines.pathPoint(line, age - (double) sample / WindLines.TAIL_SAMPLES * lag));
                sample++;
                expected.add(WindLines.pathPoint(line, age - (double) sample / WindLines.TAIL_SAMPLES * lag));
            }
            double straightFrom = age - (double) sample / WindLines.TAIL_SAMPLES * lag;
            double tailEnd = age - lag;
            for (int segment = 0; segment < WindLines.STRAIGHT_SEGMENTS; segment++) {
                expected.add(WindLines.pathPoint(line,
                        straightFrom + (tailEnd - straightFrom) * segment / WindLines.STRAIGHT_SEGMENTS));
                expected.add(WindLines.pathPoint(line,
                        straightFrom + (tailEnd - straightFrom) * (segment + 1) / WindLines.STRAIGHT_SEGMENTS));
            }

            WindLines.drawLine(drawn.lines(), Vec3.ZERO, line, age, Vec3.ZERO);

            assertTrue(sample > 0 && straightFrom > tailEnd, "the tail should reach back before the curl");
            assertEquals(expected.size(), drawn.positions().size());
            for (int vertex = 0; vertex < expected.size(); vertex++) {
                assertNear(expected.get(vertex), drawn.positions().get(vertex), vertex);
            }
        }

        @Test
        void anInwardLineDrawsItsWholeTwistingRunAtTheTailsSpacing() {
            WindLines.Line inward = new WindLines.Line(Vec3.ZERO, EAST, SOUTH, EAST.cross(SOUTH), STRAIGHT,
                    SWAYING, 1, 0f, false, 0L, true);

            WindLines.drawLine(drawn.lines(), Vec3.ZERO, inward, 10, Vec3.ZERO);

            assertEquals(2 * WindLines.TAIL_SAMPLES, drawn.positions().size());
        }

        // wind-line-width-falls-by-root-of-distance
        @ParameterizedTest
        @ValueSource(doubles = {2, 32, 200})
        void eachVertexThinsByTheRootOfItsDistancePastEightBlocksToOnePixel(double cameraAbove) {
            WindLines.drawLine(drawn.lines(), new Vec3(0, cameraAbove, 0), line(SWAYING), 10, Vec3.ZERO);

            assertFalse(drawn.positions().isEmpty());
            for (int vertex = 0; vertex < drawn.positions().size(); vertex++) {
                double distance = drawn.positions().get(vertex).length();
                double width = Math.max(3.5 * Math.sqrt(8 / Math.max(distance, 8)), 1.0);
                assertEquals(width, drawn.widths().get(vertex), 1e-4,
                        "vertex " + vertex + " " + distance + " blocks from the camera");
            }
        }

        private static void assertNear(Vec3 expected, Vec3 actual, int vertex) {
            assertEquals(0, expected.distanceTo(actual), VERTEX_EPSILON,
                    "vertex " + vertex + " should stand at " + expected + " but stands at " + actual);
        }
    }
}
