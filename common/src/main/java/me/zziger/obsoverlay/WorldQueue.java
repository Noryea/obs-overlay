package me.zziger.obsoverlay;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Pair orders by identity. An atlas generator may run its own dispatcher during submission. */
final class WorldQueue extends SubmitNodeStorage {
    private final IdentityHashMap<SubmitNodeCollection, Order> pairs = new IdentityHashMap<>();
    private SubmitNodeStorage owner;

    WorldQueue attach(SubmitNodeStorage owner) {
        this.owner = owner;
        return this;
    }

    @Override
    public SubmitNodeCollection order(int order) {
        var local = (Order) getSubmitsPerOrder().computeIfAbsent(order, key -> new Order(this));
        // Reserve the public iteration slot even if its only work is a private map label.
        if (local.shared == null) {
            local.shared = owner.order(order);
            pairs.put(local.shared, local);
        }
        return local;
    }

    Order get(SubmitNodeCollection nodes) {
        return pairs.get(nodes);
    }

    static Map<RenderType, List<CustomGeometrySubmit>> geometry(SubmitNodeCollection nodes) {
        return ((WorldGeometryStorage) nodes.getCustomGeometrySubmits()).obs_overlay$groups();
    }

    void reset() {
        if (owner == null) return;
        clear();
        endFrame();
        pairs.clear();
        owner = null;
    }

    /** Usual features keep their exact slots. Other replacement nodes use the vanilla dispatcher. */
    static final class Order extends SubmitNodeCollection {
        final SubmitNodeCollection details;
        private SubmitNodeCollection shared;
        final List<RenderType> pendingGeometry = new ArrayList<>();
        private boolean names, geometry;

        Order(SubmitNodeStorage parent) {
            super(parent);
            details = new SubmitNodeCollection(parent);
        }

        @Override
        public void submitNameTag(PoseStack stack, Vec3 position, int offset, Component text, boolean through,
                                  int light, double distance, CameraRenderState camera) {
            if (position == null) return;
            names = true;
            details.submitNameTag(stack, position, offset, text, through, light, distance, camera);
        }

        @Override
        public void submitText(PoseStack stack, float x, float y, FormattedCharSequence text, boolean shadow,
                               Font.DisplayMode mode, int light, int color, int background, int outline) {
            if (text == FormattedCharSequence.EMPTY && background == 0) return;
            details.submitText(stack, x, y, text, shadow, mode, light, color, background, outline);
        }

        @Override
        public void submitCustomGeometry(PoseStack stack, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer) {
            if (!geometry) {
                ((WorldGeometryStorage) details.getCustomGeometrySubmits()).obs_overlay$pair(WorldQueue.geometry(shared));
                geometry = true;
            }
            details.submitCustomGeometry(stack, type, renderer);
        }

        @Override
        public void submitParticleGroup(SubmitNodeCollector.ParticleGroupRenderer group) {
            details.submitParticleGroup(group);
        }

        boolean pending(WorldOverlay.Stage stage) {
            return switch (stage) {
                case NAMES -> names;
                case TEXT -> !details.getTextSubmits().isEmpty();
                case GEOMETRY -> geometry;
                case PARTICLES -> !details.getParticleGroupRenderers().isEmpty();
                case OTHER -> super.wasUsed();
            };
        }

        @Override
        public boolean wasUsed() {
            return super.wasUsed() || details.wasUsed();
        }

        @Override
        public void endFrame() {
            super.endFrame();
            if (geometry) ((WorldGeometryStorage) details.getCustomGeometrySubmits()).obs_overlay$pair(null);
            // A replacement dispatcher may have cleared its own commands earlier.
            details.clear();
            details.endFrame();
            shared = null;
            pendingGeometry.clear();
            names = geometry = false;
        }
    }
}
