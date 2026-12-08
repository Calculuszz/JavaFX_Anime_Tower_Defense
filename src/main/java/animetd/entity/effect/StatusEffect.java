package animetd.entity.effect;

import animetd.entity.Enemy;

/**
 * A temporary condition on an enemy, such as slow, burn or stun, that ends after a time.
 *
 * <p>Why an abstract class with "hook" methods: every effect counts down its time the same
 * way, so {@link #tick(Enemy, double)} is written once here. What an effect actually
 * <i>does</i> differs, so subclasses override only the hooks they need:
 * {@link #onTick(Enemy, double)} for damage over time, {@link #getSpeedMultiplier()} for
 * slowing, {@link #preventsMovement()} for stunning. The enemy asks every effect the same
 * questions and never checks which class it is (polymorphism).</p>
 */
public abstract class StatusEffect {

    private final double duration;
    private double remaining;

    /**
     * Creates an effect that lasts the given time.
     *
     * @param duration how long the effect lasts, in seconds, greater than {@code 0}
     * @throws IllegalArgumentException if {@code duration} is not positive
     */
    protected StatusEffect(double duration) {
        if (duration <= 0) {
            throw new IllegalArgumentException("duration must be positive: " + duration);
        }
        this.duration = duration;
        this.remaining = duration;
    }

    /**
     * Runs the effect for one frame and counts down its time.
     *
     * <p>This method is {@code final} so no subclass can forget to count down; subclasses
     * change behaviour through {@link #onTick(Enemy, double)} instead. This is the
     * Template Method pattern.</p>
     *
     * @param target       the enemy carrying the effect
     * @param deltaSeconds seconds since the previous frame
     * @return {@code true} if the effect has now expired and should be removed
     */
    public final boolean tick(Enemy target, double deltaSeconds) {
        double active = Math.min(deltaSeconds, remaining);
        onTick(target, active);
        remaining -= deltaSeconds;
        return isExpired();
    }

    /**
     * What the effect does each frame. Does nothing by default.
     *
     * @param target       the enemy carrying the effect
     * @param deltaSeconds seconds the effect was active this frame
     */
    protected void onTick(Enemy target, double deltaSeconds) {
        // Most effects do nothing per frame; BurnEffect overrides this.
    }

    /**
     * Returns how this effect changes the enemy's speed. {@code 1.0} means no change.
     *
     * @return a multiplier between {@code 0} and {@code 1}
     */
    public double getSpeedMultiplier() {
        return 1.0;
    }

    /**
     * Returns whether this effect stops the enemy from moving.
     *
     * @return {@code false} by default
     */
    public boolean preventsMovement() {
        return false;
    }

    /**
     * Returns whether the effect has run out.
     *
     * @return {@code true} once the remaining time reaches {@code 0}
     */
    public boolean isExpired() {
        return remaining <= 0;
    }

    /**
     * Returns the seconds left before the effect ends.
     *
     * @return remaining time, never below {@code 0}
     */
    public double getRemaining() {
        return Math.max(0, remaining);
    }

    /**
     * Returns the full length of the effect.
     *
     * @return duration in seconds
     */
    public double getDuration() {
        return duration;
    }
}
