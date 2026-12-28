package me.zziger.obsoverlay.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.zziger.obsoverlay.WorldTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.device.GLRenderDevice$ImmediateDrawCommandList", remap = false)
abstract class SodiumDrawMixin {
    @WrapOperation(method = "multiDrawElementsBaseVertex", require = 0, at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL32C;nglMultiDrawElementsBaseVertex(IJIJIJ)V"))
    private void obs_overlay$terrain(int mode, long count, int type, long indices, int draws, long baseVertex,
                                    Operation<Void> original) {
        original.call(mode, count, type, indices, draws, baseVertex);
        var targets = WorldTargets.active();
        if (targets != null) targets.terrain(() -> original.call(mode, count, type, indices, draws, baseVertex));
    }
}
