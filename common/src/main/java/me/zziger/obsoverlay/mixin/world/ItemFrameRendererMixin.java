package me.zziger.obsoverlay.mixin.world;

import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
    // Keep the backing and the separate name submission. A hand can use the very
    // same map texture in this frame, so never classify MapRenderer globally.
    @ModifyArg(method = "submit", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MapRenderer;render(Lnet/minecraft/client/renderer/state/MapRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ZI)V"))
    private SubmitNodeCollector obs_overlay$map(SubmitNodeCollector original) {
        return WorldOverlay.route(original, WorldOverlay.MAPS);
    }
}
