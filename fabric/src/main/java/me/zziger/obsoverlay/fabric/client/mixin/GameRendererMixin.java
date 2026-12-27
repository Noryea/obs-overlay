package me.zziger.obsoverlay.fabric.client.mixin;

import me.zziger.obsoverlay.OverlayGuiFactory;
import net.fabricmc.fabric.impl.client.rendering.GuiRendererExtensions;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.GuiBannerResultRenderer;
import net.minecraft.client.gui.render.pip.GuiBookModelRenderer;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.gui.render.pip.GuiProfilerChartRenderer;
import net.minecraft.client.gui.render.pip.GuiSignRenderer;
import net.minecraft.client.gui.render.pip.GuiSkinRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin implements OverlayGuiFactory {
    @Override
    public GuiRenderer obs_overlay$createGuiRenderer(GuiRenderState state) {
        GameRenderer game = (GameRenderer) (Object) this;
        var client = game.getMinecraft();
        var buffers = client.renderBuffers().bufferSource();
        var nodes = game.getSubmitNodeStorage();
        // GuiRenderer.close() closes its PiPs. Never borrow the vanilla renderer instances.
        var renderer = new GuiRenderer(state, buffers, nodes, game.getFeatureRenderDispatcher(), List.of(
                new GuiEntityRenderer(buffers, client.getEntityRenderDispatcher()),
                new GuiSkinRenderer(buffers),
                new GuiBookModelRenderer(buffers),
                new GuiBannerResultRenderer(buffers, client.getAtlasManager()),
                new GuiSignRenderer(buffers, client.getAtlasManager()),
                new GuiProfilerChartRenderer(buffers)
        ));
        try {
            // Fabric normally performs this registration only for GameRenderer's own GuiRenderer.
            if (renderer instanceof GuiRendererExtensions extensions) extensions.fabric_onReady(nodes);
            return renderer;
        } catch (Throwable failure) {
            renderer.close();
            throw failure;
        }
    }
}
