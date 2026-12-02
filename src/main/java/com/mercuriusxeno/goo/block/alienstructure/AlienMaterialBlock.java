package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.NonNull;
import java.util.List;

/**
 * An alien structure block whose look is the material it is cut from, held as a block state so one block carries
 * every material: alien stone and alien tile.
 * decision warrens-hold-xeno-rich-alien-blocks
 */
public class AlienMaterialBlock extends Block {

    /** The material the block is cut from. */
    public static final EnumProperty<AlienMaterial> MATERIAL = EnumProperty.create(AlienLooks.MATERIAL,
            AlienMaterial.class);
    /** The state properties alien stone and alien tile hold. */
    public static final List<Property<?>> STATE_PROPERTIES = List.of(MATERIAL);

    /**
     * Creates the block, cut from the glaze.
     *
     * @param properties the block properties
     */
    public AlienMaterialBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MATERIAL, AlienLooks.DEFAULT_MATERIAL));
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
