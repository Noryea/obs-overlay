package me.zziger.obsoverlay;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;

import static me.zziger.obsoverlay.WorldOverlay.Stage.*;
import static org.junit.jupiter.api.Assertions.*;

class WorldQueueTest {
    private final SubmitNodeStorage shared = new SubmitNodeStorage();
    private final WorldQueue queue = new WorldQueue().attach(shared);
    private final PoseStack stack = new PoseStack();

    private void submitText(int order, FormattedCharSequence text) {
        queue.order(order).submitText(stack, 1, 2, text, false, Font.DisplayMode.NORMAL, 0, -1, 0, 0);
    }

    @Test
    void privateLabelsKeepTheirOrderWithoutJoiningPublicBatches() {
        submitText(1, sink -> true);
        submitText(0, sink -> true);
        submitText(0, sink -> true);
        assertEquals(2, shared.getSubmitsPerOrder().size());
        assertTrue(shared.order(0).getTextSubmits().isEmpty());
        assertTrue(shared.order(1).getTextSubmits().isEmpty());
        var first = queue.get(shared.order(0));
        var next = queue.get(shared.order(1));
        assertEquals(2, first.details.getTextSubmits().size());
        assertEquals(1, next.details.getTextSubmits().size());
        assertTrue(first.pending(TEXT));
        assertFalse(first.pending(NAMES));
        assertFalse(first.pending(GEOMETRY));
        assertFalse(first.pending(OTHER));
        assertNull(queue.get(new SubmitNodeStorage().order(0)));
    }

    @Test
    void everySelectionStaysPrivateWithoutARenderer() {
        for (int mask = 0; mask < 32; mask++) {
            try (var ignored = WorldOverlay.enter(shared, null, mask)) {
                for (int bit : new int[]{WorldOverlay.NAMES, WorldOverlay.SIGNS, WorldOverlay.MAPS,
                        WorldOverlay.BEACONS, WorldOverlay.BANNERS}) {
                    var destination = WorldOverlay.route(shared, bit);
                    if ((mask & bit) == 0) assertSame(shared, destination);
                    else assertNotSame(shared, destination);
                }
            }
            assertSame(shared, WorldOverlay.route(shared, WorldOverlay.MAPS));
        }
    }

    @Test
    void nestedCameraDoesNotDrainTheParentOrPersistOnFailure() {
        try (var outer = WorldOverlay.enter(shared, null, WorldOverlay.SIGNS)) {
            var first = WorldOverlay.route(shared, WorldOverlay.SIGNS);
            assertThrows(IllegalStateException.class, () -> {
                try (var inner = WorldOverlay.enter(new SubmitNodeStorage(), null, WorldOverlay.SIGNS)) {
                    assertNotSame(first, WorldOverlay.route(shared, WorldOverlay.SIGNS));
                    throw new IllegalStateException("secondary camera failed");
                }
            });
            assertSame(first, WorldOverlay.route(shared, WorldOverlay.SIGNS));
        }
        assertSame(shared, WorldOverlay.route(shared, WorldOverlay.SIGNS));
    }

    @Test
    void particleReplacementsKeepTheCurrentParticleStageAndTheirOwnCollection() {
        var nodes = queue.order(4);
        nodes.submitParticleGroup(null);
        var order = queue.get(shared.order(4));
        assertTrue(order.pending(PARTICLES));
        assertFalse(order.pending(OTHER));
        assertTrue(shared.order(4).getParticleGroupRenderers().isEmpty());
        assertEquals(1, order.details.getParticleGroupRenderers().size());
        queue.reset();
        assertFalse(order.pending(PARTICLES));
        assertNull(WorldOverlay.localTarget());
    }

    @Test
    void emptyOrRejectedTextNeedsNoLocalTarget() {
        submitText(0, FormattedCharSequence.EMPTY);
        queue.submitNameTag(stack, null, 0, null, false, 0, 0, null);
        var order = queue.get(shared.order(0));
        for (var stage : WorldOverlay.Stage.values()) assertFalse(order.pending(stage));
    }

    @Test
    void replacementDispatcherCannotClearPrivateTextOrLeaveItForTheNextFrame() {
        submitText(1, sink -> true);
        queue.order(1).submitShadow(stack, 0, java.util.List.of());
        var label = queue.get(shared.order(1));
        assertTrue(label.pending(OTHER));
        label.clear();
        assertTrue(label.pending(TEXT));
        assertTrue(shared.order(1).getShadowSubmits().isEmpty());
        queue.reset();
        assertNull(queue.get(shared.order(1)));
        assertTrue(label.details.getTextSubmits().isEmpty());
        queue.attach(shared);
        assertSame(label, queue.order(1));
        for (var stage : WorldOverlay.Stage.values()) assertFalse(label.pending(stage));
    }

    @Test
    void switchingCollectorsAndOrdersCannotReplayPreviousWork() {
        submitText(0, sink -> true);
        var old = shared.order(0);
        queue.reset();
        var other = new SubmitNodeStorage();
        queue.attach(other);
        submitText(2, sink -> true);
        assertNull(queue.get(old));
        assertNull(queue.get(other.order(0)));
        assertTrue(queue.get(other.order(2)).pending(TEXT));
        queue.reset();
        assertFalse(queue.getSubmitsPerOrder().containsKey(0));
    }
}
