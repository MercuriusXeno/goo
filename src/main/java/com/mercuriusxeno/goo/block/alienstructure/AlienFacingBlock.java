package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.NonNull;

/**
 * The alien Facing: the face each beveled, runed or seamed alien stone wore before its stone was redrawn as a flat
 * filler, kept as a block of its own. Its material is a block state holding the nine materials whose stone was redrawn.
 * decision nine-alien-stones-are-redrawn-as-flat-fillers
 * decision alien-looks-are-block-states-never-separate-blocks
 */
public class AlienFacingBlock extends Block {

    /** The material the Facing is cut from: every alien material but Lustrous, whose stone stayed as it was. */
    public static final EnumProperty<AlienMaterial> MATERIAL = EnumProperty.create(AlienLooks.MATERIAL,
            AlienMaterial.class, AlienLooks::isFacingMaterial);

    /**
     * Creates the block, cut from the glaze.
     *
     * @param properties the block properties
     */
    public AlienFacingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MATERIAL, AlienLooks.DEFAULT_MATERIAL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(MATERIAL);
    }

    /**
     * The stack this block is picked as: its own item carrying the look it wears, so the stack reads that look's name.
     * decision alien-looks-read-the-names-i-submitted
     *
     * @param level       the level
     * @param pos         the block's position
     * @param state       the block's state
     * @param includeData whether the pick carries the block's data
     * @param player      the player picking it
     * @return the stack of its look
     */
    @Override
    public @NonNull ItemStack getCloneItemStack(@NonNull LevelReader level, @NonNull BlockPos pos,
            @NonNull BlockState state, boolean includeData, @NonNull Player player) {
        return AlienLookStacks.picked(state);
    }
}
