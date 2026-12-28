package me.zziger.obsoverlay.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.state.BannerRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BannerRenderer.class)
abstract class BannerRendererMixin {
    @Unique private static SubmitNodeCollector obs_overlay$placedBanner;

    // The static helper is shared with the item renderer. Only the block entry point
    // establishes this scope, even when a banner is held in the very same frame.
    @WrapMethod(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/BannerRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V")
    private void obs_overlay$placed(BannerRenderState state, PoseStack stack, SubmitNodeCollector collector,
                                    CameraRenderState camera, Operation<Void> original) {
        var previous = obs_overlay$placedBanner;
        try {
            obs_overlay$placedBanner = collector;
            original.call(state, stack, collector, camera);
        } finally {
            obs_overlay$placedBanner = previous;
        }
    }

    // The pole and crossbar were already submitted. Keep the canvas, dye and all patterns together.
    @ModifyArg(method = "submitBanner", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BannerRenderer;submitPatterns(Lnet/minecraft/client/resources/model/MaterialSet;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IILnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/resources/model/Material;ZLnet/minecraft/world/item/DyeColor;Lnet/minecraft/world/level/block/entity/BannerPatternLayers;ZLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;I)V"))
    private static SubmitNodeCollector obs_overlay$canvas(SubmitNodeCollector original) {
        return original == obs_overlay$placedBanner ? WorldOverlay.route(original, WorldOverlay.BANNERS) : original;
    }
}
