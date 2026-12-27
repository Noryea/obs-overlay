package me.zziger.obsoverlay;

import com.mojang.blaze3d.textures.GpuTextureView;
import me.zziger.obsoverlay.OverlayFrame.Surface;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OverlayFrameTest {
    private final OverlayFrame frame = new OverlayFrame();
    private final GpuTextureView view = newView();
    private final Surface scene = new Surface(1, 1920, 1080, 2, false, view);

    private static GpuTextureView newView() {
        return new GpuTextureView(null, 0, 1) {
            public void close() {}
            public boolean isClosed() { return false; }
        };
    }

    @Test
    void everyPartOfTheWindowIdentityMustMatch() {
        assertNotEquals(scene, new Surface(2, 1920, 1080, 2, false, view));
        assertNotEquals(scene, new Surface(1, 1280, 720, 2, false, view));
        assertNotEquals(scene, new Surface(1, 1920, 1080, 3, false, view));
        assertNotEquals(scene, new Surface(1, 1920, 1080, 2, true, view));
        assertNotEquals(scene, new Surface(1, 1920, 1080, 2, false, newView()));
    }

    @Test
    void publishOnlyAfterSuccessAndOnlyOnce() {
        frame.begin(scene);
        assertNull(frame.consume());
        frame.commit(scene);
        assertSame(scene, frame.consume());
        frame.commit(scene);
        assertNull(frame.consume());
    }

    @Test
    void lateCompletionCannotPublishAfterAnIdenticalFrameStarted() {
        frame.begin(scene);
        var next = new Surface(1, 1920, 1080, 2, false, view);
        frame.begin(next);
        frame.commit(scene);
        assertNull(frame.consume());
        frame.commit(next);
        assertSame(next, frame.consume());
    }

    @Test
    void resizeInvalidatesBothInProgressAndCompletedDraws() {
        frame.begin(scene);
        frame.begin(null);
        frame.commit(scene);
        assertNull(frame.consume());
        frame.begin(scene);
        frame.commit(scene);
        frame.begin(null);
        assertNull(frame.consume());
    }
}
