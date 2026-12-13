package animetd.gui;

import animetd.data.PlayerProfile;
import animetd.data.StageData;
import animetd.data.StageId;
import animetd.data.ZoneType;
import animetd.entity.Archer;
import animetd.entity.BossEnemy;
import animetd.entity.Enemy;
import animetd.entity.Mage;
import animetd.entity.Projectile;
import animetd.entity.ShieldEnemy;
import animetd.entity.Support;
import animetd.entity.Swordsman;
import animetd.entity.Unit;
import animetd.entity.UnitLine;
import animetd.entity.UnitPath;
import animetd.entity.UnitType;
import animetd.entity.effect.BurnEffect;
import animetd.entity.effect.SlowEffect;
import animetd.entity.effect.StatusEffect;
import animetd.entity.effect.StunEffect;
import animetd.logic.GameState;
import animetd.logic.GameStatus;
import animetd.logic.GridMap;
import animetd.logic.InfiniteWaveGenerator;
import animetd.logic.PlaceResult;
import animetd.sound.SoundManager;
import animetd.util.Constants;
import animetd.util.ResourceLoader;
import animetd.util.SpriteAnimation;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlendMode;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Interactive tower defense gameplay screen connected directly to {@link GameState}.
 *
 * <p>Features a 60 FPS {@link AnimationTimer} loop with delta time, illustrated 3-stage
 * maps with separate overhead foreground layers, multi-frame {@link SpriteAnimation}
 * playback, an Arknights-style bottom-right operator deployment dock, additive combat VFX
 * (slash arcs, piercing beams, magic rune explosions, golden blessing pillars, arrow
 * trails), a particle system, hit flash, screen shake, Boss HP bar, and overlays.</p>
 */
public class GameScene extends BaseScene {

    private static final double MAX_DT_SECONDS = 0.05;
    private static final double TOAST_DURATION_SECONDS = 2.0;

    private StageId currentStageId = StageId.STAGE_1;
    private StageData currentStageData;
    private GameState gameState;
    private Image mapBackground;
    /** Brightness (0 dark to 1 bright) of the map picture under each tile, row first. */
    private double[][] tileBrightness = new double[Constants.MAP_ROWS][Constants.MAP_COLS];

    // Rendering & loop
    private Canvas canvas;
    private AnimationTimer loop;
    private long lastNanos;
    private double elapsedTime;
    private int fpsFrames;
    private long fpsWindowStart;
    private int currentFps;

    // Camera screen shake
    private double shakeTimer;
    private double shakeDuration;
    private double shakeIntensity;

    // Selection & interaction state
    private UnitType placingType;
    private Unit selectedUnit;
    private int hoverCol = -1;
    private int hoverRow = -1;
    private boolean resultShown;
    private boolean bossMusicActive;
    private int lastAnnouncedWave;
    private String bannerText;
    private Color bannerColor = Color.web("#ffe285");
    private double bannerTimer;
    private double bannerDuration = 1.6;

    // Per-entity animators, hit flash, drop-in bounce, & combat VFX
    private final Map<Unit, SpriteAnimation> unitAnims = new IdentityHashMap<>();
    private final Map<Unit, Double> unitDropBounce = new IdentityHashMap<>();
    private final Map<Enemy, SpriteAnimation> enemyAnims = new IdentityHashMap<>();
    private final Map<Enemy, Integer> lastEnemyHp = new IdentityHashMap<>();
    private final Map<Enemy, Double> enemyHitFlash = new IdentityHashMap<>();
    private final Map<Unit, Boolean> lastUnitCanAttack = new IdentityHashMap<>();
    private final Map<Unit, Boolean> lastUnitSkillReady = new IdentityHashMap<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<RingEffect> ringEffects = new ArrayList<>();
    private final List<SlashEffect> slashEffects = new ArrayList<>();
    private final List<BeamEffect> beamEffects = new ArrayList<>();
    private final List<PillarEffect> pillarEffects = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private double ambientSpawnTimer;
    private double statusParticleTimer;

    // Top HUD controls
    private Label stageTitleLabel;
    private Label hpLabel;
    private Label moneyLabel;
    private Label waveLabel;
    private Label fpsLabel;
    private Button nextWaveBtn;
    private Button speedBtn;
    private Label toastLabel;
    private double toastTimer;

    // Bottom HUD controls
    private HBox unitCardsBox;
    private Label dpCounterLabel;
    private final List<StackPane> unitCardNodes = new ArrayList<>();
    private final List<Label> unitCostLabels = new ArrayList<>();
    /** "placed/limit" counter on each unit card, e.g. "2/3". */
    private final List<Label> unitLimitLabels = new ArrayList<>();
    private VBox inspectorBox;
    private Label inspectorTitle;
    private Label inspectorStats;
    private Label inspectorSkill;
    private Button upgradeBtn;
    private HBox pathBox;
    private Button targetBtn;
    private Button sellBtn;
    private Label hintLabel;

    // Overlays
    private PausePane pausePane;
    private SettingsPane settingsPane;
    private ResultPane resultPane;

    /**
     * Creates the gameplay screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public GameScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        BorderPane mainLayout = new BorderPane();
        mainLayout.setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        canvas = new Canvas(Constants.MAP_WIDTH, Constants.MAP_HEIGHT);
        setupCanvasInput();

        HBox topOverlay = buildTopOverlay();
        toastLabel = new Label("");
        toastLabel.getStyleClass().add("toast-label");
        toastLabel.setVisible(false);
        toastLabel.setMouseTransparent(true);
        StackPane.setAlignment(toastLabel, Pos.TOP_CENTER);
        StackPane.setMargin(toastLabel, new Insets(54, 0, 0, 0));

        StackPane.setAlignment(topOverlay, Pos.TOP_CENTER);
        StackPane mapStack = new StackPane(canvas, topOverlay, toastLabel);
        mapStack.setPrefSize(Constants.MAP_WIDTH, Constants.MAP_HEIGHT);
        mainLayout.setCenter(mapStack);

        HBox hudBar = buildBottomHud();
        mainLayout.setBottom(hudBar);

        getRoot().getChildren().add(mainLayout);

        AppContext ctx = getContext();
        pausePane = new PausePane(
                ctx,
                this::resumeGame,
                this::restartStage,
                this::openSettingsFromPause,
                () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        pausePane.setVisible(false);

        settingsPane = new SettingsPane(ctx, getSceneManager(), this::closeSettingsToPause, null);
        settingsPane.setVisible(false);

        resultPane = new ResultPane(
                ctx,
                this::restartStage,
                this::startNextStage,
                () -> getSceneManager().switchTo(SceneId.STAGE_SELECT),
                () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        resultPane.setVisible(false);

        getRoot().getChildren().addAll(pausePane, settingsPane, resultPane);

        getRoot().setFocusTraversable(true);
        // An event filter runs before the focused button sees the key, so one press
        // gives one command (a focused "Next Wave" button no longer also fires on Space).
        getRoot().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (isGameShortcut(event.getCode())) {
                handleKeyPress(event.getCode());
                event.consume();
            }
        });

        loop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                tick(now);
            }
        };
    }

    private HBox buildTopOverlay() {
        stageTitleLabel = new Label("Stage 1");
        stageTitleLabel.setStyle("-fx-text-fill: #ffe285; -fx-font-weight: bold; -fx-font-size: 15px;");

        hpLabel = new Label("♥ 20/20");
        hpLabel.setStyle("-fx-text-fill: #ff7b93; -fx-font-weight: bold; -fx-font-size: 15px;");

        moneyLabel = new Label("◈ 300");
        moneyLabel.setStyle("-fx-text-fill: #ffe066; -fx-font-weight: bold; -fx-font-size: 15px;");

        waveLabel = new Label("Wave 1/10");
        waveLabel.setStyle("-fx-text-fill: #a5e6ff; -fx-font-weight: bold; -fx-font-size: 15px;");

        fpsLabel = new Label("60 FPS");
        fpsLabel.setStyle("-fx-text-fill: #9aa4c2; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        nextWaveBtn = new Button("Next Wave");
        nextWaveBtn.getStyleClass().add("gold-button");
        nextWaveBtn.setStyle("-fx-padding: 5 12; -fx-font-size: 13px;");
        nextWaveBtn.setOnAction(e -> {
            playClickSound();
            if (gameState != null && gameState.getStatus() == GameStatus.RUNNING) {
                gameState.startNextWave();
            }
        });

        speedBtn = new Button("1X");
        speedBtn.getStyleClass().add("action-button");
        speedBtn.setStyle("-fx-padding: 5 14; -fx-font-size: 13px;");
        speedBtn.setOnAction(e -> {
            playClickSound();
            toggleSpeed();
        });

        Button pauseBtn = new Button("⏸");
        pauseBtn.getStyleClass().add("action-button");
        pauseBtn.setStyle("-fx-padding: 5 14; -fx-font-size: 13px;");
        pauseBtn.setOnAction(e -> {
            playClickSound();
            pauseGame();
        });

        HBox bar = new HBox(16, stageTitleLabel, hpLabel, moneyLabel, waveLabel, fpsLabel,
                spacer, nextWaveBtn, speedBtn, pauseBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 16, 8, 16));
        bar.setMaxHeight(46);
        bar.setStyle("-fx-background-color: rgba(14, 12, 34, 0.84); "
                + "-fx-border-color: transparent transparent rgba(110, 100, 210, 0.5) transparent;");
        return bar;
    }

    private HBox buildBottomHud() {
        HBox hud = new HBox(16);
        hud.getStyleClass().add("hud-bar");
        hud.setPrefSize(Constants.MAP_WIDTH, Constants.HUD_HEIGHT);
        hud.setMaxHeight(Constants.HUD_HEIGHT);
        hud.setPadding(new Insets(8, 16, 8, 18));
        hud.setAlignment(Pos.CENTER_LEFT);

        inspectorTitle = new Label();
        inspectorTitle.setStyle("-fx-text-fill: #ffe285; -fx-font-size: 15px; -fx-font-weight: bold;");
        inspectorStats = new Label();
        inspectorStats.setStyle("-fx-text-fill: #e4ebff; -fx-font-size: 12px;");
        inspectorSkill = new Label();
        inspectorSkill.setStyle("-fx-text-fill: #9cf5d2; -fx-font-size: 12px;");

        upgradeBtn = new Button("Upgrade");
        upgradeBtn.getStyleClass().add("gold-button");
        upgradeBtn.setStyle("-fx-padding: 5 12; -fx-font-size: 12px;");
        upgradeBtn.setOnAction(e -> upgradeSelectedUnit());

        targetBtn = new Button("Target: FIRST");
        targetBtn.getStyleClass().add("action-button");
        targetBtn.setStyle("-fx-padding: 5 10; -fx-font-size: 12px;");
        targetBtn.setOnAction(e -> cycleSelectedTargetMode());

        sellBtn = new Button("Sell");
        sellBtn.getStyleClass().add("danger-button");
        sellBtn.setStyle("-fx-padding: 5 12; -fx-font-size: 12px;");
        sellBtn.setOnAction(e -> sellSelectedUnit());

        HBox inspectorBtns = new HBox(8, upgradeBtn, targetBtn, sellBtn);
        inspectorBtns.setAlignment(Pos.CENTER_LEFT);

        // One button per UnitPath, shown only when the selected unit is at max stars and
        // has not picked a path. Looping over values() means a new path needs no GUI change.
        Label pathLabel = new Label("Choose a path (free):");
        pathLabel.setStyle("-fx-text-fill: #ffe285; -fx-font-size: 12px; -fx-font-weight: bold;");
        pathBox = new HBox(8, pathLabel);
        pathBox.setAlignment(Pos.CENTER_LEFT);
        for (UnitPath path : UnitPath.values()) {
            Button b = new Button(path.getDisplayName());
            b.getStyleClass().add("gold-button");
            b.setStyle("-fx-padding: 5 12; -fx-font-size: 12px;");
            b.setOnAction(e -> chooseSelectedPath(path));
            pathBox.getChildren().add(b);
        }
        pathBox.setVisible(false);
        pathBox.setManaged(false);

        inspectorBox = new VBox(5, inspectorTitle, inspectorStats, inspectorSkill, inspectorBtns, pathBox);
        inspectorBox.setPrefWidth(460);
        inspectorBox.setAlignment(Pos.CENTER_LEFT);
        inspectorBox.setVisible(false);
        inspectorBox.setManaged(false);

        hintLabel = new Label("Select an operator on the right [1-4] and click a green tile to deploy.\n"
                + "Right-click or ESC cancels. Click a deployed hero to Upgrade, Sell, or switch target mode.");
        hintLabel.setStyle("-fx-text-fill: #b9c4e8; -fx-font-size: 12.5px;");
        hintLabel.setWrapText(true);
        hintLabel.setPrefWidth(460);

        StackPane leftPanel = new StackPane(hintLabel, inspectorBox);
        leftPanel.setPrefWidth(460);
        leftPanel.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        dpCounterLabel = new Label("◈ 300");
        dpCounterLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 28px; -fx-font-weight: bold; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.85), 6, 0.3, 0, 2);");
        Label dpCaption = new Label("DEPLOY COST [1-4]");
        dpCaption.setStyle("-fx-text-fill: #9aa7cc; -fx-font-size: 10px; -fx-font-weight: bold;");
        VBox dpBox = new VBox(2, dpCounterLabel, dpCaption);
        dpBox.setAlignment(Pos.CENTER_RIGHT);
        dpBox.setPadding(new Insets(0, 12, 0, 0));

        unitCardsBox = new HBox(8);
        unitCardsBox.setAlignment(Pos.BOTTOM_RIGHT);

        HBox rightDock = new HBox(8, dpBox, unitCardsBox);
        rightDock.setAlignment(Pos.CENTER_RIGHT);

        hud.getChildren().addAll(leftPanel, spacer, rightDock);
        return hud;
    }

    private void setupCanvasInput() {
        canvas.setOnMouseMoved(e -> {
            hoverCol = (int) Math.floor(e.getX() / Constants.TILE_SIZE);
            hoverRow = (int) Math.floor(e.getY() / Constants.TILE_SIZE);
        });
        canvas.setOnMouseExited(e -> {
            hoverCol = -1;
            hoverRow = -1;
        });
        canvas.setOnMouseClicked(e -> {
            getRoot().requestFocus();
            if (gameState == null || gameState.getStatus() != GameStatus.RUNNING) {
                return;
            }
            if (e.getButton() == MouseButton.SECONDARY) {
                placingType = null;
                selectedUnit = null;
                updateUnitCardSelection();
                refreshInspector();
                return;
            }
            int col = (int) Math.floor(e.getX() / Constants.TILE_SIZE);
            int row = (int) Math.floor(e.getY() / Constants.TILE_SIZE);

            if (placingType != null) {
                PlaceResult result = gameState.placeUnit(placingType, col, row);
                handlePlaceResult(result, col, row);
            } else {
                Unit clicked = gameState.getUnitAt(col, row);
                selectedUnit = clicked;
                if (clicked != null) {
                    playClickSound();
                }
                refreshInspector();
            }
        });
    }

    private void handlePlaceResult(PlaceResult result, int col, int row) {
        AppContext ctx = getContext();
        switch (result) {
            case OK -> {
                if (ctx != null) {
                    ctx.getSoundManager().playSfx(SoundManager.Sfx.PLACE);
                }
                double cx = GridMap.centerX(col);
                double cy = GridMap.centerY(row);
                ringEffects.add(new RingEffect(cx, cy, Color.web("#7effb2"), 46, 0.35, false));
                spawnBurstParticles(cx, cy, Color.web("#9effc4"), 12, 95, 0.45);
                selectedUnit = gameState.getUnitAt(col, row);
                if (selectedUnit != null) {
                    unitDropBounce.put(selectedUnit, 0.28);
                }
                placingType = null;
                updateUnitCardSelection();
                refreshInspector();
            }
            case NOT_ENOUGH_MONEY -> showToast("Not enough cost for " + placingType.getDisplayName() + "!");
            case OCCUPIED -> showToast("That tile is already occupied!");
            case NOT_BUILDABLE -> showToast("Cannot deploy on the road!");
            case NOT_IN_TEAM -> showToast("Unit is not in your active team!");
            case LIMIT_REACHED -> showToast(placingType.getLine() + " limit reached ("
                    + gameState.getUnitLimit(placingType.getLine()) + ")!");
            case WRONG_ZONE -> {
                ZoneType zone = gameState.getZone(col, row);
                if (zone == ZoneType.MELEE) {
                    showToast("Melee zone: Swordsman / Support only!");
                } else if (zone == ZoneType.RANGED) {
                    showToast("Ranged zone: Archer / Mage / Support only!");
                } else {
                    showToast("Cannot deploy outside a zone!");
                }
            }
        }
    }

    /**
     * Decides whether a key belongs to the game. Keys that return {@code true} are handled by
     * {@link #handleKeyPress(KeyCode)} and then consumed, so no button also reacts to them.
     * Keys that return {@code false} go on to the focused button as normal.
     */
    private boolean isGameShortcut(KeyCode code) {
        if (gameState == null) {
            return false;
        }
        if (code == KeyCode.ESCAPE) {
            return true;
        }
        // Space and 1-4 belong to the game only while it runs; when a menu is open
        // they go to the focused menu button instead.
        return gameState.getStatus() == GameStatus.RUNNING
                && (code == KeyCode.SPACE || code.isDigitKey());
    }

    private void handleKeyPress(KeyCode code) {
        if (gameState == null) {
            return;
        }
        if (code == KeyCode.ESCAPE) {
            if (settingsPane.isVisible()) {
                closeSettingsToPause();
            } else if (pausePane.isVisible()) {
                resumeGame();
            } else if (placingType != null || selectedUnit != null) {
                placingType = null;
                selectedUnit = null;
                updateUnitCardSelection();
                refreshInspector();
            } else if (gameState.getStatus() == GameStatus.RUNNING) {
                pauseGame();
            }
            return;
        }
        if (gameState.getStatus() != GameStatus.RUNNING) {
            return;
        }
        if (code == KeyCode.SPACE) {
            toggleSpeed();
        } else if (code == KeyCode.DIGIT1 || code == KeyCode.DIGIT2
                || code == KeyCode.DIGIT3 || code == KeyCode.DIGIT4) {
            int idx = code.ordinal() - KeyCode.DIGIT1.ordinal();
            List<UnitType> team = gameState.getTeamTypes();
            if (idx >= 0 && idx < team.size()) {
                selectPlacingType(team.get(idx));
            }
        }
    }

    @Override
    public void onEnter() {
        AppContext ctx = getContext();
        currentStageId = ctx != null ? ctx.getSelectedStage() : StageId.STAGE_1;
        startStage(currentStageId);
        getRoot().requestFocus();
    }

    @Override
    public void onExit() {
        loop.stop();
    }

    private void startStage(StageId stageId) {
        this.currentStageId = stageId;
        AppContext ctx = getContext();
        StageData data;
        try {
            data = stageId.load();
        } catch (IllegalArgumentException e) {
            showToast("Failed to load stage data: " + e.getMessage());
            getSceneManager().switchTo(SceneId.STAGE_SELECT);
            return;
        }

        this.currentStageData = data;
        boolean infinite = ctx != null && ctx.isInfiniteMode();
        if (infinite) {
            gameState = new GameState(data, ctx.getProfile().getTeam(), new InfiniteWaveGenerator());
        } else {
            gameState = ctx != null
                    ? new GameState(data, ctx.getProfile().getTeam())
                    : new GameState(data);
        }
        mapBackground = ResourceLoader.getImage(StageSelectScene.stageBackgroundPath(stageId));
        tileBrightness = measureTileBrightness(mapBackground);

        placingType = null;
        selectedUnit = null;
        resultShown = false;
        bossMusicActive = false;
        lastAnnouncedWave = 0;
        bannerTimer = 0;
        shakeTimer = 0;
        unitAnims.clear();
        unitDropBounce.clear();
        enemyAnims.clear();
        lastEnemyHp.clear();
        enemyHitFlash.clear();
        lastUnitCanAttack.clear();
        lastUnitSkillReady.clear();
        floatingTexts.clear();
        ringEffects.clear();
        slashEffects.clear();
        beamEffects.clear();
        pillarEffects.clear();
        particles.clear();
        toastTimer = 0;
        toastLabel.setVisible(false);
        pausePane.setVisible(false);
        settingsPane.setVisible(false);
        resultPane.setVisible(false);

        stageTitleLabel.setText(infinite
                ? ("INFINITE - " + stageId.getName())
                : ("Stage " + stageId.getNumber() + ": " + stageId.getName()));
        speedBtn.setText("1X");
        buildUnitCards();
        refreshInspector();
        refreshTopHud();

        if (ctx != null) {
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.BATTLE);
        }

        lastNanos = 0;
        elapsedTime = 0;
        fpsFrames = 0;
        fpsWindowStart = 0;
        loop.start();
    }

    private void buildUnitCards() {
        unitCardsBox.getChildren().clear();
        unitCardNodes.clear();
        unitCostLabels.clear();
        unitLimitLabels.clear();

        List<UnitType> team = gameState.getTeamTypes();
        for (int i = 0; i < team.size(); i++) {
            UnitType type = team.get(i);
            int slotNum = i + 1;
            String rarityColor = rarityColorHex(type.getRarity());

            StackPane card = new StackPane();
            card.setPrefSize(124, 122);
            card.setMaxSize(124, 122);
            card.setStyle("-fx-background-color: #161829; -fx-border-color: #3a3f66; "
                    + "-fx-border-width: 2; -fx-cursor: hand; "
                    + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.65), 8, 0.25, 0, 3);");

            ImageView portrait = createUnitAvatar(type, 120, 2);
            StackPane.setAlignment(portrait, Pos.CENTER);

            Label classBadge = new Label(classSymbol(type.getLine()));
            classBadge.setStyle("-fx-background-color: rgba(14, 16, 28, 0.86); "
                    + "-fx-text-fill: #ffffff; -fx-font-size: 13px; -fx-font-weight: bold; "
                    + "-fx-padding: 2 6; -fx-border-color: rgba(255,255,255,0.28); -fx-border-width: 1;");
            StackPane.setAlignment(classBadge, Pos.TOP_LEFT);
            StackPane.setMargin(classBadge, new Insets(3, 0, 0, 3));

            Label costLabel = new Label(String.valueOf(type.getCost()));
            costLabel.setStyle("-fx-background-color: rgba(14, 16, 28, 0.88); "
                    + "-fx-text-fill: #ffffff; -fx-font-size: 15px; -fx-font-weight: bold; "
                    + "-fx-padding: 1 7;");
            StackPane.setAlignment(costLabel, Pos.TOP_RIGHT);
            StackPane.setMargin(costLabel, new Insets(3, 3, 0, 0));

            Label limitLabel = new Label();
            StackPane.setAlignment(limitLabel, Pos.TOP_RIGHT);
            StackPane.setMargin(limitLabel, new Insets(28, 3, 0, 0));

            Label nameLabel = new Label("[" + slotNum + "] " + type.getDisplayName());
            nameLabel.setMaxWidth(120);
            nameLabel.setAlignment(Pos.CENTER);
            nameLabel.setStyle("-fx-background-color: rgba(10, 12, 24, 0.82); "
                    + "-fx-text-fill: #f5f7ff; -fx-font-size: 11px; -fx-font-weight: bold; "
                    + "-fx-padding: 2 4;");

            Region rarityBar = new Region();
            rarityBar.setPrefHeight(4);
            rarityBar.setMaxWidth(124);
            rarityBar.setStyle("-fx-background-color: " + rarityColor + ";");

            VBox bottomStrip = new VBox(0, nameLabel, rarityBar);
            bottomStrip.setAlignment(Pos.BOTTOM_CENTER);
            bottomStrip.setMouseTransparent(true);
            StackPane.setAlignment(bottomStrip, Pos.BOTTOM_CENTER);

            card.getChildren().addAll(portrait, classBadge, costLabel, limitLabel, bottomStrip);

            Tooltip tip = new Tooltip(buildUnitTooltip(type));
            tip.setShowDelay(javafx.util.Duration.millis(180));
            Tooltip.install(card, tip);

            card.setOnMouseClicked(e -> {
                if (gameState.getStatus() != GameStatus.RUNNING) {
                    return;
                }
                playClickSound();
                selectPlacingType(type);
            });

            unitCardNodes.add(card);
            unitCostLabels.add(costLabel);
            unitLimitLabels.add(limitLabel);
            unitCardsBox.getChildren().add(card);
        }
    }

    private static String classSymbol(UnitLine line) {
        return switch (line) {
            case SWORDSMAN -> "⚔";
            case ARCHER -> "🏹";
            case MAGE -> "✦";
            case SUPPORT -> "✚";
        };
    }

    private static String buildUnitTooltip(UnitType type) {
        String role = switch (type.getLine()) {
            case SWORDSMAN -> "Melee high damage. Skill: Whirlwind Slash (AoE).";
            case ARCHER -> "Long-range single target. Hits Flying enemies. Skill: Piercing Volley.";
            case MAGE -> "Magic AoE (ignores armor, hits Flying). Skill: Elemental Blast (Slow/Burn).";
            case SUPPORT -> "Buffs nearby allies' damage. Skill: Generates bonus Gold.";
        };
        return type.getDisplayName() + " (" + type.getRarity() + " " + type.getLine() + ")\n"
                + "Deploy Cost: " + type.getCost() + " | Base DMG: " + type.getDamage() + "\n"
                + role;
    }

    private void selectPlacingType(UnitType type) {
        if (placingType == type) {
            placingType = null;
        } else {
            placingType = type;
            selectedUnit = null;
            refreshInspector();
        }
        updateUnitCardSelection();
    }

    private void updateUnitCardSelection() {
        List<UnitType> team = gameState.getTeamTypes();
        int money = gameState.getMoney();
        for (int i = 0; i < unitCardNodes.size() && i < team.size(); i++) {
            StackPane card = unitCardNodes.get(i);
            Label costLbl = unitCostLabels.get(i);
            UnitType type = team.get(i);
            boolean selected = (type == placingType);
            int placed = gameState.getPlacedCount(type.getLine());
            int limit = gameState.getUnitLimit(type.getLine());
            boolean full = placed >= limit;
            boolean affordable = money >= type.getCost() && !full;

            Label limitLbl = unitLimitLabels.get(i);
            limitLbl.setText(placed + "/" + limit);
            limitLbl.setStyle("-fx-background-color: rgba(14, 16, 28, 0.88); "
                    + "-fx-text-fill: " + (full ? "#ff6b81" : "#9effc4")
                    + "; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 1 6;");

            card.setTranslateY(selected ? -8 : 0);
            card.setOpacity(affordable || selected ? 1.0 : 0.56);
            String borderColor = selected ? "#ffd94a" : (affordable ? rarityColorHex(type.getRarity()) : "#3a3f5c");
            card.setStyle("-fx-background-color: #161829; -fx-border-color: " + borderColor
                    + "; -fx-border-width: " + (selected ? "3" : "2") + "; -fx-cursor: hand; "
                    + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.65), 8, 0.25, 0, 3);");
            costLbl.setStyle("-fx-background-color: rgba(14, 16, 28, 0.88); "
                    + "-fx-text-fill: " + (money >= type.getCost() ? "#ffffff" : "#ff6b81")
                    + "; -fx-font-size: 15px; -fx-font-weight: bold; -fx-padding: 1 7;");
        }
    }

    private void refreshInspector() {
        if (selectedUnit == null || !gameState.getUnits().contains(selectedUnit)) {
            selectedUnit = null;
            inspectorBox.setVisible(false);
            inspectorBox.setManaged(false);
            hintLabel.setVisible(true);
            hintLabel.setManaged(true);
            return;
        }
        hintLabel.setVisible(false);
        hintLabel.setManaged(false);
        inspectorBox.setVisible(true);
        inspectorBox.setManaged(true);

        String name = selectedUnit.getType() != null
                ? selectedUnit.getType().getDisplayName()
                : selectedUnit.getClass().getSimpleName();
        String stars = "★".repeat(selectedUnit.getLevel())
                + "☆".repeat(Unit.MAX_LEVEL - selectedUnit.getLevel());
        String pathText = selectedUnit.getPath() != null
                ? "  · " + selectedUnit.getPath().getDisplayName() : "";
        inspectorTitle.setText(name + "  [" + selectedUnit.getRarity() + "]  " + stars + pathText);
        inspectorStats.setText(String.format("DMG: %d (x%.2f)  |  Range: %.0f  |  Hits Air: %s",
                selectedUnit.getDamage(), selectedUnit.getBuffMultiplier(),
                selectedUnit.getRange(), selectedUnit.canHitFlying() ? "Yes" : "No"));
        inspectorSkill.setText(selectedUnit.isSkillReady()
                ? "Auto-Skill: READY"
                : String.format("Auto-Skill: Recharging (CD %.0fs)", selectedUnit.getSkillCooldown()));

        if (selectedUnit.canUpgrade()) {
            int cost = selectedUnit.getUpgradeCost();
            upgradeBtn.setText("Upgrade (" + cost + ")");
            upgradeBtn.setDisable(gameState.getMoney() < cost);
        } else {
            upgradeBtn.setText("MAX LEVEL");
            upgradeBtn.setDisable(true);
        }
        boolean choosing = selectedUnit.canChoosePath();
        pathBox.setVisible(choosing);
        pathBox.setManaged(choosing);
        targetBtn.setText("Target: " + selectedUnit.getTargetMode());
        sellBtn.setText("Sell (+" + selectedUnit.getSellValue() + ")");
    }

    private void upgradeSelectedUnit() {
        if (selectedUnit == null || gameState.getStatus() != GameStatus.RUNNING) {
            return;
        }
        if (gameState.upgradeUnit(selectedUnit)) {
            AppContext ctx = getContext();
            if (ctx != null) {
                ctx.getSoundManager().playSfx(SoundManager.Sfx.UPGRADE);
            }
            ringEffects.add(new RingEffect(selectedUnit.getX(), selectedUnit.getY(),
                    Color.web("#ffe066"), 64, 0.45, true));
            pillarEffects.add(new PillarEffect(selectedUnit.getX(), selectedUnit.getY(),
                    Color.web("#ffe066"), 36, 0.50));
            spawnBurstParticles(selectedUnit.getX(), selectedUnit.getY(), Color.web("#fff099"), 18, 130, 0.55);
            floatingTexts.add(new FloatingText(selectedUnit.getX(), selectedUnit.getY() - 28,
                    "LV " + selectedUnit.getLevel() + "!", Color.web("#ffe066")));
            refreshInspector();
            if (selectedUnit.canChoosePath()) {
                showToast("MAX stars! Choose a path below.");
            }
        } else {
            showToast("Cannot upgrade right now!");
        }
    }

    private void chooseSelectedPath(UnitPath path) {
        if (selectedUnit == null || gameState.getStatus() != GameStatus.RUNNING) {
            return;
        }
        if (gameState.choosePath(selectedUnit, path)) {
            ringEffects.add(new RingEffect(selectedUnit.getX(), selectedUnit.getY(),
                    Color.web("#ff9de2"), 72, 0.5, true));
            floatingTexts.add(new FloatingText(selectedUnit.getX(), selectedUnit.getY() - 28,
                    path.getDisplayName().toUpperCase() + "!", Color.web("#ff9de2")));
            refreshInspector();
        } else {
            showToast("Cannot choose a path right now!");
        }
    }

    private void cycleSelectedTargetMode() {
        if (selectedUnit == null || gameState.getStatus() != GameStatus.RUNNING) {
            return;
        }
        playClickSound();
        gameState.cycleTargetMode(selectedUnit);
        refreshInspector();
    }

    private void sellSelectedUnit() {
        if (selectedUnit == null || gameState.getStatus() != GameStatus.RUNNING) {
            return;
        }
        int refund = selectedUnit.getSellValue();
        double ux = selectedUnit.getX();
        double uy = selectedUnit.getY();
        if (gameState.sellUnit(selectedUnit)) {
            AppContext ctx = getContext();
            if (ctx != null) {
                ctx.getSoundManager().playSfx(SoundManager.Sfx.SELL);
            }
            unitAnims.remove(selectedUnit);
            unitDropBounce.remove(selectedUnit);
            lastUnitCanAttack.remove(selectedUnit);
            lastUnitSkillReady.remove(selectedUnit);
            spawnBurstParticles(ux, uy, Color.web("#7effb2"), 12, 80, 0.4);
            floatingTexts.add(new FloatingText(ux, uy - 16, "+" + refund, Color.web("#7effb2")));
            selectedUnit = null;
            refreshInspector();
        }
    }

    private void toggleSpeed() {
        if (gameState == null || gameState.getStatus() != GameStatus.RUNNING) {
            return;
        }
        gameState.toggleSpeed();
        speedBtn.setText(gameState.getSpeed() > 1.5 ? "2X" : "1X");
    }

    private void pauseGame() {
        if (gameState != null && gameState.getStatus() == GameStatus.RUNNING) {
            gameState.pause();
            pausePane.setVisible(true);
        }
    }

    private void resumeGame() {
        pausePane.setVisible(false);
        settingsPane.setVisible(false);
        if (gameState != null && gameState.getStatus() == GameStatus.PAUSED) {
            gameState.resume();
        }
        getRoot().requestFocus();
    }

    private void openSettingsFromPause() {
        pausePane.setVisible(false);
        settingsPane.refresh();
        settingsPane.setVisible(true);
    }

    private void closeSettingsToPause() {
        settingsPane.setVisible(false);
        pausePane.setVisible(true);
    }

    private void restartStage() {
        startStage(currentStageId);
    }

    private void startNextStage() {
        StageId next = currentStageId.next();
        if (next != null) {
            AppContext ctx = getContext();
            if (ctx != null) {
                ctx.setSelectedStage(next);
            }
            startStage(next);
        }
    }

    private void showToast(String message) {
        toastLabel.setText(message);
        toastLabel.setVisible(true);
        toastTimer = TOAST_DURATION_SECONDS;
    }

    private void triggerScreenShake(double intensity, double duration) {
        if (intensity > shakeIntensity || shakeTimer <= 0) {
            shakeIntensity = intensity;
            shakeDuration = duration;
            shakeTimer = duration;
        }
    }

    // ==================== GAME LOOP & COMBAT VFX DETECTION ====================

    private void tick(long now) {
        if (lastNanos == 0) {
            lastNanos = now;
            fpsWindowStart = now;
            return;
        }
        double dt = Math.min(MAX_DT_SECONDS, (now - lastNanos) / 1_000_000_000.0);
        lastNanos = now;

        fpsFrames++;
        if (now - fpsWindowStart >= 500_000_000L) {
            currentFps = (int) Math.round(fpsFrames * 1_000_000_000.0 / (now - fpsWindowStart));
            fpsFrames = 0;
            fpsWindowStart = now;
        }

        if (toastTimer > 0) {
            toastTimer -= dt;
            if (toastTimer <= 0) {
                toastLabel.setVisible(false);
            }
        }

        if (gameState.getStatus() == GameStatus.RUNNING) {
            double simDt = dt * gameState.getSpeed();
            elapsedTime += simDt;

            snapshotBeforeUpdate();
            gameState.update(dt);
            detectCombatEvents();
            advanceSpriteAnimations(simDt);
            spawnAmbientAndStatusParticles(dt);
            checkBossMusic();
        }

        // Floating numbers, particles and rings stay frozen while the game is paused.
        if (gameState.getStatus() != GameStatus.PAUSED) {
            updateVisualEffects(dt);
        }
        refreshTopHud();
        updateUnitCardSelection();
        if (selectedUnit != null) {
            refreshInspector();
        }
        render();

        if (!resultShown && (gameState.getStatus() == GameStatus.WON
                || gameState.getStatus() == GameStatus.LOST)) {
            onStageEnded();
        }
    }

    private void snapshotBeforeUpdate() {
        for (Enemy e : gameState.getEnemies()) {
            lastEnemyHp.putIfAbsent(e, e.getHp());
        }
        for (Unit u : gameState.getUnits()) {
            lastUnitCanAttack.put(u, u.canAttack());
            lastUnitSkillReady.put(u, u.isSkillReady());
        }
    }

    private void detectCombatEvents() {
        AppContext ctx = getContext();
        List<Enemy> alive = gameState.getEnemies();

        // Hit flash + damage numbers + spark bursts
        for (Enemy e : alive) {
            Integer prev = lastEnemyHp.put(e, e.getHp());
            if (prev != null && e.getHp() < prev) {
                int dmg = prev - e.getHp();
                enemyHitFlash.put(e, 0.09);
                spawnBurstParticles(e.getX(), e.getY(),
                        dmg >= 45 ? Color.web("#ffd25a") : Color.web("#ffffff"), 7, 120, 0.28);
                floatingTexts.add(new FloatingText(
                        e.getX() + (Math.random() - 0.5) * 16,
                        e.getY() - 22,
                        "-" + dmg,
                        dmg >= 45 ? Color.web("#ffbe3b") : Color.WHITE));
            }
        }

        // Enemy defeat bursts
        Iterator<Map.Entry<Enemy, Integer>> it = lastEnemyHp.entrySet().iterator();
        while (it.hasNext()) {
            Enemy e = it.next().getKey();
            if (!alive.contains(e)) {
                enemyAnims.remove(e);
                enemyHitFlash.remove(e);
                if (e.isDead()) {
                    boolean boss = e instanceof BossEnemy;
                    ringEffects.add(new RingEffect(e.getX(), e.getY(),
                            boss ? Color.web("#ff3864") : Color.web("#ff7a90"),
                            boss ? 130 : 38, boss ? 0.55 : 0.28, true));
                    spawnBurstParticles(e.getX(), e.getY(),
                            boss ? Color.web("#ffbe3b") : Color.web("#ff6b81"),
                            boss ? 42 : 12, boss ? 220 : 110, boss ? 0.8 : 0.35);
                    if (boss) {
                        triggerScreenShake(9.0, 0.45);
                    }
                    floatingTexts.add(new FloatingText(e.getX(), e.getY() - 26,
                            "+" + e.getReward(), Color.web("#ffe066")));
                    if (ctx != null) {
                        ctx.getSoundManager().playSfx(SoundManager.Sfx.ENEMY_DIE);
                    }
                }
                it.remove();
            }
        }

        // Unit Attacks & Skills -> Class-specific epic VFX + SFX!
        for (Unit u : gameState.getUnits()) {
            SpriteAnimation anim = unitAnims.computeIfAbsent(u,
                    k -> new SpriteAnimation(4, 3, SpriteAnimation.ROW_IDLE, 5.0));
            boolean wasCanAttack = Boolean.TRUE.equals(lastUnitCanAttack.get(u));
            boolean wasSkillReady = Boolean.TRUE.equals(lastUnitSkillReady.get(u));

            if (wasSkillReady && !u.isSkillReady()) {
                anim.playOnce(SpriteAnimation.ROW_SKILL, 11.0, SpriteAnimation.ROW_IDLE, 5.0);
                spawnUnitSkillVfx(u);
                if (ctx != null) {
                    ctx.getSoundManager().playSfx(SoundManager.Sfx.SKILL);
                }
            } else if (wasCanAttack && !u.canAttack()) {
                anim.playOnce(SpriteAnimation.ROW_ATTACK, 14.0, SpriteAnimation.ROW_IDLE, 5.0);
                spawnUnitAttackVfx(u);
                if (ctx != null) {
                    ctx.getSoundManager().playSfx(attackSfxFor(u));
                }
            }
        }
    }

    private void spawnUnitAttackVfx(Unit u) {
        Enemy target = findClosestEnemyTo(u);
        double ang = target != null ? Math.atan2(target.getY() - u.getY(), target.getX() - u.getX()) : 0;

        if (u instanceof Swordsman) {
            Color c = Color.web(rarityColorHex(u.getRarity()));
            slashEffects.add(new SlashEffect(u.getX(), u.getY(), ang, 64, c, 0.24, false));
            if (target != null) {
                spawnBurstParticles(target.getX(), target.getY(), Color.web("#ffb85c"), 8, 140, 0.26);
            }
        } else if (u instanceof Mage) {
            double tx = target != null ? target.getX() : u.getX() + 60;
            double ty = target != null ? target.getY() : u.getY();
            Color c = Color.web("#c770ff");
            beamEffects.add(new BeamEffect(u.getX(), u.getY() - 10, tx, ty, c, 0.22, 6));
            ringEffects.add(new RingEffect(tx, ty, c, 54, 0.32, true));
            spawnBurstParticles(tx, ty, Color.web("#e09eff"), 14, 150, 0.36);
        } else if (u instanceof Archer) {
            spawnBurstParticles(u.getX() + Math.cos(ang) * 20, u.getY() + Math.sin(ang) * 20,
                    Color.web("#7ef2ff"), 6, 90, 0.20);
        }
    }

    private void spawnUnitSkillVfx(Unit u) {
        Color rarityCol = Color.web(rarityColorHex(u.getRarity()));
        floatingTexts.add(new FloatingText(u.getX(), u.getY() - 36, "SKILL!", rarityCol));
        boolean heavy = u.getRarity().ordinal() >= 2;

        if (u instanceof Swordsman) {
            // Epic spinning flame-blade whirlwind!
            slashEffects.add(new SlashEffect(u.getX(), u.getY(), 0, u.getRange() * 0.92, Color.web("#ff7b3b"), 0.42, true));
            ringEffects.add(new RingEffect(u.getX(), u.getY(), Color.web("#ffbe3b"), u.getRange(), 0.45, true));
            spawnBurstParticles(u.getX(), u.getY(), Color.web("#ff9848"), 28, 220, 0.55);
            triggerScreenShake(heavy ? 7.0 : 4.5, 0.25);
        } else if (u instanceof Archer) {
            // 5 radiating celestial piercing beams!
            Enemy target = findClosestEnemyTo(u);
            double baseAng = target != null ? Math.atan2(target.getY() - u.getY(), target.getX() - u.getX()) : 0;
            for (int k = -2; k <= 2; k++) {
                double a = baseAng + k * 0.16;
                double ex = u.getX() + Math.cos(a) * u.getRange();
                double ey = u.getY() + Math.sin(a) * u.getRange();
                beamEffects.add(new BeamEffect(u.getX(), u.getY() - 6, ex, ey, Color.web("#6ef2ff"), 0.38, 8));
            }
            ringEffects.add(new RingEffect(u.getX(), u.getY(), Color.web("#7ef2ff"), 64, 0.35, true));
            spawnBurstParticles(u.getX(), u.getY(), Color.web("#a8f8ff"), 22, 180, 0.45);
            triggerScreenShake(heavy ? 5.5 : 3.5, 0.20);
        } else if (u instanceof Mage) {
            // Massive arcane rune blast + explosion!
            Enemy target = findClosestEnemyTo(u);
            double tx = target != null ? target.getX() : u.getX();
            double ty = target != null ? target.getY() : u.getY();
            pillarEffects.add(new PillarEffect(tx, ty, Color.web("#c75cff"), 68, 0.55));
            ringEffects.add(new RingEffect(tx, ty, Color.web("#e45cff"), u.getRange() * 0.85, 0.55, true));
            ringEffects.add(new RingEffect(tx, ty, Color.web("#66e3ff"), u.getRange() * 0.55, 0.45, true));
            spawnBurstParticles(tx, ty, Color.web("#d878ff"), 34, 240, 0.65);
            triggerScreenShake(heavy ? 8.0 : 5.0, 0.30);
        } else if (u instanceof Support) {
            // Golden celestial blessing pillar!
            pillarEffects.add(new PillarEffect(u.getX(), u.getY(), Color.web("#ffe066"), 58, 0.65));
            ringEffects.add(new RingEffect(u.getX(), u.getY(), Color.web("#ffe066"), u.getRange(), 0.60, true));
            spawnBurstParticles(u.getX(), u.getY(), Color.web("#fff09c"), 26, 150, 0.65);
        }
    }

    private static SoundManager.Sfx attackSfxFor(Unit u) {
        if (u instanceof Swordsman) {
            return SoundManager.Sfx.ATTACK_SWORD;
        } else if (u instanceof Archer) {
            return SoundManager.Sfx.ATTACK_BOW;
        } else if (u instanceof Mage) {
            return SoundManager.Sfx.ATTACK_MAGIC;
        }
        return SoundManager.Sfx.ATTACK;
    }

    private Enemy findClosestEnemyTo(Unit u) {
        Enemy best = null;
        double bestDist = Double.MAX_VALUE;
        for (Enemy e : gameState.getEnemies()) {
            if (!e.isDead()) {
                double d = Math.hypot(e.getX() - u.getX(), e.getY() - u.getY());
                if (d <= u.getRange() + 30 && d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        return best;
    }

    private void spawnBurstParticles(double x, double y, Color color, int count, double maxSpeed, double life) {
        for (int i = 0; i < count; i++) {
            double ang = Math.random() * Math.PI * 2;
            double spd = (0.3 + Math.random() * 0.7) * maxSpeed;
            particles.add(new Particle(x, y, Math.cos(ang) * spd, Math.sin(ang) * spd,
                    2.5 + Math.random() * 3.5, color, life * (0.6 + Math.random() * 0.5), true));
        }
    }

    private void spawnAmbientAndStatusParticles(double dt) {
        // Ambient stage atmosphere by biome
        ambientSpawnTimer += dt;
        if (ambientSpawnTimer >= 0.14 && particles.size() < 260) {
            ambientSpawnTimer = 0;
            switch (currentStageId) {
                case STAGE_1, STAGE_2 -> particles.add(new Particle(Math.random() * Constants.MAP_WIDTH, -6,
                        18 + Math.random() * 24, 24 + Math.random() * 22,
                        4.8, currentStageId == StageId.STAGE_2
                                ? Color.rgb(255, 165, 205, 0.90) : Color.rgb(255, 215, 230, 0.80),
                        6.0, false));
                case STAGE_3, STAGE_4 -> particles.add(new Particle(-6, Math.random() * Constants.MAP_HEIGHT,
                        55 + Math.random() * 40, -6 + Math.random() * 14,
                        3.5, currentStageId == StageId.STAGE_4
                                ? Color.rgb(130, 235, 245, 0.65) : Color.rgb(255, 224, 150, 0.65),
                        5.0, false));
                case STAGE_5, STAGE_6 -> particles.add(new Particle(Math.random() * Constants.MAP_WIDTH, -6,
                        -12 + Math.random() * 24, 30 + Math.random() * 28,
                        4.2, Color.rgb(225, 245, 255, 0.88), 5.5, true));
                case STAGE_7, STAGE_8 -> particles.add(new Particle(Math.random() * Constants.MAP_WIDTH, Constants.MAP_HEIGHT + 6,
                        -12 + Math.random() * 24, -(38 + Math.random() * 45),
                        3.8, Color.rgb(255, 115, 55, 0.90), 4.5, true));
            }
        }

        // Status effect particles on enemies (ice shards for Slow, flame sparks for Burn)
        statusParticleTimer += dt;
        if (statusParticleTimer >= 0.16) {
            statusParticleTimer = 0;
            for (Enemy e : gameState.getEnemies()) {
                for (StatusEffect eff : e.getEffects()) {
                    if (eff instanceof SlowEffect) {
                        particles.add(new Particle(e.getX() + (Math.random() - 0.5) * 26,
                                e.getY() + (Math.random() - 0.5) * 20,
                                (Math.random() - 0.5) * 18, -22, 3.2, Color.web("#7ae8ff"), 0.45, true));
                    } else if (eff instanceof BurnEffect) {
                        particles.add(new Particle(e.getX() + (Math.random() - 0.5) * 22,
                                e.getY() - 4,
                                (Math.random() - 0.5) * 20, -45, 4.0, Color.web("#ff8833"), 0.42, true));
                    }
                }
            }
        }
    }

    private void advanceSpriteAnimations(double simDt) {
        for (Unit u : gameState.getUnits()) {
            SpriteAnimation anim = unitAnims.computeIfAbsent(u,
                    k -> new SpriteAnimation(4, 3, SpriteAnimation.ROW_IDLE, 5.0));
            anim.update(simDt);
        }
        for (Enemy e : gameState.getEnemies()) {
            SpriteAnimation anim = enemyAnims.computeIfAbsent(e,
                    k -> new SpriteAnimation(4, 1, SpriteAnimation.ROW_WALK, e instanceof BossEnemy ? 6.0 : 8.5));
            if (!e.isStunned()) {
                anim.update(simDt);
            }
        }
    }

    private void checkBossMusic() {
        AppContext ctx = getContext();
        if (ctx == null) {
            return;
        }
        boolean hasBoss = false;
        for (Enemy e : gameState.getEnemies()) {
            if (e instanceof BossEnemy && !e.isDead()) {
                hasBoss = true;
                break;
            }
        }
        if (hasBoss && !bossMusicActive) {
            bossMusicActive = true;
            triggerScreenShake(8.0, 0.55);
            showBattleBanner("WARNING: BOSS APPROACHING", Color.web("#ff3864"), 2.2);
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.BOSS);
        } else if (!hasBoss && bossMusicActive && gameState.isInfinite()) {
            bossMusicActive = false;
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.BATTLE);
        }
    }

    private void showBattleBanner(String text, Color color, double duration) {
        this.bannerText = text;
        this.bannerColor = color;
        this.bannerDuration = duration;
        this.bannerTimer = duration;
    }

    private void updateVisualEffects(double dt) {
        if (shakeTimer > 0) {
            shakeTimer = Math.max(0, shakeTimer - dt);
        }
        if (bannerTimer > 0) {
            bannerTimer = Math.max(0, bannerTimer - dt);
        }
        Iterator<Map.Entry<Unit, Double>> dbIt = unitDropBounce.entrySet().iterator();
        while (dbIt.hasNext()) {
            Map.Entry<Unit, Double> entry = dbIt.next();
            double left = entry.getValue() - dt;
            if (left <= 0) {
                dbIt.remove();
            } else {
                entry.setValue(left);
            }
        }
        Iterator<Map.Entry<Enemy, Double>> hfIt = enemyHitFlash.entrySet().iterator();
        while (hfIt.hasNext()) {
            Map.Entry<Enemy, Double> entry = hfIt.next();
            double left = entry.getValue() - dt;
            if (left <= 0) {
                hfIt.remove();
            } else {
                entry.setValue(left);
            }
        }
        floatingTexts.removeIf(ft -> {
            ft.age += dt;
            ft.y -= 38 * dt;
            return ft.age >= ft.duration;
        });
        ringEffects.removeIf(r -> {
            r.age += dt;
            return r.age >= r.duration;
        });
        slashEffects.removeIf(s -> {
            s.age += dt;
            return s.age >= s.duration;
        });
        beamEffects.removeIf(b -> {
            b.age += dt;
            return b.age >= b.duration;
        });
        pillarEffects.removeIf(p -> {
            p.age += dt;
            return p.age >= p.duration;
        });
        particles.removeIf(p -> {
            p.age += dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            return p.age >= p.duration;
        });
    }

    private void refreshTopHud() {
        hpLabel.setText("♥ " + gameState.getBaseHp() + "/" + gameState.getMaxBaseHp());
        moneyLabel.setText("◈ " + gameState.getMoney());
        dpCounterLabel.setText("◈ " + gameState.getMoney());
        if (gameState.isInfinite()) {
            waveLabel.setText("Wave " + gameState.getCurrentWave() + " / ∞");
        } else {
            waveLabel.setText("Wave " + gameState.getCurrentWave() + "/" + gameState.getTotalWaves());
        }
        fpsLabel.setText(currentFps + " FPS");

        double breakLeft = gameState.getBreakTimeLeft();
        if (breakLeft <= 0 && gameState.getCurrentWave() > lastAnnouncedWave) {
            lastAnnouncedWave = gameState.getCurrentWave();
            if (bannerTimer <= 0) {
                showBattleBanner("WAVE " + lastAnnouncedWave + " START", Color.web("#ffe285"), 1.5);
            }
        }
        if (breakLeft > 0 && gameState.getStatus() == GameStatus.RUNNING) {
            nextWaveBtn.setText(String.format("Next Wave (%.0fs)", Math.ceil(breakLeft)));
            nextWaveBtn.setDisable(false);
        } else {
            nextWaveBtn.setText("Wave Active");
            nextWaveBtn.setDisable(true);
        }
    }

    private void onStageEnded() {
        resultShown = true;
        AppContext ctx = getContext();

        if (gameState.isInfinite()) {
            int wavesCleared = gameState.getWavesCleared();
            int gemsEarned = 0;
            int best = wavesCleared;
            if (ctx != null) {
                gemsEarned = ctx.getProfile().recordInfiniteRun(wavesCleared);
                best = ctx.getProfile().getBestInfiniteWave();
                ctx.saveProfile();
                ctx.getSoundManager().playSfx(wavesCleared >= 5 ? SoundManager.Sfx.VICTORY : SoundManager.Sfx.DEFEAT);
            }
            resultPane.showInfiniteResult(currentStageId, wavesCleared, best, gemsEarned);
            return;
        }

        boolean won = gameState.getStatus() == GameStatus.WON;
        int stars = won ? PlayerProfile.starsFor(gameState.getBaseHp()) : 0;
        int gemsEarned = 0;

        if (ctx != null) {
            if (won) {
                gemsEarned = ctx.getProfile().recordClear(currentStageId, gameState.getBaseHp());
                ctx.saveProfile();
                ctx.getSoundManager().playSfx(SoundManager.Sfx.VICTORY);
            } else {
                ctx.getSoundManager().playSfx(SoundManager.Sfx.DEFEAT);
            }
        }

        resultPane.showResult(won, currentStageId, gameState.getWavesCleared(),
                gameState.getTotalWaves(), gameState.getBaseHp(), gameState.getMaxBaseHp(),
                stars, gemsEarned);
    }

    // ==================== MULTI-LAYER CANVAS RENDERING ====================

    private void render() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, Constants.MAP_WIDTH, Constants.MAP_HEIGHT);

        gc.save();
        if (shakeTimer > 0 && shakeDuration > 0) {
            double mag = shakeIntensity * (shakeTimer / shakeDuration);
            gc.translate((Math.random() - 0.5) * 2 * mag, (Math.random() - 0.5) * 2 * mag);
        }

        // Layer 1: Illustrated terrain background
        if (mapBackground != null) {
            gc.drawImage(mapBackground, 0, 0, Constants.MAP_WIDTH, Constants.MAP_HEIGHT);
        }

        // Layer 2: Stylized stage roads
        drawPaths(gc);

        // Layer 2b: Class-only placement zones (brighter while holding a unit)
        drawZones(gc);

        // Layer 3: Placement grid & selected unit range
        if (placingType != null) {
            drawPlacementOverlay(gc);
        }
        if (selectedUnit != null) {
            drawRangeCircle(gc, selectedUnit.getX(), selectedUnit.getY(),
                    selectedUnit.getRange(), Color.rgb(255, 224, 102, 0.18), Color.web("#ffe066"));
        }

        // Layer 4: Animated Chibi Units
        for (Unit u : gameState.getUnits()) {
            drawUnit(gc, u);
        }

        // Layer 5: Animated Enemies + Hit Flash
        for (Enemy e : gameState.getEnemies()) {
            drawEnemy(gc, e);
        }

        // Layer 6: Projectiles with luminous comet trails
        for (Projectile p : gameState.getProjectiles()) {
            drawProjectile(gc, p);
        }

        // Layer 7: Epic Additive Combat VFX & Particles
        drawEffects(gc);

        gc.restore();

        // Layer 9: Boss HP Bar & Battle Wave Banner (never shakes)
        drawBossHpBar(gc);
        drawBattleBanner(gc);
    }

    private void drawBattleBanner(GraphicsContext gc) {
        if (bannerTimer <= 0 || bannerText == null) {
            return;
        }
        double p = 1.0 - (bannerTimer / bannerDuration);
        double alpha = p < 0.15 ? (p / 0.15) : (p > 0.8 ? (1.0 - p) / 0.2 : 1.0);
        double cy = Constants.MAP_HEIGHT * 0.44;
        gc.setGlobalAlpha(Math.max(0, Math.min(1, alpha)));
        gc.setFill(Color.rgb(10, 10, 22, 0.84));
        gc.fillRect(0, cy - 30, Constants.MAP_WIDTH, 60);
        gc.setFill(bannerColor);
        gc.fillRect(0, cy - 30, Constants.MAP_WIDTH, 3);
        gc.fillRect(0, cy + 27, Constants.MAP_WIDTH, 3);
        gc.setFont(Font.font("Bahnschrift", FontWeight.BOLD, 30));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(bannerText, Constants.MAP_WIDTH / 2.0, cy + 10);
        gc.setGlobalAlpha(1.0);
    }

    private void drawPaths(GraphicsContext gc) {
        if (currentStageData == null) {
            return;
        }
        Color shadowCol = Color.rgb(10, 8, 18, 0.34);
        Color inkEdgeCol = switch (currentStageId) {
            case STAGE_1, STAGE_2 -> Color.rgb(38, 28, 22, 0.85);
            case STAGE_3, STAGE_4 -> Color.rgb(44, 30, 24, 0.85);
            case STAGE_5, STAGE_6 -> Color.rgb(34, 52, 78, 0.82);
            case STAGE_7, STAGE_8 -> Color.rgb(22, 10, 26, 0.90);
        };
        Color roadBase = switch (currentStageId) {
            case STAGE_1 -> Color.rgb(176, 144, 104, 0.82);
            case STAGE_2 -> Color.rgb(198, 174, 146, 0.82);
            case STAGE_3 -> Color.rgb(186, 138, 92, 0.82);
            case STAGE_4 -> Color.rgb(112, 134, 138, 0.82);
            case STAGE_5 -> Color.rgb(156, 194, 218, 0.80);
            case STAGE_6 -> Color.rgb(206, 218, 238, 0.82);
            case STAGE_7 -> Color.rgb(72, 52, 62, 0.86);
            case STAGE_8 -> Color.rgb(54, 38, 64, 0.86);
        };
        Color roadHighlight = switch (currentStageId) {
            case STAGE_1 -> Color.rgb(214, 184, 138, 0.58);
            case STAGE_2 -> Color.rgb(235, 218, 194, 0.58);
            case STAGE_3 -> Color.rgb(224, 178, 126, 0.56);
            case STAGE_4 -> Color.rgb(154, 178, 180, 0.54);
            case STAGE_5 -> Color.rgb(214, 238, 252, 0.62);
            case STAGE_6 -> Color.rgb(245, 248, 255, 0.68);
            case STAGE_7 -> Color.rgb(118, 78, 86, 0.52);
            case STAGE_8 -> Color.rgb(92, 60, 104, 0.52);
        };
        Color chevronCol = switch (currentStageId) {
            case STAGE_7, STAGE_8 -> Color.rgb(255, 110, 140, 0.55);
            case STAGE_5, STAGE_6 -> Color.rgb(90, 215, 255, 0.55);
            default -> Color.rgb(255, 236, 170, 0.48);
        };

        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);

        // Pass 1: Ground blend shadow + ink curb + cel-shaded 2-tone road bed
        for (double[][] pts : currentStageData.paths()) {
            if (pts.length < 2) {
                continue;
            }
            double[] xs = new double[pts.length];
            double[] ys = new double[pts.length];
            for (int i = 0; i < pts.length; i++) {
                xs[i] = pts[i][0];
                ys[i] = pts[i][1];
            }

            // Soft terrain blend verge shadow
            gc.setStroke(shadowCol);
            gc.setLineWidth(60);
            gc.strokePolyline(xs, ys, pts.length);

            // Crisp manga ink curb outline
            gc.setStroke(inkEdgeCol);
            gc.setLineWidth(48);
            gc.strokePolyline(xs, ys, pts.length);

            // Base stone/earth lane
            gc.setStroke(roadBase);
            gc.setLineWidth(42);
            gc.strokePolyline(xs, ys, pts.length);

            // Inner cel-shaded highlight track
            gc.setStroke(roadHighlight);
            gc.setLineWidth(30);
            gc.strokePolyline(xs, ys, pts.length);
        }

        // Pass 2: Circular Stone Junction Hubs wherever 2+ lanes merge or cross
        List<double[]> junctions = findPathJunctions(currentStageData.paths());
        for (double[] j : junctions) {
            drawRoadJunctionHub(gc, j[0], j[1], inkEdgeCol, roadBase, roadHighlight);
        }

        // Pass 3: Hand-laid cobblestone paving seams & per-lane color-coded tactical flow chevrons
        double chevronOffset = (elapsedTime * 38.0) % 56.0;
        Color[] laneChevrons = {
            chevronCol,
            Color.rgb(105, 240, 210, 0.58),
            Color.rgb(255, 130, 195, 0.58)
        };
        List<double[][]> allPaths = currentStageData.paths();
        for (int pIdx = 0; pIdx < allPaths.size(); pIdx++) {
            double[][] pts = allPaths.get(pIdx);
            if (pts.length < 2) {
                continue;
            }
            Color laneChevronCol = allPaths.size() > 1
                    ? laneChevrons[pIdx % laneChevrons.length]
                    : chevronCol;
            for (int i = 0; i < pts.length - 1; i++) {
                double x1 = pts[i][0];
                double y1 = pts[i][1];
                double x2 = pts[i + 1][0];
                double y2 = pts[i + 1][1];
                double dx = x2 - x1;
                double dy = y2 - y1;
                double len = Math.hypot(dx, dy);
                if (len < 1) {
                    continue;
                }
                double ux = dx / len;
                double uy = dy / len;
                double px = -uy; // perpendicular
                double py = ux;

                // Cobblestone / flagstone paving joints every 28 px
                gc.setStroke(Color.rgb(20, 14, 28, 0.24));
                gc.setLineWidth(1.5);
                for (double d = 14; d < len - 10; d += 28) {
                    double cx = x1 + ux * d;
                    double cy = y1 + uy * d;
                    gc.strokeLine(cx - px * 17, cy - py * 17, cx + px * 17, cy + py * 17);
                    // Staggered brick center joint
                    double side = ((int) (d / 28) % 2 == 0) ? 7 : -7;
                    gc.strokeLine(cx + px * side, cy + py * side,
                            cx + ux * 14 + px * side, cy + uy * 14 + py * side);
                }

                // Subtle animated directional chevrons showing enemy flow per lane
                gc.setStroke(laneChevronCol);
                gc.setLineWidth(2.6);
                for (double d = chevronOffset; d < len - 16; d += 56) {
                    double cx = x1 + ux * d;
                    double cy = y1 + uy * d;
                    double tipX = cx + ux * 6;
                    double tipY = cy + uy * 6;
                    double wing1X = cx - ux * 4 + px * 7;
                    double wing1Y = cy - uy * 4 + py * 7;
                    double wing2X = cx - ux * 4 - px * 7;
                    double wing2Y = cy - uy * 4 - py * 7;
                    gc.strokeLine(wing1X, wing1Y, tipX, tipY);
                    gc.strokeLine(wing2X, wing2Y, tipX, tipY);
                }
            }

            // Animated Dimensional Rift Spawn Portal at entry edge
            double sx = Math.max(24, Math.min(Constants.MAP_WIDTH - 24, pts[0][0]));
            double sy = Math.max(24, Math.min(Constants.MAP_HEIGHT - 24, pts[0][1]));
            drawSpawnPortal(gc, sx, sy);

            // Player Defense Fortress / Crystal Base at exit edge
            double ex = Math.max(28, Math.min(Constants.MAP_WIDTH - 28, pts[pts.length - 1][0]));
            double ey = Math.max(28, Math.min(Constants.MAP_HEIGHT - 28, pts[pts.length - 1][1]));
            drawPlayerBase(gc, ex, ey);
        }
    }

    /**
     * Finds all interior points where two different roads meet, merge, or cross orthogonally.
     */
    private static List<double[]> findPathJunctions(List<double[][]> paths) {
        List<double[]> junctions = new ArrayList<>();
        if (paths.size() < 2) {
            return junctions;
        }
        for (int a = 0; a < paths.size(); a++) {
            double[][] pa = paths.get(a);
            for (int b = a + 1; b < paths.size(); b++) {
                double[][] pb = paths.get(b);
                for (int i = 0; i < pa.length - 1; i++) {
                    for (int j = 0; j < pb.length - 1; j++) {
                        double[] hit = segmentIntersection(
                                pa[i][0], pa[i][1], pa[i + 1][0], pa[i + 1][1],
                                pb[j][0], pb[j][1], pb[j + 1][0], pb[j + 1][1]);
                        if (hit != null && hit[0] > 32 && hit[0] < Constants.MAP_WIDTH - 32) {
                            addUniquePoint(junctions, hit[0], hit[1]);
                        }
                    }
                }
            }
        }
        return junctions;
    }

    private static double[] segmentIntersection(double ax1, double ay1, double ax2, double ay2,
                                                double bx1, double by1, double bx2, double by2) {
        boolean aHoriz = Math.abs(ay1 - ay2) < 1e-6;
        boolean bHoriz = Math.abs(by1 - by2) < 1e-6;
        if (aHoriz && !bHoriz) {
            double x = bx1;
            double y = ay1;
            if (between(x, ax1, ax2) && between(y, by1, by2)) {
                return new double[]{x, y};
            }
        } else if (!aHoriz && bHoriz) {
            double x = ax1;
            double y = by1;
            if (between(x, bx1, bx2) && between(y, ay1, ay2)) {
                return new double[]{x, y};
            }
        } else if (aHoriz && Math.abs(ay1 - by1) < 1e-6) {
            double left = Math.max(Math.min(ax1, ax2), Math.min(bx1, bx2));
            double right = Math.min(Math.max(ax1, ax2), Math.max(bx1, bx2));
            if (left <= right + 1e-6) {
                return new double[]{left, ay1};
            }
        } else if (!aHoriz && Math.abs(ax1 - bx1) < 1e-6) {
            double top = Math.max(Math.min(ay1, ay2), Math.min(by1, by2));
            double bot = Math.min(Math.max(ay1, ay2), Math.max(by1, by2));
            if (top <= bot + 1e-6) {
                return new double[]{ax1, top};
            }
        }
        return null;
    }

    private static boolean between(double v, double a, double b) {
        return v >= Math.min(a, b) - 1e-6 && v <= Math.max(a, b) + 1e-6;
    }

    private static void addUniquePoint(List<double[]> list, double x, double y) {
        for (double[] existing : list) {
            if (Math.hypot(existing[0] - x, existing[1] - y) < 40) {
                return;
            }
        }
        list.add(new double[]{x, y});
    }

    private void drawRoadJunctionHub(GraphicsContext gc, double cx, double cy,
                                     Color inkEdge, Color roadBase, Color roadHighlight) {
        // Soft shadow + circular cobblestone roundabout hub
        gc.setFill(Color.rgb(10, 8, 18, 0.35));
        gc.fillOval(cx - 35, cy - 35, 70, 70);

        gc.setFill(inkEdge);
        gc.fillOval(cx - 31, cy - 31, 62, 62);

        gc.setFill(roadBase);
        gc.fillOval(cx - 27, cy - 27, 54, 54);

        gc.setFill(roadHighlight);
        gc.fillOval(cx - 20, cy - 20, 40, 40);

        // Crisp circular stone ring seam + center emblem
        gc.setStroke(Color.rgb(22, 16, 30, 0.42));
        gc.setLineWidth(1.8);
        gc.strokeOval(cx - 20, cy - 20, 40, 40);
        gc.strokeOval(cx - 10, cy - 10, 20, 20);

        gc.setGlobalBlendMode(BlendMode.ADD);
        gc.setStroke(Color.rgb(255, 224, 120, 0.55));
        gc.setLineWidth(2.0);
        gc.strokeOval(cx - 10, cy - 10, 20, 20);
        gc.setGlobalBlendMode(BlendMode.SRC_OVER);
    }

    private void drawSpawnPortal(GraphicsContext gc, double x, double y) {
        if (ResourceLoader.exists("images/prop/spawn_portal.png")) {
            gc.drawImage(ResourceLoader.getImage("images/prop/spawn_portal.png"), x - 34, y - 34, 68, 68);
            return;
        }
        double spin = elapsedTime * 2.8;
        // Dark void core
        gc.setFill(Color.rgb(22, 6, 36, 0.92));
        gc.fillOval(x - 18, y - 24, 36, 48);
        gc.setStroke(Color.web("#14081e"));
        gc.setLineWidth(3);
        gc.strokeOval(x - 18, y - 24, 36, 48);

        // Swirling additive crimson-magenta rift arcs
        gc.setGlobalBlendMode(BlendMode.ADD);
        gc.setStroke(Color.web("#ff3864"));
        gc.setLineWidth(3.2);
        gc.strokeArc(x - 22, y - 28, 44, 56, Math.toDegrees(spin), 140, javafx.scene.shape.ArcType.OPEN);
        gc.setStroke(Color.web("#c74dff"));
        gc.setLineWidth(2.6);
        gc.strokeArc(x - 15, y - 20, 30, 40, -Math.toDegrees(spin * 1.4), 160, javafx.scene.shape.ArcType.OPEN);
        gc.setFill(Color.rgb(255, 110, 165, 0.55));
        gc.fillOval(x - 9, y - 12, 18, 24);
        gc.setGlobalBlendMode(BlendMode.SRC_OVER);
    }

    private void drawPlayerBase(GraphicsContext gc, double x, double y) {
        if (ResourceLoader.exists("images/prop/player_base.png")) {
            gc.drawImage(ResourceLoader.getImage("images/prop/player_base.png"), x - 36, y - 36, 72, 72);
            return;
        }
        // Cel-shaded stone fortress tower with battlements and glowing blue crystal core
        gc.setFill(Color.rgb(12, 10, 22, 0.45));
        gc.fillOval(x - 26, y + 14, 52, 16);

        // Fortress walls
        gc.setFill(Color.web("#58688c"));
        gc.fillRoundRect(x - 22, y - 26, 44, 52, 6, 6);
        gc.setFill(Color.web("#8fa4cc"));
        gc.fillRoundRect(x - 18, y - 22, 18, 44, 4, 4);
        gc.setStroke(Color.web("#161224"));
        gc.setLineWidth(2.8);
        gc.strokeRoundRect(x - 22, y - 26, 44, 52, 6, 6);

        // Battlements (crenellations)
        gc.setFill(Color.web("#b8cae6"));
        for (int by = -28; by <= 16; by += 14) {
            gc.fillRect(x - 26, y + by, 10, 10);
            gc.strokeRect(x - 26, y + by, 10, 10);
        }

        // Glowing blue defense crystal core
        double glow = 11 + Math.sin(elapsedTime * 3.5) * 2.2;
        gc.setGlobalBlendMode(BlendMode.ADD);
        gc.setFill(Color.rgb(80, 205, 255, 0.55));
        gc.fillOval(x - glow, y - glow, glow * 2, glow * 2);
        gc.setGlobalBlendMode(BlendMode.SRC_OVER);

        gc.setFill(Color.web("#7ef2ff"));
        gc.fillPolygon(new double[]{x, x + 9, x, x - 9},
                new double[]{y - 12, y, y + 12, y}, 4);
        gc.setStroke(Color.web("#161224"));
        gc.setLineWidth(2);
        gc.strokePolygon(new double[]{x, x + 9, x, x - 9},
                new double[]{y - 12, y, y + 12, y}, 4);
    }

    /**
     * Measures how bright the map picture is under each tile, once per stage, by sampling a
     * 4 x 4 grid of pixels in the tile. Used to put a darker plate under zones on bright maps.
     *
     * @param image the map picture, may be null or not loaded
     * @return brightness 0 to 1 for each tile, row first; all 0 if the picture cannot be read
     */
    private static double[][] measureTileBrightness(Image image) {
        double[][] result = new double[Constants.MAP_ROWS][Constants.MAP_COLS];
        if (image == null || image.getPixelReader() == null || image.getWidth() <= 0) {
            return result;
        }
        PixelReader reader = image.getPixelReader();
        double sx = image.getWidth() / Constants.MAP_WIDTH;
        double sy = image.getHeight() / Constants.MAP_HEIGHT;
        double t = Constants.TILE_SIZE;
        for (int r = 0; r < Constants.MAP_ROWS; r++) {
            for (int c = 0; c < Constants.MAP_COLS; c++) {
                double sum = 0;
                for (int i = 0; i < 4; i++) {
                    for (int j = 0; j < 4; j++) {
                        int px = (int) Math.min(image.getWidth() - 1, (c * t + (i + 0.5) * t / 4) * sx);
                        int py = (int) Math.min(image.getHeight() - 1, (r * t + (j + 0.5) * t / 4) * sy);
                        sum += reader.getColor(px, py).getBrightness();
                    }
                }
                result[r][c] = sum / 16;
            }
        }
        return result;
    }

    /**
     * Draws the class zones so they stand apart from any map picture:
     * <ol>
     *   <li>a see-through grey plate under each zone tile, a little stronger where the
     *       picture is bright (8% on a dark tile up to 30% on a white one);</li>
     *   <li>a blue (MELEE) or orange (RANGED) fill;</li>
     *   <li>an outline only around the outside of each group of tiles: a grey line
     *       with a thin coloured line inside, so a group reads as one island;</li>
     *   <li>an "M" or "R" badge on a grey circle.</li>
     * </ol>
     * Scenery tiles (no zone) are darkened while the player holds a unit, and the zones get
     * a little stronger.
     */
    private void drawZones(GraphicsContext gc) {
        if (!gameState.hasZones()) {
            return;
        }
        boolean holding = placingType != null;
        double t = Constants.TILE_SIZE;
        for (int r = 0; r < Constants.MAP_ROWS; r++) {
            for (int c = 0; c < Constants.MAP_COLS; c++) {
                ZoneType zone = gameState.getZone(c, r);
                double x = c * t;
                double y = r * t;
                if (zone == null) {
                    if (holding && gameState.canPlace(c, r)) {   // scenery, not road
                        gc.setFill(Color.rgb(40, 40, 48, 0.30));
                        gc.fillRect(x, y, t, t);
                    }
                    continue;
                }
                double plate = 0.08 + 0.22 * Math.max(0, (tileBrightness[r][c] - 0.45) / 0.55);
                gc.setFill(Color.rgb(70, 74, 84, Math.min(0.45, plate + (holding ? 0.08 : 0))));
                gc.fillRect(x, y, t, t);
                Color base = zone == ZoneType.MELEE ? Color.rgb(60, 130, 255) : Color.rgb(255, 140, 30);
                gc.setFill(Color.color(base.getRed(), base.getGreen(), base.getBlue(), holding ? 0.30 : 0.18));
                gc.fillRect(x, y, t, t);
            }
        }
        for (int r = 0; r < Constants.MAP_ROWS; r++) {
            for (int c = 0; c < Constants.MAP_COLS; c++) {
                ZoneType zone = gameState.getZone(c, r);
                if (zone != null) {
                    drawZoneEdges(gc, zone, c, r);
                }
            }
        }
    }

    /**
     * Draws the outline of one zone tile only on sides whose neighbour is not the same zone,
     * then the tile's letter badge.
     */
    private void drawZoneEdges(GraphicsContext gc, ZoneType zone, int c, int r) {
        double t = Constants.TILE_SIZE;
        double x = c * t;
        double y = r * t;
        Color base = zone == ZoneType.MELEE ? Color.rgb(60, 130, 255) : Color.rgb(255, 140, 30);
        boolean top = gameState.getZone(c, r - 1) != zone;
        boolean bottom = gameState.getZone(c, r + 1) != zone;
        boolean left = gameState.getZone(c - 1, r) != zone;
        boolean right = gameState.getZone(c + 1, r) != zone;

        gc.setStroke(Color.rgb(90, 94, 104, 0.55));  // outer grey line
        gc.setLineWidth(3);
        strokeSides(gc, x + 1, y + 1, t - 2, top, bottom, left, right);
        gc.setStroke(Color.color(base.getRed(), base.getGreen(), base.getBlue(), 0.75));  // inner coloured line
        gc.setLineWidth(2);
        strokeSides(gc, x + 3.5, y + 3.5, t - 7, top, bottom, left, right);

        gc.setFill(Color.rgb(70, 74, 84, 0.55));
        gc.fillOval(x + 5, y + 5, 18, 18);
        gc.setStroke(base);
        gc.setLineWidth(1);
        gc.strokeOval(x + 5, y + 5, 18, 18);
        gc.save();
        gc.setFill(base.brighter());
        gc.setFont(Font.font("System", FontWeight.BOLD, 12));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(zone == ZoneType.MELEE ? "M" : "R", x + 14, y + 18.5);
        gc.restore();
    }

    private static void strokeSides(GraphicsContext gc, double x, double y, double size,
                                    boolean top, boolean bottom, boolean left, boolean right) {
        if (top) {
            gc.strokeLine(x, y, x + size, y);
        }
        if (bottom) {
            gc.strokeLine(x, y + size, x + size, y + size);
        }
        if (left) {
            gc.strokeLine(x, y, x, y + size);
        }
        if (right) {
            gc.strokeLine(x + size, y, x + size, y + size);
        }
    }

    private void drawPlacementOverlay(GraphicsContext gc) {
        gc.setStroke(Color.rgb(255, 255, 255, 0.12));
        gc.setLineWidth(1);
        for (int c = 0; c <= Constants.MAP_COLS; c++) {
            gc.strokeLine(c * Constants.TILE_SIZE, 0, c * Constants.TILE_SIZE, Constants.MAP_HEIGHT);
        }
        for (int r = 0; r <= Constants.MAP_ROWS; r++) {
            gc.strokeLine(0, r * Constants.TILE_SIZE, Constants.MAP_WIDTH, r * Constants.TILE_SIZE);
        }

        if (hoverCol >= 0 && hoverCol < Constants.MAP_COLS
                && hoverRow >= 0 && hoverRow < Constants.MAP_ROWS) {
            boolean valid = gameState.canPlace(placingType, hoverCol, hoverRow)
                    && gameState.getMoney() >= placingType.getCost()
                    && gameState.getPlacedCount(placingType.getLine())
                        < gameState.getUnitLimit(placingType.getLine());
            double tx = hoverCol * Constants.TILE_SIZE;
            double ty = hoverRow * Constants.TILE_SIZE;
            double cx = GridMap.centerX(hoverCol);
            double cy = GridMap.centerY(hoverRow);

            double previewRange = switch (placingType.getLine()) {
                case SWORDSMAN -> 96;
                case ARCHER -> 220;
                case MAGE -> 160;
                case SUPPORT -> 150;
            };
            drawRangeCircle(gc, cx, cy, previewRange,
                    valid ? Color.rgb(90, 240, 150, 0.16) : Color.rgb(255, 70, 90, 0.16),
                    valid ? Color.web("#6effa8") : Color.web("#ff5e78"));

            gc.setFill(valid ? Color.rgb(80, 240, 140, 0.35) : Color.rgb(255, 65, 90, 0.38));
            gc.fillRect(tx + 2, ty + 2, Constants.TILE_SIZE - 4, Constants.TILE_SIZE - 4);

            String sheetPath = ResourceLoader.sheetPath(placingType.getSpriteKey());
            gc.setGlobalAlpha(0.76);
            if (ResourceLoader.exists(sheetPath)) {
                Image sheet = ResourceLoader.getImage(sheetPath);
                gc.drawImage(sheet, 0, 0, sheet.getWidth() / 4.0, sheet.getHeight() / 3.0,
                        cx - 38, cy - 42, 76, 76);
            } else {
                Image ghost = ResourceLoader.getImage(ResourceLoader.spritePath(placingType.getSpriteKey()));
                gc.drawImage(ghost, cx - 36, cy - 40, 72, 72);
            }
            gc.setGlobalAlpha(1.0);
        }
    }

    private void drawRangeCircle(GraphicsContext gc, double cx, double cy, double range,
                                 Color fill, Color stroke) {
        gc.setFill(fill);
        gc.fillOval(cx - range, cy - range, range * 2, range * 2);
        gc.setStroke(stroke);
        gc.setLineWidth(2);
        gc.strokeOval(cx - range, cy - range, range * 2, range * 2);
    }

    private void drawUnit(GraphicsContext gc, Unit u) {
        double size = 76;
        if (u == selectedUnit) {
            gc.setStroke(Color.web("#ffe066"));
            gc.setLineWidth(3);
            gc.strokeOval(u.getX() - 30, u.getY() - 18, 60, 38);
        }

        // Level 2/3 upgrade aura ring under hero
        if (u.getLevel() >= 2) {
            gc.setGlobalBlendMode(BlendMode.ADD);
            gc.setStroke(u.getLevel() == 3 ? Color.rgb(255, 215, 70, 0.7) : Color.rgb(110, 210, 255, 0.55));
            gc.setLineWidth(2.4);
            gc.strokeOval(u.getX() - 28, u.getY() + 8, 56, 16);
            gc.setGlobalBlendMode(BlendMode.SRC_OVER);
        }

        double dropOffset = 0;
        Double dropLeft = unitDropBounce.get(u);
        if (dropLeft != null && dropLeft > 0) {
            double k = dropLeft / 0.28;
            dropOffset = -Math.sin(k * Math.PI) * 26.0;
        }

        String sheetPath = ResourceLoader.sheetPath(u.getSpriteKey());
        if (ResourceLoader.exists(sheetPath)) {
            SpriteAnimation anim = unitAnims.computeIfAbsent(u,
                    k -> new SpriteAnimation(4, 3, SpriteAnimation.ROW_IDLE, 5.0));
            anim.draw(gc, ResourceLoader.getImage(sheetPath),
                    u.getX() - size / 2, u.getY() - size / 2 - 6 + dropOffset, size, size);
        } else {
            Image sprite = ResourceLoader.getImage(ResourceLoader.spritePath(u.getSpriteKey()));
            gc.drawImage(sprite, u.getX() - size / 2, u.getY() - size / 2 - 6 + dropOffset, size, size);
        }

        if (u.getLevel() > 1) {
            gc.setFill(Color.web("#ffe066"));
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText("★".repeat(u.getLevel()), u.getX(), u.getY() - 38);
        }

        if (u.getBuffMultiplier() > 1.01) {
            gc.setStroke(Color.rgb(255, 220, 110, 0.70));
            gc.setLineWidth(1.6);
            gc.strokeOval(u.getX() - 24, u.getY() + 10, 48, 14);
        }
    }

    private void drawEnemy(GraphicsContext gc, Enemy e) {
        boolean isBoss = e instanceof BossEnemy;
        double baseSize = isBoss ? 92 : (e.getSpriteKey().contains("tiny") ? 36
                : (e.getSpriteKey().contains("small") ? 46 : 58));
        double hover = e.isFlying() ? 10 + Math.sin(elapsedTime * 5.0) * 3.0 : 0;

        double drawX = e.getX() - baseSize / 2;
        double drawY = e.getY() - baseSize / 2 - hover;

        // Mirror the enemy art left<->right around the enemy's centre x,
        // because the sprite files face the opposite way to how enemies walk.
        gc.save();
        gc.translate(e.getX(), 0);
        gc.scale(-1, 1);
        gc.translate(-e.getX(), 0);
        String sheetPath = ResourceLoader.sheetPath(e.getSpriteKey());
        if (ResourceLoader.exists(sheetPath)) {
            SpriteAnimation anim = enemyAnims.computeIfAbsent(e,
                    k -> new SpriteAnimation(4, 1, SpriteAnimation.ROW_WALK, isBoss ? 6.0 : 8.5));
            anim.draw(gc, ResourceLoader.getImage(sheetPath), drawX, drawY, baseSize, baseSize);
        } else {
            Image sprite = ResourceLoader.getImage(ResourceLoader.spritePath(e.getSpriteKey()));
            gc.drawImage(sprite, drawX, drawY, baseSize, baseSize);
        }
        gc.restore();

        // Hit Flash (bright additive white flash when struck!)
        Double flash = enemyHitFlash.get(e);
        if (flash != null && flash > 0) {
            gc.setGlobalBlendMode(BlendMode.ADD);
            gc.setFill(Color.color(1, 1, 1, Math.min(0.85, flash * 9.0)));
            gc.fillOval(e.getX() - baseSize * 0.36, e.getY() - baseSize * 0.36 - hover,
                    baseSize * 0.72, baseSize * 0.72);
            gc.setGlobalBlendMode(BlendMode.SRC_OVER);
        }

        if (e instanceof ShieldEnemy shield && shield.getShieldHits() > 0) {
            gc.setStroke(Color.web("#7ae8ff"));
            gc.setLineWidth(2.6);
            gc.strokeOval(e.getX() - 28, e.getY() - 28 - hover, 56, 56);
        }

        boolean slowed = false;
        boolean burning = false;
        boolean stunned = false;
        for (StatusEffect eff : e.getEffects()) {
            if (eff instanceof SlowEffect) {
                slowed = true;
            } else if (eff instanceof BurnEffect) {
                burning = true;
            } else if (eff instanceof StunEffect) {
                stunned = true;
            }
        }
        if (slowed) {
            gc.setStroke(Color.rgb(90, 210, 255, 0.85));
            gc.setLineWidth(2.2);
            gc.strokeOval(e.getX() - 22, e.getY() + 8, 44, 14);
        }
        if (burning) {
            gc.setFill(Color.rgb(255, 115, 45, 0.85));
            gc.fillOval(e.getX() + 14, drawY + 6, 9, 9);
        }
        if (stunned) {
            gc.setFill(Color.web("#ffe85c"));
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText("✦ STUN", e.getX(), drawY - 12);
        }

        double barW = isBoss ? 74 : 42;
        double barH = isBoss ? 7 : 5;
        double bx = e.getX() - barW / 2;
        double by = drawY - 8;
        double ratio = Math.max(0, Math.min(1.0, (double) e.getHp() / e.getMaxHp()));
        gc.setFill(Color.rgb(18, 14, 30, 0.85));
        gc.fillRect(bx - 1, by - 1, barW + 2, barH + 2);
        gc.setFill(ratio > 0.45 ? Color.web("#5ee887") : (ratio > 0.2 ? Color.web("#ffd15c") : Color.web("#ff5268")));
        gc.fillRect(bx, by, barW * ratio, barH);
    }

    private void drawProjectile(GraphicsContext gc, Projectile p) {
        // Luminous glowing comet trail behind arrow!
        Enemy target = p.getTarget();
        if (target != null) {
            double dx = target.getX() - p.getX();
            double dy = target.getY() - p.getY();
            double len = Math.hypot(dx, dy);
            if (len > 1) {
                double ux = dx / len;
                double uy = dy / len;
                gc.setGlobalBlendMode(BlendMode.ADD);
                gc.setStroke(Color.rgb(110, 235, 255, 0.78));
                gc.setLineWidth(5);
                gc.strokeLine(p.getX(), p.getY(), p.getX() - ux * 26, p.getY() - uy * 26);
                gc.setStroke(Color.rgb(255, 255, 255, 0.9));
                gc.setLineWidth(2);
                gc.strokeLine(p.getX(), p.getY(), p.getX() - ux * 16, p.getY() - uy * 16);
                gc.setGlobalBlendMode(BlendMode.SRC_OVER);
            }
        }
        Image arrow = ResourceLoader.getImage(ResourceLoader.spritePath(p.getSpriteKey()));
        gc.drawImage(arrow, p.getX() - 12, p.getY() - 12, 24, 24);
    }

    private void drawEffects(GraphicsContext gc) {
        // 1. Additive Weapon & Skill VFX (Slash Arcs, Beams, Pillars, Shockwave Rings)
        gc.setGlobalBlendMode(BlendMode.ADD);

        for (PillarEffect p : pillarEffects) {
            double progress = p.age / p.duration;
            double alpha = Math.max(0, 1.0 - progress);
            double w = p.width * (1.0 - progress * 0.45);
            gc.setFill(Color.color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), alpha * 0.55));
            gc.fillRect(p.x - w / 2, 0, w, p.y + 20);
            gc.setFill(Color.color(1, 1, 1, alpha * 0.65));
            gc.fillRect(p.x - w * 0.2, 0, w * 0.4, p.y + 15);
        }

        for (RingEffect r : ringEffects) {
            double progress = r.age / r.duration;
            double radius = r.maxRadius * progress;
            double alpha = Math.max(0, 1.0 - progress);
            gc.setGlobalAlpha(alpha);
            gc.setStroke(r.color);
            gc.setLineWidth((r.glow ? 6.0 : 3.5) * (1.0 - progress * 0.5));
            gc.strokeOval(r.x - radius, r.y - radius, radius * 2, radius * 2);
            if (r.glow) {
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(2.0);
                gc.strokeOval(r.x - radius * 0.85, r.y - radius * 0.85, radius * 1.7, radius * 1.7);
            }
        }

        for (SlashEffect s : slashEffects) {
            double progress = s.age / s.duration;
            double alpha = Math.max(0, 1.0 - progress);
            gc.setGlobalAlpha(alpha);
            if (s.whirlwind) {
                double spin = progress * 360.0;
                for (int k = 0; k < 3; k++) {
                    double r = s.radius * (0.55 + k * 0.22);
                    gc.setStroke(k == 1 ? Color.WHITE : s.color);
                    gc.setLineWidth(8 - k * 2);
                    gc.strokeArc(s.x - r, s.y - r, r * 2, r * 2, spin + k * 120, 150,
                            javafx.scene.shape.ArcType.OPEN);
                }
            } else {
                double deg = -Math.toDegrees(s.angle);
                double r = s.radius * (0.75 + progress * 0.35);
                gc.setStroke(s.color);
                gc.setLineWidth(10 * (1.0 - progress * 0.4));
                gc.strokeArc(s.x - r, s.y - r, r * 2, r * 2, deg - 55, 110,
                        javafx.scene.shape.ArcType.OPEN);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(3.5);
                gc.strokeArc(s.x - r * 0.92, s.y - r * 0.92, r * 1.84, r * 1.84, deg - 48, 96,
                        javafx.scene.shape.ArcType.OPEN);
            }
        }

        for (BeamEffect b : beamEffects) {
            double progress = b.age / b.duration;
            double alpha = Math.max(0, 1.0 - progress);
            gc.setGlobalAlpha(alpha);
            gc.setStroke(b.color);
            gc.setLineWidth(b.width * (1.0 - progress * 0.5));
            gc.strokeLine(b.x1, b.y1, b.x2, b.y2);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(b.width * 0.35);
            gc.strokeLine(b.x1, b.y1, b.x2, b.y2);
        }

        // 2. Particles (additive sparks + normal ambient petals/dust)
        for (Particle p : particles) {
            double alpha = Math.max(0, 1.0 - (p.age / p.duration));
            gc.setGlobalBlendMode(p.additive ? BlendMode.ADD : BlendMode.SRC_OVER);
            gc.setGlobalAlpha(alpha);
            gc.setFill(p.color);
            gc.fillOval(p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
        }

        gc.setGlobalBlendMode(BlendMode.SRC_OVER);
        gc.setGlobalAlpha(1.0);

        // 3. Floating Damage & Gold Numbers
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        gc.setTextAlign(TextAlignment.CENTER);
        for (FloatingText ft : floatingTexts) {
            double alpha = Math.max(0, 1.0 - (ft.age / ft.duration));
            gc.setGlobalAlpha(alpha);
            gc.setFill(Color.rgb(0, 0, 0, 0.75));
            gc.fillText(ft.text, ft.x + 1, ft.y + 1);
            gc.setFill(ft.color);
            gc.fillText(ft.text, ft.x, ft.y);
        }
        gc.setGlobalAlpha(1.0);
    }

    private void drawBossHpBar(GraphicsContext gc) {
        BossEnemy activeBoss = null;
        for (Enemy e : gameState.getEnemies()) {
            if (e instanceof BossEnemy boss && !boss.isDead()) {
                activeBoss = boss;
                break;
            }
        }
        if (activeBoss == null) {
            return;
        }
        double barW = 460;
        double barH = 18;
        double x = (Constants.MAP_WIDTH - barW) / 2.0;
        double y = 56;
        double ratio = Math.max(0, Math.min(1.0, (double) activeBoss.getHp() / activeBoss.getMaxHp()));

        gc.setFill(Color.rgb(20, 10, 28, 0.88));
        gc.fillRoundRect(x - 10, y - 22, barW + 20, barH + 30, 12, 12);
        gc.setStroke(Color.web("#ff4d79"));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x - 10, y - 22, barW + 20, barH + 30, 12, 12);

        gc.setFill(Color.web("#ff8fa8"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("DEMON OVERLORD  -  " + activeBoss.getHp() + " / " + activeBoss.getMaxHp() + " HP",
                Constants.MAP_WIDTH / 2.0, y - 6);

        gc.setFill(Color.rgb(50, 20, 35));
        gc.fillRoundRect(x, y, barW, barH, 8, 8);
        gc.setFill(Color.web("#ff3864"));
        gc.fillRoundRect(x, y, barW * ratio, barH, 8, 8);
    }

    private static final class FloatingText {
        final double x;
        double y;
        final String text;
        final Color color;
        final double duration = 0.75;
        double age;

        FloatingText(double x, double y, String text, Color color) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.color = color;
        }
    }

    private static final class RingEffect {
        final double x;
        final double y;
        final Color color;
        final double maxRadius;
        final double duration;
        final boolean glow;
        double age;

        RingEffect(double x, double y, Color color, double maxRadius, double duration, boolean glow) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.maxRadius = maxRadius;
            this.duration = duration;
            this.glow = glow;
        }
    }

    private static final class SlashEffect {
        final double x;
        final double y;
        final double angle;
        final double radius;
        final Color color;
        final double duration;
        final boolean whirlwind;
        double age;

        SlashEffect(double x, double y, double angle, double radius, Color color, double duration, boolean whirlwind) {
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.radius = radius;
            this.color = color;
            this.duration = duration;
            this.whirlwind = whirlwind;
        }
    }

    private static final class BeamEffect {
        final double x1;
        final double y1;
        final double x2;
        final double y2;
        final Color color;
        final double duration;
        final double width;
        double age;

        BeamEffect(double x1, double y1, double x2, double y2, Color color, double duration, double width) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.color = color;
            this.duration = duration;
            this.width = width;
        }
    }

    private static final class PillarEffect {
        final double x;
        final double y;
        final Color color;
        final double width;
        final double duration;
        double age;

        PillarEffect(double x, double y, Color color, double width, double duration) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.width = width;
            this.duration = duration;
        }
    }

    private static final class Particle {
        double x;
        double y;
        final double vx;
        final double vy;
        final double size;
        final Color color;
        final double duration;
        final boolean additive;
        double age;

        Particle(double x, double y, double vx, double vy, double size, Color color, double duration, boolean additive) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.color = color;
            this.duration = duration;
            this.additive = additive;
        }
    }
}
