package animetd.entity;

import animetd.logic.Path;

/**
 * A fast, fragile enemy. It tests whether the player has units that attack quickly.
 */
public class FastEnemy extends Enemy {

    /** Starting HP. */
    public static final int HP = 40;
    /** Speed in pixels per second, double a normal enemy. */
    public static final double SPEED = 140;
    /** Money for a kill. */
    public static final int REWARD = 12;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 1;

    /**
     * Creates a fast enemy at the start of the path.
     *
     * @param path the road to walk along
     */
    public FastEnemy(Path path) {
        super(path, "enemy/fast", HP, SPEED, 0, REWARD, BASE_DAMAGE);
    }
}
