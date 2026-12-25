package fr.glycemie.nuit;

public final class Reading {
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
}
