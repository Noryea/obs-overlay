package me.zziger.obsoverlay.mixin;

import com.mojang.blaze3d.platform.Window;
import me.zziger.obsoverlay.OBSOverlay;
import me.zziger.obsoverlay.OverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class WindowMixin {
    // updateFullscreen swaps a second time without running Minecraft's normal blit.
    @Inject(method = "updateDisplay", at = @At("HEAD"))
    private void obs_overlay$guardExtraSwap(CallbackInfo ci) {
        OverlayRenderer renderer = OBSOverlay.getRenderer();
        if (renderer != null) renderer.beforeWindowSwap((Window) (Object) this);
    }
}
