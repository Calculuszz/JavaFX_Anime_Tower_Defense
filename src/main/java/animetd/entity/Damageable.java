package animetd.entity;

/**
 * Anything that has HP and can be hurt.
 *
 * <p>Why an interface: the code that deals damage (a unit's attack, a projectile, a
 * burn effect) only needs to know "this thing can take damage". It does not care if the
 * target is a slime or the boss. Programming against this interface keeps attack code
 * short and lets new enemy types work without changing it.</p>
 */
public interface Damageable {

    /**
     * Lowers HP by the given amount. HP never goes below {@code 0}.
     *
     * @param amount damage to apply, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    void takeDamage(int amount);

    /**
     * Returns whether HP has reached {@code 0}.
     *
     * @return {@code true} if this object is dead
     */
    boolean isDead();
}
