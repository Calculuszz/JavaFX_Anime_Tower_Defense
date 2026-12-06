package animetd.gui;

import animetd.entity.Renderable;
import animetd.gui.fake.FakeGameState;
import animetd.gui.fake.FakePath;
import animetd.util.ResourceLoader;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * Developer screen for phase 0. It checks that images and sounds load from inside the
 * jar, and draws a {@link FakeGameState} with a delta-time game loop and an FPS counter.
 */
public class ResourceTestScene extends BaseScene {

    /** Image used to prove that images load from the jar. */
    public static final String TEST_IMAGE = "images/test_sprite.png";

    /** Number of fake enemies drawn on the map. */
    public static final int FAKE_ENEMY_COUNT = 50;

    /** Largest time step the loop will simulate, so a stall does not teleport enemies. */
    public static final double MAX_DELTA_SECONDS = 0.1;

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final double SPRITE_SIZE = 32;

    private final Canvas canvas = new Canvas(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);
    private final Label statusLabel = new Label();
    private final Label hudLabel = new Label();
    private FakeGameState gameState;
    private AnimationTimer loop;
    private long lastFrameNanos;
    private int framesThisSecond;
    private double secondTimer;
    private int fps;

    /**
     * Creates the resource test screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public ResourceTestScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        Image testImage = ResourceLoader.getImage(TEST_IMAGE);
        boolean imageOk = !ResourceLoader.isPlaceholder(testImage);
        boolean soundOk = ResourceLoader.getSound(CLICK_SOUND) != null;
        statusLabel.setText("Image: " + (imageOk ? "OK" : "MISSING")
                + "   Sound: " + (soundOk ? "OK" : "MISSING"));
        statusLabel.getStyleClass().add("info-label");
        hudLabel.getStyleClass().add("info-label");

        HBox buttons = new HBox(12,
                createButton("Play sound", () -> { }),
                createButton("Restart", this::restart),
                createButton("Back", () -> getSceneManager().switchTo(SceneId.MAIN_MENU)));
        VBox overlay = new VBox(8, statusLabel, hudLabel, buttons);
        overlay.setPadding(new Insets(16));
        overlay.setAlignment(Pos.TOP_LEFT);
        overlay.setPickOnBounds(false);

        getRoot().getChildren().addAll(canvas, overlay);

        loop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrameNanos == 0) {
                    lastFrameNanos = now;
                    return;
                }
                double delta = Math.min(MAX_DELTA_SECONDS, (now - lastFrameNanos) / NANOS_PER_SECOND);
                lastFrameNanos = now;
                tick(delta);
            }
        };
    }

    @Override
    public void onEnter() {
        restart();
        lastFrameNanos = 0;
        loop.start();
    }

    @Override
    public void onExit() {
        loop.stop();
    }

    /**
     * Returns the frames per second measured over the last full second.
     *
     * @return the latest FPS reading, {@code 0} until one second has passed
     */
    public int getFps() {
        return fps;
    }

    /**
     * Returns the fake game data currently drawn on this screen.
     *
     * @return the fake game state, or {@code null} before the screen is first shown
     */
    public FakeGameState getGameState() {
        return gameState;
    }

    private void restart() {
        gameState = new FakeGameState(FAKE_ENEMY_COUNT);
    }

    private void tick(double delta) {
        gameState.update(delta);
        framesThisSecond++;
        secondTimer += delta;
        if (secondTimer >= 1) {
            fps = framesThisSecond;
            framesThisSecond = 0;
            secondTimer -= 1;
        }
        hudLabel.setText(String.format("FPS: %d   Enemies: %d   Base HP: %d/%d   Wave %d/%d   Money: %d   %s",
                fps, gameState.getRenderables().size(), gameState.getBaseHp(), gameState.getMaxBaseHp(),
                gameState.getCurrentWave(), gameState.getTotalWaves(), gameState.getMoney(),
                gameState.getStatus()));
        draw();
    }

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.web("#1e2a3a"));
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        drawPath(g, gameState.getPath());

        for (Renderable r : gameState.getRenderables()) {
            Image sprite = ResourceLoader.getImage(ResourceLoader.spritePath(r.getSpriteKey()));
            // Small bob per frame until real sprite sheets arrive in phase 3.
            double bob = r.getAnimationFrame() % 2 == 0 ? 0 : -2;
            g.drawImage(sprite, r.getX() - SPRITE_SIZE / 2, r.getY() - SPRITE_SIZE / 2 + bob,
                    SPRITE_SIZE, SPRITE_SIZE);
        }
    }

    private void drawPath(GraphicsContext g, FakePath path) {
        g.setStroke(Color.web("#c2a878"));
        g.setLineWidth(40);
        double step = 8;
        double[] previous = path.pointAt(0);
        for (double d = step; d <= path.getLength() + step; d += step) {
            double[] point = path.pointAt(d);
            g.strokeLine(previous[0], previous[1], point[0], point[1]);
            previous = point;
        }
    }
}
