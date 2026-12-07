package animetd.entity.effect;

/**
 * Makes an enemy walk slower by a percentage for a while.
 *
 * <p>Example: a 40% slow on an enemy with speed 70 gives {@code 70 * (1 - 0.4) = 42}.
 * The enemy's base speed is never changed, so the speed comes back by itself when the
 * effect expires.</p>
 */
public class SlowEffect extends StatusEffect {

    private final double percent;

    /**
     * Creates a slow.
     *
     * @param percent  how much slower, from {@code 0.0} (no slow) to below {@code 1.0}
     * @param duration seconds the slow lasts
     * @throws IllegalArgumentException if {@code percent} is outside {@code [0, 1)}
     */
    public SlowEffect(double percent, double duration) {
        super(duration);
        if (percent < 0 || percent >= 1) {
            throw new IllegalArgumentException("percent must be in [0, 1): " + percent);
        }
        this.percent = percent;
    }

    @Override
    public double getSpeedMultiplier() {
        return 1.0 - percent;
    }

    /**
     * Returns how strong the slow is.
     *
     * @return the slow fraction, for example {@code 0.4} for 40%
     */
    public double getPercent() {
        return percent;
    }
}
