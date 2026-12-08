package animetd.logic;

import java.util.Arrays;

/**
 * The road enemies walk along: a line through a list of waypoints, in map pixels.
 *
 * <p>Why store "distance along the path" instead of x and y: an enemy only needs one
 * number to know where it is ({@code distanceTravelled}). Moving is then just
 * {@code distance += speed * dt}, and {@link #pointAt(double)} turns that number back
 * into an (x, y) position for drawing. It also makes "which enemy is in front" easy:
 * the one with the larger distance.</p>
 */
public class Path {

    private final double[][] waypoints;
    private final double length;

    /**
     * Creates a path through the given waypoints.
     *
     * @param waypoints at least two points, each as {@code {x, y}} in pixels
     * @throws IllegalArgumentException if fewer than two waypoints are given
     */
    public Path(double[][] waypoints) {
        if (waypoints == null || waypoints.length < 2) {
            throw new IllegalArgumentException("a path needs at least two waypoints");
        }
        this.waypoints = new double[waypoints.length][];
        double total = 0;
        for (int i = 0; i < waypoints.length; i++) {
            // Copy each point so changing the caller's array later cannot bend our road.
            this.waypoints[i] = Arrays.copyOf(waypoints[i], 2);
            if (i > 0) {
                total += segmentLength(i - 1);
            }
        }
        this.length = total;
    }

    /**
     * Returns the total length of the path.
     *
     * @return length in pixels
     */
    public double getLength() {
        return length;
    }

    /**
     * Returns the point at the given distance from the start. Distances below zero or
     * past the end are clamped to the first or last waypoint.
     *
     * @param distance distance along the path in pixels
     * @return a new array {@code {x, y}}
     */
    public double[] pointAt(double distance) {
        double remaining = Math.max(0, distance);
        for (int i = 0; i < waypoints.length - 1; i++) {
            double segment = segmentLength(i);
            if (remaining <= segment) {
                // t is how far along this segment we are, from 0.0 (start) to 1.0 (end).
                double t = segment == 0 ? 0 : remaining / segment;
                double[] a = waypoints[i];
                double[] b = waypoints[i + 1];
                return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
            }
            remaining -= segment;
        }
        double[] last = waypoints[waypoints.length - 1];
        return new double[] {last[0], last[1]};
    }

    private double segmentLength(int index) {
        double[] a = waypoints[index];
        double[] b = waypoints[index + 1];
        return Math.hypot(b[0] - a[0], b[1] - a[1]);
    }
}
