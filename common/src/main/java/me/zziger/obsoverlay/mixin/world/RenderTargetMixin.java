package me.zziger.obsoverlay.mixin.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.zziger.obsoverlay.WorldTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTarget.class)
abstract class RenderTargetMixin {
    @Inject(method = "copyDepthFrom", at = @At("RETURN"))
    private void obs_overlay$depth(RenderTarget source, CallbackInfo ci) {
        var targets = WorldTargets.active();
        if (targets != null) targets.depthCopied((RenderTarget) (Object) this, source);
    }
}
