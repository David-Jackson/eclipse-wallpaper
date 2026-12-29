package io.github.davidjackson.eclipsewallpaper;

import java.time.Duration;
import java.time.ZonedDateTime;

/** Which second of the eclipse to show. Second 0 is 19:34:05 in Spain, totality is at 3390, sunset at 6516. */
final class Timeline {
    static final int LOOP = 6540;
    static final int SUNSET = 6516;
    static final int TOTALITY = 3390;
    static final double FADE_IN = 20;

    /** Length of the tap-to-play version, seconds. */
    static final double PLAY = 15;

    private static final double[] CUMULATIVE = new double[SUNSET + 1];

    static {
        for (int t = 1; t <= SUNSET; t++) {
            CUMULATIVE[t] = CUMULATIVE[t - 1] + 1 / speed(t);
        }
    }

    private Timeline() {}

    /** Brisk through the partial phases, slow through totality and sunset. */
    private static double speed(double t) {
        return 13 - 11.6 * clip((160 - Math.abs(t - TOTALITY)) / 90) - 9 * clip((t - 6200) / 100);
    }

    /** Real time: the eclipse repeats all day, and every 12 August it falls at the time of day it really happened. */
    static double at(ZonedDateTime now) {
        double s;
        if (now.getMonthValue() == 8 && now.getDayOfMonth() == 12) {
            s = Duration.between(now.toLocalDate().atTime(19, 34, 5), now.toLocalDateTime()).toMillis() / 1000.;
        } else {
            s = now.toInstant().toEpochMilli() / 1000.;
        }
        return s - LOOP * Math.floor(s / LOOP);
    }

    /** The whole eclipse in PLAY seconds. */
    static double playing(double elapsed) {
        double want = clip(elapsed / PLAY) * CUMULATIVE[SUNSET];
        int lo = 0, hi = SUNSET;
        while (hi - lo > 1) {
            int mid = (lo + hi) / 2;
            if (CUMULATIVE[mid] <= want) lo = mid; else hi = mid;
        }
        return lo + clip((want - CUMULATIVE[lo]) / (CUMULATIVE[hi] - CUMULATIVE[lo]));
    }

    /** Index of the entry closest to a second, in an ascending list. */
    static int nearest(int[] list, double second) {
        int lo = 0, hi = list.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            if (list[mid + 1] - second <= second - list[mid]) lo = mid + 1; else hi = mid;
        }
        return lo;
    }

    /** Milliseconds until the picture is worth drawing again. */
    static long wait(double second) {
        return Math.abs(second - TOTALITY) < 100 ? 1000 : 5000;
    }

    static double clip(double x) {
        return Math.max(0, Math.min(1, x));
    }
}
