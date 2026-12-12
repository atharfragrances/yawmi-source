package com.atharfragrances.yawmi;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * The Fajr alarms. Each one has its own time, repeat days, challenge and grace
 * period, and they are stored as a small JSON list in the preferences.
 */
public final class Alarm {

    public static final int RC = 9000;
    public static final int KIND = 7;
    public static final String[] DAY_NAMES = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    public static final String[] DAY_SHORT = {"ح", "ن", "ث", "ر", "خ", "ج", "س"};

    public static class Item {
        public int id;
        public int minute;
        public int days;
        public boolean enabled;
        public int challenge;
        public int grace;

        public Item(int id, int minute, int days, boolean enabled, int challenge, int grace) {
            this.id = id;
            this.minute = minute;
            this.days = days;
            this.enabled = enabled;
            this.challenge = challenge;
            this.grace = grace;
        }

        public String daysText() {
            if (days == 127) {
                return "كل يوم";
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 7; i++) {
                if ((days & (1 << i)) != 0) {
                    if (sb.length() > 0) {
                        sb.append(" · ");
                    }
                    sb.append(DAY_NAMES[i]);
                }
            }
            return sb.length() == 0 ? "مفيش أيام محددة" : sb.toString();
        }

        public String challengeName() {
            if (challenge >= 0 && challenge < Challenges.NAMES.length) {
                return Challenges.NAMES[challenge];
            }
            return Challenges.NAMES[Challenges.MATH5];
        }
    }

    private Alarm() {
    }

    // ---------------------------------------------------------------- storage

    public static List<Item> load(Prefs p) {
        List<Item> out = new ArrayList<Item>();
        String raw = p.alarmsJson();
        try {
            if (raw != null && raw.length() > 2) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    out.add(new Item(o.optInt("id", i + 1), o.optInt("min", 300), o.optInt("days", 127),
                            o.optBoolean("on", false), o.optInt("ch", Challenges.MATH5), o.optInt("grace", 0)));
                }
                return out;
            }
        } catch (Exception ignored) {
            out.clear();
        }
        // first run after the single alarm version: keep that alarm exactly as it was
        out.add(new Item(1, p.alarmMinute(), p.alarmDays(), p.alarmEnabled(), Challenges.MATH5, p.alarmGrace()));
        save(p, out);
        return out;
    }

    public static void save(Prefs p, List<Item> items) {
        JSONArray arr = new JSONArray();
        try {
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                JSONObject o = new JSONObject();
                o.put("id", it.id);
                o.put("min", it.minute);
                o.put("days", it.days);
                o.put("on", it.enabled);
                o.put("ch", it.challenge);
                o.put("grace", it.grace);
                arr.put(o);
            }
        } catch (Exception ignored) {
            // an empty list is better than a crash
        }
        p.setAlarmsJson(arr.toString());
    }

    public static Item byId(Prefs p, int id) {
        List<Item> items = load(p);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == id) {
                return items.get(i);
            }
        }
        return null;
    }

    public static Item add(Prefs p) {
        List<Item> items = load(p);
        int max = 0;
        for (int i = 0; i < items.size(); i++) {
            max = Math.max(max, items.get(i).id);
        }
        Item item = new Item(max + 1, 360, 127, true, Challenges.MATH5, 0);
        items.add(item);
        save(p, items);
        return item;
    }

    public static void update(Prefs p, Item item) {
        List<Item> items = load(p);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == item.id) {
                items.set(i, item);
            }
        }
        save(p, items);
    }

    public static void delete(Prefs p, int id) {
        List<Item> items = load(p);
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).id == id) {
                items.remove(i);
            }
        }
        save(p, items);
    }

    public static int enabledCount(Prefs p) {
        List<Item> items = load(p);
        int n = 0;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.enabled && it.days != 0) {
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- scheduling

    private static PendingIntent intent(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", KIND);
        i.putExtra("id", id);
        return PendingIntent.getBroadcast(c, RC + (id % 500), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void cancel(Context c, int id) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                am.cancel(intent(c, id));
            }
        } catch (Exception ignored) {
            // nothing to cancel
        }
    }

    public static void cancelEvery(Context c) {
        try {
            List<Item> items = load(App.get(c).prefs());
            for (int i = 0; i < items.size(); i++) {
                cancel(c, items.get(i).id);
            }
        } catch (Exception ignored) {
            // nothing to cancel
        }
    }

    /** When this alarm rings next, or 0 when it is off or has no repeat day. */
    public static long nextAt(Item it, long now) {
        if (it == null || !it.enabled || it.days == 0) {
            return 0;
        }
        int minute = it.minute;
        int mask = it.days;
        java.util.Calendar base = java.util.Calendar.getInstance();
        base.setTimeInMillis(now);
        for (int add = 0; add < 8; add++) {
            java.util.Calendar day = (java.util.Calendar) base.clone();
            day.add(java.util.Calendar.DAY_OF_MONTH, add);
            int dow = day.get(java.util.Calendar.DAY_OF_WEEK) - 1;
            if ((mask & (1 << dow)) == 0) {
                continue;
            }
            day.set(java.util.Calendar.HOUR_OF_DAY, minute / 60);
            day.set(java.util.Calendar.MINUTE, minute % 60);
            day.set(java.util.Calendar.SECOND, 0);
            day.set(java.util.Calendar.MILLISECOND, 0);
            long at = day.getTimeInMillis();
            if (at > now + 2000L) {
                return at;
            }
        }
        return 0;
    }

    /** Schedules every enabled alarm and drops the ones that are off. */
    public static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            Prefs p = App.get(c).prefs();
            List<Item> items = load(p);
            long now = System.currentTimeMillis();
            boolean exact = Alarms.canExact(c);
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i);
                PendingIntent pi = intent(c, it.id);
                am.cancel(pi);
                long at = nextAt(it, now);
                if (at == 0) {
                    continue;
                }
                if (exact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                }
            }
        } catch (Exception ignored) {
            // a bad time must never crash the app
        }
    }

    /** Rings the given alarm in ten seconds so the whole path can be checked. */
    public static void test(Context c, int id) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            long at = System.currentTimeMillis() + 10000L;
            PendingIntent pi = intent(c, id);
            if (Alarms.canExact(c)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Exception ignored) {
            // the test is a convenience, not a requirement
        }
    }

    // ---------------------------------------------------------------- permissions

    public static boolean dndAccess(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.isNotificationPolicyAccessGranted();
        } catch (Exception e) {
            return false;
        }
    }

    /** Everything that could stop the alarms from opening on their own, in plain words. */
    public static List<String[]> issues(Context c) {
        List<String[]> out = new ArrayList<String[]>();
        try {
            if (Build.VERSION.SDK_INT >= 33
                    && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                out.add(new String[]{"إشعارات التطبيق مقفولة — المنبه مش هيظهر على الشاشة", "notif"});
            }
            if (Build.VERSION.SDK_INT >= 34) {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && !nm.canUseFullScreenIntent()) {
                    out.add(new String[]{"صلاحية «الشاشة الكاملة» مقفولة — المنبه مش هيفتح لوحده", "fullscreen"});
                }
            }
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (Build.VERSION.SDK_INT >= 31 && am != null && !am.canScheduleExactAlarms()) {
                out.add(new String[]{"صلاحية «المنبهات الدقيقة» مقفولة — الوقت ممكن يتأخر", "exact"});
            }
            if (!dndAccess(c)) {
                out.add(new String[]{"اسمح للمنبه يعلّي صوته في وضع عدم الإزعاج", "dnd"});
            }
        } catch (Exception ignored) {
            // showing nothing beats crashing the settings screen
        }
        return out;
    }

    public static void fix(Activity a, String key) {
        try {
            if ("notif".equals(key)) {
                if (Build.VERSION.SDK_INT >= 33) {
                    a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 12);
                }
                return;
            }
            Intent i;
            Uri pkg = Uri.parse("package:" + a.getPackageName());
            if ("fullscreen".equals(key) && Build.VERSION.SDK_INT >= 34) {
                i = new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", pkg);
            } else if ("exact".equals(key) && Build.VERSION.SDK_INT >= 31) {
                i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg);
            } else if ("dnd".equals(key)) {
                i = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            } else {
                i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + a.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
            } catch (Exception ignored) {
                // nothing else to try
            }
        }
    }
}
