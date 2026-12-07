package animetd.entity.effect;

/**
 * Stops an enemy from moving for a while. The boss is immune to it.
 */
public class StunEffect extends StatusEffect {

    /**
     * Creates a stun.
     *
     * @param duration seconds the stun lasts
     */
    public StunEffect(double duration) {
        super(duration);
    }

    @Override
    public boolean preventsMovement() {
        return true;
    }
}
