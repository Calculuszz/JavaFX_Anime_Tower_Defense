package animetd.entity;

import animetd.logic.Path;

/**
 * A slow enemy with high HP and armor. Physical hits lose damage to armor, so magic
 * (which ignores armor) works best against it.
 */
public class TankEnemy extends Enemy {

    /** Starting HP. */
    public static final int HP = 250;
    /** Speed in pixels per second. */
    public static final double SPEED = 40;
    /** Flat reduction on physical damage. */
    public static final int ARMOR = 10;
    /** Money for a kill. */
    public static final int REWARD = 25;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 2;

    /**
     * Creates a tank enemy at the start of the path.
     *
     * @param path the road to walk along
     */
    public TankEnemy(Path path) {
        super(path, "enemy/tank", HP, SPEED, ARMOR, REWARD, BASE_DAMAGE);
    }
}
