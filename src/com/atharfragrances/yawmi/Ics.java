package com.atharfragrances.yawmi;

import java.util.Locale;

/** Builds an .ics calendar file with the prayer times, generated on the device. */
public final class Ics {

    private Ics() {
    }

    public static String build(Prefs p, int days) {
        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//Yawmi//Prayer times//AR\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        sb.append("METHOD:PUBLISH\r\n");
        sb.append("X-WR-CALNAME:مواقيت الصلاة - يومي\r\n");

        for (int d = 0; d < days; d++) {
            String day = Days.add(Days.today(), d);
            int[] times = Times.forDay(p, day);
            for (int i = 0; i < PrayerCalc.LOG.length; i++) {
                int timeIndex = PrayerCalc.LOG[i];
                long start = Days.millis(day, times[timeIndex]);
                long end = start + 15 * 60000L;
                sb.append("BEGIN:VEVENT\r\n");
                sb.append("UID:yawmi-").append(day).append('-').append(timeIndex)
                        .append('@').append(p.city().replaceAll("\\s+", "")).append("\r\n");
                sb.append("DTSTAMP:").append(stamp(System.currentTimeMillis())).append("\r\n");
                sb.append("DTSTART:").append(stamp(start)).append("\r\n");
                sb.append("DTEND:").append(stamp(end)).append("\r\n");
                sb.append("SUMMARY:صلاة ").append(PrayerCalc.NAMES[timeIndex]).append("\r\n");
                sb.append("DESCRIPTION:مواقيت محسوبة بتطبيق يومي\r\n");
                sb.append("BEGIN:VALARM\r\n");
                sb.append("TRIGGER:-PT10M\r\n");
                sb.append("ACTION:DISPLAY\r\n");
                sb.append("DESCRIPTION:صلاة ").append(PrayerCalc.NAMES[timeIndex]).append("\r\n");
                sb.append("END:VALARM\r\n");
                sb.append("END:VEVENT\r\n");
            }
        }
        sb.append("END:VCALENDAR\r\n");
        return sb.toString();
    }

    private static String stamp(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(millis);
        return String.format(Locale.US, "%04d%02d%02dT%02d%02d%02dZ",
                c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
                c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.HOUR_OF_DAY),
                c.get(java.util.Calendar.MINUTE), c.get(java.util.Calendar.SECOND));
    }
}
