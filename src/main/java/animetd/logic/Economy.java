package animetd.logic;

/**
 * The player's money during one stage.
 *
 * <p>Why a class of its own: every rule about money (never negative, cannot buy what you
 * cannot afford) lives in one place. {@code money} is private and only changes through
 * {@link #spend(int)} and {@link #earn(int)}, so no other class can set it to a wrong
 * value by mistake (encapsulation).</p>
 *
 * <p>Example: start with 300, {@code spend(120)} leaves 180, {@code canAfford(200)} is
 * {@code false}, {@code earn(25)} gives 205.</p>
 */
public class Economy {

    private int money;

    /**
     * Creates a wallet with the stage's starting money.
     *
     * @param startMoney money at the start of the stage, {@code 0} or greater
     * @throws IllegalArgumentException if {@code startMoney} is negative
     */
    public Economy(int startMoney) {
        if (startMoney < 0) {
            throw new IllegalArgumentException("startMoney must not be negative: " + startMoney);
        }
        this.money = startMoney;
    }

    /**
     * Returns the money the player has now.
     *
     * @return current money, never negative
     */
    public int getMoney() {
        return money;
    }

    /**
     * Returns whether the player has enough money for something that costs {@code cost}.
     *
     * @param cost the price, {@code 0} or greater
     * @return {@code true} if {@code money >= cost}
     * @throws IllegalArgumentException if {@code cost} is negative
     */
    public boolean canAfford(int cost) {
        requireNotNegative(cost, "cost");
        return money >= cost;
    }

    /**
     * Pays {@code cost}. Callers should check {@link #canAfford(int)} first: calling this
     * without enough money is a bug in our code, not a player mistake, so it throws.
     *
     * @param cost the price, {@code 0} or greater
     * @throws IllegalArgumentException if {@code cost} is negative
     * @throws IllegalStateException    if the player cannot afford it
     */
    public void spend(int cost) {
        // Check everything first, change money last: a failed call must leave money as it was.
        requireNotNegative(cost, "cost");
        if (!canAfford(cost)) {
            throw new IllegalStateException("not enough money: have " + money + ", need " + cost);
        }
        money -= cost;
    }

    /**
     * Adds money, for example a kill reward or the support unit's skill.
     *
     * @param amount money to add, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public void earn(int amount) {
        requireNotNegative(amount, "amount");
        money += amount;
    }

    private static void requireNotNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative: " + value);
        }
    }
}
