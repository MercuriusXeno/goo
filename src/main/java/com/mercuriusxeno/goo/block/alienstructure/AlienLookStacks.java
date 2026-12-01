package com.mercuriusxeno.goo.block.alienstructure;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The stack a placed alien structure block is picked as: its own item carrying the look its block state wears, its
 * material and a pillar's carving style but never its axis, so the stack reads the look's name and places that look.
 * decision alien-looks-read-the-names-i-submitted
 */
public final class AlienLookStacks {

    private AlienLookStacks() {
    }

    /**
     * The stack a placed block is picked as.
     *
     * @param state the placed block's state
     * @return its item carrying its look
     */
    public static ItemStack picked(BlockState state) {
        ItemStack stack = new ItemStack(state.getBlock());
        stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(lookOf(state)));
        return stack;
    }

    /**
     * The look a placed block wears, as its stack carries it.
     *
     * @param state the placed block's state
     * @return its material, and a pillar's carving style
     */
    public static Map<String, String> lookOf(BlockState state) {
        Map<String, String> look = new LinkedHashMap<>();
        for (Property<?> property : state.getProperties()) {
            if (AlienLooks.MATERIAL.equals(property.getName()) || AlienLooks.STYLE.equals(property.getName())) {
                look.put(property.getName(), valueName(state, property));
            }
        }
        return look;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
