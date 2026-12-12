package com.atharfragrances.yawmi;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * «المصادر والتراخيص» — كل نص أو صورة أو خط جوّه التطبيق، ومصدره، وترخيصه.
 * الشاشة دي مطلوبة في الترخيص نفسه (GPL و OFL بيطلبوا نسبة واضحة).
 */
public final class ScreensLicenses {

    private ScreensLicenses() {
    }

    private static final String[][] ROWS = {
            {"نص المصحف الشريف", "مشروع تنزيل — tanzil.net", "نص عثماني، يُستخدم من غير تعديل"},
            {"صفحات المصحف (حفص · ورش · الدوري)", "الموسوعة القرآنية — quranpedia.net", "توزيع مع نسبة العمل للمصدر"},
            {"التفسير الميسر", "مجمع الملك فهد لطباعة المصحف الشريف", "نص متاح للتوزيع المجاني مع نسبة العمل للمجمع"},
            {"السراج في بيان غريب القرآن", "محمد بن عبد العزيز الخضيري", "منشور للتوزيع مع نسبة العمل لصاحبه (quranpedia)"},
            {"إعراب القرآن", "ابن النحاس (ت ٦٩٨ هـ)", "كتاب تراثي"},
            {"Quranic Treebank (إعراب كل كلمة)", "NoorBayan — github.com/NoorBayan/Quranic", "رخصة MIT"},
            {"Quranic Arabic Corpus (الصرف والجذور)", "د. قيس الدكس — corpus.quran.com", "رخصة GNU GPL — نسبة العمل إلى corpus.quran.com مطلوبة"},
            {"خط Cairo", "SIL / Google Fonts", "SIL Open Font License 1.1"},
            {"خط Amiri Quran", "Khaled Hosny", "SIL Open Font License 1.1"},
            {"تسجيلات الأذان (٣)", "Wikimedia Commons", "CC0 — ملك عام"},
            {"التلاوات", "everyayah.com", "تُبث وقت الطلب من غير تخزين دائم"},
            {"تقويم أم القرى", "أم القرى — مكة المكرمة", "جداول معروفة للاستخدام العام"},
    };

    public static MainActivity.Builder screen(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout intro = Ui.card(c);
                intro.addView(Ui.text(c, "المصادر والتراخيص", 18, Ui.INK, 700));
                intro.addView(Ui.text(c, "كل نص وصورة وخط في التطبيق، من فين، وبأي ترخيص. "
                        + "مفيش أي مادة بترخيص غير واضح جوّه التطبيق.", 13, Ui.MUTED, 400),
                        Ui.margins(c, 0, 8, 0, 0));
                col.addView(intro);

                for (int i = 0; i < ROWS.length; i++) {
                    LinearLayout card = Ui.card(c);
                    card.addView(Ui.text(c, ROWS[i][0], 15, Ui.INK, 700));
                    card.addView(Ui.text(c, ROWS[i][1], 12, Ui.GOLD_DARK, 600), Ui.margins(c, 0, 4, 0, 0));
                    card.addView(Ui.text(c, ROWS[i][2], 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 0));
                    col.addView(card);
                }

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "الكتب اللي متضمّنتش", 13.5f, Ui.INK, 700));
                note.addView(Ui.text(c, "أسباب النزول (خالد عبد الرحمن العك) · البلاغة (محيي الدين درويش) · "
                                + "المتشابهات اللفظية · الترجمة الإنجليزية Noor International — "
                                + "مفيش نسخة نصية منها بترخيص واضح يسمح بالتضمين، فمفيش أي جزء منها في التطبيق.",
                        12, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                col.addView(note);

                TextView back = Ui.button(c, "رجوع", false);
                back.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.pop();
                    }
                });
                LinearLayout wrap = Ui.card(c);
                wrap.addView(back);
                col.addView(wrap);

                return MainActivity.scroll(a, col);
            }
        };
    }
}
