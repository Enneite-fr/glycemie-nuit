package fr.glycemie.nuit;

import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NotificationParser {
    public static final int HIGH_MGDL = 401;
    public static final int LOW_MGDL = 39;
    public static final float MMOL_TO_MGDL = 18.0182f;
    private static final Pattern NUMBER = Pattern.compile("\\d{1,3}(?:\\.\\d{1,2})?");
    private static final Pattern NUMBER_WITH_UNIT = Pattern.compile("(?<![\\d.])([<>≤≥]?)\\s*(\\d{1,3}(?:\\.\\d{1,2})?)\\s*(mg/dl|mmol/l)");

    private NotificationParser() {
    }

    public static Reading parse(List<String> list, String str) {
        return parse(list, str, false, true);
    }

    /**
     * @param wholeOnly ne lire que les textes réduits à la glycémie, jamais un nombre dans une phrase
     *                  (« en dessous de 70 mg/dL » est un seuil d'alerte)
     * @param words     accepter « haut » et « bas » comme valeurs hors limites
     */
    static Reading parse(List<String> list, String str, boolean wholeOnly, boolean words) {
        String lowerCase = str == null ? "" : str.toLowerCase(Locale.ROOT);
        boolean contains = lowerCase.contains("mmol");
        boolean contains2 = lowerCase.contains("mgdl");
        Trend trend = Trend.NONE;
        for (String str2 : list) {
            if (trend == Trend.NONE) {
                trend = Trend.fromText(str2);
            }
        }
        Iterator<String> it = list.iterator();
        Reading reading = null;
        while (it.hasNext()) {
            Reading parseWhole = parseWhole(clean(it.next()), contains, contains2, trend);
            if (parseWhole != null) {
                if (reading != null && reading.mgdl != parseWhole.mgdl) {
                    return null;
                }
                reading = parseWhole;
            }
        }
        if (reading != null) {
            return reading;
        }
        Iterator<String> it2 = list.iterator();
        while (!wholeOnly && it2.hasNext()) {
            Matcher matcher = NUMBER_WITH_UNIT.matcher(clean(it2.next()));
            while (matcher.find()) {
                Reading build = build(matcher.group(1), matcher.group(2), matcher.group(3).startsWith("mmol"), trend);
                if (build != null) {
                    if (reading != null && reading.mgdl != build.mgdl) {
                        return null;
                    }
                    reading = build;
                }
            }
        }
        if (reading != null) {
            return reading;
        }
        if (!words) {
            return null;
        }
        Iterator<String> it3 = list.iterator();
        Reading reading2 = reading;
        while (it3.hasNext()) {
            String clean = clean(it3.next());
            int i = (clean.equals("high") || clean.equals("hi") || clean.equals("haut")) ? HIGH_MGDL : (clean.equals("low") || clean.equals("lo") || clean.equals("bas")) ? 39 : 0;
            if (i != 0) {
                if (reading2 != null && reading2.mgdl != i) {
                    return null;
                }
                reading2 = new Reading(i, i, trend, 0L);
            }
        }
        return reading2;
    }

    private static Reading parseWhole(String str, boolean z, boolean z2, Trend trend) {
        boolean contains = str.contains("mmol/l");
        boolean contains2 = str.contains("mg/dl");
        String trim = str.replace("mmol/l", "").replace("mg/dl", "").trim();
        String str2 = "";
        if (!trim.isEmpty() && "<>≤≥".indexOf(trim.charAt(0)) >= 0) {
            str2 = trim.substring(0, 1);
            trim = trim.substring(1).trim();
        }
        if (!NUMBER.matcher(trim).matches()) {
            return null;
        }
        if (contains || contains2) {
            z = contains;
        } else if (!z && !z2) {
            z = trim.contains(".");
        }
        return build(str2, trim, z, trend);
    }

    private static Reading build(String str, String str2, boolean z, Trend trend) {
        if (!z && str2.contains(".")) {
            return null;
        }
        float parseFloat = Float.parseFloat(str2);
        int round = Math.round(z ? 18.0182f * parseFloat : parseFloat);
        if (round < 36 || round > 505) {
            return null;
        }
        if (str.equals("<") || str.equals("≤")) {
            if (round <= 45) {
                return new Reading(39, 39.0f, trend, 0L);
            }
            return null;
        }
        if (str.equals(">") || str.equals("≥")) {
            if (round >= 395) {
                return new Reading(HIGH_MGDL, 401.0f, trend, 0L);
            }
            return null;
        }
        if (!z) {
            parseFloat = round;
        }
        return new Reading(round, parseFloat, trend, 0L);
    }

    static String clean(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        char[] charArray = str.toLowerCase(Locale.ROOT).toCharArray();
        int length = charArray.length;
        for (int i = 0; i < length; i++) {
            char c = charArray[i];
            boolean z = (c >= 8592 && c <= 8703) || (c >= 9984 && c <= 10175) || ((c >= 10496 && c <= 10623) || (c >= 11008 && c <= 11263));
            boolean z2 = c == 8288 || c == 65039 || c == 65038 || (c >= 8203 && c <= 8207);
            if (!z && !z2) {
                if (Character.isSpaceChar(c) || Character.isWhitespace(c)) {
                    c = ' ';
                } else if (c == ',') {
                    c = '.';
                }
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }
}
