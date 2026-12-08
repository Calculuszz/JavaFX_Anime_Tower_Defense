package animetd.gui;

import animetd.data.PlayerProfile;
import animetd.data.StageId;
import animetd.sound.SoundManager;
import animetd.util.ResourceLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Stage selection screen showing the 3 sequential stages with lock status, star ratings,
 * gem rewards, and stage theme previews.
 */
public class StageSelectScene extends BaseScene {

    private HBox cardsContainer;
    private Label gemsLabel;

    /**
     * Creates the stage selection screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public StageSelectScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        setBackgroundImage(MainMenuScene.BACKGROUND);

        BorderPane layout = new BorderPane();
        layout.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        // Top bar
        Button backBtn = createActionButton("← Back", () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        Label title = new Label("SELECT STAGE");
        title.getStyleClass().add("screen-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        gemsLabel = new Label();
        gemsLabel.getStyleClass().add("badge-pill");

        HBox topBar = new HBox(18, backBtn, title, spacer, gemsLabel);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        layout.setTop(topBar);

        // Center stage cards
        cardsContainer = new HBox(28);
        cardsContainer.setAlignment(Pos.CENTER);
        cardsContainer.setPadding(new Insets(30));
        layout.setCenter(cardsContainer);

        // Footer hint
        Label hint = new Label("Clear a stage to unlock the next. First clear awards full Gems; replays award 20%.");
        hint.getStyleClass().add("subtitle-label");
        HBox footer = new HBox(hint);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(0, 0, 24, 0));
        layout.setBottom(footer);

        getRoot().getChildren().add(layout);
    }

    @Override
    public void onEnter() {
        AppContext ctx = getContext();
        if (ctx != null) {
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.MENU);
            refreshCards(ctx);
        }
    }

    private void refreshCards(AppContext ctx) {
        PlayerProfile profile = ctx.getProfile();
        gemsLabel.setText("Gems: " + profile.getGems());
        cardsContainer.getChildren().clear();

        for (StageId stage : StageId.values()) {
            cardsContainer.getChildren().add(createStageCard(ctx, profile, stage));
        }
    }

    private VBox createStageCard(AppContext ctx, PlayerProfile profile, StageId stage) {
        boolean unlocked = profile.isUnlocked(stage);
        boolean cleared = profile.isCleared(stage);
        int stars = profile.getBestStars(stage);

        VBox card = new VBox(12);
        card.getStyleClass().add("panel-card");
        card.setPrefWidth(360);
        card.setPrefHeight(460);
        card.setPadding(new Insets(18));
        card.setAlignment(Pos.TOP_CENTER);
        if (!unlocked) {
            card.setOpacity(0.58);
        }

        // Stage preview banner
        ImageView preview = new ImageView(ResourceLoader.getImage(stageBackgroundPath(stage)));
        preview.setFitWidth(320);
        preview.setFitHeight(145);
        preview.setPreserveRatio(false);

        Label numLabel = new Label("STAGE " + stage.getNumber());
        numLabel.setStyle("-fx-text-fill: #9fb0ff; -fx-font-size: 13px; -fx-font-weight: bold;");

        Label nameLabel = new Label(stage.getName());
        nameLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 24px; -fx-font-weight: bold;");

        Label descLabel = new Label(stageDescription(stage));
        descLabel.setStyle("-fx-text-fill: #cfd6f2; -fx-font-size: 13px;");
        descLabel.setWrapText(true);
        descLabel.setAlignment(Pos.CENTER);

        // Status badge
        Label statusBadge = new Label(cleared ? "CLEARED" : (unlocked ? "UNLOCKED" : "LOCKED"));
        String badgeBg = cleared ? "#1f7a4c" : (unlocked ? "#3b52b5" : "#4a475e");
        statusBadge.setStyle("-fx-background-color: " + badgeBg + "; -fx-text-fill: white; "
                + "-fx-font-weight: bold; -fx-padding: 4 14; -fx-background-radius: 12;");

        // Stars display
        StringBuilder starStr = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            starStr.append(i < stars ? "★" : "☆");
        }
        Label starsLabel = new Label(starStr.toString());
        starsLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: " + (stars > 0 ? "#ffd94a" : "#666b85") + ";");

        int nextReward = cleared
                ? (int) Math.round(stage.getGemReward() * PlayerProfile.REPLAY_REWARD_RATE)
                : stage.getGemReward();
        Label rewardLabel = new Label((cleared ? "Replay Reward: +" : "First Clear: +") + nextReward + " Gems");
        rewardLabel.setStyle("-fx-text-fill: #ffe285; -fx-font-size: 14px; -fx-font-weight: bold;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button playBtn = new Button(unlocked ? "PLAY STAGE" : "LOCKED");
        playBtn.getStyleClass().add(unlocked ? "gold-button" : "action-button");
        playBtn.setPrefWidth(220);
        playBtn.setDisable(!unlocked);
        playBtn.setOnAction(e -> {
            playClickSound();
            ctx.setSelectedStage(stage);
            getSceneManager().switchTo(SceneId.GAME);
        });

        card.getChildren().addAll(preview, numLabel, nameLabel, descLabel, statusBadge, starsLabel,
                rewardLabel, spacer, playBtn);
        return card;
    }

    /**
     * Returns the background image asset path for a stage.
     *
     * @param stage the stage id
     * @return image path relative to the asset root
     */
    public static String stageBackgroundPath(StageId stage) {
        return switch (stage) {
            case STAGE_1 -> "images/stage_forest.png";
            case STAGE_2 -> "images/stage_valley.png";
            case STAGE_3 -> "images/stage_demon.png";
        };
    }

    private static String stageDescription(StageId stage) {
        return switch (stage) {
            case STAGE_1 -> "1 winding road • 10 waves • Boss on Wave 10";
            case STAGE_2 -> "2 converging roads • 10 waves • High-speed flanks";
            case STAGE_3 -> "3 demon roads • 10 waves • Twin Bosses on Wave 10";
        };
    }
}
