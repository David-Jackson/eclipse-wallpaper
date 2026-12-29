package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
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
import android.os.Bundle;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.Choreographer;
import android.view.SurfaceHolder;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

public class EclipseWallpaper extends WallpaperService {
    private static final String TAG = "EclipseWallpaper";
    private static final double FADE_OUT = .8;     // seconds, from the tap-to-play version back to real time

    @Override
    public Engine onCreateEngine() {
        return new EclipseEngine();
    }

    private class EclipseEngine extends Engine {
        private final AssetManager assets = getAssets();
        private final Choreographer choreographer = Choreographer.getInstance();
        private final Choreographer.FrameCallback tick = time -> draw();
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
        private boolean visible;
        private long playStart = -1;

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            light.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SCREEN));
            try {
                readTables();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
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

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            try {
                prepare(width, height);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            notifyColorsChanged();
            draw();
        }

        /** Draw the part of the photo that this screen shows once, at screen size. */
        private void prepare(int width, int height) throws IOException {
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
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            super.onSurfaceRedrawNeeded(holder);
            draw();
        }

        @Override
        public void onVisibilityChanged(boolean now) {
            visible = now;
            playStart = now && isPreview() ? SystemClock.elapsedRealtime() : -1;       // show it off when choosing it
            if (now) draw(); else choreographer.removeFrameCallback(tick);
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            visible = false;
            choreographer.removeFrameCallback(tick);
        }

        /** A tap on an empty spot of the home screen plays the whole eclipse; another one stops it. */
        @Override
        public Bundle onCommand(String action, int x, int y, int z, Bundle extras, boolean resultRequested) {
            if (WallpaperManager.COMMAND_TAP.equals(action)) {
                playStart = playStart < 0 ? SystemClock.elapsedRealtime() : -1;
                draw();
            }
            return super.onCommand(action, x, y, z, extras, resultRequested);
        }

        private void draw() {
            choreographer.removeFrameCallback(tick);
            if (background == null) return;
            double t = Timeline.at(ZonedDateTime.now()), alpha = Timeline.clip(t / Timeline.FADE_IN);
            long wait = Timeline.wait(t);
            if (playStart >= 0) {
                double elapsed = (SystemClock.elapsedRealtime() - playStart) / 1000.;
                double after = elapsed - Timeline.PLAY;
                if (after < 0) {
                    t = Timeline.playing(elapsed);
                    alpha = Timeline.clip(elapsed / .4);
                } else {
                    alpha *= Timeline.clip(after / FADE_OUT);
                    if (after > FADE_OUT) playStart = -1;
                }
                wait = 0;
            }
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockHardwareCanvas();
                if (c != null) {
                    c.drawBitmap(background, 0, 0, null);
                    drawSun(c, t, alpha);
                }
            } catch (IOException | IllegalStateException e) {
                Log.w(TAG, "frame skipped", e);
            } finally {
                if (c != null) holder.unlockCanvasAndPost(c);
            }
            if (visible) choreographer.postFrameCallbackDelayed(tick, wait);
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
        public WallpaperColors onComputeColors() {
            return background == null ? null : WallpaperColors.fromBitmap(background);
        }
    }
}
