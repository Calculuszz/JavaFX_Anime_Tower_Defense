package animetd.gui;

import animetd.data.PlayerProfile;
import animetd.data.StageData;
import animetd.data.StageId;
import animetd.entity.BossEnemy;
import animetd.entity.Enemy;
import animetd.entity.Projectile;
import animetd.entity.ShieldEnemy;
import animetd.entity.Unit;
import animetd.entity.UnitType;
import animetd.entity.effect.BurnEffect;
import animetd.entity.effect.SlowEffect;
import animetd.entity.effect.StatusEffect;
import animetd.entity.effect.StunEffect;
import animetd.logic.GameState;
import animetd.logic.GameStatus;
import animetd.logic.GridMap;
import animetd.logic.PlaceResult;
import animetd.sound.SoundManager;
import animetd.util.Constants;
import animetd.util.ResourceLoader;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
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
 * <p>Runs a 60 FPS {@link AnimationTimer} with delta time, renders multi-path stage maps,
 * animated unit and enemy sprites, status effects, skill bursts, floating damage numbers,
 * a dedicated Boss HP bar, a full bottom HUD with placement cards and unit inspector,
 * plus Pause, Settings, and Victory/Defeat overlays.</p>
 */
public class GameScene extends BaseScene {

    private static final double MAX_DT_SECONDS = 0.05;
    private static final double TOAST_DURATION_SECONDS = 2.0;

    private StageId currentStageId = StageId.STAGE_1;
    private StageData currentStageData;
    private GameState gameState;
    private Image mapBackground;

    // Rendering & loop
    private Canvas canvas;
    private AnimationTimer loop;
    private long lastNanos;
    private double elapsedTime;
    private int fpsFrames;
    private long fpsWindowStart;
    private int currentFps;

    // Selection & interaction state
    private UnitType placingType;
    private Unit selectedUnit;
    private int hoverCol = -1;
    private int hoverRow = -1;
    private boolean resultShown;
    private boolean bossMusicActive;

    // Visual effects tracked purely on the GUI side (no changes needed in logic)
    private final Map<Enemy, Integer> lastEnemyHp = new IdentityHashMap<>();
    private final Map<Unit, Boolean> lastUnitCanAttack = new IdentityHashMap<>();
    private final Map<Unit, Boolean> lastUnitSkillReady = new IdentityHashMap<>();
    private final Map<Unit, Double> unitAttackPulse = new IdentityHashMap<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<RingEffect> ringEffects = new ArrayList<>();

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
    private final List<VBox> unitCardNodes = new ArrayList<>();
    private VBox inspectorBox;
    private Label inspectorTitle;
    private Label inspectorStats;
    private Label inspectorSkill;
    private Button upgradeBtn;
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

        // Map stack (canvas + floating top HUD + toast)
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

        // Bottom HUD (144 px tall)
        HBox hudBar = buildBottomHud();
        mainLayout.setBottom(hudBar);

        getRoot().getChildren().add(mainLayout);

        // Overlays
        AppContext ctx = getContext();
        pausePane = new PausePane(
                ctx,
                this::resumeGame,
                this::restartStage,
                this::openSettingsFromPause,
                () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        pausePane.setVisible(false);

        settingsPane = new SettingsPane(ctx, this::closeSettingsToPause, null);
        settingsPane.setVisible(false);

        resultPane = new ResultPane(
                ctx,
                this::restartStage,
                this::startNextStage,
                () -> getSceneManager().switchTo(SceneId.STAGE_SELECT),
                () -> getSceneManager().switchTo(SceneId.MAIN_MENU));
        resultPane.setVisible(false);

        getRoot().getChildren().addAll(pausePane, settingsPane, resultPane);

        // Keyboard shortcuts on root
        getRoot().setFocusTraversable(true);
        getRoot().setOnKeyPressed(e -> handleKeyPress(e.getCode()));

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

        moneyLabel = new Label("$ 300");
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

        speedBtn = new Button("Speed: 1x");
        speedBtn.getStyleClass().add("action-button");
        speedBtn.setStyle("-fx-padding: 5 12; -fx-font-size: 13px;");
        speedBtn.setOnAction(e -> {
            playClickSound();
            toggleSpeed();
        });

        Button pauseBtn = new Button("⏸ Pause");
        pauseBtn.getStyleClass().add("action-button");
        pauseBtn.setStyle("-fx-padding: 5 12; -fx-font-size: 13px;");
        pauseBtn.setOnAction(e -> {
            playClickSound();
            pauseGame();
        });

        HBox bar = new HBox(16, stageTitleLabel, hpLabel, moneyLabel, waveLabel, fpsLabel,
                spacer, nextWaveBtn, speedBtn, pauseBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 16, 8, 16));
        bar.setMaxHeight(46);
        bar.setStyle("-fx-background-color: rgba(14, 12, 34, 0.82); "
                + "-fx-border-color: transparent transparent rgba(110, 100, 210, 0.5) transparent;");
        return bar;
    }

    private HBox buildBottomHud() {
        HBox hud = new HBox(16);
        hud.getStyleClass().add("hud-bar");
        hud.setPrefSize(Constants.MAP_WIDTH, Constants.HUD_HEIGHT);
        hud.setMaxHeight(Constants.HUD_HEIGHT);
        hud.setPadding(new Insets(10, 18, 10, 18));
        hud.setAlignment(Pos.CENTER_LEFT);

        unitCardsBox = new HBox(12);
        unitCardsBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Selected unit inspector on right side of HUD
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

        inspectorBox = new VBox(5, inspectorTitle, inspectorStats, inspectorSkill, inspectorBtns);
        inspectorBox.setPrefWidth(430);
        inspectorBox.setAlignment(Pos.CENTER_LEFT);
        inspectorBox.setVisible(false);
        inspectorBox.setManaged(false);

        hintLabel = new Label("Tip: Click a hero card [1-4] and place on a green tile.\n"
                + "Right-click or ESC cancels placement. Click a deployed hero to Upgrade / Sell / Change Target.");
        hintLabel.setStyle("-fx-text-fill: #b9c4e8; -fx-font-size: 13px;");
        hintLabel.setWrapText(true);
        hintLabel.setPrefWidth(430);

        StackPane rightPanel = new StackPane(hintLabel, inspectorBox);
        rightPanel.setPrefWidth(430);
        rightPanel.setAlignment(Pos.CENTER_LEFT);

        hud.getChildren().addAll(unitCardsBox, spacer, rightPanel);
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
                ringEffects.add(new RingEffect(GridMap.centerX(col), GridMap.centerY(row),
                        Color.web("#7effb2"), 42, 0.35));
                selectedUnit = gameState.getUnitAt(col, row);
                placingType = null;
                updateUnitCardSelection();
                refreshInspector();
            }
            case NOT_ENOUGH_MONEY -> showToast("Not enough money for " + placingType.getDisplayName() + "!");
            case OCCUPIED -> showToast("That tile is already occupied!");
            case NOT_BUILDABLE -> showToast("Cannot deploy on the road!");
            case NOT_IN_TEAM -> showToast("Unit is not in your active team!");
        }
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
        gameState = ctx != null
                ? new GameState(data, ctx.getProfile().getTeam())
                : new GameState(data);
        mapBackground = ResourceLoader.getImage(StageSelectScene.stageBackgroundPath(stageId));

        placingType = null;
        selectedUnit = null;
        resultShown = false;
        bossMusicActive = false;
        lastEnemyHp.clear();
        lastUnitCanAttack.clear();
        lastUnitSkillReady.clear();
        unitAttackPulse.clear();
        floatingTexts.clear();
        ringEffects.clear();
        toastTimer = 0;
        toastLabel.setVisible(false);
        pausePane.setVisible(false);
        settingsPane.setVisible(false);
        resultPane.setVisible(false);

        stageTitleLabel.setText("Stage " + stageId.getNumber() + ": " + stageId.getName());
        speedBtn.setText("Speed: 1x");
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
        List<UnitType> team = gameState.getTeamTypes();
        for (int i = 0; i < team.size(); i++) {
            UnitType type = team.get(i);
            int slotNum = i + 1;
            String color = rarityColorHex(type.getRarity());

            VBox card = new VBox(3);
            card.getStyleClass().add("unit-card");
            card.setPrefWidth(175);
            card.setPrefHeight(118);
            card.setAlignment(Pos.CENTER);
            card.setStyle("-fx-border-color: " + color + ";");

            ImageView sprite = new ImageView(
                    ResourceLoader.getImage(ResourceLoader.spritePath(type.getSpriteKey())));
            sprite.setFitWidth(54);
            sprite.setFitHeight(54);
            sprite.setPreserveRatio(true);

            Label name = new Label("[" + slotNum + "] " + type.getDisplayName());
            name.setStyle("-fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: bold;");

            Label cost = new Label("$" + type.getCost() + "  •  DMG " + type.getDamage());
            cost.setStyle("-fx-text-fill: #ffe285; -fx-font-size: 11px; -fx-font-weight: bold;");

            Label rarityTag = new Label(type.getRarity().name() + " " + type.getLine().name());
            rarityTag.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 10px; -fx-font-weight: bold;");

            card.getChildren().addAll(sprite, name, cost, rarityTag);

            Tooltip tip = new Tooltip(buildUnitTooltip(type));
            tip.setShowDelay(javafx.util.Duration.millis(180));
            Tooltip.install(card, tip);

            card.setOnMouseClicked(e -> {
                playClickSound();
                selectPlacingType(type);
            });

            unitCardNodes.add(card);
            unitCardsBox.getChildren().add(card);
        }
    }

    private static String buildUnitTooltip(UnitType type) {
        String role = switch (type.getLine()) {
            case SWORDSMAN -> "Melee high damage. Skill: Whirlwind Slash (AoE).";
            case ARCHER -> "Long-range single target. Hits Flying enemies! Skill: Piercing Volley.";
            case MAGE -> "Magic AoE (ignores armor, hits Flying). Skill: Elemental Blast (Slow/Burn).";
            case SUPPORT -> "Buffs nearby allies' damage. Skill: Generates bonus Gold!";
        };
        return type.getDisplayName() + " (" + type.getRarity() + " " + type.getLine() + ")\n"
                + "Deploy Cost: $" + type.getCost() + "  |  Base DMG: " + type.getDamage() + "\n"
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
        for (int i = 0; i < unitCardNodes.size() && i < team.size(); i++) {
            VBox card = unitCardNodes.get(i);
            card.getStyleClass().remove("unit-card-selected");
            if (team.get(i) == placingType) {
                card.getStyleClass().add("unit-card-selected");
            }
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
        inspectorTitle.setText(name + "  [" + selectedUnit.getRarity() + "]  Lv."
                + selectedUnit.getLevel() + "/" + Unit.MAX_LEVEL);
        inspectorStats.setText(String.format("DMG: %d (x%.2f)  |  Range: %.0f  |  Hits Air: %s",
                selectedUnit.getDamage(), selectedUnit.getBuffMultiplier(),
                selectedUnit.getRange(), selectedUnit.canHitFlying() ? "Yes" : "No"));
        inspectorSkill.setText(selectedUnit.isSkillReady()
                ? "Auto-Skill: READY (triggers on enemy)"
                : String.format("Auto-Skill: Recharging (CD %.0fs)", selectedUnit.getSkillCooldown()));

        if (selectedUnit.canUpgrade()) {
            int cost = selectedUnit.getUpgradeCost();
            upgradeBtn.setText("Upgrade ($" + cost + ")");
            upgradeBtn.setDisable(gameState.getMoney() < cost);
        } else {
            upgradeBtn.setText("MAX LEVEL");
            upgradeBtn.setDisable(true);
        }
        targetBtn.setText("Target: " + selectedUnit.getTargetMode());
        sellBtn.setText("Sell (+$" + selectedUnit.getSellValue() + ")");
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
                    Color.web("#ffe066"), 54, 0.45));
            floatingTexts.add(new FloatingText(selectedUnit.getX(), selectedUnit.getY() - 28,
                    "LV " + selectedUnit.getLevel() + "!", Color.web("#ffe066")));
            refreshInspector();
        } else {
            showToast("Cannot upgrade right now!");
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
            floatingTexts.add(new FloatingText(ux, uy - 16, "+$" + refund, Color.web("#7effb2")));
            selectedUnit = null;
            refreshInspector();
        }
    }

    private void toggleSpeed() {
        if (gameState == null) {
            return;
        }
        gameState.toggleSpeed();
        speedBtn.setText(gameState.getSpeed() > 1.5 ? "Speed: 2x" : "Speed: 1x");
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

    // ==================== GAME LOOP & EVENT DETECTION ====================

    private void tick(long now) {
        if (lastNanos == 0) {
            lastNanos = now;
            fpsWindowStart = now;
            return;
        }
        double dt = Math.min(MAX_DT_SECONDS, (now - lastNanos) / 1_000_000_000.0);
        lastNanos = now;

        // FPS tracking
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
            elapsedTime += dt * gameState.getSpeed();

            // Snapshot state before update to detect attacks, skills, damage & deaths
            snapshotBeforeUpdate();
            gameState.update(dt);
            detectCombatEvents(dt);
            checkBossMusic();
        }

        updateVisualEffects(dt);
        refreshTopHud();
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

    private void detectCombatEvents(double dt) {
        AppContext ctx = getContext();
        List<Enemy> alive = gameState.getEnemies();

        // Detect HP loss on surviving enemies -> floating damage numbers
        for (Enemy e : alive) {
            Integer prev = lastEnemyHp.put(e, e.getHp());
            if (prev != null && e.getHp() < prev) {
                int dmg = prev - e.getHp();
                floatingTexts.add(new FloatingText(
                        e.getX() + (Math.random() - 0.5) * 16,
                        e.getY() - 22,
                        "-" + dmg,
                        dmg >= 40 ? Color.web("#ffbe3b") : Color.WHITE));
            }
        }

        // Detect removed enemies (killed vs reached end)
        Iterator<Map.Entry<Enemy, Integer>> it = lastEnemyHp.entrySet().iterator();
        while (it.hasNext()) {
            Enemy e = it.next().getKey();
            if (!alive.contains(e)) {
                if (e.isDead()) {
                    ringEffects.add(new RingEffect(e.getX(), e.getY(), Color.web("#ff7a90"), 34, 0.28));
                    floatingTexts.add(new FloatingText(e.getX(), e.getY() - 26,
                            "+$" + e.getReward(), Color.web("#ffe066")));
                    if (ctx != null) {
                        ctx.getSoundManager().playSfx(SoundManager.Sfx.ENEMY_DIE);
                    }
                }
                it.remove();
            }
        }

        // Detect unit attacks & skill triggers
        for (Unit u : gameState.getUnits()) {
            boolean wasCanAttack = Boolean.TRUE.equals(lastUnitCanAttack.get(u));
            boolean wasSkillReady = Boolean.TRUE.equals(lastUnitSkillReady.get(u));

            if (wasCanAttack && !u.canAttack()) {
                unitAttackPulse.put(u, 0.16);
                if (ctx != null) {
                    ctx.getSoundManager().playSfx(SoundManager.Sfx.ATTACK);
                }
            }
            if (wasSkillReady && !u.isSkillReady()) {
                Color skillColor = Color.web(rarityColorHex(u.getRarity()));
                ringEffects.add(new RingEffect(u.getX(), u.getY(), skillColor, u.getRange() * 0.65, 0.45));
                floatingTexts.add(new FloatingText(u.getX(), u.getY() - 32, "SKILL!", skillColor));
                if (ctx != null) {
                    ctx.getSoundManager().playSfx(SoundManager.Sfx.SKILL);
                }
            }
            Double pulse = unitAttackPulse.get(u);
            if (pulse != null && pulse > 0) {
                unitAttackPulse.put(u, Math.max(0, pulse - dt));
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
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.BOSS);
        }
    }

    private void updateVisualEffects(double dt) {
        Iterator<FloatingText> ftIt = floatingTexts.iterator();
        while (ftIt.hasNext()) {
            FloatingText ft = ftIt.next();
            ft.age += dt;
            ft.y -= 36 * dt;
            if (ft.age >= ft.duration) {
                ftIt.remove();
            }
        }
        Iterator<RingEffect> rIt = ringEffects.iterator();
        while (rIt.hasNext()) {
            RingEffect r = rIt.next();
            r.age += dt;
            if (r.age >= r.duration) {
                rIt.remove();
            }
        }
    }

    private void refreshTopHud() {
        hpLabel.setText("♥ " + gameState.getBaseHp() + "/" + gameState.getMaxBaseHp());
        moneyLabel.setText("$ " + gameState.getMoney());
        waveLabel.setText("Wave " + gameState.getCurrentWave() + "/" + gameState.getTotalWaves());
        fpsLabel.setText(currentFps + " FPS");

        double breakLeft = gameState.getBreakTimeLeft();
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
        boolean won = gameState.getStatus() == GameStatus.WON;
        int stars = won ? PlayerProfile.starsFor(gameState.getBaseHp()) : 0;
        int gemsEarned = 0;

        AppContext ctx = getContext();
        if (ctx != null) {
            if (won) {
                gemsEarned = ctx.getProfile().recordClear(currentStageId, gameState.getBaseHp());
                ctx.saveProfile();
                ctx.getSoundManager().playSfx(SoundManager.Sfx.VICTORY);
            } else {
                ctx.getSoundManager().playSfx(SoundManager.Sfx.DEFEAT);
            }
        }

        resultPane.showResult(won, currentStageId, gameState.getCurrentWave(),
                gameState.getTotalWaves(), gameState.getBaseHp(), gameState.getMaxBaseHp(),
                stars, gemsEarned);
    }

    // ==================== CANVAS RENDERING ====================

    private void render() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, Constants.MAP_WIDTH, Constants.MAP_HEIGHT);

        // 1. Background image
        if (mapBackground != null) {
            gc.drawImage(mapBackground, 0, 0, Constants.MAP_WIDTH, Constants.MAP_HEIGHT);
        }

        // 2. Roads
        drawPaths(gc);

        // 3. Placement grid & hover preview
        if (placingType != null) {
            drawPlacementOverlay(gc);
        }

        // 4. Selected unit range circle
        if (selectedUnit != null) {
            drawRangeCircle(gc, selectedUnit.getX(), selectedUnit.getY(),
                    selectedUnit.getRange(), Color.rgb(255, 224, 102, 0.18), Color.web("#ffe066"));
        }

        // 5. Units
        for (Unit u : gameState.getUnits()) {
            drawUnit(gc, u);
        }

        // 6. Enemies
        for (Enemy e : gameState.getEnemies()) {
            drawEnemy(gc, e);
        }

        // 7. Projectiles
        for (Projectile p : gameState.getProjectiles()) {
            drawProjectile(gc, p);
        }

        // 8. Visual effects (skill rings & floating damage numbers)
        drawEffects(gc);

        // 9. Boss HP Bar (if a boss is alive)
        drawBossHpBar(gc);
    }

    private void drawPaths(GraphicsContext gc) {
        Color borderCol = switch (currentStageId) {
            case STAGE_1 -> Color.web("#5e4730");
            case STAGE_2 -> Color.web("#664329");
            case STAGE_3 -> Color.web("#591c2f");
        };
        Color roadCol = switch (currentStageId) {
            case STAGE_1 -> Color.web("#c7a677");
            case STAGE_2 -> Color.web("#d6a972");
            case STAGE_3 -> Color.web("#423045");
        };

        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);

        if (currentStageData == null) {
            return;
        }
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

            gc.setStroke(borderCol);
            gc.setLineWidth(54);
            gc.strokePolyline(xs, ys, pts.length);

            gc.setStroke(roadCol);
            gc.setLineWidth(44);
            gc.strokePolyline(xs, ys, pts.length);

            // Subtle dashed center guideline
            gc.setStroke(Color.rgb(255, 255, 255, 0.16));
            gc.setLineWidth(2);
            gc.setLineDashes(10, 10);
            gc.strokePolyline(xs, ys, pts.length);
            gc.setLineDashes();

            // Start portal marker
            double sx = Math.max(22, Math.min(Constants.MAP_WIDTH - 22, xs[0]));
            double sy = Math.max(22, Math.min(Constants.MAP_HEIGHT - 22, ys[0]));
            gc.setFill(Color.rgb(220, 45, 85, 0.85));
            gc.fillOval(sx - 16, sy - 16, 32, 32);
            gc.setStroke(Color.web("#ff9eb0"));
            gc.setLineWidth(2.5);
            gc.strokeOval(sx - 16, sy - 16, 32, 32);

            // End base crystal marker
            double ex = Math.max(24, Math.min(Constants.MAP_WIDTH - 24, xs[pts.length - 1]));
            double ey = Math.max(24, Math.min(Constants.MAP_HEIGHT - 24, ys[pts.length - 1]));
            gc.setFill(Color.rgb(65, 175, 255, 0.90));
            gc.fillOval(ex - 18, ey - 18, 36, 36);
            gc.setStroke(Color.web("#d8f6ff"));
            gc.setLineWidth(3);
            gc.strokeOval(ex - 18, ey - 18, 36, 36);
        }
    }

    private void drawPlacementOverlay(GraphicsContext gc) {
        // Subtle buildable tile grid
        gc.setStroke(Color.rgb(255, 255, 255, 0.10));
        gc.setLineWidth(1);
        for (int c = 0; c <= Constants.MAP_COLS; c++) {
            gc.strokeLine(c * Constants.TILE_SIZE, 0, c * Constants.TILE_SIZE, Constants.MAP_HEIGHT);
        }
        for (int r = 0; r <= Constants.MAP_ROWS; r++) {
            gc.strokeLine(0, r * Constants.TILE_SIZE, Constants.MAP_WIDTH, r * Constants.TILE_SIZE);
        }

        if (hoverCol >= 0 && hoverCol < Constants.MAP_COLS
                && hoverRow >= 0 && hoverRow < Constants.MAP_ROWS) {
            boolean valid = gameState.canPlace(hoverCol, hoverRow)
                    && gameState.getMoney() >= placingType.getCost();
            double tx = hoverCol * Constants.TILE_SIZE;
            double ty = hoverRow * Constants.TILE_SIZE;
            double cx = GridMap.centerX(hoverCol);
            double cy = GridMap.centerY(hoverRow);

            // Estimate range preview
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

            Image ghost = ResourceLoader.getImage(ResourceLoader.spritePath(placingType.getSpriteKey()));
            gc.setGlobalAlpha(0.72);
            gc.drawImage(ghost, cx - 34, cy - 38, 68, 68);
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
        double bob = Math.sin(elapsedTime * 4.2 + u.getX() * 0.05) * 2.2;
        double pulse = unitAttackPulse.getOrDefault(u, 0.0);
        double scale = 1.0 + (pulse > 0 ? (pulse / 0.16) * 0.16 : 0.0);
        double size = 66 * scale;

        if (u == selectedUnit) {
            gc.setStroke(Color.web("#ffe066"));
            gc.setLineWidth(3);
            gc.strokeOval(u.getX() - 28, u.getY() - 18, 56, 38);
        }

        Image sprite = ResourceLoader.getImage(ResourceLoader.spritePath(u.getSpriteKey()));
        gc.drawImage(sprite, u.getX() - size / 2, u.getY() - size / 2 - 4 + bob, size, size);

        // Level stars above head
        if (u.getLevel() > 1) {
            gc.setFill(Color.web("#ffe066"));
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText("★".repeat(u.getLevel()), u.getX(), u.getY() - 32 + bob);
        }

        // Buff indicator ring if buffed by Support
        if (u.getBuffMultiplier() > 1.01) {
            gc.setStroke(Color.rgb(255, 220, 110, 0.65));
            gc.setLineWidth(1.6);
            gc.strokeOval(u.getX() - 24, u.getY() + 10, 48, 14);
        }
    }

    private void drawEnemy(GraphicsContext gc, Enemy e) {
        boolean isBoss = e instanceof BossEnemy;
        double baseSize = isBoss ? 86 : (e.getSpriteKey().contains("tiny") ? 36
                : (e.getSpriteKey().contains("small") ? 46 : 56));
        double walkBob = e.isStunned() ? 0 : Math.abs(Math.sin(elapsedTime * 8.5 + e.getDistanceTravelled() * 0.06)) * 4.0;
        double hover = e.isFlying() ? 10 + Math.sin(elapsedTime * 5.0) * 3.0 : 0;

        double drawX = e.getX() - baseSize / 2;
        double drawY = e.getY() - baseSize / 2 - walkBob - hover;

        Image sprite = ResourceLoader.getImage(ResourceLoader.spritePath(e.getSpriteKey()));
        gc.drawImage(sprite, drawX, drawY, baseSize, baseSize);

        // Shield charges indicator
        if (e instanceof ShieldEnemy shield && shield.getShieldHits() > 0) {
            gc.setStroke(Color.web("#7ae8ff"));
            gc.setLineWidth(2.6);
            gc.strokeOval(e.getX() - 28, e.getY() - 28 - hover, 56, 56);
        }

        // Status effect indicators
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

        // Individual HP bar
        double barW = isBoss ? 72 : 42;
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
        Image arrow = ResourceLoader.getImage(ResourceLoader.spritePath(p.getSpriteKey()));
        gc.drawImage(arrow, p.getX() - 12, p.getY() - 12, 24, 24);
    }

    private void drawEffects(GraphicsContext gc) {
        for (RingEffect r : ringEffects) {
            double progress = r.age / r.duration;
            double radius = r.maxRadius * progress;
            gc.setGlobalAlpha(Math.max(0, 1.0 - progress));
            gc.setStroke(r.color);
            gc.setLineWidth(3.5 * (1.0 - progress * 0.5));
            gc.strokeOval(r.x - radius, r.y - radius, radius * 2, radius * 2);
        }
        gc.setGlobalAlpha(1.0);

        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        gc.setTextAlign(TextAlignment.CENTER);
        for (FloatingText ft : floatingTexts) {
            double alpha = Math.max(0, 1.0 - (ft.age / ft.duration));
            gc.setGlobalAlpha(alpha);
            gc.setFill(Color.rgb(0, 0, 0, 0.7));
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
        gc.fillText("DEMON OVERLORD  —  " + activeBoss.getHp() + " / " + activeBoss.getMaxHp() + " HP",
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
        double age;

        RingEffect(double x, double y, Color color, double maxRadius, double duration) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.maxRadius = maxRadius;
            this.duration = duration;
        }
    }
}
