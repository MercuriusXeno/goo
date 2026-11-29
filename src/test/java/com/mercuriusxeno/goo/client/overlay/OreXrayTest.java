package com.mercuriusxeno.goo.client.overlay;

import com.google.gson.JsonParser;
import com.mercuriusxeno.goo.ability.crystal.OreVeins;
import com.mercuriusxeno.goo.ability.program.HeldSweepWorld;
import com.mercuriusxeno.goo.client.BufferedPass;
import com.mercuriusxeno.goo.client.ability.HeldSweepVisual;
import com.mercuriusxeno.goo.type.GooColors;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * One frame of the revealed ore over the fixed synthetic world, every vein
 * out to 64 showing, draws only the blocks within 8 of the caster's eye, each
 * side where it stands at its scale, in the colors captured when the reveal
 * narrowed to 8, while the veins fade in; it reads each drawn block's model
 * once; a block draws whole under 2 blocks from the eye, fainter farther, and
 * not at all from 8; and the glow takes the casting goo type's tint while the
 * ore draws white.
 * decision glitter-sphere-icons-gem-ore-groups
 * decision diagnose-and-correct-the-lag-on-four-sense-abilities
 * decision ore-glow-takes-the-casting-goos-color
 * decision ore-shows-through-blocks-out-to-eight
 */
class OreXrayTest {

    private static final long REVEALED_AT = 1_000;
    private static final int LIFE = 100;
    private static final double ORE_RADIUS = 64;
    private static final double HALF_FADED_IN = 2;
    private static final Vec3 CAMERA = HeldSweepWorld.CASTER.add(0, 1.62, 0);
    /** The glow color commit b423a17 drew in, Glimmer's pale blue. */
    private static final int CAPTURED_GLOW_RGB = 0xA8E8FF;
    /** A drawn block's quads: one on each of its six sides, in each of the two passes. */
    private static final int QUADS_A_DRAWN_BLOCK = 12;

    private final Map<Direction, BakedQuad> sides = new EnumMap<>(Direction.class);
    private final List<BlockStateModelPart> cube = List.of(new CubePart(sides));
    private int modelReads;

    @AfterEach
    void clear() {
        OreSightings.CLIENT.clear();
    }

    @Test
    void aFrameOfTheRevealedOreDrawsTheCapturedQuads() {
        for (Direction side : Direction.values()) {
            sides.put(side, mock(BakedQuad.class));
        }
        List<OreVeins.Vein> veins = OreVeins.firstReachedIn(BlockPos.containing(HeldSweepWorld.CASTER), 0,
                ORE_RADIUS, ORE_RADIUS, HeldSweepWorld::oreAt);
        OreSightings.CLIENT.reveal(REVEALED_AT, veins, LIFE, GooTypes.CRYSTAL);
        List<OreSightings.Sighting> showing = OreXray.showingAt(REVEALED_AT + HALF_FADED_IN);
        QuadRecorder recorder = new QuadRecorder();
        Function<BlockPos, List<BlockStateModelPart>> partsAt = pos -> {
            modelReads++;
            return cube;
        };

        // the captured glow was Glimmer's pale blue, so the type answers it here
        OreXray.drawOre(partsAt, new PoseStack(), CAMERA, CAMERA, showing, gooType -> CAPTURED_GLOW_RGB,
                pass -> new BufferedPass(recorder, () -> { }));

        assertEquals("757 48 c27384bc20929bc8625a7ad8bbc28dd4e0949dead94554e97cefd559f8a71a70", showing.size() + " " + recorder.quads.size() + " " + recorder.digest(),
                "blocks showing, quads drawn, and their sorted SHA-256");
        assertEquals(recorder.quads.size() / QUADS_A_DRAWN_BLOCK, modelReads, "model reads, one for each block drawn");
    }

    /**
     * The glow pass draws in the held sweep's tint for the goo type that
     * revealed the vein, and the ore pass draws white
     * (decision ore-glow-takes-the-casting-goos-color).
     */
    @Nested
    class GlowInTheCastingGoosColor {

        private static final String BUNDLED_JSON_FORMAT = "/data/goo/goo/goo_type/%s.json";
        private static final int WHITE = 0xFFFFFF;
        private static final long SETTLED = REVEALED_AT + 50;
        /** Two iron blocks four blocks from the camera, inside the reveal's 8. */
        private static final OreVeins.Vein VEIN = new OreVeins.Vein(Identifier.withDefaultNamespace("iron_ore"),
                new Vec3(4.5, 0.5, 1), List.of(new BlockPos(4, 0, 0), new BlockPos(4, 0, 1)));
        /** One diamond on the camera's other side, inside the reveal's 8. */
        private static final OreVeins.Vein FAR_VEIN = new OreVeins.Vein(Identifier.withDefaultNamespace("diamond_ore"),
                new Vec3(-2.5, 0.5, 0.5), List.of(new BlockPos(-3, 0, 0)));

        @Test
        void aVeinMagnetRevealedGlowsInMetalsTintAndItsOreDrawsWhite() throws IOException {
            ToIntFunction<ResourceKey<GooTypeDefinition>> typeColor = bundledColors();

            Map<OreXray.OrePass, Set<Integer>> drawn = colorsDrawnFor(GooTypes.METAL, typeColor);

            assertEquals(Set.of(HeldSweepVisual.tint(GooTypes.METAL, typeColor)), drawn.get(OreXray.GLOW_PASS),
                    "glow");
            assertEquals(Set.of(WHITE), drawn.get(OreXray.ORE_PASS), "ore");
        }

        @Test
        void aVeinGlimmerRevealedGlowsInCrystalsTintAndItsOreDrawsWhite() throws IOException {
            ToIntFunction<ResourceKey<GooTypeDefinition>> typeColor = bundledColors();

            Map<OreXray.OrePass, Set<Integer>> drawn = colorsDrawnFor(GooTypes.CRYSTAL, typeColor);

            assertEquals(Set.of(HeldSweepVisual.tint(GooTypes.CRYSTAL, typeColor)), drawn.get(OreXray.GLOW_PASS),
                    "glow");
            assertEquals(Set.of(WHITE), drawn.get(OreXray.ORE_PASS), "ore");
        }

        @Test
        void aMagnetVeinAndAGlimmerVeinInOneFrameEachGlowInTheirOwnTint() throws IOException {
            ToIntFunction<ResourceKey<GooTypeDefinition>> typeColor = bundledColors();
            OreSightings.CLIENT.reveal(REVEALED_AT, List.of(FAR_VEIN), LIFE, GooTypes.CRYSTAL);

            Map<OreXray.OrePass, Set<Integer>> drawn = colorsDrawnFor(GooTypes.METAL, typeColor);

            assertEquals(Set.of(HeldSweepVisual.tint(GooTypes.METAL, typeColor),
                    HeldSweepVisual.tint(GooTypes.CRYSTAL, typeColor)), drawn.get(OreXray.GLOW_PASS), "glow");
        }

        /** One frame after a vein is revealed by a goo type: each pass's quad colors, 0xRRGGBB. */
        private Map<OreXray.OrePass, Set<Integer>> colorsDrawnFor(ResourceKey<GooTypeDefinition> gooType,
                                                                  ToIntFunction<ResourceKey<GooTypeDefinition>> typeColor) {
            for (Direction side : Direction.values()) {
                sides.put(side, mock(BakedQuad.class));
            }
            OreSightings.CLIENT.reveal(REVEALED_AT, List.of(VEIN), LIFE, gooType);
            Map<OreXray.OrePass, QuadRecorder> recorders = new LinkedHashMap<>();

            OreXray.drawOre(pos -> cube, new PoseStack(), CAMERA, CAMERA, OreXray.showingAt(SETTLED), typeColor,
                    pass -> new BufferedPass(recorders.computeIfAbsent(pass, opened -> new QuadRecorder()), () -> { }));

            Map<OreXray.OrePass, Set<Integer>> drawn = new LinkedHashMap<>();
            recorders.forEach((pass, recorder) -> drawn.put(pass, recorder.colors.stream()
                    .map(color -> color & WHITE).collect(Collectors.toSet())));
            return drawn;
        }

        private ToIntFunction<ResourceKey<GooTypeDefinition>> bundledColors() throws IOException {
            Map<ResourceKey<GooTypeDefinition>, GooTypeDefinition> types = Map.of(
                    GooTypes.METAL, bundled(GooTypes.METAL), GooTypes.CRYSTAL, bundled(GooTypes.CRYSTAL));
            return key -> GooColors.get(types.get(key));
        }

        private GooTypeDefinition bundled(ResourceKey<GooTypeDefinition> key) throws IOException {
            String path = BUNDLED_JSON_FORMAT.formatted(key.identifier().getPath());
            try (InputStream in = OreXrayTest.class.getResourceAsStream(path)) {
                assertNotNull(in, "Bundled JSON missing on classpath: " + path);
                return GooTypeDefinition.CODEC.parse(JsonOps.INSTANCE,
                        JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))).getOrThrow();
            }
        }
    }

    /**
     * A revealed block draws at the alpha it has today under 2 blocks from
     * the caster's eye, fainter between, and nothing at 8 or beyond, its
     * nearness measured from the eye to the block's center.
     * decision ore-shows-through-blocks-out-to-eight
     */
    @Nested
    class FadesByNearness {

        private static final Vec3 EYE = new Vec3(0.5, 0.5, 0.5);
        /** The square root of two blocks from the eye, under 2. */
        private static final BlockPos NEAR = new BlockPos(1, 1, 0);
        /** Five blocks from the eye, a three-four-five step. */
        private static final BlockPos MIDWAY = new BlockPos(3, 4, 0);
        /** Eight blocks from the eye. */
        private static final BlockPos AT_EIGHT = new BlockPos(8, 0, 0);
        private static final int OPAQUE = 255;

        @Test
        void oneFrameDrawsTheNearBlockWholeTheMidwayBlockFainterAndTheBlockAtEightNotAtAll() {
            for (Direction side : Direction.values()) {
                sides.put(side, mock(BakedQuad.class));
            }
            List<OreSightings.Sighting> showing = List.of(new OreSightings.Sighting(NEAR, 1f, GooTypes.CRYSTAL),
                    new OreSightings.Sighting(MIDWAY, 1f, GooTypes.CRYSTAL),
                    new OreSightings.Sighting(AT_EIGHT, 1f, GooTypes.CRYSTAL));
            Map<OreXray.OrePass, QuadRecorder> recorders = new LinkedHashMap<>();

            OreXray.drawOre(pos -> cube, new PoseStack(), Vec3.ZERO, EYE, showing, gooType -> 0,
                    pass -> new BufferedPass(recorders.computeIfAbsent(pass, opened -> new QuadRecorder()), () -> { }));

            Map<BlockPos, Integer> alphaAt = recorders.get(OreXray.ORE_PASS).alphaAt;
            int full = Math.round(OreXray.ORE_PASS.alpha() * OPAQUE);
            assertEquals(full, alphaAt.get(NEAR), "the ore pass's alpha under 2 blocks");
            assertTrue(alphaAt.get(MIDWAY) > 0 && alphaAt.get(MIDWAY) < full,
                    "the ore pass's alpha at 5 blocks, " + alphaAt.get(MIDWAY));
            assertFalse(alphaAt.containsKey(AT_EIGHT), "the block at 8 submits no quad");
            assertFalse(recorders.get(OreXray.GLOW_PASS).alphaAt.containsKey(AT_EIGHT), "nor glows");
        }
    }

    /** Records each baked quad a draw puts: where it stands, its scale, its side and its color. */
    private final class QuadRecorder implements VertexConsumer {

        private final List<String> quads = new ArrayList<>();
        private final List<Integer> colors = new ArrayList<>();
        /** Each block's alpha, read with the camera at the origin so a quad stands at its block. */
        private final Map<BlockPos, Integer> alphaAt = new LinkedHashMap<>();

        @Override
        public void putBakedQuad(PoseStack.Pose pose, BakedQuad quad, QuadInstance instance) {
            Matrix4f matrix = new Matrix4f(pose.pose());
            alphaAt.put(BlockPos.containing(matrix.m30(), matrix.m31(), matrix.m32()), instance.getColor(0) >>> 24);
            Direction side = sides.entrySet().stream().filter(entry -> entry.getValue() == quad)
                    .map(Map.Entry::getKey).findFirst().orElseThrow();
            quads.add(String.format(Locale.ROOT, "%s,%s,%s,%s,%s,%08x", matrix.m30(), matrix.m31(), matrix.m32(),
                    matrix.m00(), side, instance.getColor(0)));
            colors.add(instance.getColor(0));
        }

        String digest() {
            List<String> sorted = new ArrayList<>(quads);
            sorted.sort(null);
            try {
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(String.join("\n", sorted).getBytes(StandardCharsets.UTF_8)));
            } catch (NoSuchAlgorithmException missing) {
                throw new IllegalStateException(missing);
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }

    /** A whole block's model part: one quad on each side, none unculled. */
    private record CubePart(Map<Direction, BakedQuad> sides) implements BlockStateModelPart {

        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction == null ? List.of() : List.of(sides.get(direction));
        }

        @Override
        @Deprecated
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public Material.Baked particleMaterial() {
            throw new UnsupportedOperationException("a recorded part draws no particle");
        }

        @Override
        public int materialFlags() {
            return 0;
        }
    }
}
