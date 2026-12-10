package animetd.entity;

import animetd.logic.DamageCalculator;
import animetd.logic.GameState;

import java.util.ArrayList;
import java.util.List;

/**
 * The parent class of every unit (tower) the player places on the map.
 *
 * <p>Why abstract with {@code final} template methods: every unit follows the same steps
 * when it attacks: wait for the cooldown, find enemies in range, hit, restart the
 * cooldown. Only "hit" differs between a swordsman and a mage. So {@link #attack(List)}
 * is {@code final} here and does the shared steps, then calls the abstract
 * {@link #performAttack(List)} that each subclass writes. Skills work the same way with
 * {@link #useSkill(GameState)} and {@link #performSkill(List, GameState)}. This is the
 * Template Method pattern, and it means no subclass can forget the cooldown.</p>
 *
 * <p>Interfaces: {@link Attacker} (attacks), {@link Upgradable} (levels 1 to
 * {@value #MAX_LEVEL}), {@link SkillUser} (special skill).</p>
 */
public abstract class Unit extends Entity implements Attacker, Upgradable, SkillUser {

    /** Highest level (stars) a unit can reach. At this level it may pick a {@link UnitPath}. */
    public static final int MAX_LEVEL = 5;
    /** Damage is multiplied by this on every upgrade. */
    public static final double UPGRADE_DAMAGE_MULTIPLIER = 1.3;
    /** Range is multiplied by this on every upgrade. */
    public static final double UPGRADE_RANGE_MULTIPLIER = 1.1;
    /** Each upgrade costs this many times the one before; the first costs the unit's price. */
    public static final double UPGRADE_COST_MULTIPLIER = 1.5;

    private final int cost;
    private double cooldown;
    private UnitPath path;
    private final double skillCooldown;
    private final Rarity rarity;
    private final UnitType type;
    private final boolean canHitFlying;
    private final List<Projectile> pendingProjectiles = new ArrayList<>();
    private int damage;
    private double range;
    private int level = 1;
    private int totalSpent;
    private double buffMultiplier = 1.0;
    private double cooldownTimer;
    private double skillTimer;
    private TargetMode targetMode = TargetMode.FIRST;

    /**
     * Creates a level 1 unit, ready to attack, with its skill on cooldown.
     *
     * @param x             x of the centre in map pixels
     * @param y             y of the centre in map pixels
     * @param spriteKey     key of the sprite to draw
     * @param cost          money to place it, greater than {@code 0}
     * @param damage        damage per hit, {@code 0} or greater
     * @param range         attack range in pixels, greater than {@code 0}
     * @param cooldown      seconds between attacks, greater than {@code 0}
     * @param skillCooldown seconds between skills, greater than {@code 0}
     * @param rarity        gacha rarity
     * @param canHitFlying  whether it can attack flying enemies
     * @throws IllegalArgumentException if a number is out of range or {@code rarity} is null
     */
    protected Unit(double x, double y, String spriteKey, int cost, int damage, double range,
                   double cooldown, double skillCooldown, Rarity rarity, boolean canHitFlying) {
        this(x, y, spriteKey, cost, damage, range, cooldown, skillCooldown, rarity,
                canHitFlying, null);
    }

    /**
     * Creates a level 1 unit whose sprite, cost, damage and rarity come from its
     * {@link UnitType}. This is how the 16 gacha types are built.
     *
     * @param x             x of the centre in map pixels
     * @param y             y of the centre in map pixels
     * @param type          the unit type, not null
     * @param range         attack range in pixels, greater than {@code 0}
     * @param cooldown      seconds between attacks, greater than {@code 0}
     * @param skillCooldown seconds between skills, greater than {@code 0}
     * @param canHitFlying  whether it can attack flying enemies
     * @throws IllegalArgumentException if {@code type} is null or a number is out of range
     */
    protected Unit(double x, double y, UnitType type, double range, double cooldown,
                   double skillCooldown, boolean canHitFlying) {
        this(x, y, requireType(type).getSpriteKey(), type.getCost(), type.getDamage(), range,
                cooldown, skillCooldown, type.getRarity(), canHitFlying, type);
    }

    private Unit(double x, double y, String spriteKey, int cost, int damage, double range,
                 double cooldown, double skillCooldown, Rarity rarity, boolean canHitFlying,
                 UnitType type) {
        super(x, y, spriteKey);
        if (cost <= 0 || damage < 0 || range <= 0 || cooldown <= 0 || skillCooldown <= 0) {
            throw new IllegalArgumentException("unit stats out of range");
        }
        if (rarity == null) {
            throw new IllegalArgumentException("rarity must not be null");
        }
        this.cost = cost;
        this.damage = damage;
        this.range = range;
        this.cooldown = cooldown;
        this.skillCooldown = skillCooldown;
        this.rarity = rarity;
        this.canHitFlying = canHitFlying;
        this.type = type;
        this.totalSpent = cost;
        this.skillTimer = skillCooldown;
    }

    /**
     * Counts down the attack and skill timers.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    @Override
    public void update(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        cooldownTimer = Math.max(0, cooldownTimer - deltaSeconds);
        skillTimer = Math.max(0, skillTimer - deltaSeconds);
    }

    // ----- Attacker -----

    @Override
    public boolean canAttack() {
        return cooldownTimer <= 0;
    }

    /**
     * Attacks if the cooldown is over and an enemy is in range. If nothing is in range the
     * cooldown is not used, so the unit fires as soon as an enemy walks in.
     *
     * @param enemies every enemy on the map
     */
    @Override
    public final void attack(List<Enemy> enemies) {
        if (!canAttack()) {
            return;
        }
        List<Enemy> inRange = enemiesInRange(enemies);
        if (inRange.isEmpty()) {
            return;
        }
        performAttack(inRange);
        cooldownTimer = cooldown;
    }

    /**
     * What this unit does when it attacks. Called only with a non-empty list.
     *
     * @param inRange living enemies this unit can hit, never empty
     */
    protected abstract void performAttack(List<Enemy> inRange);

    // ----- SkillUser -----

    /**
     * Uses the skill on the enemies of the stage and restarts the skill cooldown.
     *
     * @param state the running stage
     * @throws IllegalStateException if the skill is still on cooldown
     */
    @Override
    public final void useSkill(GameState state) {
        if (!isSkillReady()) {
            throw new IllegalStateException("skill is on cooldown");
        }
        performSkill(enemiesInRange(state.getEnemies()), state);
        skillTimer = skillCooldown;
    }

    /**
     * What this unit's skill does.
     *
     * @param inRange living enemies in range that this unit can hit, may be empty
     * @param state   the running stage, for skills that affect more than enemies
     */
    protected abstract void performSkill(List<Enemy> inRange, GameState state);

    @Override
    public boolean isSkillReady() {
        return skillTimer <= 0;
    }

    @Override
    public double getSkillCooldown() {
        return skillCooldown;
    }

    /**
     * Decides whether the game loop should use this unit's skill now (skills are used
     * automatically). The skill must be ready, and there must be something for it to do:
     * by default a living enemy in range, so a sword slash is not wasted on empty air.
     *
     * @param enemies all enemies on the map
     * @return {@code true} if the skill should be used this frame
     */
    public final boolean wantsToUseSkill(List<Enemy> enemies) {
        if (!isSkillReady()) {
            return false;
        }
        if (skillNeedsTargetInRange()) {
            return !enemiesInRange(enemies).isEmpty();
        }
        return enemies.stream().anyMatch(e -> !e.isDead());
    }

    /**
     * Hook for {@link #wantsToUseSkill(List)}: whether the skill is useless without an
     * enemy in range. Most skills hit enemies, so the default is {@code true}. A skill
     * that helps the player instead (such as giving money) overrides this.
     *
     * @return {@code true} if the skill needs an enemy in range
     */
    protected boolean skillNeedsTargetInRange() {
        return true;
    }

    // ----- Upgradable -----

    @Override
    public boolean canUpgrade() {
        return level < MAX_LEVEL;
    }

    /**
     * Returns the cost of the next upgrade: the unit's price, then x1.5 for every level
     * already gained, rounded. A unit that costs 100 pays 100, 150, 225, 338 (total 813).
     *
     * @return upgrade cost for going from the current level to the next one
     */
    @Override
    public int getUpgradeCost() {
        return (int) Math.round(cost * Math.pow(UPGRADE_COST_MULTIPLIER, level - 1));
    }

    @Override
    public void upgrade() {
        if (!canUpgrade()) {
            throw new IllegalStateException("unit is already at max level " + MAX_LEVEL);
        }
        totalSpent += getUpgradeCost();
        level++;
        damage = (int) Math.round(damage * UPGRADE_DAMAGE_MULTIPLIER);
        range = range * UPGRADE_RANGE_MULTIPLIER;
    }

    // ----- Path (picked once at max level) -----

    /**
     * Returns whether this unit may pick a path now: it is at {@value #MAX_LEVEL} stars and
     * has not picked one yet.
     *
     * @return {@code true} if {@link #choosePath(UnitPath)} may be called
     */
    public boolean canChoosePath() {
        return level == MAX_LEVEL && path == null;
    }

    /**
     * Picks a path for good and applies its multipliers once. It is free. Example: an
     * Archer with damage 43 that picks {@link UnitPath#POWER} gets damage 65.
     *
     * @param chosen the path to take
     * @throws IllegalArgumentException if {@code chosen} is null
     * @throws IllegalStateException    if {@link #canChoosePath()} is {@code false}
     */
    public void choosePath(UnitPath chosen) {
        if (chosen == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        if (!canChoosePath()) {
            throw new IllegalStateException("a path needs max level and no earlier path");
        }
        path = chosen;
        damage = (int) Math.round(damage * chosen.getDamageMultiplier());
        range = range * chosen.getRangeMultiplier();
        cooldown = cooldown * chosen.getCooldownMultiplier();
    }

    /**
     * Returns the path this unit picked.
     *
     * @return the path, or {@code null} if none was picked yet
     */
    public UnitPath getPath() {
        return path;
    }

    /**
     * Returns the money the player gets back when selling: half of everything spent on
     * this unit (FR-13).
     *
     * @return sell value
     */
    public int getSellValue() {
        return totalSpent / 2;
    }

    // ----- Helpers for subclasses -----

    /**
     * Picks one target from the enemies in range according to the {@link TargetMode}.
     *
     * @param inRange enemies this unit can hit, not empty
     * @return the chosen enemy
     */
    protected final Enemy findTarget(List<Enemy> inRange) {
        Enemy best = inRange.get(0);
        for (Enemy e : inRange) {
            boolean better = switch (targetMode) {
                case FIRST -> e.getDistanceTravelled() > best.getDistanceTravelled();
                case STRONGEST -> e.getHp() > best.getHp();
                case CLOSEST -> distanceTo(e) < distanceTo(best);
            };
            if (better) {
                best = e;
            }
        }
        return best;
    }

    /**
     * Hits an enemy once using {@link DamageCalculator}.
     *
     * @param target     the enemy to hit
     * @param multiplier extra multiplier for skills, {@code 1.0} for a normal hit
     * @param magic      {@code true} to ignore armor
     */
    protected final void dealDamage(Enemy target, double multiplier, boolean magic) {
        int armor = magic ? 0 : target.getArmor();
        target.takeDamage(DamageCalculator.calculate(damage, buffMultiplier * multiplier, armor));
    }

    /**
     * Queues a projectile for the game to add to the map.
     *
     * @param projectile the projectile that was fired
     */
    protected final void fireProjectile(Projectile projectile) {
        pendingProjectiles.add(projectile);
    }

    /**
     * Returns the projectiles fired since the last call and clears the queue. The game
     * loop calls this every frame and adds them to the map.
     *
     * <p>Why a queue: the unit should not need a reference to the whole game just to fire
     * an arrow. It drops the arrow in its "outbox" and the game collects it.</p>
     *
     * @return the new projectiles, possibly empty
     */
    public List<Projectile> drainProjectiles() {
        List<Projectile> out = new ArrayList<>(pendingProjectiles);
        pendingProjectiles.clear();
        return out;
    }

    private List<Enemy> enemiesInRange(List<Enemy> enemies) {
        List<Enemy> result = new ArrayList<>();
        for (Enemy e : enemies) {
            if (!e.isDead() && distanceTo(e) <= range && (canHitFlying || !e.isFlying())) {
                result.add(e);
            }
        }
        return result;
    }

    private static UnitType requireType(UnitType type) {
        if (type == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        return type;
    }

    /**
     * Returns how much stronger this unit's effects are because of its rarity, for
     * effects that are not plain damage (burn, slow, money).
     *
     * @return the rarity's attack multiplier, {@code 1.0} for Common
     */
    protected final double power() {
        return rarity.getAttackMultiplier();
    }

    // ----- Getters and setters -----

    /**
     * Returns whether this unit can attack flying enemies.
     *
     * @return {@code true} if it can hit flyers
     */
    public boolean canHitFlying() {
        return canHitFlying;
    }

    /**
     * Sets how this unit chooses its target.
     *
     * @param targetMode the new mode
     * @throws IllegalArgumentException if {@code targetMode} is null
     */
    public void setTargetMode(TargetMode targetMode) {
        if (targetMode == null) {
            throw new IllegalArgumentException("targetMode must not be null");
        }
        this.targetMode = targetMode;
    }

    /**
     * Sets the damage multiplier from buffs, for example {@code 1.2} for +20%.
     *
     * @param buffMultiplier multiplier, {@code 0} or greater
     * @throws IllegalArgumentException if negative
     */
    public void setBuffMultiplier(double buffMultiplier) {
        if (buffMultiplier < 0) {
            throw new IllegalArgumentException("buffMultiplier must not be negative");
        }
        this.buffMultiplier = buffMultiplier;
    }

    /**
     * Returns the current target mode.
     *
     * @return the current target mode
     */
    public TargetMode getTargetMode() {
        return targetMode;
    }

    /**
     * Returns the damage multiplier from buffs.
     *
     * @return the damage multiplier from buffs
     */
    public double getBuffMultiplier() {
        return buffMultiplier;
    }

    /**
     * Returns the money required to place this unit.
     *
     * @return money to place this unit
     */
    public int getCost() {
        return cost;
    }

    /**
     * Returns the damage per hit at the current level.
     *
     * @return damage per hit at the current level
     */
    public int getDamage() {
        return damage;
    }

    /**
     * Returns the attack range in pixels at the current level.
     *
     * @return attack range in pixels at the current level
     */
    public double getRange() {
        return range;
    }

    /**
     * Returns the seconds between attacks.
     *
     * @return seconds between attacks
     */
    public double getCooldown() {
        return cooldown;
    }

    /**
     * Returns the current upgrade level.
     *
     * @return the current level, from 1 to {@value #MAX_LEVEL}
     */
    public int getLevel() {
        return level;
    }

    /**
     * Returns the unit type, if built from one.
     *
     * @return the unit type, or {@code null} for a unit built without one (tests)
     */
    public UnitType getType() {
        return type;
    }

    /**
     * Returns the gacha rarity.
     *
     * @return the gacha rarity
     */
    public Rarity getRarity() {
        return rarity;
    }

    /**
     * Returns all money spent on this unit (placement plus upgrades).
     *
     * @return all money spent on this unit: price plus upgrades
     */
    public int getTotalSpent() {
        return totalSpent;
    }
}
