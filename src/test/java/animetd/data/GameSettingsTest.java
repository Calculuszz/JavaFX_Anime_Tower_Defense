package animetd.data;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link GameSettings} serialization, clamping, and broken-file recovery.
 */
class GameSettingsTest {

    @Test
    @DisplayName("Volumes are clamped to [0.0, 1.0] and default values are sensible")
    void clampsVolumes() {
        GameSettings settings = new GameSettings(1.5, -0.3);
        assertEquals(1.0, settings.getBgmVolume(), 1e-9);
        assertEquals(0.0, settings.getSfxVolume(), 1e-9);

        settings.setBgmVolume(0.42);
        settings.setSfxVolume(0.85);
        assertEquals(0.42, settings.getBgmVolume(), 1e-9);
        assertEquals(0.85, settings.getSfxVolume(), 1e-9);
    }

    @Test
    @DisplayName("save then load returns the same volumes and fullscreen flag")
    void roundTripSaveAndLoad(@TempDir Path tempDir) {
        Path file = tempDir.resolve("settings.json");
        GameSettings original = new GameSettings(0.25, 0.90, true);
        assertTrue(original.save(file));

        GameSettings loaded = GameSettings.load(file);
        assertEquals(0.25, loaded.getBgmVolume(), 1e-9);
        assertEquals(0.90, loaded.getSfxVolume(), 1e-9);
        assertTrue(loaded.isFullscreen());
    }

    @Test
    @DisplayName("Missing or corrupted settings file falls back to defaults without crashing")
    void brokenFileFallsBackToDefaults(@TempDir Path tempDir) throws IOException {
        Path missing = tempDir.resolve("nope.json");
        GameSettings fromMissing = GameSettings.load(missing);
        assertEquals(GameSettings.DEFAULT_BGM_VOLUME, fromMissing.getBgmVolume(), 1e-9);
        assertEquals(GameSettings.DEFAULT_SFX_VOLUME, fromMissing.getSfxVolume(), 1e-9);

        Path broken = tempDir.resolve("broken.json");
        Files.writeString(broken, "{ not valid json !!!");
        GameSettings fromBroken = GameSettings.load(broken);
        assertEquals(GameSettings.DEFAULT_BGM_VOLUME, fromBroken.getBgmVolume(), 1e-9);
        assertEquals(GameSettings.DEFAULT_SFX_VOLUME, fromBroken.getSfxVolume(), 1e-9);
    }
}
