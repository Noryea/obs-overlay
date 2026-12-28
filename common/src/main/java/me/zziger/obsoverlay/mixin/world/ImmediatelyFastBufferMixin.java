package me.zziger.obsoverlay.mixin.world;

import me.zziger.obsoverlay.WorldGeometryStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.core.BatchableBufferSource", remap = false)
abstract class ImmediatelyFastBufferMixin implements WorldGeometryStorage.BatchOrder {
    @Shadow protected abstract int getRenderTypeOrder(RenderType type);

    @Override
    public int obs_overlay$priority(RenderType type) {
        return getRenderTypeOrder(type);
    }
}
