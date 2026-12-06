package animetd.gui.fake;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link FakePath}. The GUI draws enemies at {@code pointAt}, so a wrong
 * result would make fake enemies jump off the road.
 */
class FakePathTest {

    private static final double EPS = 1e-9;
    private final FakePath lPath = new FakePath(new double[][] {{0, 0}, {100, 0}, {100, 50}});

    @Test
    @DisplayName("Length is the sum of all segment lengths")
    void lengthIsSumOfSegments() {
        assertEquals(150, lPath.getLength(), EPS);
    }

    @Test
    @DisplayName("Points are interpolated inside a segment and across a corner")
    void pointAtInterpolates() {
        assertArrayEquals(new double[] {40, 0}, lPath.pointAt(40), EPS);
        assertArrayEquals(new double[] {100, 0}, lPath.pointAt(100), EPS);
        assertArrayEquals(new double[] {100, 25}, lPath.pointAt(125), EPS);
    }

    @Test
    @DisplayName("Distances before the start or past the end are clamped to the end points")
    void pointAtClamps() {
        assertArrayEquals(new double[] {0, 0}, lPath.pointAt(-10), EPS);
        assertArrayEquals(new double[] {100, 50}, lPath.pointAt(999), EPS);
    }

    @Test
    @DisplayName("A path with fewer than two waypoints is rejected")
    void rejectsTooFewWaypoints() {
        assertThrows(IllegalArgumentException.class, () -> new FakePath(new double[][] {{0, 0}}));
        assertThrows(IllegalArgumentException.class, () -> new FakePath(null));
    }
}
