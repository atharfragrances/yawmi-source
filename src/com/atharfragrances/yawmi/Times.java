package com.atharfragrances.yawmi;

import java.util.Calendar;
import java.util.TimeZone;

/** Prayer times for one day, using the saved location and calculation settings. */
public final class Times {

    private Times() {
    }

    public static int[] forDay(Prefs p, String day) {
        Calendar c = Days.parse(day);
        TimeZone tz = TimeZone.getDefault();
        double offset = tz.getOffset(c.getTimeInMillis()) / 3600000.0;
        return PrayerCalc.toMinutes(PrayerCalc.compute(
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                p.lat(), p.lng(), offset, p.method(), p.hanafi(), p.adjustments()));
    }

    public static int[] today(Prefs p) {
        return forDay(p, Days.today());
    }

    /** {prayer index, minutes remaining} for the next prayer. */
    public static int[] next(Prefs p) {
        int[] t = today(p);
        return PrayerCalc.next(t, Days.minutesNow());
    }
}
