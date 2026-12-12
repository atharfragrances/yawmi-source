package com.atharfragrances.yawmi;

/** Offline prayer time calculation. Pure Java, no Android imports, so it can be tested on a JVM. */
public final class PrayerCalc {

    public static final int FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;

    public static final int METHOD_EGYPT = 0, METHOD_MWL = 1, METHOD_ISNA = 2, METHOD_MAKKAH = 3, METHOD_KARACHI = 4;

    public static final String[] METHOD_NAMES = {
            "الهيئة المصرية العامة للمساحة",
            "رابطة العالم الإسلامي",
            "أمريكا الشمالية (ISNA)",
            "أم القرى (مكة)",
            "جامعة العلوم الإسلامية بكراتشي"
    };

    public static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};

    /** The five prayers that are logged, as indices into NAMES / the times array. */
    public static final int[] LOG = {FAJR, DHUHR, ASR, MAGHRIB, ISHA};
    public static final String[] LOG_NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};

    /** Logical prayer index (0..4) for a time index (0..5), or -1 for sunrise. */
    public static int logIndex(int timeIndex) {
        for (int i = 0; i < LOG.length; i++) {
            if (LOG[i] == timeIndex) {
                return i;
            }
        }
        return -1;
    }

    private PrayerCalc() {
    }

    /**
     * @return hours after local midnight for FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA.
     *         NaN entries are replaced with a high latitude fallback before returning.
     */
    public static double[] compute(int year, int month, int day, double lat, double lng,
                                   double tzHours, int method, boolean hanafi, int[] adjMinutes) {
        double jd = julian(year, month, day) - lng / (15.0 * 24.0);
        double[] sp = sunPosition(jd);
        double decl = sp[0];
        double noon = fixHour(12.0 - sp[1]) + tzHours - lng / 15.0;

        double fajrAngle;
        double ishaAngle = 0;
        int ishaMinutes = 0;
        switch (method) {
            case METHOD_MWL:
                fajrAngle = 18.0;
                ishaAngle = 17.0;
                break;
            case METHOD_ISNA:
                fajrAngle = 15.0;
                ishaAngle = 15.0;
                break;
            case METHOD_MAKKAH:
                fajrAngle = 18.5;
                ishaMinutes = 90;
                break;
            case METHOD_KARACHI:
                fajrAngle = 18.0;
                ishaAngle = 18.0;
                break;
            case METHOD_EGYPT:
            default:
                fajrAngle = 19.5;
                ishaAngle = 17.5;
                break;
        }

        double shadow = hanafi ? 2.0 : 1.0;
        double asrAngle = Math.toDegrees(Math.atan(1.0 / (shadow + Math.tan(Math.toRadians(Math.abs(lat - decl))))));

        double sunrise = noon - hourAngle(-0.833, decl, lat);
        double fajr = noon - hourAngle(-fajrAngle, decl, lat);
        double asr = noon + hourAngle(asrAngle, decl, lat);
        double maghrib = noon + hourAngle(-0.833, decl, lat);
        double isha = ishaMinutes > 0 ? maghrib + ishaMinutes / 60.0 : noon + hourAngle(-ishaAngle, decl, lat);

        // High latitude fallback: split the night by the twilight angle / 60.
        if (Double.isNaN(sunrise) || Double.isNaN(maghrib)) {
            sunrise = Double.isNaN(sunrise) ? noon - 6 : sunrise;
            maghrib = Double.isNaN(maghrib) ? noon + 6 : maghrib;
        }
        double night = 24.0 - (maghrib - sunrise);
        if (Double.isNaN(fajr)) {
            fajr = sunrise - night * (fajrAngle / 60.0);
        }
        if (Double.isNaN(isha)) {
            isha = maghrib + night * (ishaAngle / 60.0);
        }
        if (Double.isNaN(asr)) {
            asr = noon + (maghrib - noon) / 2.0;
        }

        double[] t = {fajr, sunrise, noon, asr, maghrib, isha};
        if (adjMinutes != null) {
            for (int i = 0; i < t.length && i < adjMinutes.length; i++) {
                t[i] += adjMinutes[i] / 60.0;
            }
        }
        for (int i = 0; i < t.length; i++) {
            t[i] = fixHour(t[i]);
        }
        return t;
    }

    public static int[] toMinutes(double[] hours) {
        int[] out = new int[hours.length];
        for (int i = 0; i < hours.length; i++) {
            out[i] = (int) Math.round(hours[i] * 60.0);
        }
        return out;
    }

    public static String format(int minutesOfDay) {
        int m = ((minutesOfDay % 1440) + 1440) % 1440;
        int h24 = m / 60;
        int mm = m % 60;
        int h12 = h24 % 12;
        if (h12 == 0) {
            h12 = 12;
        }
        String suffix = h24 < 12 ? "ص" : "م";
        return h12 + ":" + (mm < 10 ? "0" + mm : String.valueOf(mm)) + " " + suffix;
    }

    /** Index (0..5) of the next prayer after the given minutes-of-day, plus how many minutes away. */
    public static int[] next(int[] times, int nowMinutes) {
        int best = -1;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < times.length; i++) {
            if (i == SUNRISE) {
                continue;
            }
            int diff = times[i] - nowMinutes;
            if (diff < 0) {
                diff += 1440;
            }
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }
        return new int[]{best, bestDiff};
    }

    static double hourAngle(double altitude, double decl, double lat) {
        double c = (Math.sin(Math.toRadians(altitude))
                - Math.sin(Math.toRadians(lat)) * Math.sin(Math.toRadians(decl)))
                / (Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(decl)));
        if (c > 1.0 || c < -1.0) {
            return Double.NaN;
        }
        return Math.toDegrees(Math.acos(c)) / 15.0;
    }

    static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * Math.sin(Math.toRadians(g)) + 0.020 * Math.sin(Math.toRadians(2 * g)));
        double e = 23.439 - 0.00000036 * d;
        double ra = Math.toDegrees(Math.atan2(Math.cos(Math.toRadians(e)) * Math.sin(Math.toRadians(l)),
                Math.cos(Math.toRadians(l)))) / 15.0;
        double eqt = q / 15.0 - fixHour(ra);
        double decl = Math.toDegrees(Math.asin(Math.sin(Math.toRadians(e)) * Math.sin(Math.toRadians(l))));
        return new double[]{decl, eqt};
    }

    static double julian(int year, int month, int day) {
        int y = year;
        int m = month;
        if (m <= 2) {
            y -= 1;
            m += 12;
        }
        double a = Math.floor(y / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
    }

    static double fixAngle(double a) {
        return fix(a, 360.0);
    }

    static double fixHour(double a) {
        return fix(a, 24.0);
    }

    static double fix(double a, double b) {
        return a - b * Math.floor(a / b);
    }
}
