package animetd.gui;

import animetd.sound.SoundManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Reusable settings overlay allowing live BGM/SFX volume control, Fullscreen toggle (F11),
 * and save data reset.
 */
public final class SettingsPane extends StackPane {

    private final AppContext context;
    private final SceneManager sceneManager;
    private final Runnable onClose;
    private final Runnable onReset;
    private final Slider bgmSlider;
    private final Slider sfxSlider;
    private final Label bgmValueLabel;
    private final Label sfxValueLabel;
    private final Button fullscreenBtn;
    private final Label statusLabel;
    private final HBox confirmBox;
    private final Button resetBtn;

    /**
     * Creates a settings overlay.
     *
     * @param context      shared app context for audio and profile reset
     * @param sceneManager scene manager for toggling fullscreen (may be null)
     * @param onClose      callback run when the overlay is dismissed
     * @param onReset      optional callback run after the save is reset (may be null)
     */
    public SettingsPane(AppContext context, SceneManager sceneManager,
                        Runnable onClose, Runnable onReset) {
        this.context = context;
        this.sceneManager = sceneManager;
        this.onClose = onClose;
        this.onReset = onReset;

        getStyleClass().add("overlay-backdrop");
        setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        VBox card = new VBox(16);
        card.getStyleClass().add("panel-card");
        card.setMaxWidth(500);
        card.setMaxHeight(470);
        card.setPadding(new Insets(28, 34, 28, 34));
        card.setAlignment(Pos.CENTER);

        Label title = new Label("SETTINGS");
        title.getStyleClass().add("screen-title");

        // BGM volume row
        bgmValueLabel = new Label();
        bgmValueLabel.getStyleClass().add("hud-label");
        bgmSlider = new Slider(0, 100, context.getSoundManager().getSettings().getBgmVolume() * 100);
        bgmSlider.setPrefWidth(260);
        bgmSlider.valueProperty().addListener((obs, oldV, newV) -> {
            double vol = newV.doubleValue() / 100.0;
            context.getSoundManager().setBgmVolume(vol);
            bgmValueLabel.setText(Math.round(newV.doubleValue()) + "%");
        });
        bgmValueLabel.setText(Math.round(bgmSlider.getValue()) + "%");
        HBox bgmRow = volumeRow("BGM Volume", bgmSlider, bgmValueLabel);

        // SFX volume row
        sfxValueLabel = new Label();
        sfxValueLabel.getStyleClass().add("hud-label");
        sfxSlider = new Slider(0, 100, context.getSoundManager().getSettings().getSfxVolume() * 100);
        sfxSlider.setPrefWidth(260);
        sfxSlider.valueProperty().addListener((obs, oldV, newV) -> {
            double vol = newV.doubleValue() / 100.0;
            context.getSoundManager().setSfxVolume(vol);
            sfxValueLabel.setText(Math.round(newV.doubleValue()) + "%");
        });
        sfxSlider.setOnMouseReleased(e -> context.getSoundManager().playSfx(SoundManager.Sfx.CLICK));
        sfxValueLabel.setText(Math.round(sfxSlider.getValue()) + "%");
        HBox sfxRow = volumeRow("SFX Volume", sfxSlider, sfxValueLabel);

        // Display mode row (Fullscreen / Windowed + F11)
        Label displayLabel = new Label("Display (F11)");
        displayLabel.getStyleClass().add("hud-label");
        displayLabel.setPrefWidth(115);

        fullscreenBtn = new Button();
        fullscreenBtn.getStyleClass().add("action-button");
        fullscreenBtn.setPrefWidth(240);
        BaseScene.attachButtonJuice(fullscreenBtn);
        fullscreenBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            if (this.sceneManager != null) {
                this.sceneManager.toggleFullscreen();
                updateFullscreenLabel();
            }
        });
        updateFullscreenLabel();
        HBox displayRow = new HBox(12, displayLabel, fullscreenBtn);
        displayRow.setAlignment(Pos.CENTER);

        statusLabel = new Label("");
        statusLabel.setStyle("-fx-text-fill: #8ef5a8; -fx-font-size: 13px; -fx-font-weight: bold;");

        // Reset save section with 2-step confirmation
        resetBtn = new Button("Reset Save Data");
        resetBtn.getStyleClass().add("danger-button");
        BaseScene.attachButtonJuice(resetBtn);

        confirmBox = new HBox(10);
        confirmBox.setAlignment(Pos.CENTER);
        confirmBox.setVisible(false);
        confirmBox.setManaged(false);

        Label warnLabel = new Label("Wipe all progress?");
        warnLabel.setStyle("-fx-text-fill: #ff9eb0; -fx-font-weight: bold;");

        Button confirmResetBtn = new Button("Yes, Reset");
        confirmResetBtn.getStyleClass().add("danger-button");
        BaseScene.attachButtonJuice(confirmResetBtn);
        confirmResetBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            context.resetProfile();
            hideConfirm();
            statusLabel.setText("Save data has been reset.");
            if (this.onReset != null) {
                this.onReset.run();
            }
        });

        Button cancelResetBtn = new Button("Cancel");
        cancelResetBtn.getStyleClass().add("action-button");
        BaseScene.attachButtonJuice(cancelResetBtn);
        cancelResetBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            hideConfirm();
        });
        confirmBox.getChildren().addAll(warnLabel, confirmResetBtn, cancelResetBtn);

        resetBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            resetBtn.setVisible(false);
            resetBtn.setManaged(false);
            confirmBox.setVisible(true);
            confirmBox.setManaged(true);
            statusLabel.setText("");
        });

        Button closeBtn = new Button("Save & Close");
        closeBtn.getStyleClass().add("menu-button");
        BaseScene.attachButtonJuice(closeBtn);
        closeBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            context.getSoundManager().saveSettings();
            hideConfirm();
            if (this.onClose != null) {
                this.onClose.run();
            }
        });

        card.getChildren().addAll(title, bgmRow, sfxRow, displayRow, resetBtn, confirmBox, statusLabel, closeBtn);
        getChildren().add(card);
    }

    /**
     * Refreshes slider positions and display toggle from the current settings.
     */
    public void refresh() {
        bgmSlider.setValue(context.getSoundManager().getSettings().getBgmVolume() * 100);
        sfxSlider.setValue(context.getSoundManager().getSettings().getSfxVolume() * 100);
        updateFullscreenLabel();
        statusLabel.setText("");
        hideConfirm();
    }

    private void updateFullscreenLabel() {
        boolean fs = sceneManager != null
                ? sceneManager.isFullscreen()
                : context.getSoundManager().getSettings().isFullscreen();
        fullscreenBtn.setText(fs ? "Mode: FULLSCREEN" : "Mode: WINDOWED (1280x720)");
    }

    private void hideConfirm() {
        confirmBox.setVisible(false);
        confirmBox.setManaged(false);
        resetBtn.setVisible(true);
        resetBtn.setManaged(true);
    }

    private static HBox volumeRow(String name, Slider slider, Label valueLabel) {
        Label label = new Label(name);
        label.getStyleClass().add("hud-label");
        label.setPrefWidth(115);
        valueLabel.setPrefWidth(48);
        HBox row = new HBox(12, label, slider, valueLabel);
        row.setAlignment(Pos.CENTER);
        return row;
    }
}
