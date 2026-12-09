package animetd.entity;

import animetd.entity.effect.StatusEffect;
import animetd.logic.GameState;
import animetd.logic.Path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The parent class of every enemy. Enemies walk along a {@link Path} towards the base.
 *
 * <p>Why the shared code lives here: every enemy loses HP, walks, and reacts to slow,
 * burn and stun in the same way. Writing that once means each enemy type only has to
 * give its numbers (HP, speed, armor...) and override what is truly different, such as
 * {@link #isFlying()} for flying enemies. Adding a new enemy is then one small class.</p>
 *
 * <p>Position is stored as {@code distanceTravelled} along the path. Each frame:
 * <ol>
 *   <li>tick every status effect and remove the expired ones,</li>
 *   <li>if stunned, stay still,</li>
 *   <li>otherwise walk {@code getEffectiveSpeed() * dt} pixels.</li>
 * </ol>
 */
public abstract class Enemy extends Entity implements Damageable {

    private final Path path;
    private int maxHp;
    private final double baseSpeed;
    private final int armor;
    private final int reward;
    private final int baseDamage;
    private final List<StatusEffect> effects = new ArrayList<>();
    private int hp;
    private double distanceTravelled;

    /**
     * Creates an enemy with full HP at the start of the path.
     *
     * @param path       the road to walk along
     * @param spriteKey  key of the sprite to draw
     * @param maxHp      starting HP, greater than {@code 0}
     * @param baseSpeed  speed in pixels per second without effects, greater than {@code 0}
     * @param armor      flat damage reduction against physical hits, {@code 0} or greater
     * @param reward     money the player gets for killing it, {@code 0} or greater
     * @param baseDamage HP the base loses if this enemy reaches the end, greater than {@code 0}
     * @throws IllegalArgumentException if {@code path} is null or a number is out of range
     */
    protected Enemy(Path path, String spriteKey, int maxHp, double baseSpeed,
                    int armor, int reward, int baseDamage) {
        super(startX(path), startY(path), spriteKey);
        if (maxHp <= 0 || baseSpeed <= 0 || baseDamage <= 0) {
            throw new IllegalArgumentException("maxHp, baseSpeed and baseDamage must be positive");
        }
        if (armor < 0 || reward < 0) {
            throw new IllegalArgumentException("armor and reward must not be negative");
        }
        this.path = path;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.baseSpeed = baseSpeed;
        this.armor = armor;
        this.reward = reward;
        this.baseDamage = baseDamage;
    }

    // Helpers used before super(...) runs, so the null check happens first.
    private static double startX(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        return path.pointAt(0)[0];
    }

    private static double startY(Path path) {
        return path.pointAt(0)[1];
    }

    /**
     * Ticks effects, then walks along the path unless stunned or dead.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    @Override
    public void update(double deltaSeconds) {
        if (deltaSeconds <= 0 || isDead()) {
            return;
        }
        Iterator<StatusEffect> it = effects.iterator();
        while (it.hasNext()) {
            // An Iterator lets us remove while looping without a ConcurrentModificationException.
            if (it.next().tick(this, deltaSeconds)) {
                it.remove();
            }
        }
        if (isDead() || isStunned()) {
            return;
        }
        setDistanceTravelled(distanceTravelled + getEffectiveSpeed() * deltaSeconds);
    }

    /**
     * Adds a status effect. If an effect of the same class is already active, it is
     * replaced, so hitting a slowed enemy again refreshes the slow instead of stacking it.
     *
     * @param effect the effect to add
     * @throws IllegalArgumentException if {@code effect} is null
     */
    public void applyEffect(StatusEffect effect) {
        if (effect == null) {
            throw new IllegalArgumentException("effect must not be null");
        }
        effects.removeIf(e -> e.getClass() == effect.getClass());
        effects.add(effect);
    }

    /**
     * Returns the current speed after effects. With several slows the strongest one wins.
     *
     * @return speed in pixels per second, {@code 0} while stunned
     */
    public double getEffectiveSpeed() {
        if (isStunned()) {
            return 0;
        }
        double multiplier = 1.0;
        for (StatusEffect e : effects) {
            multiplier = Math.min(multiplier, e.getSpeedMultiplier());
        }
        return baseSpeed * multiplier;
    }

    /**
     * Returns whether any active effect stops movement.
     *
     * @return {@code true} while stunned
     */
    public boolean isStunned() {
        for (StatusEffect e : effects) {
            if (e.preventsMovement()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Scales this enemy's maximum and current HP for deep Infinite Mode waves.
     *
     * @param multiplier HP multiplier, must be greater than {@code 0}
     * @throws IllegalArgumentException if {@code multiplier <= 0}
     */
    public void scaleHp(double multiplier) {
        if (multiplier <= 0 || Double.isNaN(multiplier)) {
            throw new IllegalArgumentException("multiplier must be positive: " + multiplier);
        }
        if (Math.abs(multiplier - 1.0) < 1e-6) {
            return;
        }
        int newMax = Math.max(1, (int) Math.round(maxHp * multiplier));
        double ratio = (double) hp / maxHp;
        this.maxHp = newMax;
        this.hp = Math.max(1, (int) Math.round(newMax * ratio));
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
     * Gives HP back, for example from a {@link HealerEnemy}. HP never goes above
     * {@link #getMaxHp()}, and a dead enemy cannot be healed.
     *
     * @param amount HP to add, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public void heal(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("heal must not be negative: " + amount);
        }
        if (isDead()) {
            return;
        }
        hp = Math.min(maxHp, hp + amount);
    }

    /**
     * Returns whether healers may heal this enemy. {@link BossEnemy} says no, so its 2000
     * HP cannot be topped up.
     *
     * @return {@code true} by default
     */
    public boolean canBeHealed() {
        return true;
    }

    /**
     * Hook called once by {@code GameState} right after this enemy is killed (not when it
     * reaches the base). Does nothing by default; {@link SplitterEnemy} overrides it to
     * split. It is public only because {@code GameState} is in another package.
     *
     * @param state the running stage, for example to spawn new enemies
     */
    public void onDeath(GameState state) {
        // Most enemies do nothing special when they die.
    }

    /**
     * Returns whether this enemy walked to the end of the path, which means it hit the base.
     *
     * @return {@code true} once {@code distanceTravelled} reaches the path length
     */
    public boolean reachedEnd() {
        return distanceTravelled >= path.getLength();
    }

    /**
     * Returns whether this enemy flies. Melee units cannot hit flying enemies.
     *
     * @return {@code false} by default; {@link FlyingEnemy} overrides this
     */
    public boolean isFlying() {
        return false;
    }

    /**
     * Moves the enemy to a distance along the path and updates its (x, y). Used when
     * walking, and by the boss to place summoned minions next to itself.
     *
     * @param distance distance along the path in pixels
     */
    protected void setDistanceTravelled(double distance) {
        distanceTravelled = Math.max(0, distance);
        double[] point = path.pointAt(distanceTravelled);
        setPosition(point[0], point[1]);
    }

    /**
     * Returns how far this enemy has walked. The unit targeting "FIRST" picks the largest.
     *
     * @return distance in pixels
     */
    public double getDistanceTravelled() {
        return distanceTravelled;
    }

    /**
     * Returns the active effects, read-only.
     *
     * @return an unmodifiable view of the effects
     */
    public List<StatusEffect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    /**
     * Returns the path this enemy walks on.
     *
     * @return the path
     */
    public Path getPath() {
        return path;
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
     * Returns the starting HP, used by the GUI for the HP bar.
     *
     * @return maximum HP
     */
    public int getMaxHp() {
        return maxHp;
    }

    /**
     * Returns the speed without any effect.
     *
     * @return base speed in pixels per second
     */
    public double getBaseSpeed() {
        return baseSpeed;
    }

    /**
     * Returns the flat reduction applied to physical damage.
     *
     * @return armor, {@code 0} or greater
     */
    public int getArmor() {
        return armor;
    }

    /**
     * Returns the money given to the player when this enemy dies.
     *
     * @return reward money
     */
    public int getReward() {
        return reward;
    }

    /**
     * Returns the HP the base loses when this enemy reaches the end.
     *
     * @return damage to the base
     */
    public int getBaseDamage() {
        return baseDamage;
    }
}
