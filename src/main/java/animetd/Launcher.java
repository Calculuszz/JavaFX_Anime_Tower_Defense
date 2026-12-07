package animetd;

import javafx.application.Application;

/**
 * Main class of the runnable jar. It does not extend {@link Application}, which lets
 * the fat jar start JavaFX from the classpath without a module path.
 */
public final class Launcher {

    private Launcher() {
        // Entry point only.
    }

    /**
     * Starts the game.
     *
     * @param args command-line arguments, passed on to {@link Main}
     */
    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
