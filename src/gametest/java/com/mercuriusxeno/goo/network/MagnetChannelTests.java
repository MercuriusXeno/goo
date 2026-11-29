package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.crystal.OreVeins;
import com.mercuriusxeno.goo.ability.program.DetectOreStep;
import com.mercuriusxeno.goo.ability.program.SentOreSenses;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Gametests for Metal's Magnet: Glimmer's ore sense over the metal ore tag,
 * so a held Magnet spends metal goo, sends the caster the nearest metal ore
 * and finds the iron vein and the ancient debris buried around the caster,
 * each at its centroid, the same reveal Glimmer sends for gems.
 * decision magnet-sphere-icons-metal-ores
 * decision magnet-copies-glimmer-for-metal-ore
 */
@RegistersGameTests
public final class MagnetChannelTests {

    private static final String MAGNET_REVEALS_IRON_AND_DEBRIS = "magnet_reveals_iron_and_debris";

    private static final Identifier METAL_MAGNET = Identifier.fromNamespaceAndPath(Goo.MODID, "metal_magnet");
    private static final Identifier IRON_ORE = Identifier.withDefaultNamespace("iron_ore");
    private static final Identifier ANCIENT_DEBRIS = Identifier.withDefaultNamespace("ancient_debris");
    private static final BlockPos STAND_POS = new BlockPos(1, 1, 3);
    /** Two touching iron ores buried in the floor, one vein. */
    private static final BlockPos IRON_A = new BlockPos(4, 0, 1);
    /** The iron nearest where the caster stands, the ore the sense sends. */
    private static final BlockPos IRON_B = new BlockPos(4, 0, 2);
    /** One ancient debris buried in the floor across the bay. */
    private static final BlockPos DEBRIS = new BlockPos(4, 0, 5);
    /** An iron ore 12 blocks east of where the caster stands, down march_bay's length: past the reveal's 8. */
    private static final BlockPos IRON_PAST_THE_REVEAL = new BlockPos(13, 0, 3);
    private static final int HOLD_TICKS = 3;
    private static final String SHOULD_NOT_REVEAL = "The reveal should hold no ore 12 blocks out at %s, found %s";
    private static final String ABILITY_REQUIRED = "Ability registry must hold metal_magnet";
    private static final String SHOULD_SPEND = "A hold should spend metal goo, %d of %d left";
    private static final String NO_SENSE = "metal_magnet should name a detect_ore step";
    private static final String SHOULD_FIND = "The reveal should find a vein of %s, found %s";
    private static final String SHOULD_SEND_NEAREST = "The hold should send the caster the nearest metal ore %s, sent %s";

    private MagnetChannelTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, MAGNET_REVEALS_IRON_AND_DEBRIS,
                MagnetChannelTests::magnetRevealsIronAndDebris);
    }

    /**
     * A mock player holds Magnet over a floor with a two block iron vein
     * and an ancient debris buried in it: the hold spends metal goo, and the
     * reveals its front sends name an iron vein and a debris vein.
     *
     * @param helper the gametest helper
     */
    public static void magnetRevealsIronAndDebris(GameTestHelper helper) {
        helper.setBlock(IRON_A, Blocks.IRON_ORE);
        helper.setBlock(IRON_B, Blocks.IRON_ORE);
        helper.setBlock(DEBRIS, Blocks.ANCIENT_DEBRIS);
        helper.setBlock(IRON_PAST_THE_REVEAL, Blocks.IRON_ORE);
        AbilityDefinition magnet = AbilityRegistry.of(helper.getLevel()).getAbility(METAL_MAGNET);
        helper.assertTrue(magnet != null, ABILITY_REQUIRED);
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.METAL);
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        caster.setPos(stand.x, stand.y, stand.z);
        KnownRecipes.teachRequires(caster, magnet);
        GooStreamPayload tick = new GooStreamPayload(GooTypes.id(GooTypes.METAL), METAL_MAGNET.toString(),
                caster.getEyePosition(), caster.getEyePosition(), helper.absolutePos(STAND_POS.below()),
                Direction.UP.get3DDataValue());
        int gooBefore = GooSourceScanner.aggregateAvailable(caster).getOrDefault(GooTypes.METAL, 0);
        for (int held = 1; held <= HOLD_TICKS; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(caster, tick));
        }
        helper.runAfterDelay(HOLD_TICKS + 1, () -> {
            int gooAfter = GooSourceScanner.aggregateAvailable(caster).getOrDefault(GooTypes.METAL, 0);
            helper.assertTrue(gooAfter < gooBefore, String.format(SHOULD_SPEND, gooAfter, gooBefore));
            DetectOreStep sense = magnet.behaviors().stream().filter(DetectOreStep.class::isInstance)
                    .map(DetectOreStep.class::cast).findFirst().orElse(null);
            helper.assertTrue(sense != null, NO_SENSE);
            List<OreVeins.Vein> veins = sense.senseAt(helper.getLevel(), caster.position()).reveal().veins();
            assertFound(helper, veins, IRON_ORE);
            assertFound(helper, veins, ANCIENT_DEBRIS);
            // decision ore-shows-through-blocks-out-to-eight
            BlockPos far = helper.absolutePos(IRON_PAST_THE_REVEAL);
            helper.assertTrue(veins.stream().noneMatch(vein -> vein.blocks().contains(far)),
                    String.format(SHOULD_NOT_REVEAL, far, veins));
            // magnet-copies-glimmer-for-metal-ore
            Optional<BlockPos> sent = SentOreSenses.SERVER.lastSentTo(caster.getUUID())
                    .flatMap(OreSensePayload::nearest);
            helper.assertTrue(sent.equals(Optional.of(helper.absolutePos(IRON_B))),
                    String.format(SHOULD_SEND_NEAREST, helper.absolutePos(IRON_B), sent));
            helper.getLevel().getServer().getPlayerList().remove(caster);
            helper.succeed();
        });
    }

    private static void assertFound(GameTestHelper helper, List<OreVeins.Vein> veins, Identifier ore) {
        boolean found = veins.stream().anyMatch(vein -> vein.ore().equals(ore));
        helper.assertTrue(found, String.format(SHOULD_FIND, ore, veins.stream().map(OreVeins.Vein::toString).toList()));
    }
}
