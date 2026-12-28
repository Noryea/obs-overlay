package me.zziger.obsoverlay.mixin.world;

import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BeaconRenderer.class)
abstract class BeaconRendererMixin {
    // Only the beacon's beam sections pass through this entry point.
    @ModifyVariable(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/BeaconRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At("HEAD"), argsOnly = true, index = 3)
    private SubmitNodeCollector obs_overlay$beam(SubmitNodeCollector original) {
        return WorldOverlay.route(original, WorldOverlay.BEACONS);
    }
}
