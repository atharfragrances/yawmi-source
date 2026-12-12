package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.style.BackgroundColorSpan;
import android.text.style.ClickableSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * شيت الكلمة — نفس ترتيب «المصحف الذهبي»:
 * الكلمة في شيب بني فوق، وتحته شيت أبيض مدوّر فيه ٣ تابات (المعنى · الإعراب · الصرف)،
 * التاب النشط خلفيته بني والنص أبيض، وزرار ✕ دائري على الشمال.
 * البيانات كلها من words.db جوّه التطبيق، والكتب المفعّلة من «إدارة الكتب».
 */
final class WordSheet {

    private WordSheet() {
    }

    /** الكلمة اللي الدوسة عليها بتحمل بياناتها. */
    static final class WordSpan extends ClickableSpan {
        final int sura;
        final int aya;
        final int word;

        WordSpan(int sura, int aya, int word) {
            this.sura = sura;
            this.aya = aya;
            this.word = word;
        }

        @Override
        public void onClick(View widget) {
        }

        @Override
        public void updateDrawState(TextPaint ds) {
            ds.setUnderlineText(false);
        }
    }

    static QuranWords.Word word(int sura, int aya, int n) {
        QuranWords.Word[] all = QuranWords.words(sura, aya);
        for (int i = 0; i < all.length; i++) {
            if (all[i].n == n) {
                return all[i];
            }
        }
        return null;
    }

    private static String ar(int n) {
        return Quran.arabicNumber(n);
    }

    /** نص مختصر في سطر واحد: أول جملة بس. */
    private static String firstSentence(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch == '.' || ch == '۔' || ch == '\n' || ch == '؛') {
                return t.substring(0, i + 1).trim();
            }
        }
        return t;
    }

    private static TextView tab(Context c, String label, boolean active) {
        TextView t = Ui.text(c, label, 14, active ? 0xFFFFFDF8 : Ui.MUTED, active ? 700 : 600);
        t.setGravity(Gravity.CENTER);
        Ui.pad(t, c, 10, 11, 10, 11);
        t.setBackground(Ui.shape(active ? Ui.GOLD_DARK : Ui.GOLD_SOFT, 14, c));
        t.setClickable(true);
        return t;
    }

    // ---------------------------------------------------------------- قصير

    static void showShort(final MainActivity a, final int sura, final int aya, final int n) {
        final Context c = a;
        QuranWords.open(c);
        final QuranWords.Word w = word(sura, aya, n);
        if (w == null) {
            a.toast("مفيش بيانات للكلمة دي");
            return;
        }

        LinearLayout outer = Ui.v(c);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(outer, c, 12, 12, 12, 0);

        // ---- رأس الشيت: ✕ على الشمال والكلمة في شيب بني في النص
        FrameLayout head = new FrameLayout(c);
        TextView chip = Ui.text(c, w.form, 22, 0xFFFFFDF8, 700);
        chip.setTypeface(App.get(c).quran());
        chip.setGravity(Gravity.CENTER);
        Ui.pad(chip, c, 22, 12, 22, 12);
        chip.setBackground(Ui.shape(Ui.GOLD_DARK, 18, c));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER_HORIZONTAL;
        head.addView(chip, clp);

        final TextView close = Ui.text(c, "✕", 16, Ui.INK, 700);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Ui.shape(Ui.CARD, 999, c));
        FrameLayout.LayoutParams xlp = new FrameLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40));
        xlp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        head.addView(close, xlp);

        TextView page = Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + ar(aya), 11.5f, 0xFFFBF6EC, 600);
        page.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        plp.topMargin = Ui.dp(c, 58);
        head.addView(page, plp);
        outer.addView(head, Ui.margins(c, 0, 0, 0, 10));

        // ---- الشيت الأبيض
        LinearLayout sheet = Ui.v(c);
        sheet.setBackground(Ui.shape(Ui.CARD, 24, c));
        Ui.pad(sheet, c, 12, 14, 12, 14);

        final LinearLayout tabs = Ui.h(c);
        final LinearLayout content = Ui.v(c);
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        final ScrollView sc = new ScrollView(c);
        sc.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 300));
        sc.addView(content);
        sheet.addView(tabs);
        sheet.addView(sc, slp);
        outer.addView(sheet);

        final String[] labels = {"المعنى", "الإعراب", "الصرف"};
        for (int i = 0; i < labels.length; i++) {
            final int which = i;
            TextView t = tab(c, labels[i], i == 0);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (int j = 0; j < tabs.getChildCount(); j++) {
                        View child = tabs.getChildAt(j);
                        boolean active = j == which;
                        child.setBackground(Ui.shape(active ? Ui.GOLD_DARK : Ui.GOLD_SOFT, 14, c));
                        if (child instanceof TextView) {
                            ((TextView) child).setTextColor(active ? 0xFFFFFDF8 : Ui.MUTED);
                            ((TextView) child).setTypeface(App.get(c).font(active ? 700 : 600));
                        }
                    }
                    content.removeAllViews();
                    fill(a, content, sura, aya, w, which);
                    sc.scrollTo(0, 0);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.weight = 1;
            lp.setMargins(Ui.dp(c, 3), 0, Ui.dp(c, 3), 0);
            tabs.addView(t, lp);
        }
        fill(a, content, sura, aya, w, 0);

        final AlertDialog dialog = new AlertDialog.Builder(a).setView(outer).create();
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawableResource(android.R.color.transparent);
            win.setGravity(Gravity.BOTTOM);
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // ---------------------------------------------------------------- محتوى التابات

    private static void fill(MainActivity a, LinearLayout box, int sura, int aya,
                             QuranWords.Word w, int tab) {
        Context c = a;
        if (tab == 0) {
            String meaning = QuranWords.meaning(sura, aya, w.form);
            TextView t = Ui.text(c, meaning.length() > 0 ? meaning
                    : "مفيش معنى مسجّل للكلمة دي في كتب غريب القرآن.", 17, Ui.INK, 400);
            t.setLineSpacing(Ui.dp(c, 8), 1.15f);
            box.addView(t, Ui.margins(c, 2, 10, 2, 8));
            if (meaning.length() > 0) {
                List<Books.Book> means = Books.enabled(c, "mean");
                String src = means.isEmpty() ? "كتب غريب القرآن" : means.get(0).name;
                box.addView(Ui.text(c, "— " + src, 10.5f, Ui.MUTED, 400), Ui.margins(c, 2, 4, 2, 0));
            }
            return;
        }

        if (tab == 1) {
            String wordIrab = QuranWords.irab(sura, aya, w.n);
            if (wordIrab.length() > 0) {
                TextView head = Ui.text(c, "إعراب الكلمة", 11.5f, Ui.MUTED, 600);
                box.addView(head, Ui.margins(c, 2, 8, 2, 0));
                TextView t = Ui.text(c, wordIrab, 14.5f, Ui.INK, 600);
                t.setLineSpacing(Ui.dp(c, 6), 1.15f);
                box.addView(t, Ui.margins(c, 2, 6, 2, 10));
            }
            final String e3rab = QuranWords.e3rab(sura, aya);
            if (e3rab.length() > 0) {
                box.addView(Ui.divider(c));
                box.addView(Ui.text(c, "إعراب الآية", 11.5f, Ui.MUTED, 600), Ui.margins(c, 2, 0, 2, 0));
                TextView t = Ui.text(c, clip(e3rab, 700), 13.5f, Ui.INK, 400);
                t.setLineSpacing(Ui.dp(c, 6), 1.2f);
                box.addView(t, Ui.margins(c, 2, 6, 2, 8));
                TextView all = Ui.chipSoft(c, "إعراب الآية كاملة", Ui.GOLD_DARK);
                all.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showText(v.getContext(), "إعراب الآية", e3rab, "إعراب القرآن — ابن النحاس");
                    }
                });
                box.addView(all, Ui.margins(c, 2, 0, 2, 6));
            }
            if (wordIrab.length() == 0 && e3rab.length() == 0) {
                box.addView(Ui.text(c, "مفيش إعراب مسجّل للآية دي.", 14, Ui.MUTED, 400),
                        Ui.margins(c, 2, 10, 2, 0));
            }
            return;
        }

        // الصرف
        if (w.root.length() > 0) {
            box.addView(row(c, "الجذر", w.root));
        }
        if (w.pos.length() > 0) {
            box.addView(row(c, "نوع الكلمة", w.pos));
        }
        if (w.lemma.length() > 0) {
            box.addView(row(c, "أصل الكلمة", w.lemma));
        }
        if (w.infl.length() > 0) {
            box.addView(row(c, "الحالة", w.infl));
        }
        if (w.tr.length() > 0) {
            box.addView(row(c, "بالإنجليزية", w.tr));
        }
        if (w.descr.length() > 0) {
            TextView t = Ui.text(c, w.descr, 13.5f, Ui.INK, 400);
            t.setLineSpacing(Ui.dp(c, 6), 1.2f);
            box.addView(t, Ui.margins(c, 2, 10, 2, 6));
        }
        List<Books.Book> sarf = Books.enabled(c, "sarf");
        if (!sarf.isEmpty()) {
            box.addView(Ui.text(c, "— " + sarf.get(0).name + " · " + sarf.get(0).license, 10, Ui.MUTED, 400),
                    Ui.margins(c, 2, 6, 2, 0));
        }
    }

    private static String clip(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        if (t.length() <= max) {
            return t;
        }
        return t.substring(0, max).trim() + "…";
    }

    private static View row(Context c, String label, String value) {
        LinearLayout r = Ui.h(c);
        Ui.pad(r, c, 2, 7, 2, 7);
        r.addView(Ui.text(c, label, 12.5f, Ui.MUTED, 600));
        TextView v = Ui.text(c, value, 14, Ui.INK, 700);
        v.setGravity(Gravity.START);
        LinearLayout.LayoutParams lp = Ui.weight(1);
        lp.setMargins(Ui.dp(c, 10), 0, 0, 0);
        r.addView(v, lp);
        return r;
    }

    /** نص طويل في ديالوج قابل للتمرير. */
    static void showText(Context c, String title, String body, String source) {
        LinearLayout box = Ui.v(c);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(box, c, 18, 16, 18, 12);
        box.setBackground(Ui.shape(Ui.CARD, 20, c));
        box.addView(Ui.text(c, title, 16, Ui.INK, 700));
        ScrollView sc = new ScrollView(c);
        LinearLayout inner = Ui.v(c);
        TextView t = Ui.text(c, body, 15, Ui.INK, 400);
        t.setLineSpacing(Ui.dp(c, 7), 1.2f);
        inner.addView(t);
        if (source != null && source.length() > 0) {
            inner.addView(Ui.text(c, "— " + source, 10.5f, Ui.MUTED, 400), Ui.margins(c, 0, 12, 0, 0));
        }
        sc.addView(inner);
        box.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 380)));
        new AlertDialog.Builder(c).setView(box).setPositiveButton("تمام", null).show();
    }

    // ---------------------------------------------------------------- كامل

    /** البطاقة الكاملة القديمة: كل التفاصيل + الأدوات في شاشة واحدة. */
    static void showFull(final MainActivity a, final int sura, final int aya, final int n) {
        final Context c = a;
        QuranWords.open(c);
        final QuranWords.Word w = word(sura, aya, n);
        if (w == null) {
            a.toast("مفيش بيانات للكلمة دي");
            return;
        }
        final String ayahText = Tajweed.text(Quran.verseIndex(sura, aya));

        LinearLayout outer = Ui.v(c);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(outer, c, 8, 8, 8, 8);
        LinearLayout box = Ui.v(c);
        box.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 22, c));
        Ui.pad(box, c, 16, 14, 16, 12);

        LinearLayout headRow = Ui.h(c);
        LinearLayout headText = Ui.v(c);
        TextView head = Ui.text(c, w.form, 28, Ui.INK, 700);
        head.setTypeface(App.get(c).quran());
        headText.addView(head);
        headText.addView(Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + ar(aya), 12, Ui.MUTED, 600),
                Ui.margins(c, 0, 4, 0, 0));
        headRow.addView(headText, Ui.weight(1));
        final TextView close = Ui.chipSoft(c, "✕", Ui.MUTED);
        headRow.addView(close);
        box.addView(headRow);

        ScrollView sc = new ScrollView(c);
        LinearLayout body = Ui.v(c);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout ayahCard = Ui.card(c);
        ayahCard.setBackground(Ui.shape(Ui.PAPER, 16, c));
        SpannableStringBuilder sb = new SpannableStringBuilder(ayahText);
        if (w.start >= 0 && w.end > w.start && w.end <= sb.length()) {
            sb.setSpan(new BackgroundColorSpan(Ui.GOLD_SOFT), w.start, w.end,
                    SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView ayah = Ui.text(c, "", 20, Ui.INK, 400);
        ayah.setText(sb);
        ayah.setTypeface(App.get(c).quran());
        ayah.setLineSpacing(Ui.dp(c, 10), 1.05f);
        ayah.setGravity(Gravity.RIGHT);
        ayahCard.addView(ayah);
        body.addView(ayahCard);

        LinearLayout tools = Ui.card(c);
        tools.addView(Ui.text(c, "أدوات", 12.5f, Ui.MUTED, 600));
        LinearLayout row = Ui.h(c);
        TextView tafsir = Ui.button(c, "التفسير", false);
        tafsir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AyahSheet.show(a, sura, aya);
            }
        });
        TextView play = Ui.button(c, "تشغيل الآية", false);
        play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs p = App.get(c).prefs();
                VersePlayer.start(c, p.verseReciter(), sura, aya, aya, 0, p.verseSpeed() / 100f);
                a.toast("بيشغّل آية " + ar(aya));
            }
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.weight = 1;
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.weight = 1;
        lp2.setMargins(Ui.dp(c, 8), 0, 0, 0);
        row.addView(tafsir, lp1);
        row.addView(play, lp2);
        tools.addView(row, Ui.margins(c, 0, 8, 0, 0));

        LinearLayout row2 = Ui.h(c);
        TextView copy = Ui.button(c, "نسخ الآية", false);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("ayah", ayahText + "\n﴿سورة "
                            + Quran.suraName(sura) + " · آية " + ar(aya) + "﴾ — تطبيق يومي"));
                }
                a.toast("اتنسخت الآية");
            }
        });
        TextView share = Ui.button(c, "مشاركة", false);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, ayahText + "\n﴿سورة " + Quran.suraName(sura)
                        + " · آية " + ar(aya) + "﴾ — تطبيق يومي");
                c.startActivity(Intent.createChooser(i, "شارك الآية"));
            }
        });
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp3.weight = 1;
        LinearLayout.LayoutParams lp4 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp4.weight = 1;
        lp4.setMargins(Ui.dp(c, 8), 0, 0, 0);
        row2.addView(copy, lp3);
        row2.addView(share, lp4);
        tools.addView(row2, Ui.margins(c, 0, 8, 0, 0));
        body.addView(tools);

        sc.addView(body);
        box.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(box);

        final AlertDialog dialog = new AlertDialog.Builder(a).setView(outer).create();
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }
}
