package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.client.GooRenderUtil;
import com.mercuriusxeno.goo.client.RecordingVertexConsumer;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * The slimy foot a lifted blob reaches toward a sensed ore draws its tip
 * along the line from the blob to the ore, in the level's pass and the hand's
 * pass alike, for an ore up, down, ahead, behind, left and right of the
 * blob, and submits no quad with no ore sensed. The tip is the drawn vertex
 * farthest from the blob's center.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 * decision magnet-copies-glimmer-for-metal-ore
 */
class SlimyFootTest {

    private static final double MOST_DEGREES = 10;
    private static final double ORE_OFF = 12;
    /** The level's blob's greatest half edge: a flight shell's at the palm's rest size, at its greatest beat. */
    private static final float LEVEL_HALF_EDGE = 0.15f * 0.5f * 0.9f;
    /** The hand pass's blob's greatest half edge in the glove's model, at its greatest beat. */
    private static final float MODEL_HALF_EDGE = 0.15f * 0.9f;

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
        void theTipLiesAlongTheLineFromTheBlobToTheOre(Vec3 way) {
            Vector3f tip = SlimyFoot.tipInTheLevel(BLOB, BLOB.add(way), facing, LEVEL_HALF_EDGE);

            List<RecordingVertexConsumer.Vertex> drawn = drawnAtTheBlob(tip);

            assertFalse(drawn.isEmpty(), "the foot draws");
            assertTrue(degreesBetween(farthestFrom(BLOB, drawn).subtract(BLOB), way) < MOST_DEGREES,
                    "degrees from the line to the ore " + degreesBetween(farthestFrom(BLOB, drawn).subtract(BLOB), way));
        }

        @Test
        void withNoOreSensedTheFootSubmitsNoQuad() {
            assertEquals(0, drawnAtTheBlob(SlimyFoot.tipInTheLevel(BLOB, null, facing, LEVEL_HALF_EDGE)).size());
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

        /** The glove's model onto the hand pass, a uniform scale as the glove's display transform lays. */
        private final Matrix4f toHandPass = new Matrix4f().translate(0.3f, -0.4f, -0.9f)
                .rotateXYZ(0.2f, 1.1f, -0.4f).scale(0.6f);
        private final Quaternionf turn = new Quaternionf().rotationXYZ(0.7f, -0.3f, 1.4f);
        private final Vector3f blobInModel = new Vector3f(0.5f, 0.4f, 0.1f);
        private final Vec3 blobInHand = new Vec3(toHandPass.transformPosition(new Vector3f(blobInModel)));

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.client.ability.SlimyFootTest#sixWays")
        void theTipLiesAlongTheLineFromTheBlobToTheOre(Vec3 way) {
            Vector3f tip = SlimyFoot.tipInTheHand(toHandPass, turn, blobInHand.toVector3f(), blobInHand.add(way),
                    MODEL_HALF_EDGE);

            List<RecordingVertexConsumer.Vertex> drawn = drawnAtTheBlob(tip);

            assertFalse(drawn.isEmpty(), "the foot draws");
            Vec3 tipLine = farthestFrom(blobInHand, drawn).subtract(blobInHand);
            assertTrue(degreesBetween(tipLine, way) < MOST_DEGREES,
                    "degrees from the line to the ore " + degreesBetween(tipLine, way));
        }

        @Test
        void withNoOreSensedTheFootSubmitsNoQuad() {
            assertEquals(0, drawnAtTheBlob(SlimyFoot.tipInTheHand(toHandPass, turn, blobInHand.toVector3f(), null,
                    MODEL_HALF_EDGE)).size());
        }

        private List<RecordingVertexConsumer.Vertex> drawnAtTheBlob(Vector3f tip) {
            PoseStack pose = new PoseStack();
            pose.last().pose().set(toHandPass);
            pose.translate(blobInModel.x(), blobInModel.y(), blobInModel.z());
            pose.rotate(turn);
            return recorded(c -> SlimyFoot.emit(pose.last(), c, GooTypes.CRYSTAL, tip, MODEL_HALF_EDGE));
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
