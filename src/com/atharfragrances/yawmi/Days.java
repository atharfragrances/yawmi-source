package com.atharfragrances.yawmi;

import java.util.Calendar;
import java.util.Locale;

public final class Days {

    public static final String[] GREGORIAN_MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };
    public static final String[] WEEKDAYS = {
            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };

    private Days() {
    }

    public static String key(int y, int month, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", y, month, day);
    }

    public static String key(Calendar c) {
        return key(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static String today() {
        return key(Calendar.getInstance());
    }

    public static Calendar parse(String key) {
        Calendar c = Calendar.getInstance();
        c.clear();
        try {
            c.set(Integer.parseInt(key.substring(0, 4)), Integer.parseInt(key.substring(5, 7)) - 1,
                    Integer.parseInt(key.substring(8, 10)));
        } catch (Exception e) {
            return Calendar.getInstance();
        }
        return c;
    }

    public static String add(String key, int days) {
        Calendar c = parse(key);
        c.add(Calendar.DAY_OF_MONTH, days);
        return key(c);
    }

    public static int minutesNow() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    public static int weekdayIndex(String key) {
        return parse(key).get(Calendar.DAY_OF_WEEK) - 1;
    }

    public static String weekdayName(String key) {
        return WEEKDAYS[weekdayIndex(key)];
    }

    public static String gregorianText(String key) {
        Calendar c = parse(key);
        return c.get(Calendar.DAY_OF_MONTH) + " " + GREGORIAN_MONTHS[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    public static String shortDay(String key) {
        Calendar c = parse(key);
        return c.get(Calendar.DAY_OF_MONTH) + " " + GREGORIAN_MONTHS[c.get(Calendar.MONTH)].substring(0, 3);
    }

    /** تصحيح هجري بالأيام من الإعدادات (‎-٢ لـ+٢). بيتظبط في Ui.apply. */
    public static int hijriOffset = 0;

    public static HijriDate hijri(String key) {
        Calendar c = parse(key);
        if (hijriOffset != 0) {
            c.add(Calendar.DAY_OF_MONTH, hijriOffset);
        }
        return HijriDate.fromGregorian(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static String hijriText(String key) {
        return hijri(key).text();
    }

    /** Milliseconds for a given day key at a minutes-of-day value, in the device timezone. */
    public static long millis(String key, int minutes) {
        Calendar c = parse(key);
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static String clock(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int m = c.get(Calendar.MINUTE);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return h12 + ":" + (m < 10 ? "0" + m : String.valueOf(m)) + " " + (h < 12 ? "ص" : "م");
    }
}
