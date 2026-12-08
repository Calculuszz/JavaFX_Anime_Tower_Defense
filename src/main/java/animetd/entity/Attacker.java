package animetd.entity;

import java.util.List;

/**
 * Anything that attacks enemies, which means the player's units.
 *
 * <p>Why an interface: {@code GameState} only has to write
 * {@code if (u.canAttack()) u.attack(enemies);} for every unit. Each unit class decides
 * for itself how it attacks: a swordsman hits one enemy, a mage hits an area. This is
 * polymorphism: one method call, different behaviour per class.</p>
 */
public interface Attacker {

    /**
     * Attacks enemies chosen from the given list, for example the closest one in range.
     *
     * @param enemies every enemy currently on the map; must not be modified by the attacker
     */
    void attack(List<Enemy> enemies);

    /**
     * Returns whether the attack is ready, which means the cooldown has finished.
     *
     * @return {@code true} if {@link #attack(List)} may be called now
     */
    boolean canAttack();
}
