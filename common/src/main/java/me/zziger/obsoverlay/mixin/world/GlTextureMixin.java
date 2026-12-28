package me.zziger.obsoverlay.mixin.world;

import com.mojang.blaze3d.opengl.GlTexture;
import me.zziger.obsoverlay.WorldTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlTexture.class)
abstract class GlTextureMixin {
    @Inject(method = "getFbo", at = @At("HEAD"))
    private void obs_overlay$beforeTerrain(CallbackInfoReturnable<Integer> cir) {
        var targets = WorldTargets.active();
        if (targets != null) targets.beforeWrite((GlTexture) (Object) this);
    }
}
