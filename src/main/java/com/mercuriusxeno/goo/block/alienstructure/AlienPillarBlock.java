package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.NonNull;
import java.util.List;

/**
 * Alien pillar: the alien structure family's column, standing along the axis it is placed on, its material and its
 * carving held as block states so one block carries every style in every material.
 * decision warrens-hold-xeno-rich-alien-blocks
 */
public final class AlienPillarBlock extends RotatedPillarBlock {

    /** The style the column is carved in. */
    public static final EnumProperty<PillarStyle> STYLE = EnumProperty.create(AlienLooks.STYLE, PillarStyle.class);
    /** The state properties alien pillar holds. */
    public static final List<Property<?>> STATE_PROPERTIES = List.of(AXIS, AlienMaterialBlock.MATERIAL, STYLE);

    /**
     * Creates the column, fluted and upright.
     *
     * @param properties the block properties
     */
    public AlienPillarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AlienMaterialBlock.MATERIAL, AlienLooks.DEFAULT_MATERIAL)
                .setValue(STYLE, AlienLooks.DEFAULT_STYLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(STATE_PROPERTIES.toArray(Property<?>[]::new));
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
