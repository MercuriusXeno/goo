package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterialBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienPillarBlock;
import com.mercuriusxeno.goo.block.alienstructure.PillarStyle;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for the alien looks' names on their drops: a placed alien look mined with a pickaxe drops a stack reading
 * the name the operator submitted for that look.
 * decision alien-looks-read-the-names-i-submitted
 */
@RegistersGameTests
public final class AlienLookDropTests {
    private static final String MINED_ALIEN_LOOKS_DROP_THEIR_NAMES = "mined_alien_looks_drop_their_names";
    private static final BlockPos STONE_POS = new BlockPos(1, 1, 1);
    private static final BlockPos PILLAR_POS = new BlockPos(3, 1, 1);
    private static final BlockPos TILE_POS = new BlockPos(5, 1, 1);
    private static final String DROP_NAME = "The %s mined at %s should drop a stack reading \"%s\", drops %s";

    private AlienLookDropTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, MINED_ALIEN_LOOKS_DROP_THEIR_NAMES,
                AlienLookDropTests::minedAlienLooksDropTheirNames);
    }

    /**
     * Places earthen stone, the runed Runic pillar and Lattice tile, mines each with a pickaxe-holding player, and
     * reads the name of the stack each drops.
     *
     * @param helper the gametest helper
     */
    public static void minedAlienLooksDropTheirNames(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        assertMinedDropReads(helper, player, STONE_POS, GooBlocks.ALIEN_STONE.get().defaultBlockState()
                .setValue(AlienMaterialBlock.MATERIAL, AlienMaterial.EARTHEN), "Earthen Stone");
        assertMinedDropReads(helper, player, PILLAR_POS, GooBlocks.ALIEN_PILLAR.get().defaultBlockState()
                .setValue(AlienMaterialBlock.MATERIAL, AlienMaterial.XENO_RUNES)
                .setValue(AlienPillarBlock.STYLE, PillarStyle.RUNED), "Runic Pillar");
        assertMinedDropReads(helper, player, TILE_POS, GooBlocks.ALIEN_TILE.get().defaultBlockState()
                .setValue(AlienMaterialBlock.MATERIAL, AlienMaterial.HEX_CELLS), "Lattice Tile");
        helper.succeed();
    }

    private static void assertMinedDropReads(GameTestHelper helper, Player player, BlockPos pos, BlockState state,
            String name) {
        helper.setBlock(pos, state);
        BlockPos at = helper.absolutePos(pos);
        helper.getLevel().destroyBlock(at, true, player);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.0));
        List<String> read = drops.stream().map(drop -> drop.getItem().getHoverName().getString()).toList();
        helper.assertTrue(read.contains(name), String.format(DROP_NAME, state, pos, name, read));
        drops.forEach(ItemEntity::discard);
    }
}
