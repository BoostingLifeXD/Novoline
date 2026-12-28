package cc.novoline.utils;

public final class Timer {

    /* fields */
    private long lastMS;
    private long lastNanos = Long.MIN_VALUE;

    /* constructors */
    public Timer() {
        this.lastMS = 0L;
    }

    /* methods */
    public boolean sleep(long time) {
        if (time() >= time) {
            reset();
            return true;
        }

        return false;
    }

    public boolean check(float milliseconds) {
        return hasElapsed(milliseconds);
    }

    public boolean delay(double milliseconds) {
        return hasElapsed(milliseconds);
    }

    public void reset() {
        this.lastNanos = System.nanoTime();
        this.lastMS = this.lastNanos / 1000000L;
    }

    public long time() {
        return elapsedNanos() / 1000000L;
    }

    public long getCurrentMS() {
        return System.nanoTime() / 1000000L;
    }

    public double getLastDelay () {
        return elapsedNanos() / 1000000D;
    }

    public long getLastMS() {
        return lastMS;
    }

    private boolean hasElapsed(double milliseconds) {
        if (Double.isNaN(milliseconds)) {
            return false;
        }
        return elapsedNanos() / 1000000D >= milliseconds;
    }

    private long elapsedNanos() {
        if (lastNanos == Long.MIN_VALUE) {
            long now = System.nanoTime();
            return now >= 0L ? now : Long.MAX_VALUE;
        }

        long elapsed = System.nanoTime() - lastNanos;
        return elapsed >= 0L ? elapsed : 0L;
    }
}
