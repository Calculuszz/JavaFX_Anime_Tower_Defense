package animetd.gui;

import animetd.data.GachaPool;
import animetd.data.PlayerProfile;
import animetd.data.PullResult;
import animetd.entity.Rarity;
import animetd.entity.UnitType;
import animetd.sound.SoundManager;
import animetd.util.ResourceLoader;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;

/**
 * Gacha summon screen supporting x1 (uses free pulls first, then 50 Gems) and x10
 * (450 Gems) summons with rarity-colored reveal animations and automatic profile saving.
 */
public class SummonScene extends BaseScene {

    private Label gemsLabel;
    private Label freePullsLabel;
    private Label feedbackLabel;
    private Button pullOneBtn;
    private Button pullTenBtn;
    private StackPane revealOverlay;
    private FlowPane revealCardsPane;
    private Label revealSummaryLabel;

    /**
     * Creates the summon screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public SummonScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        setBackgroundImage(MainMenuScene.BACKGROUND);

        BorderPane layout = new BorderPane();
        layout.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        // Top bar
        Button backBtn = createActionButton("← Back", () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        Label title = new Label("SUMMON ALTAR");
        title.getStyleClass().add("screen-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        freePullsLabel = new Label();
        freePullsLabel.getStyleClass().add("badge-pill");
        gemsLabel = new Label();
        gemsLabel.getStyleClass().add("badge-pill");

        HBox topBar = new HBox(14, backBtn, title, spacer, freePullsLabel, gemsLabel);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        layout.setTop(topBar);

        // Center banner showcasing featured Mythic heroes
        VBox centerBox = new VBox(20);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setPadding(new Insets(24));

        VBox bannerCard = new VBox(16);
        bannerCard.getStyleClass().add("panel-card");
        bannerCard.setMaxWidth(980);
        bannerCard.setPadding(new Insets(24, 30, 24, 30));
        bannerCard.setAlignment(Pos.CENTER);

        Label bannerTitle = new Label("★ CELESTIAL HERO BANNER ★");
        bannerTitle.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #ffe285;");

        HBox showcaseRow = new HBox(28);
        showcaseRow.setAlignment(Pos.CENTER);
        for (UnitType mythic : new UnitType[]{
                UnitType.SWORD_SAINT, UnitType.STAR_ARCHER, UnitType.VOID_SAGE, UnitType.GODDESS}) {
            showcaseRow.getChildren().add(createFeaturedHeroTile(mythic));
        }

        // Drop rates bar
        Label ratesLabel = new Label(String.format(
                "Drop Rates:   Common %.0f%%   •   Rare %.0f%%   •   Legendary %.0f%%   •   Mythic %.0f%%   |   Duplicate Refund: +%d Gems",
                GachaPool.COMMON_RATE * 100, GachaPool.RARE_RATE * 100,
                GachaPool.LEGENDARY_RATE * 100, GachaPool.MYTHIC_RATE * 100,
                GachaPool.DUPLICATE_REFUND));
        ratesLabel.setStyle("-fx-text-fill: #cfd8ff; -fx-font-size: 14px; -fx-font-weight: bold;");

        bannerCard.getChildren().addAll(bannerTitle, showcaseRow, ratesLabel);

        // Summon buttons
        pullOneBtn = new Button();
        pullOneBtn.getStyleClass().add("gold-button");
        pullOneBtn.setPrefWidth(260);
        pullOneBtn.setOnAction(e -> doSinglePull());

        pullTenBtn = new Button("Summon x10  (" + GachaPool.TEN_PULL_COST + " Gems)");
        pullTenBtn.getStyleClass().add("gold-button");
        pullTenBtn.setPrefWidth(280);
        pullTenBtn.setOnAction(e -> doTenPull());

        HBox btnRow = new HBox(24, pullOneBtn, pullTenBtn);
        btnRow.setAlignment(Pos.CENTER);

        feedbackLabel = new Label("");
        feedbackLabel.setStyle("-fx-text-fill: #ff9eb0; -fx-font-size: 14px; -fx-font-weight: bold;");

        centerBox.getChildren().addAll(bannerCard, btnRow, feedbackLabel);
        layout.setCenter(centerBox);

        getRoot().getChildren().add(layout);

        // Reveal overlay
        buildRevealOverlay();
        getRoot().getChildren().add(revealOverlay);
    }

    private void buildRevealOverlay() {
        revealOverlay = new StackPane();
        revealOverlay.getStyleClass().add("overlay-backdrop");
        revealOverlay.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);
        revealOverlay.setVisible(false);

        VBox modal = new VBox(18);
        modal.getStyleClass().add("panel-card");
        modal.setMaxWidth(960);
        modal.setMaxHeight(560);
        modal.setPadding(new Insets(24, 28, 24, 28));
        modal.setAlignment(Pos.CENTER);

        Label header = new Label("SUMMON RESULTS");
        header.getStyleClass().add("screen-title");

        revealCardsPane = new FlowPane(16, 16);
        revealCardsPane.setAlignment(Pos.CENTER);
        revealCardsPane.setPrefWrapLength(880);

        revealSummaryLabel = new Label("");
        revealSummaryLabel.setStyle("-fx-text-fill: #ffe285; -fx-font-size: 15px; -fx-font-weight: bold;");

        Button collectBtn = createButton("Collect", () -> revealOverlay.setVisible(false));
        modal.getChildren().addAll(header, revealCardsPane, revealSummaryLabel, collectBtn);
        revealOverlay.getChildren().add(modal);
    }

    @Override
    public void onEnter() {
        AppContext ctx = getContext();
        if (ctx != null) {
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.MENU);
            feedbackLabel.setText("");
            refreshHeader(ctx);
        }
    }

    private void refreshHeader(AppContext ctx) {
        PlayerProfile profile = ctx.getProfile();
        GachaPool pool = ctx.getGachaPool();
        gemsLabel.setText("Gems: " + profile.getGems());
        freePullsLabel.setText("Free Pulls: " + profile.getFreePulls());
        freePullsLabel.setVisible(profile.getFreePulls() > 0);
        freePullsLabel.setManaged(profile.getFreePulls() > 0);

        if (profile.getFreePulls() > 0) {
            pullOneBtn.setText("Summon x1  (FREE!)");
        } else {
            pullOneBtn.setText("Summon x1  (" + GachaPool.PULL_COST + " Gems)");
        }
        pullOneBtn.setDisable(!pool.canPull(profile));
        pullTenBtn.setDisable(!pool.canPullTen(profile));
    }

    private void doSinglePull() {
        AppContext ctx = getContext();
        if (ctx == null) {
            return;
        }
        PlayerProfile profile = ctx.getProfile();
        GachaPool pool = ctx.getGachaPool();
        if (!pool.canPull(profile)) {
            feedbackLabel.setText("Not enough Gems! Clear stages to earn more Gems.");
            return;
        }
        feedbackLabel.setText("");
        PullResult result = pool.pull(profile);
        ctx.saveProfile();
        ctx.getSoundManager().playSfx(SoundManager.Sfx.SUMMON);
        refreshHeader(ctx);
        showReveal(List.of(result));
    }

    private void doTenPull() {
        AppContext ctx = getContext();
        if (ctx == null) {
            return;
        }
        PlayerProfile profile = ctx.getProfile();
        GachaPool pool = ctx.getGachaPool();
        if (!pool.canPullTen(profile)) {
            feedbackLabel.setText("Need " + GachaPool.TEN_PULL_COST + " Gems for a 10x Summon!");
            return;
        }
        feedbackLabel.setText("");
        List<PullResult> results = pool.pullTen(profile);
        ctx.saveProfile();
        ctx.getSoundManager().playSfx(SoundManager.Sfx.SUMMON);
        refreshHeader(ctx);
        showReveal(results);
    }

    private void showReveal(List<PullResult> results) {
        revealCardsPane.getChildren().clear();
        int newCount = 0;
        int totalRefund = 0;

        for (int i = 0; i < results.size(); i++) {
            PullResult r = results.get(i);
            if (r.duplicate()) {
                totalRefund += r.gemsRefunded();
            } else {
                newCount++;
            }
            VBox card = createResultCard(r);
            card.setOpacity(0);
            card.setScaleX(0.5);
            card.setScaleY(0.5);
            revealCardsPane.getChildren().add(card);

            Duration delay = Duration.millis(i * 90.0);
            FadeTransition fade = new FadeTransition(Duration.millis(260), card);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setDelay(delay);

            ScaleTransition scale = new ScaleTransition(Duration.millis(280), card);
            scale.setFromX(0.5);
            scale.setFromY(0.5);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.setDelay(delay);

            new ParallelTransition(fade, scale).play();
        }

        revealSummaryLabel.setText("New Units: " + newCount
                + (totalRefund > 0 ? "   |   Duplicate Refund: +" + totalRefund + " Gems" : ""));
        revealOverlay.setVisible(true);
    }

    private VBox createFeaturedHeroTile(UnitType type) {
        String color = rarityColorHex(type.getRarity());
        VBox box = new VBox(6);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setStyle("-fx-background-color: rgba(34, 24, 70, 0.85); -fx-background-radius: 12; "
                + "-fx-border-color: " + color + "; -fx-border-width: 2; -fx-border-radius: 12;");

        ImageView img = new ImageView(ResourceLoader.getImage(ResourceLoader.spritePath(type.getSpriteKey())));
        img.setFitWidth(96);
        img.setFitHeight(96);
        img.setPreserveRatio(true);

        Label name = new Label(type.getDisplayName());
        name.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");

        Label tag = new Label("MYTHIC " + type.getLine().name());
        tag.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        box.getChildren().addAll(img, name, tag);
        return box;
    }

    private VBox createResultCard(PullResult result) {
        UnitType type = result.type();
        Rarity rarity = type.getRarity();
        String color = rarityColorHex(rarity);

        VBox card = new VBox(5);
        card.setPrefWidth(156);
        card.setPrefHeight(168);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(10));
        card.setStyle("-fx-background-color: rgba(24, 20, 52, 0.96); -fx-background-radius: 12; "
                + "-fx-border-color: " + color + "; -fx-border-width: "
                + (rarity.ordinal() >= Rarity.LEGENDARY.ordinal() ? "3" : "2") + "; "
                + "-fx-border-radius: 12;");

        ImageView sprite = new ImageView(ResourceLoader.getImage(ResourceLoader.spritePath(type.getSpriteKey())));
        sprite.setFitWidth(74);
        sprite.setFitHeight(74);
        sprite.setPreserveRatio(true);

        Label name = new Label(type.getDisplayName());
        name.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13px;");

        Label rarityLabel = new Label(rarity.name());
        rarityLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label tag = new Label(result.duplicate() ? "+" + result.gemsRefunded() + " Gems (DUP)" : "NEW!");
        tag.setStyle("-fx-text-fill: " + (result.duplicate() ? "#ffd97d" : "#7effb2")
                + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        card.getChildren().addAll(sprite, name, rarityLabel, tag);
        return card;
    }
}
