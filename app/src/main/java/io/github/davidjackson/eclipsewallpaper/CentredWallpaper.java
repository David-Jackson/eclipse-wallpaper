package io.github.davidjackson.eclipsewallpaper;

/** The Sun held still in the middle of a black screen. */
public class CentredWallpaper extends EclipseWallpaper {
    @Override
    Scene scene() {
        return new CentredScene(getAssets());
    }
}
