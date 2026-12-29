package io.github.davidjackson.eclipsewallpaper;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.Choreographer;
import android.view.SurfaceHolder;

import java.io.IOException;
import java.time.ZonedDateTime;

/** Keeps time and redraws; the scene decides what there is to see. */
public class EclipseWallpaper extends WallpaperService {
    private static final String TAG = "EclipseWallpaper";
    private static final double FADE_OUT = .8;     // seconds, from the tap-to-play version back to real time

    Scene scene() {
        return new LandscapeScene(getAssets());
    }

    @Override
    public Engine onCreateEngine() {
        return new EclipseEngine();
    }

    private class EclipseEngine extends Engine {
        private final Scene scene = scene();
        private final Choreographer choreographer = Choreographer.getInstance();
        private final Choreographer.FrameCallback tick = time -> draw();
        private boolean ready, visible;
        private long playStart = -1;

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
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
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockHardwareCanvas();
                if (c != null) scene.draw(c, t, alpha);
            } catch (IOException | IllegalStateException e) {
                Log.w(TAG, "frame skipped", e);
            } finally {
                if (c != null) holder.unlockCanvasAndPost(c);
            }
            if (visible) choreographer.postFrameCallbackDelayed(tick, wait);
        }

        @Override
        public WallpaperColors onComputeColors() {
            return ready ? scene.colors() : null;
        }
    }
}
