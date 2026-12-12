package com.atharfragrances.yawmi;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Schedules the prayer alarms, the pre-prayer reminders, the suhoor alarm and the wake check. */
public final class Alarms {

    private static final int RC_PRAYER = 2000;
    private static final int RC_PRE = 3000;
    private static final int RC_SUHOOR = 4000;
    private static final int RC_POST = 6000;
    private static final int RC_CONFIRM = 5000;
    private static final int RC_ADHKAR = 7000;
    private static final int RC_ONGOING = 8000;
    private static final int DAYS = 8;

    private Alarms() {
    }

    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        }
        return true;
    }

    private static PendingIntent prayerIntent(Context c, int dayOffset, int logical) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", 0);
        i.putExtra("prayer", PrayerCalc.LOG[logical]);
        i.putExtra("offset", dayOffset);
        return PendingIntent.getBroadcast(c, RC_PRAYER + dayOffset * 10 + logical, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent preIntent(Context c, int dayOffset, int logical) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", 1);
        i.putExtra("prayer", PrayerCalc.LOG[logical]);
        i.putExtra("offset", dayOffset);
        return PendingIntent.getBroadcast(c, RC_PRE + dayOffset * 10 + logical, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent postIntent(Context c, int dayOffset, int logical) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", 3);
        i.putExtra("prayer", PrayerCalc.LOG[logical]);
        i.putExtra("offset", dayOffset);
        return PendingIntent.getBroadcast(c, RC_POST + dayOffset * 10 + logical, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent suhoorIntent(Context c, int dayOffset) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", 2);
        i.putExtra("offset", dayOffset);
        return PendingIntent.getBroadcast(c, RC_SUHOOR + dayOffset, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent adhkarIntent(Context c, int dayOffset, int which) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", 4 + which);
        i.putExtra("offset", dayOffset);
        return PendingIntent.getBroadcast(c, RC_ADHKAR + dayOffset * 2 + which, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent ongoingIntent(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", 6);
        return PendingIntent.getBroadcast(c, RC_ONGOING, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent confirmIntent(Context c) {
        Intent i = new Intent(c, WakeConfirmReceiver.class);
        i.setAction("check");
        return PendingIntent.getBroadcast(c, RC_CONFIRM, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        for (int d = 0; d < DAYS + 1; d++) {
            for (int p = 0; p < 5; p++) {
                am.cancel(prayerIntent(c, d, p));
                am.cancel(preIntent(c, d, p));
                am.cancel(postIntent(c, d, p));
            }
            am.cancel(suhoorIntent(c, d));
            am.cancel(adhkarIntent(c, d, 0));
            am.cancel(adhkarIntent(c, d, 1));
        }
        am.cancel(ongoingIntent(c));
        Alarm.cancelEvery(c);
    }

    public static void reschedule(Context c) {
        try {
            rescheduleInner(c);
        } catch (Exception ignored) {
            // a bad calculation must never crash the app
        }
    }

    private static void rescheduleInner(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Prefs prefs = App.get(c).prefs();
        cancelAll(c);
        long now = System.currentTimeMillis();
        boolean exact = canExact(c);
        int preMinutes = prefs.preAlarmMinutes();
        int postMinutes = prefs.postAlarmMinutes();
        String skipFajr = prefs.skipFajrDay();

        for (int d = 0; d < DAYS; d++) {
            String day = Days.add(Days.today(), d);
            int[] t = Times.forDay(prefs, day);

            for (int p = 0; p < 5; p++) {
                if (!prefs.notifyFor(p)) {
                    continue;
                }
                int timeIndex = PrayerCalc.LOG[p];
                if (timeIndex == PrayerCalc.FAJR && day.equals(skipFajr)) {
                    continue;
                }
                long at = Days.millis(day, t[timeIndex]);
                if (at > now + 2000) {
                    PendingIntent pi = prayerIntent(c, d, p);
                    if (exact) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                    }
                }
                if (postMinutes > 0) {
                    long post = at + postMinutes * 60000L;
                    if (post > now + 2000) {
                        PendingIntent ppi = postIntent(c, d, p);
                        if (exact) {
                            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, post, ppi);
                        } else {
                            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, post, ppi);
                        }
                    }
                }
                if (preMinutes > 0) {
                    long pre = at - preMinutes * 60000L;
                    if (pre > now + 2000) {
                        PendingIntent ppi = preIntent(c, d, p);
                        if (exact) {
                            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, pre, ppi);
                        } else {
                            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, pre, ppi);
                        }
                    }
                }
            }

            if (prefs.adhkarReminders()) {
                for (int which = 0; which < 2; which++) {
                    int minute = which == 0 ? prefs.adhkarMorning() : prefs.adhkarEvening();
                    long at = Days.millis(day, minute);
                    if (at > now + 2000) {
                        PendingIntent api = adhkarIntent(c, d, which);
                        if (exact) {
                            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, api);
                        } else {
                            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, api);
                        }
                    }
                }
            }

            if (prefs.suhoor()) {
                long suhoor = Days.millis(day, t[PrayerCalc.FAJR]) - prefs.suhoorMinutes() * 60000L;
                if (suhoor > now + 2000) {
                    PendingIntent spi = suhoorIntent(c, d);
                    if (exact) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, suhoor, spi);
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, suhoor, spi);
                    }
                }
            }
        }
        // renew the countdown notification at the next prayer even if that prayer's alerts are off
        int[] todayTimes = Times.forDay(prefs, Days.today());
        long nextAt = 0;
        for (int p = 0; p < 5; p++) {
            int ti = PrayerCalc.LOG[p];
            long at = Days.millis(Days.today(), todayTimes[ti]);
            if (at > now + 5000L && (nextAt == 0 || at < nextAt)) {
                nextAt = at;
            }
        }
        if (nextAt == 0) {
            String tomorrowKey = Days.add(Days.today(), 1);
            int[] tomorrowTimes = Times.forDay(prefs, tomorrowKey);
            nextAt = Days.millis(tomorrowKey, tomorrowTimes[PrayerCalc.FAJR]);
        }
        if (nextAt > now) {
            PendingIntent oi = ongoingIntent(c);
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt, oi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt, oi);
            }
        }

        Alarm.schedule(c);
        Widget.refresh(c);
        Notifier.showOngoing(c);
    }

    public static void scheduleConfirmCheck(Context c, int minutes) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            long at = System.currentTimeMillis() + Math.max(1, minutes) * 60000L;
            if (canExact(c)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, confirmIntent(c));
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, confirmIntent(c));
            }
        } catch (Exception ignored) {
        }
    }

    public static void cancelConfirmCheck(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                am.cancel(confirmIntent(c));
            }
        } catch (Exception ignored) {
        }
    }

    public static int scheduledDays() {
        return DAYS;
    }
}
