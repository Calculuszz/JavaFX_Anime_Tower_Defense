package animetd.gui.fake;

import animetd.entity.Renderable;

/**
 * A stand-in enemy that walks along a {@link FakePath}. It only exists so the GUI can
 * be drawn and tested before the real {@code Enemy} class is merged.
 */
public class FakeEnemy implements Renderable {

    /** Number of frames in the placeholder walk animation. */
    public static final int FRAME_COUNT = 4;

    /** Seconds each animation frame stays on screen. */
    public static final double SECONDS_PER_FRAME = 0.15;

    private final FakePath path;
    private final double speed;
    private final String spriteKey;
    private double distance;
    private double animationTime;

    /**
     * Creates a fake enemy at the start of the path.
     *
     * @param path      the path to walk along
     * @param speed     movement speed in pixels per second, greater than {@code 0}
     * @param spriteKey the sprite key to report to the GUI
     * @param startDistance how far along the path the enemy starts, in pixels
     * @throws IllegalArgumentException if {@code path} or {@code spriteKey} is null,
     *                                  or {@code speed} is not positive
     */
    public FakeEnemy(FakePath path, double speed, String spriteKey, double startDistance) {
        if (path == null || spriteKey == null) {
            throw new IllegalArgumentException("path and spriteKey must not be null");
        }
        if (speed <= 0) {
            throw new IllegalArgumentException("speed must be positive: " + speed);
        }
        this.path = path;
        this.speed = speed;
        this.spriteKey = spriteKey;
        this.distance = Math.max(0, startDistance);
    }

    /**
     * Moves the enemy forward and advances its animation.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    public void update(double deltaSeconds) {
        distance += speed * deltaSeconds;
        animationTime += deltaSeconds;
    }

    /**
     * Returns whether the enemy has walked past the end of the path.
     *
     * @return {@code true} once the enemy reached the base
     */
    public boolean hasReachedEnd() {
        return distance >= path.getLength();
    }

    /**
     * Returns how far the enemy has walked along the path.
     *
     * @return distance in pixels
     */
    public double getDistance() {
        return distance;
    }

    @Override
    public String getSpriteKey() {
        return spriteKey;
    }

    @Override
    public int getAnimationFrame() {
        return (int) (animationTime / SECONDS_PER_FRAME) % FRAME_COUNT;
    }

    @Override
    public double getX() {
        return path.pointAt(distance)[0];
    }

    @Override
    public double getY() {
        return path.pointAt(distance)[1];
    }
}
