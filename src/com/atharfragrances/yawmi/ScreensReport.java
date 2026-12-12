package com.atharfragrances.yawmi;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class ScreensReport {

    private ScreensReport() {
    }

    public static View root(final MainActivity a) {
        final Context c = a;
        final Db db = App.get(c).db();
        final Prefs p = App.get(c).prefs();

        LinearLayout col = Ui.v(c);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(col, c, 0, 8, 0, 26);

        LinearLayout week = Ui.card(c);
        week.addView(Ui.text(c, "الأسبوع ده", 12.5f, Ui.MUTED, 600));
        LinearLayout weekRow = Ui.h(c);
        weekRow.addView(Ui.text(c, Stats.percent(db, 7) + "٪", 34, Ui.GOLD, 700), Ui.weight(1));
        LinearLayout weekTexts = Ui.v(c);
        weekTexts.addView(Ui.text(c, Stats.completeDays(db, 7) + " يوم كامل", 14, Ui.INK, 600));
        weekTexts.addView(Ui.text(c, "من أصل ٧", 12, Ui.MUTED, 400), Ui.margins(c, 0, 2, 0, 0));
        weekRow.addView(weekTexts);
        week.addView(weekRow, Ui.margins(c, 0, 8, 0, 0));
        week.addView(Ui.text(c, "اضغط للتفاصيل ‹", 12.5f, Ui.GOLD, 600), Ui.margins(c, 0, 12, 0, 0));
        Ui.cardClickable(c, week, new Runnable() {
            @Override
            public void run() {
                a.push("تقرير الأسبوع", detail(a, 7));
            }
        });
        col.addView(week);

        LinearLayout month = Ui.card(c);
        month.addView(Ui.text(c, "الشهر", 12.5f, Ui.MUTED, 600));
        LinearLayout monthRow = Ui.h(c);
        monthRow.addView(Ui.text(c, Stats.percent(db, 30) + "٪", 30, Ui.INK, 700), Ui.weight(1));
        monthRow.addView(Ui.text(c, Stats.completeDays(db, 30) + " يوم كامل", 13.5f, Ui.MUTED, 600));
        month.addView(monthRow, Ui.margins(c, 0, 8, 0, 0));
        month.addView(Ui.text(c, "اضغط للتفاصيل ‹", 12.5f, Ui.GOLD, 600), Ui.margins(c, 0, 12, 0, 0));
        Ui.cardClickable(c, month, new Runnable() {
            @Override
            public void run() {
                a.push("تقرير الشهر", detail(a, 30));
            }
        });
        col.addView(month);

        LinearLayout perPrayer = Ui.card(c);
        perPrayer.addView(Ui.text(c, "كل صلاة على حدة (٧ أيام)", 12.5f, Ui.MUTED, 600));
        int[] pct = Stats.prayerPercents(db, 7);
        for (int i = 0; i < 5; i++) {
            LinearLayout row = Ui.h(c);
            Ui.pad(row, c, 0, 7, 0, 7);
            row.addView(Ui.text(c, PrayerCalc.LOG_NAMES[i], 14.5f, Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, pct[i] + "٪", 13.5f, Ui.GOLD_DARK, 700));
            perPrayer.addView(row);
            perPrayer.addView(Ui.bar(c, pct[i], Ui.GOLD, 5), Ui.margins(c, 0, 0, 0, 4));
        }
        col.addView(perPrayer);

        LinearLayout full = Ui.card(c);
        full.addView(Ui.text(c, "تقرير الأسبوع الشامل", 12.5f, Ui.MUTED, 600));
        full.addView(Ui.text(c, "الصلوات والصيام والرياضة والقراءة والمهام والعيلة في شاشة واحدة",
                13, Ui.MUTED, 400), Ui.margins(c, 0, 5, 0, 10));
        full.addView(Ui.text(c, "اضغط للتفاصيل \u2039", 12.5f, Ui.GOLD, 600));
        Ui.cardClickable(c, full, new Runnable() {
            @Override
            public void run() {
                a.push("تقرير الأسبوع الشامل", weekly(a));
            }
        });
        col.addView(full);

        LinearLayout plan = Ui.card(c);
        plan.addView(Ui.text(c, "خطة الرجوع", 12.5f, Ui.MUTED, 600));
        plan.addView(Ui.text(c, "خطوة صغيرة واحدة كل يوم ترجّعك تاني", 14, Ui.INK, 700),
                Ui.margins(c, 0, 5, 0, 10));
        plan.addView(Ui.text(c, "اضغط للخطة \u2039", 12.5f, Ui.GOLD, 600));
        Ui.cardClickable(c, plan, new Runnable() {
            @Override
            public void run() {
                a.push("خطة الرجوع", planScreen(a));
            }
        });
        col.addView(plan);

        LinearLayout ward = Ui.card(c);
        ward.addView(Ui.text(c, "ورد القرآن", 12.5f, Ui.MUTED, 600));
        int[] history = db.wardHistory(14);
        int days = 0;
        for (int v : history) {
            if (v > 0) {
                days++;
            }
        }
        ward.addView(Ui.text(c, "خلّصت وردك في " + days + " يوم من آخر ١٤ يوم", 15.5f, Ui.INK, 700),
                Ui.margins(c, 0, 6, 0, 10));
        ward.addView(Ui.text(c, "وصلت لصفحة " + p.quranPage() + " من ٦٠٤", 13, Ui.MUTED, 600));
        col.addView(ward);

        LinearLayout charts = Ui.card(c);
        charts.addView(Ui.text(c, "الشهر", 12.5f, Ui.MUTED, 600));
        int[] levels = new int[30];
        for (int i = 0; i < 30; i++) {
            int[] s = db.statuses(Days.add(Days.today(), -i));
            int done = 0;
            for (int v : s) {
                if (v != Db.NONE) {
                    done++;
                }
            }
            levels[i] = done;
        }
        charts.addView(Charts.monthGrid(c, levels, 118), Ui.margins(c, 0, 8, 0, 6));
        charts.addView(Ui.text(c, "آخر ٣٠ يوم: الغامق يوم كامل، الذهبي ناقص، الفاتح فاضي",
                11.5f, Ui.MUTED, 400));
        charts.addView(Ui.divider(c));
        charts.addView(Ui.text(c, "الصلوات المسجلة آخر ٧ أيام", 12.5f, Ui.MUTED, 600));
        int[] week7 = new int[7];
        for (int i = 0; i < 7; i++) {
            week7[i] = db.loggedCount(Days.add(Days.today(), -i));
        }
        charts.addView(Charts.bars(c, week7, Ui.GOLD, 72), Ui.margins(c, 0, 8, 0, 0));
        col.addView(charts);

        return MainActivity.scroll(a, col);
    }

    public static MainActivity.Builder detail(final MainActivity a, final int days) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Db db = App.get(c).db();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                int[] w = Stats.window(db, days);
                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "آخر " + days + " يوم", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, Stats.percent(db, days) + "٪", 40, Ui.GOLD, 700), Ui.margins(c, 0, 4, 0, 4));
                head.addView(Ui.text(c, w[0] + " صلاة من " + w[1], 13.5f, Ui.MUTED, 600));
                col.addView(head);

                LinearLayout per = Ui.card(c);
                per.addView(Ui.text(c, "التفصيل", 12.5f, Ui.MUTED, 600));
                int[] pct = Stats.prayerPercents(db, days);
                for (int i = 0; i < 5; i++) {
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 0, 7, 0, 7);
                    row.addView(Ui.text(c, PrayerCalc.LOG_NAMES[i], 14.5f, Ui.INK, 600), Ui.weight(1));
                    row.addView(Ui.text(c, pct[i] + "٪", 13.5f, Ui.GOLD_DARK, 700));
                    per.addView(row);
                    per.addView(Ui.bar(c, pct[i], Ui.GOLD, 5), Ui.margins(c, 0, 0, 0, 4));
                }
                col.addView(per);

                LinearLayout list = Ui.card(c);
                list.addView(Ui.text(c, "الأيام", 12.5f, Ui.MUTED, 600));
                for (int i = 0; i < Math.min(days, 14); i++) {
                    final String day = Days.add(Days.today(), -i);
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 8, 2, 8);
                    row.addView(Ui.text(c, Days.weekdayName(day) + " · " + Days.shortDay(day), 14, Ui.INK, 600), Ui.weight(1));
                    if (db.inPause(day)) {
                        row.addView(Ui.chipSoft(c, "إيقاف", Ui.MUTED));
                    } else {
                        int logged = db.loggedCount(day);
                        row.addView(Ui.chipSoft(c, logged + " / ٥", logged == 5 ? Ui.GREEN : Ui.MUTED));
                    }
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.push(Days.shortDay(day), ScreensWell.day(a, day));
                        }
                    });
                    list.addView(row);
                    if (i < Math.min(days, 14) - 1) {
                        list.addView(Ui.divider(c));
                    }
                }
                col.addView(list);

                String[] best = Stats.bestDay(db, days);
                LinearLayout bestCard = Ui.card(c);
                bestCard.addView(Ui.text(c, "أحسن يوم", 12.5f, Ui.MUTED, 600));
                bestCard.addView(Ui.text(c, Days.weekdayName(best[0]) + " · " + Days.shortDay(best[0]) + " — " + best[1] + " من ٥",
                        16, Ui.INK, 700), Ui.margins(c, 0, 6, 0, 0));
                col.addView(bestCard);

                return MainActivity.scroll(a, col);
            }
        };
    }

    private static View areaRow(final MainActivity a, final Context c, String label, String value,
                                final int target) {
        LinearLayout row = Ui.h(c);
        row.setClickable(true);
        Ui.pad(row, c, 2, 10, 2, 10);
        row.addView(Ui.text(c, label, 14.5f, Ui.INK, 600), Ui.weight(1));
        row.addView(Ui.text(c, value, 13.5f, Ui.GOLD_DARK, 700));
        TextView arrow = Ui.text(c, "\u2039", 15, Ui.GOLD, 600);
        LinearLayout.LayoutParams alp = Ui.wrap();
        alp.setMargins(Ui.dp(c, 8), 0, 0, 0);
        row.addView(arrow, alp);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switch (target) {
                    case 0:
                        a.setSection(1);
                        break;
                    case 1:
                        a.push("صيام", ScreensHealth.fast(a));
                        break;
                    case 2:
                        a.push("رياضة", ScreensHealth.exercise(a));
                        break;
                    case 3:
                        a.push("قراءة", ScreensHealth.reading(a));
                        break;
                    case 4:
                        a.push("مهام النهاردة", ScreensTasks.tasks(a));
                        break;
                    case 5:
                        a.push("العيلة", ScreensTasks.family(a));
                        break;
                    case 6:
                        a.setSection(2);
                        break;
                    case 7:
                        a.push("الوزن", ScreensHealth.weight(a));
                        break;
                    default:
                        break;
                }
            }
        });
        return row;
    }

    public static MainActivity.Builder weekly(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Db db = App.get(c).db();
                Prefs p = App.get(c).prefs();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "آخر ٧ أيام", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, Stats.percent(db, 7) + "٪ صلاة", 32, Ui.GOLD, 700),
                        Ui.margins(c, 0, 5, 0, 4));
                head.addView(Ui.text(c, Stats.completeDays(db, 7) + " يوم كامل من ٧", 13, Ui.MUTED, 600));
                col.addView(head);

                int[] wardHistory = db.wardHistory(7);
                int wardDays = 0;
                for (int v : wardHistory) {
                    if (v > 0) {
                        wardDays++;
                    }
                }
                double lastWeight = db.lastWeight();
                double firstWeight = db.firstWeight();
                String weightText = lastWeight < 0 ? "—" : String.format(java.util.Locale.US, "%.1f كجم", lastWeight);
                if (firstWeight > 0 && lastWeight > 0 && Math.abs(lastWeight - firstWeight) >= 0.1) {
                    double delta = lastWeight - firstWeight;
                    weightText += (delta > 0 ? " (+" : " (") + String.format(java.util.Locale.US, "%.1f", delta) + ")";
                }

                LinearLayout areas = Ui.card(c);
                areas.addView(Ui.text(c, "كل حاجة في الأسبوع", 12.5f, Ui.MUTED, 600));
                areas.addView(areaRow(a, c, "الصلوات", Stats.percent(db, 7) + "٪", 0));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "الصيام", db.fastCount(7) + " يوم", 1));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "الرياضة", Stats.exerciseMinutes(db, 7) + " دقيقة", 2));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "القراءة", Stats.readingMinutes(db, 7) + " دقيقة", 3));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "المهام", Stats.tasksPercent(db, 7) + "٪", 4));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "العيلة", Stats.familyVisits(db, 7) + " زيارة", 5));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "ورد القرآن", wardDays + " يوم", 6));
                areas.addView(Ui.divider(c));
                areas.addView(areaRow(a, c, "الوزن", weightText, 7));
                col.addView(areas);

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "الأرقام دي مرآة أسبوعك، مش حكم عليك. اللي فات مش مطلوب تعوّضه، المطلوب بس الخطوة الجاية.",
                        13, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
            }
        };
    }

    public static MainActivity.Builder planScreen(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Db db = App.get(c).db();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "خطة الرجوع", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, "ابدأ صغير", 26, Ui.INK, 700), Ui.margins(c, 0, 5, 0, 8));
                head.addView(Ui.text(c, "خطوة واحدة كل يوم أحسن من خطة كبيرة مش هتعملها. اختار حاجة واحدة بس من اللي تحت.",
                        13, Ui.MUTED, 400));
                col.addView(head);

                int steps = 0;
                int prayers = Stats.percent(db, 7);
                if (prayers < 70 && steps < 3) {
                    col.addView(step(c, a, "صلّي صلاة واحدة في وقتها النهاردة", "من غير ما تحمّل نفسك الباقي", 0));
                    steps++;
                }
                if (db.fastCount(7) == 0 && steps < 3) {
                    col.addView(step(c, a, "صوم يوم الاثنين الجاي", "نية واحدة، وتبدأ", 1));
                    steps++;
                }
                if (Stats.exerciseMinutes(db, 7) == 0 && steps < 3) {
                    col.addView(step(c, a, "امشي ١٠ دقايق", "بس كده", 2));
                    steps++;
                }
                if (Stats.readingMinutes(db, 7) == 0 && steps < 3) {
                    col.addView(step(c, a, "اقرا صفحتين", "قبل ما تنام", 3));
                    steps++;
                }
                if (Stats.tasksPercent(db, 7) < 50 && steps < 3) {
                    col.addView(step(c, a, "اكتب مهمة واحدة صغيرة وخلّصها", "مهمة واحدة بس", 4));
                    steps++;
                }
                if (Stats.familyVisits(db, 7) == 0 && steps < 3) {
                    col.addView(step(c, a, "اتصل بحد من عيلتك", "مكالمة دقيقتين", 5));
                    steps++;
                }
                if (steps < 3) {
                    col.addView(step(c, a, "افتح وردك واقرا صفحة", "صفحة واحدة", 6));
                }

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "مفيش لوم هنا. كل يوم جديد فرصة تبدأ فيه من غير ما تحاسب نفسك على اللي فات.",
                        13, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
            }
        };
    }

    private static View step(final Context c, final MainActivity a, String title, String sub, final int target) {
        LinearLayout card = Ui.card(c);
        LinearLayout row = Ui.h(c);
        LinearLayout texts = Ui.v(c);
        texts.addView(Ui.text(c, title, 16, Ui.INK, 700));
        texts.addView(Ui.text(c, sub, 12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 0));
        row.addView(texts, Ui.weight(1));
        row.addView(Ui.text(c, "\u2039", 18, Ui.GOLD, 600));
        card.addView(row);
        Ui.cardClickable(c, card, new Runnable() {
            @Override
            public void run() {
                switch (target) {
                    case 0:
                        a.setSection(1);
                        break;
                    case 1:
                        a.push("صيام", ScreensHealth.fast(a));
                        break;
                    case 2:
                        a.push("رياضة", ScreensHealth.exercise(a));
                        break;
                    case 3:
                        a.push("قراءة", ScreensHealth.reading(a));
                        break;
                    case 4:
                        a.push("مهام النهاردة", ScreensTasks.tasks(a));
                        break;
                    case 5:
                        a.push("العيلة", ScreensTasks.family(a));
                        break;
                    case 6:
                        a.setSection(2);
                        break;
                    default:
                        break;
                }
            }
        });
        return card;
    }
}
