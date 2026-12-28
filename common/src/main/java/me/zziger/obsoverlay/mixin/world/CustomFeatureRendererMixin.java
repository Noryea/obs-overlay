package me.zziger.obsoverlay.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.zziger.obsoverlay.WorldGeometryStorage;
import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage.CustomGeometrySubmit;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Mixin(CustomFeatureRenderer.class)
abstract class CustomFeatureRendererMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"))
    private Iterator<Map.Entry<RenderType, List<CustomGeometrySubmit>>> obs_overlay$batchOrder(
            Iterator<Map.Entry<RenderType, List<CustomGeometrySubmit>>> original,
            @Local(argsOnly = true) SubmitNodeCollection nodes,
            @Local(argsOnly = true) MultiBufferSource.BufferSource shared) {
        if (!(shared instanceof WorldGeometryStorage.BatchOrder order)
                || WorldOverlay.collecting(nodes, WorldOverlay.Stage.GEOMETRY) == null) return original;
        var entries = new ArrayList<Map.Entry<RenderType, List<CustomGeometrySubmit>>>();
        original.forEachRemaining(entries::add);
        entries.sort(Comparator.comparingInt(entry -> order.obs_overlay$priority(entry.getKey())));
        return entries.iterator();
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private RenderType obs_overlay$beforeGroup(RenderType type, @Local(argsOnly = true) SubmitNodeCollection nodes,
                                               @Local(argsOnly = true) MultiBufferSource.BufferSource shared) {
        var world = WorldOverlay.collecting(nodes, WorldOverlay.Stage.GEOMETRY);
        if (world != null) world.geometryBoundary(nodes, shared, (CustomFeatureRenderer) (Object) this, type);
        return type;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void obs_overlay$remaining(SubmitNodeCollection nodes, MultiBufferSource.BufferSource shared, CallbackInfo ci) {
        var world = WorldOverlay.collecting(nodes, WorldOverlay.Stage.GEOMETRY);
        if (world != null) world.geometryBoundary(nodes, shared, (CustomFeatureRenderer) (Object) this, null);
    }
}
