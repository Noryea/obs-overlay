package me.zziger.obsoverlay;

import com.google.gson.JsonParser;
import me.zziger.obsoverlay.component.AllDefaultOverlayComponents;
import me.zziger.obsoverlay.component.type.WorldOverlayComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class WorldOverlayComponentTest {
    private static final String WARNING = "obs_overlay.config.shader_warning";

    @Test
    void onlyTheShaderWarningIsBold() {
        for (var control : AllDefaultOverlayComponents.WORLD) {
            var tooltip = assertInstanceOf(WorldOverlayComponent.class, control).tooltip();
            assertFalse(tooltip.getStyle().isBold());
            assertEquals("obs_overlay.component." + control.getId() + ".tooltip",
                    assertInstanceOf(TranslatableContents.class, tooltip.getContents()).getKey());
            var warning = tooltip.getSiblings().getLast();
            assertEquals(WARNING, assertInstanceOf(TranslatableContents.class, warning.getContents()).getKey());
            assertTrue(warning.getStyle().isBold());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"en_us", "pl_pl", "ru_ru", "uk_ua", "zh_cn", "zh_hk", "zh_tw"})
    void everyLocaleIncludesAllWorldControlsAndTheWarning(String locale) throws IOException {
        var stream = getClass().getResourceAsStream("/assets/obs_overlay/lang/" + locale + ".json");
        assertNotNull(stream);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var labels = JsonParser.parseReader(reader).getAsJsonObject();
            for (var control : AllDefaultOverlayComponents.WORLD) {
                var key = "obs_overlay.component." + control.getId();
                assertFalse(labels.get(key).getAsString().isBlank());
                assertFalse(labels.get(key + ".tooltip").getAsString().isBlank());
            }
            assertFalse(labels.get(WARNING).getAsString().isBlank());
        }
    }
}
