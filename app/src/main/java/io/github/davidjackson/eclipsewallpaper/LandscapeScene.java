package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** The Sun crossing the sky over the landscape. */
final class LandscapeScene implements Scene {
    private final AssetManager assets;
    private final Paint smooth = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint light = new Paint(Paint.FILTER_BITMAP_FLAG);

    private double[] seconds;
    private float[] xs, ys;
    private String[] names;
    private float skyline;

    private Bitmap background;
    private Framing framing;
    private Bitmap sun;
    private String sunName;

    LandscapeScene(AssetManager assets) {
        this.assets = assets;
        light.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
    }

    private void readTables() throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(assets.open("sun.csv")))) {
            for (String s = r.readLine(); s != null; s = r.readLine()) rows.add(s.split(","));
        }
        int n = rows.size();
        seconds = new double[n];
        xs = new float[n];
        ys = new float[n];
        names = new String[n];
        for (int i = 0; i < n; i++) {
            String[] row = rows.get(i);
            seconds[i] = Double.parseDouble(row[0]);
            xs[i] = Float.parseFloat(row[1]);
            ys[i] = Float.parseFloat(row[2]);
            names[i] = row[3];
        }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(assets.open("skyline.txt")))) {
            skyline = Float.parseFloat(r.readLine().trim());
        }
    }

    /** Draw the part of the photo that this screen shows once, at screen size. */
    @Override
    public void prepare(int width, int height) throws IOException {
        if (seconds == null) readTables();
        BitmapRegionDecoder photo;
        try (InputStream in = assets.open("background.jpg")) {
            photo = BitmapRegionDecoder.newInstance(in, false);
        }
        int w = photo.getWidth(), h = photo.getHeight();
        float sunR = 60;
        framing = new Framing(width, height, w, h, xs[0] - sunR, xs[xs.length - 1] + sunR, ys[0] - sunR, skyline);
        Rect part = new Rect((int) Math.max(0, -framing.left / framing.scale), (int) Math.max(0, -framing.top / framing.scale),
                (int) Math.min(w, Math.ceil((width - framing.left) / framing.scale)),
                (int) Math.min(h, Math.ceil((height - framing.top) / framing.scale)));
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = framing.scale <= .5f ? 2 : 1;
        Bitmap piece = photo.decodeRegion(part, opts);
        background = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(background);
        c.drawBitmap(piece, null, toScreen(part.left, part.top, part.right, part.bottom), smooth);
        if (framing.top > 0) {
            // A very tall screen: carry the top of the sky on upwards, getting darker.
            Bitmap edge = Bitmap.createScaledBitmap(Bitmap.createBitmap(piece, 0, 0, piece.getWidth(), 16), 12, 1, true);
            c.drawBitmap(edge, null, new RectF(0, 0, width, framing.top + 1), smooth);
            Paint darker = new Paint();
            darker.setShader(new LinearGradient(0, 0, 0, framing.top, 0x60000000, 0, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, width, framing.top, darker);
        }
        photo.recycle();
        piece.recycle();
    }

    private RectF toScreen(float l, float t, float r, float b) {
        float s = framing.scale;
        return new RectF(framing.left + s * l, framing.top + s * t, framing.left + s * r, framing.top + s * b);
    }

    @Override
    public void draw(Canvas c, double second, double alpha) throws IOException {
        c.drawBitmap(background, 0, 0, null);
        drawSun(c, second, alpha);
    }

    private void drawSun(Canvas c, double t, double alpha) throws IOException {
        int last = seconds.length - 1;
        if (t >= Timeline.SUNSET || alpha <= 0) return;
        int i = 0;
        while (i < last - 1 && seconds[i + 1] <= t) i++;
        float f = (float) Timeline.clip((t - seconds[i]) / (seconds[i + 1] - seconds[i]));
        String name = names[f < .5f ? i : i + 1];
        if (!name.equals(sunName)) {
            try (InputStream in = assets.open("sun/" + name + ".jpg")) {
                sun = BitmapFactory.decodeStream(in);
            }
            sunName = name;
        }
        float x = xs[i] + f * (xs[i + 1] - xs[i]), y = ys[i] + f * (ys[i + 1] - ys[i]);
        float hw = sun.getWidth() / 2f, hh = sun.getHeight() / 2f;
        light.setAlpha((int) Math.round(255 * alpha));
        c.save();
        c.clipRect(0, 0, c.getWidth(), framing.top + framing.scale * skyline);
        c.drawBitmap(sun, null, toScreen(x - hw, y - hh, x + hw, y + hh), light);
        c.restore();
    }

    @Override
    public WallpaperColors colors() {
        return WallpaperColors.fromBitmap(background);
    }
}
