package me.zziger.obsoverlay.mixin.world;

import com.llamalad7.mixinextras.sugar.Local;
import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import net.minecraft.client.renderer.feature.ParticleFeatureRenderer;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each feature sees only its own nodes, at its normal position in each order. */
@Mixin(FeatureRenderDispatcher.class)
abstract class FeatureRenderDispatcherMixin {
    @Shadow @Final private SubmitNodeStorage submitNodeStorage;
    @Shadow @Final private MultiBufferSource.BufferSource bufferSource;
    @Shadow @Final private Font font;
    @Shadow @Final private NameTagFeatureRenderer nameTagFeatureRenderer;
    @Shadow @Final private TextFeatureRenderer textFeatureRenderer;
    @Shadow @Final private ParticleFeatureRenderer particleFeatureRenderer;

    @Inject(method = "renderAllFeatures", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/feature/NameTagFeatureRenderer;render(Lnet/minecraft/client/renderer/SubmitNodeCollection;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/gui/Font;)V"))
    private void obs_overlay$names(CallbackInfo ci, @Local SubmitNodeCollection nodes) {
        WorldOverlay other = WorldOverlay.collecting(nodes, WorldOverlay.Stage.OTHER);
        if (other != null) other.drawReplacements(nodes, bufferSource);
        WorldOverlay world = WorldOverlay.collecting(nodes, WorldOverlay.Stage.NAMES);
        if (world != null) world.draw(nodes, bufferSource, (local, buffers) -> nameTagFeatureRenderer.render(local, buffers, font));
    }

    @Inject(method = "renderAllFeatures", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/feature/TextFeatureRenderer;render(Lnet/minecraft/client/renderer/SubmitNodeCollection;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V"))
    private void obs_overlay$text(CallbackInfo ci, @Local SubmitNodeCollection nodes) {
        WorldOverlay world = WorldOverlay.collecting(nodes, WorldOverlay.Stage.TEXT);
        if (world != null) world.draw(nodes, bufferSource, textFeatureRenderer::render);
    }

    @Inject(method = "renderAllFeatures", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/feature/ParticleFeatureRenderer;render(Lnet/minecraft/client/renderer/SubmitNodeCollection;)V"))
    private void obs_overlay$particles(CallbackInfo ci, @Local SubmitNodeCollection nodes) {
        // Iris tracks which particle layers to draw on this instance, even with shaders off.
        var world = WorldOverlay.collecting(nodes, WorldOverlay.Stage.PARTICLES);
        if (world != null) world.draw(nodes, bufferSource, (local, buffers) -> particleFeatureRenderer.render(local));
    }

    @Inject(method = "renderAllFeatures", at = @At("RETURN"))
    private void obs_overlay$clear(CallbackInfo ci) {
        WorldOverlay.afterFeatures(submitNodeStorage);
    }
}
