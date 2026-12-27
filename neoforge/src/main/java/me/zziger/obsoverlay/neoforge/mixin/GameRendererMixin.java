package me.zziger.obsoverlay.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.zziger.obsoverlay.OverlayGuiFactory;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.neoforge.client.gui.PictureInPictureRendererRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin implements OverlayGuiFactory {
    @Unique
    private List<PictureInPictureRendererRegistration<?>> obs_overlay$registrations;

    // Keep the factories, including other mods' registrations, without firing the event twice.
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;gatherPictureInPictureRenderers(Ljava/util/List;)Ljava/util/List;",
            remap = false))
    private List<PictureInPictureRendererRegistration<?>> obs_overlay$captureRegistrations(
            List<PictureInPictureRendererRegistration<?>> registrations) {
        obs_overlay$registrations = registrations;
        return registrations;
    }

    @Override
    public GuiRenderer obs_overlay$createGuiRenderer(GuiRenderState state) {
        GameRenderer game = (GameRenderer) (Object) this;
        return new GuiRenderer(state, game.getMinecraft().renderBuffers().bufferSource(),
                game.getSubmitNodeStorage(), game.getFeatureRenderDispatcher(), obs_overlay$registrations);
    }
}
