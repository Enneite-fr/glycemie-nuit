package fr.glycemie.nuit;

public final class Reading {
    /** Au-delà, la valeur n'est plus présentée comme actuelle. */
    static final long STALE_AFTER_MS = 600000;

    public final float glucose;
    public final int mgdl;
    public final long time;
    public final Trend trend;

    public Reading(int i, float f, Trend trend, long j) {
        this.mgdl = i;
        this.glucose = f;
        this.trend = trend;
        this.time = j;
    }

    boolean isStale(long now) {
        return now - time > STALE_AFTER_MS;
    }
}
