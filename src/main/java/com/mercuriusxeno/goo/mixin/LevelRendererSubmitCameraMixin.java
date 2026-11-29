package com.mercuriusxeno.goo.mixin;

import com.mercuriusxeno.goo.client.TranslucentVisualPath;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks the camera a level pass submits from as the pass begins submitting its entities, block entities and
 * particles. Minecraft 26.3's level render submits them before its frame graph runs, so before NeoForge's
 * AfterOpaqueBlocks stage, where the camera was marked under 26.1; the glove arm layer reads it to record each
 * caster's drawn palm, and without it the third-person blob stood at the body's estimated hand beside the glove
 * (defect row 55).
 * decision third-person-blob-stands-above-the-drawn-palm
 * decision minecraft-26-3-update-is-a-port-to-parity
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSubmitCameraMixin {

    /**
     * Marks the pass's camera before anything in it submits.
     *
     * @param levelRenderState the pass's level render state
     * @param collector        the node collector
     * @param renderOutline    whether the pass draws entity outlines
     * @param callback         the injection callback
     */
    @Inject(method = "submitFeatures", at = @At("HEAD"))
    private void goo$markTheSubmittingCamera(LevelRenderState levelRenderState, SubmitNodeCollector collector,
                                             boolean renderOutline, CallbackInfo callback) {
        TranslucentVisualPath.beginLevelSubmit(levelRenderState.cameraRenderState.pos);
    }
}
