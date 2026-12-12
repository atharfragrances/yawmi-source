package com.atharfragrances.yawmi;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class ScreensMore {

    private ScreensMore() {
    }

    public static MainActivity.Builder backup(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "نسخة احتياطية", 16, Ui.INK, 700));
                card.addView(Ui.text(c, "الملف بيحتوي على سجل صلواتك، الإيقاف المؤقت، ورد القرآن، الأذكار، وإعدادات المواقيت. بيتحفظ على موبايلك أو أي مكان تختاره.",
                        13.5f, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 16));
                TextView export = Ui.button(c, "صدّر نسخة احتياطية", true);
                export.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Backup.startExport(a);
                    }
                });
                card.addView(export, Ui.margins(c, 0, 0, 0, 10));
                TextView restore = Ui.button(c, "استرجع من ملف", false);
                restore.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Backup.startImport(a);
                    }
                });
                card.addView(restore);
                col.addView(card);

                LinearLayout warn = Ui.card(c);
                warn.addView(Ui.text(c, "خد بالك", 13.5f, Ui.RED_SOFT, 700));
                warn.addView(Ui.text(c, "الاسترجاع بيمسح البيانات الحالية ويحل مكانها اللي في الملف.", 13, Ui.MUTED, 400),
                        Ui.margins(c, 0, 6, 0, 0));
                col.addView(warn);

                return MainActivity.scroll(a, col);
    
            }
        };
    }

    public static MainActivity.Builder about(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout card = Ui.card(c);
                card.addView(Ui.text(c, "يومي", 26, Ui.GOLD, 700));
                card.addView(Ui.text(c, "يومك في شاشة واحدة: المواقيت، الأذان، الصلوات، ورد القرآن، والأذكار.",
                        14, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 0));
                col.addView(card);

                LinearLayout facts = Ui.card(c);
                String[][] rows = {
                        {"الإصدار", "40.0"},
                        {"بياناتك", "كلها على موبايلك، مفيش حساب ومفيش تتبع"},
                        {"الإنترنت", "للتلاوة الاختيارية بس، وباقي التطبيق بيشتغل من غيره"},
                        {"المواقيت", "محسوبة على الجهاز بدون نت"},
                        {"الأذان", "٣ تسجيلات أذان ملك عام (CC0) من Wikimedia Commons"},
                        {"التاريخ الهجري", "تقويم أم القرى"},
                        {"الخط", "Cairo (SIL Open Font License)"},
                {"نص المصحف", "مشروع تنزيل — tanzil.net (نص عثماني بدون أي تعديل)"},
                {"خط المصحف", "Amiri Quran (SIL Open Font License)"},
                {"التلاوات", "MP3Quran.net و Way2Quran — كل تسجيل مكتوب جنبه مصدره"},
                {"معاني الكلمات", "الموسوعة القرأنية quranpedia.net"},
                {"الإعراب", "إعراب القرأن لابن النحاس"},
                {"التحليل الصرفي", "Quranic Arabic Corpus — corpus.quran.com (GPL)"},
                {"الأذكار", "حصن المسلم — سعيد بن علي بن وهف القحطاني، المصدر: IslamHouse.com، بدون تعديل"},
                {"التفسير", "quran.com API — بيتحمّل وقت الاستخدام، ومحتاج نت"},
                {"الإعراب", "Quranic Arabic Corpus — corpus.quran.com (بيانات بترخيص GPL)"}
                };
                for (int i = 0; i < rows.length; i++) {
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    row.addView(Ui.text(c, rows[i][0], 14, Ui.MUTED, 600), Ui.weight(1));
                    row.addView(Ui.text(c, rows[i][1], 13, Ui.INK, 600));
                    facts.addView(row);
                    if (i < rows.length - 1) {
                        facts.addView(Ui.divider(c));
                    }
                }
                col.addView(facts);

                LinearLayout sources = Ui.card(c);
        sources.addView(Ui.text(c, "المصادر", 13.5f, Ui.INK, 700));
        sources.addView(Ui.text(c, "نص القرآن الكريم من مشروع تنزيل (tanzil.net) وبيستخدم زي ما هو من غير أي تغيير، وبيانات الصفحات والأجزاء من نفس المشروع بترخيص CC BY 3.0. الأذكار من حصن المسلم للشيخ سعيد بن علي بن وهف القحطاني، المصدر: IslamHouse.com، بدون تعديل. ترخيص الخطوط في مجلد assets.",
                12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
        col.addView(sources);


        LinearLayout more = Ui.card(c);
        more.addView(Ui.text(c, "التنبيهات والتحدي", 13.5f, Ui.INK, 700));
        more.addView(Ui.text(c, "تحدي الصورة، تذكير أذكار الصباح والمساء، ومشاركة التطبيق.",
                12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 10));
        TextView openExtra = Ui.button(c, "افتح الإعدادات", false);
        openExtra.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("التنبيهات والتحدي", ScreensExtra.settings(a));
            }
        });
        more.addView(openExtra);
        TextView share = Ui.button(c, "شارك التطبيق", false);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ScreensExtra.share(c);
            }
        });
        more.addView(share, Ui.margins(c, 0, 8, 0, 0));
        col.addView(more);

        LinearLayout reciters = Ui.card(c);
        reciters.addView(Ui.text(c, "التلاوات ومصادرها", 13.5f, Ui.INK, 700));
        reciters.addView(Ui.text(c, "مفيش أي تسجيل قرآن جوه التطبيق. كل التسجيلات بتتبث أو بتتنزّل من مصدرها وقت الاستخدام.",
                12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 8));
        try {
            Reciters.load(c);
            for (int i = 0; i < Reciters.count(); i++) {
                Reciters.Item item = Reciters.get(i);
                LinearLayout row = Ui.v(c);
                Ui.pad(row, c, 2, 7, 2, 7);
                row.addView(Ui.text(c, item.name + " · " + item.rewaya, 13, Ui.INK, 600));
                String sub = item.source + (" · تحميل وأوفلاين");
                row.addView(Ui.text(c, sub, 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
                reciters.addView(row);
                if (i < Reciters.count() - 1) {
                    reciters.addView(Ui.divider(c));
                }
            }
        } catch (Exception e) {
            reciters.addView(Ui.text(c, "تعذّر تحميل جدول القرّاء", 12.5f, Ui.RED_SOFT, 600),
                    Ui.margins(c, 0, 6, 0, 0));
        }
        col.addView(reciters);

        LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "المواقيت والمصحف والأذكار أوفلاين تمامًا. التلاوة الصوتية اختيارية وبتشتغل بالإنترنت، وتقدر تنزّل السور اللي عايزها وتسمعها بعدين من غير نت. مفيش إعلانات، مفيش حساب، ومفيش تتبع.",
                        13.5f, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
    
            }
        };
    }
}
