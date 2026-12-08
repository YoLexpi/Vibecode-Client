package dev.vibecode.render;

/** Rolling one second window of mouse clicks for the CPS counter. */
public final class ClickTracker {
    private static final long[] LEFT = new long[64];
    private static final long[] RIGHT = new long[64];
    private static int leftIndex;
    private static int rightIndex;

    public static void press(int button) {
        long now = System.currentTimeMillis();
        if (button == 0) {
            LEFT[leftIndex % LEFT.length] = now;
            leftIndex++;
        } else if (button == 1) {
            RIGHT[rightIndex % RIGHT.length] = now;
            rightIndex++;
        }
    }

    public static int cps(int button) {
        long now = System.currentTimeMillis();
        long[] buffer = button == 0 ? LEFT : RIGHT;
        int count = 0;
        for (long stamp : buffer) {
            if (stamp != 0 && now - stamp <= 1000) {
                count++;
            }
        }
        return count;
    }

    private ClickTracker() {
    }
}
