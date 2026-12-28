package me.zziger.obsoverlay.mixin.world;

import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractSignRenderer.class)
abstract class SignRendererMixin {
    // Both faces, outside any text cache. The board has already been submitted.
    @ModifyArg(method = "submitSignWithText", index = 2, require = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/AbstractSignRenderer;submitSignText(Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V"))
    private SubmitNodeCollector obs_overlay$signText(SubmitNodeCollector original) {
        return WorldOverlay.route(original, WorldOverlay.SIGNS);
    }
}
