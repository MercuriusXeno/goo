package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.ability.HeldBlades;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The item model property "goo:shotel_formed": how far Blade's shotel has formed in a held glove or goo, 0 none to
 * 1 whole, which the held model reads to draw the shotel's sprite growing in the grip as the hold charges.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public record ShotelFormed() implements RangeSelectItemModelProperty {

    /** The property's codec, registered as "goo:shotel_formed". */
    public static final MapCodec<ShotelFormed> MAP_CODEC = MapCodec.unit(new ShotelFormed());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return HeldBlades.formedIn(owner instanceof LivingEntity living ? living : null, stack);
    }

    @Override
    public MapCodec<ShotelFormed> type() {
        return MAP_CODEC;
    }
}
