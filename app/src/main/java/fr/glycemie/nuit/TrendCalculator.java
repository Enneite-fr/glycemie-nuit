package fr.glycemie.nuit;

import java.util.ArrayList;
import java.util.List;

public final class TrendCalculator {
    private static final long MIN_SPAN_MS = 480000;
    private static final long WINDOW_MS = 960000;

    private TrendCalculator() {
    }

    /** Ajoute un point à l'historique et oublie ceux qui sortent de la fenêtre. */
    public static String append(String history, long time, int mgdl) {
        StringBuilder sb = new StringBuilder();
        for (long[] point : decode(history)) {
            if (point[0] < time - 50000 && point[0] >= time - WINDOW_MS) {
                sb.append(point[0]).append(':').append(point[1]).append(';');
            }
        }
        return sb.append(time).append(':').append(mgdl).toString();
    }

    /** Pente en mg/dL par minute (moindres carrés), NaN s'il n'y a pas assez de points. */
    public static float rate(String history) {
        List<long[]> points = decode(history);
        int n = points.size();
        if (n < 3) {
            return Float.NaN;
        }
        long start = points.get(0)[0];
        if (points.get(n - 1)[0] - start < MIN_SPAN_MS) {
            return Float.NaN;
        }
        double sumX = 0;
        double sumY = 0;
        double sumXX = 0;
        double sumXY = 0;
        for (long[] point : points) {
            double x = (point[0] - start) / 60000.0d;
            sumX += x;
            sumY += point[1];
            sumXX += x * x;
            sumXY += x * point[1];
        }
        return (float) ((n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX));
    }

    private static List<long[]> decode(String history) {
        ArrayList arrayList = new ArrayList();
        if (history != null && !history.isEmpty()) {
            for (String entry : history.split(";")) {
                String[] split = entry.split(":");
                if (split.length == 2) {
                    try {
                        arrayList.add(new long[]{Long.parseLong(split[0]), Long.parseLong(split[1])});
                    } catch (NumberFormatException e) {
                    }
                }
            }
        }
        return arrayList;
    }
}
