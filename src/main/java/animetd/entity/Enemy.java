package animetd.entity;

/**
 * The parent class of every enemy (skeleton for step 1).
 *
 * <p>Why abstract: a plain "enemy" does not exist in the game; only concrete kinds do.
 * Step 2 adds movement along the path, speed and reward money here, and the concrete
 * enemy classes extend this one.</p>
 *
 * <p>HP handling lives here, not in each subclass, because every enemy loses HP the same
 * way. It implements {@link Damageable} so attack code can hurt any enemy.</p>
 */
public abstract class Enemy extends Entity implements Damageable {

    private final int maxHp;
    private int hp;

    /**
     * Creates an enemy with full HP.
     *
     * @param x         x of the centre, in map pixels
     * @param y         y of the centre, in map pixels
     * @param spriteKey key of the sprite to draw
     * @param maxHp     starting HP, greater than {@code 0}
     * @throws IllegalArgumentException if {@code maxHp} is not positive
     */
    protected Enemy(double x, double y, String spriteKey, int maxHp) {
        super(x, y, spriteKey);
        if (maxHp <= 0) {
            throw new IllegalArgumentException("maxHp must be positive: " + maxHp);
        }
        this.maxHp = maxHp;
        this.hp = maxHp;
    }

    @Override
    public void takeDamage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("damage must not be negative: " + amount);
        }
        hp = Math.max(0, hp - amount);
    }

    @Override
    public boolean isDead() {
        return hp == 0;
    }

    /**
     * Returns the current HP.
     *
     * @return HP between {@code 0} and {@link #getMaxHp()}
     */
    public int getHp() {
        return hp;
    }

    /**
     * Returns the HP this enemy started with, used by the GUI for the HP bar.
     *
     * @return maximum HP
     */
    public int getMaxHp() {
        return maxHp;
    }
}
