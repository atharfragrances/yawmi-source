package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;

/**
 * صفحة نصية موازية لصفحات المصحف المصوّرة.
 *
 * ليه صفحة تانية؟ صفحات المصحف في التطبيق صور SVG من المصحف المطبوع، والكلمة فيها
 * مش عنصر منفصل (مسارات رسم)، فمينفعش ندوس على كلمة واحدة أو نلوّن حرف بحرف.
 * الصفحة دي بتعرض نفس الآيات نصاً (نفس ترتيب فهرس المصحف، والصفحة ٦٠٤ زي المصحف)،
 * وعليها: تلوين التجويد، ودوسة الكلمة (معنى + إعراب + صرف)، وتشغيل آية آية.
 */
public final class ScreensText {

    private ScreensText() {
    }

    private static String ar(int n) {
        return Quran.arabicNumber(n);
    }

    // ---------------------------------------------------------------- الكلمة

    /** شيت الكلمة: معناها من كتب غريب القرآن، وإعرابها وصرفها. */
    static void showWord(final MainActivity a, final int sura, final int aya, final int n) {
        final Context c = a;
        QuranWords.Word w = null;
        QuranWords.Word[] all = QuranWords.words(sura, aya);
        for (int i = 0; i < all.length; i++) {
            if (all[i].n == n) {
                w = all[i];
                break;
            }
        }
        if (w == null) {
            a.toast("مفيش بيانات للكلمة دي");
            return;
        }
        String form = w.form;
        String meaning = QuranWords.meaning(sura, aya, form);
        String e3rab = QuranWords.e3rab(sura, aya);

        StringBuilder sarf = new StringBuilder();
        if (w.root.length() > 0) {
            sarf.append("الجذر: ").append(w.root).append('\n');
        }
        if (w.pos.length() > 0) {
            sarf.append("نوع الكلمة: ").append(w.pos).append('\n');
        }
        if (w.lemma.length() > 0) {
            sarf.append("أصل الكلمة: ").append(w.lemma).append('\n');
        }
        if (w.infl.length() > 0) {
            sarf.append("الحالة: ").append(w.infl).append('\n');
        }
        if (w.descr.length() > 0) {
            sarf.append('\n').append(w.descr);
        }
        if (w.tr.length() > 0) {
            sarf.append("\n\nبالإنجليزية: ").append(w.tr);
        }

        LinearLayout outer = Ui.v(c);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(outer, c, 12, 12, 12, 12);
        LinearLayout box = Ui.v(c);
        box.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 20, c));
        Ui.pad(box, c, 18, 16, 18, 14);

        TextView head = Ui.text(c, form, 24, Ui.INK, 700);
        head.setTypeface(App.get(c).quran());
        box.addView(head);
        box.addView(Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + ar(aya)
                + " · كلمة " + ar(n), 12, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 12));

        final TextView bodyText = Ui.text(c, "", 15, Ui.INK, 400);
        bodyText.setLineSpacing(Ui.dp(c, 5), 1.15f);
        final ScrollView sc = new ScrollView(c);
        sc.addView(bodyText);
        box.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 250)));

        String e3rabText = e3rab.length() > 0
                ? e3rab + "\n\n— إعراب القرآن لابن النحاس (الآية كاملة)"
                : "مفيش إعراب مسجّل للآية دي.";
        if (w.infl.length() > 0) {
            e3rabText = "إعراب الكلمة: " + w.infl + "\n" + w.descr + "\n\n" + e3rabText;
        }
        final String[] bodies = {
                meaning.length() > 0 ? meaning : "مفيش معنى مسجّل للكلمة دي في كتب غريب القرآن.",
                e3rabText,
                sarf.length() > 0 ? sarf.toString().trim() : "مفيش تحليل صرفي للكلمة دي."
        };
        bodyText.setText(bodies[0]);

        LinearLayout tabs = Ui.h(c);
        final String[] names = {"المعنى", "الإعراب", "الصرف"};
        final TextView[] chips = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            final TextView chip = Ui.chipSoft(c, names[i], i == 0 ? 0xFFFFFDF8 : Ui.INK);
            if (i == 0) {
                chip.setBackground(Ui.shape(Ui.GOLD, 999, c));
            }
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    bodyText.setText(bodies[index]);
                    sc.scrollTo(0, 0);
                    for (int k = 0; k < chips.length; k++) {
                        boolean on = k == index;
                        chips[k].setTextColor(on ? 0xFFFFFDF8 : Ui.INK);
                        chips[k].setBackground(Ui.shape(on ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                    }
                }
            });
            chips[i] = chip;
            LinearLayout.LayoutParams clp = Ui.wrap();
            clp.setMargins(0, 0, Ui.dp(c, 6), 0);
            tabs.addView(chip, clp);
        }
        box.addView(tabs, Ui.margins(c, 0, 10, 0, 8));
        box.addView(Ui.text(c, "المعنى: كتب غريب القرآن · الإعراب: إعراب القرآن لابن النحاس · الصرف: Quranic Arabic Corpus — كلها من الموسوعة القرآنية",
                10.5f, Ui.MUTED, 400));

        outer.addView(box);
        new AlertDialog.Builder(a).setView(outer).setPositiveButton("تمام", null).show();
    }

    // ---------------------------------------------------------------- الآية

    static void ayahMenu(final MainActivity a, final int sura, final int aya) {
        final Context c = a;
        final boolean marked = App.get(c).db().hasAyahMark(sura, aya);
        final String[] items = {"شغّل الآية من هنا", "تفسير الآية", "نسخ نص الآية", "مشاركة",
                marked ? "شيل العلامة" : "حفظ علامة", "اختار الشيخ"};
        new AlertDialog.Builder(a)
                .setTitle("سورة " + Quran.suraName(sura) + " · آية " + ar(aya))
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            Prefs p = App.get(c).prefs();
                            VersePlayer.start(c, p.verseReciter(), sura, aya, aya, p.verseRepeat(),
                                    p.verseSpeed() / 100f);
                        } else if (which == 1) {
                            ScreensMushaf.tafsir(a, sura, aya);
                        } else if (which == 2 || which == 3) {
                            String text = Quran.text(Quran.verseIndex(sura, aya))
                                    + "\n﴿سورة " + Quran.suraName(sura) + " · آية " + ar(aya) + "﴾ — تطبيق يومي";
                            if (which == 2) {
                                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                                if (cm != null) {
                                    cm.setPrimaryClip(ClipData.newPlainText("ayah", text));
                                }
                                a.toast("اتنسخ نص الآية");
                            } else {
                                Intent share = new Intent(Intent.ACTION_SEND);
                                share.setType("text/plain");
                                share.putExtra(Intent.EXTRA_TEXT, text);
                                c.startActivity(Intent.createChooser(share, "شارك الآية"));
                            }
                        } else if (which == 4) {
                            if (App.get(c).db().hasAyahMark(sura, aya)) {
                                App.get(c).db().removeAyahMark(sura, aya);
                                a.toast("اتشالت العلامة");
                            } else {
                                App.get(c).db().addAyahMark(sura, aya);
                                a.toast("اتحفظت العلامة");
                            }
                        } else {
                            showReciter(a, new Runnable() {
                                @Override
                                public void run() {
                                    a.refresh();
                                }
                            });
                        }
                    }
                }).show();
    }

    /** اختيار قارئ التشغيل آية آية (everyayah.com). */
    static void showReciter(final MainActivity a, final Runnable after) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final String[] names = new String[VersePlayer.RECITERS.length];
        int current = VersePlayer.indexOf(p.verseReciter());
        for (int i = 0; i < names.length; i++) {
            VersePlayer.Reciter r = VersePlayer.RECITERS[i];
            names[i] = r.name + " · " + r.rewaya + (i == current ? "  ✓" : "");
        }
        new AlertDialog.Builder(a).setTitle("قارئ التشغيل آية آية")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        p.setVerseReciter(VersePlayer.RECITERS[which].folder);
                        VersePlayer.stop(c);
                        if (after != null) {
                            after.run();
                        }
                    }
                }).show();
    }

    /** شرح قواعد التجويد وألوانها. */
    static View guide(final MainActivity a) {
        final Context c = a;
        LinearLayout col = Ui.v(c);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(col, c, 0, 8, 0, 26);

        LinearLayout head = Ui.card(c);
        head.addView(Ui.text(c, "قواعد التجويد", 22, Ui.INK, 700));
        head.addView(Ui.text(c, "كل لون معناه قاعدة. دوس على القاعدة تقرا شرحها.",
                13, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
        col.addView(head);

        LinearLayout list = Ui.card(c);
        for (int i = 0; i < Tajweed.ruleCount(); i++) {
            final Tajweed.Rule r = Tajweed.rule(i);
            LinearLayout row = Ui.h(c);
            row.setClickable(true);
            Ui.pad(row, c, 2, 10, 2, 10);
            View dot = new View(c);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(c, 12), Ui.dp(c, 12));
            dlp.setMargins(0, 0, Ui.dp(c, 10), 0);
            dot.setBackground(Ui.shape(r.colorInt, 999, c));
            row.addView(dot, dlp);
            row.addView(Ui.text(c, r.ar, 15, Ui.INK, 600), Ui.weight(1));
            row.addView(Ui.text(c, "‹", 15, Ui.GOLD, 600));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ScreensExtra.info(c, r.ar, r.desc + "\n\n" + r.en);
                }
            });
            list.addView(row);
            if (i < Tajweed.ruleCount() - 1) {
                list.addView(Ui.divider(c));
            }
        }
        col.addView(list);

        LinearLayout src = Ui.card(c);
        src.addView(Ui.text(c, "المصدر", 12.5f, Ui.MUTED, 600));
        src.addView(Ui.text(c, "التلوين محسوب مسبقاً لكل آية (١١٣٬٦١١ موضع) من مشروع Quran Tajweed Engine (رخصة MIT)، "
                + "والقواعد وألوانها وشرحها من نفس المشروع.", 12, Ui.MUTED, 400),
                Ui.margins(c, 0, 6, 0, 0));
        col.addView(src);

        return MainActivity.scroll(a, col);
    }

    // ---------------------------------------------------------------- الصفحة

    public static MainActivity.Builder page(final MainActivity a, final int startPage) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                final int page = Math.max(1, Math.min(Quran.PAGES, startPage));

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 6, 0, 24);

                try {
                    Quran.load(c);
                    Tajweed.load(c);
                } catch (Exception e) {
                    LinearLayout bad = Ui.card(c);
                    bad.addView(Ui.text(c, "مش قادر أفتح نص المصحف", 15, Ui.RED_SOFT, 700));
                    bad.addView(Ui.text(c, String.valueOf(e.getMessage()), 12.5f, Ui.MUTED, 400),
                            Ui.margins(c, 0, 6, 0, 0));
                    col.addView(bad);
                    return MainActivity.scroll(a, col);
                }

                p.setQuranPage(page);
                final int from = Quran.pageStartVerse(page);
                final int to = Quran.pageEndVerse(page);
                final int pageSura = Quran.suraOf(from);

                if (!QuranWords.ready()) {
                    QuranWords.openAsync(c, new Runnable() {
                        @Override
                        public void run() {
                            a.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    a.refresh();
                                }
                            });
                        }
                    });
                }

                // ---- الشريط العلوي: علامة · الجزء · الفهرس · بحث · السورة · رقم الصفحة
                LinearLayout head = Ui.card(c);
                LinearLayout topRow = Ui.h(c);

                TextView mark = Ui.text(c, "⚑", 18, Ui.GOLD_DARK, 700);
                mark.setGravity(Gravity.CENTER);
                Ui.pad(mark, c, 8, 2, 8, 2);
                mark.setClickable(true);
                mark.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("العلامات", ScreensMarks.screen(a));
                    }
                });
                topRow.addView(mark);

                topRow.addView(Ui.text(c, "الجزء " + ar(Quran.juzOf(from)), 12, Ui.MUTED, 600),
                        Ui.margins(c, 4, 0, 6, 0));

                TextView indexBtn = Ui.text(c, "▦", 17, Ui.GOLD_DARK, 700);
                indexBtn.setGravity(Gravity.CENTER);
                Ui.pad(indexBtn, c, 8, 2, 8, 2);
                indexBtn.setClickable(true);
                indexBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("فهرس السور", ScreensQuran.suraList(a));
                    }
                });
                topRow.addView(indexBtn);

                TextView searchBtn = Ui.text(c, "⌕", 19, Ui.GOLD_DARK, 700);
                searchBtn.setGravity(Gravity.CENTER);
                Ui.pad(searchBtn, c, 8, 2, 8, 2);
                searchBtn.setClickable(true);
                searchBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        search(a);
                    }
                });
                topRow.addView(searchBtn);

                TextView suraTitle = Ui.text(c, "سورة " + Quran.suraName(pageSura), 13.5f, Ui.INK, 700);
                LinearLayout.LayoutParams stlp = Ui.weight(1);
                stlp.setMargins(Ui.dp(c, 6), 0, Ui.dp(c, 6), 0);
                topRow.addView(suraTitle, stlp);

                TextView pageChip = Ui.chipSoft(c, "صفحة " + ar(page), Ui.GOLD_DARK);
                topRow.addView(pageChip);
                head.addView(topRow);

                LinearLayout tools = Ui.h(c);
                final TextView tajweedChip = Ui.chipSoft(c, p.tajweed() ? "التجويد: ملوّن" : "التجويد: مقفول",
                        p.tajweed() ? 0xFFFFFDF8 : Ui.INK);
                tajweedChip.setBackground(Ui.shape(p.tajweed() ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                tajweedChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setTajweed(!p.tajweed());
                        a.refresh();
                    }
                });
                tools.addView(tajweedChip);
                TextView guideChip = Ui.chipSoft(c, "شرح القواعد", Ui.GOLD_DARK);
                guideChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("قواعد التجويد", new MainActivity.Builder() {
                            @Override
                            public View build() {
                                return guide(a);
                            }
                        });
                    }
                });
                LinearLayout.LayoutParams glp = Ui.wrap();
                glp.setMargins(Ui.dp(c, 6), 0, 0, 0);
                tools.addView(guideChip, glp);
                head.addView(tools, Ui.margins(c, 0, 10, 0, 0));
                head.addView(Ui.text(c, QuranWords.ready()
                                ? "دوسة قصيرة على الكلمة = المعنى · الإعراب · الصرف. دوسة طويلة = أدوات الآية والتفسير."
                                : "بنجهّز بيانات الكلمات مرة واحدة…",
                        11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 10, 0, 0));
                col.addView(head);

                // ---- النص
                LinearLayout body = Ui.card(c);
                body.setBackground(Ui.shape(Ui.PAPER, 18, c));
                final HashMap<String, TextView> ayahViews = new HashMap<String, TextView>();
                int lastSura = -1;
                final Typeface quranFont = App.get(c).quran();
                for (int v = from; v < to; v++) {
                    final int verseSura = Quran.suraOf(v);
                    final int ayah = Quran.ayahOf(v);
                    if (verseSura != lastSura) {
                        lastSura = verseSura;
                        if (verseSura != 1 && verseSura != 9) {
                            TextView basmala = Ui.text(c, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 19, Ui.GOLD_DARK, 400);
                            basmala.setTypeface(quranFont);
                            basmala.setGravity(Gravity.CENTER);
                            body.addView(basmala, Ui.margins(c, 0, 6, 0, 10));
                        }
                        if (ayah == 1) {
                            TextView title = Ui.text(c, "سورة " + Quran.suraName(verseSura), 17, Ui.GOLD, 700);
                            title.setGravity(Gravity.CENTER);
                            body.addView(title, Ui.margins(c, 0, 4, 0, 10));
                        }
                    }

                    final String verseText = Tajweed.text(v);
                    SpannableStringBuilder sb = new SpannableStringBuilder(verseText);
                    if (p.tajweed()) {
                        int[] spans = Tajweed.spans(v);
                        for (int i = 0; i + 2 < spans.length; i += 3) {
                            Tajweed.Rule rule = Tajweed.rule(spans[i + 2]);
                            if (rule == null) {
                                continue;
                            }
                            int st = Math.max(0, Math.min(sb.length(), spans[i]));
                            int en = Math.max(st, Math.min(sb.length(), spans[i + 1]));
                            if (en > st) {
                                sb.setSpan(new ForegroundColorSpan(rule.colorInt), st, en,
                                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }
                        }
                    }
                    // الكلمات: كل كلمة دوسة لوحدها
                    final QuranWords.Word[] words = QuranWords.words(verseSura, ayah);
                    for (int i = 0; i < words.length; i++) {
                        final QuranWords.Word w = words[i];
                        if (w.start < 0 || w.end <= w.start || w.end > sb.length()) {
                            continue;
                        }
                        sb.setSpan(new WordSheet.WordSpan(verseSura, ayah, w.n), w.start, w.end,
                                SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    // رقم الآية: قائمة الآية
                    int markerStart = sb.length();
                    sb.append(" ﴿").append(ar(ayah)).append("﴾");
                    sb.setSpan(new ClickableSpan() {
                        @Override
                        public void onClick(View widget) {
                            ayahMenu(a, verseSura, ayah);
                        }

                        @Override
                        public void updateDrawState(TextPaint ds) {
                            ds.setUnderlineText(false);
                            ds.setColor(Ui.GOLD);
                        }
                    }, markerStart, sb.length(), SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);

                    final TextView line = Ui.text(c, "", 21, Ui.INK, 400);
                    line.setText(sb);
                    line.setTypeface(quranFont);
                    line.setLineSpacing(Ui.dp(c, 12), 1f);
                    line.setGravity(Gravity.RIGHT);
                    line.setMovementMethod(new WordTouch(new WordTouch.OnWord() {
                        @Override
                        public void shortTap(int s, int ay, int word) {
                            WordSheet.showShort(a, s, ay, word);
                        }

                        @Override
                        public void longPress(int s, int ay, int word) {
                            AyahSheet.show(a, s, ay);
                        }
                    }));
                    line.setHighlightColor(0x228F6F1E);
                    line.setPadding(Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4));
                    body.addView(line, Ui.margins(c, 0, 0, 0, 8));
                    ayahViews.put(verseSura + ":" + ayah, line);
                }
                col.addView(body);

                // ---- المشغل
                col.addView(playerCard(a, pageSura, ayahViews));

                // ---- المفتاح
                if (p.tajweed()) {
                    int[] used = Tajweed.rulesIn(from, to);
                    if (used.length > 0) {
                        LinearLayout legend = Ui.card(c);
                        legend.addView(Ui.text(c, "مفتاح الألوان في الصفحة", 12.5f, Ui.MUTED, 600));
                        LinearLayout rows = Ui.v(c);
                        for (int i = 0; i < used.length; i++) {
                            final Tajweed.Rule rule = Tajweed.rule(used[i]);
                            if (rule == null) {
                                continue;
                            }
                            LinearLayout row = Ui.h(c);
                            row.setClickable(true);
                            Ui.pad(row, c, 2, 7, 2, 7);
                            View dot = new View(c);
                            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(c, 11), Ui.dp(c, 11));
                            dlp.setMargins(0, 0, Ui.dp(c, 9), 0);
                            dot.setBackground(Ui.shape(rule.colorInt, 999, c));
                            row.addView(dot, dlp);
                            row.addView(Ui.text(c, rule.ar, 13.5f, Ui.INK, 600), Ui.weight(1));
                            row.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    ScreensExtra.info(c, rule.ar, rule.desc + "\n\n" + rule.en);
                                }
                            });
                            rows.addView(row);
                        }
                        legend.addView(rows, Ui.margins(c, 0, 6, 0, 0));
                        col.addView(legend);
                    }
                }

                // ---- التنقل والورد
                LinearLayout navCard = Ui.card(c);
                LinearLayout nav = Ui.h(c);
                TextView prev = Ui.button(c, "الصفحة اللي فاتت", false);
                prev.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (page > 1) {
                            a.replace("المصحف · صفحة " + (page - 1), page(a, page - 1));
                        }
                    }
                });
                TextView next = Ui.button(c, "الصفحة اللي جاية", true);
                next.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (page < Quran.PAGES) {
                            a.replace("المصحف · صفحة " + (page + 1), page(a, page + 1));
                        }
                    }
                });
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                plp.weight = 1;
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
                nlp.weight = 1;
                nlp.setMargins(Ui.dp(c, 8), 0, 0, 0);
                nav.addView(prev, plp);
                nav.addView(next, nlp);
                navCard.addView(nav);

                TextView done = Ui.button(c, "خلّصت الورد لحد الصفحة دي", false);
                done.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setQuranPage(page);
                        App.get(c).db().setWard(Days.today(), page);
                        App.get(c).db().addMark(page);
                        a.toast("اتسجل الورد");
                        a.refresh();
                    }
                });
                navCard.addView(done, Ui.margins(c, 0, 10, 0, 0));

                TextView picture = Ui.button(c, "افتح الصفحة المصورة (SVG)", false);
                picture.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        {
                            a.push("المصحف", ScreensMushafEditions.viewer(a, 0, page));
                        }
                    }
                });
                navCard.addView(picture, Ui.margins(c, 0, 10, 0, 0));
                col.addView(navCard);

                return MainActivity.scroll(a, col);
            }
        };
    }

    /** بطاقة التشغيل: قارئ، نطاق الآيات، التكرار، السرعة. */
    private static View playerCard(final MainActivity a, final int sura,
                                   final HashMap<String, TextView> ayahViews) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final int ayas = Quran.suraAyas(sura);

        int startAya = p.verseFrom();
        int endAya = p.verseTo();
        if (startAya < 1 || startAya > ayas) {
            startAya = 1;
        }
        if (endAya < startAya || endAya > ayas) {
            endAya = Math.min(ayas, startAya);
        }
        final int[] range = {startAya, endAya};

        LinearLayout card = Ui.card(c);
        LinearLayout top = Ui.h(c);
        top.addView(Ui.text(c, "تشغيل آية آية", 12.5f, Ui.MUTED, 600), Ui.weight(1));
        final TextView reciterChip = Ui.chipSoft(c, VersePlayer.reciter(p.verseReciter()).name, Ui.GOLD_DARK);
        reciterChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showReciter(a, new Runnable() {
                    @Override
                    public void run() {
                        a.refresh();
                    }
                });
            }
        });
        top.addView(reciterChip);
        card.addView(top);

        // النطاق
        final TextView fromValue = Ui.text(c, ar(range[0]), 18, Ui.INK, 700);
        final TextView toValue = Ui.text(c, ar(range[1]), 18, Ui.INK, 700);
        LinearLayout rangeRow = Ui.h(c);

        rangeRow.addView(Ui.text(c, "من آية", 13, Ui.MUTED, 600));
        rangeRow.addView(stepper(c, fromValue, range, 0, ayas, p, a));
        rangeRow.addView(Ui.text(c, "   لآية", 13, Ui.MUTED, 600));
        rangeRow.addView(stepper(c, toValue, range, 1, ayas, p, a));
        card.addView(rangeRow, Ui.margins(c, 0, 12, 0, 0));

        // التكرار
        final LinearLayout repeatRow = Ui.h(c);
        final String[] repeatNames = {"مرة", "كرر الآية", "كرر النطاق", "بلا توقف"};
        final TextView[] repeatChips = new TextView[repeatNames.length];
        for (int i = 0; i < repeatNames.length; i++) {
            final int mode = i;
            final TextView chip = Ui.chipSoft(c, repeatNames[i],
                    p.verseRepeat() == i ? 0xFFFFFDF8 : Ui.INK);
            chip.setBackground(Ui.shape(p.verseRepeat() == i ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    p.setVerseRepeat(mode);
                    for (int k = 0; k < repeatChips.length; k++) {
                        boolean on = k == mode;
                        repeatChips[k].setTextColor(on ? 0xFFFFFDF8 : Ui.INK);
                        repeatChips[k].setBackground(Ui.shape(on ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                    }
                }
            });
            repeatChips[i] = chip;
            LinearLayout.LayoutParams lp = Ui.wrap();
            lp.setMargins(0, 0, Ui.dp(c, 6), 0);
            repeatRow.addView(chip, lp);
        }
        card.addView(Ui.text(c, "التكرار", 12.5f, Ui.MUTED, 600), Ui.margins(c, 0, 12, 0, 6));
        card.addView(repeatRow);

        // السرعة
        final String[] speedNames = {"٠٫٧٥×", "١×", "١٫٢٥×", "١٫٥×"};
        final int[] speedValues = {75, 100, 125, 150};
        LinearLayout speedRow = Ui.h(c);
        final TextView[] speedChips = new TextView[speedNames.length];
        for (int i = 0; i < speedNames.length; i++) {
            final int value = speedValues[i];
            final TextView chip = Ui.chipSoft(c, speedNames[i],
                    p.verseSpeed() == value ? 0xFFFFFDF8 : Ui.INK);
            chip.setBackground(Ui.shape(p.verseSpeed() == value ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    p.setVerseSpeed(value);
                    VersePlayer.setSpeed(value / 100f);
                    for (int k = 0; k < speedChips.length; k++) {
                        boolean on = speedValues[k] == value;
                        speedChips[k].setTextColor(on ? 0xFFFFFDF8 : Ui.INK);
                        speedChips[k].setBackground(Ui.shape(on ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
                    }
                }
            });
            speedChips[i] = chip;
            LinearLayout.LayoutParams lp = Ui.wrap();
            lp.setMargins(0, 0, Ui.dp(c, 6), 0);
            speedRow.addView(chip, lp);
        }
        card.addView(Ui.text(c, "السرعة", 12.5f, Ui.MUTED, 600), Ui.margins(c, 0, 12, 0, 6));
        card.addView(speedRow);

        // الحالة + الأزرار
        final TextView status = Ui.text(c, "", 12.5f, Ui.MUTED, 600);
        card.addView(status, Ui.margins(c, 0, 12, 0, 8));

        LinearLayout btns = Ui.h(c);
        final TextView play = Ui.button(c, "شغّل النطاق", true);
        final TextView stop = Ui.button(c, "وقف", false);
        btns.addView(play, Ui.weight(1));
        LinearLayout.LayoutParams slp = Ui.wrap();
        slp.setMargins(Ui.dp(c, 8), 0, 0, 0);
        btns.addView(stop, slp);
        card.addView(btns);

        play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                p.setVerseFrom(range[0]);
                p.setVerseTo(range[1]);
                VersePlayer.start(c, p.verseReciter(), sura, range[0], range[1],
                        p.verseRepeat(), p.verseSpeed() / 100f);
                status.setText("بينزّل تلاوة الآية…");
                status.setTextColor(Ui.GOLD_DARK);
            }
        });
        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                VersePlayer.stop(c);
                status.setText("متوقف");
                status.setTextColor(Ui.MUTED);
                for (TextView tv : ayahViews.values()) {
                    tv.setBackground(null);
                }
            }
        });

        VersePlayer.setListener(new VersePlayer.Listener() {
            @Override
            public void onVerse(int s, int aya, boolean playing, String error) {
                if (error != null) {
                    status.setText(error);
                    status.setTextColor(Ui.RED_SOFT);
                    return;
                }
                if (s != sura) {
                    return;
                }
                status.setText((playing ? "بيقرا آية " : "آية ") + ar(aya) + " · " + VersePlayer.reciter(p.verseReciter()).name);
                status.setTextColor(playing ? Ui.GREEN : Ui.MUTED);
                for (String key : ayahViews.keySet()) {
                    ayahViews.get(key).setBackground(null);
                }
                TextView line = ayahViews.get(s + ":" + aya);
                if (line != null) {
                    line.setBackground(Ui.shape(Ui.GOLD_SOFT, 10, c));
                }
            }
        });
        card.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                VersePlayer.setListener(null);
            }
        });

        card.addView(Ui.text(c, "التلاوة آية آية من everyayah.com — محتاجة نت. للتحميل أوفلاين استخدم «التلاوة» بسورة كاملة.",
                11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 10, 0, 0));
        return card;
    }

    private static View stepper(final Context c, final TextView value, final int[] range,
                                final int which, final int max, final Prefs p, final MainActivity a) {
        LinearLayout box = Ui.h(c);
        TextView minus = Ui.chipSoft(c, "−", Ui.GOLD_DARK);
        TextView plus = Ui.chipSoft(c, "+", Ui.GOLD_DARK);
        minus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                range[which] = Math.max(1, range[which] - 1);
                if (which == 0 && range[1] < range[0]) {
                    range[1] = range[0];
                }
                if (which == 1 && range[1] < range[0]) {
                    range[1] = range[0];
                }
                value.setText(ar(range[which]));
                p.setVerseFrom(range[0]);
                p.setVerseTo(range[1]);
            }
        });
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                range[which] = Math.min(max, range[which] + 1);
                if (which == 0 && range[1] < range[0]) {
                    range[1] = range[0];
                }
                value.setText(ar(range[which]));
                p.setVerseFrom(range[0]);
                p.setVerseTo(range[1]);
            }
        });
        LinearLayout.LayoutParams lp = Ui.wrap();
        lp.setMargins(Ui.dp(c, 6), 0, Ui.dp(c, 4), 0);
        box.addView(minus, lp);
        LinearLayout.LayoutParams vlp = Ui.wrap();
        vlp.setMargins(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
        box.addView(value, vlp);
        box.addView(plus, Ui.wrap());
        return box;
    }

    // ---------------------------------------------------------------- بحث

    /** بحث بسيط في نص المصحف: بيدوّر على الكلمة أو الجملة ويفتح أول آية فيها. */
    static void search(final MainActivity a) {
        final Context c = a;
        final android.widget.EditText input = new android.widget.EditText(c);
        input.setHint("اكتب كلمة أو جملة من القرآن");
        input.setTextSize(15);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout box = Ui.v(c);
        Ui.pad(box, c, 16, 12, 16, 4);
        box.addView(Ui.text(c, "بحث في المصحف", 13, Ui.MUTED, 600));
        box.addView(input, Ui.margins(c, 0, 8, 0, 0));
        new AlertDialog.Builder(c).setView(box)
                .setPositiveButton("دوّر", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        String q = Adhkar.flatten(input.getText().toString());
                        if (q.length() < 2) {
                            a.toast("اكتب كلمتين على الأقل");
                            return;
                        }
                        for (int v = 0; v < Quran.VERSES; v++) {
                            String t = Quran.text(v);
                            if (t != null && Adhkar.flatten(t).contains(q)) {
                                int page = Quran.pageOf(v) + 1;
                                a.push("نص صفحة " + ar(page), page(a, page));
                                a.toast("أول نتيجة: سورة " + Quran.suraName(Quran.suraOf(v))
                                        + " · آية " + ar(Quran.ayahOf(v)));
                                return;
                            }
                        }
                        a.toast("مفيش نتيجة للبحث ده");
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }
}
