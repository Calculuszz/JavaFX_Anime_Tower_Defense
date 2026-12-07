package animetd.gui;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Placeholder title screen. In phase 4 it gets the real menu (stage select, summon,
 * team, settings); for now it proves that screens can be switched.
 */
public class MainMenuScene extends BaseScene {

    /** Title shown at the top of the screen. */
    public static final String GAME_TITLE = "Anime Tower Defense";

    /**
     * Creates the title screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public MainMenuScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        setBackgroundImage("images/menu_background.png");

        Label title = new Label(GAME_TITLE);
        title.getStyleClass().add("title-label");

        VBox menu = new VBox(16,
                title,
                createButton("Resource test", () -> getSceneManager().switchTo(SceneId.RESOURCE_TEST)),
                createButton("Quit", Platform::exit));
        menu.setAlignment(Pos.CENTER);
        getRoot().getChildren().add(menu);
    }
}
