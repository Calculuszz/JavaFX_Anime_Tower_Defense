package animetd.gui;

import animetd.data.StageId;
import animetd.sound.SoundManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Victory / Defeat summary overlay shown at the end of a stage.
 * Displays stars earned, waves cleared, base HP, gems rewarded, and navigation buttons.
 */
public final class ResultPane extends StackPane {

    private final Label titleLabel;
    private final Label starsLabel;
    private final Label stageLabel;
    private final Label waveLabel;
    private final Label hpLabel;
    private final Label gemsLabel;
    private final Button nextStageBtn;

    /**
     * Creates the end-of-stage result overlay.
     *
     * @param context       shared app context for click sounds
     * @param onReplay      callback to replay the current stage
     * @param onNextStage   callback to advance to the next stage
     * @param onStageSelect callback to return to stage select
     * @param onMainMenu    callback to return to the main menu
     */
    public ResultPane(AppContext context, Runnable onReplay, Runnable onNextStage,
                      Runnable onStageSelect, Runnable onMainMenu) {
        getStyleClass().add("overlay-backdrop");
        setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        VBox card = new VBox(14);
        card.getStyleClass().add("panel-card");
        card.setMaxWidth(500);
        card.setMaxHeight(460);
        card.setPadding(new Insets(28, 36, 28, 36));
        card.setAlignment(Pos.CENTER);

        titleLabel = new Label("VICTORY!");
        titleLabel.setStyle("-fx-font-size: 42px; -fx-font-weight: bold; -fx-text-fill: #ffe066;");

        starsLabel = new Label("★★★");
        starsLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: #ffd94a;");

        stageLabel = new Label();
        stageLabel.getStyleClass().add("section-title");

        waveLabel = new Label();
        waveLabel.getStyleClass().add("hud-label");

        hpLabel = new Label();
        hpLabel.getStyleClass().add("hud-label");

        gemsLabel = new Label();
        gemsLabel.getStyleClass().add("badge-pill");

        Button replayBtn = makeBtn("Replay", "action-button", context, onReplay);
        nextStageBtn = makeBtn("Next Stage →", "gold-button", context, onNextStage);
        Button stagesBtn = makeBtn("Stages", "action-button", context, onStageSelect);
        Button menuBtn = makeBtn("Main Menu", "action-button", context, onMainMenu);

        HBox row1 = new HBox(14, replayBtn, nextStageBtn);
        row1.setAlignment(Pos.CENTER);

        HBox row2 = new HBox(14, stagesBtn, menuBtn);
        row2.setAlignment(Pos.CENTER);

        card.getChildren().addAll(titleLabel, starsLabel, stageLabel, waveLabel, hpLabel,
                gemsLabel, row1, row2);
        getChildren().add(card);
    }

    /**
     * Populates the overlay with the outcome of a finished stage.
     *
     * @param won        {@code true} if the player won
     * @param stage      the stage that was played
     * @param wave       the wave reached
     * @param totalWaves total waves in the stage
     * @param baseHp     remaining base HP
     * @param maxBaseHp  maximum base HP
     * @param stars      stars earned (0 to 3)
     * @param gemsEarned gems awarded for this run
     */
    public void showResult(boolean won, StageId stage, int wave, int totalWaves,
                           int baseHp, int maxBaseHp, int stars, int gemsEarned) {
        if (won) {
            titleLabel.setText("VICTORY!");
            titleLabel.setStyle("-fx-font-size: 42px; -fx-font-weight: bold; -fx-text-fill: #ffe066;");
        } else {
            titleLabel.setText("DEFEAT");
            titleLabel.setStyle("-fx-font-size: 42px; -fx-font-weight: bold; -fx-text-fill: #ff6b81;");
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            sb.append(i < stars ? "★" : "☆");
        }
        starsLabel.setText(sb.toString());
        starsLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: " + (won ? "#ffd94a" : "#666b85") + ";");

        stageLabel.setText("Stage " + stage.getNumber() + ": " + stage.getName());
        waveLabel.setText("Waves Cleared: " + wave + " / " + totalWaves);
        hpLabel.setText("Base HP: " + baseHp + " / " + maxBaseHp);
        gemsLabel.setText(won ? ("Reward: +" + gemsEarned + " Gems") : "No Gems earned — try upgrading your heroes!");

        boolean hasNext = won && stage.next() != null;
        nextStageBtn.setVisible(hasNext);
        nextStageBtn.setManaged(hasNext);
        setVisible(true);
    }

    /**
     * Populates the overlay with the outcome of a finished Infinite Mode run.
     *
     * @param stage        the stage map played
     * @param wavesCleared total waves cleared
     * @param bestWave     all-time best wave record
     * @param gemsEarned   gems awarded for this run
     */
    public void showInfiniteResult(StageId stage, int wavesCleared, int bestWave, int gemsEarned) {
        titleLabel.setText("ENDLESS COMPLETE");
        titleLabel.setStyle("-fx-font-size: 38px; -fx-font-weight: bold; -fx-text-fill: #7ae8ff;");
        starsLabel.setText("WAVE " + wavesCleared);
        starsLabel.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: #ffe066;");
        stageLabel.setText("Infinite Mode - " + stage.getName());
        waveLabel.setText("Waves Cleared: " + wavesCleared);
        hpLabel.setText("Best Record: Wave " + bestWave);
        gemsLabel.setText("Reward: +" + gemsEarned + " Gems");
        nextStageBtn.setVisible(false);
        nextStageBtn.setManaged(false);
        setVisible(true);
    }

    private static Button makeBtn(String text, String styleClass, AppContext context, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add(styleClass);
        b.setPrefWidth(175);
        BaseScene.attachButtonJuice(b);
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
