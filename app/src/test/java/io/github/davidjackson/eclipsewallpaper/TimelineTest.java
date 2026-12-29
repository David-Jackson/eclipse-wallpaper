package io.github.davidjackson.eclipsewallpaper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;

public class TimelineTest {
    private static double at(int y, int mo, int d, int h, int mi, int s, String zone) {
        return Timeline.at(ZonedDateTime.of(y, mo, d, h, mi, s, 0, ZoneId.of(zone)));
    }

    @Test
    public void anniversaryFollowsTheClockAnywhere() {
        for (String zone : new String[] {"Europe/Madrid", "America/New_York", "Asia/Tokyo"}) {
            assertEquals(0, at(2027, 8, 12, 19, 34, 5, zone), 1e-6);
            assertEquals(Timeline.TOTALITY, at(2030, 8, 12, 20, 30, 35, zone), 1e-6);
        }
    }

    @Test
    public void alwaysWithinTheLoop() {
        ZonedDateTime t = ZonedDateTime.of(2027, 8, 11, 0, 0, 0, 0, ZoneId.of("America/New_York"));
        for (int i = 0; i < 4000; i++, t = t.plusSeconds(61)) {
            double s = Timeline.at(t);
            assertTrue(s >= 0 && s < Timeline.LOOP);
        }
    }

    @Test
    public void playbackRunsFromStartToSunset() {
        assertEquals(0, Timeline.playing(0), 1e-6);
        assertEquals(Timeline.SUNSET, Timeline.playing(Timeline.PLAY), 1e-3);
        double last = -1;
        for (double e = 0; e <= Timeline.PLAY; e += .01) {
            double s = Timeline.playing(e);
            assertTrue(s > last);
            last = s;
        }
    }

    @Test
    public void nearestPicture() {
        int[] list = {0, 10, 20, 21, 22, 30};
        assertEquals(0, Timeline.nearest(list, 0));
        assertEquals(0, Timeline.nearest(list, 4.9));
        assertEquals(1, Timeline.nearest(list, 5.1));
        assertEquals(3, Timeline.nearest(list, 21.2));
        assertEquals(5, Timeline.nearest(list, 99));
    }

    @Test
    public void closeupBringsTheSunToTheMiddle() {
        Closeup c = new Closeup(300, 900, 540, 1200, 7);
        assertEquals(1, c.scale(0), 1e-9);
        assertEquals(540, c.x + c.scale(1) * (300 - c.x), 1e-6);
        assertEquals(1200, c.y + c.scale(1) * (900 - c.y), 1e-6);
    }

    @Test
    public void wholePathIsOnScreen() {
        int[][] screens = {{1080, 1920}, {1080, 2400}, {1440, 3120}, {1080, 2640}, {2400, 1080}, {2200, 2480}, {720, 1600}};
        for (int[] s : screens) {
            Framing f = new Framing(s[0], s[1], 4160, 3120, 1352, 2926, 759, 2218);
            assertTrue(f.left <= 0 && f.left + f.scale * 4160 >= s[0] - .1);
            assertTrue(f.top + f.scale * 3120 >= s[1] - .1);
            assertTrue(f.left + f.scale * 1352 >= 0 && f.left + f.scale * 2926 <= s[0]);
            assertTrue(f.top + f.scale * 759 >= 0 && f.top + f.scale * 2218 <= s[1]);
        }
    }
}
