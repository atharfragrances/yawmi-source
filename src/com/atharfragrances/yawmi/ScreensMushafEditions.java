package com.atharfragrances.yawmi;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** المصاحف التلاتة: كلهم محفوظين جوّه التطبيق، بتفتح فوراً وأوفلاين. */
public final class ScreensMushafEditions {

    private ScreensMushafEditions() {
    }

    /** اختيار الرواية. */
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
                head.addView(Ui.text(c, "المصاحف", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, "تلات مصاحف كاملة جوّه التطبيق", 19, Ui.INK, 700),
                        Ui.margins(c, 0, 5, 0, 0));
                head.addView(Ui.text(c, "صفحات المصحف المطبوع نفسها، محفوظة على الجهاز من غير أي تنزيل — بتفتح فوراً وأوفلاين.",
                        12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                col.addView(head);

                for (int k = 0; k < MushafAssets.NAMES.length; k++) {
                    final int which = k;
                    int lastPage = which == 0 ? p.hafsPage() : (which == 1 ? p.warshPage() : p.douriPage());
                    LinearLayout card = Ui.card(c);
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 8, 2, 8);
                    LinearLayout txt = Ui.v(c);
                    txt.addView(Ui.text(c, MushafAssets.NAMES[k], 16, Ui.INK, 700));
                    txt.addView(Ui.text(c, "٦٠٤ صفحة · آخر صفحة وقفت عندها: "
                            + Quran.arabicNumber(lastPage), 12, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 0));
                    row.addView(txt, Ui.weight(1));
                    row.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.push(MushafAssets.SHORT[which], viewer(a, which));
                        }
                    });
                    card.addView(row);
                    col.addView(card);
                }

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "عايز تجويد ملوّن أو معاني الكلمات؟ افتح «نص الصفحة» من جوه المصحف.",
                        12.5f, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
            }
        };
    }

    public static MainActivity.Builder viewer(final MainActivity a, final int which) {
        return viewer(a, which, 0);
    }

    /** عارض الصفحات: دوسة على يمين الصفحة = اللي بعدها، وعلى الشمال = اللي قبلها. */
    public static MainActivity.Builder viewer(final MainActivity a, final int which, final int startPage) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                final int start = startPage > 0 ? Math.max(1, Math.min(604, startPage))
                        : Math.max(1, Math.min(604, which == 1 ? p.warshPage()
                        : (which == 2 ? p.douriPage() : p.hafsPage())));

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 0, 0, 0);

                final WebView web = new WebView(c);
                web.setBackgroundColor(App.get(c).prefs().darkMode() ? 0xFF14120E : 0xFFFBF6EC);
                WebSettings s = web.getSettings();
                s.setJavaScriptEnabled(false);
                s.setAllowFileAccess(true);
                s.setAllowContentAccess(true);
                s.setBuiltInZoomControls(false);
                s.setDisplayZoomControls(false);
                s.setSupportZoom(false);
                s.setTextZoom(100);

                final int[] page = {start};
                final TextView counter = Ui.text(c, Quran.arabicNumber(start) + " / ٦٠٤", 12, Ui.MUTED, 600);
                counter.setGravity(Gravity.CENTER);

                final Runnable show = new Runnable() {
                    @Override
                    public void run() {
                        web.loadDataWithBaseURL("file:///android_asset/",
                                MushafAssets.html(c, which, page[0]), "text/html", "UTF-8", null);
                        counter.setText(Quran.arabicNumber(page[0]) + " / ٦٠٤");
                    }
                };

                LinearLayout.LayoutParams webLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0);
                webLp.weight = 1;
                col.addView(web, webLp);
                col.addView(counter, Ui.margins(c, 0, 4, 0, 4));

                final Runnable go = new Runnable() {
                    @Override
                    public void run() {
                        if (which == 1) {
                            p.setWarshPage(page[0]);
                        } else if (which == 2) {
                            p.setDouriPage(page[0]);
                        } else {
                            p.setHafsPage(page[0]);
                        }
                        show.run();
                    }
                };
                final Runnable next = new Runnable() {
                    @Override
                    public void run() {
                        if (page[0] < 604) {
                            page[0]++;
                            go.run();
                        }
                    }
                };
                final Runnable prev = new Runnable() {
                    @Override
                    public void run() {
                        if (page[0] > 1) {
                            page[0]--;
                            go.run();
                        }
                    }
                };

                web.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, android.view.MotionEvent e) {
                        if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                            v.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                            if (e.getX() < v.getWidth() / 2f) {
                                next.run();
                            } else {
                                prev.run();
                            }
                        }
                        return true;
                    }
                });
                // منع إيماءة الرجوع في النظام من سرقة السحب الأفقي على حواف الشاشة
                web.post(new Runnable() {
                    @Override
                    public void run() {
                        if (android.os.Build.VERSION.SDK_INT >= 29 && web.getWidth() > 0) {
                            try {
                                java.util.List<android.graphics.Rect> zones =
                                        new java.util.ArrayList<android.graphics.Rect>();
                                zones.add(new android.graphics.Rect(0, 0, web.getWidth(), web.getHeight()));
                                web.setSystemGestureExclusionRects(zones);
                            } catch (Exception ignored) {
                                // الأجهزة القديمة بتحتفظ بإيماءة النظام
                            }
                        }
                    }
                });

                LinearLayout navRow = Ui.h(c);
                TextView prevBtn = Ui.button(c, "الصفحة اللي فاتت", false);
                prevBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        prev.run();
                    }
                });
                TextView nextBtn = Ui.button(c, "الصفحة اللي جاية", false);
                nextBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        next.run();
                    }
                });
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                plp.weight = 1;
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                nlp.weight = 1;
                nlp.setMargins(Ui.dp(c, 8), 0, 0, 0);
                navRow.addView(prevBtn, plp);
                navRow.addView(nextBtn, nlp);
                col.addView(navRow, Ui.margins(c, 10, 0, 10, 0));

                final TextView textPage = Ui.button(c, "نص الصفحة · تجويد وكلمات وتشغيل", true);
                textPage.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("نص صفحة " + Quran.arabicNumber(page[0]), ScreensText.page(a, page[0]));
                    }
                });
                col.addView(textPage, Ui.margins(c, 10, 6, 10, 10));

                show.run();
                return col;
            }
        };
    }
}
