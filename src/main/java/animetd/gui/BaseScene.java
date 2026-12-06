package animetd.gui;

import animetd.util.ResourceLoader;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

/**
 * Parent class of every screen. It owns the root node of the screen, gives access to
 * the {@link SceneManager} for switching screens, and provides helpers shared by all
 * screens such as styled buttons with a click sound and a background image.
 *
 * <p>Subclasses override {@link #build()} to create their nodes once, and may override
 * {@link #onEnter()} and {@link #onExit()} to start and stop timers or music.</p>
 */
public abstract class BaseScene {

    /** Sound played by buttons created with {@link #createButton(String, Runnable)}. */
    public static final String CLICK_SOUND = "sounds/ui_click.wav";

    /** Volume of the button click sound. */
    public static final double CLICK_VOLUME = 0.6;

    private final SceneManager sceneManager;
    private final StackPane root;
    private boolean built;

    /**
     * Creates a screen bound to the given manager.
     *
     * @param sceneManager the manager that shows this screen
     */
    protected BaseScene(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
        this.root = new StackPane();
        root.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);
        root.getStyleClass().add("base-scene");
    }

    /**
     * Creates the nodes of this screen and adds them to {@link #getRoot()}. Called once,
     * the first time the screen is shown.
     */
    protected abstract void build();

    /**
     * Called every time this screen becomes visible. Does nothing by default.
     */
    public void onEnter() {
        // Default: nothing to start.
    }

    /**
     * Called every time this screen is replaced by another one. Does nothing by default.
     */
    public void onExit() {
        // Default: nothing to stop.
    }

    /**
     * Builds the screen if it has not been built yet.
     */
    final void ensureBuilt() {
        if (!built) {
            build();
            built = true;
        }
    }

    /**
     * Returns the root node that holds everything on this screen.
     *
     * @return the root pane
     */
    public StackPane getRoot() {
        return root;
    }

    /**
     * Returns the manager used to switch to other screens.
     *
     * @return the scene manager
     */
    protected SceneManager getSceneManager() {
        return sceneManager;
    }

    /**
     * Creates a menu button that plays the click sound and then runs the action.
     *
     * @param text   the button label
     * @param action what to do when the button is pressed
     * @return the new button
     */
    protected Button createButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("menu-button");
        button.setOnAction(event -> {
            ResourceLoader.playSound(CLICK_SOUND, CLICK_VOLUME);
            action.run();
        });
        return button;
    }

    /**
     * Puts a full-window background image behind everything else on this screen.
     *
     * @param imagePath a path relative to the asset root
     */
    protected void setBackgroundImage(String imagePath) {
        ImageView background = new ImageView(ResourceLoader.getImage(imagePath));
        background.setFitWidth(SceneManager.WINDOW_WIDTH);
        background.setFitHeight(SceneManager.WINDOW_HEIGHT);
        root.getChildren().add(0, background);
    }
}
