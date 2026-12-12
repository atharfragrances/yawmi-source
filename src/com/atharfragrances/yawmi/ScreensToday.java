package com.atharfragrances.yawmi;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

public final class ScreensToday {

    private ScreensToday() {
    }

    public static View root(final MainActivity a) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final Db db = App.get(c).db();
        final String today = Days.today();

        LinearLayout col = Ui.v(c);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(col, c, 0, 8, 0, 26);

        // ---- the big ring: next prayer + live countdown
        LinearLayout ringCard = Ui.card(c);
        android.widget.FrameLayout ringWrap = new android.widget.FrameLayout(c);
        CountdownRing ring = new CountdownRing(c);
        android.widget.FrameLayout.LayoutParams ringLp = new android.widget.FrameLayout.LayoutParams(
                Ui.dp(c, 216), Ui.dp(c, 216));
        ringLp.gravity = Gravity.CENTER_HORIZONTAL;
        ringWrap.addView(ring, ringLp);

        LinearLayout inner = Ui.v(c);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.addView(Ui.text(c, "باقي على", 12.5f, Ui.MUTED, 600));
        final TextView nextName = Ui.text(c, "", 22, Ui.INK, 700);
        inner.addView(nextName, Ui.margins(c, 0, 4, 0, 6));
        final TextView countdown = Ui.text(c, "", 27, Ui.GOLD_DARK, 700);
        inner.addView(countdown);
        final TextView nextTime = Ui.text(c, "", 14, Ui.MUTED, 600);
        inner.addView(nextTime, Ui.margins(c, 0, 6, 0, 0));
        android.widget.FrameLayout.LayoutParams innerLp = new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT);
        innerLp.gravity = Gravity.CENTER;
        ringWrap.addView(inner, innerLp);
        ringCard.addView(ringWrap);
        final TextView where = Ui.text(c, "", 12, Ui.MUTED, 600);
        where.setGravity(Gravity.CENTER);
        ringCard.addView(where, Ui.margins(c, 0, 10, 0, 0));
        col.addView(ringCard);

        // ---- date + current clock
        LinearLayout dateCard = Ui.card(c);
        dateCard.addView(Ui.text(c, Days.hijriText(today), 21, Ui.INK, 700));
        dateCard.addView(Ui.text(c, Days.weekdayName(today) + " · " + Days.gregorianText(today),
                13, Ui.MUTED, 600), Ui.margins(c, 0, 4, 0, 0));
        LinearLayout clockRow = Ui.h(c);
        clockRow.addView(Ui.text(c, "الوقت الحالي", 12.5f, Ui.MUTED, 600), Ui.weight(1));
        final TextView clockView = Ui.text(c, "", 20, Ui.GOLD_DARK, 700);
        clockRow.addView(clockView);
        dateCard.addView(clockRow, Ui.margins(c, 0, 9, 0, 0));
        col.addView(dateCard);

        final Runnable updater = new Runnable() {
            @Override
            public void run() {
                int[] t = Times.today(p);
                int[] nx = nextSeconds(t);
                nextName.setText(PrayerCalc.NAMES[nx[0]]);
                String when = PrayerCalc.format(nx[2]);
                int logical = PrayerCalc.logIndex(nx[0]);
                if (logical >= 0 && logical < 5 && p.iqama(logical) > 0) {
                    when = when + " · الإقامة " + PrayerCalc.format(nx[2] + p.iqama(logical));
                }
                nextTime.setText(when);
                countdown.setText(hms(nx[1]));
                clockView.setText(clockNow());
                where.setText(p.city() + " · " + PrayerCalc.METHOD_NAMES[p.method()]);
                ring.setProgress(intervalProgress(t, nx[0], nx[1]));
            }
        };
        updater.run();
        startTicker(countdown, updater);

        LinearLayout times = Ui.card(c);
        times.addView(Ui.text(c, "مواقيت النهاردة", 12.5f, Ui.MUTED, 600));
        final int[] t = Times.today(p);
        final int[] statuses = db.statuses(today);
        final int nextIdx = nextSeconds(t)[0];
        for (int i = 0; i < 6; i++) {
            final int prayer = i;
            LinearLayout row = Ui.h(c);
            row.setClickable(i != PrayerCalc.SUNRISE);
            Ui.pad(row, c, 2, 9, 2, 9);
            TextView nm = Ui.text(c, PrayerCalc.NAMES[i], 16,
                    i == nextIdx ? Ui.GOLD_DARK : (i == PrayerCalc.SUNRISE ? Ui.MUTED : Ui.INK),
                    i == nextIdx ? 700 : 600);
            row.addView(nm, Ui.weight(1));
            TextView tm = Ui.text(c, PrayerCalc.format(t[i]), 15, Ui.GOLD_DARK, 600);
            row.addView(tm);
            if (i != PrayerCalc.SUNRISE) {
                int st = statuses[PrayerCalc.logIndex(i)];
                TextView chip = Ui.chipSoft(c, Db.STATUS_NAMES[st], Ui.statusColor(st));
                LinearLayout.LayoutParams clp = Ui.wrap();
                clp.setMargins(Ui.dp(c, 10), 0, 0, 0);
                row.addView(chip, clp);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push(PrayerCalc.NAMES[prayer], ScreensPrayer.detail(a, PrayerCalc.logIndex(prayer)));
                    }
                });
                final int logIndexLong = PrayerCalc.logIndex(prayer);
                row.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        showEditMenu(a, Undo.PRAYER + ":" + logIndexLong, today);
                        return true;
                    }
                });
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push(PrayerCalc.NAMES[prayer], ScreensPrayer.detail(a, PrayerCalc.logIndex(prayer)));
                    }
                });
            }
            times.addView(row);
            if (i < 5) {
                times.addView(Ui.divider(c));
            }
        }
        col.addView(times);

        LinearLayout tomorrow = Ui.card(c);
        tomorrow.addView(Ui.text(c, "غدا · " + Days.weekdayName(Days.add(today, 1)), 12.5f, Ui.MUTED, 600));
        final int[] tt = Times.forDay(p, Days.add(today, 1));
        for (int i = 0; i < 6; i++) {
            LinearLayout row = Ui.h(c);
            Ui.pad(row, c, 2, 8, 2, 8);
            row.addView(Ui.text(c, PrayerCalc.NAMES[i], 15,
                    i == PrayerCalc.SUNRISE ? Ui.MUTED : Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, PrayerCalc.format(tt[i]), 14, Ui.GOLD_DARK, 600));
            tomorrow.addView(row);
            if (i < 5) {
                tomorrow.addView(Ui.divider(c));
            }
        }
        col.addView(tomorrow);

        int[] wake = db.wakeStats();
        int streak = db.wakeStreak();
        LinearLayout wakeCard = Ui.card(c);
        wakeCard.addView(Ui.text(c, "سلسلة الاستيقاظ للفجر", 12.5f, Ui.MUTED, 600));
        LinearLayout wakeRow = Ui.h(c);
        wakeRow.addView(Ui.text(c, streak + (streak == 1 ? " يوم" : " يوم"), 26, streak > 0 ? Ui.GOLD : Ui.MUTED, 700), Ui.weight(1));
        wakeRow.addView(Ui.chipSoft(c, "صحيت " + wake[0], wake[0] > 0 ? Ui.GREEN : Ui.MUTED));
        LinearLayout.LayoutParams missedLp = Ui.wrap();
        missedLp.setMargins(Ui.dp(c, 8), 0, 0, 0);
        wakeRow.addView(Ui.chipSoft(c, "فاتني " + wake[1], wake[1] > 0 ? Ui.RED_SOFT : Ui.MUTED), missedLp);
        wakeCard.addView(wakeRow, Ui.margins(c, 0, 6, 0, 0));
        if (wake[0] == 0 && wake[1] == 0) {
            wakeCard.addView(Ui.text(c, "ظبّط منبه الفجر من «المنبه والاستيقاظ» عشان السلسلة تبدأ.", 12.5f, Ui.MUTED, 400),
                    Ui.margins(c, 0, 8, 0, 0));
        }
        col.addView(wakeCard);

        LinearLayout ward = Ui.card(c);
        ward.addView(Ui.text(c, "ورد القرآن", 12.5f, Ui.MUTED, 600));
        ward.addView(Ui.text(c, "وقفت عند صفحة " + p.quranPage() + " من ٦٠٤", 18, Ui.INK, 700),
                Ui.margins(c, 0, 6, 0, 10));
        ward.addView(Ui.bar(c, Math.round(p.quranPage() * 100f / 604f), Ui.GOLD, 7), Ui.margins(c, 0, 0, 0, 12));
        int wardToday = db.wardPage(today);
        if (wardToday > 0) {
            ward.addView(Ui.text(c, "خلّصت النهاردة لحد صفحة " + wardToday, 13, Ui.GREEN, 600),
                    Ui.margins(c, 0, 0, 0, 10));
        }
        TextView wardBtn = Ui.button(c, "خلّصت وردي (+" + p.quranGoal() + " صفحات)", true);
        wardBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int before = p.quranPage();
                int next = Math.min(604, p.quranPage() + p.quranGoal());
                java.util.List<Undo.Entry> stack = Undo.decode(p.undoState());
                stack = Undo.push(stack, new Undo.Entry(Undo.WARD, today, before, next,
                        System.currentTimeMillis()));
                p.setUndoState(Undo.encode(stack));
                p.setQuranPage(next);
                App.get(c).db().setWard(today, next);
                App.get(c).db().addMark(next);
                a.refresh();
            }
        });
        ward.addView(wardBtn);

        if (Undo.canUndo(Undo.decode(p.undoState()), today, Undo.WARD)) {
            TextView undoBtn = Ui.button(c, "تراجع عن آخر تسجيل ورد", false);
            undoBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    java.util.List<Undo.Entry> stack = Undo.decode(p.undoState());
                    Undo.Entry entry = Undo.take(stack, today, Undo.WARD);
                    if (entry == null) {
                        return;
                    }
                    p.setUndoState(Undo.encode(stack));
                    p.setQuranPage((int) entry.previous);
                    App.get(c).db().setWard(today, (int) entry.previous);
                    a.toast("رجعت لصفحة " + Quran.arabicNumber((int) entry.previous));
                    a.refresh();
                }
            });
            ward.addView(undoBtn, Ui.margins(c, 0, 8, 0, 0));
        }
        ward.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showEditMenu(a, Undo.WARD, today);
                return true;
            }
        });
        Ui.cardClickable(c, ward, new Runnable() {
            @Override
            public void run() {
                a.setSection(2);
            }
        });
        col.addView(ward);

        java.util.List<String[]> todayTasks = db.tasks(today);
        int tasksDone = 0;
        for (String[] task : todayTasks) {
            if ("1".equals(task[2])) {
                tasksDone++;
            }
        }
        LinearLayout tasksCard = Ui.card(c);
        LinearLayout tasksRow = Ui.h(c);
        LinearLayout tasksText = Ui.v(c);
        tasksText.addView(Ui.text(c, "مهام النهاردة", 12.5f, Ui.MUTED, 600));
        tasksText.addView(Ui.text(c, tasksDone + " من " + todayTasks.size() + " خلصت", 17, Ui.INK, 700),
                Ui.margins(c, 0, 4, 0, 0));
        tasksRow.addView(tasksText, Ui.weight(1));
        tasksRow.addView(Ui.text(c, "‹", 18, Ui.GOLD, 600));
        tasksCard.addView(tasksRow);
        if (!todayTasks.isEmpty()) {
            tasksCard.addView(Ui.bar(c, Math.round(tasksDone * 100f / todayTasks.size()), Ui.GOLD, 6),
                    Ui.margins(c, 0, 10, 0, 0));
        }
        Ui.cardClickable(c, tasksCard, new Runnable() {
            @Override
            public void run() {
                a.push("مهام النهاردة", ScreensTasks.tasks(a));
            }
        });
        col.addView(tasksCard);

        java.util.List<String[]> familyList = db.families();
        int dueCount = 0;
        for (String[] member : familyList) {
            String last = member[2] == null ? "" : member[2];
            int cadence = Integer.parseInt(member[3]);
            if (last.length() < 10) {
                dueCount++;
            } else {
                long days = HijriDate.epochDay(
                        Days.parse(today).get(java.util.Calendar.YEAR),
                        Days.parse(today).get(java.util.Calendar.MONTH) + 1,
                        Days.parse(today).get(java.util.Calendar.DAY_OF_MONTH))
                        - HijriDate.epochDay(
                        Days.parse(last).get(java.util.Calendar.YEAR),
                        Days.parse(last).get(java.util.Calendar.MONTH) + 1,
                        Days.parse(last).get(java.util.Calendar.DAY_OF_MONTH));
                if (days >= cadence) {
                    dueCount++;
                }
            }
        }
        LinearLayout familyCard = Ui.card(c);
        LinearLayout familyRow = Ui.h(c);
        LinearLayout familyText = Ui.v(c);
        familyText.addView(Ui.text(c, "العيلة", 12.5f, Ui.MUTED, 600));
        String familyValue;
        if (familyList.isEmpty()) {
            familyValue = "ضيف حد تتابعه";
        } else if (dueCount > 0) {
            familyValue = dueCount + " محتاج زيارة";
        } else {
            familyValue = "كله تمام";
        }
        familyText.addView(Ui.text(c, familyValue, 17, Ui.INK, 700), Ui.margins(c, 0, 4, 0, 0));
        familyRow.addView(familyText, Ui.weight(1));
        familyRow.addView(Ui.text(c, "‹", 18, Ui.GOLD, 600));
        familyCard.addView(familyRow);
        Ui.cardClickable(c, familyCard, new Runnable() {
            @Override
            public void run() {
                a.push("العيلة", ScreensTasks.family(a));
            }
        });
        col.addView(familyCard);

        LinearLayout streakCard = Ui.card(c);
        LinearLayout streakRow = Ui.h(c);
        LinearLayout streakText = Ui.v(c);
        streakText.addView(Ui.text(c, "سلسلة الأيام", 12.5f, Ui.MUTED, 600));
        streakText.addView(Ui.text(c, "متواصلة من غير انقطاع", 12, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
        streakRow.addView(streakText, Ui.weight(1));
        TextView streakNum = Ui.text(c, String.valueOf(Stats.streak(db)), 30, Ui.GOLD, 700);
        streakRow.addView(streakNum);
        streakCard.addView(streakRow);
        if (db.inPause(today)) {
            streakCard.addView(Ui.text(c, "النهاردة في إيقاف مؤقت — السلسلة محفوظة", 12.5f, Ui.MUTED, 600),
                    Ui.margins(c, 0, 10, 0, 0));
        }
        Ui.cardClickable(c, streakCard, new Runnable() {
            @Override
            public void run() {
                a.setSection(3);
            }
        });
        col.addView(streakCard);

        return MainActivity.scroll(a, col);
    }

    /** {index, secondsLeft, minuteOfDay} for the next prayer, with second precision. */
    static int[] nextSeconds(int[] times) {
        Calendar cal = Calendar.getInstance();
        int nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND);
        int best = 0;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < times.length; i++) {
            if (i == PrayerCalc.SUNRISE) {
                continue;
            }
            int diff = times[i] * 60 - nowSec;
            if (diff < 0) {
                diff += 86400;
            }
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }
        return new int[]{best, bestDiff, times[best]};
    }

    /** How much of the gap between the previous prayer and this one has already passed. */
    static float intervalProgress(int[] times, int idx, int secondsLeft) {
        int prev = -1;
        for (int i = 0; i < times.length; i++) {
            if (i == PrayerCalc.SUNRISE || i == idx) {
                continue;
            }
            if (times[i] <= times[idx] && (prev < 0 || times[i] > times[prev])) {
                prev = i;
            }
        }
        if (prev < 0) {
            for (int i = 0; i < times.length; i++) {
                if (i == PrayerCalc.SUNRISE || i == idx) {
                    continue;
                }
                if (prev < 0 || times[i] > times[prev]) {
                    prev = i;
                }
            }
        }
        if (prev < 0) {
            return 0f;
        }
        int span = times[idx] * 60 - times[prev] * 60;
        if (span <= 0) {
            span += 86400;
        }
        if (span <= 0) {
            return 0f;
        }
        float done = 1f - (float) secondsLeft / (float) span;
        if (done < 0f) {
            done = 0f;
        }
        if (done > 1f) {
            done = 1f;
        }
        return done;
    }

    static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    /** "00:45:15", with a day prefix if it is more than a day away. */
    static String hms(int totalSeconds) {
        int left = totalSeconds < 0 ? 0 : totalSeconds;
        int days = left / 86400;
        int rest = left % 86400;
        String core = two(rest / 3600) + ":" + two((rest % 3600) / 60) + ":" + two(rest % 60);
        return days > 0 ? days + " يوم " + core : core;
    }

    static String clockNow() {
        Calendar cal = Calendar.getInstance();
        int h = cal.get(Calendar.HOUR_OF_DAY);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return two(h12) + ":" + two(cal.get(Calendar.MINUTE)) + ":" + two(cal.get(Calendar.SECOND))
                + " " + (h < 12 ? "ص" : "م");
    }

    static String countdownText(int minutes) {
        if (minutes <= 0) {
            return "الوقت دخل";
        }
        if (minutes >= 60) {
            int h = minutes / 60;
            int m = minutes % 60;
            return "باقي " + h + " س " + m + " د";
        }
        return "باقي " + minutes + " دقيقة";
    }

    /** قايمة «عدّل» بالضغط المطوّل: تراجع، أو تعديل يدوي. */
    static void showEditMenu(final MainActivity a, final String type, final String day) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final Db db = App.get(c).db();
        boolean prayerType = type.startsWith(Undo.PRAYER);
        java.util.List<String> items = new java.util.ArrayList<String>();
        if (Undo.canUndo(Undo.decode(p.undoState()), day, type)) {
            items.add(prayerType ? "تراجع عن آخر تسجيل للصلاة دي" : "تراجع عن آخر تسجيل");
        }
        items.add("تعديل يدوي");
        final String[] labels = items.toArray(new String[0]);
        new android.app.AlertDialog.Builder(a)
                .setTitle("عدّل")
                .setItems(labels, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (labels[which].startsWith("تراجع")) {
                            java.util.List<Undo.Entry> stack = Undo.decode(p.undoState());
                            Undo.Entry entry = Undo.take(stack, day, type);
                            if (entry == null) {
                                return;
                            }
                            p.setUndoState(Undo.encode(stack));
                            if (type.startsWith(Undo.PRAYER)) {
                                int logIndex = Integer.parseInt(type.substring(Undo.PRAYER.length() + 1));
                                db.setStatus(day, logIndex, (int) entry.previous);
                            } else if (Undo.WARD.equals(type)) {
                                p.setQuranPage((int) entry.previous);
                                db.setWard(day, (int) entry.previous);
                            }
                            a.toast("اترجعت");
                            a.refresh();
                        } else {
                            a.push("تعديل", manualEditor(a, type, day));
                        }
                    }
                })
                .show();
    }

    private static MainActivity.Builder manualEditor(final MainActivity a, final String type, final String day) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                final Db db = App.get(c).db();
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 14, 10, 14, 20);
                LinearLayout card = Ui.card(c);
                if (type.startsWith(Undo.PRAYER)) {
                    final int logIndex = Integer.parseInt(type.substring(Undo.PRAYER.length() + 1));
                    card.addView(Ui.text(c, "حالة " + PrayerCalc.LOG_NAMES[logIndex], 15, Ui.INK, 700),
                            Ui.margins(c, 0, 0, 0, 8));
                    for (int st = 0; st < Db.STATUS_NAMES.length; st++) {
                        final int value = st;
                        LinearLayout row = Ui.h(c);
                        row.setClickable(true);
                        Ui.pad(row, c, 2, 10, 2, 10);
                        row.addView(Ui.text(c, Db.STATUS_NAMES[st], 14.5f,
                                db.status(day, logIndex) == st ? Ui.GOLD : Ui.INK, 600), Ui.weight(1));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                int before = db.status(day, logIndex);
                                java.util.List<Undo.Entry> stack = Undo.decode(p.undoState());
                                stack = Undo.push(stack, new Undo.Entry(Undo.PRAYER + ":" + logIndex,
                                        day, before, value, System.currentTimeMillis()));
                                p.setUndoState(Undo.encode(stack));
                                db.setStatus(day, logIndex, value);
                                a.pop();
                                a.refresh();
                            }
                        });
                        card.addView(row);
                        card.addView(Ui.divider(c));
                    }
                } else {
                    card.addView(Ui.text(c, "صفحة الورد النهاردة", 15, Ui.INK, 700), Ui.margins(c, 0, 0, 0, 8));
                    final android.widget.EditText input = new android.widget.EditText(c);
                    input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                    input.setText(String.valueOf(db.wardPage(day) > 0 ? db.wardPage(day) : p.quranPage()));
                    input.setTextSize(17);
                    input.setTextColor(Ui.INK);
                    input.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 14, c));
                    input.setPadding(Ui.dp(c, 12), Ui.dp(c, 9), Ui.dp(c, 12), Ui.dp(c, 9));
                    card.addView(input);
                    TextView save = Ui.button(c, "حفظ", true);
                    save.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int before = p.quranPage();
                            int value;
                            try {
                                value = Integer.parseInt(input.getText().toString().trim());
                            } catch (Exception e) {
                                return;
                            }
                            value = Math.max(1, Math.min(604, value));
                            java.util.List<Undo.Entry> stack = Undo.decode(p.undoState());
                            stack = Undo.push(stack, new Undo.Entry(Undo.WARD, day, before, value,
                                    System.currentTimeMillis()));
                            p.setUndoState(Undo.encode(stack));
                            p.setQuranPage(value);
                            db.setWard(day, value);
                            a.pop();
                            a.refresh();
                        }
                    });
                    card.addView(save, Ui.margins(c, 0, 10, 0, 0));
                }
                col.addView(card);
                return MainActivity.scroll(a, col);
            }
        };
    }

    static void startTicker(final View anchor, final Runnable updater) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final android.os.PowerManager pm =
                (android.os.PowerManager) anchor.getContext().getSystemService(Context.POWER_SERVICE);
        final Runnable loop = new Runnable() {
            @Override
            public void run() {
                boolean awake;
                try {
                    awake = pm == null || pm.isInteractive();
                } catch (Exception e) {
                    awake = true;
                }
                if (awake) {
                    updater.run();
                    handler.postDelayed(this, 1000);
                } else {
                    // screen is off: stop the per-second work, just poll cheaply
                    handler.postDelayed(this, 5000);
                }
            }
        };
        anchor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                handler.removeCallbacks(loop);
                handler.postDelayed(loop, 1000);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                handler.removeCallbacks(loop);
            }
        });
    }
}
