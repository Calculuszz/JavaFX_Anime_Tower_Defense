package animetd.gui;

import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Shows one screen at a time inside a single fixed-size window. Screens are created
 * lazily the first time they are shown and then reused, so their state survives
 * switching back and forth.
 */
public class SceneManager {

    /** Width of the game window in pixels. */
    public static final int WINDOW_WIDTH = 1280;

    /** Height of the game window in pixels. */
    public static final int WINDOW_HEIGHT = 720;

    /** Stylesheet shared by every screen. */
    public static final String STYLESHEET = "/assets/styles/game.css";

    private final Stage stage;
    private final Scene scene;
    private final Map<SceneId, Function<SceneManager, BaseScene>> factories = new EnumMap<>(SceneId.class);
    private final Map<SceneId, BaseScene> screens = new EnumMap<>(SceneId.class);
    private AppContext context;
    private BaseScene current;
    private SceneId currentId;

    /**
     * Sets up the window: fixed 1280x720 size and not resizable.
     *
     * @param stage the primary stage given by JavaFX
     */
    public SceneManager(Stage stage) {
        this.stage = stage;
        this.scene = new Scene(new javafx.scene.layout.Pane(), WINDOW_WIDTH, WINDOW_HEIGHT);
        URL css = SceneManager.class.getResource(STYLESHEET);
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        } else {
            System.err.println("[SceneManager] stylesheet not found: " + STYLESHEET);
        }
        stage.setScene(scene);
        stage.setResizable(false);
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
     * Replaces the current screen with the given one.
     *
     * @param id the screen to show
     * @throws IllegalStateException if no factory was registered for {@code id}
     */
    public void switchTo(SceneId id) {
        BaseScene next = screens.get(id);
        if (next == null) {
            Function<SceneManager, BaseScene> factory = factories.get(id);
            if (factory == null) {
                throw new IllegalStateException("no screen registered for " + id);
            }
            next = factory.apply(this);
            screens.put(id, next);
        }
        if (current != null) {
            current.onExit();
        }
        next.ensureBuilt();
        scene.setRoot(next.getRoot());
        current = next;
        currentId = id;
        next.onEnter();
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
