package me.zziger.obsoverlay.neoforge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.zziger.obsoverlay.WorldOverlay;
import me.zziger.obsoverlay.neoforge.OBSOverlayNeoForge;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {
    @ModifyArg(method = "submit", index = 3, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/neoforged/neoforge/client/event/RenderItemInFrameEvent;<init>(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lnet/minecraft/client/renderer/entity/ItemFrameRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private SubmitNodeCollector obs_overlay$replace(ItemFrameRenderState state, ItemFrameRenderer<?> renderer,
                                                  PoseStack stack, SubmitNodeCollector original) {
        return OBSOverlayNeoForge.isFramedMap(state)
                ? WorldOverlay.route(original, WorldOverlay.MAPS) : original;
    }
}
