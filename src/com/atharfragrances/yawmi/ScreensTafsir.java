package com.atharfragrances.yawmi;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** شاشة التفاسير: تنزيل، تقدّم، مسح، واختيار التفسير الشغّال. */
public final class ScreensTafsir {

    static final int[] IDS = {16, 14, 15, 90, 91};
    /** تقديرات مبنية على قياس فعلي لمتوسط طول النص × 6236 آية. */
    static final String[] HINT = {"~2 ميجا", "~54 ميجا", "~92 ميجا", "~48 ميجا", "~6 ميجا"};

    private ScreensTafsir() {
    }

    static String size(long bytes) {
        if (bytes < 1048576L) {
            return Math.max(1, bytes / 1024L) + " كيلو";
        }
        return (bytes / 1048576L) + " ميجا";
    }

    public static MainActivity.Builder screen(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "التفاسير", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, "نزّل التفسير مرة واحدة واقراه من غير نت",
                        18, Ui.INK, 700), Ui.margins(c, 0, 5, 0, 0));
                head.addView(Ui.text(c, "التنزيل من quran.com API — نفس المصدر اللي التطبيق بيستخدمه. الحجم بيتحسب على مساحة الموبايل.",
                        12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                col.addView(head);

                final TextView runningLine = Ui.text(c, "", 12.5f, Ui.GOLD_DARK, 600);
                final LinearLayout progressBox = Ui.v(c);
                final LinearLayout listBox = Ui.v(c);

                final Runnable update = new Runnable() {
                    @Override
                    public void run() {
                        if (TafsirDownload.running) {
                            runningLine.setText("بيتنزّل: " + ScreensMushaf.tafsirName(TafsirDownload.id)
                                    + " · " + Quran.arabicNumber(TafsirDownload.done) + " من "
                                    + Quran.arabicNumber(TafsirDownload.total));
                            progressBox.removeAllViews();
                            progressBox.addView(Ui.bar(c,
                                    TafsirDownload.total == 0 ? 0 : TafsirDownload.done * 100 / TafsirDownload.total,
                                    Ui.GOLD, 7));
                        } else {
                            runningLine.setText(TafsirDownload.error != null ? TafsirDownload.error : "");
                            progressBox.removeAllViews();
                        }
                    }
                };

                for (int k = 0; k < IDS.length; k++) {
                    final int id = IDS[k];
                    int got = TafsirStore.count(c, id);
                    long bytes = TafsirStore.bytes(c, id);
                    boolean complete = got >= TafsirStore.VERSES;
                    boolean active = p.tafsirId() == id;

                    LinearLayout card = Ui.card(c);
                    LinearLayout titleRow = Ui.h(c);
                    titleRow.addView(Ui.text(c, ScreensMushaf.tafsirName(id), 16, Ui.INK, 700), Ui.weight(1));
                    if (active) {
                        titleRow.addView(Ui.chipSoft(c, "الشغّال", Ui.GOLD_DARK));
                    }
                    card.addView(titleRow);

                    String line;
                    if (complete) {
                        line = "محمّل · " + size(bytes);
                    } else if (got > 0) {
                        line = "متوقف عند " + Quran.arabicNumber(got) + " من ٦٢٣٦ · " + size(bytes);
                    } else {
                        line = "مش محمّل · الحجم التقريبي " + HINT[k];
                    }
                    card.addView(Ui.text(c, line, 13, complete ? Ui.GREEN : Ui.MUTED, 600),
                            Ui.margins(c, 0, 8, 0, 8));
                    card.addView(Ui.bar(c, complete ? 100 : got * 100 / TafsirStore.VERSES,
                            complete ? Ui.GREEN : Ui.GOLD, 6), Ui.margins(c, 0, 0, 0, 10));

                    LinearLayout btns = Ui.h(c);
                    final boolean busy = TafsirDownload.running && TafsirDownload.id == id;
                    TextView main = Ui.button(c, busy ? "وقف" : (got > 0 ? "كمّل التنزيل" : "تحميل"), true);
                    main.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (TafsirDownload.running && TafsirDownload.id == id) {
                                TafsirDownload.stop();
                                a.toast("اتوقف التنزيل");
                            } else if (TafsirDownload.running) {
                                a.toast("فيه تفسير بيتنزّل دلوقتي — استنى أو وقفه الأول");
                            } else {
                                TafsirDownload.start(c, id);
                                a.toast("بدأ التنزيل — بيكمّل لوحده في الخلفية");
                            }
                            a.refresh();
                        }
                    });
                    btns.addView(main, Ui.weight(1));
                    if (got > 0) {
                        btns.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                        TextView del = Ui.button(c, "مسح", false);
                        del.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (TafsirDownload.running && TafsirDownload.id == id) {
                                    TafsirDownload.stop();
                                }
                                TafsirStore.delete(c, id);
                                a.toast("اتمسح التفسير");
                                a.refresh();
                            }
                        });
                        btns.addView(del);
                    }
                    card.addView(btns);

                    LinearLayout pick = Ui.h(c);
                    pick.setClickable(true);
                    Ui.pad(pick, c, 2, 10, 2, 2);
                    pick.addView(Ui.text(c, active ? "شغّال في شيت الكلمة" : "خلّيه التفسير الشغّال",
                            13, active ? Ui.MUTED : Ui.GOLD_DARK, 600), Ui.weight(1));
                    pick.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setTafsirId(id);
                            a.toast("التفسير: " + ScreensMushaf.tafsirName(id));
                            a.refresh();
                        }
                    });
                    card.addView(Ui.divider(c));
                    card.addView(pick);
                    listBox.addView(card);
                }
                col.addView(runningLine);
                col.addView(progressBox);
                col.addView(listBox);

                update.run();
                if (TafsirDownload.running) {
                    poll(col, update);
                }
                return MainActivity.scroll(a, col);
            }
        };
    }

    private static void poll(final View anchor, final Runnable update) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable loop = new Runnable() {
            @Override
            public void run() {
                update.run();
                if (TafsirDownload.running) {
                    handler.postDelayed(this, 900);
                }
            }
        };
        anchor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                handler.removeCallbacks(loop);
                handler.postDelayed(loop, 900);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                handler.removeCallbacks(loop);
            }
        });
    }
}
