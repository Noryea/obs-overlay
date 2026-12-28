package me.zziger.obsoverlay;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import me.zziger.obsoverlay.component.AllDefaultOverlayComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.Entity;

/** Owns submissions for one camera, separate from both the public and GUI collectors. */
public final class WorldOverlay implements AutoCloseable {
    public static final int NAMES = 1, SIGNS = 2, MAPS = 4, BEACONS = 8, BANNERS = 16;
    private static Camera camera;
    private static RenderTarget localTarget;
    private final OverlayFramebuffer display;
    private final WorldTargets targets;
    private final WorldQueue queue = new WorldQueue();
    private WorldReplacementRenderer replacements;
    private ByteBufferBuilder vertices;
    private MultiBufferSource.BufferSource buffers;
    private OverlayFrame.Surface surface;
    private GpuTextureView depth;
    private ClientLevel level;
    private Entity cameraEntity;
    private int selected;
    private boolean usedDisplay;

    WorldOverlay(OverlayFramebuffer display) {
        this.display = display;
        targets = new WorldTargets(display);
    }

    static int selection() {
        return (AllDefaultOverlayComponents.nameTag.isOverlayEnabled() ? NAMES : 0)
                | (AllDefaultOverlayComponents.signText.isOverlayEnabled() ? SIGNS : 0)
                | (AllDefaultOverlayComponents.itemFrameMap.isOverlayEnabled() ? MAPS : 0)
                | (AllDefaultOverlayComponents.beaconBeam.isOverlayEnabled() ? BEACONS : 0)
                | (AllDefaultOverlayComponents.bannerCanvas.isOverlayEnabled() ? BANNERS : 0);
    }

    void begin(OverlayFrame.Surface surface) {
        this.surface = surface;
        selected = selection();
        var client = Minecraft.getInstance();
        level = client.level;
        cameraEntity = client.getCameraEntity();
        depth = client.getMainRenderTarget().getDepthTextureView();
        if (selected == 0 || level == null) targets.releaseLayers();
    }

    boolean current() {
        var client = Minecraft.getInstance();
        return surface != null && selected == selection() && level == client.level && cameraEntity == client.getCameraEntity()
                && depth == client.getMainRenderTarget().getDepthTextureView()
                && (depth == null || !depth.isClosed());
    }

    public static Camera enter(GameRenderer game, boolean primary) {
        var renderer = OBSOverlay.getRenderer();
        var world = primary && camera == null && renderer != null ? renderer.world() : null;
        int selected = world == null ? selection() : world.selected;
        return enter(game.getSubmitNodeStorage(), world, selected);
    }

    static Camera enter(SubmitNodeStorage owner, WorldOverlay world, int selected) {
        if (selected == 0 && camera == null) return null;
        return camera = new Camera(camera, owner, world, selected);
    }

    /** Selection is independent of whether a local target could be acquired. */
    public static final class Camera implements AutoCloseable {
        private final Camera previous;
        private final SubmitNodeStorage owner;
        private final WorldOverlay world;
        private final int selected;
        private SubmitNodeStorage discarded;

        private Camera(Camera previous, SubmitNodeStorage owner, WorldOverlay world, int selected) {
            this.previous = previous;
            this.owner = owner;
            this.world = world;
            this.selected = selected;
        }

        @Override
        public void close() {
            camera = previous;
            if (world != null) world.queue.reset();
        }
    }

    public static SubmitNodeCollector route(SubmitNodeCollector original, int category) {
        Camera active = camera;
        if (active == null || (active.selected & category) == 0) return original;
        WorldOverlay world = active.world;
        if (world != null && original == active.owner && world.surface != null && !world.targets.failed()) {
            return world.queue.attach(active.owner);
        }
        // Never return private geometry to the caller's public source during recovery.
        if (active.discarded == null) active.discarded = new SubmitNodeStorage();
        return active.discarded;
    }

    public enum Stage { NAMES, TEXT, GEOMETRY, PARTICLES, OTHER }

    /** Also covers replacement renderers that fetch attachments without using a RenderType. */
    public static RenderTarget localTarget() {
        return localTarget != null && RenderSystem.isOnRenderThread() ? localTarget : null;
    }

    public static void afterFeatures(SubmitNodeStorage source) {
        if (camera != null && camera.world != null && source == camera.owner) camera.world.queue.reset();
    }

    @FunctionalInterface
    public interface Feature {
        void draw(SubmitNodeCollection nodes, MultiBufferSource.BufferSource buffers);
    }

    public static WorldOverlay collecting(SubmitNodeCollection nodes, Stage stage) {
        if (camera == null || camera.world == null) return null;
        var world = camera.world;
        var local = world.queue.get(nodes);
        return local != null && local.pending(stage) && !world.targets.failed() ? world : null;
    }

    public void drawReplacements(SubmitNodeCollection nodes, MultiBufferSource.BufferSource shared) {
        drawPrivate(queue.get(nodes), shared, (order, local) -> {
            if (replacements == null) replacements = new WorldReplacementRenderer(local);
            replacements.draw(order);
        });
    }

    /** A public beam's translucent glow can cross a private map, or vice versa.
     * Preserve vanilla's group order and draw adjacent local groups in one scope. */
    public void geometryBoundary(SubmitNodeCollection nodes, MultiBufferSource.BufferSource shared,
                                 CustomFeatureRenderer renderer, RenderType type) {
        var order = queue.get(nodes);
        var groups = WorldQueue.geometry(order.details);
        if (type != null) {
            var local = groups.get(type);
            if (local != null && !local.isEmpty()) order.pendingGeometry.add(type);
            if (WorldQueue.geometry(nodes).get(type).isEmpty()) return;
        }
        if (order.pendingGeometry.isEmpty()) return;
        // All geometry lives in details, so the order's own storage is free for one group at a time.
        drawPrivate(order, shared, (batch, target) -> {
            var current = WorldQueue.geometry(batch);
            for (var layer : order.pendingGeometry) {
                current.put(layer, groups.get(layer));
                try {
                    renderer.render(batch, target);
                } finally {
                    current.clear();
                }
            }
        });
        order.pendingGeometry.clear();
    }

    public void draw(SubmitNodeCollection publicNodes, MultiBufferSource.BufferSource shared, Feature feature) {
        drawPrivate(queue.get(publicNodes).details, shared, feature);
    }

    private void drawPrivate(SubmitNodeCollection nodes, MultiBufferSource.BufferSource shared, Feature feature) {
        shared.endLastBatch();
        try (GlDrawScope ignored = new GlDrawScope()) {
            if (!targets.started()) {
                if (!current() || !surface.equals(OverlayFrame.Surface.current())) return;
                targets.start(Minecraft.getInstance().getMainRenderTarget());
                usedDisplay = true;
            }
            if (vertices == null) {
                vertices = new ByteBufferBuilder(256 * 1024);
                buffers = MultiBufferSource.immediate(vertices);
            }
            var previous = localTarget;
            try (RenderTargetScope scope = new RenderTargetScope(display, false)) {
                localTarget = display;
                feature.draw(nodes, buffers);
                buffers.endBatch();
            } finally {
                localTarget = previous;
            }
        } catch (Throwable failure) {
            targets.fail(failure);
        }
    }

    boolean finish(boolean hasGui) throws Throwable {
        boolean ready = targets.finish();
        if (usedDisplay && (selected == 0 || level == null)) {
            // The HUD can take ownership of this pair. Otherwise free it on disable,
            // while keeping it across short gaps between visible world elements.
            if (!hasGui) display.close();
            usedDisplay = false;
        }
        return ready;
    }

    void discard() {
        surface = null;
        depth = null;
        level = null;
        cameraEntity = null;
        targets.discard();
        queue.reset();
    }

    @Override
    public void close() {
        discard();
        usedDisplay = false;
        targets.releaseLayers();
        try {
            if (replacements != null) replacements.close();
        } finally {
            replacements = null;
            if (vertices != null) {
                vertices.close();
                vertices = null;
                buffers = null;
            }
        }
    }
}
