package me.zziger.obsoverlay.mixin.accessor;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OutlineBufferSource.class)
public interface OutlineBufferSourceAccessor {
    @Accessor("outlineBufferSource")
    MultiBufferSource.BufferSource obs_overlay$outlineBuffers();
}
