package animetd.gui;

import animetd.sound.SoundManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Pause menu overlay shown on top of {@link GameScene} when the stage is paused.
 * Offers Resume, Restart, Settings, and Main Menu actions.
 */
public final class PausePane extends StackPane {

    /**
     * Creates the pause overlay.
     *
     * @param context    shared app context for click sounds
     * @param onResume   callback to resume gameplay
     * @param onRestart  callback to restart the current stage
     * @param onSettings callback to open the settings overlay
     * @param onMainMenu callback to return to the main menu
     */
    public PausePane(AppContext context, Runnable onResume, Runnable onRestart,
                     Runnable onSettings, Runnable onMainMenu) {
        getStyleClass().add("overlay-backdrop");
        setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        VBox card = new VBox(14);
        card.getStyleClass().add("panel-card");
        card.setMaxWidth(380);
        card.setMaxHeight(380);
        card.setPadding(new Insets(28, 36, 28, 36));
        card.setAlignment(Pos.CENTER);

        Label title = new Label("PAUSED");
        title.getStyleClass().add("screen-title");

        Button resumeBtn = makeBtn("Resume", context, onResume);
        Button restartBtn = makeBtn("Restart Stage", context, onRestart);
        Button settingsBtn = makeBtn("Settings", context, onSettings);
        Button menuBtn = makeBtn("Main Menu", context, onMainMenu);

        card.getChildren().addAll(title, resumeBtn, restartBtn, settingsBtn, menuBtn);
        getChildren().add(card);
    }

    private static Button makeBtn(String text, AppContext context, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("menu-button");
        b.setOnAction(e -> {
            if (context != null) {
                context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            }
            if (action != null) {
                action.run();
            }
        });
        return b;
    }
}
