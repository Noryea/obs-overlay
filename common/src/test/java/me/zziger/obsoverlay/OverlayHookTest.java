package me.zziger.obsoverlay;

import me.zziger.obsoverlay.modules.MinHook;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class OverlayHookTest {
    private final OverlayHook.Dispatcher dispatcher = new OverlayHook.Dispatcher();
    private final AtomicInteger swaps = new AtomicInteger();
    private final MinHook.wglSwapBuffers original = dc -> {
        swaps.incrementAndGet();
        return false;
    };

    @Test
    void failureDoesNotSkipOtherListenersOrFabricateSuccess() {
        AtomicInteger listeners = new AtomicInteger();
        dispatcher.handlers.add(() -> { throw new IllegalStateException("simulated draw failure"); });
        dispatcher.handlers.add(listeners::incrementAndGet);
        assertFalse(dispatcher.swap(null, original));
        assertEquals(1, listeners.get());
        assertEquals(1, swaps.get());
    }

    @Test
    void recursiveSwapBypassesHandlersButAdvancesBothSwaps() {
        AtomicInteger calls = new AtomicInteger();
        dispatcher.handlers.add(() -> {
            if (calls.incrementAndGet() == 1) dispatcher.swap(null, original);
        });
        dispatcher.swap(null, original);
        assertEquals(1, calls.get());
        assertEquals(2, swaps.get());
    }

    @Test
    void removingListenerWhileRunningTakesEffectOnNextSwap() {
        dispatcher.handlers.add(dispatcher.handlers::clear);
        dispatcher.handlers.add(() -> swaps.addAndGet(10));
        dispatcher.swap(null, original);
        dispatcher.swap(null, original);
        assertEquals(12, swaps.get());
    }

    @Test
    void originalFailureIsNotRetriedOrLeftMarkedRecursive() {
        AtomicInteger calls = new AtomicInteger();
        dispatcher.handlers.add(calls::incrementAndGet);
        assertThrows(IllegalArgumentException.class, () -> dispatcher.swap(null, dc -> {
            swaps.incrementAndGet();
            throw new IllegalArgumentException("simulated swap failure");
        }));
        assertTrue(dispatcher.swap(null, dc -> true));
        assertEquals(1, swaps.get());
        assertEquals(2, calls.get());
    }
}
