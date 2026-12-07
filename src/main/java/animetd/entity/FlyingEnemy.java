package animetd.entity;

import animetd.logic.Path;

/**
 * A flying enemy. Melee units such as the swordsman cannot hit it.
 *
 * <p>It overrides one method, {@link #isFlying()}. Units ask every enemy
 * {@code isFlying()} and the answer depends on the real class: this is the smallest
 * possible example of method overriding.</p>
 */
public class FlyingEnemy extends Enemy {

    /** Starting HP. */
    public static final int HP = 50;
    /** Speed in pixels per second. */
    public static final double SPEED = 100;
    /** Money for a kill. */
    public static final int REWARD = 15;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 1;

    /**
     * Creates a flying enemy at the start of the path.
     *
     * @param path the road to fly along
     */
    public FlyingEnemy(Path path) {
        super(path, "enemy/flying", HP, SPEED, 0, REWARD, BASE_DAMAGE);
    }

    /**
     * Always {@code true}.
     *
     * @return {@code true}
     */
    @Override
    public boolean isFlying() {
        return true;
    }
}
