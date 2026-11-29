package com.mercuriusxeno.goo.client.ability;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mercuriusxeno.goo.client.GooRenderUtil;
import com.mercuriusxeno.goo.client.RecordingVertexConsumer;
import com.mercuriusxeno.goo.client.throwing.GooFlightRenderer;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2fc;
import org.joml.Vector3f;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * The slimy foot a lifted blob reaches toward a sensed ore: drawn at its
 * drift's center, the cone's axis, its tip lies along the line from the blob
 * to the ore in the level's pass and the hand's pass alike, for an ore up,
 * down, ahead, behind, left and right of the blob, and it submits no quad
 * with no ore sensed; it draws as one connected tapered piece reaching 4.5 of
 * the blob's half edges; its target hops at random in the 30 degree cone;
 * the tip never leaves the cone and never jumps; above the hand in first
 * person the drift carries the tip past the cuboid's outline on the screen
 * within every 3 seconds in each of the view's 26 directions; and the drift
 * centers of any two of them lie apart on the screen as first person draws
 * them. A drawn tip is the drawn vertex farthest from the blob's center.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-drifts-in-a-cone-toward-the-ore
 * decision slimy-foot-points-every-direction-and-clears-the-cuboid
 * decision slimy-foot-is-one-tapered-pseudopod
 */
class SlimyFootTest {

    private static final double MOST_DEGREES = 10;
    private static final double CONE_DEGREES = 30;
    private static final double ORE_OFF = 12;
    /** Frames the client draws each tick: sixty a second. */
    private static final double FRAMES_A_TICK = 3;
    private static final double START = 1_000;
    private static final double EXACT_DEGREES = 1e-3;
    /** The level's blob's greatest half edge: a flight shell's at the palm's rest size, at its greatest beat. */
    private static final float LEVEL_HALF_EDGE = GooFlightRenderer.SHELL_HW * LiftedPalmBlob.FLIGHT_SIZE_OF_PALM_REST
            * LiftedPalmBlob.LIFTED_GREATEST;
    /** The hand pass's blob's greatest half edge in the glove's model, at its greatest beat. */
    private static final float MODEL_HALF_EDGE = GooFlightRenderer.SHELL_HW * LiftedPalmBlob.LIFTED_GREATEST;

    static Stream<Vec3> sixWays() {
        return Stream.of(new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1),
                new Vec3(1, 0, 0), new Vec3(-1, 0, 0)).map(way -> way.scale(ORE_OFF));
    }

    /** The level's pass: a caster's blob drawn at its place, turned with its caster's look. */
    @Nested
    class InTheLevel {

        private static final Vec3 BLOB = new Vec3(3.2, 64.5, -7.9);
        private final Quaternionf facing = LiftedPalmBlob.facingTheLook(25f, 140f);

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.client.ability.SlimyFootTest#sixWays")
        void theFootAtItsDriftsCenterReachesAlongTheLineFromTheBlobToTheOre(Vec3 way) {
            List<RecordingVertexConsumer.Vertex> drawn = drawnAtTheBlob(SlimyFoot.inTheLevel(BLOB, BLOB.add(way),
                    facing, LEVEL_HALF_EDGE, FootDrift.Bend.CENTERED));

            assertFalse(drawn.isEmpty(), "the foot draws");
            Vec3 tipLine = farthestFrom(BLOB, drawn).subtract(BLOB);
            assertTrue(degreesBetween(tipLine, way) < MOST_DEGREES,
                    "degrees from the line to the ore " + degreesBetween(tipLine, way));
        }

        @Test
        void withNoOreSensedTheFootSubmitsNoQuad() {
            assertEquals(0, drawnAtTheBlob(SlimyFoot.inTheLevel(BLOB, null, facing, LEVEL_HALF_EDGE,
                    FootDrift.Bend.CENTERED)).size());
        }

        private List<RecordingVertexConsumer.Vertex> drawnAtTheBlob(SlimyFoot.Spine spine) {
            PoseStack pose = new PoseStack();
            pose.translate(BLOB.x, BLOB.y, BLOB.z);
            pose.rotate(facing);
            return recorded(c -> SlimyFoot.emit(pose.last(), c, GooTypes.CRYSTAL, spine, LEVEL_HALF_EDGE));
        }
    }

    /** The hand's pass: the local player's blob drawn in the glove's model, turned in it. */
    @Nested
    class InTheHand {

        /** The glove's model onto the hand pass, turned, offset and scaled evenly. */
        private final Matrix4f toHandPass = new Matrix4f().translate(0.3f, -0.4f, -0.9f)
                .rotateXYZ(0.2f, 1.1f, -0.4f).scale(0.6f);
        private final Quaternionf turn = new Quaternionf().rotationXYZ(0.7f, -0.3f, 1.4f);
        private final Vector3f blobInModel = new Vector3f(0.5f, 0.4f, 0.1f);
        private final Vec3 blobInHand = new Vec3(toHandPass.transformPosition(new Vector3f(blobInModel)));

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.client.ability.SlimyFootTest#sixWays")
        void theFootAtItsDriftsCenterReachesAlongTheLineFromTheBlobToTheOre(Vec3 way) {
            List<RecordingVertexConsumer.Vertex> drawn = drawnAtTheBlob(SlimyFoot.inTheHand(toHandPass, turn,
                    blobInHand.toVector3f(), blobInHand.add(way), MODEL_HALF_EDGE, FootDrift.Bend.CENTERED));

            assertFalse(drawn.isEmpty(), "the foot draws");
            Vec3 tipLine = farthestFrom(blobInHand, drawn).subtract(blobInHand);
            assertTrue(degreesBetween(tipLine, way) < MOST_DEGREES,
                    "degrees from the line to the ore " + degreesBetween(tipLine, way));
        }

        @Test
        void withNoOreSensedTheFootSubmitsNoQuad() {
            assertEquals(0, drawnAtTheBlob(SlimyFoot.inTheHand(toHandPass, turn, blobInHand.toVector3f(), null,
                    MODEL_HALF_EDGE, FootDrift.Bend.CENTERED)).size());
        }

        private List<RecordingVertexConsumer.Vertex> drawnAtTheBlob(SlimyFoot.Spine spine) {
            PoseStack pose = new PoseStack();
            pose.last().pose().set(toHandPass);
            pose.translate(blobInModel.x(), blobInModel.y(), blobInModel.z());
            pose.rotate(turn);
            return recorded(c -> SlimyFoot.emit(pose.last(), c, GooTypes.CRYSTAL, spine, MODEL_HALF_EDGE));
        }
    }

    /**
     * The foot draws as one connected tapered piece: every quad joins one set
     * through edges it shares, its width about the spine never grows from
     * root to tip, and its farthest vertex lies at its reach.
     * decision slimy-foot-is-one-tapered-pseudopod
     */
    @Nested
    class TheFootIsOneTaperedPiece {

        private static final int STATIONS = 12;
        private static final double SAME_POINT = 1e-5;
        private static final double WIDTH_SLACK = 1e-5;
        private static final double REACH_SHARE = 0.01;
        private static final float REACH = SlimyFoot.REACH_IN_HALF_EDGES * LEVEL_HALF_EDGE;
        /** A straight foot along +z, its bend halfway along it. */
        private final SlimyFoot.Spine straight = new SlimyFoot.Spine(new Vector3f(0f, 0f, REACH),
                new Vector3f(0f, 0f, REACH / 2));

        @Test
        void itsQuadsFormOneConnectedMesh() {
            List<RecordingVertexConsumer.Vertex> drawn = drawn();
            int quads = drawn.size() / 4;
            int[] set = new int[quads];
            for (int quad = 0; quad < quads; quad++) {
                set[quad] = quad;
            }
            Map<String, Integer> firstWithEdge = new HashMap<>();
            for (int quad = 0; quad < quads; quad++) {
                for (int corner = 0; corner < 4; corner++) {
                    String edge = edgeKey(drawn.get(quad * 4 + corner), drawn.get(quad * 4 + (corner + 1) % 4));
                    Integer other = firstWithEdge.putIfAbsent(edge, quad);
                    if (other != null) {
                        join(set, quad, other);
                    }
                }
            }
            Set<Integer> sets = new HashSet<>();
            for (int quad = 0; quad < quads; quad++) {
                sets.add(rootOf(set, quad));
            }

            assertTrue(quads > 0, "the foot draws");
            assertEquals(1, sets.size(), "connected sets of quads");
        }

        @Test
        void itsWidthNeverGrowsFromRootToTip() {
            double[] widest = new double[STATIONS];
            boolean[] holdsAVertex = new boolean[STATIONS];
            for (RecordingVertexConsumer.Vertex vertex : drawn()) {
                int station = (int) Math.min(STATIONS - 1, Math.max(0, vertex.z() / REACH * STATIONS));
                widest[station] = Math.max(widest[station], Math.hypot(vertex.x(), vertex.y()));
                holdsAVertex[station] = true;
            }

            // a station the rings step over holds no vertex, so it reads no width of its own
            double before = Double.MAX_VALUE;
            for (int station = 0; station < STATIONS; station++) {
                if (holdsAVertex[station]) {
                    assertTrue(widest[station] <= before + WIDTH_SLACK,
                            "width at station " + station + ", " + widest[station] + ", past the one before, " + before);
                    before = widest[station];
                }
            }
        }

        @Test
        void itsFarthestVertexLiesFourAndAHalfHalfEdgesOut() {
            double farthest = farthestFrom(Vec3.ZERO, drawn()).length();

            assertEquals(REACH, farthest, REACH * REACH_SHARE, "the farthest vertex from the blob's center");
        }

        private List<RecordingVertexConsumer.Vertex> drawn() {
            return recorded(c -> SlimyFoot.emit(new PoseStack().last(), c, GooTypes.CRYSTAL, straight,
                    LEVEL_HALF_EDGE));
        }

        private static String edgeKey(RecordingVertexConsumer.Vertex one, RecordingVertexConsumer.Vertex other) {
            String a = pointKey(one);
            String b = pointKey(other);
            return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
        }

        private static String pointKey(RecordingVertexConsumer.Vertex vertex) {
            return String.format(Locale.ROOT, "%d,%d,%d", Math.round(vertex.x() / SAME_POINT),
                    Math.round(vertex.y() / SAME_POINT), Math.round(vertex.z() / SAME_POINT));
        }

        private static int rootOf(int[] set, int quad) {
            int root = quad;
            while (set[root] != root) {
                root = set[root];
            }
            return root;
        }

        private static void join(int[] set, int one, int other) {
            set[rootOf(set, one)] = rootOf(set, other);
        }
    }

    /**
     * Held, the foot grows from nothing to its length over 10 ticks;
     * released, it retracts to nothing over 6, never reversing and never
     * stepping more than a tenth of its reach between frames; drawn at half
     * its reach, it reaches half its length.
     * decision slimy-foot-grows-out-while-held-and-retracts-on-release
     */
    @Nested
    class TheFootGrowsAndRetracts {

        private static final double HOLD_TICKS = 30;
        private static final double AFTER_THE_RELEASE = 10;
        private static final double MOST_STEP = 0.1;
        private static final float EXACT = 1e-4f;

        @Test
        void aThirtyTickHoldGrowsItOverTenTicksAndItsReleaseRetractsItOverSix() {
            FootReach reach = new FootReach();
            List<Float> growing = new ArrayList<>();
            for (double time = START; time < START + HOLD_TICKS; time += 1 / FRAMES_A_TICK) {
                growing.add(reach.at(time, true));
            }
            float grown = reach.at(START + FootReach.GROW_TICKS, true);
            List<Float> retracting = new ArrayList<>();
            for (double time = START + HOLD_TICKS; time < START + HOLD_TICKS + AFTER_THE_RELEASE;
                 time += 1 / FRAMES_A_TICK) {
                retracting.add(reach.at(time, false));
            }

            assertEquals(0f, growing.getFirst(), EXACT, "the reach on the press");
            assertEquals(1f, grown, EXACT, "the reach on the hold's tenth tick");
            assertEquals(0f, retracting.get((int) (FootReach.RETRACT_TICKS * FRAMES_A_TICK)), EXACT,
                    "the reach six ticks after the release");
            for (int frame = 1; frame < growing.size(); frame++) {
                assertTrue(growing.get(frame) >= growing.get(frame - 1), "the growth reverses at frame " + frame);
                assertTrue(growing.get(frame) - growing.get(frame - 1) <= MOST_STEP, "the growth steps at frame "
                        + frame + " by " + (growing.get(frame) - growing.get(frame - 1)));
            }
            for (int frame = 1; frame < retracting.size(); frame++) {
                assertTrue(retracting.get(frame) <= retracting.get(frame - 1), "the retraction reverses at frame "
                        + frame);
                assertTrue(retracting.get(frame - 1) - retracting.get(frame) <= MOST_STEP, "the retraction steps at "
                        + "frame " + frame + " by " + (retracting.get(frame - 1) - retracting.get(frame)));
            }
        }

        @Test
        void drawnAtHalfItsReachTheFootReachesHalfItsLength() {
            float length = SlimyFoot.REACH_IN_HALF_EDGES * LEVEL_HALF_EDGE;
            SlimyFoot.Spine straight = new SlimyFoot.Spine(new Vector3f(0f, 0f, length),
                    new Vector3f(0f, 0f, length / 2));

            double farthest = farthestFrom(Vec3.ZERO, recorded(c -> SlimyFoot.emit(new PoseStack().last(), c,
                    GooTypes.CRYSTAL, straight.reaching(0.5f), LEVEL_HALF_EDGE))).length();

            assertEquals(length / 2, farthest, length / 2 * 0.01, "the farthest vertex at half the reach");
        }
    }

    /**
     * The target hops at random inside the 30 degree cone after random
     * waits of 5 to 15 ticks, turning both ways round the line, and two seeds
     * give two runs.
     * decision slimy-foot-drifts-in-a-cone-toward-the-ore
     */
    @Nested
    class TheDriftHopsAtRandom {

        private static final int HOPS = 200;
        private static final long SEED = 0x51BL;
        private static final long OTHER_SEED = 0xF007L;
        private static final Vector3f TOWARD = new Vector3f(0.3f, -0.8f, 0.52f);

        @Test
        void twoHundredSeededHopsLandInTheConeAfterVaryingWaitsTurningBothWays() {
            List<FootDrift.Hop> hops = hopsOf(SEED);
            Set<Integer> waits = new HashSet<>();
            boolean turnedOneWay = false;
            boolean turnedTheOther = false;
            Vector2fc last = null;
            for (FootDrift.Hop hop : hops) {
                double off = degreesBetween(new Vec3(FootDrift.offTheLine(TOWARD, hop.target())), new Vec3(TOWARD));
                assertTrue(off <= CONE_DEGREES + EXACT_DEGREES, "degrees a target lies off the line: " + off);
                assertTrue(hop.waitTicks() >= FootDrift.LEAST_WAIT_TICKS && hop.waitTicks() <= FootDrift.MOST_WAIT_TICKS,
                        "ticks a hop waits: " + hop.waitTicks());
                waits.add(hop.waitTicks());
                if (last != null) {
                    float turn = last.x() * hop.target().y() - last.y() * hop.target().x();
                    turnedOneWay |= turn > 0;
                    turnedTheOther |= turn < 0;
                }
                last = hop.target();
            }

            assertTrue(waits.size() > 1, "the waits vary: " + waits);
            assertTrue(turnedOneWay && turnedTheOther, "consecutive targets turn both ways round the line");
        }

        @Test
        void twoSeedsGiveTwoRuns() {
            assertNotEquals(hopsOf(SEED).stream().map(hop -> hop.target().toString()).toList(),
                    hopsOf(OTHER_SEED).stream().map(hop -> hop.target().toString()).toList());
        }

        private static List<FootDrift.Hop> hopsOf(long seed) {
            FootDrift drift = new FootDrift(seed);
            List<FootDrift.Hop> hops = new ArrayList<>();
            for (int hop = 0; hop < HOPS; hop++) {
                hops.add(drift.nextHop());
            }
            return hops;
        }
    }

    /** The drift stays in its 30 degree cone about the line to the ore, wanders across it, and never jumps. */
    @Nested
    class TheDriftStaysInItsCone {

        private static final double MOST_STEP_DEGREES = CONE_DEGREES / 10;
        private static final double TEN_SECONDS = 200;
        private static final long SEED = 0xB10BL;
        private static final Vector3f TOWARD = new Vector3f(0.3f, -0.8f, 0.52f);

        @Test
        void everyFrameOfTenSecondsLiesInTheConeAndStepsATenthOfItAtMost() {
            FootDrift drift = new FootDrift(SEED);
            Vec3 line = new Vec3(TOWARD);
            double widest = 0;
            Vec3 last = null;
            for (double time = START; time < START + TEN_SECONDS; time += 1 / FRAMES_A_TICK) {
                Vec3 tip = new Vec3(FootDrift.offTheLine(TOWARD, drift.at(time).tip()));
                double fromTheLine = degreesBetween(tip, line);
                assertTrue(fromTheLine <= CONE_DEGREES + EXACT_DEGREES,
                        "degrees off the line at " + time + ": " + fromTheLine);
                if (last != null) {
                    assertTrue(degreesBetween(tip, last) <= MOST_STEP_DEGREES,
                            "degrees one frame steps at " + time + ": " + degreesBetween(tip, last));
                }
                widest = Math.max(widest, fromTheLine);
                last = tip;
            }
            assertTrue(widest > CONE_DEGREES / 2, "the drift wanders across the cone, widest " + widest);
        }
    }

    /**
     * In first person, as the hand's pass draws the blob and its foot through
     * the glove's first-person display transform, the drift centers of the
     * view's 26 directions stand a tenth of the cuboid's on-screen width apart.
     * The pass is the view's own axes, the look along -z: vanilla's right-arm
     * offset, goo_glove.json's firstperson_righthand transform, then the
     * model's half-block offset, so the display's scale stretches the blob as
     * the game draws it. The blob stands at the above-the-hand rest fully
     * lifted, turned standing on the palm, the turn a full lift with no swing
     * leaves it (GloveSpecialRenderer.liftedTurn).
     * decision slimy-foot-points-every-direction-and-clears-the-cuboid
     */
    @Nested
    class DriftCentersPartInFirstPerson {

        /** ItemInHandRenderer.applyItemArmTransform's offset of the right hand, before any equip. */
        private static final Vector3f RIGHT_ARM = new Vector3f(0.56f, -0.52f, -0.72f);
        private static final float HALF_BLOCK = 0.5f;
        /** The look along -z: yaw 180 at no pitch. */
        private static final float YAW_DOWN_NEGATIVE_Z = 180f;
        private static final double TENTH = 0.1;
        /** GloveSpecialRenderer.STANDING_ON_THE_PALM. */
        private final Quaternionf turn = new Quaternionf().rotationX((float) (-Math.PI / 2));
        private final ScreenOutline.View view = ScreenOutline.View.looking(Vec3.ZERO, 0f, YAW_DOWN_NEGATIVE_Z);
        private final Vec3 rest = BlobRest.inView(Vec3.ZERO, 0f, YAW_DOWN_NEGATIVE_Z, true,
                BlobRest.Rest.ABOVE_THE_HAND);

        @Test
        void noTwoOfTheTwentySixDriftCentersStandWithinATenthOfTheCuboidsWidth() throws IOException {
            Matrix4f toHandPass = gloveInView();
            Vector3f blobInModel = new Matrix4f(toHandPass).invert().transformPosition(rest.toVector3f(),
                    new Vector3f());
            List<Vec2> outline = new ArrayList<>();
            for (int x = -1; x <= 1; x += 2) {
                for (int y = -1; y <= 1; y += 2) {
                    for (int z = -1; z <= 1; z += 2) {
                        outline.add(drawnAt(toHandPass, blobInModel, new Vector3f(x, y, z).mul(MODEL_HALF_EDGE)));
                    }
                }
            }
            double leastApart = TENTH * ScreenOutline.widthOf(outline);
            List<Vector3f> steps = viewSteps();
            List<Vec2> centers = steps.stream().map(step -> drawnAt(toHandPass, blobInModel,
                    SlimyFoot.tipAlongInTheHand(toHandPass, turn, new Vector3f(step).normalize(), MODEL_HALF_EDGE)))
                    .toList();

            for (int one = 0; one < centers.size(); one++) {
                for (int other = one + 1; other < centers.size(); other++) {
                    double apart = Math.hypot(centers.get(one).x - centers.get(other).x,
                            centers.get(one).y - centers.get(other).y);
                    assertTrue(apart > leastApart, "drift centers of " + steps.get(one) + " and " + steps.get(other)
                            + " stand " + apart + " apart, less than " + leastApart);
                }
            }
        }

        /** The view's 26 directions: its six axes and every diagonal between them, as steps right, up and ahead. */
        private static List<Vector3f> viewSteps() {
            List<Vector3f> steps = new ArrayList<>();
            for (int right = -1; right <= 1; right++) {
                for (int up = -1; up <= 1; up++) {
                    for (int ahead = -1; ahead <= 1; ahead++) {
                        if (right != 0 || up != 0 || ahead != 0) {
                            steps.add(new Vector3f(right, up, ahead));
                        }
                    }
                }
            }
            return steps;
        }

        /** Where a point of the blob's own axes draws on the screen. */
        private Vec2 drawnAt(Matrix4f toHandPass, Vector3f blobInModel, Vector3f inTheBlob) {
            Vector3f inModel = new Vector3f(blobInModel).add(turn.transform(new Vector3f(inTheBlob)));
            return ScreenOutline.onScreen(view, new Vec3(toHandPass.transformPosition(inModel)));
        }

        /** The glove's model onto the view, as the first-person hand draws the right-hand glove. */
        private static Matrix4f gloveInView() throws IOException {
            PoseStack.Pose pose = new PoseStack.Pose();
            pose.translate(RIGHT_ARM.x(), RIGHT_ARM.y(), RIGHT_ARM.z());
            firstPersonRightHand().apply(false, pose);
            pose.translate(-HALF_BLOCK, -HALF_BLOCK, -HALF_BLOCK);
            return new Matrix4f(pose.pose());
        }

        private static ItemTransform firstPersonRightHand() throws IOException {
            Gson gson = new GsonBuilder().registerTypeAdapter(ItemTransform.class, new ItemTransform.Deserializer())
                    .create();
            try (InputStream in = SlimyFootTest.class.getClassLoader()
                    .getResourceAsStream("assets/goo/models/item/goo_glove.json")) {
                JsonObject model = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
                return gson.fromJson(model.getAsJsonObject("display").get("firstperson_righthand"),
                        ItemTransform.class);
            }
        }
    }

    private static Vec3 farthestFrom(Vec3 center, List<RecordingVertexConsumer.Vertex> drawn) {
        return drawn.stream().map(vertex -> new Vec3(vertex.x(), vertex.y(), vertex.z()))
                .max(Comparator.comparingDouble(point -> point.distanceToSqr(center))).orElse(center);
    }

    private static double degreesBetween(Vec3 a, Vec3 b) {
        return Math.toDegrees(Math.acos(Math.clamp(a.normalize().dot(b.normalize()), -1, 1)));
    }

    private static List<RecordingVertexConsumer.Vertex> recorded(Consumer<VertexConsumer> emitter) {
        Minecraft minecraft = mock(Minecraft.class);
        try (MockedStatic<Minecraft> client = mockStatic(Minecraft.class);
             MockedStatic<GooRenderUtil> util = mockStatic(GooRenderUtil.class, CALLS_REAL_METHODS)) {
            client.when(Minecraft::getInstance).thenReturn(minecraft);
            util.when(() -> GooRenderUtil.lookupFluidSprite(any())).thenReturn(mock(TextureAtlasSprite.class));
            RecordingVertexConsumer recorder = new RecordingVertexConsumer();
            emitter.accept(recorder);
            return recorder.vertices();
        }
    }
}
