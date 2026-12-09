package animetd.gui;

import animetd.entity.Rarity;
import animetd.entity.UnitType;
import animetd.sound.SoundManager;
import animetd.util.ResourceLoader;
import javafx.animation.ScaleTransition;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Parent class of every screen. It owns the root node of the screen, gives access to
 * the {@link SceneManager} for switching screens, and provides helpers shared by all
 * screens such as styled buttons with a click sound and a background image.
 *
 * <p>Subclasses override {@link #build()} to create their nodes once, and may override
 * {@link #onEnter()} and {@link #onExit()} to start and stop timers, refresh data, or
 * switch music.</p>
 */
public abstract class BaseScene {

    /** Sound played by buttons created with {@link #createButton(String, Runnable)}. */
    public static final String CLICK_SOUND = "sounds/ui_click.wav";

    /** Default volume used when no {@link SoundManager} is attached. */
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
     * Returns the shared application context attached to the scene manager, if any.
     *
     * @return the app context, or {@code null} in standalone tests
     */
    protected AppContext getContext() {
        return sceneManager.getContext();
    }

    /**
     * Plays a UI click sound respecting the current SFX volume setting.
     */
    protected void playClickSound() {
        AppContext ctx = getContext();
        if (ctx != null) {
            ctx.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
        } else {
            ResourceLoader.playSound(CLICK_SOUND, CLICK_VOLUME);
        }
    }

    /**
     * Attaches snappy tactile hover and press-bounce animations to any button or card.
     *
     * @param node the interactive node
     */
    public static void attachButtonJuice(Node node) {
        node.setOnMouseEntered(e -> animateScale(node, 1.04, 110));
        node.setOnMouseExited(e -> animateScale(node, 1.0, 110));
        node.setOnMousePressed(e -> animateScale(node, 0.94, 70));
        node.setOnMouseReleased(e -> animateScale(node, node.isHover() ? 1.04 : 1.0, 100));
    }

    private static void animateScale(Node node, double target, double millis) {
        ScaleTransition st = new ScaleTransition(Duration.millis(millis), node);
        st.setToX(target);
        st.setToY(target);
        st.play();
    }

    /**
     * Creates a primary menu button that plays the click sound and then runs the action.
     *
     * @param text   the button label
     * @param action what to do when the button is pressed
     * @return the new button
     */
    protected Button createButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("menu-button");
        attachButtonJuice(button);
        button.setOnAction(event -> {
            playClickSound();
            action.run();
        });
        return button;
    }

    /**
     * Creates a compact action button styled for headers, cards, or overlays.
     *
     * @param text   the button label
     * @param action what to do when the button is pressed
     * @return the new button
     */
    protected Button createActionButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("action-button");
        attachButtonJuice(button);
        button.setOnAction(event -> {
            playClickSound();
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

    /**
     * Loads a unit's high-resolution portrait if available, falling back to its sprite.
     *
     * @param type the unit type
     * @return the portrait or sprite image
     */
    protected static Image getUnitCardImage(UnitType type) {
        String portrait = "images/portrait/" + type.name().toLowerCase() + ".png";
        if (ResourceLoader.exists(portrait)) {
            return ResourceLoader.getImage(portrait);
        }
        return ResourceLoader.getImage(ResourceLoader.spritePath(type.getSpriteKey()));
    }

    /**
     * Creates a rounded-corner {@link ImageView} displaying a unit's portrait or sprite.
     *
     * @param type   the unit type
     * @param size   width and height in pixels
     * @param radius corner radius in pixels
     * @return the configured image view
     */
    protected static ImageView createUnitAvatar(UnitType type, double size, double radius) {
        ImageView view = new ImageView(getUnitCardImage(type));
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        Rectangle clip = new Rectangle(size, size);
        clip.setArcWidth(radius * 2);
        clip.setArcHeight(radius * 2);
        view.setClip(clip);
        return view;
    }

    /**
     * Returns the accent hex color associated with a gacha rarity.
     *
     * @param rarity the unit rarity
     * @return CSS hex color string
     */
    public static String rarityColorHex(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> "#9fb0c8";
            case RARE -> "#49b6ff";
            case LEGENDARY -> "#ffbe3b";
            case MYTHIC -> "#e45cff";
        };
    }
}
