package animetd.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks that the map and HUD sizes add up to the 1280x720 window the GUI uses.
 */
class ConstantsTest {

    @Test
    @DisplayName("The 20x9 map of 64 px tiles is 1280x576, leaving 144 px for the HUD")
    void mapFitsWindow() {
        assertEquals(1280, Constants.MAP_WIDTH);
        assertEquals(576, Constants.MAP_HEIGHT);
        assertEquals(144, Constants.HUD_HEIGHT);
        assertEquals(Constants.WINDOW_HEIGHT, Constants.MAP_HEIGHT + Constants.HUD_HEIGHT);
    }
}
