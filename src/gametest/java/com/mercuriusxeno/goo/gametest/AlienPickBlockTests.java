package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alienstructure.AlienLookNames;
import com.mercuriusxeno.goo.block.alienstructure.AlienLookStacks;
import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Gametests for picking the alien structure blocks: every look of alien stone, facing, glyph, tile and pillar, placed
 * and picked, gives the stack of its own look, which reads that look's name and places that look again.
 * decision alien-looks-read-the-names-i-submitted
 */
@RegistersGameTests
public final class AlienPickBlockTests {
    private static final String PICKED_ALIEN_LOOKS_KEEP_THEIR_LOOK = "picked_alien_looks_keep_their_look";
    private static final BlockPos PLACED = new BlockPos(1, 1, 1);
    private static final String NAME = "The %s picked at %s should read \"%s\", reads \"%s\"";
    private static final String PLACES = "The %s picked at %s should place %s again, places %s";

    private AlienPickBlockTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, PICKED_ALIEN_LOOKS_KEEP_THEIR_LOOK,
                AlienPickBlockTests::pickedAlienLooksKeepTheirLook);
    }

    /**
     * Places every look of each alien structure block in turn, picks it as a creative player does, and reads the
     * picked stack's name and the state it places.
     *
     * @param helper the gametest helper
     */
    public static void pickedAlienLooksKeepTheirLook(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        List<Map.Entry<Supplier<? extends Block>, List<Map<String, String>>>> families = List.of(
                Map.entry(GooBlocks.ALIEN_STONE, AlienLooks.materialLooks()),
                Map.entry(GooBlocks.ALIEN_FACING, AlienLooks.facingLooks()),
                Map.entry(GooBlocks.ALIEN_GLYPH, AlienLooks.glyphLooks()),
                Map.entry(GooBlocks.ALIEN_TILE, AlienLooks.materialLooks()),
                Map.entry(GooBlocks.ALIEN_PILLAR, AlienLooks.pillarLooks()));
        for (Map.Entry<Supplier<? extends Block>, List<Map<String, String>>> family : families) {
            Block block = family.getKey().get();
            for (Map<String, String> look : family.getValue()) {
                assertPickKeepsLook(helper, player, block, look);
            }
        }
        helper.succeed();
    }

    private static void assertPickKeepsLook(GameTestHelper helper, Player player, Block block,
            Map<String, String> look) {
        BlockState placed = new BlockItemStateProperties(look).apply(block.defaultBlockState());
        helper.setBlock(PLACED, placed);
        BlockPos at = helper.absolutePos(PLACED);
        ItemStack picked = block.getCloneItemStack(helper.getLevel(), at, placed, false, player);
        String expected = Component.translatable(AlienLookNames.translationKey(block.getDescriptionId(), look))
                .getString();
        String read = picked.getHoverName().getString();
        helper.assertTrue(expected.equals(read), String.format(NAME, block.getName().getString(), at, expected, read));
        BlockItemStateProperties carried = picked.get(DataComponents.BLOCK_STATE);
        BlockState places = carried == null ? block.defaultBlockState() : carried.apply(block.defaultBlockState());
        boolean same = AlienLookStacks.lookOf(places).equals(AlienLookStacks.lookOf(placed));
        helper.assertTrue(same, String.format(PLACES, block.getName().getString(), at, look,
                AlienLookStacks.lookOf(places)));
    }
}
