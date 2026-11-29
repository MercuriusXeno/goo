package com.mercuriusxeno.goo.mixin;

import com.mercuriusxeno.goo.client.ability.UpdraftWind;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells Updraft's wind of every block change the client draws, so a cell
 * placed in a chunk already loaded blows however far from the camera it stands.
 * updraft-wind-lines-blow-to-render-distance-thinned-far-away
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelUpdraftWindMixin {

    /**
     * Passes a block change on to Updraft's wind.
     *
     * @param pos         the block
     * @param old         the block that stood there
     * @param current     the block standing there now
     * @param updateFlags the update flags
     * @param ci          the callback
     */
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void goo$noteUpdraftCell(BlockPos pos, BlockState old, BlockState current, int updateFlags,
                                     CallbackInfo ci) {
        UpdraftWind.blockChanged(pos, current);
    }
}
