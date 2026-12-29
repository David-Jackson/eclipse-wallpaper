package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.graphics.Canvas;

import java.io.IOException;

/** What a wallpaper shows. */
interface Scene {
    void prepare(int width, int height) throws IOException;

    /** Draw a second of the eclipse, with the Sun faded by alpha, 0 to 1. */
    void draw(Canvas c, double second, double alpha) throws IOException;

    WallpaperColors colors();
}
