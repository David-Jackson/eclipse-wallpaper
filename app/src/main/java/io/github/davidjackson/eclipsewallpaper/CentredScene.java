package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Frames of the stabilized timelapse, as wide as the screen's short side. */
final class CentredScene {
    private static final String FOLDER = "centred";
    private static final float SUN = 515 / 1080f;     // width of the Sun in the pictures

    private final AssetManager assets;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF where = new RectF();
    /** Pictures are decoded into these in turn, so that playing doesn't keep allocating. */
    private final Bitmap[] buffers = new Bitmap[3];
    private int[] seconds;
    private int shown = -1, turn;
    private float size;

    CentredScene(AssetManager assets) {
        this.assets = assets;
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
    }

    void prepare(int width, int height) throws IOException {
        if (seconds == null) {
            seconds = Arrays.stream(assets.list(FOLDER)).mapToInt(n -> Integer.parseInt(n.substring(0, 4))).sorted().toArray();
        }
        size = Math.min(width, height);
    }

    float sunWidth() {
        return SUN * size;
    }

    /** Add the Sun's light to what is there, centred on x, y. */
    void draw(Canvas c, double second, double alpha, float x, float y, float scale) throws IOException {
        if (second > Timeline.SUNSET || alpha <= 0) return;
        int i = Timeline.nearest(seconds, second);
        if (i != shown) {
            int next = (turn + 1) % buffers.length;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inMutable = true;
            opts.inBitmap = buffers[next];
            try (InputStream in = assets.open(String.format(java.util.Locale.ROOT, "%s/%04d.jpg", FOLDER, seconds[i]))) {
                buffers[next] = BitmapFactory.decodeStream(in, null, opts);
            }
            turn = next;
            shown = i;
        }
        float r = scale * size / 2;
        where.set(x - r, y - r, x + r, y + r);
        paint.setAlpha((int) Math.round(255 * alpha));
        c.drawBitmap(buffers[turn], null, where, paint);
    }

    WallpaperColors colors() {
        return new WallpaperColors(Color.valueOf(Color.BLACK), Color.valueOf(0xFFFF6A14), null);
    }
}
