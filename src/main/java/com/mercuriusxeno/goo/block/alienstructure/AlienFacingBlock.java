package com.mercuriusxeno.goo.block.alienstructure;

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
        registerDefaultState(stateDefinition.any().setValue(MATERIAL, AlienMaterial.GLAZED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(MATERIAL);
    }
}
