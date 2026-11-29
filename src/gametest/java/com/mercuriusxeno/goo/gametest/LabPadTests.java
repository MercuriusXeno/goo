package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lab.LabBuilder;
import com.mercuriusxeno.goo.lab.LabFirstJoinMarker;
import com.mercuriusxeno.goo.lab.LabOffset;
import com.mercuriusxeno.goo.lab.LabPads;
import com.mercuriusxeno.goo.lunar.Lunar;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for the Goo Lab's pads on a fit-out at the lab's world origin: the lab pad carries a player to the lunar
 * gallery's entrance and the gallery pad carries them back beside the lab pad, each to a spot off the far pad, and both
 * pads stand with their signs after the fit-out and after {@code /goo lab rebuild}. The gametest server's save is no
 * Goo Lab save, so the server tick's gate refuses it; each test runs the pad step the tick runs under that gate.
 * decision lab-pad-takes-you-to-the-lunar-gallery
 */
@RegistersGameTests
public final class LabPadTests {
    private static final String LAB_PAD_CARRIES_TO_THE_GALLERY_AND_BACK = "lab_pad_carries_to_the_gallery_and_back";
    private static final String LAB_PADS_STAND_AFTER_FIT_OUT_AND_REBUILD = "lab_pads_stand_after_fit_out_and_rebuild";

    private static final String REMOVAL = "removal";
    private static final String REBUILD_COMMAND = "goo lab rebuild";
    /** A block's centre, where a player is stood. */
    private static final double BLOCK_CENTRE = 0.5;
    private static final String CARRIED = "The %s pad should carry the player to %s at %s, leaves them in %s at %s";
    private static final String OFF_THE_PAD = "The player carried to %s should stand off its pad at %s";
    private static final String PAD_MISSING = "The %s pad at %s should stand %s after the %s, stands %s";
    private static final String SIGN_MISSING = "The %s pad's sign at %s should read %s after the %s";

    private LabPadTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LAB_PAD_CARRIES_TO_THE_GALLERY_AND_BACK,
                LabPadTests::labPadCarriesToTheGalleryAndBack);
        GooTestFunctions.registerTest(registrar, LAB_PADS_STAND_AFTER_FIT_OUT_AND_REBUILD,
                LabPadTests::labPadsStandAfterFitOutAndRebuild);
    }

    /**
     * Fits out the Goo Lab at its world origin, stands a mock player on the lab pad and runs the pad step, asserting
     * they land at the gallery's arrival spot in goo:lunar off its pad; then stands them on the gallery pad and runs the
     * step, asserting they land at the lab's arrival spot in the overworld off the lab pad.
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings(REMOVAL) // vanilla marks the mock server player helper for removal and names no replacement
    public static void labPadCarriesToTheGalleryAndBack(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LabFirstJoinTests.fitOut(helper, LabBuilder.worldOrigin(), player, new LabFirstJoinMarker());
        ServerLevel overworld = helper.getLevel().getServer().overworld();
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        standOn(player, overworld, LabPads.labPad());
        LabPads.carry(player);
        assertCarried(helper, player, LabPads.LAB_SIGN_TEXT, Lunar.LEVEL, LabPads.galleryArrival(), LabPads.galleryPad());
        standOn(player, lunar, LabPads.galleryPad());
        LabPads.carry(player);
        assertCarried(helper, player, LabPads.GALLERY_SIGN_TEXT, Level.OVERWORLD, LabPads.labArrival(),
                LabPads.labPad());
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    /**
     * Fits out the Goo Lab at its world origin and asserts both pads and their signs stand, then runs {@code /goo lab
     * rebuild} through the command dispatcher and asserts them again.
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings(REMOVAL) // vanilla marks the mock server player helper for removal and names no replacement
    public static void labPadsStandAfterFitOutAndRebuild(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LabFirstJoinTests.fitOut(helper, LabBuilder.worldOrigin(), player, new LabFirstJoinMarker());
        helper.getLevel().getServer().getPlayerList().remove(player);
        assertPadsStand(helper, "fit-out");
        ServerLevel overworld = helper.getLevel().getServer().overworld();
        overworld.getServer().getCommands().performPrefixedCommand(
                overworld.getServer().createCommandSourceStack().withSuppressedOutput(), REBUILD_COMMAND);
        assertPadsStand(helper, "rebuild");
        helper.succeed();
    }

    private static void assertPadsStand(GameTestHelper helper, String after) {
        assertPadStands(helper, helper.getLevel().getServer().overworld(), LabPads.labPad(), LabPads.labSign(),
                LabPads.LAB_SIGN_TEXT, after);
        assertPadStands(helper, LunarRuinTests.lunar(helper), LabPads.galleryPad(), LabPads.gallerySign(),
                LabPads.GALLERY_SIGN_TEXT, after);
    }

    private static void assertPadStands(GameTestHelper helper, ServerLevel level, LabOffset pad, LabOffset sign,
            String text, String after) {
        BlockPos padPos = blockAt(pad);
        BlockState stands = level.getBlockState(padPos);
        helper.assertTrue(stands.is(Blocks.LODESTONE), String.format(PAD_MISSING, text, padPos, Blocks.LODESTONE,
                after, stands));
        BlockPos signPos = blockAt(sign);
        boolean reads = level.getBlockEntity(signPos) instanceof SignBlockEntity entity
                && entity.getText(SignTextSlot.FRONT).getMessages(false).stream().map(Component::getString)
                .anyMatch(text::equals);
        helper.assertTrue(reads, String.format(SIGN_MISSING, text, signPos, text, after));
    }

    private static void assertCarried(GameTestHelper helper, ServerPlayer player, String from,
            ResourceKey<Level> level, LabOffset arrival, LabOffset farPad) {
        BlockPos at = player.blockPosition();
        helper.assertTrue(player.level().dimension() == level && at.equals(blockAt(arrival)),
                String.format(CARRIED, from, level.identifier(), blockAt(arrival), player.level().dimension()
                        .identifier(), at));
        helper.assertFalse(at.below().equals(blockAt(farPad)), String.format(OFF_THE_PAD, level.identifier(),
                blockAt(farPad)));
    }

    /** Stands a player on the centre of a pad's top in a level. */
    private static void standOn(ServerPlayer player, ServerLevel level, LabOffset pad) {
        player.teleportTo(level, pad.x() + BLOCK_CENTRE, pad.y() + 1, pad.z() + BLOCK_CENTRE, Set.<Relative>of(),
                player.getYRot(), player.getXRot(), true);
    }

    private static BlockPos blockAt(LabOffset offset) {
        return new BlockPos(offset.x(), offset.y(), offset.z());
    }
}
