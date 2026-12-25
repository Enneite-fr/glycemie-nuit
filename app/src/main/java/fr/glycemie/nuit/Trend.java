package fr.glycemie.nuit;

public enum Trend {
    DOUBLE_UP("⇈"),
    UP("↑"),
    UP_45("↗"),
    FLAT("→"),
    DOWN_45("↘"),
    DOWN("↓"),
    DOUBLE_DOWN("⇊"),
    NONE("");

    public final String arrow;

    Trend(String str) {
        this.arrow = str;
    }

    public static Trend fromRate(float f) {
        return Float.isNaN(f) ? NONE : f >= 3.0f ? DOUBLE_UP : f >= 2.0f ? UP : f >= 1.0f ? UP_45 : f > -1.0f ? FLAT : f > -2.0f ? DOWN_45 : f > -3.0f ? DOWN : DOUBLE_DOWN;
    }

    public static Trend fromSlopeName(String str) {
        if (str == null) {
            return NONE;
        }
        switch (str) {
            case "DoubleUp":
                return DOUBLE_UP;
            case "SingleUp":
                return UP;
            case "FortyFiveUp":
                return UP_45;
            case "Flat":
                return FLAT;
            case "FortyFiveDown":
                return DOWN_45;
            case "SingleDown":
                return DOWN;
            case "DoubleDown":
                return DOUBLE_DOWN;
            default:
                return NONE;
        }
    }

    public static Trend fromText(String str) {
        if (str != null) {
            for (Trend trend : values()) {
                if (trend != NONE && str.contains(trend.arrow)) {
                    return trend;
                }
            }
        }
        return NONE;
    }
}
