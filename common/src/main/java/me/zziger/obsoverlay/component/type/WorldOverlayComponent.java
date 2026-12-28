package me.zziger.obsoverlay.component.type;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** World elements follow in-game visibility, independent of the HUD's menu auto-hide option. */
public final class WorldOverlayComponent extends DefaultOverlayComponent {
    public WorldOverlayComponent(Identifier id) {
        super(id, false, false);
    }

    public Component tooltip() {
        return Component.translatable("obs_overlay.component." + getId() + ".tooltip")
                .append("\n")
                .append(Component.translatable("obs_overlay.config.shader_warning").withStyle(ChatFormatting.BOLD));
    }
}
