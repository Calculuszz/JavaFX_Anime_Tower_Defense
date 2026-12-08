package animetd.entity;

import animetd.logic.DamageCalculator;

/**
 * An arrow or bullet that flies towards one enemy and hits it.
 *
 * <p>Why a separate entity instead of instant damage: the GUI can draw the arrow in the
 * air, and fast enemies can outrun a slow shot. The projectile follows its target every
 * frame (homing), so it never misses a living target. If the target dies first, the
 * projectile just disappears.</p>
 */
public class Projectile extends Entity {

    private final Enemy target;
    private final double speed;
    private final int damage;
    private final double multiplier;
    private final boolean ignoresArmor;
    private boolean finished;

    /**
     * Creates a projectile at the shooter's position.
     *
     * @param x            start x in map pixels
     * @param y            start y in map pixels
     * @param spriteKey    key of the sprite to draw
     * @param target       the enemy to fly towards
     * @param speed        pixels per second, greater than {@code 0}
     * @param damage       base damage, {@code 0} or greater
     * @param multiplier   buff and skill multiplier, {@code 1.0} for none
     * @param ignoresArmor {@code true} for piercing shots
     * @throws IllegalArgumentException if {@code target} is null or a number is out of range
     */
    public Projectile(double x, double y, String spriteKey, Enemy target, double speed,
                      int damage, double multiplier, boolean ignoresArmor) {
        super(x, y, spriteKey);
        if (target == null) {
            throw new IllegalArgumentException("target must not be null");
        }
        if (speed <= 0 || damage < 0 || multiplier < 0) {
            throw new IllegalArgumentException("projectile stats out of range");
        }
        this.target = target;
        this.speed = speed;
        this.damage = damage;
        this.multiplier = multiplier;
        this.ignoresArmor = ignoresArmor;
    }

    /**
     * Flies towards the target. Hits it if this frame's step reaches it.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    @Override
    public void update(double deltaSeconds) {
        if (finished || deltaSeconds <= 0) {
            return;
        }
        if (target.isDead()) {
            finished = true;
            return;
        }
        double distance = distanceTo(target);
        double step = speed * deltaSeconds;
        if (step >= distance) {
            setPosition(target.getX(), target.getY());
            int armor = ignoresArmor ? 0 : target.getArmor();
            target.takeDamage(DamageCalculator.calculate(damage, multiplier, armor));
            finished = true;
            return;
        }
        // Move "step" pixels along the straight line to the target.
        double ratio = step / distance;
        setPosition(getX() + (target.getX() - getX()) * ratio,
                getY() + (target.getY() - getY()) * ratio);
    }

    /**
     * Returns whether the projectile hit or lost its target and should be removed.
     *
     * @return {@code true} when finished
     */
    public boolean isFinished() {
        return finished;
    }

    /**
     * Returns the enemy this projectile flies towards.
     *
     * @return the enemy this projectile flies towards
     */
    public Enemy getTarget() {
        return target;
    }

    /**
     * Returns whether this projectile ignores armor.
     *
     * @return {@code true} if this projectile ignores armor
     */
    public boolean ignoresArmor() {
        return ignoresArmor;
    }
}
