package me.zziger.obsoverlay.mixin.world;

import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.opengl.GlRenderPass;
import com.mojang.blaze3d.opengl.GlRenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.zziger.obsoverlay.WorldTargets;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

@Mixin(GlCommandEncoder.class)
abstract class GlCommandEncoderMixin {
    @Shadow
    private void drawFromBuffers(GlRenderPass pass, int first, int index, int count, VertexFormat.IndexType type,
                                 GlRenderPipeline pipeline, int instances) {
        throw new AssertionError();
    }

    @Inject(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;",
            at = @At("HEAD"))
    private void obs_overlay$prepare(Supplier<String> label, GpuTextureView color, OptionalInt clearColor,
                                     GpuTextureView depth, OptionalDouble clearDepth, CallbackInfoReturnable<RenderPass> cir) {
        var targets = WorldTargets.active();
        if (targets != null) targets.beforePass(color.texture());
    }

    @Inject(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;",
            at = @At("RETURN"))
    private void obs_overlay$pass(Supplier<String> label, GpuTextureView color, OptionalInt clearColor,
                                  GpuTextureView depth, OptionalDouble clearDepth, CallbackInfoReturnable<RenderPass> cir) {
        var targets = WorldTargets.active();
        if (targets != null) targets.beginPass(color, depth, (clearColor.isPresent() ? GL11.GL_COLOR_BUFFER_BIT : 0)
                | (depth != null && clearDepth.isPresent() ? GL11.GL_DEPTH_BUFFER_BIT : 0));
    }

    @Inject(method = "trySetup", at = @At("HEAD"))
    private void obs_overlay$setup(CallbackInfoReturnable<Boolean> cir) {
        var targets = WorldTargets.active();
        if (targets != null) targets.setup();
    }

    @ModifyArg(method = "trySetup", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_activeTexture(I)V"))
    private int obs_overlay$unit(int unit) {
        var targets = WorldTargets.active();
        if (targets != null) targets.textureUnit(unit);
        return unit;
    }

    @ModifyArg(method = "trySetup", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_bindTexture(I)V"))
    private int obs_overlay$sample(int texture) {
        var targets = WorldTargets.active();
        if (targets != null) targets.sample(texture);
        return texture;
    }

    @Inject(method = "trySetup", at = @At("RETURN"))
    private void obs_overlay$output(CallbackInfoReturnable<Boolean> cir) {
        var targets = WorldTargets.active();
        if (targets != null && cir.getReturnValueZ()) targets.resolveOutput();
    }

    @Inject(method = "drawFromBuffers", at = @At("RETURN"))
    private void obs_overlay$mirror(GlRenderPass pass, int first, int index, int count, VertexFormat.IndexType type,
                                    GlRenderPipeline pipeline, int instances, CallbackInfo ci) {
        var targets = WorldTargets.active();
        if (targets != null && targets.needsDraw()) {
            targets.draw(() -> drawFromBuffers(pass, first, index, count, type, pipeline, instances));
        }
    }

    @Inject(method = "clearDepthTexture", at = @At("RETURN"))
    private void obs_overlay$depth(GpuTexture depth, double value, CallbackInfo ci) {
        var targets = WorldTargets.active();
        if (targets != null) targets.clearDepth(depth, value);
    }

    @Inject(method = "clearColorTexture", at = @At("RETURN"))
    private void obs_overlay$color(GpuTexture color, int value, CallbackInfo ci) {
        var targets = WorldTargets.active();
        if (targets != null) targets.clear(color, value, null, 1);
    }

    @Inject(method = "clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V",
            at = @At("RETURN"))
    private void obs_overlay$clear(GpuTexture color, int value, GpuTexture depth, double depthValue, CallbackInfo ci) {
        var targets = WorldTargets.active();
        if (targets != null) targets.clear(color, value, depth, depthValue);
    }

    @Inject(method = "clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;DIIII)V",
            at = @At("RETURN"))
    private void obs_overlay$clearRegion(GpuTexture color, int value, GpuTexture depth, double depthValue,
                                         int x, int y, int width, int height, CallbackInfo ci) {
        var targets = WorldTargets.active();
        if (targets != null) targets.clearRegion(color, value, depthValue, x, y, width, height);
    }
}
