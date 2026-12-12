package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class ScreensWell {

    private ScreensWell() {
    }

    public static View root(final MainActivity a) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final Db db = App.get(c).db();
        final String today = Days.today();

        LinearLayout col = Ui.v(c);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(col, c, 0, 8, 0, 26);

        LinearLayout hub = Ui.card(c);
        hub.addView(Ui.text(c, "عافية", 12.5f, Ui.MUTED, 600));
        String[] hubNames = {"صيام", "وزن", "رياضة", "قراءة"};
        String[] hubValues = {
                db.fastKind(today) >= 0 ? "صايم" : "لسه",
                db.lastWeight() > 0 ? String.format(java.util.Locale.US, "%.1f كجم", db.lastWeight()) : "—",
                db.exercise(today) + " دقيقة",
                db.reading(today) + " دقيقة"
        };
        for (int i = 0; i < hubNames.length; i++) {
            final int index = i;
            LinearLayout row = Ui.h(c);
            row.setClickable(true);
            Ui.pad(row, c, 2, 9, 2, 9);
            row.addView(Ui.text(c, hubNames[i], 15, Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, hubValues[i], 13, Ui.GOLD_DARK, 700));
            TextView arrow = Ui.text(c, "‹", 15, Ui.GOLD, 600);
            LinearLayout.LayoutParams alp = Ui.wrap();
            alp.setMargins(Ui.dp(c, 8), 0, 0, 0);
            row.addView(arrow, alp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (index == 0) {
                        a.push("صيام", ScreensHealth.fast(a));
                    } else if (index == 1) {
                        a.push("الوزن", ScreensHealth.weight(a));
                    } else if (index == 2) {
                        a.push("رياضة", ScreensHealth.exercise(a));
                    } else {
                        a.push("قراءة", ScreensHealth.reading(a));
                    }
                }
            });
            hub.addView(row);
            if (i < hubNames.length - 1) {
                hub.addView(Ui.divider(c));
            }
        }
        col.addView(hub);

        java.util.List<String[]> ws = db.weights(30);
        if (ws.size() >= 2) {
            int[] series = new int[ws.size()];
            for (int i = 0; i < ws.size(); i++) {
                try {
                    series[i] = (int) Math.round(Double.parseDouble(ws.get(i)[1]) * 10);
                } catch (Exception ignored) {
                    series[i] = 0;
                }
            }
            LinearLayout wcard = Ui.card(c);
            wcard.addView(Ui.text(c, "الوزن · آخر " + Quran.arabicNumber(ws.size()) + " قياس",
                    12.5f, Ui.MUTED, 600));
            wcard.addView(Charts.line(c, series, Ui.GREEN, 92), Ui.margins(c, 0, 8, 0, 6));
            wcard.addView(Ui.text(c, "من " + ws.get(ws.size() - 1)[1] + " كجم لـ " + ws.get(0)[1] + " كجم",
                    12, Ui.MUTED, 400));
            col.addView(wcard);
        }

        int[] ex = db.exerciseHistory(14);
        int[] rd = db.readingHistory(14);
        int exSum = 0;
        int rdSum = 0;
        for (int i = 0; i < ex.length; i++) {
            exSum += ex[i];
            rdSum += rd[i];
        }
        if (exSum > 0 || rdSum > 0) {
            LinearLayout act = Ui.card(c);
            act.addView(Ui.text(c, "الرياضة والقراءة · آخر ١٤ يوم", 12.5f, Ui.MUTED, 600));
            act.addView(Ui.text(c, "رياضة (دقايق)", 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 2));
            act.addView(Charts.bars(c, ex, Ui.GOLD, 58));
            act.addView(Ui.text(c, "قراءة (دقايق)", 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 10, 0, 2));
            act.addView(Charts.bars(c, rd, Ui.GREEN, 58));
            col.addView(act);
        }

        LinearLayout streakCard = Ui.card(c);
        LinearLayout row = Ui.h(c);
        LinearLayout texts = Ui.v(c);
        texts.addView(Ui.text(c, "سلسلة الأيام", 12.5f, Ui.MUTED, 600));
        texts.addView(Ui.text(c, "كل يوم تسجّل فيه الخمس صلوات", 12, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
        row.addView(texts, Ui.weight(1));
        row.addView(Ui.text(c, String.valueOf(Stats.streak(db)), 34, Ui.GOLD, 700));
        streakCard.addView(row);
        if (db.inPause(today)) {
            streakCard.addView(Ui.text(c, "النهاردة في إيقاف مؤقت — السلسلة محفوظة زي ما هي", 13, Ui.GREEN, 600),
                    Ui.margins(c, 0, 10, 0, 0));
        }
        col.addView(streakCard);

        LinearLayout pctCard = Ui.card(c);
        pctCard.addView(Ui.text(c, "النسب", 12.5f, Ui.MUTED, 600));
        LinearLayout boxes = Ui.h(c);
        boxes.addView(ScreensPrayer.percentBox(c, "٧ أيام", Stats.percent(db, 7)), Ui.weight(1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.weight = 1;
        lp.setMargins(Ui.dp(c, 12), 0, 0, 0);
        boxes.addView(ScreensPrayer.percentBox(c, "٣٠ يوم", Stats.percent(db, 30)), lp);
        pctCard.addView(boxes, Ui.margins(c, 0, 10, 0, 0));
        col.addView(pctCard);

        LinearLayout logCard = Ui.card(c);
        logCard.addView(Ui.text(c, "آخر ١٤ يوم", 12.5f, Ui.MUTED, 600));
        LinearLayout grid = Ui.v(c);
        for (int week = 0; week < 2; week++) {
            LinearLayout weekRow = Ui.h(c);
            for (int d = 0; d < 7; d++) {
                final String day = Days.add(today, -(week * 7 + (6 - d)));
                LinearLayout cell = Ui.v(c);
                cell.setGravity(Gravity.CENTER);
                int logged = db.loggedCount(day);
                boolean pause = db.inPause(day);
                int color = pause ? 0xFFE9E1D0
                        : logged == 0 ? Ui.LINE
                        : logged <= 2 ? 0xFFF3E4C2
                        : logged <= 4 ? 0xFFE2C98C
                        : Ui.GOLD;
                TextView num = Ui.text(c, String.valueOf(Days.parse(day).get(java.util.Calendar.DAY_OF_MONTH)), 12,
                        logged >= 5 ? 0xFFFFFDF8 : Ui.MUTED, 600);
                num.setGravity(Gravity.CENTER);
                int size = Ui.dp(c, 30);
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(size, size);
                nlp.gravity = Gravity.CENTER;
                num.setLayoutParams(nlp);
                num.setBackground(Ui.shape(color, 999, c));
                num.setClickable(true);
                num.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push(Days.shortDay(day), day(a, day));
                    }
                });
                cell.addView(num);
                cell.addView(Ui.text(c, Days.weekdayName(day).substring(0, 1), 9.5f, Ui.MUTED, 400),
                        Ui.margins(c, 0, 2, 0, 0));
                weekRow.addView(cell, Ui.weight(1));
            }
            grid.addView(weekRow, Ui.margins(c, 0, 6, 0, 0));
        }
        logCard.addView(grid);
        col.addView(logCard);

        LinearLayout pauseCard = Ui.card(c);
        pauseCard.addView(Ui.text(c, "إيقاف مؤقت", 12.5f, Ui.MUTED, 600));
        pauseCard.addView(Ui.text(c, "لو عندك عذر شرعي أو مرض أو سفر، وقّف السلسلة من غير ما تتحرق.",
                13, Ui.MUTED, 400), Ui.margins(c, 0, 5, 0, 12));
        java.util.List<Db.Pause> pauses = db.pauses();
        for (int i = 0; i < pauses.size() && i < 5; i++) {
            final Db.Pause pause = pauses.get(i);
            LinearLayout prow = Ui.h(c);
            Ui.pad(prow, c, 2, 8, 2, 8);
            prow.addView(Ui.text(c, Db.PAUSE_NAMES[pause.reason] + " · " + Days.shortDay(pause.from) + " – " + Days.shortDay(pause.to),
                    13.5f, Ui.INK, 600), Ui.weight(1));
            TextView del = Ui.text(c, "حذف", 12.5f, Ui.RED_SOFT, 600);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    App.get(c).db().deletePause(pause.id);
                    a.refresh();
                }
            });
            prow.addView(del);
            pauseCard.addView(prow);
        }
        TextView addPause = Ui.button(c, "أضف إيقاف مؤقت", false);
        addPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(a)
                        .setTitle("سبب الإيقاف")
                        .setItems(Db.PAUSE_NAMES, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, final int reason) {
                                new AlertDialog.Builder(a)
                                        .setTitle("لكام يوم؟")
                                        .setItems(new String[]{"يوم واحد", "٣ أيام", "٥ أيام", "أسبوع", "أسبوعين", "شهر"},
                                                new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface d2, int which) {
                                                        int[] lens = {1, 3, 5, 7, 14, 30};
                                                        String from = Days.today();
                                                        String to = Days.add(from, lens[which] - 1);
                                                        App.get(c).db().addPause(from, to, reason);
                                                        a.refresh();
                                                    }
                                                })
                                        .show();
                            }
                        })
                        .show();
            }
        });
        pauseCard.addView(addPause, Ui.margins(c, 0, 10, 0, 0));
        col.addView(pauseCard);

        return MainActivity.scroll(a, col);
    }

    public static MainActivity.Builder day(final MainActivity a, final String day) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Db db = App.get(c).db();
                Prefs p = App.get(c).prefs();
                int[] times = Times.forDay(p, day);
                int[] statuses = db.statuses(day);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, Days.weekdayName(day) + " · " + Days.gregorianText(day), 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, Days.hijriText(day), 19, Ui.INK, 700), Ui.margins(c, 0, 4, 0, 0));
                if (db.inPause(day)) {
                    head.addView(Ui.text(c, "يوم إيقاف مؤقت", 13, Ui.GREEN, 600), Ui.margins(c, 0, 8, 0, 0));
                }
                col.addView(head);

                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "الصلوات", 12.5f, Ui.MUTED, 600));
                for (int i = 0; i < 5; i++) {
                    final int prayer = i;
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 2, 8, 2, 8);
                    LinearLayout texts = Ui.v(c);
                    texts.addView(Ui.text(c, PrayerCalc.LOG_NAMES[i], 15.5f, Ui.INK, 600));
                    texts.addView(Ui.text(c, PrayerCalc.format(times[PrayerCalc.LOG[i]]), 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 2, 0, 0));
                    row.addView(texts, Ui.weight(1));
                    TextView chip = Ui.chipSoft(c, Db.STATUS_NAMES[statuses[i]], Ui.statusColor(statuses[i]));
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int current = App.get(c).db().status(day, prayer);
                            int next = current >= 4 ? 0 : current + 1;
                            App.get(c).db().setStatus(day, prayer, next);
                            Widget.refresh(c);
                            a.refresh();
                        }
                    });
                    row.addView(chip);
                    card.addView(row);
                    if (i < 4) {
                        card.addView(Ui.divider(c));
                    }
                }
                col.addView(card);

                LinearLayout hint = Ui.card(c);
                hint.addView(Ui.text(c, "اضغط على الحالة عشان تغيّرها: في وقتها ← جماعة ← متأخرة ← قضاء ← مسح.",
                        13, Ui.MUTED, 400));
                col.addView(hint);

                return MainActivity.scroll(a, col);
            }
        };
    }
}
