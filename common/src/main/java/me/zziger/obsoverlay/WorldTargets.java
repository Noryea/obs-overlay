package me.zziger.obsoverlay;

import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/**
 * The public target is always authoritative for capture. From the first private feature,
 * duplicate only prepared draws that write a differing attachment, never the submitting
 * callback, world traversal, or a consumed mesh. All borrowed references expire this frame.
 */
public final class WorldTargets {
    /** NeoForge can wrap devices and attachments. Unwrap only for native identity and FBO lookup. */
    public interface Backend {
        default GpuDevice device(GpuDevice value) { return value; }
        default GpuTexture texture(GpuTexture value) { return value; }
        default GpuTextureView view(GpuTextureView value) { return value; }
    }

    private static Backend backend = new Backend() {};

    public static void setBackend(Backend backend) {
        WorldTargets.backend = backend;
    }

    private static WorldTargets active;

    private final OverlayFramebuffer display;
    private final List<OverlayFramebuffer> layers = new ArrayList<>();
    private final IdentityHashMap<GpuTexture, OverlayFramebuffer> colors = new IdentityHashMap<>();
    private final IdentityHashMap<GpuTexture, DepthCopy> pending = new IdentityHashMap<>();
    private final Int2ObjectOpenHashMap<GpuTexture> textures = new Int2ObjectOpenHashMap<>();
    private final Int2ObjectOpenHashMap<GpuTexture> readOnlyDepth = new Int2ObjectOpenHashMap<>();
    private final Int2IntOpenHashMap framebuffers = new Int2IntOpenHashMap();
    private int used;
    private GlDevice device;
    private Throwable failure;

    private GpuTextureView passColor, passDepth;
    private int publicFbo, localFbo;
    private int unit, samples;
    private final int[] units = new int[32], sources = new int[32], replacements = new int[32];

    WorldTargets(OverlayFramebuffer display) {
        this.display = display;
    }

    public static WorldTargets active() {
        return active;
    }

    boolean started() {
        return active == this;
    }

    boolean failed() {
        return failure != null;
    }

    public void fail(Throwable cause) {
        active = null;
        failure = cause;
    }

    void start(RenderTarget main) {
        device = (GlDevice) backend.device(RenderSystem.getDevice());
        display.ensureSize(main.width, main.height);
        pair(main.getColorTextureView(), main.getDepthTextureView(), display);
        // Both attachments share the same source and dimensions. One nearest blit
        // preserves the opaque scene and its depth, without touching the backbuffer.
        int source = fbo(main.getColorTextureView(), main.getDepthTextureView());
        GlStateManager.clearGlErrors();
        GlStateManager._disableScissorTest();
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, framebuffers.get(source));
        GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        int error = GlStateManager._getError();
        if (error != GL11.GL_NO_ERROR) throw new IllegalStateException("Cannot copy world attachments: GL " + error);
        active = this;
    }

    private static int id(GpuTexture texture) {
        return ((GlTexture) backend.texture(texture)).glId();
    }

    private int fbo(GpuTextureView color, GpuTextureView depth) {
        return ((GlTextureView) backend.view(color)).getFbo(device.directStateAccess(),
                depth == null ? null : backend.texture(depth.texture()));
    }

    private void pair(GpuTextureView color, GpuTextureView depth, OverlayFramebuffer local) {
        colors.put(backend.texture(color.texture()), local);
        textures.put(id(color.texture()), local.getColorTexture());
        if (depth != null) textures.put(id(depth.texture()), local.getDepthTexture());
        int destination = fbo(local.getColorTextureView(), local.getDepthTextureView());
        framebuffers.put(fbo(color, depth), destination);
        if (depth != null) {
            // Sodium's terrain renderer uses GlTexture's FBO, not the independent
            // FBO cached on the view used by Blaze3D's render passes.
            var texture = (GlTexture) backend.texture(color.texture());
            framebuffers.put(texture.getFbo(device.directStateAccess(), backend.texture(depth.texture())), destination);
        }
    }

    private OverlayFramebuffer layer(GpuTextureView color, GpuTextureView depth) {
        boolean useDepth = depth != null;
        if (used == layers.size()) layers.add(new OverlayFramebuffer(useDepth));
        OverlayFramebuffer local = layers.get(used);
        if (local.useDepth != useDepth) {
            local.close();
            local = new OverlayFramebuffer(useDepth);
            layers.set(used, local);
        }
        used++;
        local.ensureSize(color.getWidth(0), color.getHeight(0));
        pair(color, depth, local);
        return local;
    }

    private record DepthCopy(RenderTarget destination, OverlayFramebuffer source) {}

    /** Improved Transparency copies the opaque depth even when there will be no particles. */
    public void depthCopied(RenderTarget to, RenderTarget from) {
        var source = colors.get(backend.texture(from.getColorTexture()));
        if (source == null || to == source) return;
        try {
            GpuTexture color = backend.texture(to.getColorTexture());
            var local = colors.get(color);
            if (local == null) {
                // The empty color attachment is identical. Its depth can be sampled
                // from the local opaque image until the layer is actually drawn.
                pending.put(color, new DepthCopy(to, source));
                readOnlyDepth.put(id(to.getDepthTexture()), source.getDepthTexture());
            } else {
                try (GlDrawScope ignored = new GlDrawScope()) {
                    local.copyDepthFrom(source);
                }
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    public void beforePass(GpuTexture color) {
        if (RenderSystem.outputColorTextureOverride == display.getColorTextureView()
                && (colors.containsKey(color) || pending.containsKey(color))) {
            throw new IllegalStateException("Private feature attempted to open a public world render pass");
        }
        beforeWrite(color);
    }

    /** Called before a Blaze3D pass opens, or before Sodium binds the texture FBO. */
    public void beforeWrite(GpuTexture color) {
        if (pending.isEmpty()) return;
        var copy = pending.remove(color);
        if (copy == null) return;
        try (GlDrawScope ignored = new GlDrawScope()) {
            var to = copy.destination();
            var local = layer(to.getColorTextureView(), to.getDepthTextureView());
            local.copyColor(to.getColorTextureView());
            local.copyDepthFrom(copy.source());
        } catch (Throwable error) {
            fail(error);
        }
    }

    public void clearDepth(GpuTexture texture, double value) {
        GpuTexture local = textures.get(id(texture));
        if (local == null) return;
        try {
            RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(local, value);
        } catch (Throwable error) {
            fail(error);
        }
    }

    public void clear(GpuTexture color, int value, GpuTexture depth, double depthValue) {
        OverlayFramebuffer local = colors.get(color);
        if (local == null) return;
        try {
            var commands = RenderSystem.getDevice().createCommandEncoder();
            if (depth == null) commands.clearColorTexture(local.getColorTexture(), value);
            else commands.clearColorAndDepthTextures(local.getColorTexture(), value, local.getDepthTexture(), depthValue);
        } catch (Throwable error) {
            fail(error);
        }
    }

    public void clearRegion(GpuTexture color, int value, double depth, int x, int y, int width, int height) {
        var local = colors.get(color);
        if (local == null) return;
        try {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(local.getColorTexture(),
                    value, local.getDepthTexture(), depth, x, y, width, height);
        } catch (Throwable error) {
            fail(error);
        }
    }

    public void beginPass(GpuTextureView color, GpuTextureView depth, int clear) {
        passColor = color;
        passDepth = depth;
        publicFbo = GlStateManager.getFrameBuffer(GL30.GL_DRAW_FRAMEBUFFER);
        localFbo = framebuffers.get(publicFbo);
        samples = 0;
        try {
            if (localFbo == 0) {
                var local = colors.get(color.texture());
                if (local == null) return;
                localFbo = fbo(local.getColorTextureView(), depth == null ? null : local.getDepthTextureView());
                framebuffers.put(publicFbo, localFbo);
            }
            if (clear != 0) {
                // The encoder has just established clear values, write masks and scissor.
                try {
                    GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, localFbo);
                    GlStateManager._clear(clear);
                } finally {
                    GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, publicFbo);
                }
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    public void setup() {
        samples = 0;
    }

    public void textureUnit(int unit) {
        this.unit = unit;
    }

    public void sample(int id) {
        GpuTexture local = textures.get(id);
        if (local == null && !readOnlyDepth.isEmpty()) local = readOnlyDepth.get(id);
        if (local == null) return;
        if (samples == units.length) {
            fail(new IllegalStateException("Too many world texture bindings"));
            return;
        }
        units[samples] = unit;
        sources[samples] = id;
        replacements[samples++] = id(local);
    }

    /** A fullscreen pass (transparency composite, blur, etc.) inherits differing inputs. */
    public void resolveOutput() {
        if (localFbo != 0 || samples == 0) return;
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try (GlDrawScope ignored = new GlDrawScope()) {
            layer(passColor, passDepth);
            localFbo = framebuffers.get(publicFbo);
            if (localFbo == 0) throw new IllegalStateException("Missing local post-processing target");
        } catch (Throwable error) {
            fail(error);
        } finally {
            GlStateManager._bindTexture(texture);
        }
    }

    private void bind(int[] ids) {
        for (int i = 0; i < samples; i++) {
            GlStateManager._activeTexture(units[i]);
            GlStateManager._bindTexture(ids[i]);
        }
        if (samples > 0) GlStateManager._activeTexture(unit);
    }

    public boolean needsDraw() {
        // The second invocation also reaches the injection, with the local FBO bound.
        return localFbo != 0 && GlStateManager.getFrameBuffer(GL30.GL_DRAW_FRAMEBUFFER) == publicFbo;
    }

    public void draw(Runnable command) {
        drawTo(localFbo, publicFbo, true, command);
    }

    /** Sodium submits raw terrain multi-draws outside Blaze3D render passes. */
    public void terrain(Runnable command) {
        int previous = GlStateManager.getFrameBuffer(GL30.GL_DRAW_FRAMEBUFFER);
        int local = framebuffers.get(previous);
        if (local != 0) drawTo(local, previous, false, command);
    }

    private void drawTo(int local, int previous, boolean useInputs, Runnable command) {
        try {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, local);
            if (useInputs) bind(replacements);
            command.run();
        } catch (Throwable error) {
            fail(error);
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previous);
            if (useInputs) bind(sources);
        }
    }

    boolean finish() throws Throwable {
        if (failure != null) throw failure;
        boolean ready = started();
        discard();
        return ready;
    }

    void discard() {
        if (active == this) active = null;
        failure = null;
        device = null;
        passColor = passDepth = null;
        publicFbo = localFbo = samples = used = 0;
        colors.clear();
        pending.clear();
        textures.clear();
        readOnlyDepth.clear();
        framebuffers.clear();
    }

    void releaseLayers() {
        for (var layer : layers) layer.close();
        layers.clear();
    }
}
