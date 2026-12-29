package io.github.davidjackson.eclipsewallpaper;

/** Fits the photo to a screen so that the Sun's whole path shows. */
final class Framing {
    final float scale;
    /** Screen position of the photo's top left corner. A positive top leaves a gap to fill with more sky. */
    final float left, top;

    Framing(int screenW, int screenH, int photoW, int photoH, float x0, float x1, float y0, float y1) {
        float cover = Math.max((float) screenW / photoW, (float) screenH / photoH);
        float whole = screenW / ((x1 - x0) * 1.06f);
        scale = Math.max((float) screenW / photoW, Math.min(cover, whole));
        left = clamp(screenW / 2f - scale * (x0 + x1) / 2, screenW - scale * photoW, 0);
        float spare = screenH - scale * photoH;
        top = spare >= 0 ? spare : clamp(screenH / 2f - scale * (y0 + y1) / 2, spare, 0);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
