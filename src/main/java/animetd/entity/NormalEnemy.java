package animetd.entity;

import animetd.logic.Path;

/**
 * The basic enemy: average HP and speed, no armor. Most waves are made of these.
 *
 * <p>It adds no new behaviour; it only passes its numbers to {@link Enemy}. This shows how
 * inheritance removes duplicate code: everything else comes from the parent.</p>
 */
public class NormalEnemy extends Enemy {

    /** Starting HP. */
    public static final int HP = 60;
    /** Speed in pixels per second. */
    public static final double SPEED = 70;
    /** Money for a kill. */
    public static final int REWARD = 10;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 1;

    /**
     * Creates a normal enemy at the start of the path.
     *
     * @param path the road to walk along
     */
    public NormalEnemy(Path path) {
        super(path, "enemy/normal", HP, SPEED, 0, REWARD, BASE_DAMAGE);
    }
}
