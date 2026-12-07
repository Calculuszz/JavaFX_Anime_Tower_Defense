package animetd.entity;

import animetd.logic.GameState;

/**
 * Anything with a special skill that has its own cooldown, separate from normal attacks.
 *
 * <p>Why a separate interface: not every object has a skill, so the skill methods are not
 * put in {@link Entity}. A class opts in by implementing this interface. The boss enemy
 * will implement only this interface (it uses skills but does not implement
 * {@link Attacker}, because it does not attack units).</p>
 *
 * <p>The skill receives the whole {@link GameState} because a skill may affect many
 * things at once, for example spawning minions or slowing every unit.</p>
 */
public interface SkillUser {

    /**
     * Uses the skill once.
     *
     * @param state the running stage the skill acts on
     */
    void useSkill(GameState state);

    /**
     * Returns the seconds between two uses of the skill.
     *
     * @return cooldown in seconds, greater than {@code 0}
     */
    double getSkillCooldown();
}
