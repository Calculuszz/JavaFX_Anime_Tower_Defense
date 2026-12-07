package animetd.architecture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks NFR-06: the packages that the fake data and the logic depend on must not import
 * JavaFX, so they stay testable without a window. The fake game data is included because
 * the real {@code GameState} replaces it later.
 */
class NoJavaFxInLogicTest {

    private static final List<String> PURE_PACKAGES = List.of(
            "src/main/java/animetd/logic",
            "src/main/java/animetd/entity",
            "src/main/java/animetd/data",
            "src/main/java/animetd/gui/fake");

    @Test
    @DisplayName("logic, entity, data and gui.fake contain no javafx imports")
    void noJavaFxImports() throws IOException {
        List<Path> offenders = new java.util.ArrayList<>();
        for (String dir : PURE_PACKAGES) {
            Path root = Path.of(dir);
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    if (Files.readString(file).contains("import javafx")) {
                        offenders.add(file);
                    }
                }
            }
        }
        assertEquals(List.of(), offenders, "JavaFX imports found in pure packages");
    }
}
