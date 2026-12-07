package animetd.entity;

/**
 * Anything the GUI can draw on the map.
 *
 * <p>This interface is the contract between the logic side and the screen side:
 * the GUI only needs a sprite key, an animation frame and a position, so entities
 * never have to import JavaFX. Coordinates are in map pixels with the origin at the
 * top-left corner of the 1280x720 game area.</p>
 */
public interface Renderable {

    /**
     * Returns the key of the sprite to draw, for example {@code "enemy/slime"}.
     * The GUI maps the key to an image file under {@code /assets/images/}.
     *
     * @return the sprite key, never {@code null}
     */
    String getSpriteKey();

    /**
     * Returns the index of the animation frame to draw from the sprite sheet.
     *
     * @return a frame index, {@code 0} or greater
     */
    int getAnimationFrame();

    /**
     * Returns the x coordinate of the centre of this object.
     *
     * @return x position in map pixels
     */
    double getX();

    /**
     * Returns the y coordinate of the centre of this object.
     *
     * @return y position in map pixels
     */
    double getY();
}
