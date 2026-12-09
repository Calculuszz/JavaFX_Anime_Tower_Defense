package animetd.util;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

/**
 * Slices and advances frames from a horizontal multi-row sprite sheet using delta time.
 *
 * <p>Units use 4 columns x 3 rows ({@link #ROW_IDLE}, {@link #ROW_ATTACK},
 * {@link #ROW_SKILL}); enemies use 4 columns x 1 row ({@link #ROW_WALK}). One-shot
 * animations such as attack or skill automatically return to idle once finished.</p>
 */
public class SpriteAnimation {

    /** Row index for idle looping animations on unit sheets. */
    public static final int ROW_IDLE = 0;

    /** Row index for attack animations on unit sheets. */
    public static final int ROW_ATTACK = 1;

    /** Row index for skill animations on unit sheets. */
    public static final int ROW_SKILL = 2;

    /** Row index for walking animations on enemy sheets. */
    public static final int ROW_WALK = 0;

    private final int frameCount;
    private final int rowCount;
    private int currentRow;
    private int currentFrame;
    private double fps;
    private double accumulator;
    private boolean oneShot;
    private int returnRow;
    private double returnFps;

    /**
     * Creates a looping sprite animation.
     *
     * @param frameCount number of frames per row (columns)
     * @param rowCount   number of animation rows in the sheet
     * @param initialRow starting row index
     * @param fps        frames per second
     */
    public SpriteAnimation(int frameCount, int rowCount, int initialRow, double fps) {
        this.frameCount = Math.max(1, frameCount);
        this.rowCount = Math.max(1, rowCount);
        this.currentRow = clampRow(initialRow);
        this.fps = Math.max(0.5, fps);
        this.returnRow = this.currentRow;
        this.returnFps = this.fps;
    }

    /**
     * Switches to a one-shot animation row (such as attack or skill) that returns to
     * {@code returnRow} once its last frame completes.
     *
     * @param row       row index to play once
     * @param playFps   playback speed in frames per second
     * @param nextRow   row index to resume afterwards
     * @param nextFps   playback speed for the resumed row
     */
    public void playOnce(int row, double playFps, int nextRow, double nextFps) {
        this.currentRow = clampRow(row);
        this.fps = Math.max(0.5, playFps);
        this.currentFrame = 0;
        this.accumulator = 0;
        this.oneShot = true;
        this.returnRow = clampRow(nextRow);
        this.returnFps = Math.max(0.5, nextFps);
    }

    /**
     * Advances the animation clock by {@code deltaSeconds}.
     *
     * @param deltaSeconds elapsed seconds since the previous frame
     */
    public void update(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        accumulator += deltaSeconds;
        double frameDuration = 1.0 / fps;
        while (accumulator >= frameDuration) {
            accumulator -= frameDuration;
            currentFrame++;
            if (currentFrame >= frameCount) {
                if (oneShot) {
                    oneShot = false;
                    currentRow = returnRow;
                    fps = returnFps;
                    currentFrame = 0;
                    frameDuration = 1.0 / fps;
                } else {
                    currentFrame = 0;
                }
            }
        }
    }

    /**
     * Draws the current frame sliced from {@code sheet} onto {@code gc}.
     *
     * @param gc    canvas graphics context
     * @param sheet the multi-frame sprite sheet image
     * @param dx    destination x in canvas pixels
     * @param dy    destination y in canvas pixels
     * @param dw    destination width in canvas pixels
     * @param dh    destination height in canvas pixels
     */
    public void draw(GraphicsContext gc, Image sheet, double dx, double dy, double dw, double dh) {
        if (sheet == null || sheet.getWidth() <= 0 || sheet.getHeight() <= 0) {
            return;
        }
        double fw = sheet.getWidth() / frameCount;
        double fh = sheet.getHeight() / rowCount;
        double sx = currentFrame * fw;
        double sy = currentRow * fh;
        gc.drawImage(sheet, sx, sy, fw, fh, dx, dy, dw, dh);
    }

    /**
     * Returns the current row index being played.
     *
     * @return row index
     */
    public int getCurrentRow() {
        return currentRow;
    }

    /**
     * Returns the current frame index within the row.
     *
     * @return frame index from {@code 0} to {@code frameCount - 1}
     */
    public int getCurrentFrame() {
        return currentFrame;
    }

    private int clampRow(int row) {
        return Math.max(0, Math.min(rowCount - 1, row));
    }
}
