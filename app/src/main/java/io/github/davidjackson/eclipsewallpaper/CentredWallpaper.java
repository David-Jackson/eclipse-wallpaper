package io.github.davidjackson.eclipsewallpaper;

/** The same wallpaper, starting with the Sun held still in the middle of a black screen. */
public class CentredWallpaper extends EclipseWallpaper {
    @Override
    boolean startsZoomedIn() {
        return true;
    }
}
