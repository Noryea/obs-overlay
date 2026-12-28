package me.zziger.obsoverlay.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.cursor.CursorType;
import me.zziger.obsoverlay.OBSOverlay;
import me.zziger.obsoverlay.OverlayGuiFactory;
import me.zziger.obsoverlay.OverlayRenderer;
import me.zziger.obsoverlay.WorldOverlay;
import me.zziger.obsoverlay.mixin.accessor.GuiGraphicsAccessor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private FogRenderer fogRenderer;
    @Unique private int obs_overlay$renderDepth;

    @Unique
    private boolean obs_overlay$primary() {
        return obs_overlay$renderDepth == 1 && this.getMinecraft().gameRenderer == (Object) this;
    }

    @WrapMethod(method = "render")
    private void obs_overlay$render(DeltaTracker delta, boolean level, Operation<Void> render) {
        try {
            ++obs_overlay$renderDepth;
            if (obs_overlay$primary()) {
                OverlayRenderer renderer = OBSOverlay.getRenderer();
                if (renderer != null) renderer.beginFrame((OverlayGuiFactory) this, fogRenderer);
            }
            render.call(delta, level);
        } finally {
            --obs_overlay$renderDepth;
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    private void obs_overlay$level(GameRenderer game, DeltaTracker delta, Operation<Void> render) {
        try (var ignored = WorldOverlay.enter(game, obs_overlay$primary())) {
            render.call(game, delta);
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/state/GuiRenderState;reset()V",
            ordinal = 0, shift = At.Shift.AFTER))
    private void obs_overlay$beginGuiFrame(CallbackInfo ci) {
        OverlayRenderer renderer = OBSOverlay.getRenderer();
        if (renderer != null && obs_overlay$primary()) renderer.beginGui();
    }

    @Shadow
    public abstract Minecraft getMinecraft();

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;applyCursor(Lcom/mojang/blaze3d/platform/Window;)V", shift = At.Shift.AFTER))
    private void fixCursor(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (!OBSOverlay.getIsInitialized()) return;

        GuiGraphics guiGraphics = OBSOverlay.getAPI().getOverlayGuiGraphics();
        if (guiGraphics != null && ((GuiGraphicsAccessor) guiGraphics).getPendingCursor() != CursorType.DEFAULT) {
            guiGraphics.applyCursor(this.getMinecraft().getWindow());
        }
    }
}
