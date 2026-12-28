package me.zziger.obsoverlay;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import me.zziger.obsoverlay.mixin.accessor.BufferSourceAccessor;
import me.zziger.obsoverlay.mixin.accessor.OutlineBufferSourceAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

/** Isolated block entity models and replacements submitted by rendering events. */
final class WorldReplacementRenderer implements AutoCloseable {
    private final SubmitNodeStorage commands = new SubmitNodeStorage();
    private final OutlineBufferSource outlines = new OutlineBufferSource();
    private final ByteBufferBuilder cracks = new ByteBufferBuilder(16 * 1024);
    private final MultiBufferSource.BufferSource crumbling = MultiBufferSource.immediate(cracks);
    private final MultiBufferSource.BufferSource local;
    private final FeatureRenderDispatcher dispatcher;

    WorldReplacementRenderer(MultiBufferSource.BufferSource local) {
        this.local = local;
        var client = Minecraft.getInstance();
        dispatcher = new FeatureRenderDispatcher(commands, client.getBlockRenderer(), local,
                client.getAtlasManager(), outlines, crumbling, client.font);
    }

    void draw(SubmitNodeCollection order) {
        commands.getSubmitsPerOrder().put(0, order);
        try {
            dispatcher.renderAllFeatures();
            // A crack layer can start before all models sharing the same sheet have been emitted.
            local.endBatch();
            outlines.endOutlineBatch();
            crumbling.endBatch();
            dispatcher.endFrame();
        } finally {
            commands.getSubmitsPerOrder().clear();
        }
    }

    @Override
    public void close() {
        try {
            dispatcher.close();
        } finally {
            cracks.close();
            // OutlineBufferSource owns one native builder but has no public close method.
            var buffer = ((OutlineBufferSourceAccessor) outlines).obs_overlay$outlineBuffers();
            ((BufferSourceAccessor) buffer).obs_overlay$sharedBuffer().close();
        }
    }
}
