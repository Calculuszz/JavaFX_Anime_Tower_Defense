package animetd.logic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link Path}. Enemies are drawn at {@code pointAt}, so a wrong answer would
 * make them walk off the road.
 */
class PathTest {

    private static final double EPS = 1e-9;
    /** An L-shaped road: 100 px right, then 50 px down. */
    private final Path lPath = new Path(new double[][] {{0, 0}, {100, 0}, {100, 50}});

    @Test
    @DisplayName("Length is the sum of all segment lengths")
    void lengthIsSumOfSegments() {
        assertEquals(150, lPath.getLength(), EPS);
    }

    @Test
    @DisplayName("Points are interpolated inside a segment and around a corner")
    void pointAtInterpolates() {
        assertArrayEquals(new double[] {40, 0}, lPath.pointAt(40), EPS);
        assertArrayEquals(new double[] {100, 0}, lPath.pointAt(100), EPS);
        assertArrayEquals(new double[] {100, 25}, lPath.pointAt(125), EPS);
    }

    @Test
    @DisplayName("Distances before the start or past the end are clamped")
    void pointAtClamps() {
        assertArrayEquals(new double[] {0, 0}, lPath.pointAt(-10), EPS);
        assertArrayEquals(new double[] {100, 50}, lPath.pointAt(999), EPS);
    }

    @Test
    @DisplayName("Changing the input array later does not change the path")
    void copiesWaypoints() {
        double[][] points = {{0, 0}, {10, 0}};
        Path path = new Path(points);
        points[1][0] = 500;
        assertEquals(10, path.getLength(), EPS);
    }

    @Test
    @DisplayName("A path with fewer than two waypoints is rejected")
    void rejectsTooFewWaypoints() {
        assertThrows(IllegalArgumentException.class, () -> new Path(new double[][] {{0, 0}}));
        assertThrows(IllegalArgumentException.class, () -> new Path(null));
    }
}
