package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Fasting, weight, exercise and reading screens. */
public final class ScreensHealth {

    private ScreensHealth() {
    }

    // ---------------------------------------------------------------- shared bits

    static View miniChart(Context c, int[] values, float heightDp, int color) {
        int max = 1;
        for (int v : values) {
            if (v > max) {
                max = v;
            }
        }
        LinearLayout row = Ui.h(c);
        row.setGravity(Gravity.BOTTOM);
        int height = Ui.dp(c, heightDp);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height));
        for (int i = 0; i < values.length; i++) {
            LinearLayout holder = Ui.v(c);
            holder.setGravity(Gravity.BOTTOM);
            View bar = new View(c);
            int h = Math.max(Ui.dp(c, 2), Math.round(height * (values[i] / (float) max)));
            bar.setBackground(Ui.shape(values[i] > 0 ? color : Ui.LINE, 4, c));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, h);
            blp.setMargins(Ui.dp(c, 1), 0, Ui.dp(c, 1), 0);
            holder.addView(bar, blp);
            row.addView(holder, Ui.weight(1));
        }
        return row;
    }

    static View dayStrip(Context c, boolean[] marks) {
        LinearLayout row = Ui.h(c);
        for (int i = 0; i < marks.length; i++) {
            View dot = new View(c);
            int size = Ui.dp(c, 16);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(Ui.dp(c, 2), 0, Ui.dp(c, 2), 0);
            dot.setLayoutParams(lp);
            dot.setBackground(Ui.shape(marks[i] ? Ui.GOLD : Ui.LINE, 999, c));
            row.addView(dot);
        }
        return row;
    }

    static void addStat(LinearLayout parent, Context c, String label, String value, float weight) {
        LinearLayout box = Ui.v(c);
        box.addView(Ui.text(c, label, 11.5f, Ui.MUTED, 600));
        box.addView(Ui.text(c, value, 19, Ui.INK, 700), Ui.margins(c, 0, 3, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.weight = weight;
        parent.addView(box, lp);
    }

    // ---------------------------------------------------------------- fasting

    public static MainActivity.Builder fast(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Db db = App.get(c).db();
                String today = Days.today();
                int kind = db.fastKind(today);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "النهاردة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, kind >= 0 ? "صايم · " + Db.FAST_NAMES[kind] : "مش مسجّل صيام",
                        20, kind >= 0 ? Ui.GOLD : Ui.INK, 700), Ui.margins(c, 0, 5, 0, 14));
                LinearLayout row = Ui.h(c);
                String[] labels = {"تطوّع", "قضاء", "فطر"};
                for (int i = 0; i < 3; i++) {
                    final int choice = i;
                    boolean active = (i < 2 && kind == i) || (i == 2 && kind < 0);
                    TextView chip = Ui.chipSoft(c, labels[i], active ? 0xFFFFFDF8 : Ui.INK);
                    chip.setBackground(Ui.shape(active ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Db d = App.get(c).db();
                            if (choice == 2) {
                                d.clearFast(Days.today());
                            } else {
                                d.setFast(Days.today(), choice);
                            }
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 8), 0);
                    row.addView(chip, lp);
                }
                head.addView(row);
                col.addView(head);

                LinearLayout stats = Ui.card(c);
                stats.addView(Ui.text(c, "الصيام", 12.5f, Ui.MUTED, 600));
                LinearLayout nums = Ui.h(c);
                addStat(nums, c, "آخر ٣٠ يوم", db.fastCount(30) + " يوم", 1);
                addStat(nums, c, "آخر ٧ أيام", db.fastCount(7) + " يوم", 1);
                stats.addView(nums, Ui.margins(c, 0, 10, 0, 12));
                stats.addView(dayStrip(c, db.fastHistory(14)));
                stats.addView(Ui.text(c, "آخر ١٤ يوم", 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                col.addView(stats);

                LinearLayout sug = Ui.card(c);
                sug.addView(Ui.text(c, "أقرب أيام صيام مستحبة", 12.5f, Ui.MUTED, 600));
                int shown = 0;
                for (int d = 1; d <= 21 && shown < 5; d++) {
                    String day = Days.add(today, d);
                    java.util.Calendar cal = Days.parse(day);
                    int dow = cal.get(java.util.Calendar.DAY_OF_WEEK);
                    HijriDate hijri = Days.hijri(day);
                    boolean monday = dow == java.util.Calendar.MONDAY;
                    boolean thursday = dow == java.util.Calendar.THURSDAY;
                    boolean white = hijri.day == 13 || hijri.day == 14 || hijri.day == 15;
                    boolean ramadan = hijri.month == 9;
                    boolean arafah = hijri.month == 12 && hijri.day == 9;
                    boolean ashura = hijri.month == 1 && hijri.day == 10;
                    if (monday || thursday || white || ramadan || arafah || ashura) {
                        String why = arafah ? "يوم عرفة" : ashura ? "عاشوراء"
                                : ramadan ? "رمضان" : white ? "الأيام البيض" : (monday ? "الاثنين" : "الخميس");
                        LinearLayout line = Ui.h(c);
                        Ui.pad(line, c, 2, 7, 2, 7);
                        line.addView(Ui.text(c, Days.weekdayName(day) + " · " + Days.shortDay(day), 14, Ui.INK, 600), Ui.weight(1));
                        line.addView(Ui.chipSoft(c, why, Ui.GOLD_DARK));
                        sug.addView(line);
                        shown++;
                    }
                }
                if (shown == 0) {
                    sug.addView(Ui.text(c, "مفيش أيام مستحبة قريبة", 13, Ui.MUTED, 400));
                }
                col.addView(sug);

                return MainActivity.scroll(a, col);
            }
        };
    }

    // ---------------------------------------------------------------- weight

    public static MainActivity.Builder weight(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                String today = Days.today();
                double current = db.lastWeight();
                double first = db.firstWeight();
                double todayValue = db.weight(today);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "وزنك", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, current < 0 ? "لسه ما سجلتش" : String.format(java.util.Locale.US, "%.1f كجم", current),
                        30, Ui.GOLD, 700), Ui.margins(c, 0, 5, 0, 6));
                if (first > 0 && current > 0) {
                    double delta = current - first;
                    String sign = delta > 0 ? "+" : "";
                    head.addView(Ui.text(c, "من أول تسجيل: " + sign + String.format(java.util.Locale.US, "%.1f", delta) + " كجم",
                            13, Ui.MUTED, 600));
                }
                TextView add = Ui.button(c, todayValue > 0 ? "تعديل وزن النهاردة" : "سجّل وزن النهاردة", true);
                add.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final EditText input = new EditText(c);
                        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                        double last = App.get(c).db().weight(Days.today());
                        if (last > 0) {
                            input.setText(String.format(java.util.Locale.US, "%.1f", last));
                        }
                        new AlertDialog.Builder(c)
                                .setTitle("وزنك بالكيلو")
                                .setView(input)
                                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        try {
                                            double kg = Double.parseDouble(input.getText().toString().trim());
                                            if (kg > 20 && kg < 300) {
                                                App.get(c).db().setWeight(Days.today(), kg);
                                            }
                                        } catch (Exception ignored) {
                                        }
                                        a.refresh();
                                    }
                                })
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                });
                head.addView(add, Ui.margins(c, 0, 14, 0, 0));
                col.addView(head);

                java.util.List<String[]> weights = db.weights(14);
                LinearLayout chart = Ui.card(c);
                chart.addView(Ui.text(c, "آخر ١٤ تسجيل", 12.5f, Ui.MUTED, 600));
                if (weights.size() >= 2) {
                    int n = weights.size();
                    int[] values = new int[n];
                    double min = Double.MAX_VALUE;
                    double max = 0;
                    for (int i = 0; i < n; i++) {
                        double v = Double.parseDouble(weights.get(n - 1 - i)[1]);
                        values[i] = (int) Math.round(v * 10);
                        min = Math.min(min, values[i]);
                        max = Math.max(max, values[i]);
                    }
                    int span = (int) Math.max(1, max - min);
                    for (int i = 0; i < n; i++) {
                        values[i] = 20 + (int) Math.round(80.0 * (values[i] - min) / span);
                    }
                    chart.addView(miniChart(c, values, 70, Ui.GOLD), Ui.margins(c, 0, 12, 0, 0));
                } else {
                    chart.addView(Ui.text(c, "سجّل وزنك يومين على الأقل عشان يظهر الرسم", 13, Ui.MUTED, 400),
                            Ui.margins(c, 0, 8, 0, 0));
                }
                col.addView(chart);

                LinearLayout list = Ui.card(c);
                list.addView(Ui.text(c, "السجل", 12.5f, Ui.MUTED, 600));
                if (weights.isEmpty()) {
                    list.addView(Ui.text(c, "مفيش تسجيلات لسه", 13, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 0));
                }
                for (int i = 0; i < weights.size(); i++) {
                    LinearLayout line = Ui.h(c);
                    Ui.pad(line, c, 2, 7, 2, 7);
                    line.addView(Ui.text(c, Days.weekdayName(weights.get(i)[0]) + " · " + Days.shortDay(weights.get(i)[0]),
                            13.5f, Ui.INK, 600), Ui.weight(1));
                    line.addView(Ui.text(c, String.format(java.util.Locale.US, "%.1f كجم", Double.parseDouble(weights.get(i)[1])),
                            13.5f, Ui.GOLD_DARK, 700));
                    list.addView(line);
                    if (i < weights.size() - 1) {
                        list.addView(Ui.divider(c));
                    }
                }
                col.addView(list);

                return MainActivity.scroll(a, col);
            }
        };
    }

    // ---------------------------------------------------------------- exercise

    public static MainActivity.Builder exercise(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                int today = db.exercise(Days.today());
                int week = 0;
                for (int v : db.exerciseHistory(7)) {
                    week += v;
                }

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "النهاردة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, today + " دقيقة", 30, Ui.GOLD, 700), Ui.margins(c, 0, 5, 0, 4));
                head.addView(Ui.text(c, "الأسبوع: " + week + " من ١٥٠ دقيقة", 13, Ui.MUTED, 600));
                head.addView(Ui.bar(c, Math.min(100, Math.round(week * 100f / 150f)), Ui.GOLD, 7), Ui.margins(c, 0, 10, 0, 14));
                LinearLayout row = Ui.h(c);
                int[] amounts = {10, 20, 30, 45};
                for (int i = 0; i < amounts.length; i++) {
                    final int amount = amounts[i];
                    TextView b = Ui.chipSoft(c, "+" + amount, Ui.GOLD_DARK);
                    b.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().addExercise(Days.today(), amount);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 8), 0);
                    row.addView(b, lp);
                }
                head.addView(row);
                col.addView(head);

                LinearLayout chart = Ui.card(c);
                chart.addView(Ui.text(c, "آخر ١٤ يوم (دقايق)", 12.5f, Ui.MUTED, 600));
                chart.addView(miniChart(c, db.exerciseHistory(14), 70, Ui.GOLD), Ui.margins(c, 0, 12, 0, 0));
                col.addView(chart);

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "المشي نص ساعة يوميًا حاجة كبيرة. سجّل أي حركة: مشي، رياضة، طلوع سلم.",
                        13, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
            }
        };
    }

    // ---------------------------------------------------------------- reading

    public static MainActivity.Builder reading(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                int today = db.reading(Days.today());
                int week = 0;
                for (int v : db.readingHistory(7)) {
                    week += v;
                }

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "قراءة النهاردة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, today + " دقيقة", 30, Ui.GOLD, 700), Ui.margins(c, 0, 5, 0, 4));
                head.addView(Ui.text(c, "الأسبوع: " + week + " دقيقة", 13, Ui.MUTED, 600), Ui.margins(c, 0, 0, 0, 12));
                LinearLayout row = Ui.h(c);
                int[] amounts = {10, 15, 30};
                for (int i = 0; i < amounts.length; i++) {
                    final int amount = amounts[i];
                    TextView b = Ui.chipSoft(c, "+" + amount + " دقيقة", Ui.GOLD_DARK);
                    b.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().addReading(Days.today(), amount);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 8), 0);
                    row.addView(b, lp);
                }
                head.addView(row);
                col.addView(head);

                LinearLayout chart = Ui.card(c);
                chart.addView(Ui.text(c, "آخر ١٤ يوم (دقايق)", 12.5f, Ui.MUTED, 600));
                chart.addView(miniChart(c, db.readingHistory(14), 70, Ui.GOLD), Ui.margins(c, 0, 12, 0, 0));
                col.addView(chart);

                return MainActivity.scroll(a, col);
            }
        };
    }
}
