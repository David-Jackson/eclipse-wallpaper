package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.Choreographer;
import android.view.SurfaceHolder;
import android.view.ViewConfiguration;

import java.io.IOException;
import java.time.ZonedDateTime;

/** Keeps time, answers taps and redraws. Starts with the landscape. */
public class EclipseWallpaper extends WallpaperService {
    private static final String TAG = "EclipseWallpaper";
    private static final double FADE_OUT = .8;     // seconds, from the tap-to-play version back to real time

    private static final double ZOOM = 1.4;         // seconds

    boolean startsZoomedIn() {
        return false;
    }

    /** Where double taps are remembered, under the name of the wallpaper's class. */
    static SharedPreferences views(Context context) {
        return context.getSharedPreferences("views", MODE_PRIVATE);
    }

    @Override
    public Engine onCreateEngine() {
        return new EclipseEngine();
    }

    private class EclipseEngine extends Engine {
        private final Scene scene = new Scene(getAssets());
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable singleTap = this::playOrStop;
        private final Paint credit = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Choreographer choreographer = Choreographer.getInstance();
        private final Choreographer.FrameCallback tick = time -> draw();
        private boolean ready, visible;
        private long playStart = -1;
        private boolean tapped;
        /** 0 is the landscape, 1 the centred Sun. */
        private boolean zoomedIn;
        private double zoom, zoomFrom;
        private long zoomStart = -1;

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            credit.setColor(0xB3FFFFFF);
            credit.setTextAlign(Paint.Align.CENTER);
            credit.setTextSize(Math.min(width, height) * .034f);
            showView();
            try {
                scene.prepare(width, height);
                ready = true;
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            notifyColorsChanged();
            draw();
        }

        @Override
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            super.onSurfaceRedrawNeeded(holder);
            draw();
        }

        @Override
        public void onVisibilityChanged(boolean now) {
            visible = now;
            forgetTap();
            showView();
            playStart = now && isPreview() ? SystemClock.elapsedRealtime() : -1;       // show it off when choosing it
            if (now) draw(); else choreographer.removeFrameCallback(tick);
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            visible = false;
            forgetTap();
            choreographer.removeFrameCallback(tick);
        }

        /** Go straight to the view that was chosen last. */
        private void showView() {
            boolean before = zoomedIn;
            zoomedIn = views(EclipseWallpaper.this).getBoolean(EclipseWallpaper.this.getClass().getName(), startsZoomedIn());
            zoom = zoomedIn ? 1 : 0;
            zoomStart = -1;
            if (ready && zoomedIn != before) notifyColorsChanged();
        }

        /** A tap on an empty spot of the home screen plays the whole eclipse or stops it, a double tap zooms in or out. */
        @Override
        public Bundle onCommand(String action, int x, int y, int z, Bundle extras, boolean resultRequested) {
            if (WallpaperManager.COMMAND_TAP.equals(action)) {
                if (tapped) {
                    forgetTap();
                    zoomInOrOut();
                } else {
                    tapped = true;
                    handler.postDelayed(singleTap, ViewConfiguration.getDoubleTapTimeout());
                }
            }
            return super.onCommand(action, x, y, z, extras, resultRequested);
        }

        private void forgetTap() {
            tapped = false;
            handler.removeCallbacks(singleTap);
        }

        private void playOrStop() {
            tapped = false;
            playStart = playStart < 0 ? SystemClock.elapsedRealtime() : -1;
            draw();
        }

        private void zoomInOrOut() {
            zoomedIn = !zoomedIn;
            views(EclipseWallpaper.this).edit().putBoolean(EclipseWallpaper.this.getClass().getName(), zoomedIn).apply();
            zoomFrom = zoom;
            zoomStart = SystemClock.elapsedRealtime();
            draw();
        }

        private void draw() {
            choreographer.removeFrameCallback(tick);
            if (!ready) return;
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
            if (zoomStart >= 0) {
                double p = Timeline.clip((SystemClock.elapsedRealtime() - zoomStart) / 1000. / ZOOM);
                zoom = zoomFrom + ((zoomedIn ? 1 : 0) - zoomFrom) * p * p * (3 - 2 * p);
                if (p < 1) {
                    wait = 0;
                } else {
                    zoomStart = -1;
                    notifyColorsChanged();
                }
            }
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockHardwareCanvas();
                if (c != null) {
                    scene.draw(c, t, alpha, zoom);
                    if (isPreview()) drawCredit(c);
                }
            } catch (IOException | IllegalStateException e) {
                Log.w(TAG, "frame skipped", e);
            } finally {
                if (c != null) holder.unlockCanvasAndPost(c);
            }
            if (visible) choreographer.postFrameCallbackDelayed(tick, wait);
        }

        private void drawCredit(Canvas c) {
            float x = c.getWidth() / 2f, y = c.getHeight() * .18f;
            c.drawText(getString(R.string.credit), x, y, credit);
            c.drawText(getString(R.string.credit_details), x, y + 1.5f * credit.getTextSize(), credit);
        }

        @Override
        public WallpaperColors onComputeColors() {
            return ready ? scene.colors(zoomedIn) : null;
        }
    }
}
