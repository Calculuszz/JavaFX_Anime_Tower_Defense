package animetd.gui;

import animetd.data.PlayerProfile;
import animetd.data.StageId;
import animetd.sound.SoundManager;
import animetd.util.ResourceLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Stage selection screen showing all 8 sequential campaign stages in a scrollable strip,
 * plus an Infinite Mode launch bar on every unlocked battlefield.
 */
public class StageSelectScene extends BaseScene {

    private HBox cardsContainer;
    private Label gemsLabel;
    private Label bestInfiniteLabel;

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
        Label title = new Label("CAMPAIGN & INFINITE MODE");
        title.getStyleClass().add("screen-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        bestInfiniteLabel = new Label();
        bestInfiniteLabel.getStyleClass().add("badge-pill");
        gemsLabel = new Label();
        gemsLabel.getStyleClass().add("badge-pill");

        HBox topBar = new HBox(16, backBtn, title, spacer, bestInfiniteLabel, gemsLabel);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        layout.setTop(topBar);

        // Horizontal scrollable strip of all 8 stages
        cardsContainer = new HBox(20);
        cardsContainer.setAlignment(Pos.CENTER_LEFT);
        cardsContainer.setPadding(new Insets(26, 28, 20, 28));

        ScrollPane scroll = new ScrollPane(cardsContainer);
        scroll.setFitToHeight(true);
        scroll.setPannable(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        layout.setCenter(scroll);

        // Footer hint
        Label hint = new Label("Clear each stage to unlock the next. Every unlocked map also supports Infinite Mode for endless waves and Gem farming.");
        hint.getStyleClass().add("subtitle-label");
        HBox footer = new HBox(hint);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(0, 0, 18, 0));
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
        bestInfiniteLabel.setText("Best Infinite: Wave " + profile.getBestInfiniteWave());
        cardsContainer.getChildren().clear();

        for (StageId stage : StageId.values()) {
            cardsContainer.getChildren().add(createStageCard(ctx, profile, stage));
        }
    }

    private VBox createStageCard(AppContext ctx, PlayerProfile profile, StageId stage) {
        boolean unlocked = profile.isUnlocked(stage);
        boolean cleared = profile.isCleared(stage);
        int stars = profile.getBestStars(stage);

        VBox card = new VBox(10);
        card.getStyleClass().add("panel-card");
        card.setPrefWidth(300);
        card.setMinWidth(300);
        card.setPrefHeight(480);
        card.setPadding(new Insets(14));
        card.setAlignment(Pos.TOP_CENTER);
        if (!unlocked) {
            card.setOpacity(0.55);
        }

        ImageView preview = new ImageView(ResourceLoader.getImage(stageBackgroundPath(stage)));
        preview.setFitWidth(270);
        preview.setFitHeight(128);
        preview.setPreserveRatio(false);

        Label numLabel = new Label("STAGE " + stage.getNumber());
        numLabel.setStyle("-fx-text-fill: #8bb8ff; -fx-font-size: 12px; -fx-font-weight: bold;");

        Label nameLabel = new Label(stage.getName());
        nameLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label descLabel = new Label(stageDescription(stage));
        descLabel.setStyle("-fx-text-fill: #cfd6f2; -fx-font-size: 12.5px;");
        descLabel.setWrapText(true);
        descLabel.setAlignment(Pos.CENTER);

        Label statusBadge = new Label(cleared ? "CLEARED" : (unlocked ? "UNLOCKED" : "LOCKED"));
        String badgeBg = cleared ? "#1f7a4c" : (unlocked ? "#334ea8" : "#434659");
        statusBadge.setStyle("-fx-background-color: " + badgeBg + "; -fx-text-fill: white; "
                + "-fx-font-weight: bold; -fx-padding: 3 14;");

        StringBuilder starStr = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            starStr.append(i < stars ? "★" : "☆");
        }
        Label starsLabel = new Label(starStr.toString());
        starsLabel.setStyle("-fx-font-size: 26px; -fx-text-fill: " + (stars > 0 ? "#ffd94a" : "#5e6480") + ";");

        int nextReward = cleared
                ? (int) Math.round(stage.getGemReward() * PlayerProfile.REPLAY_REWARD_RATE)
                : stage.getGemReward();
        Label rewardLabel = new Label((cleared ? "Replay: +" : "First Clear: +") + nextReward + " Gems");
        rewardLabel.setStyle("-fx-text-fill: #ffe285; -fx-font-size: 13px; -fx-font-weight: bold;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button playBtn = new Button(unlocked ? "PLAY CAMPAIGN" : "LOCKED");
        playBtn.getStyleClass().add(unlocked ? "gold-button" : "action-button");
        playBtn.setPrefWidth(230);
        playBtn.setDisable(!unlocked);
        if (unlocked) {
            attachButtonJuice(playBtn);
        }
        playBtn.setOnAction(e -> {
            playClickSound();
            ctx.setSelectedStage(stage);
            ctx.setInfiniteMode(false);
            getSceneManager().switchTo(SceneId.GAME);
        });

        Button infBtn = new Button(unlocked ? "INFINITE MODE (∞)" : "LOCKED");
        infBtn.getStyleClass().add("action-button");
        infBtn.setPrefWidth(230);
        infBtn.setDisable(!unlocked);
        if (unlocked) {
            attachButtonJuice(infBtn);
        }
        infBtn.setOnAction(e -> {
            playClickSound();
            ctx.setSelectedStage(stage);
            ctx.setInfiniteMode(true);
            getSceneManager().switchTo(SceneId.GAME);
        });

        card.getChildren().addAll(preview, numLabel, nameLabel, descLabel, statusBadge,
                starsLabel, rewardLabel, spacer, playBtn, infBtn);
        return card;
    }

    /**
     * Returns the illustrated background image asset path for a stage.
     *
     * @param stage the stage id
     * @return image path relative to the asset root
     */
    public static String stageBackgroundPath(StageId stage) {
        return switch (stage) {
            case STAGE_1 -> "images/stage_forest.png";
            case STAGE_2 -> "images/stage_sakura.png";
            case STAGE_3 -> "images/stage_valley.png";
            case STAGE_4 -> "images/stage_ruins.png";
            case STAGE_5 -> "images/stage_frozen.png";
            case STAGE_6 -> "images/stage_sky.png";
            case STAGE_7 -> "images/stage_magma.png";
            case STAGE_8 -> "images/stage_demon.png";
        };
    }

    /**
     * Returns the transparent foreground overlay image path drawn on top of enemies and units.
     *
     * @param stage the stage id
     * @return foreground image path relative to the asset root
     */
    public static String stageForegroundPath(StageId stage) {
        return switch (stage) {
            case STAGE_1 -> "images/stage_forest_fg.png";
            case STAGE_2 -> "images/stage_sakura_fg.png";
            case STAGE_3 -> "images/stage_valley_fg.png";
            case STAGE_4 -> "images/stage_ruins_fg.png";
            case STAGE_5 -> "images/stage_frozen_fg.png";
            case STAGE_6 -> "images/stage_sky_fg.png";
            case STAGE_7 -> "images/stage_magma_fg.png";
            case STAGE_8 -> "images/stage_demon_fg.png";
        };
    }

    private static String stageDescription(StageId stage) {
        return switch (stage) {
            case STAGE_1 -> "1 road, 10 waves, Boss at Wave 10";
            case STAGE_2 -> "1 sharp road, fast rush and air wave";
            case STAGE_3 -> "2 roads, twin flanks across canyon";
            case STAGE_4 -> "2 crossing roads, shield and healer packs";
            case STAGE_5 -> "2 parallel frozen lanes, heavy armor";
            case STAGE_6 -> "3 sky lanes, heavy aerial assault";
            case STAGE_7 -> "3 magma lanes, splitters and twin bosses";
            case STAGE_8 -> "3 demon lanes, triple bosses at Wave 10";
        };
    }
}
