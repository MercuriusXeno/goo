package com.mercuriusxeno.gametestsites.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mercuriusxeno.gametestsites.GooSiteSelector;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Hands the game test server's runner goo's site selector in place of
 * Minecraft's StructureGridSpawner, which stands sites 5 blocks apart and never
 * clears a finished one.
 *
 * <p>Decision goo-site-selector-spaces-every-gametest.
 */
@Mixin(GameTestServer.class)
abstract class GameTestServerSiteSelectorMixin {
    @ModifyArg(method = "startTests", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/gametest/framework/GameTestRunner$Builder;newStructureSpawner("
                    + "Lnet/minecraft/gametest/framework/GameTestRunner$StructureSpawner;)"
                    + "Lnet/minecraft/gametest/framework/GameTestRunner$Builder;"))
    private GameTestRunner.StructureSpawner gametestsites$standsEachTestOnItsOwnSite(
            GameTestRunner.StructureSpawner vanillaGrid, @Local BlockPos startPos) {
        return new GooSiteSelector(startPos);
    }
}
