package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alienstructure.AlienFacingBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for the alien Facing's drop: a Facing mined with a pickaxe drops itself in the material it stood in.
 * decision nine-alien-stones-are-redrawn-as-flat-fillers
 */
@RegistersGameTests
public final class AlienFacingDropTests {
    private static final String MINED_ALIEN_FACINGS_DROP_THEMSELVES = "mined_alien_facings_drop_themselves";
    private static final BlockPos FACING_POS = new BlockPos(1, 1, 1);
    private static final String DROP = "The %s Facing mined should drop one alien Facing in %s, drops %s";

    private AlienFacingDropTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, MINED_ALIEN_FACINGS_DROP_THEMSELVES,
                AlienFacingDropTests::minedAlienFacingsDropThemselves);
    }

    /**
     * Places an alien Facing in each of its materials, mines it with a pickaxe-holding player, and reads the item and
     * material of the stack it drops.
     *
     * @param helper the gametest helper
     */
    public static void minedAlienFacingsDropThemselves(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        for (AlienMaterial material : AlienFacingBlock.MATERIAL.getPossibleValues()) {
            helper.setBlock(FACING_POS, GooBlocks.ALIEN_FACING.get().defaultBlockState()
                    .setValue(AlienFacingBlock.MATERIAL, material));
            BlockPos at = helper.absolutePos(FACING_POS);
            helper.getLevel().destroyBlock(at, true, player);
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.0));
            List<String> read = drops.stream().map(drop -> describe(drop.getItem())).toList();
            String expected = GooItems.ALIEN_FACING.getId() + " " + material.getSerializedName();
            helper.assertTrue(read.equals(List.of(expected)), String.format(DROP, material.getSerializedName(),
                    material.getSerializedName(), read));
            drops.forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    private static String describe(ItemStack stack) {
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        String material = state == null ? "no state" : state.properties().get(AlienLooks.MATERIAL);
        return BuiltInRegistries.ITEM.getKey(stack.getItem()) + " " + material;
    }
}
