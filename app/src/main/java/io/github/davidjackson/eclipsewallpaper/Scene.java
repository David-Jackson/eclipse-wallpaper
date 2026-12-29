package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.Color;

import java.io.IOException;

/** The landscape, the centred Sun, and everything between them. */
final class Scene {
    private final LandscapeScene landscape;
    private final CentredScene centred;

    Scene(AssetManager assets) {
        landscape = new LandscapeScene(assets);
        centred = new CentredScene(assets);
    }

    void prepare(int width, int height) throws IOException {
        landscape.prepare(width, height);
        centred.prepare(width, height);
    }

    /** Draw a second of the eclipse, with the Sun faded by alpha. Zoom goes from the landscape, 0, to the centred Sun, 1. */
    void draw(Canvas c, double second, double alpha, double zoom) throws IOException {
        if (zoom <= 0) {
            landscape.draw(c, second, alpha);
            return;
        }
        c.drawColor(Color.BLACK);
        float midX = c.getWidth() / 2f, midY = c.getHeight() / 2f;
        if (zoom >= 1) {
            centred.draw(c, second, alpha, midX, midY, 1);
            return;
        }
        float[] sun = landscape.sunAt(second);
        double times = centred.sunWidth() / landscape.sunWidth();
        Closeup closeup = new Closeup(sun[0], sun[1], midX, midY, times);
        double scale = closeup.scale(zoom), change = Timeline.clip((zoom - .15) / .7);
        c.save();
        c.scale((float) scale, (float) scale, (float) closeup.x, (float) closeup.y);
        landscape.draw(c, second, alpha);
        c.restore();
        c.drawColor(Color.argb((int) Math.round(255 * change), 0, 0, 0));
        centred.draw(c, second, alpha * change, (float) (closeup.x + scale * (sun[0] - closeup.x)),
                (float) (closeup.y + scale * (sun[1] - closeup.y)), (float) (scale / times));
    }

    WallpaperColors colors(boolean zoomedIn) {
        return zoomedIn ? centred.colors() : landscape.colors();
    }
}
