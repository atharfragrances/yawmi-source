package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

public final class ScreensPrayer {

    private ScreensPrayer() {
    }

    // ---------------------------------------------------------------- root

    public static View root(final MainActivity a) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final Db db = App.get(c).db();
        final String today = Days.today();

        LinearLayout col = Ui.v(c);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(col, c, 0, 8, 0, 26);

        LinearLayout times = Ui.card(c);
        times.addView(Ui.text(c, "مواقيت النهاردة · " + p.city(), 12.5f, Ui.MUTED, 600));
        final int[] t = Times.today(p);
        final int[] st = db.statuses(today);
        for (int i = 0; i < 6; i++) {
            final int prayer = i;
            LinearLayout row = Ui.h(c);
            Ui.pad(row, c, 2, 9, 2, 9);
            row.addView(Ui.text(c, PrayerCalc.NAMES[i], 16, i == 1 ? Ui.MUTED : Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, PrayerCalc.format(t[i]), 15, Ui.GOLD_DARK, 600));
            if (i != 1) {
                LinearLayout.LayoutParams clp = Ui.wrap();
                clp.setMargins(Ui.dp(c, 10), 0, 0, 0);
                int li = PrayerCalc.logIndex(i);
                row.addView(Ui.chipSoft(c, Db.STATUS_NAMES[st[li]], Ui.statusColor(st[li])), clp);
                row.setClickable(true);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push(PrayerCalc.NAMES[prayer], detail(a, PrayerCalc.logIndex(prayer)));
                    }
                });
            }
            times.addView(row);
            if (i < 5) {
                times.addView(Ui.divider(c));
            }
        }
        col.addView(times);

        LinearLayout week = Ui.card(c);
        week.addView(Ui.text(c, "مواقيت الأسبوع", 12.5f, Ui.MUTED, 600));
        for (int d = 1; d <= 6; d++) {
            final String day = Days.add(today, d);
            final int[] dt = Times.forDay(p, day);
            LinearLayout row = Ui.h(c);
            row.setClickable(true);
            Ui.pad(row, c, 2, 8, 2, 8);
            row.addView(Ui.text(c, Days.weekdayName(day) + " · " + Days.shortDay(day), 14.5f, Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, PrayerCalc.format(dt[PrayerCalc.FAJR]) + " · " + PrayerCalc.format(dt[PrayerCalc.MAGHRIB]), 13, Ui.MUTED, 600));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    a.push(Days.weekdayName(day), dayTimes(a, day));
                }
            });
            week.addView(row);
            if (d < 6) {
                week.addView(Ui.divider(c));
            }
        }
        col.addView(week);

        LinearLayout actions = Ui.card(c);
        actions.addView(Ui.text(c, "الأذان والمنبه", 12.5f, Ui.MUTED, 600));
        TextView tryBtn = Ui.button(c, "جرّب الأذان دلوقتي", true);
        tryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("جرّب الأذان", test(a));
            }
        });
        actions.addView(tryBtn, Ui.margins(c, 0, 12, 0, 10));

        TextView statusBtn = Ui.button(c, "حالة الأذونات والمنبه", false);
        statusBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("الأذونات والمنبه", alarmStatus(a));
            }
        });
        actions.addView(statusBtn, Ui.margins(c, 0, 0, 0, 10));

        TextView settingsBtn = Ui.button(c, "إعدادات الحساب والمواقيت", false);
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("الإعدادات", settings(a));
            }
        });
        actions.addView(settingsBtn);
        col.addView(actions);

        return MainActivity.scroll(a, col);
    }

    // ---------------------------------------------------------------- one prayer

    public static MainActivity.Builder detail(final MainActivity a, final int prayer) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Prefs p = App.get(c).prefs();
                Db db = App.get(c).db();
                String today = Days.today();
                int[] t = Times.today(p);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "النهاردة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, PrayerCalc.format(t[PrayerCalc.LOG[prayer]]), 30, Ui.GOLD, 700), Ui.margins(c, 0, 4, 0, 12));

                int current = db.status(today, prayer);
                LinearLayout statusRow = Ui.h(c);
                for (int s = 1; s <= 4; s++) {
                    final int status = s;
                    TextView chip = Ui.chipSoft(c, Db.STATUS_NAMES[s], s == current ? 0xFFFFFDF8 : Ui.INK);
                    chip.setBackground(Ui.shape(s == current ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                    chip.setLayoutParams(lp);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(a).db().setStatus(Days.today(), prayer, status);
                            Widget.refresh(a);
                            a.refresh();
                        }
                    });
                    statusRow.addView(chip);
                }
                head.addView(statusRow);
                col.addView(head);

                LinearLayout stats = Ui.card(c);
                stats.addView(Ui.text(c, "سجل الشهر", 12.5f, Ui.MUTED, 600));
                stats.addView(monthGrid(c, prayer), Ui.margins(c, 0, 10, 0, 12));
                LinearLayout pcts = Ui.h(c);
                pcts.addView(percentBox(c, "٧ أيام", Stats.prayerPercents(db, 7)[prayer]), Ui.weight(1));
                pcts.addView(percentBox(c, "٣٠ يوم", Stats.prayerPercents(db, 30)[prayer]), Ui.weight(1));
                stats.addView(pcts);
                col.addView(stats);

                return MainActivity.scroll(a, col);
            }
        };
    }

    static View percentBox(Context c, String label, int percent) {
        LinearLayout box = Ui.v(c);
        box.addView(Ui.text(c, label, 12, Ui.MUTED, 600));
        box.addView(Ui.text(c, percent + "٪", 22, Ui.INK, 700), Ui.margins(c, 0, 4, 0, 6));
        box.addView(Ui.bar(c, percent, Ui.GOLD, 6));
        return box;
    }

    static View monthGrid(final Context c, final int prayer) {
        final Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH);
        int daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar first = Calendar.getInstance();
        first.set(year, month, 1);
        int offset = first.get(Calendar.DAY_OF_WEEK) % 7;

        final Db db = App.get(c).db();
        String[] headers = {"س", "ح", "ن", "ث", "ر", "خ", "ج"};

        LinearLayout grid = Ui.v(c);
        LinearLayout head = Ui.h(c);
        for (String h : headers) {
            TextView t = Ui.text(c, h, 11, Ui.MUTED, 600);
            t.setGravity(Gravity.CENTER);
            head.addView(t, Ui.weight(1));
        }
        grid.addView(head, Ui.margins(c, 0, 0, 0, 4));

        int day = 1;
        for (int week = 0; week < 6 && day <= daysInMonth; week++) {
            LinearLayout row = Ui.h(c);
            for (int col = 0; col < 7; col++) {
                int cell = week * 7 + col;
                LinearLayout holder = Ui.v(c);
                holder.setGravity(Gravity.CENTER);
                if (cell < offset || day > daysInMonth) {
                    holder.addView(Ui.text(c, "", 12, Ui.MUTED, 400));
                } else {
                    final String key = Days.key(year, month + 1, day);
                    int status = db.status(key, prayer);
                    boolean pause = db.inPause(key);
                    TextView num = Ui.text(c, String.valueOf(day), 12,
                            status != Db.NONE ? 0xFFFFFDF8 : Ui.MUTED, 600);
                    num.setGravity(Gravity.CENTER);
                    int size = Ui.dp(c, 26);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                    lp.gravity = Gravity.CENTER;
                    num.setLayoutParams(lp);
                    num.setBackground(Ui.shape(pause ? 0xFFE9E1D0 : Ui.statusColor(status), 999, c));
                    num.setClickable(true);
                    num.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).prefs();
                            MainActivity main = (MainActivity) c;
                            main.push(Days.shortDay(key), ScreensWell.day(main, key));
                        }
                    });
                    holder.addView(num);
                    day++;
                }
                row.addView(holder, Ui.weight(1));
            }
            grid.addView(row, Ui.margins(c, 0, 2, 0, 2));
        }
        return grid;
    }

    // ---------------------------------------------------------------- day times

    public static MainActivity.Builder dayTimes(final MainActivity a, final String day) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Prefs p = App.get(c).prefs();
                int[] t = Times.forDay(p, day);
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, Days.weekdayName(day) + " · " + Days.gregorianText(day), 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, Days.hijriText(day), 19, Ui.INK, 700), Ui.margins(c, 0, 4, 0, 0));
                col.addView(head);

                LinearLayout card = Ui.card(c);
                for (int i = 0; i < 6; i++) {
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    row.addView(Ui.text(c, PrayerCalc.NAMES[i], 16, i == 1 ? Ui.MUTED : Ui.INK, 600), Ui.weight(1));
                    row.addView(Ui.text(c, PrayerCalc.format(t[i]), 15, Ui.GOLD_DARK, 600));
                    card.addView(row);
                    if (i < 5) {
                        card.addView(Ui.divider(c));
                    }
                }
                col.addView(card);
                return MainActivity.scroll(a, col);
            }
        };
    }

    // ---------------------------------------------------------------- test

    public static MainActivity.Builder test(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "منبه الفجر", 16, Ui.INK, 700));
                card.addView(Ui.text(c, "هيظهر على الشاشة كاملة بالصوت، ومش هيقفل غير لما تفضل دايس ٥ ثواني. جرّبه دلوقتي عشان تتطمن إنه شغال على موبايلك.", 14, Ui.MUTED, 400),
                        Ui.margins(c, 0, 8, 0, 14));
                TextView open = Ui.button(c, "افتح منبه الفجر", true);
                open.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(c, FajrAlarmActivity.class);
                        i.putExtra("minutes", Times.today(App.get(c).prefs())[PrayerCalc.FAJR]);
                        c.startActivity(i);
                    }
                });
                card.addView(open);
                col.addView(card);

                LinearLayout notifCard = Ui.card(c);
                notifCard.addView(Ui.text(c, "إشعار الصلاة", 16, Ui.INK, 700));
                notifCard.addView(Ui.text(c, "هيطلع إشعار بالصلاة الجاية بنفس الصوت المختار في الإعدادات.", 14, Ui.MUTED, 400),
                        Ui.margins(c, 0, 8, 0, 14));
                TextView notif = Ui.button(c, "اعرض إشعار تجريبي", false);
                notif.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs p = App.get(c).prefs();
                        int[] t = Times.today(p);
                        int[] nx = PrayerCalc.next(t, Days.minutesNow());
                        Notifier.prayer(c, nx[0], Days.today(), t[nx[0]]);
                    }
                });
                notifCard.addView(notif);
                col.addView(notifCard);

                LinearLayout soundCard = Ui.card(c);
                soundCard.addView(Ui.text(c, "الصوت", 16, Ui.INK, 700));
                soundCard.addView(Ui.text(c, "الأذان الكامل جوه التطبيق، وبيشتغل من غير نت.", 14, Ui.MUTED, 400),
                        Ui.margins(c, 0, 8, 0, 12));
                LinearLayout row = Ui.h(c);
                final Prefs prefs = App.get(c).prefs();
                TextView full = Ui.chipSoft(c, "أذان كامل", prefs.soundFor(0) == 0 ? 0xFFFFFDF8 : Ui.INK);
                full.setBackground(Ui.shape(prefs.soundFor(0) == 0 ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                full.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        prefs.setSoundFor(0, 0);
                        a.refresh();
                    }
                });
                TextView shortOne = Ui.chipSoft(c, "نغمة قصيرة", prefs.soundFor(0) == 1 ? 0xFFFFFDF8 : Ui.INK);
                shortOne.setBackground(Ui.shape(prefs.soundFor(0) == 1 ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                shortOne.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        prefs.setSoundFor(0, 1);
                        a.refresh();
                    }
                });
                LinearLayout.LayoutParams lp = Ui.wrap();
                lp.setMargins(0, 0, Ui.dp(c, 8), 0);
                row.addView(full, lp);
                row.addView(shortOne);
                soundCard.addView(row);
                col.addView(soundCard);

                return MainActivity.scroll(a, col);
    
            }
        };
    }

    // ---------------------------------------------------------------- permissions

    public static MainActivity.Builder alarmStatus(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                Prefs p = App.get(c).prefs();
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                boolean notif = Build.VERSION.SDK_INT < 33
                        || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED;
                boolean exact = Alarms.canExact(c);
                boolean battery = isIgnoringBattery(c);

                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "الأذونات", 12.5f, Ui.MUTED, 600));
                card.addView(permissionRow(c, "إشعارات الصلاة", notif, "افتح", new Runnable() {
                    @Override
                    public void run() {
                        openAppNotificationSettings(a);
                    }
                }));
                card.addView(Ui.divider(c));
                card.addView(permissionRow(c, "منبه دقيق (Exact alarm)", exact, "افتح", new Runnable() {
                    @Override
                    public void run() {
                        openExactAlarmSettings(a);
                    }
                }));
                card.addView(Ui.divider(c));
                card.addView(permissionRow(c, "استثناء البطارية", battery, "افتح", new Runnable() {
                    @Override
                    public void run() {
                        openBatterySettings(a);
                    }
                }));
                card.addView(Ui.divider(c));
                card.addView(permissionRow(c, "الشاشة الكاملة لمنبه الفجر", canFullScreen(c), "افتح", new Runnable() {
                    @Override
                    public void run() {
                        openFullScreenSettings(a);
                    }
                }));
                col.addView(card);

                LinearLayout guide = Ui.card(c);
                guide.addView(Ui.text(c, "إعدادات الشركات", 12.5f, Ui.MUTED, 600));
                guide.addView(Ui.text(c, "كل ماركة بتقفل تطبيقات الخلفية بطريقتها. اضغط على ماركة موبايلك وافتح الإعداد اللي هيظهر، وفعّل «تشغيل تلقائي» و«بدون قيود على البطارية» لتطبيق يومي.",
                        13.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 12));
                String[] brands = {"شاومي / ريدمي", "سامسونج", "أوبو / ريلمي", "هواوي", "فيفو", "الأندرويد العادي"};
                for (int i = 0; i < brands.length; i++) {
                    final int index = i;
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 10, 2, 10);
                    row.addView(Ui.text(c, brands[i], 15, Ui.INK, 600), Ui.weight(1));
                    row.addView(Ui.text(c, "افتح ‹", 13, Ui.GOLD, 600));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            openBrandSettings(a, index);
                        }
                    });
                    guide.addView(row);
                    if (i < brands.length - 1) {
                        guide.addView(Ui.divider(c));
                    }
                }
                col.addView(guide);

                return MainActivity.scroll(a, col);
    
            }
        };
    }

    static View permissionRow(Context c, String label, boolean ok, String action, final Runnable onClick) {
        LinearLayout row = Ui.h(c);
        Ui.pad(row, c, 2, 10, 2, 10);
        row.addView(Ui.text(c, label, 15, Ui.INK, 600), Ui.weight(1));
        row.addView(Ui.chipSoft(c, ok ? "شغّال" : "محتاج إذن", ok ? Ui.GREEN : Ui.RED_SOFT));
        TextView go = Ui.text(c, action, 13, Ui.GOLD, 600);
        LinearLayout.LayoutParams lp = Ui.wrap();
        lp.setMargins(Ui.dp(c, 10), 0, 0, 0);
        row.addView(go, lp);
        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onClick.run();
            }
        });
        return row;
    }

    static boolean isIgnoringBattery(Context c) {
        if (Build.VERSION.SDK_INT < 23) {
            return true;
        }
        android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    static boolean canFullScreen(Context c) {
        if (Build.VERSION.SDK_INT < 34) {
            return true;
        }
        android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.canUseFullScreenIntent();
    }

    static void openAppNotificationSettings(Context c) {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
            c.startActivity(i);
        } catch (Exception e) {
            openAppSettings(c);
        }
    }

    static void openExactAlarmSettings(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                i.setData(android.net.Uri.parse("package:" + c.getPackageName()));
                c.startActivity(i);
                return;
            }
        } catch (Exception ignored) {
        }
        openAppSettings(c);
    }

    static void openBatterySettings(Context c) {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(android.net.Uri.parse("package:" + c.getPackageName()));
            c.startActivity(i);
        } catch (Exception e) {
            openAppSettings(c);
        }
    }

    static void openFullScreenSettings(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
                i.setData(android.net.Uri.parse("package:" + c.getPackageName()));
                c.startActivity(i);
                return;
            }
        } catch (Exception ignored) {
        }
        openAppSettings(c);
    }

    static void openAppSettings(Context c) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(android.net.Uri.parse("package:" + c.getPackageName()));
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    static void openBrandSettings(Context c, int brand) {
        String[][] targets = {
                {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                {"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                {"", ""}
        };
        String pkg = targets[brand][0];
        String cls = targets[brand][1];
        if (pkg.isEmpty()) {
            openAppSettings(c);
            return;
        }
        try {
            Intent i = new Intent();
            i.setClassName(pkg, cls);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    c.startActivity(i);
                    return;
                }
            } catch (Exception ignored) {
            }
            openAppSettings(c);
        }
    }

    // ---------------------------------------------------------------- settings

    public static MainActivity.Builder settings(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout methodCard = Ui.card(c);
                methodCard.addView(Ui.text(c, "طريقة حساب المواقيت", 12.5f, Ui.MUTED, 600));
                for (int i = 0; i < PrayerCalc.METHOD_NAMES.length; i++) {
                    final int index = i;
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    row.addView(Ui.text(c, PrayerCalc.METHOD_NAMES[i], 14.5f,
                            p.method() == i ? Ui.GOLD : Ui.INK, p.method() == i ? 700 : 500), Ui.weight(1));
                    row.addView(Ui.text(c, p.method() == i ? "✓" : "", 15, Ui.GOLD, 700));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setMethod(index);
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    methodCard.addView(row);
                    if (i < PrayerCalc.METHOD_NAMES.length - 1) {
                        methodCard.addView(Ui.divider(c));
                    }
                }
                col.addView(methodCard);

                LinearLayout asrCard = Ui.card(c);
                asrCard.addView(Ui.text(c, "مذهب العصر", 12.5f, Ui.MUTED, 600));
                String[] asrNames = {"الجمهور (الشافعي ومالك وأحمد)", "الحنفي"};
                for (int i = 0; i < 2; i++) {
                    final boolean hanafi = i == 1;
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    row.addView(Ui.text(c, asrNames[i], 14.5f,
                            p.hanafi() == hanafi ? Ui.GOLD : Ui.INK, p.hanafi() == hanafi ? 700 : 500), Ui.weight(1));
                    row.addView(Ui.text(c, p.hanafi() == hanafi ? "✓" : "", 15, Ui.GOLD, 700));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setHanafi(hanafi);
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    asrCard.addView(row);
                    if (i == 0) {
                        asrCard.addView(Ui.divider(c));
                    }
                }
                col.addView(asrCard);

                LinearLayout adjCard = Ui.card(c);
                adjCard.addView(Ui.text(c, "معايرة بالدقيقة", 12.5f, Ui.MUTED, 600));
                adjCard.addView(Ui.text(c, "زوّد أو قلّل دقايق لكل صلاة لو مواقيت مسجدك مختلفة.", 12.5f, Ui.MUTED, 400),
                        Ui.margins(c, 0, 4, 0, 10));
                for (int i = 0; i < 6; i++) {
                    final int index = i;
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 2, 6, 2, 6);
                    row.addView(Ui.text(c, PrayerCalc.NAMES[i], 14.5f, Ui.INK, 600), Ui.weight(1));
                    TextView minus = Ui.chipSoft(c, "−", Ui.INK);
                    minus.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int[] adj = p.adjustments();
                            p.setAdjustment(index, adj[index] - 1);
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    TextView value = Ui.text(c, String.valueOf(p.adjustments()[i]), 15, Ui.INK, 700);
                    value.setGravity(Gravity.CENTER);
                    LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(Ui.dp(c, 34), LinearLayout.LayoutParams.WRAP_CONTENT);
                    TextView plus = Ui.chipSoft(c, "+", Ui.INK);
                    plus.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int[] adj = p.adjustments();
                            p.setAdjustment(index, adj[index] + 1);
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    row.addView(minus);
                    row.addView(value, vlp);
                    row.addView(plus);
                    adjCard.addView(row);
                }
                col.addView(adjCard);

                LinearLayout locCard = Ui.card(c);
                locCard.addView(Ui.text(c, "المكان", 12.5f, Ui.MUTED, 600));
                locCard.addView(Ui.text(c, p.city(), 17, Ui.INK, 700), Ui.margins(c, 0, 5, 0, 12));
                LinearLayout locRow = Ui.h(c);
                TextView gps = Ui.button(c, "استخدم موقعي (GPS)", false);
                gps.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!Gps.hasPermission(a)) {
                            a.requestPermissions(new String[]{
                                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION}, 21);
                            a.toast("وافق على إذن الموقع وبعدين اضغط تاني");
                            return;
                        }
                        Gps.fetch(a, new Gps.Callback() {
                            @Override
                            public void onResult(double lat, double lng) {
                                p.setLocation("موقعك الحالي", lat, lng, true);
                                Alarms.reschedule(a);
                                a.refresh();
                            }
                        });
                    }
                });
                TextView pick = Ui.button(c, "اختار مدينة", false);
                pick.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        new AlertDialog.Builder(a)
                                .setTitle("اختار مدينتك")
                                .setItems(Cities.NAMES, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int which) {
                                        p.setLocation(Cities.NAMES[which], Cities.COORDS[which][0], Cities.COORDS[which][1], false);
                                        Alarms.reschedule(a);
                                        a.refresh();
                                    }
                                })
                                .show();
                    }
                });
                LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp1.weight = 1;
                LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp2.weight = 1;
                lp2.setMargins(Ui.dp(c, 8), 0, 0, 0);
                locRow.addView(gps, lp1);
                locRow.addView(pick, lp2);
                locCard.addView(locRow);
                col.addView(locCard);

                LinearLayout notifCard = Ui.card(c);
                notifCard.addView(Ui.text(c, "إشعارات الصلوات", 12.5f, Ui.MUTED, 600));
                for (int i = 0; i < 5; i++) {
                    final int prayer = i;
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    row.addView(Ui.text(c, PrayerCalc.LOG_NAMES[i], 15, Ui.INK, 600), Ui.weight(1));
                    row.addView(Ui.chipSoft(c, p.notifyFor(i) ? "مفعّل" : "مقفول",
                            p.notifyFor(i) ? Ui.GREEN : Ui.MUTED));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setNotifyFor(prayer, !p.notifyFor(prayer));
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    notifCard.addView(row);
                    notifCard.addView(Ui.divider(c));
                }
                LinearLayout fajrRow = Ui.h(c);
                fajrRow.setClickable(true);
                Ui.pad(fajrRow, c, 2, 9, 2, 9);
                fajrRow.addView(Ui.text(c, "منبه الفجر (شاشة كاملة)", 15, Ui.INK, 600), Ui.weight(1));
                fajrRow.addView(Ui.chipSoft(c, p.fajrAlarm() ? "مفعّل" : "مقفول", p.fajrAlarm() ? Ui.GREEN : Ui.MUTED));
                fajrRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setFajrAlarm(!p.fajrAlarm());
                        Alarms.reschedule(a);
                        a.refresh();
                    }
                });
                notifCard.addView(fajrRow);
                col.addView(notifCard);

                LinearLayout look = Ui.card(c);
        look.addView(Ui.text(c, "الشكل", 12.5f, Ui.MUTED, 600));
        LinearLayout darkRow = Ui.h(c);
        darkRow.setClickable(true);
        Ui.pad(darkRow, c, 2, 10, 2, 10);
        darkRow.addView(Ui.text(c, "الوضع الليلي", 14.5f, Ui.INK, 600), Ui.weight(1));
        darkRow.addView(Ui.chipSoft(c, p.darkMode() ? "مفعّل" : "مقفول", p.darkMode() ? Ui.GREEN : Ui.MUTED));
        darkRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                p.setDarkMode(!p.darkMode());
                Ui.apply(a);
                a.refresh();
            }
        });
        look.addView(darkRow);
        look.addView(Ui.divider(c));
        look.addView(Ui.text(c, "حجم الخط", 14.5f, Ui.INK, 600), Ui.margins(c, 2, 8, 2, 8));
        LinearLayout fontRow = Ui.h(c);
        int[] scales = {100, 115, 130};
        String[] scaleLabels = {"عادي", "كبير", "أكبر"};
        for (int i = 0; i < scales.length; i++) {
            final int value = scales[i];
            boolean active = p.fontScale() == value;
            TextView chip = Ui.chipSoft(c, scaleLabels[i], active ? 0xFFFFFDF8 : Ui.INK);
            chip.setBackground(Ui.shape(active ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    p.setFontScale(value);
                    Ui.apply(a);
                    a.refresh();
                }
            });
            LinearLayout.LayoutParams lp = Ui.wrap();
            lp.setMargins(0, 0, Ui.dp(c, 8), 0);
            fontRow.addView(chip, lp);
        }
        look.addView(fontRow);
        col.addView(look);

        LinearLayout more = Ui.card(c);
                TextView alarmBtn = Ui.button(c, "إعدادات المنبه والإيقاظ", false);
                alarmBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("المنبه والإيقاظ", ScreensAlarm.settings(a));
                    }
                });
                more.addView(alarmBtn, Ui.margins(c, 0, 0, 0, 10));
                TextView backup = Ui.button(c, "النسخ الاحتياطي", false);
                backup.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("النسخ الاحتياطي", ScreensMore.backup(a));
                    }
                });
                more.addView(backup, Ui.margins(c, 0, 0, 0, 10));
                TextView about = Ui.button(c, "عن التطبيق", false);
                about.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("عن التطبيق", ScreensMore.about(a));
                    }
                });
                more.addView(about);
                col.addView(more);

                return MainActivity.scroll(a, col);
    
            }
        };
    }
}
