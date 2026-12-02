package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;
import java.util.Map;

/**
 * An alien stone, glyph, tile or pillar stack, named by the look its block state carries: Gloam Stone, Runic Pillar,
 * Lattice Tile. A stack carrying no state reads the look it shows and places, its block's default.
 * decision alien-looks-read-the-names-i-submitted
 */
public class AlienLookBlockItem extends BlockItem {

    /**
     * Creates the item for an alien structure block.
     *
     * @param block      the block it places
     * @param properties the item properties
     */
    public AlienLookBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NonNull Component getName(@NonNull ItemStack stack) {
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        Map<String, String> carried = state == null ? Map.of() : state.properties();
        return Component.translatable(AlienLookNames.translationKey(getBlock().getDescriptionId(), carried,
                AlienLookStacks.lookOf(getBlock().defaultBlockState())));
    }
}
