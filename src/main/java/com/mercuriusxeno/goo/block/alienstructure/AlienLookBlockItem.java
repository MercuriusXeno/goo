package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;

/**
 * An alien stone, glyph, tile or pillar stack, named by the look its block state carries: Gloam Stone, Runic Pillar,
 * Lattice Tile. A stack carrying no state reads its block's name.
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
        if (state == null || state.isEmpty()) {
            return super.getName(stack);
        }
        return Component.translatable(AlienLookNames.translationKey(getBlock().getDescriptionId(),
                state.properties()));
    }
}
