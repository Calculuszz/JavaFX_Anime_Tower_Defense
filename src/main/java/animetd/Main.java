package animetd;

import animetd.gui.AppContext;
import animetd.gui.BaseScene;
import animetd.gui.GameScene;
import animetd.gui.MainMenuScene;
import animetd.gui.ResourceTestScene;
import animetd.gui.SceneId;
import animetd.gui.SceneManager;
import animetd.gui.StageSelectScene;
import animetd.gui.SummonScene;
import animetd.gui.TeamScene;
import animetd.util.ResourceLoader;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * JavaFX entry point. Opens the 1280x720 game window, loads saved player progress and
 * audio settings, registers all screens, and shows the main menu.
 *
 * <p>Passing {@code --smoke-test} opens the window, verifies that packaged resources load
 * from the jar, prints the result and closes after three seconds.</p>
 */
public class Main extends Application {

    /** Text shown in the window title bar. */
    public static final String WINDOW_TITLE = "Anime Tower Defense";

    /** Command-line flag that runs the smoke test. */
    public static final String SMOKE_TEST_FLAG = "--smoke-test";

    private static final double SMOKE_TEST_SECONDS = 3;

    private AppContext appContext;

    /**
     * Creates the application. Called by JavaFX through {@link Launcher}.
     */
    public Main() {
        // JavaFX calls start() after construction.

    }

    @Override
    public void start(Stage stage) {
        appContext = new AppContext();
        SceneManager sceneManager = new SceneManager(stage);
        sceneManager.setContext(appContext);

        sceneManager.register(SceneId.MAIN_MENU, MainMenuScene::new);
        sceneManager.register(SceneId.STAGE_SELECT, StageSelectScene::new);
        sceneManager.register(SceneId.SUMMON, SummonScene::new);
        sceneManager.register(SceneId.TEAM, TeamScene::new);
        sceneManager.register(SceneId.GAME, GameScene::new);
        sceneManager.register(SceneId.RESOURCE_TEST, ResourceTestScene::new);

        stage.setTitle(WINDOW_TITLE);
        stage.setOnCloseRequest(event -> appContext.getSoundManager().stopBgm());
        sceneManager.switchTo(SceneId.MAIN_MENU);
        stage.show();
        if (appContext.getSoundManager().getSettings().isFullscreen()
                && !getParameters().getRaw().contains(SMOKE_TEST_FLAG)) {
            sceneManager.setFullscreen(true);
        }
        stage.toFront();

        if (getParameters().getRaw().contains(SMOKE_TEST_FLAG)) {
            runSmokeTest(sceneManager);
        }
    }

    @Override
    public void stop() {
        if (appContext != null) {
            appContext.getSoundManager().stopBgm();
        }
    }

    private void runSmokeTest(SceneManager sceneManager) {
        sceneManager.switchTo(SceneId.RESOURCE_TEST);
        boolean imageOk = !ResourceLoader.isPlaceholder(ResourceLoader.getImage(ResourceTestScene.TEST_IMAGE));
        boolean soundOk = ResourceLoader.getSound(BaseScene.CLICK_SOUND) != null;
        boolean windowOk = sceneManager.getStage().getScene().getWidth() == SceneManager.WINDOW_WIDTH
                && sceneManager.getStage().getScene().getHeight() == SceneManager.WINDOW_HEIGHT;
        PauseTransition close = new PauseTransition(Duration.seconds(SMOKE_TEST_SECONDS));
        close.setOnFinished(event -> {
            ResourceTestScene scene = (ResourceTestScene) sceneManager.getCurrentScene();
            int fps = scene.getFps();
            int enemies = scene.getGameState().getRenderables().size();
            boolean ok = imageOk && soundOk && windowOk && fps > 0;
            System.out.println("SMOKE " + (ok ? "OK" : "FAIL") + " window=" + windowOk
                    + " image=" + imageOk + " sound=" + soundOk + " fps=" + fps + " enemies=" + enemies);
            Platform.exit();
        });
        close.play();
    }
}
