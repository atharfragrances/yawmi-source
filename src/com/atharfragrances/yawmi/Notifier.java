package com.atharfragrances.yawmi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;

public final class Notifier {

    public static final String CH_FAJR = "fajr";
    public static final String CH_ONGOING = "ongoing";
    public static final String CH_PRE = "pre";
    public static final String CH_ALARM = "alarm";

    private static final String[] SOUND_CHANNELS = {"adhan1", "adhan2", "adhan3", "chime"};
    private static final String[] SOUND_FILES = {"adhan", "adhan_b", "adhan_c", "chime"};
    private static final String[] SOUND_TITLES = {"أذان ١", "أذان ٢", "أذان ٣", "نغمة قصيرة"};

    public static final int ONGOING_ID = 2000;
    private static final int CH_VERSION = 3;
    private static final String CH_PREF = "notif_channel_version";
    private static final String[] CH_MANAGED = {"adhan1", "adhan2", "adhan3", "chime", "fajr", "ongoing", "pre", "alarm"};

    private Notifier() {
    }

    public static String soundTitle(int index) {
        return SOUND_TITLES[Math.max(0, Math.min(SOUND_TITLES.length - 1, index))];
    }

    public static void createChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        SharedPreferences sp = c.getSharedPreferences("yawmi", Context.MODE_PRIVATE);
        if (sp.getInt(CH_PREF, 0) != CH_VERSION) {
            for (int i = 0; i < CH_MANAGED.length; i++) {
                try {
                    nm.deleteNotificationChannel(CH_MANAGED[i]);
                } catch (Exception ignored) {
                    // an absent channel is fine
                }
            }
            sp.edit().putInt(CH_PREF, CH_VERSION).apply();
        }
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        for (int i = 0; i < SOUND_CHANNELS.length; i++) {
            boolean shortTone = i == SOUND_CHANNELS.length - 1;
            NotificationChannel ch = new NotificationChannel(SOUND_CHANNELS[i],
                    shortTone ? SOUND_TITLES[i] : "الأذان " + SOUND_TITLES[i].substring(SOUND_TITLES[i].length() - 1),
                    shortTone ? NotificationManager.IMPORTANCE_DEFAULT : NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription(shortTone ? "نغمة قصيرة بدل الأذان" : "صوت الأذان");
            ch.setSound(raw(c, SOUND_FILES[i]), attrs);
            ch.enableVibration(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
        NotificationChannel fajr = new NotificationChannel(CH_FAJR, "منبه الفجر", NotificationManager.IMPORTANCE_HIGH);
        fajr.setDescription("منبه الفجر بشاشة كاملة");
        fajr.setSound(raw(c, "adhan"), attrs);
        fajr.enableVibration(true);
        fajr.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(fajr);

        NotificationChannel ongoing = new NotificationChannel(CH_ONGOING, "الصلاة الجاية", NotificationManager.IMPORTANCE_DEFAULT);
        ongoing.setDescription("إشعار دايم فيه عدّ تنازلي للصلاة الجاية");
        ongoing.setShowBadge(false);
        ongoing.setSound(null, null);
        ongoing.enableVibration(false);
        ongoing.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ongoing);

        NotificationChannel alarm = new NotificationChannel(CH_ALARM, "المنبه", NotificationManager.IMPORTANCE_HIGH);
        alarm.setDescription("منبه الفجر بالتحدي — شاشة كاملة وصوت عالي");
        alarm.setSound(raw(c, "adhan"), attrs);
        alarm.enableVibration(true);
        alarm.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        try {
            alarm.setBypassDnd(Alarm.dndAccess(c));
        } catch (Exception ignored) {
            // the platform decides, we just ask
        }
        nm.createNotificationChannel(alarm);

        NotificationChannel pre = new NotificationChannel(CH_PRE, "تنبيه قبل الصلاة", NotificationManager.IMPORTANCE_HIGH);
        pre.setDescription("تنبيه قبل الصلاة بوقت، وأذكار بعد الصلاة، ومنبه السحور");
        pre.setSound(raw(c, "chime"), attrs);
        pre.enableVibration(true);
        pre.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(pre);
    }

    /** "9 ربيع الآخر 1447 · الجمعة 12 ديسمبر 2026" */
    public static String dateLine(String day) {
        String d = day == null ? Days.today() : day;
        return Days.hijriText(d) + " · " + Days.gregorianText(d);
    }

    /** "2 س 14 د" style countdown text. */
    public static String remaining(int minutes) {
        int m = minutes < 0 ? 0 : minutes;
        int h = m / 60;
        int mm = m % 60;
        if (h > 0 && mm > 0) {
            return h + " س " + mm + " د";
        }
        if (h > 0) {
            return h + " س";
        }
        return mm + " د";
    }

    private static Uri raw(Context c, String name) {
        return Uri.parse("android.resource://" + c.getPackageName() + "/raw/" + name);
    }

    private static String channelFor(Context c, int soundIndex) {
        if (Build.VERSION.SDK_INT >= 26) {
            return SOUND_CHANNELS[Math.max(0, Math.min(SOUND_CHANNELS.length - 1, soundIndex))];
        }
        return "default";
    }

    private static void applyLegacySound(Notification.Builder b, Context c, int soundIndex) {
        String file = SOUND_FILES[Math.max(0, Math.min(SOUND_FILES.length - 1, soundIndex))];
        b.setSound(raw(c, file));
    }

    private static Notification.Builder builder(Context c, String channel) {
        if (Build.VERSION.SDK_INT >= 26) {
            return new Notification.Builder(c, channel);
        }
        Notification.Builder b = new Notification.Builder(c);
        b.setPriority(Notification.PRIORITY_HIGH);
        b.setDefaults(Notification.DEFAULT_VIBRATE);
        return b;
    }

    private static PendingIntent openApp(Context c, int requestCode) {
        Intent open = new Intent(c, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, requestCode, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ---------------------------------------------------------------- prayer

    public static void prayer(Context c, int timeIndex, String day, int minutes) {
        Prefs p = App.get(c).prefs();
        int logical = PrayerCalc.logIndex(timeIndex);
        if (logical < 0) {
            logical = 0;
        }
        boolean fajrAlarm = timeIndex == PrayerCalc.FAJR && p.fajrAlarm();
        int sound = p.soundFor(logical);
        String channel = fajrAlarm ? CH_FAJR : channelFor(c, sound);

        Notification.Builder b = builder(c, channel);
        if (Build.VERSION.SDK_INT < 26) {
            if (fajrAlarm) {
                b.setPriority(Notification.PRIORITY_MAX);
                b.setSound(raw(c, "adhan"));
            } else {
                applyLegacySound(b, c, sound);
            }
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle(PrayerCalc.NAMES[timeIndex] + " · " + PrayerCalc.format(minutes));
        b.setContentText(dateLine(day));
        b.setSubText(p.city());
        b.setContentIntent(openApp(c, 100 + timeIndex));
        b.setCategory(Notification.CATEGORY_REMINDER);
        b.setAutoCancel(!fajrAlarm);
        b.setOngoing(fajrAlarm);
        b.setShowWhen(true);
        if (fajrAlarm) {
            // the alarm is ringing now: count up how long it has been on
            b.setWhen(System.currentTimeMillis());
            b.setUsesChronometer(true);
        } else {
            b.setWhen(Days.millis(day, minutes));
        }

        if (fajrAlarm) {
            Intent full = new Intent(c, FajrAlarmActivity.class);
            full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            full.putExtra("minutes", minutes);
            full.putExtra("day", day);
            PendingIntent fullPi = PendingIntent.getActivity(c, 900, full,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.setFullScreenIntent(fullPi, true);
        b.setContentIntent(fullPi);
        }

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(1000 + timeIndex, b.build());
        }
    }

    public static void cancelPrayer(Context c, int timeIndex) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(1000 + timeIndex);
        }
    }

    public static void preAlarm(Context c, int timeIndex, int minutes) {
        Prefs p = App.get(c).prefs();
        int nowMin = Days.minutesNow();
        int diff = minutes - nowMin;
        if (diff < 0) {
            diff += 1440;
        }
        if (diff > 720) {
            diff = 0;
        }
        long at = System.currentTimeMillis() + diff * 60000L;
        String left = diff < 60 ? diff + " دقايق" : remaining(diff);
        Notification.Builder b = builder(c, CH_PRE);
        if (Build.VERSION.SDK_INT < 26) {
            b.setSound(raw(c, "chime"));
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle("باقي " + left + " على " + PrayerCalc.NAMES[timeIndex] + " · " + PrayerCalc.format(minutes));
        b.setContentText(dateLine(Days.today()) + " · " + p.city());
        b.setContentIntent(openApp(c, 300 + timeIndex));
        b.setAutoCancel(true);
        b.setCategory(Notification.CATEGORY_REMINDER);
        b.setShowWhen(true);
        b.setWhen(at);
        b.setUsesChronometer(true);
        if (Build.VERSION.SDK_INT >= 24) {
            b.setChronometerCountDown(true);
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(1100 + timeIndex, b.build());
        }
    }

    public static void suhoor(Context c, int fajrMinutes) {
        Notification.Builder b = builder(c, CH_PRE);
        if (Build.VERSION.SDK_INT < 26) {
            b.setSound(raw(c, "chime"));
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle("وقت السحور");
        b.setContentText("الفجر " + PrayerCalc.format(fajrMinutes) + " — سحور مبارك");
        b.setSubText(dateLine(Days.today()));
        b.setContentIntent(openApp(c, 400));
        b.setAutoCancel(true);
        b.setCategory(Notification.CATEGORY_REMINDER);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(1200, b.build());
        }
    }

    public static void postPrayer(Context c, int timeIndex) {
        Notification.Builder b = builder(c, CH_PRE);
        if (Build.VERSION.SDK_INT < 26) {
            b.setSound(raw(c, "chime"));
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle("أذكار بعد الصلاة");
        b.setContentText("سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر");
        b.setSubText(dateLine(Days.today()));
        b.setContentIntent(openApp(c, 600 + timeIndex));
        b.setAutoCancel(true);
        b.setCategory(Notification.CATEGORY_REMINDER);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(1300 + timeIndex, b.build());
        }
    }

    // ---------------------------------------------------------------- ongoing

    public static void adhkar(Context c, boolean morning) {
        Notification.Builder b = builder(c, CH_PRE);
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle(morning ? "ابدأ يومك بالأذكار" : "أذكار المساء");
        b.setContentText(morning ? "خد دقيقتين لأذكار الصباح" : "خد دقيقتين لأذكار المساء");
        b.setSubText(dateLine(Days.today()));
        b.setContentIntent(openApp(c, morning ? 920 : 921));
        b.setAutoCancel(true);
        Intent adhkar = new Intent(c, MainActivity.class);
        adhkar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        adhkar.putExtra("open", "adhkar");
        PendingIntent adhkarPi = PendingIntent.getActivity(c, morning ? 930 : 931, adhkar,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        b.addAction(new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_notif),
                "افتح الأذكار", adhkarPi).build());
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(9100 + (morning ? 0 : 1), b.build());
        }
    }

    public static void showOngoing(Context c) {
        try {
            Prefs p = App.get(c).prefs();
            int nowMin = Days.minutesNow();
            int[] times = Times.today(p);
            // +1 so the prayer that just arrived is not picked again as "next"
            int[] next = PrayerCalc.next(times, nowMin + 1);
            int idx = next[0];
            int left = next[1];
            int clock = times[idx];
            if (clock < nowMin) {
                int[] tomorrow = Times.forDay(p, Days.add(Days.today(), 1));
                clock = tomorrow[idx];
            }
            long target = System.currentTimeMillis() + left * 60000L;

            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(c, CH_ONGOING);
            } else {
                b = new Notification.Builder(c);
                b.setPriority(Notification.PRIORITY_DEFAULT);
            }
            b.setSmallIcon(R.drawable.ic_notif);
            b.setContentTitle("الصلاة الجاية: " + PrayerCalc.NAMES[idx] + " · باقي " + remaining(left));
            b.setContentText(dateLine(Days.today()) + " · " + PrayerCalc.format(clock));
            b.setSubText(p.city());
            b.setContentIntent(openApp(c, 500));
            b.setOngoing(true);
            b.setOnlyAlertOnce(true);
            b.setShowWhen(true);
            b.setWhen(target);
            b.setUsesChronometer(true);
            if (Build.VERSION.SDK_INT >= 24) {
                b.setChronometerCountDown(true);
            }
            b.setCategory(Notification.CATEGORY_STOPWATCH);
            b.setVisibility(Notification.VISIBILITY_PUBLIC);
            if (p.pendingConfirm() > System.currentTimeMillis()) {
                Intent confirm = new Intent(c, WakeConfirmReceiver.class);
                confirm.setAction("confirm");
                PendingIntent pi = PendingIntent.getBroadcast(c, 700, confirm,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                b.addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_notif),
                        "أنا صاحي", pi).build());
            }
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(ONGOING_ID, b.build());
            }
        } catch (Exception ignored) {
        }
    }

    public static final int ALARM_ID = 2500;

    /** The alarm notification: ongoing, unremovable, and it opens the challenge screen. */
    public static Notification alarmNotification(Context c, int minute, int id) {
        Notification.Builder b = builder(c, CH_ALARM);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_MAX);
            b.setSound(raw(c, "adhan"));
            b.setDefaults(Notification.DEFAULT_VIBRATE);
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle((id == 1 ? "منبه الفجر" : "منبه") + " · " + PrayerCalc.format(minute));
        b.setContentText("فيه تحدي مستني — دوس عشان تحلّه وتقفل المنبه");
        b.setSubText(dateLine(Days.today()));
        b.setOngoing(true);
        b.setAutoCancel(false);
        b.setCategory(Notification.CATEGORY_ALARM);
        b.setVisibility(Notification.VISIBILITY_PUBLIC);
        b.setShowWhen(true);
        b.setWhen(System.currentTimeMillis());
        b.setUsesChronometer(true);

        Intent full = new Intent(c, FajrAlarmActivity.class);
        full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        full.putExtra("alarm", true);
        full.putExtra("minutes", minute);
        full.putExtra("id", id);
        PendingIntent fullPi = PendingIntent.getActivity(c, 900 + id, full,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        b.setFullScreenIntent(fullPi, true);
        b.setContentIntent(fullPi);
        return b.build();
    }

    /** Posts the alarm notification (the service keeps it alive as a foreground notification). */
    public static void alarm(Context c, int minute, int id) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(ALARM_ID + id, alarmNotification(c, minute, id));
        }
    }

    public static void cancelAlarm(Context c, int id) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(ALARM_ID + id);
            }
        } catch (Exception ignored) {
            // nothing to cancel
        }
    }

    public static void hideOngoing(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(ONGOING_ID);
            }
        } catch (Exception ignored) {
        }
    }
}
