package io.github.davidjackson.eclipsewallpaper;

/** Zooms in about a fixed point, chosen so that the Sun ends up in the middle of the screen. */
final class Closeup {
    final double x, y;
    private final double times;

    /** From the Sun at (sunX, sunY) to the Sun at (midX, midY), this many times larger. */
    Closeup(double sunX, double sunY, double midX, double midY, double times) {
        this.times = times;
        x = (times * sunX - midX) / (times - 1);
        y = (times * sunY - midY) / (times - 1);
    }

    /** Magnification when zoomed in this far, 0 to 1. */
    double scale(double zoom) {
        return Math.pow(times, zoom);
    }
}
