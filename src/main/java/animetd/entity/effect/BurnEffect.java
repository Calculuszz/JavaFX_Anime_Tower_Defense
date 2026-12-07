package animetd.entity.effect;

import animetd.entity.Enemy;

/**
 * Deals damage every second for a while. Burn ignores armor.
 *
 * <p>Why an accumulator: HP is an {@code int}, but one frame is only about 0.016 seconds.
 * At 5 damage per second one frame is 0.08 damage, which would round to 0 and the burn
 * would never hurt. So the fractions are added up in {@code pending}, and whole points
 * are applied once they reach 1.</p>
 */
public class BurnEffect extends StatusEffect {

    private final double damagePerSecond;
    private double pending;

    /**
     * Creates a burn.
     *
     * @param damagePerSecond damage per second, greater than {@code 0}
     * @param duration        seconds the burn lasts
     * @throws IllegalArgumentException if {@code damagePerSecond} is not positive
     */
    public BurnEffect(double damagePerSecond, double duration) {
        super(duration);
        if (damagePerSecond <= 0) {
            throw new IllegalArgumentException("damagePerSecond must be positive: " + damagePerSecond);
        }
        this.damagePerSecond = damagePerSecond;
    }

    @Override
    protected void onTick(Enemy target, double deltaSeconds) {
        pending += damagePerSecond * deltaSeconds;
        // A tiny epsilon stops 4.9999999 from counting as 4 because of floating point.
        int whole = (int) (pending + 1e-9);
        if (whole > 0) {
            pending -= whole;
            target.takeDamage(whole);
        }
    }

    /**
     * Returns the burn strength.
     *
     * @return damage per second
     */
    public double getDamagePerSecond() {
        return damagePerSecond;
    }
}
