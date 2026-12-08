package animetd.entity;

/**
 * The parent class of every object on the map: units, enemies and projectiles.
 *
 * <p>Why an abstract class: every object on the map has a position and a sprite, so
 * that code is written once here and inherited by every subclass (inheritance). The
 * class is {@code abstract} because a plain "entity" is not a real thing in the game;
 * only concrete kinds such as an archer or a slime can be created.</p>
 *
 * <p>It implements {@link Renderable}, so the GUI can draw any entity without knowing
 * which subclass it is. Positions are in map pixels (see {@code animetd.util.Constants}).</p>
 */
public abstract class Entity implements Renderable {

    private double x;
    private double y;
    private final String spriteKey;

    /**
     * Creates an entity at the given position.
     *
     * @param x         x of the centre, in map pixels
     * @param y         y of the centre, in map pixels
     * @param spriteKey key of the sprite the GUI should draw, for example {@code "enemy/slime"}
     * @throws IllegalArgumentException if {@code spriteKey} is null or blank
     */
    protected Entity(double x, double y, String spriteKey) {
        if (spriteKey == null || spriteKey.isBlank()) {
            throw new IllegalArgumentException("spriteKey must not be blank");
        }
        this.x = x;
        this.y = y;
        this.spriteKey = spriteKey;
    }

    /**
     * Advances this object by one frame: an enemy walks, a unit counts down its cooldown,
     * a projectile flies.
     *
     * <p>Why abstract: every kind of entity changes over time in its own way. The game loop
     * can then call {@code entity.update(dt)} on any entity without knowing its class, and
     * Java runs the right version (polymorphism).</p>
     *
     * @param deltaSeconds seconds since the previous frame
     */
    public abstract void update(double deltaSeconds);

    /**
     * Moves the entity to a new position. Only subclasses may move an entity, so the GUI
     * cannot change positions by accident.
     *
     * @param x new x in map pixels
     * @param y new y in map pixels
     */
    protected void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the straight-line distance to another entity, used for range checks.
     *
     * @param other the other entity
     * @return distance in pixels
     */
    public double distanceTo(Entity other) {
        return Math.hypot(other.x - x, other.y - y);
    }

    @Override
    public String getSpriteKey() {
        return spriteKey;
    }

    /**
     * Returns frame {@code 0}. Subclasses with an animation override this.
     *
     * @return {@code 0}
     */
    @Override
    public int getAnimationFrame() {
        return 0;
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }
}
