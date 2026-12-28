package me.zziger.obsoverlay.mixin.world;

import me.zziger.obsoverlay.WorldOverlay;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    // Intercept the virtual call. The player override submits the score before the
    // ordinary name tag (and before NeoForge posts its name tag event).
    @ModifyArg(method = "submit", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submitNameTag(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"))
    private SubmitNodeCollector obs_overlay$name(SubmitNodeCollector original) {
        return WorldOverlay.route(original, WorldOverlay.NAMES);
    }
}
