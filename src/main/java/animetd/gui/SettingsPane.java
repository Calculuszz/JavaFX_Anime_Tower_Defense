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
 * Reusable settings overlay allowing live BGM and SFX volume adjustments and save reset.
 *
 * <p>Can be shown on top of {@link MainMenuScene} or from {@link PausePane} during a stage.
 * Changes to BGM/SFX take effect immediately and are saved to disk when closed.</p>
 */
public final class SettingsPane extends StackPane {

    private final AppContext context;
    private final Runnable onClose;
    private final Runnable onReset;
    private final Slider bgmSlider;
    private final Slider sfxSlider;
    private final Label bgmValueLabel;
    private final Label sfxValueLabel;
    private final Label statusLabel;
    private final HBox confirmBox;
    private final Button resetBtn;

    /**
     * Creates a settings overlay.
     *
     * @param context shared app context for audio and profile reset
     * @param onClose callback run when the overlay is dismissed
     * @param onReset optional callback run after the save is reset (may be null)
     */
    public SettingsPane(AppContext context, Runnable onClose, Runnable onReset) {
        this.context = context;
        this.onClose = onClose;
        this.onReset = onReset;

        getStyleClass().add("overlay-backdrop");
        setPrefSize(SceneManager.WINDOW_WIDTH, SceneManager.WINDOW_HEIGHT);

        VBox card = new VBox(18);
        card.getStyleClass().add("panel-card");
        card.setMaxWidth(480);
        card.setMaxHeight(410);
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

        statusLabel = new Label("");
        statusLabel.setStyle("-fx-text-fill: #8ef5a8; -fx-font-size: 13px; -fx-font-weight: bold;");

        // Reset save section with 2-step confirmation
        resetBtn = new Button("Reset Save Data");
        resetBtn.getStyleClass().add("danger-button");

        confirmBox = new HBox(10);
        confirmBox.setAlignment(Pos.CENTER);
        confirmBox.setVisible(false);
        confirmBox.setManaged(false);

        Label warnLabel = new Label("Wipe all progress?");
        warnLabel.setStyle("-fx-text-fill: #ff9eb0; -fx-font-weight: bold;");

        Button confirmResetBtn = new Button("Yes, Reset");
        confirmResetBtn.getStyleClass().add("danger-button");
        confirmResetBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            context.resetProfile();
            hideConfirm();
            statusLabel.setText("Save data has been reset to a fresh profile.");
            if (this.onReset != null) {
                this.onReset.run();
            }
        });

        Button cancelResetBtn = new Button("Cancel");
        cancelResetBtn.getStyleClass().add("action-button");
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
        closeBtn.setOnAction(e -> {
            context.getSoundManager().playSfx(SoundManager.Sfx.CLICK);
            context.getSoundManager().saveSettings();
            hideConfirm();
            if (this.onClose != null) {
                this.onClose.run();
            }
        });

        card.getChildren().addAll(title, bgmRow, sfxRow, resetBtn, confirmBox, statusLabel, closeBtn);
        getChildren().add(card);
    }

    /**
     * Refreshes slider positions from the current audio settings.
     */
    public void refresh() {
        bgmSlider.setValue(context.getSoundManager().getSettings().getBgmVolume() * 100);
        sfxSlider.setValue(context.getSoundManager().getSettings().getSfxVolume() * 100);
        statusLabel.setText("");
        hideConfirm();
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
        label.setPrefWidth(105);
        valueLabel.setPrefWidth(48);
        HBox row = new HBox(12, label, slider, valueLabel);
        row.setAlignment(Pos.CENTER);
        return row;
    }
}
