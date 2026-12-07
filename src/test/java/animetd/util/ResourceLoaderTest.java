package animetd.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the path handling of {@link ResourceLoader}. These checks need no JavaFX
 * window. Wrong paths are the main reason a jar works in the IDE but not from a
 * new folder, so they are worth pinning down.
 */
class ResourceLoaderTest {

    @Test
    @DisplayName("Relative, absolute and Windows-style paths all map to the asset root")
    void toClasspathNormalises() {
        assertEquals("/assets/images/a.png", ResourceLoader.toClasspath("images/a.png"));
        assertEquals("/assets/images/a.png", ResourceLoader.toClasspath("/images/a.png"));
        assertEquals("/assets/images/a.png", ResourceLoader.toClasspath("images\\a.png"));
        assertEquals("/assets/images/a.png", ResourceLoader.toClasspath("/assets/images/a.png"));
    }

    @Test
    @DisplayName("Blank paths are rejected")
    void blankPathRejected() {
        assertThrows(IllegalArgumentException.class, () -> ResourceLoader.toClasspath(" "));
        assertThrows(IllegalArgumentException.class, () -> ResourceLoader.toClasspath(null));
    }

    @Test
    @DisplayName("Sprite keys map to PNG files in the images folder")
    void spritePath() {
        assertEquals("images/enemy/slime.png", ResourceLoader.spritePath("enemy/slime"));
    }

    @Test
    @DisplayName("The phase 0 test assets are on the classpath")
    void testAssetsExist() {
        assertTrue(ResourceLoader.exists("images/test_sprite.png"));
        assertTrue(ResourceLoader.exists("images/menu_background.png"));
        assertTrue(ResourceLoader.exists("sounds/ui_click.wav"));
        assertNotNull(ResourceLoader.getUrl("styles/game.css"));
    }

    @Test
    @DisplayName("Missing resources are reported as missing instead of throwing")
    void missingResource() {
        assertFalse(ResourceLoader.exists("images/does_not_exist.png"));
        assertNull(ResourceLoader.getUrl("sounds/does_not_exist.wav"));
    }
}
