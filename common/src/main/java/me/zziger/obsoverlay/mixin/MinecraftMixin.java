package me.zziger.obsoverlay.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import me.zziger.obsoverlay.OBSOverlay;
import me.zziger.obsoverlay.OverlayRenderer;
import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @ModifyReturnValue(method = "getMainRenderTarget", at = @At("RETURN"))
    private RenderTarget obs_overlay$worldTarget(RenderTarget main) {
        var local = WorldOverlay.localTarget();
        return local != null ? local : main;
    }

    @Inject(method = "onGameLoadFinished", at = @At("RETURN"))
    private void onGameLoadFinished(CallbackInfo ci) {
        OBSOverlay.initRender();
    }

    @Inject(method = "close()V", at = @At("HEAD"))
    private void obs_overlay$close(CallbackInfo ci) {
        OBSOverlay.closeRender();
    }

    @Inject(method = {"resizeDisplay()V", "runTick(Z)V"}, at = @At("HEAD"))
    private void obs_overlay$discardPreviousFrame(CallbackInfo ci) {
        OverlayRenderer renderer = OBSOverlay.getRenderer();
        if (renderer != null) renderer.discardFrame();
    }

    @Inject(method = "runTick(Z)V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = At.Shift.AFTER))
    private void obs_overlay$prepareDisplay(CallbackInfo ci) {
        OverlayRenderer renderer = OBSOverlay.getRenderer();
        if (renderer != null) renderer.prepareDisplay();
    }
}
