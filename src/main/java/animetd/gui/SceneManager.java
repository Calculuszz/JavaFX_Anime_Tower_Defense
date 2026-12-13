package animetd.gui;

import javafx.animation.Interpolator;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.InputEvent;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Manages screens inside a 16:9 viewport that scales cleanly between 1280x720 windowed
 * mode and fullscreen mode ({@code F11}) without distorting layout or mouse coordinates.
 *
 * <p>Screen changes play a diagonal tactical shutter wipe transition.</p>
 */
public final class SceneManager {

    /** Logical width of the game viewport in pixels. */
    public static final int WINDOW_WIDTH = 1280;

    /** Logical height of the game viewport in pixels. */
    public static final int WINDOW_HEIGHT = 720;

    /** Stylesheet shared by every screen. */
    public static final String STYLESHEET = "/assets/styles/game.css";

    private final Stage stage;
    private final Scene scene;
    private final StackPane letterboxRoot;
    private final StackPane contentSlot;
    private final Pane transitionLayer;
    private final StackPane scaledViewport;
    private final Map<SceneId, Function<SceneManager, BaseScene>> factories = new EnumMap<>(SceneId.class);
    private final Map<SceneId, BaseScene> screens = new EnumMap<>(SceneId.class);
    private AppContext context;
    private BaseScene current;
    private SceneId currentId;
    private boolean transitioning;

    /**
     * Sets up the window with a 1280x720 logical viewport, fullscreen auto-scaling,
     * global {@code F11} shortcut, and tactical transition layer.
     *
     * @param stage the primary stage given by JavaFX
     */
    public SceneManager(Stage stage) {
        this.stage = stage;
        this.contentSlot = new StackPane();
        this.contentSlot.setPrefSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        this.contentSlot.setMinSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        this.contentSlot.setMaxSize(WINDOW_WIDTH, WINDOW_HEIGHT);

        this.transitionLayer = new Pane();
        this.transitionLayer.setPrefSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        this.transitionLayer.setMouseTransparent(true);
        this.transitionLayer.setClip(new Rectangle(WINDOW_WIDTH, WINDOW_HEIGHT));

        this.scaledViewport = new StackPane(contentSlot, transitionLayer);
        this.scaledViewport.setPrefSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        this.scaledViewport.setMinSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        this.scaledViewport.setMaxSize(WINDOW_WIDTH, WINDOW_HEIGHT);

        Group scaleWrapper = new Group(scaledViewport);
        this.letterboxRoot = new StackPane(scaleWrapper);
        this.letterboxRoot.setStyle("-fx-background-color: #06060d;");

        this.scene = new Scene(letterboxRoot, WINDOW_WIDTH, WINDOW_HEIGHT, Color.web("#06060d"));
        URL css = SceneManager.class.getResource(STYLESHEET);
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        } else {
            System.err.println("[SceneManager] stylesheet not found: " + STYLESHEET);
        }

        // Auto-scale 1280x720 logical viewport proportionally in fullscreen or resized windows
        scene.widthProperty().addListener((obs, o, n) -> updateViewportScale());
        scene.heightProperty().addListener((obs, o, n) -> updateViewportScale());

        // Ignore clicks and keys during the shutter wipe, so a second click cannot
        // start another screen change while the first one is still playing.
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, this::blockWhileTransitioning);
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, this::blockWhileTransitioning);
        scene.addEventFilter(MouseEvent.MOUSE_CLICKED, this::blockWhileTransitioning);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::blockWhileTransitioning);

        // Global F11 fullscreen toggle
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.F11) {
                toggleFullscreen();
                event.consume();
            }
        });

        stage.setScene(scene);
        stage.setResizable(true);
        stage.setMinWidth(960);
        stage.setMinHeight(540);
        // Esc is the in-game Pause key, so only F11 leaves fullscreen.
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.setFullScreenExitHint("Press F11 to exit fullscreen");
    }

    private void blockWhileTransitioning(InputEvent event) {
        if (transitioning) {
            event.consume();
        }
    }

    private void updateViewportScale() {
        double sw = scene.getWidth();
        double sh = scene.getHeight();
        if (sw <= 0 || sh <= 0) {
            return;
        }
        double scale = Math.min(sw / WINDOW_WIDTH, sh / WINDOW_HEIGHT);
        scaledViewport.setScaleX(scale);
        scaledViewport.setScaleY(scale);
    }

    /**
     * Toggles between fullscreen and 1280x720 windowed mode, saving the preference.
     */
    public void toggleFullscreen() {
        setFullscreen(!stage.isFullScreen());
    }

    /**
     * Switches fullscreen mode on or off and persists the setting.
     *
     * @param fullscreen {@code true} for fullscreen, {@code false} for windowed
     */
    public void setFullscreen(boolean fullscreen) {
        stage.setFullScreen(fullscreen);
        if (!fullscreen) {
            stage.setWidth(WINDOW_WIDTH + (stage.getWidth() - scene.getWidth()));
            stage.setHeight(WINDOW_HEIGHT + (stage.getHeight() - scene.getHeight()));
            stage.centerOnScreen();
        }
        if (context != null) {
            context.getSoundManager().getSettings().setFullscreen(fullscreen);
            context.getSoundManager().saveSettings();
        }
        updateViewportScale();
    }

    /**
     * Returns whether the window is currently in fullscreen mode.
     *
     * @return {@code true} if fullscreen
     */
    public boolean isFullscreen() {
        return stage.isFullScreen();
    }

    /**
     * Registers how to create a screen. The factory is called once, the first time the
     * screen is shown.
     *
     * @param id      the screen identifier
     * @param factory creates the screen, given this manager
     */
    public void register(SceneId id, Function<SceneManager, BaseScene> factory) {
        factories.put(id, factory);
    }

    /**
     * Replaces the current screen with the given one, playing a diagonal tactical shutter
     * wipe when transitioning between screens.
     *
     * @param id the screen to show
     * @throws IllegalStateException if no factory was registered for {@code id}
     */
    public void switchTo(SceneId id) {
        BaseScene next = resolveScreen(id);
        if (current == null || transitioning) {
            applyScreenImmediately(id, next);
            return;
        }
        playShutterTransition(id, next);
    }

    private BaseScene resolveScreen(SceneId id) {
        BaseScene next = screens.get(id);
        if (next == null) {
            Function<SceneManager, BaseScene> factory = factories.get(id);
            if (factory == null) {
                throw new IllegalStateException("no screen registered for " + id);
            }
            next = factory.apply(this);
            screens.put(id, next);
        }
        return next;
    }

    private void applyScreenImmediately(SceneId id, BaseScene next) {
        if (current != null) {
            current.onExit();
        }
        next.ensureBuilt();
        contentSlot.getChildren().setAll(next.getRoot());
        current = next;
        currentId = id;
        next.onEnter();
    }

    private void playShutterTransition(SceneId id, BaseScene next) {
        transitioning = true;
        double skew = 160;
        Polygon shutter = new Polygon(
                0, 0,
                WINDOW_WIDTH + skew, 0,
                WINDOW_WIDTH, WINDOW_HEIGHT,
                -skew, WINDOW_HEIGHT
        );
        shutter.setFill(Color.web("#0d0e1c"));
        shutter.setStroke(Color.web("#ffbe3b"));
        shutter.setStrokeWidth(6);
        shutter.setTranslateX(-(WINDOW_WIDTH + skew + 40));

        transitionLayer.getChildren().setAll(shutter);

        TranslateTransition sweepIn = new TranslateTransition(Duration.millis(170), shutter);
        sweepIn.setFromX(-(WINDOW_WIDTH + skew + 40));
        sweepIn.setToX(0);
        sweepIn.setInterpolator(Interpolator.EASE_IN);
        sweepIn.setOnFinished(e -> applyScreenImmediately(id, next));

        TranslateTransition sweepOut = new TranslateTransition(Duration.millis(190), shutter);
        sweepOut.setFromX(0);
        sweepOut.setToX(WINDOW_WIDTH + skew + 40);
        sweepOut.setInterpolator(Interpolator.EASE_OUT);

        SequentialTransition seq = new SequentialTransition(sweepIn, sweepOut);
        seq.setOnFinished(e -> {
            transitionLayer.getChildren().clear();
            transitioning = false;
        });
        seq.play();
    }

    /**
     * Returns the identifier of the screen being shown.
     *
     * @return the current screen, or {@code null} before the first switch
     */
    public SceneId getCurrentId() {
        return currentId;
    }

    /**
     * Returns the screen being shown.
     *
     * @return the current screen, or {@code null} before the first switch
     */
    public BaseScene getCurrentScene() {
        return current;
    }

    /**
     * Returns the window this manager draws into.
     *
     * @return the primary stage
     */
    public Stage getStage() {
        return stage;
    }

    /**
     * Attaches the shared application context so every screen can access profile and audio.
     *
     * @param context the shared app context
     */
    public void setContext(AppContext context) {
        this.context = context;
    }

    /**
     * Returns the shared application context, or {@code null} if none was set.
     *
     * @return the app context
     */
    public AppContext getContext() {
        return context;
    }
}
