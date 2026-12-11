package animetd.entity;

import animetd.entity.effect.StatusEffect;
import animetd.entity.effect.StunEffect;
import animetd.logic.GameState;
import animetd.logic.Path;

/**
 * The boss of the last wave: huge HP, armor, and a skill that summons minions.
 *
 * <p>It implements {@link SkillUser} but not {@link Attacker}: the boss does not attack
 * units, it walks to the base like other enemies, and its special power is the skill.
 * Implementing only the interfaces that fit is how Java lets a class pick its abilities.</p>
 *
 * <p>Two overrides make it special:</p>
 * <ul>
 *   <li>{@link #applyEffect(StatusEffect)} ignores stuns, so the boss cannot be stopped,</li>
 *   <li>{@link #update(double)} also counts down the skill timer.</li>
 * </ul>
 * <p>The game loop (step 3) calls {@link #useSkill(GameState)} when {@link #isSkillReady()}.</p>
 */
public class BossEnemy extends Enemy implements SkillUser {

    /** Starting HP. */
    public static final int HP = 2000;
    /** Speed in pixels per second. */
    public static final double SPEED = 35;
    /** Flat reduction on physical damage. */
    public static final int ARMOR = 15;
    /** Money for a kill. */
    public static final int REWARD = 200;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 5;
    /** Seconds between two summons. */
    public static final double SKILL_COOLDOWN = 8;
    /** Minions created by one summon. */
    public static final int MINIONS_PER_SUMMON = 2;

    private double skillTimer = SKILL_COOLDOWN;

    /**
     * Creates the boss at the start of the path.
     *
     * @param path the road to walk along
     */
    public BossEnemy(Path path) {
        super(path, "enemy/boss", HP, SPEED, ARMOR, REWARD, BASE_DAMAGE);
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        if (deltaSeconds > 0 && !isDead()) {
            skillTimer = Math.max(0, skillTimer - deltaSeconds);
        }
    }

    /**
     * Adds the effect unless it is a stun. The boss is immune to stun.
     *
     * @param effect the effect to add
     */
    @Override
    public void applyEffect(StatusEffect effect) {
        if (effect instanceof StunEffect) {
            return;
        }
        super.applyEffect(effect);
    }

    /**
     * Summons {@value #MINIONS_PER_SUMMON} normal enemies at the boss's position on the path
     * and restarts the cooldown.
     *
     * @param state the running stage to add the minions to
     * @throws IllegalStateException if the skill is still on cooldown
     */
    @Override
    public void useSkill(GameState state) {
        if (!isSkillReady()) {
            throw new IllegalStateException("boss skill is on cooldown");
        }
        for (int i = 0; i < MINIONS_PER_SUMMON; i++) {
            NormalEnemy minion = new NormalEnemy(getPath());
            // Allowed because Enemy and BossEnemy are in the same package (protected access).
            minion.setDistanceTravelled(getDistanceTravelled());
            // Minions are as tough as the wave they appear in.
            double hpMult = state.getEnemyHpMultiplier();
            if (hpMult > 1.0) {
                minion.scaleHp(hpMult);
            }
            state.spawnEnemy(minion);
        }
        skillTimer = SKILL_COOLDOWN;
    }

    @Override
    public double getSkillCooldown() {
        return SKILL_COOLDOWN;
    }

    @Override
    public boolean isSkillReady() {
        return skillTimer <= 0;
    }

    /**
     * A healed boss would be too hard to kill, so healers skip it.
     *
     * @return {@code false}
     */
    @Override
    public boolean canBeHealed() {
        return false;
    }
}
