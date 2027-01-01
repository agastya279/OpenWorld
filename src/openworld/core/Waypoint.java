package openworld.core;

import java.io.Serializable;

/** A saved map marker that the player can navigate back to with the compass. */
public final class Waypoint implements Serializable {
    private static final long serialVersionUID = 1L;

    public final String name;
    public final double x, y;

    public Waypoint(String name, double x, double y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }

    public double distanceTo(double px, double py) {
        return Math.hypot(x - px, y - py);
    }
}
