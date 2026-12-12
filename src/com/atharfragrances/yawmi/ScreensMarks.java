package com.atharfragrances.yawmi;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** الآيات اللي اتحفظت بعلامة: نروح لها أو نمسحها. */
public final class ScreensMarks {

    private ScreensMarks() {
    }

    public static MainActivity.Builder screen(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                try {
                    Quran.load(c);
                } catch (Exception ignored) {
                    // handled below
                }
                final Db db = App.get(c).db();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                List<int[]> marks = db.ayahMarks();
                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "العلامات", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, Quran.arabicNumber(marks.size()) + " آية محفوظة", 19, Ui.INK, 700),
                        Ui.margins(c, 0, 5, 0, 0));
                head.addView(Ui.text(c, "من شريط أدوات الآية: «حفظ علامة».",
                        12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                col.addView(head);

                if (marks.isEmpty()) {
                    LinearLayout empty = Ui.card(c);
                    empty.addView(Ui.text(c, "مفيش علامات لسه", 15, Ui.INK, 700));
                    empty.addView(Ui.text(c, "افتح المصحف، دوس على رقم الآية، واختار «حفظ علامة».",
                            12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                    col.addView(empty);
                    return MainActivity.scroll(a, col);
                }

                for (int k = 0; k < marks.size(); k++) {
                    final int sura = marks.get(k)[0];
                    final int aya = marks.get(k)[1];
                    String body;
                    try {
                        body = Quran.text(Quran.verseIndex(sura, aya));
                    } catch (Exception e) {
                        body = "";
                    }
                    if (body.length() > 110) {
                        body = body.substring(0, 110) + "…";
                    }
                    LinearLayout card = Ui.card(c);
                    card.addView(Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + Quran.arabicNumber(aya),
                            12.5f, Ui.MUTED, 600));
                    card.addView(Ui.text(c, body, 16, Ui.INK, 400), Ui.margins(c, 0, 6, 0, 10));

                    LinearLayout row = Ui.h(c);
                    TextView open = Ui.button(c, "روح للآية", true);
                    open.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int page;
                            try {
                                page = Quran.pageOf(Quran.verseIndex(sura, aya));
                            } catch (Exception e) {
                                page = App.get(c).prefs().quranPage();
                            }
                            App.get(c).prefs().setQuranPage(page);
                            {
                                a.push("المصحف", ScreensMushafEditions.viewer(a, 0, page));
                            }
                        }
                    });
                    TextView del = Ui.button(c, "امسح", false);
                    del.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().removeAyahMark(sura, aya);
                            a.toast("اتشالت العلامة");
                            a.refresh();
                        }
                    });
                    row.addView(open, Ui.weight(1));
                    row.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                    row.addView(del);
                    card.addView(row);
                    col.addView(card);
                }
                return MainActivity.scroll(a, col);
            }
        };
    }
}
