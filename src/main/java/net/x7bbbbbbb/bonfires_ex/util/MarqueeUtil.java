package net.x7bbbbbbb.bonfires_ex.util;

import net.minecraft.util.Util;

public final class MarqueeUtil {

    private MarqueeUtil() {
    }

    public static int offset(int maxScroll, long speed, long pauseDuration) {
        if (maxScroll <= 0) {
            return 0;
        }
        long loopTime = (maxScroll * speed * 2) + (pauseDuration * 2);
        long progress = Util.getMeasuringTimeMs() % loopTime;
        if (progress < pauseDuration) {
            return 0;
        } else if (progress < pauseDuration + (maxScroll * speed)) {
            return (int) ((progress - pauseDuration) / speed);
        } else if (progress < (pauseDuration * 2) + (maxScroll * speed)) {
            return maxScroll;
        } else {
            long backwardProgress = progress - ((pauseDuration * 2) + (maxScroll * speed));
            return maxScroll - (int) (backwardProgress / speed);
        }
    }
}
