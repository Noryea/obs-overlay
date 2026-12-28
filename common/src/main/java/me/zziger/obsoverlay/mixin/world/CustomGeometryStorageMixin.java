package me.zziger.obsoverlay.mixin.world;

import com.mojang.blaze3d.vertex.PoseStack;
import me.zziger.obsoverlay.WorldGeometryStorage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage.CustomGeometrySubmit;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(CustomFeatureRenderer.Storage.class)
abstract class CustomGeometryStorageMixin implements WorldGeometryStorage {
    @Shadow @Final private Map<RenderType, List<CustomGeometrySubmit>> customGeometrySubmits;
    @Unique private Map<RenderType, List<CustomGeometrySubmit>> obs_overlay$shared;

    @Override
    public Map<RenderType, List<CustomGeometrySubmit>> obs_overlay$groups() {
        return customGeometrySubmits;
    }

    @Override
    public void obs_overlay$pair(Map<RenderType, List<CustomGeometrySubmit>> shared) {
        obs_overlay$shared = shared;
    }

    @Inject(method = "add", at = @At("HEAD"))
    private void obs_overlay$reserve(PoseStack stack, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer,
                                     CallbackInfo ci) {
        // Iris may wrap a block entity's type between submission and storage. Use
        // the final key. The callback and pose are kept exclusively on the local side.
        if (obs_overlay$shared != null) obs_overlay$shared.computeIfAbsent(type, ignored -> new ArrayList<>());
    }
}
