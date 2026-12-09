package animetd.gui;

import animetd.data.PlayerProfile;
import animetd.sound.SoundManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Main menu screen with navigation to Play (Stage Select), Summon, Team, Settings, and Exit.
 */
public class MainMenuScene extends BaseScene {

    /** Background image shown behind the menu. */
    public static final String BACKGROUND = "images/menu_background.png";

    private Label statusBadge;
    private SettingsPane settingsPane;

    /**
     * Creates the main menu screen.
     *
     * @param sceneManager the manager that shows this screen
     */
    public MainMenuScene(SceneManager sceneManager) {
        super(sceneManager);
    }

    @Override
    protected void build() {
        setBackgroundImage(BACKGROUND);

        Label title = new Label("ANIME TOWER DEFENSE");
        title.getStyleClass().add("title-label");

        Label subtitle = new Label("Defend the realm with your heroes");
        subtitle.getStyleClass().add("subtitle-label");

        statusBadge = new Label();
        statusBadge.getStyleClass().add("badge-pill");

        VBox buttons = new VBox(12,
                createButton("Play", () -> getSceneManager().switchTo(SceneId.STAGE_SELECT)),
                createButton("Summon", () -> getSceneManager().switchTo(SceneId.SUMMON)),
                createButton("Team", () -> getSceneManager().switchTo(SceneId.TEAM)),
                createButton("Settings", this::openSettings),
                createButton("Exit", () -> {
                    AppContext ctx = getContext();
                    if (ctx != null) {
                        ctx.getSoundManager().stopBgm();
                    }
                    Platform.exit();
                })
        );
        buttons.setAlignment(Pos.CENTER);

        VBox layout = new VBox(18, title, subtitle, statusBadge, buttons);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));

        getRoot().getChildren().add(layout);

        AppContext ctx = getContext();
        if (ctx != null) {
            settingsPane = new SettingsPane(ctx, getSceneManager(), this::closeSettings, this::refreshBadge);
            settingsPane.setVisible(false);
            getRoot().getChildren().add(settingsPane);
        }
    }

    @Override
    public void onEnter() {
        refreshBadge();
        AppContext ctx = getContext();
        if (ctx != null) {
            ctx.getSoundManager().playBgm(SoundManager.BgmTrack.MENU);
        }
    }

    private void refreshBadge() {
        AppContext ctx = getContext();
        if (ctx == null || statusBadge == null) {
            return;
        }
        PlayerProfile profile = ctx.getProfile();
        String freeText = profile.getFreePulls() > 0
                ? "   |   Free Pulls: " + profile.getFreePulls()
                : "";
        String infText = profile.getBestInfiniteWave() > 0
                ? "   |   Best Infinite: Wave " + profile.getBestInfiniteWave()
                : "";
        statusBadge.setText("Gems: " + profile.getGems()
                + freeText
                + "   |   Heroes: " + profile.getInventory().getOwned().size() + "/16"
                + infText);
    }

    private void openSettings() {
        if (settingsPane != null) {
            settingsPane.refresh();
            settingsPane.setVisible(true);
        }
    }

    private void closeSettings() {
        if (settingsPane != null) {
            settingsPane.setVisible(false);
        }
    }
}
