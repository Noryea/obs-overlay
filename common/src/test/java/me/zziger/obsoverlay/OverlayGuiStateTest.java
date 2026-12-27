package me.zziger.obsoverlay;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OverlayGuiStateTest {
    private final OverlayGuiState state = new OverlayGuiState();

    private static BlitRenderState blit(ScreenRectangle scissor) {
        return new BlitRenderState(null, TextureSetup.noTexture(), new Matrix3x2f(), 0, 0, 16, 16,
                0, 1, 0, 1, -1, scissor);
    }

    @Test
    void emptyStrataAndFullyClippedElementsDoNotScheduleAPass() {
        state.nextStratum();
        state.submitGuiElement(blit(new ScreenRectangle(32, 32, 10, 10)));
        assertFalse(state.hasContent());
        state.submitGuiElement(blit(null));
        assertTrue(state.hasContent());
        state.reset();
        assertFalse(state.hasContent());
    }

    @Test
    void directSubmissionsAreTracked() {
        state.submitBlitToCurrentLayer(blit(null));
        assertTrue(state.hasContent());
        state.reset();
        state.submitGlyphToCurrentLayer(blit(null));
        assertTrue(state.hasContent());
    }

    @Test
    void noImplicitMainTargetOutsideThePass() {
        assertThrows(IllegalStateException.class, state::drawTarget);
    }
}
