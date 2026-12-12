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

public final class ScreensQuran {

    private static final int[] JUZ_START = {
            1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
            201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
            402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    };

    private ScreensQuran() {
    }

    static int juzStart(int juz) {
        return JUZ_START[Math.max(0, Math.min(29, juz - 1))];
    }

    static int juzEnd(int juz) {
        return juz >= 30 ? 604 : JUZ_START[juz] - 1;
    }

    public static View root(final MainActivity a) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final Db db = App.get(c).db();
        final String today = Days.today();

        LinearLayout col = Ui.v(c);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(col, c, 0, 8, 0, 26);

        LinearLayout ward = Ui.card(c);
        ward.addView(Ui.text(c, "وردي", 12.5f, Ui.MUTED, 600));
        ward.addView(Ui.text(c, "صفحة " + p.quranPage() + " من ٦٠٤", 22, Ui.INK, 700), Ui.margins(c, 0, 5, 0, 10));
        ward.addView(Ui.bar(c, Math.round(p.quranPage() * 100f / 604f), Ui.GOLD, 7), Ui.margins(c, 0, 0, 0, 10));
        int done = db.wardPage(today);
        ward.addView(Ui.text(c, done > 0 ? "النهاردة: وصلت لصفحة " + done : "لسه ما سجلتش ورد النهاردة",
                13, done > 0 ? Ui.GREEN : Ui.MUTED, 600), Ui.margins(c, 0, 0, 0, 12));
        LinearLayout btns = Ui.h(c);
        TextView mark = Ui.button(c, "خلّصت وردي", true);
        mark.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = Math.min(604, p.quranPage() + p.quranGoal());
                p.setQuranPage(next);
                db.setWard(Days.today(), next);
                db.addMark(next);
                a.refresh();
            }
        });
        TextView goal = Ui.button(c, "الهدف: " + p.quranGoal() + " صفحة", false);
        goal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final EditText input = new EditText(a);
                input.setInputType(InputType.TYPE_CLASS_NUMBER);
                input.setText(String.valueOf(p.quranGoal()));
                new AlertDialog.Builder(a)
                        .setTitle("كام صفحة في الورد؟")
                        .setView(input)
                        .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                try {
                                    p.setQuranGoal(Math.max(1, Math.min(50, Integer.parseInt(input.getText().toString().trim()))));
                                } catch (Exception ignored) {
                                }
                                a.refresh();
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.weight = 1;
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.weight = 1;
        lp2.setMargins(Ui.dp(c, 8), 0, 0, 0);
        btns.addView(mark, lp);
        btns.addView(goal, lp2);
        ward.addView(btns);
        col.addView(ward);

        LinearLayout where = Ui.card(c);
        LinearLayout whereRow = Ui.h(c);
        LinearLayout whereText = Ui.v(c);
        whereText.addView(Ui.text(c, "وقفت فين", 12.5f, Ui.MUTED, 600));
        whereText.addView(Ui.text(c, "صفحة " + p.quranPage(), 17, Ui.INK, 700), Ui.margins(c, 0, 4, 0, 0));
        whereRow.addView(whereText, Ui.weight(1));
        TextView change = Ui.chipSoft(c, "غيّر الصفحة", Ui.GOLD_DARK);
        change.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final EditText input = new EditText(a);
                input.setInputType(InputType.TYPE_CLASS_NUMBER);
                input.setText(String.valueOf(p.quranPage()));
                new AlertDialog.Builder(a)
                        .setTitle("أنا عند صفحة")
                        .setView(input)
                        .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                try {
                                    int page = Integer.parseInt(input.getText().toString().trim());
                                    p.setQuranPage(page);
                                    App.get(c).db().addMark(p.quranPage());
                                } catch (Exception ignored) {
                                }
                                a.refresh();
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
        whereRow.addView(change);
        where.addView(whereRow);
        col.addView(where);

        LinearLayout mushaf = Ui.card(c);
        mushaf.addView(Ui.text(c, "المصحف", 12.5f, Ui.MUTED, 600));
        mushaf.addView(Ui.text(c, "افتح على صفحة " + p.quranPage(), 19, Ui.INK, 700), Ui.margins(c, 0, 5, 0, 12));
        LinearLayout mushafRow = Ui.h(c);
        TextView openMushaf = Ui.button(c, "افتح المصحف", true);
        openMushaf.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // صفحة المصحف بتفتح على طول: الصورة بتتنزّل عند الطلب (صفحة واحدة ~١٥٠ كيلو)
                a.push("المصحف", ScreensMushafEditions.viewer(a, 0));
            }
        });
        TextView readSura = Ui.button(c, "قراءة سورة (نص)", false);
        readSura.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int startPage = App.get(c).prefs().quranPage();
                a.push("نص صفحة " + Quran.arabicNumber(startPage), ScreensText.page(a, startPage));
            }
        });
        TextView suraIndex = Ui.button(c, "فهرس السور", false);
        suraIndex.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("السور", suraList(a));
            }
        });
        mushafRow.addView(readSura);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.weight = 1;
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.weight = 1;
        slp.setMargins(Ui.dp(c, 8), 0, 0, 0);
        mushafRow.addView(openMushaf, mlp);
        mushaf.addView(suraIndex, Ui.margins(c, 0, 8, 0, 0));
        mushaf.addView(mushafRow);
        TextView marksBtn = Ui.button(c, "العلامات المحفوظة", false);
        marksBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("العلامات", ScreensMarks.screen(a));
            }
        });
        mushaf.addView(marksBtn, Ui.margins(c, 0, 8, 0, 0));
        TextView editions = Ui.button(c, "المصاحف والروايات", false);
        editions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("المصاحف", ScreensMushafEditions.screen(a));
            }
        });
        mushaf.addView(editions, Ui.margins(c, 0, 8, 0, 0));
        col.addView(mushaf);

        LinearLayout juzCard = Ui.card(c);
        juzCard.addView(Ui.text(c, "الأجزاء", 12.5f, Ui.MUTED, 600));
        for (int j = 1; j <= 30; j++) {
            final int juz = j;
            LinearLayout row = Ui.h(c);
            row.setClickable(true);
            Ui.pad(row, c, 2, 9, 2, 9);
            row.addView(Ui.text(c, "الجزء " + j, 15, Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, "صفحة " + juzStart(j) + " – " + juzEnd(j), 12.5f, Ui.MUTED, 600));
            if (p.quranPage() >= juzStart(j) && p.quranPage() <= juzEnd(j)) {
                LinearLayout.LayoutParams clp = Ui.wrap();
                clp.setMargins(Ui.dp(c, 8), 0, 0, 0);
                row.addView(Ui.chipSoft(c, "هنا", Ui.GOLD_DARK), clp);
            }
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    a.push("الجزء " + juz, detail(a, juz));
                }
            });
            juzCard.addView(row);
            if (j < 30) {
                juzCard.addView(Ui.divider(c));
            }
        }
        col.addView(juzCard);

        LinearLayout extra = Ui.card(c);
        LinearLayout rowA = Ui.h(c);
        rowA.setClickable(true);
        Ui.pad(rowA, c, 2, 10, 2, 10);
        rowA.addView(Ui.text(c, "أذكار", 15.5f, Ui.INK, 600), Ui.weight(1));
        rowA.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        rowA.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("الأذكار", ScreensAdhkar.root(a));
            }
        });
        extra.addView(rowA);
        extra.addView(Ui.divider(c));
        LinearLayout rowB = Ui.h(c);
        rowB.setClickable(true);
        Ui.pad(rowB, c, 2, 10, 2, 10);
        rowB.addView(Ui.text(c, "سبحة", 15.5f, Ui.INK, 600), Ui.weight(1));
        rowB.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        rowB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("سبحة", tasbih(a));
            }
        });
        extra.addView(rowB);
        extra.addView(Ui.divider(c));
        LinearLayout rowC = Ui.h(c);
        rowC.setClickable(true);
        Ui.pad(rowC, c, 2, 10, 2, 10);
        rowC.addView(Ui.text(c, "بوصلة القبلة", 15.5f, Ui.INK, 600), Ui.weight(1));
        rowC.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        rowC.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("القبلة", ScreensQibla.screen(a));
            }
        });
        extra.addView(rowC);
        extra.addView(Ui.divider(c));
        LinearLayout rowD = Ui.h(c);
        rowD.setClickable(true);
        Ui.pad(rowD, c, 2, 10, 2, 10);
        rowD.addView(Ui.text(c, "التلاوة الصوتية", 15.5f, Ui.INK, 600), Ui.weight(1));
        rowD.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        rowD.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int sura = 1;
                try {
                    Quran.load(c);
                    sura = Quran.suraOf(Quran.pageStartVerse(App.get(c).prefs().quranPage()));
                } catch (Exception ignored) {
                }
                a.push("التلاوة", ScreensAudio.screen(a, sura));
            }
        });
        extra.addView(rowD);
        extra.addView(Ui.divider(c));
        LinearLayout rowE = Ui.h(c);
        rowE.setClickable(true);
        Ui.pad(rowE, c, 2, 10, 2, 10);
        rowE.addView(Ui.text(c, "القرّاء وتحميل المصحف", 15.5f, Ui.INK, 600), Ui.weight(1));
        rowE.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        rowE.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("القرّاء والتحميل", ScreensAudio.library(a));
            }
        });
        extra.addView(rowE);
        extra.addView(Ui.divider(c));
        LinearLayout rowF = Ui.h(c);
        rowF.setClickable(true);
        Ui.pad(rowF, c, 2, 10, 2, 10);
        rowF.addView(Ui.text(c, "المصحف (صفحات)", 15.5f, Ui.INK, 600), Ui.weight(1));
        rowF.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        rowF.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (MushafStore.ready(c, MushafStore.HAFS)) {
                    a.push("المصحف", ScreensMushafEditions.viewer(a, 0));
                } else {
                    a.push("المصاحف", ScreensMushafEditions.screen(a));
                }
            }
        });
        extra.addView(rowF);
        col.addView(extra);

        return MainActivity.scroll(a, col);
    }

    public static MainActivity.Builder detail(final MainActivity a, final int juz) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                Prefs p = App.get(c).prefs();
                int start = juzStart(juz);
                int end = juzEnd(juz);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "الجزء " + juz, 24, Ui.INK, 700));
                head.addView(Ui.text(c, "من صفحة " + start + " لصفحة " + end + " · " + (end - start + 1) + " صفحة",
                        13.5f, Ui.MUTED, 600), Ui.margins(c, 0, 6, 0, 14));
                int page = p.quranPage();
                boolean inside = page >= start && page <= end;
                int progress = 0;
                if (page > end) {
                    progress = 100;
                } else if (inside) {
                    progress = Math.round((page - start + 1) * 100f / (end - start + 1));
                }
                head.addView(Ui.bar(c, progress, Ui.GOLD, 7), Ui.margins(c, 0, 0, 0, 12));
                head.addView(Ui.text(c, progress + "٪ من الجزء", 13, Ui.MUTED, 600));
                col.addView(head);

                LinearLayout actions = Ui.card(c);
                TextView startBtn = Ui.button(c, "ابدأ من أول الجزء (صفحة " + start + ")", true);
                startBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        App.get(c).prefs().setQuranPage(juzStart(juz));
                        App.get(c).db().addMark(juzStart(juz));
                        a.refresh();
                    }
                });
                actions.addView(startBtn, Ui.margins(c, 0, 0, 0, 10));
                TextView doneBtn = Ui.button(c, "خلّصت الجزء (صفحة " + end + ")", false);
                doneBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        App.get(c).prefs().setQuranPage(juzEnd(juz));
                        App.get(c).db().setWard(Days.today(), juzEnd(juz));
                        App.get(c).db().addMark(juzEnd(juz));
                        a.refresh();
                    }
                });
                actions.addView(doneBtn);
                col.addView(actions);

                LinearLayout tips = Ui.card(c);
                tips.addView(Ui.text(c, "الجزء بيتقسم على ٢٠ صفحة تقريبًا. لو خلّصت جزء كامل النهاردة، سجّله من زرار «خلّصت الجزء» وهتلاقي تقدمك اتحدّث في «وقفت فين».",
                        13.5f, Ui.MUTED, 400));
                col.addView(tips);

                return MainActivity.scroll(a, col);
            }
        };
    }

    static String[] ADHKAR = {
            "سبحان الله وبحمده",
            "أستغفر الله وأتوب إليه",
            "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
            "اللهم صلِّ وسلّم على نبينا محمد",
            "سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر",
            "لا حول ولا قوة إلا بالله",
            "حسبي الله ونعم الوكيل"
    };

    public static MainActivity.Builder adhkar(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                final String today = Days.today();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                for (int i = 0; i < ADHKAR.length; i++) {
                    final String key = "dhikr" + i;
                    LinearLayout card = Ui.card(c);
                    card.addView(Ui.text(c, ADHKAR[i], 17, Ui.INK, 600));
                    LinearLayout row = Ui.h(c);
                    TextView count = Ui.text(c, "× " + db.dhikr(today, key), 15, Ui.GOLD_DARK, 700);
                    row.addView(count, Ui.weight(1));
                    TextView add = Ui.chipSoft(c, "سبّح", Ui.GOLD_DARK);
                    add.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int n = App.get(c).db().dhikr(Days.today(), key) + 1;
                            App.get(c).db().setDhikr(Days.today(), key, n);
                            a.refresh();
                        }
                    });
                    row.addView(add);
                    card.addView(row, Ui.margins(c, 0, 12, 0, 0));
                    col.addView(card);
                }
                return MainActivity.scroll(a, col);
    
            }
        };
    }

    public static MainActivity.Builder tasbih(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                final String today = Days.today();
                final String key = "tasbih";
                int count = db.dhikr(today, key);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "النهاردة", 12.5f, Ui.MUTED, 600));
                TextView big = Ui.text(c, String.valueOf(count), 56, Ui.GOLD, 700);
                big.setGravity(Gravity.CENTER);
                card.addView(big, Ui.margins(c, 0, 6, 0, 10));
                card.addView(Ui.bar(c, Math.min(100, count % 33 == 0 && count > 0 ? 100 : (count % 33) * 100 / 33), Ui.GOLD, 7),
                        Ui.margins(c, 0, 0, 0, 14));
                LinearLayout row = Ui.h(c);
                TextView plus = Ui.button(c, "سبّح", true);
                plus.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        App.get(c).db().setDhikr(Days.today(), key, App.get(c).db().dhikr(Days.today(), key) + 1);
                        a.refresh();
                    }
                });
                TextView plusTen = Ui.button(c, "+١٠", false);
                plusTen.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        App.get(c).db().setDhikr(Days.today(), key, App.get(c).db().dhikr(Days.today(), key) + 10);
                        a.refresh();
                    }
                });
                TextView reset = Ui.button(c, "تصفير", false);
                reset.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        App.get(c).db().setDhikr(Days.today(), key, 0);
                        a.refresh();
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.weight = 2;
                LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp2.weight = 1;
                lp2.setMargins(Ui.dp(c, 8), 0, 0, 0);
                LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp3.weight = 1;
                lp3.setMargins(Ui.dp(c, 8), 0, 0, 0);
                row.addView(plus, lp);
                row.addView(plusTen, lp2);
                row.addView(reset, lp3);
                card.addView(row);
                col.addView(card);

                LinearLayout info = Ui.card(c);
                info.addView(Ui.text(c, "مجموع تسبيحك النهاردة: " + db.totalDhikr(today), 14, Ui.MUTED, 600));
                col.addView(info);

                return MainActivity.scroll(a, col);
    
            }
        };
    }

    // ---------------------------------------------------------------- mushaf reader

    /** صفحة المصحف النصية (تجويد + كلمات + تشغيل آية آية). */
    public static MainActivity.Builder reader(final MainActivity a, final int startPage) {
        return ScreensText.page(a, startPage);
    }

    public static MainActivity.Builder suraList(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);
                try {
                    Quran.load(c);
                } catch (Exception e) {
                    col.addView(Ui.text(c, "مش قادر أفتح فهرس السور", 15, Ui.INK, 700));
                    return MainActivity.scroll(a, col);
                }
                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "١١٤ سورة", 12.5f, Ui.MUTED, 600));
                for (int i = 1; i <= Quran.SURAS; i++) {
                    final int sura = i;
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    TextView num = Ui.text(c, Quran.arabicNumber(i), 12.5f, Ui.GOLD_DARK, 700);
                    num.setGravity(Gravity.CENTER);
                    LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(Ui.dp(c, 28), LinearLayout.LayoutParams.WRAP_CONTENT);
                    row.addView(num, nlp);
                    LinearLayout texts = Ui.v(c);
                    texts.addView(Ui.text(c, "سورة " + Quran.suraName(i), 15, Ui.INK, 600));
                    texts.addView(Ui.text(c, Quran.arabicNumber(Quran.suraAyas(i)) + " آية · " + Quran.suraType(i),
                            11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 2, 0, 0));
                    row.addView(texts, Ui.weight(1));
                    row.addView(Ui.text(c, "‹", 15, Ui.GOLD, 600));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int page = Quran.pageOfSura(sura);
                            {
                                a.push("سورة " + Quran.suraName(sura),
                                        ScreensMushafEditions.viewer(a, 0, page));
                            }
                        }
                    });
                    card.addView(row);
                    if (i < Quran.SURAS) {
                        card.addView(Ui.divider(c));
                    }
                }
                col.addView(card);
                return MainActivity.scroll(a, col);
            }
        };
    }
}
