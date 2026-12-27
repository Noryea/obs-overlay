package me.zziger.obsoverlay.error;

public class OverlayHookException extends RuntimeException {
    public OverlayHookException(String message) {
        super(message);
    }

    public OverlayHookException(String message, Throwable cause) {
        super(message, cause);
    }
}
