package me.zziger.obsoverlay.mixin.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.zziger.obsoverlay.OBSOverlay;
import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @Inject(method = "getParticlesTarget", at = @At("HEAD"), cancellable = true)
    private void obs_overlay$privateParticles(CallbackInfoReturnable<RenderTarget> cir) {
        // A replacement particle group can run before this frame-graph resource
        // exists. Vanilla and Iris both draw into the local main target for null.
        if (WorldOverlay.localTarget() != null) cir.setReturnValue(null);
    }

    @Inject(method = {"onResourceManagerReload", "setLevel"}, at = @At("HEAD"))
    private void obs_overlay$invalidate(CallbackInfo ci) {
        var renderer = OBSOverlay.getRenderer();
        if (renderer != null) renderer.invalidateResources();
    }
}
