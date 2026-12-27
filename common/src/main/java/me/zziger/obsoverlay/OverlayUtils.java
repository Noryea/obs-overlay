package me.zziger.obsoverlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

public class OverlayUtils {
    private static final SystemToast.SystemToastId OVERLAY_NOTICE = new SystemToast.SystemToastId();

    public static void showToast(Component title, Component description) {
        Minecraft client = Minecraft.getInstance();
        client.submit(() -> client.getToastManager().addToast(
                SystemToast.multiline(client, OVERLAY_NOTICE, title, description)));
    }
}
