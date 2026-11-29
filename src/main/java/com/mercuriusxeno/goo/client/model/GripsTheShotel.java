package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.ability.HeldBlades;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The item model condition "goo:grips_the_shotel": true for the glove or goo a player casts from while Blade's
 * shotel stands in it or forms in it under a held right click, so the held caster draws as a hand gripping the
 * shotel under a held sword's transforms.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public record GripsTheShotel() implements ConditionalItemModelProperty {

    /** The condition's codec, registered as "goo:grips_the_shotel". */
    public static final MapCodec<GripsTheShotel> MAP_CODEC = MapCodec.unit(new GripsTheShotel());

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                       ItemDisplayContext displayContext) {
        return HeldBlades.formedIn(owner, stack) > 0f;
    }

    @Override
    public MapCodec<GripsTheShotel> type() {
        return MAP_CODEC;
    }
}
