package animetd.gui;

import animetd.data.GachaPool;
import animetd.data.PlayerProfile;
import animetd.data.PullResult;
import animetd.entity.Rarity;
import animetd.entity.UnitType;
import animetd.sound.SoundManager;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.BlendMode;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Gacha summon screen supporting x1 (uses free pulls first, then 50 Gems) and x10
 * (450 Gems) pulls, featuring an interactive Magic Circle Drawing Ritual before revealing
 * pulled heroes.
 */
public class SummonScene extends BaseScene {

    private static final double REQUIRED_DRAW_DISTANCE = 1800.0;
    private static final double BURST_SECONDS = 0.85;

    private Label gemsLabel;
    private Label freePullsLabel;
    private Label feedbackLabel;
    private Button pullOneBtn;
    private Button pullTenBtn;

    // Interactive Magic Circle Drawing overlay
    private StackPane ritualOverlay;
    private Canvas ritualCanvas;
    private Button unleashBtn;
    private AnimationTimer ritualTimer;
    private List<PullResult> pendingResults;
    private Rarity highestPullRarity = Rarity.COMMON;
    private final List<double[]> drawnPoints = new ArrayList<>();
    private final List<RitualSpark> ritualSparks = new ArrayList<>();
    private double drawDistance;
    private boolean bursting;
    private double burstElapsed;
    private double circleAngle;
    private long ritualLastNanos;
    private double lastMouseX = -1;
    private double lastMouseY = -1;

    // Reveal overlay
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

        VBox centerBox = new VBox(20);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setPadding(new Insets(24));

        VBox bannerCard = new VBox(16);
        bannerCard.getStyleClass().add("panel-card");
        bannerCard.setMaxWidth(980);
        bannerCard.setPadding(new Insets(24, 30, 24, 30));
        bannerCard.setAlignment(Pos.CENTER);

        Label bannerTitle = new Label("CELESTIAL HERO BANNER");
        bannerTitle.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #ffe285;");

        HBox showcaseRow = new HBox(28);
        showcaseRow.setAlignment(Pos.CENTER);
        for (UnitType mythic : new UnitType[]{
                UnitType.SWORD_SAINT, UnitType.STAR_ARCHER, UnitType.VOID_SAGE, UnitType.GODDESS}) {
            showcaseRow.getChildren().add(createFeaturedHeroTile(mythic));
        }

        Label ratesLabel = new Label(String.format(
                "Rates: Common %.0f%% | Rare %.0f%% | Legendary %.0f%% | Mythic %.0f%%   (Duplicate refund: +%d Gems)",
                GachaPool.COMMON_RATE * 100, GachaPool.RARE_RATE * 100,
                GachaPool.LEGENDARY_RATE * 100, GachaPool.MYTHIC_RATE * 100,
                GachaPool.DUPLICATE_REFUND));
        ratesLabel.setStyle("-fx-text-fill: #cfd8ff; -fx-font-size: 14px; -fx-font-weight: bold;");

        bannerCard.getChildren().addAll(bannerTitle, showcaseRow, ratesLabel);

        pullOneBtn = new Button();
        pullOneBtn.getStyleClass().add("gold-button");
        pullOneBtn.setPrefWidth(260);
        attachButtonJuice(pullOneBtn);
        pullOneBtn.setOnAction(e -> doSinglePull());

        pullTenBtn = new Button("Summon x10  (" + GachaPool.TEN_PULL_COST + " Gems)");
        pullTenBtn.getStyleClass().add("gold-button");
        pullTenBtn.setPrefWidth(280);
        attachButtonJuice(pullTenBtn);
        pullTenBtn.setOnAction(e -> doTenPull());

        HBox btnRow = new HBox(24, pullOneBtn, pullTenBtn);
        btnRow.setAlignment(Pos.CENTER);

        feedbackLabel = new Label("");
        feedbackLabel.setStyle("-fx-text-fill: #ff9eb0; -fx-font-size: 14px; -fx-font-weight: bold;");

        centerBox.getChildren().addAll(bannerCard, btnRow, feedbackLabel);
        layout.setCenter(centerBox);

        getRoot().getChildren().add(layout);

        buildRitualOverlay();
        buildRevealOverlay();
        getRoot().getChildren().addAll(ritualOverlay, revealOverlay);
    }

    private void buildRitualOverlay() {
        ritualOverlay = new StackPane();
        ritualOverlay.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);
        ritualOverlay.setStyle("-fx-background-color: #070612;");
        ritualOverlay.setVisible(false);

        ritualCanvas = new Canvas(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);
        ritualCanvas.setOnMousePressed(e -> {
            if (!bursting) {
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                drawnPoints.add(new double[]{lastMouseX, lastMouseY, 1.0});
            }
        });
        ritualCanvas.setOnMouseDragged(e -> {
            if (bursting) {
                return;
            }
            double x = e.getX();
            double y = e.getY();
            if (lastMouseX >= 0) {
                double dist = Math.hypot(x - lastMouseX, y - lastMouseY);
                if (dist > 2) {
                    drawDistance += dist;
                    drawnPoints.add(new double[]{x, y, 0.0});
                    for (int i = 0; i < 3; i++) {
                        double ang = Math.random() * Math.PI * 2;
                        double spd = 40 + Math.random() * 110;
                        ritualSparks.add(new RitualSpark(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd));
                    }
                }
            }
            lastMouseX = x;
            lastMouseY = y;
            if (drawDistance >= REQUIRED_DRAW_DISTANCE && !unleashBtn.isVisible()) {
                unleashBtn.setVisible(true);
            }
        });
        ritualCanvas.setOnMouseReleased(e -> {
            lastMouseX = -1;
            lastMouseY = -1;
        });

        Button skipBtn = createActionButton("Skip >>", this::finishRitual);
        StackPane.setAlignment(skipBtn, Pos.TOP_RIGHT);
        StackPane.setMargin(skipBtn, new Insets(22, 26, 0, 0));

        unleashBtn = new Button("UNLEASH SUMMON!");
        unleashBtn.getStyleClass().add("gold-button");
        unleashBtn.setPrefWidth(260);
        attachButtonJuice(unleashBtn);
        unleashBtn.setVisible(false);
        unleashBtn.setOnAction(e -> {
            playClickSound();
            unleashBtn.setVisible(false);
            triggerBurst();
        });
        StackPane.setAlignment(unleashBtn, Pos.BOTTOM_CENTER);
        StackPane.setMargin(unleashBtn, new Insets(0, 0, 26, 0));

        ritualOverlay.getChildren().addAll(ritualCanvas, skipBtn, unleashBtn);

        ritualTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (ritualLastNanos == 0) {
                    ritualLastNanos = now;
                    return;
                }
                double dt = Math.min(0.05, (now - ritualLastNanos) / 1_000_000_000.0);
                ritualLastNanos = now;
                circleAngle += dt * (bursting ? 4.8 : 0.75);
                ritualSparks.removeIf(s -> {
                    s.age += dt;
                    s.x += s.vx * dt;
                    s.y += s.vy * dt;
                    return s.age >= s.life;
                });
                if (bursting) {
                    burstElapsed += dt;
                    if (burstElapsed >= BURST_SECONDS) {
                        finishRitual();
                        return;
                    }
                }
                renderRitual();
            }
        };
    }

    private void triggerBurst() {
        if (bursting) {
            return;
        }
        bursting = true;
        burstElapsed = 0;
        AppContext ctx = getContext();
        if (ctx != null) {
            boolean highTier = highestPullRarity.ordinal() >= Rarity.LEGENDARY.ordinal();
            ctx.getSoundManager().playSfx(highTier ? SoundManager.Sfx.SUMMON_MYTHIC : SoundManager.Sfx.SUMMON);
        }
    }

    private void renderRitual() {
        GraphicsContext gc = ritualCanvas.getGraphicsContext2D();
        double w = SceneManager.WINDOW_WIDTH;
        double h = SceneManager.WINDOW_HEIGHT;
        double cx = w / 2.0;
        double cy = h / 2.0;
        double charge = Math.min(1.0, drawDistance / REQUIRED_DRAW_DISTANCE);
        Color auraColor = bursting ? Color.web(rarityColorHex(highestPullRarity)) : Color.web("#78b8ff");

        gc.setGlobalBlendMode(BlendMode.SRC_OVER);
        gc.setFill(Color.web("#070614"));
        gc.fillRect(0, 0, w, h);

        // Rotating arcane magic circle
        gc.setGlobalBlendMode(BlendMode.ADD);
        double outerR = 215;
        double innerR = 165;
        gc.setStroke(Color.color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 0.45 + charge * 0.5));
        gc.setLineWidth(3.0);
        gc.strokeOval(cx - outerR, cy - outerR, outerR * 2, outerR * 2);
        gc.setLineWidth(2.0);
        gc.strokeOval(cx - innerR, cy - innerR, innerR * 2, innerR * 2);

        // 6-point rotating rune hexagram + 6 rune orbs lighting up as charge increases
        int litNodes = (int) Math.floor(charge * 6);
        double[] hx = new double[6];
        double[] hy = new double[6];
        for (int i = 0; i < 6; i++) {
            double ang = circleAngle + i * Math.PI / 3.0;
            hx[i] = cx + Math.cos(ang) * outerR;
            hy[i] = cy + Math.sin(ang) * outerR;
        }
        gc.setLineWidth(2.2);
        for (int i = 0; i < 6; i++) {
            int next = (i + 2) % 6;
            gc.strokeLine(hx[i], hy[i], hx[next], hy[next]);
        }
        for (int i = 0; i < 6; i++) {
            boolean lit = bursting || i < litNodes;
            gc.setFill(lit ? Color.WHITE : Color.color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 0.4));
            double r = lit ? 11 : 7;
            gc.fillOval(hx[i] - r, hy[i] - r, r * 2, r * 2);
        }

        // Player's glowing arcane brush strokes
        gc.setLineCap(StrokeLineCap.ROUND);
        for (int i = 1; i < drawnPoints.size(); i++) {
            double[] prev = drawnPoints.get(i - 1);
            double[] curr = drawnPoints.get(i);
            if (curr[2] > 0.5) {
                continue; // new stroke start
            }
            gc.setStroke(auraColor);
            gc.setLineWidth(10);
            gc.strokeLine(prev[0], prev[1], curr[0], curr[1]);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(3.5);
            gc.strokeLine(prev[0], prev[1], curr[0], curr[1]);
        }

        // Sparks following brush
        for (RitualSpark s : ritualSparks) {
            double a = Math.max(0, 1.0 - s.age / s.life);
            gc.setFill(Color.color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), a));
            gc.fillOval(s.x - 3, s.y - 3, 6, 6);
        }

        // Burst explosion when 100% charged
        if (bursting) {
            double p = Math.min(1.0, burstElapsed / BURST_SECONDS);
            double burstR = 80 + p * 740;
            gc.setStroke(auraColor);
            gc.setLineWidth(16 * (1.0 - p * 0.5));
            gc.strokeOval(cx - burstR, cy - burstR, burstR * 2, burstR * 2);
            for (int i = 0; i < 16; i++) {
                double ang = (i * Math.PI * 2 / 16.0) + p * 0.6;
                double len = 220 + p * 680;
                gc.setStroke(Color.color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 0.8 * (1.0 - p * 0.25)));
                gc.setLineWidth(7);
                gc.strokeLine(cx, cy, cx + Math.cos(ang) * len, cy + Math.sin(ang) * len);
            }
            double flash = Math.max(0, 1.0 - Math.abs(p - 0.5) * 2.2);
            gc.setFill(Color.color(1, 1, 1, flash * 0.85));
            gc.fillRect(0, 0, w, h);
        }

        gc.setGlobalBlendMode(BlendMode.SRC_OVER);

        // Prompt & Charge Gauge at bottom
        if (!bursting) {
            gc.setFill(Color.web("#ffe285"));
            gc.setFont(Font.font("Bahnschrift", FontWeight.BOLD, 22));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText(charge >= 1.0
                    ? "CIRCLE CHARGED! KEEP DRAWING OR CLICK UNLEASH SUMMON"
                    : "DRAW ON THE MAGIC CIRCLE TO CHARGE SUMMON", cx, 68);

            double barW = 360;
            double barH = 12;
            double bx = cx - barW / 2;
            double by = h - 92;
            gc.setFill(Color.rgb(24, 28, 52, 0.9));
            gc.fillRect(bx, by, barW, barH);
            gc.setFill(charge >= 1.0 ? Color.web("#ffe066") : auraColor);
            gc.fillRect(bx, by, barW * charge, barH);
            gc.setStroke(Color.web("#ffbe3b"));
            gc.setLineWidth(1.5);
            gc.strokeRect(bx, by, barW, barH);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Bahnschrift", FontWeight.BOLD, 14));
            gc.fillText("ARCANE CHARGE: " + Math.round(charge * 100) + "%", cx, by - 10);
        }
    }

    private void startRitual(List<PullResult> results) {
        this.pendingResults = results;
        this.highestPullRarity = Rarity.COMMON;
        for (PullResult r : results) {
            if (r.type().getRarity().ordinal() > highestPullRarity.ordinal()) {
                highestPullRarity = r.type().getRarity();
            }
        }
        drawnPoints.clear();
        ritualSparks.clear();
        drawDistance = 0;
        bursting = false;
        burstElapsed = 0;
        ritualLastNanos = 0;
        lastMouseX = -1;
        lastMouseY = -1;
        unleashBtn.setVisible(false);
        ritualOverlay.setVisible(true);
        ritualTimer.start();
    }

    private void finishRitual() {
        ritualTimer.stop();
        ritualOverlay.setVisible(false);
        if (!bursting) {
            AppContext ctx = getContext();
            if (ctx != null) {
                boolean highTier = highestPullRarity.ordinal() >= Rarity.LEGENDARY.ordinal();
                ctx.getSoundManager().playSfx(highTier ? SoundManager.Sfx.SUMMON_MYTHIC : SoundManager.Sfx.SUMMON);
            }
        }
        if (pendingResults != null) {
            List<PullResult> toShow = pendingResults;
            pendingResults = null;
            showReveal(toShow);
        }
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

    @Override
    public void onExit() {
        if (ritualTimer != null) {
            ritualTimer.stop();
        }
        if (ritualOverlay != null) {
            ritualOverlay.setVisible(false);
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
            feedbackLabel.setText("Not enough Gems! Clear stages or play Infinite Mode.");
            return;
        }
        feedbackLabel.setText("");
        PullResult result = pool.pull(profile);
        ctx.saveProfile();
        refreshHeader(ctx);
        startRitual(List.of(result));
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
        refreshHeader(ctx);
        startRitual(results);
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
            card.setScaleX(0.45);
            card.setScaleY(0.45);
            revealCardsPane.getChildren().add(card);

            Duration delay = Duration.millis(i * 85.0);
            FadeTransition fade = new FadeTransition(Duration.millis(250), card);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setDelay(delay);

            ScaleTransition scale = new ScaleTransition(Duration.millis(270), card);
            scale.setFromX(0.45);
            scale.setFromY(0.45);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.setDelay(delay);

            new ParallelTransition(fade, scale).play();
        }

        revealSummaryLabel.setText("New Heroes: " + newCount
                + (totalRefund > 0 ? "   |   Duplicate Refund: +" + totalRefund + " Gems" : ""));
        revealOverlay.setVisible(true);
    }

    private VBox createFeaturedHeroTile(UnitType type) {
        String color = rarityColorHex(type.getRarity());
        VBox box = new VBox(6);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setStyle("-fx-background-color: rgba(20, 18, 44, 0.90); -fx-background-radius: 3; "
                + "-fx-border-color: " + color + "; -fx-border-width: 2; -fx-border-radius: 3;");

        ImageView img = createUnitAvatar(type, 132, 6);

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
        card.setStyle("-fx-background-color: rgba(18, 16, 40, 0.96); -fx-background-radius: 3; "
                + "-fx-border-color: " + color + "; -fx-border-width: "
                + (rarity.ordinal() >= Rarity.LEGENDARY.ordinal() ? "3" : "2") + "; "
                + "-fx-border-radius: 3;");

        ImageView sprite = createUnitAvatar(type, 82, 6);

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

    private static final class RitualSpark {
        double x;
        double y;
        final double vx;
        final double vy;
        final double life = 0.45;
        double age;

        RitualSpark(double x, double y, double vx, double vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
        }
    }
}
