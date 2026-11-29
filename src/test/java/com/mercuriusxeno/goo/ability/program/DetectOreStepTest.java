package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.ability.crystal.OreSource;
import com.mercuriusxeno.goo.ability.crystal.OreVeins;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The shipped Glimmer and Magnet each sense the nearest ore of their own
 * kind within 32 blocks of the caster, passing over nearer ore of the other
 * kind, and sense none where their ore lies 33 blocks out
 * (decisions glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore,
 * magnet-copies-glimmer-for-metal-ore,
 * slimy-foot-senses-ore-out-to-thirty-two-blocks); each names its own goo
 * type on the reveal it sends (decision ore-glow-takes-the-casting-goos-color).
 * The field reads each ore's kind off the step's own tag, as a level's
 * block tags answer it.
 */
class DetectOreStepTest {

    private static final BlockPos CASTER = BlockPos.containing(HeldSweepWorld.CASTER);
    private static final Identifier DIAMOND = Identifier.withDefaultNamespace("diamond_ore");
    private static final Identifier LAPIS = Identifier.withDefaultNamespace("lapis_ore");
    private static final Identifier IRON = Identifier.withDefaultNamespace("iron_ore");
    private static final TagKey<Block> GEM_ORES = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath("goo", "gem_ores"));
    private static final TagKey<Block> METAL_ORES = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath("goo", "metal_ores"));
    private static final Map<Identifier, TagKey<Block>> KIND_OF = Map.of(DIAMOND, GEM_ORES, LAPIS, GEM_ORES,
            IRON, METAL_ORES);
    /** Iron 5 blocks east, diamond 20 above and lapis 30 north of the caster. */
    private static final Map<BlockPos, Identifier> MIXED_FIELD = Map.of(CASTER.east(5), IRON,
            CASTER.above(20), DIAMOND, CASTER.north(30), LAPIS);

    @Test
    void glimmerSensesTheDiamondAtTwentyPastTheIronAtFive() {
        assertEquals(Optional.of(CASTER.above(20)), nearestOf("crystal_glimmer", MIXED_FIELD));
    }

    @Test
    void magnetSensesTheIronAtFivePastTheGemsBeyondIt() {
        assertEquals(Optional.of(CASTER.east(5)), nearestOf("metal_magnet", MIXED_FIELD));
    }

    @Test
    void glimmerSensesNothingWhereItsOnlyGemOreLiesThirtyThreeBlocksOut() {
        assertEquals(Optional.empty(), nearestOf("crystal_glimmer", Map.of(CASTER.south(33), DIAMOND)));
    }

    /**
     * The reveal reaches 8 blocks while the foot still senses out to 32.
     * decision ore-shows-through-blocks-out-to-eight
     */
    @Test
    void glimmerRevealsTheDiamondAtSixAloneAndSensesTheOneAtTwentyOnceTheNearOneIsGone() {
        Map<BlockPos, Identifier> both = Map.of(CASTER.east(6), DIAMOND, CASTER.west(20), DIAMOND);
        Map<BlockPos, Identifier> farOnly = Map.of(CASTER.west(20), DIAMOND);

        DetectOreStep.Sense withBoth = senseOver("crystal_glimmer", both);
        DetectOreStep.Sense withFarOnly = senseOver("crystal_glimmer", farOnly);

        assertEquals(List.of(List.of(CASTER.east(6))), withBoth.reveal().veins().stream()
                .map(OreVeins.Vein::blocks).toList(), "the reveal with ore at 6 and 20");
        assertEquals(Optional.of(CASTER.east(6)), withBoth.nearest(), "the sensed ore with ore at 6 and 20");
        assertEquals(List.of(), withFarOnly.reveal().veins(), "the reveal with ore at 20 alone");
        assertEquals(Optional.of(CASTER.west(20)), withFarOnly.nearest(), "the sensed ore with ore at 20 alone");
    }

    @Test
    void theShippedMagnetRevealsAsMetalAndTheShippedGlimmerAsCrystal() {
        assertEquals(GooTypes.METAL, senseOf("metal_magnet").senseAt(HeldSweepWorld.ORES, HeldSweepWorld.CASTER)
                .reveal().gooType(), "magnet");
        assertEquals(GooTypes.CRYSTAL, senseOf("crystal_glimmer").senseAt(HeldSweepWorld.ORES,
                HeldSweepWorld.CASTER).reveal().gooType(), "glimmer");
    }

    /** The ore a shipped ability's sense finds nearest the caster over a field, each ore of the step's tag alone. */
    private static Optional<BlockPos> nearestOf(String ability, Map<BlockPos, Identifier> field) {
        return senseOver(ability, field).nearest();
    }

    private static DetectOreStep.Sense senseOver(String ability, Map<BlockPos, Identifier> field) {
        DetectOreStep sense = senseOf(ability);
        OreSource ores = OreSource.everywhere(pos -> ofTag(field.get(pos), sense.tag()));
        return sense.senseAt(ores, HeldSweepWorld.CASTER);
    }

    private static @Nullable Identifier ofTag(@Nullable Identifier ore, TagKey<Block> tag) {
        return ore != null && tag.equals(KIND_OF.get(ore)) ? ore : null;
    }

    static DetectOreStep senseOf(String ability) {
        return AbilityJson.decode(ability).behaviors().stream().filter(DetectOreStep.class::isInstance)
                .map(DetectOreStep.class::cast).findFirst().orElseThrow();
    }
}
