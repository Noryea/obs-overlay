package me.zziger.obsoverlay;

import com.sun.jna.Memory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static me.zziger.obsoverlay.ObsCaptureGuard.Status.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ObsCaptureGuardTest {
    private final Memory info = new Memory(68);

    @BeforeEach
    void setUp() {
        info.clear();
        info.setInt(0, 1);
        info.setInt(4, 8);
        info.setInt(12, 123);
        info.setInt(20, 800);
        info.setInt(24, 600);
        info.setInt(40, 1);
        info.setByte(48, (byte) 1);
    }

    @AfterEach
    void release() {
        info.close();
    }

    @Test
    void waitsForTheRightWindowAndResolution() {
        assertEquals(READY, ObsCaptureGuard.check(info, 123, 800, 600));
        assertEquals(TRANSITION, ObsCaptureGuard.check(info, 124, 800, 600));
        assertEquals(TRANSITION, ObsCaptureGuard.check(info, 123, 1280, 720));
        info.setInt(20, 1280);
        info.setInt(24, 720);
        info.setInt(40, 2);
        assertEquals(READY, ObsCaptureGuard.check(info, 123, 1280, 720));
    }

    @Test
    void sameWindowAndDimensionsDoNotAuthenticateTheCapturePath() {
        info.setInt(8, 1);
        info.setByte(48, (byte) 0);
        assertEquals(LATE_CAPTURE, ObsCaptureGuard.check(info, 123, 800, 600));
        assertEquals(TRANSITION, ObsCaptureGuard.check(info, 123, 1920, 1080));
        info.setByte(66, (byte) 1);
        assertEquals(CAPTURE_OVERLAYS, ObsCaptureGuard.check(info, 123, 800, 600));
        info.setByte(66, (byte) 0);
        info.setInt(40, 2);
        info.setByte(48, (byte) 1);
        assertEquals(READY, ObsCaptureGuard.check(info, 123, 800, 600));
    }

    @Test
    void onlyMatchingSharedTextureSessionsCanRequestRecovery() {
        info.setByte(48, (byte) 0);
        assertEquals(UNSUPPORTED, ObsCaptureGuard.check(info, 123, 800, 600));
        info.setInt(8, 1);
        assertEquals(TRANSITION, ObsCaptureGuard.check(info, 456, 800, 600));
        assertEquals(TRANSITION, ObsCaptureGuard.check(info, 123, 0, 0));
        info.setInt(0, 2);
        assertEquals(UNSUPPORTED, ObsCaptureGuard.check(info, 123, 800, 600));
    }

    @Test
    void missingOrUnrecognizedCaptureInformationIsNotTrusted() {
        assertEquals(TRANSITION, ObsCaptureGuard.check(null, 123, 800, 600));
        info.setInt(40, 0);
        assertEquals(TRANSITION, ObsCaptureGuard.check(info, 123, 800, 600));
        info.setInt(0, 2);
        assertEquals(UNSUPPORTED, ObsCaptureGuard.check(info, 123, 800, 600));
    }

    @Test
    void captureOverlaysSettingTakesPrecedenceAndRecovers() {
        info.setByte(66, (byte) 1);
        assertEquals(CAPTURE_OVERLAYS, ObsCaptureGuard.check(info, 123, 800, 600));
        info.setByte(66, (byte) 0);
        assertEquals(READY, ObsCaptureGuard.check(info, 123, 800, 600));
    }
}
