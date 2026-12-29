package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Frames of the stabilized timelapse, as wide as the screen's short side. */
final class CentredScene implements Scene {
    private static final String FOLDER = "centred";

    private final AssetManager assets;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF where = new RectF();
    /** Pictures are decoded into these in turn, so that playing doesn't keep allocating. */
    private final Bitmap[] buffers = new Bitmap[3];
    private int[] seconds;
    private int shown = -1, turn;

    CentredScene(AssetManager assets) {
        this.assets = assets;
    }

    @Override
    public void prepare(int width, int height) throws IOException {
        if (seconds == null) {
            seconds = Arrays.stream(assets.list(FOLDER)).mapToInt(n -> Integer.parseInt(n.substring(0, 4))).sorted().toArray();
        }
        float r = Math.min(width, height) / 2f;
        where.set(width / 2f - r, height / 2f - r, width / 2f + r, height / 2f + r);
    }

    @Override
    public void draw(Canvas c, double second, double alpha) throws IOException {
        c.drawColor(Color.BLACK);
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
        paint.setAlpha((int) Math.round(255 * alpha));
        c.drawBitmap(buffers[turn], null, where, paint);
    }

    @Override
    public WallpaperColors colors() {
        return new WallpaperColors(Color.valueOf(Color.BLACK), Color.valueOf(0xFFFF6A14), null);
    }
}
