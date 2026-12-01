package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

/**
 * The alien cache's contents: a chest's three rows, rolled from the loot table the cache was placed with the first
 * time it opens, and kept with it after.
 * decision lunar-loot-sits-in-a-new-alien-cache-block
 */
public class AlienCacheBlockEntity extends RandomizableContainerBlockEntity {

    /** A chest's three rows of nine. */
    private static final int SLOTS = 27;
    private static final Component NAME = Component.translatable("container.goo.alien_cache");
    /** The seal breaking as it opens: a barrel's opening, quieter and lower. */
    private static final float OPEN_VOLUME = 0.5F;
    private static final float OPEN_PITCH = 0.8F;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    /**
     * Creates the cache's contents.
     *
     * @param type  the block entity type
     * @param pos   the cache's position
     * @param state the cache's state
     */
    public AlienCacheBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected @NonNull NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(@NonNull NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected @NonNull Component getDefaultName() {
        return NAME;
    }

    @Override
    protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
        return ChestMenu.threeRows(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        if (!trySaveLootTable(output)) {
            ContainerHelper.saveAllItems(output, items);
        }
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        if (!tryLoadLootTable(input)) {
            ContainerHelper.loadAllItems(input, items);
        }
    }

    @Override
    public void startOpen(@NonNull ContainerUser user) {
        super.startOpen(user);
        if (level != null && !remove) {
            level.playSound(null, worldPosition, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, OPEN_VOLUME, OPEN_PITCH);
        }
    }
}
