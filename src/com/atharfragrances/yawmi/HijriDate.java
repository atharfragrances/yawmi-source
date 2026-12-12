package com.atharfragrances.yawmi;

/**
 * Gregorian to Hijri conversion.
 * Uses the Umm al-Qura calendar (the one Saudi Arabia and most apps, including the
 * yawmi web app, follow) for 1400-1499 AH, and falls back to the tabular Kuwaiti
 * algorithm outside that range. Pure Java so it can be tested on a JVM.
 */
public final class HijriDate {

    public static final String[] MONTHS = {
            "محرّم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوّال", "ذو القعدة", "ذو الحجة"
    };

    private static final int FIRST_YEAR = 1400;
    private static final int MONTH_COUNT = 1200;                 // 1400-01 .. 1499-12
    private static final long FIRST_DAY = 3610;                  // epoch day of 1400-01-01
    private static final String LENGTH_BITS =
            "d2b54aea57526e936aaad555aa5b52ba95b49ba4db25d52daa5ad4aea56d4bd23d91da95b4ab"
          + "5a56d2b693b49b6556a9754b6a56caad555b29b92ba95d4ada55aaab595749764baa5b52b6a5"
          + "6d2ae9572a75535a95d49ba4dd26d535aaaad4b6a57527a95b4ab5536c9ae4b6a96b4ada55d2"
          + "5d92dc96d4ad6556d2b693749b64d72ab54b6a5752b6956b2ad94dc95d4aea56caad5556";

    private static int[] cumulative;

    public final int year;
    public final int month;
    public final int day;

    public HijriDate(int year, int month, int day) {
        this.year = year;
        this.month = month;
        this.day = day;
    }

    public static HijriDate fromGregorian(int year, int month, int day) {
        long epoch = epochDay(year, month, day);
        long rel = epoch - FIRST_DAY;
        if (rel >= 0 && rel < totalDays()) {
            int[] cum = cumulativeDays();
            int idx = monthIndex(cum, (int) rel);
            return new HijriDate(FIRST_YEAR + idx / 12, idx % 12 + 1, (int) (rel - cum[idx] + 1));
        }
        return tabular(year, month, day);
    }

    private static int monthIndex(int[] cum, int rel) {
        int lo = 0, hi = MONTH_COUNT - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (cum[mid] <= rel) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    private static int[] cumulativeDays() {
        if (cumulative == null) {
            int[] c = new int[MONTH_COUNT];
            int acc = 0;
            for (int i = 0; i < MONTH_COUNT; i++) {
                c[i] = acc;
                acc += monthLength(i);
            }
            cumulative = c;
        }
        return cumulative;
    }

    private static int totalDays() {
        int[] c = cumulativeDays();
        return c[MONTH_COUNT - 1] + monthLength(MONTH_COUNT - 1);
    }

    private static int monthLength(int index) {
        int nibble = Character.digit(LENGTH_BITS.charAt(index >> 2), 16);
        int shift = 3 - (index & 3);
        return ((nibble >> shift) & 1) == 1 ? 30 : 29;
    }

    /** Days since 1970-01-01 (Howard Hinnant's civil algorithm). */
    public static long epochDay(int year, int month, int day) {
        int y = year - (month <= 2 ? 1 : 0);
        long era = (y >= 0 ? y : y - 399) / 400;
        long yoe = y - era * 400;
        long doy = (153 * (month + (month > 2 ? -3 : 9)) + 2) / 5 + day - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    private static HijriDate tabular(int year, int month, int day) {
        long jd = gregorianToJd(year, month, day);
        long l = jd - 1948440 + 10632;
        long n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        long j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        int m = (int) ((24 * l) / 709);
        int d = (int) (l - (709 * m) / 24);
        int y = (int) (30 * n + j - 30);
        return new HijriDate(y, m, d);
    }

    static long gregorianToJd(int year, int month, int day) {
        int y = year;
        int m = month;
        if (m < 3) {
            y -= 1;
            m += 12;
        }
        long a = y / 100;
        long b = 2 - a + a / 4;
        return (long) (Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524);
    }

    public String monthName() {
        if (month >= 1 && month <= 12) {
            return MONTHS[month - 1];
        }
        return "";
    }

    public String text() {
        return day + " " + monthName() + " " + year + " هـ";
    }
}
