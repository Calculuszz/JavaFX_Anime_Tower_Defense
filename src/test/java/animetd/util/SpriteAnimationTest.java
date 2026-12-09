package animetd.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link SpriteAnimation} frame stepping, looping, and one-shot return-to-idle.
 */
class SpriteAnimationTest {

    @Test
    @DisplayName("Looping animation advances frames by deltaTime and wraps cleanly")
    void loopsFrames() {
        SpriteAnimation anim = new SpriteAnimation(4, 3, SpriteAnimation.ROW_IDLE, 4.0);
        assertEquals(0, anim.getCurrentFrame());
        anim.update(0.25);
        assertEquals(1, anim.getCurrentFrame());
        anim.update(0.50);
        assertEquals(3, anim.getCurrentFrame());
        anim.update(0.25);
        assertEquals(0, anim.getCurrentFrame());
    }

    @Test
    @DisplayName("One-shot ATTACK animation returns to IDLE after completing its frames")
    void oneShotReturnsToIdle() {
        SpriteAnimation anim = new SpriteAnimation(4, 3, SpriteAnimation.ROW_IDLE, 4.0);
        anim.playOnce(SpriteAnimation.ROW_ATTACK, 8.0, SpriteAnimation.ROW_IDLE, 4.0);
        assertEquals(SpriteAnimation.ROW_ATTACK, anim.getCurrentRow());
        assertEquals(0, anim.getCurrentFrame());

        anim.update(0.25); // 2 frames at 8 fps
        assertEquals(SpriteAnimation.ROW_ATTACK, anim.getCurrentRow());
        assertEquals(2, anim.getCurrentFrame());

        anim.update(0.25); // finishes frame 3 -> returns to IDLE frame 0
        assertEquals(SpriteAnimation.ROW_IDLE, anim.getCurrentRow());
        assertEquals(0, anim.getCurrentFrame());
    }
}
