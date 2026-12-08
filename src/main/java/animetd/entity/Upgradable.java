package animetd.entity;

/**
 * Anything the player can pay money to make stronger.
 *
 * <p>Why an interface: the upgrade button in the GUI and the money check in
 * {@code GameState} work the same way for every unit: ask the cost, check the money,
 * call {@link #upgrade()}. Each unit decides what an upgrade improves.</p>
 */
public interface Upgradable {

    /**
     * Raises the level by one and improves the stats.
     *
     * @throws IllegalStateException if {@link #canUpgrade()} is {@code false}
     */
    void upgrade();

    /**
     * Returns the money needed for the next upgrade.
     *
     * @return the cost, greater than {@code 0}
     */
    int getUpgradeCost();

    /**
     * Returns whether another upgrade is possible, which is false at the maximum level.
     *
     * @return {@code true} if {@link #upgrade()} may be called
     */
    boolean canUpgrade();
}
