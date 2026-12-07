package animetd.entity;

import animetd.logic.Path;

/**
 * An enemy with a shield that blocks its first {@value #SHIELD_HITS} hits completely, no
 * matter how strong they are.
 *
 * <p>Units that hit often (Archer, the Mage's burn) break the shield fast, so they are
 * the answer to it. Example: a Swordsman (30 damage) hits 3 times for nothing, the 4th
 * hit leaves 80 - 30 = 50 HP.</p>
 *
 * <p>OOP: it only overrides {@link #takeDamage(int)}; walking, effects and everything
 * else come from {@link Enemy} unchanged.</p>
 */
public class ShieldEnemy extends Enemy {

    /** Starting HP. */
    public static final int HP = 80;
    /** Speed in pixels per second. */
    public static final double SPEED = 60;
    /** Money for a kill. */
    public static final int REWARD = 15;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 1;
    /** Hits the shield blocks before it breaks. */
    public static final int SHIELD_HITS = 3;

    private int shieldHits = SHIELD_HITS;

    /**
     * Creates a shield enemy at the start of the path.
     *
     * @param path the road to walk along
     */
    public ShieldEnemy(Path path) {
        super(path, "enemy/shield", HP, SPEED, 0, REWARD, BASE_DAMAGE);
    }

    /**
     * The shield takes the whole hit while it lasts; after that HP drops as usual.
     * Each burn tick counts as one hit.
     *
     * @param amount damage, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    @Override
    public void takeDamage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("damage must not be negative: " + amount);
        }
        if (shieldHits > 0) {
            shieldHits--;
            return;
        }
        super.takeDamage(amount);
    }

    /**
     * Returns how many hits the shield can still block, so the GUI can draw it.
     *
     * @return {@code 0} to {@value #SHIELD_HITS}
     */
    public int getShieldHits() {
        return shieldHits;
    }
}
