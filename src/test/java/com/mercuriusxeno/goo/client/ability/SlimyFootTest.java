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
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * The slimy foot a lifted blob reaches toward a sensed ore drifts in a cone
 * about the line from the blob to the ore: the drift centers on that line in
 * the level's pass and the hand's pass alike, for an ore up, down, ahead,
 * behind, left and right of the blob, and the foot submits no quad with no
 * ore sensed; the tip never leaves the cone and never jumps; and above the
 * hand in first person the drift carries the tip past the cuboid's outline on
 * the screen for part of every drift cycle in each of the view's 26
 * directions, the drift centers of any two lying apart. A drawn tip is the
 * drawn vertex farthest from the blob's center, and the drift's center is the
 * mean of the drawn tip's directions across one drift cycle.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 * decision slimy-foot-drifts-in-a-cone-toward-the-ore
 * decision slimy-foot-points-every-direction-and-clears-the-cuboid
 */
class SlimyFootTest {

    private static final double MOST_DEGREES = 10;
    private static final double ORE_OFF = 12;
    /** Frames the client draws each tick: sixty a second. */
    private static final double FRAMES_A_TICK = 3;
    private static final double START = 1_000;
    /** The level's blob's greatest half edge: a flight shell's at the palm's rest size, at its greatest beat. */
    private static final float LEVEL_HALF_EDGE = GooFlightRenderer.SHELL_HW * LiftedPalmBlob.FLIGHT_SIZE_OF_PALM_REST
            * LiftedPalmBlob.LIFTED_GREATEST;
    /** The hand pass's blob's greatest half edge in the glove's model, at its greatest beat. */
    private static final float MODEL_HALF_EDGE = GooFlightRenderer.SHELL_HW * LiftedPalmBlob.LIFTED_GREATEST;

    static Stream<Vec3> sixWays() {
        return Stream.of(new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1),
                new Vec3(1, 0, 0), new Vec3(-1, 0, 0)).map(way -> way.scale(ORE_OFF));
    }

    /** The frame times across one drift cycle. */
    private static List<Double> framesOfOneCycle() {
        List<Double> frames = new ArrayList<>();
        for (double time = START; time < START + SlimyFoot.DRIFT_CYCLE_TICKS; time += 1 / FRAMES_A_TICK) {
            frames.add(time);
        }
        return frames;
    }

    /** The level's pass: a caster's blob drawn at its place, turned with its caster's look. */
    @Nested
    class InTheLevel {

        private static final Vec3 BLOB = new Vec3(3.2, 64.5, -7.9);
        private final Quaternionf facing = LiftedPalmBlob.facingTheLook(25f, 140f);

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.client.ability.SlimyFootTest#sixWays")
        void theDriftCentersOnTheLineFromTheBlobToTheOre(Vec3 way) {
            Vec3 center = driftCenterOf(BLOB, time -> drawnAtTheBlob(SlimyFoot.tipInTheLevel(BLOB, BLOB.add(way),
                    facing, LEVEL_HALF_EDGE, time)));

            assertTrue(degreesBetween(center, way) < MOST_DEGREES,
                    "degrees from the line to the ore " + degreesBetween(center, way));
        }

        @Test
        void withNoOreSensedTheFootSubmitsNoQuad() {
            assertEquals(0, drawnAtTheBlob(SlimyFoot.tipInTheLevel(BLOB, null, facing, LEVEL_HALF_EDGE, START))
                    .size());
        }

        private List<RecordingVertexConsumer.Vertex> drawnAtTheBlob(Vector3f tip) {
            PoseStack pose = new PoseStack();
            pose.translate(BLOB.x, BLOB.y, BLOB.z);
            pose.rotate(facing);
            return recorded(c -> SlimyFoot.emit(pose.last(), c, GooTypes.CRYSTAL, tip, LEVEL_HALF_EDGE));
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
        void theDriftCentersOnTheLineFromTheBlobToTheOre(Vec3 way) {
            Vec3 center = driftCenterOf(blobInHand, time -> drawnAtTheBlob(SlimyFoot.tipInTheHand(toHandPass, turn,
                    blobInHand.toVector3f(), blobInHand.add(way), MODEL_HALF_EDGE, time)));

            assertTrue(degreesBetween(center, way) < MOST_DEGREES,
                    "degrees from the line to the ore " + degreesBetween(center, way));
        }

        @Test
        void withNoOreSensedTheFootSubmitsNoQuad() {
            assertEquals(0, drawnAtTheBlob(SlimyFoot.tipInTheHand(toHandPass, turn, blobInHand.toVector3f(), null,
                    MODEL_HALF_EDGE, START)).size());
        }

        private List<RecordingVertexConsumer.Vertex> drawnAtTheBlob(Vector3f tip) {
            PoseStack pose = new PoseStack();
            pose.last().pose().set(toHandPass);
            pose.translate(blobInModel.x(), blobInModel.y(), blobInModel.z());
            pose.rotate(turn);
            return recorded(c -> SlimyFoot.emit(pose.last(), c, GooTypes.CRYSTAL, tip, MODEL_HALF_EDGE));
        }
    }

    /** The drift stays in its 30 degree cone about the line to the ore, wanders across it, and never jumps. */
    @Nested
    class TheDriftStaysInItsCone {

        private static final double CONE_DEGREES = 30;
        private static final double MOST_STEP_DEGREES = CONE_DEGREES / 10;
        private static final double EXACT = 1e-3;
        private static final int CYCLES = 3;
        private static final Vector3f TOWARD = new Vector3f(0.3f, -0.8f, 0.52f);

        @Test
        void everyFrameOfThreeCyclesLiesInTheConeAndStepsATenthOfItAtMost() {
            Vec3 line = new Vec3(TOWARD);
            double widest = 0;
            Vec3 last = null;
            for (double time = START; time < START + CYCLES * SlimyFoot.DRIFT_CYCLE_TICKS; time += 1 / FRAMES_A_TICK) {
                Vec3 tip = new Vec3(SlimyFoot.driftAt(TOWARD, time));
                double fromTheLine = degreesBetween(tip, line);
                assertTrue(fromTheLine <= CONE_DEGREES + EXACT, "degrees off the line at " + time + ": " + fromTheLine);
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
     * Above the hand in first person, the blob at its greatest beat, the
     * drift carries the tip past the cuboid's outline on the screen in each
     * of the view's 26 directions, and the drift centers stand apart.
     */
    @Nested
    class PeeksPastTheOutline {

        private static final float PITCH = 20f;
        private static final float YAW = 35f;
        private static final Vec3 EYE = new Vec3(-4.3, 70.62, 11.8);
        private static final double TENTH = 0.1;
        private final ScreenOutline.View view = ScreenOutline.View.looking(EYE, PITCH, YAW);
        private final Vec3 blob = BlobRest.inView(EYE, PITCH, YAW, true, BlobRest.Rest.ABOVE_THE_HAND);
        private final Quaternionf facing = LiftedPalmBlob.facingTheLook(PITCH, YAW);

        static Stream<Vector3f> viewSteps() {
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
            return steps.stream();
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.client.ability.SlimyFootTest$PeeksPastTheOutline#viewSteps")
        void someFrameOfEveryDriftCycleShowsTheTipPastTheCuboidsOutline(Vector3f step) {
            Vec3 ore = blob.add(inTheWorld(step).scale(ORE_OFF));
            List<Vec2> outline = outlineOnTheScreen();

            boolean peeks = framesOfOneCycle().stream().anyMatch(time -> ScreenOutline.outside(outline,
                    ScreenOutline.onScreen(view, blob.add(new Vec3(facing.transform(
                            SlimyFoot.tipInTheLevel(blob, ore, facing, LEVEL_HALF_EDGE, time)))))));

            assertTrue(peeks, "the tip passes the outline in some frame of the cycle, ore along " + step);
        }

        private Vec3 inTheWorld(Vector3f step) {
            return view.right().scale(step.x()).add(view.up().scale(step.y())).add(view.ahead().scale(step.z()))
                    .normalize();
        }

        private List<Vec2> outlineOnTheScreen() {
            List<Vec2> corners = new ArrayList<>();
            for (int x = -1; x <= 1; x += 2) {
                for (int y = -1; y <= 1; y += 2) {
                    for (int z = -1; z <= 1; z += 2) {
                        Vector3f corner = facing.transform(new Vector3f(x, y, z).mul(LEVEL_HALF_EDGE));
                        corners.add(ScreenOutline.onScreen(view, blob.add(new Vec3(corner))));
                    }
                }
            }
            return corners;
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
            List<Vector3f> steps = PeeksPastTheOutline.viewSteps().toList();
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

    /** The outline test: a point beyond an edge of the hull a set of points spans is outside, one within is not. */
    @Nested
    class TheOutlineTest {

        private final List<Vec2> square = List.of(new Vec2(0, 0), new Vec2(1, 0), new Vec2(1, 1), new Vec2(0, 1),
                new Vec2(0.5f, 0.5f));

        @Test
        void aPointWithinTheSquareIsInsideAndOnePastEachSideIsOutside() {
            assertFalse(ScreenOutline.outside(square, new Vec2(0.3f, 0.7f)), "within");
            assertTrue(ScreenOutline.outside(square, new Vec2(1.2f, 0.5f)), "past the right");
            assertTrue(ScreenOutline.outside(square, new Vec2(-0.2f, 0.5f)), "past the left");
            assertTrue(ScreenOutline.outside(square, new Vec2(0.5f, 1.2f)), "past the top");
            assertTrue(ScreenOutline.outside(square, new Vec2(0.5f, -0.2f)), "past the bottom");
            assertEquals(1f, ScreenOutline.widthOf(square), 1e-6f);
        }
    }

    /** The mean of the drawn tip's directions from a blob across one drift cycle. */
    private static Vec3 driftCenterOf(Vec3 blob, DoubleFunction<List<RecordingVertexConsumer.Vertex>> drawnAt) {
        Vec3 sum = Vec3.ZERO;
        for (double time : framesOfOneCycle()) {
            List<RecordingVertexConsumer.Vertex> drawn = drawnAt.apply(time);
            assertFalse(drawn.isEmpty(), "the foot draws at " + time);
            sum = sum.add(farthestFrom(blob, drawn).subtract(blob).normalize());
        }
        return sum;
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
