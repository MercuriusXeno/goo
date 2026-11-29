package com.mercuriusxeno.goo.block.alienstructure;

import com.mercuriusxeno.goo.registry.GooBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.NonNull;

/**
 * The alien cache, a sealed alien crate in the alien structure family that opens like a chest on the loot it was
 * placed with. Its look is a block state, the glazed crate or the hex-sealed case the operator picked from drafts.
 * decision lunar-loot-sits-in-a-new-alien-cache-block
 */
public class AlienCacheBlock extends BaseEntityBlock {

    /** The look the cache is cut in, one of the two the operator picked. */
    public static final EnumProperty<AlienMaterial> LOOK = EnumProperty.create("look", AlienMaterial.class,
            AlienMaterial.GLAZED, AlienMaterial.HEX_CELLS);

    /**
     * Creates the cache, cut in the glaze.
     *
     * @param properties the block properties
     */
    public AlienCacheBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOOK, AlienMaterial.GLAZED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(LOOK);
    }

    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return new AlienCacheBlockEntity(GooBlockEntities.ALIEN_CACHE.get(), pos, state);
    }

    @Override
    protected @NonNull InteractionResult useWithoutItem(@NonNull BlockState state, @NonNull Level level,
            @NonNull BlockPos pos, @NonNull Player player, @NonNull BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof AlienCacheBlockEntity cache) {
            player.openMenu(cache);
        }
        return InteractionResult.SUCCESS;
    }
}
