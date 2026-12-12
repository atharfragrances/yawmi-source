package com.atharfragrances.yawmi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;

/**
 * أذكار حصن المسلم: ٢٦٧ ذكر على ١٣ قسم، مفضلة، بحث، وعدّاد لكل ذكر.
 * الأبواب الأصلية (١٣٢ باب) موجودة زي ما هي جوه الأقسام.
 */
public final class ScreensAdhkar {

    private ScreensAdhkar() {
    }

    private static String key(int item) {
        return "ad" + (item + 1);
    }

    private static int countOf(HashMap<String, Integer> counts, String k) {
        Integer v = counts.get(k);
        return v == null ? 0 : v.intValue();
    }

    private static int doneIn(HashMap<String, Integer> counts, int first, int count) {
        int done = 0;
        for (int i = first; i < first + count; i++) {
            if (countOf(counts, key(i)) >= Adhkar.target(i)) {
                done++;
            }
        }
        return done;
    }

    private static int doneInChapters(HashMap<String, Integer> counts, int[] chapters) {
        int done = 0;
        for (int i = 0; i < chapters.length; i++) {
            Adhkar.Chapter ch = Adhkar.chapter(chapters[i]);
            done += doneIn(counts, ch.first, ch.count);
        }
        return done;
    }

    private static int doneInFavs(HashMap<String, Integer> counts, java.util.ArrayList<Integer> favs) {
        int done = 0;
        for (int i = 0; i < favs.size(); i++) {
            int item = favs.get(i).intValue();
            if (item >= 0 && item < Adhkar.itemCount() && countOf(counts, key(item)) >= Adhkar.target(item)) {
                done++;
            }
        }
        return done;
    }

    private static String ar(int n) {
        return Quran.arabicNumber(n);
    }

    private static View note(Context c, String title, String body, int titleColor) {
        LinearLayout card = Ui.card(c);
        card.addView(Ui.text(c, title, 14, titleColor, 700));
        card.addView(Ui.text(c, body, 13, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
        return card;
    }

    private static void copyText(Context c, String what) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("ذكر", what));
        }
    }

    private static boolean load(final MainActivity a, LinearLayout col) {
        try {
            Adhkar.load(a);
            return true;
        } catch (Exception e) {
            col.addView(note(a, "تعذّر تحميل الأذكار",
                    "ملف الأذكار مش مقروء على الجهاز (" + e.getMessage() + ").", Ui.RED_SOFT));
            return false;
        }
    }

    // ---------------------------------------------------------------- الأقسام

    public static MainActivity.Builder root(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                if (!load(a, col)) {
                    return MainActivity.scroll(a, col);
                }

                final Prefs p = App.get(c).prefs();
                final String today = Days.today();
                final HashMap<String, Integer> counts = App.get(c).db().dhikrDay(today);
                final int total = Adhkar.itemCount();
                final int done = doneIn(counts, 0, total);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "حصن المسلم", 23, Ui.INK, 700));
                head.addView(Ui.text(c, "٢٦٧ ذكر على ١٣ قسم · أذكار الكتاب والسنة", 13, Ui.MUTED, 400),
                        Ui.margins(c, 0, 4, 0, 0));
                LinearLayout tags = Ui.h(c);
                tags.addView(Ui.chipSoft(c, ar(Adhkar.sectionCount()) + " قسم", Ui.GOLD_DARK));
                tags.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                tags.addView(Ui.chipSoft(c, ar(total) + " ذكر", Ui.GOLD_DARK));
                head.addView(tags, Ui.margins(c, 0, 12, 0, 12));
                head.addView(Ui.bar(c, total == 0 ? 0 : Math.round(done * 100f / total), Ui.GOLD, 7),
                        Ui.margins(c, 0, 0, 0, 10));
                head.addView(Ui.text(c, "النهاردة: خلّصت " + ar(done) + " من " + ar(total),
                        13.5f, done > 0 ? Ui.GREEN : Ui.MUTED, 600));
                col.addView(head);

                // ---- المفضلة
                final java.util.ArrayList<Integer> favs = p.adhkarFavList();
                LinearLayout favCard = Ui.card(c);
                LinearLayout favRow = Ui.h(c);
                favRow.setClickable(true);
                Ui.pad(favRow, c, 2, 6, 2, 6);
                LinearLayout favText = Ui.v(c);
                favText.addView(Ui.text(c, "★  المفضلة", 16, Ui.INK, 700));
                if (favs.isEmpty()) {
                    favText.addView(Ui.text(c, "لسه فاضية — دوس النجمة جنب أي ذكر تحبه",
                            12, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
                } else {
                    favText.addView(Ui.text(c, ar(favs.size()) + " ذكر · خلّصت "
                            + ar(doneInFavs(counts, favs)), 12, Ui.GREEN, 600), Ui.margins(c, 0, 3, 0, 0));
                }
                favRow.addView(favText, Ui.weight(1));
                if (!favs.isEmpty()) {
                    favRow.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
                }
                favRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (App.get(c).prefs().adhkarFavList().isEmpty()) {
                            a.toast("دوس النجمة جنب أي ذكر يتحفظ هنا");
                            return;
                        }
                        a.push("المفضلة", favorites(a));
                    }
                });
                favCard.addView(favRow);
                col.addView(favCard);

                // ---- البحث
                final LinearLayout sectionsBox = Ui.v(c);
                final LinearLayout results = Ui.v(c);
                LinearLayout searchCard = Ui.card(c);
                EditText q = new EditText(c);
                q.setHint("دوّر على ذكر…");
                q.setSingleLine(true);
                q.setTextSize(15 * Ui.scale);
                q.setTypeface(App.get(c).font(400));
                q.setTextColor(Ui.INK);
                q.setHintTextColor(Ui.MUTED);
                q.setTextDirection(View.TEXT_DIRECTION_RTL);
                q.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                q.setBackground(Ui.shapeStroke(Ui.PAPER, Ui.LINE, 14, c));
                q.setPadding(Ui.dp(c, 14), Ui.dp(c, 11), Ui.dp(c, 14), Ui.dp(c, 11));
                q.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    }

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                        String query = s.toString();
                        results.removeAllViews();
                        boolean active = query.trim().length() > 0;
                        sectionsBox.setVisibility(active ? View.GONE : View.VISIBLE);
                        if (!active) {
                            return;
                        }
                        int[] hits = Adhkar.search(query, 40);
                        if (hits.length == 0) {
                            results.addView(note(c, "مفيش نتيجة", "جرّب كلمة تانية من غير تشكيل.", Ui.MUTED));
                            return;
                        }
                        LinearLayout box = Ui.card(c);
                        box.addView(Ui.text(c, ar(hits.length) + " نتيجة", 12.5f, Ui.MUTED, 600),
                                Ui.margins(c, 0, 0, 0, 4));
                        for (int h = 0; h < hits.length; h++) {
                            final int chIndex = Adhkar.chapterOf(hits[h]);
                            LinearLayout row = Ui.v(c);
                            Ui.pad(row, c, 2, 9, 2, 9);
                            row.setClickable(true);
                            TextView t = Ui.text(c, Adhkar.text(hits[h]), 15, Ui.INK, 400);
                            t.setMaxLines(3);
                            t.setEllipsize(TextUtils.TruncateAt.END);
                            row.addView(t);
                            row.addView(Ui.text(c, Adhkar.chapter(chIndex).title, 12, Ui.GOLD_DARK, 600),
                                    Ui.margins(c, 0, 5, 0, 0));
                            row.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    a.push(Adhkar.chapter(chIndex).title, chapter(a, chIndex));
                                }
                            });
                            box.addView(row);
                            if (h < hits.length - 1) {
                                box.addView(Ui.divider(c));
                            }
                        }
                        results.addView(box);
                    }
                });
                searchCard.addView(q);
                col.addView(searchCard);
                col.addView(results);

                // ---- الأقسام الـ١٣
                LinearLayout sections = Ui.card(c);
                sections.addView(Ui.text(c, "الأقسام", 13, Ui.MUTED, 600), Ui.margins(c, 0, 0, 0, 4));
                for (int i = 0; i < Adhkar.sectionCount(); i++) {
                    final int index = i;
                    int[] chapters = Adhkar.sectionChapters(i);
                    int items = Adhkar.sectionItemCount(i);
                    int secDone = doneInChapters(counts, chapters);
                    LinearLayout row = Ui.v(c);
                    Ui.pad(row, c, 2, 10, 2, 10);
                    row.setClickable(true);
                    LinearLayout top = Ui.h(c);
                    top.addView(Ui.text(c, Adhkar.sectionName(i), 16, Ui.INK, 700), Ui.weight(1));
                    top.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
                    row.addView(top);
                    String sub = ar(items) + " ذكر · " + ar(chapters.length) + " باب";
                    if (secDone > 0) {
                        sub = sub + " · خلّصت " + ar(secDone);
                    }
                    row.addView(Ui.text(c, sub, 12, secDone > 0 ? Ui.GREEN : Ui.MUTED, 400),
                            Ui.margins(c, 0, 4, 0, 6));
                    row.addView(Ui.bar(c, items == 0 ? 0 : Math.round(secDone * 100f / items),
                            secDone >= items && items > 0 ? Ui.GREEN : Ui.GOLD, 5));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.push(Adhkar.sectionName(index), section(a, index));
                        }
                    });
                    sections.addView(row);
                    if (i < Adhkar.sectionCount() - 1) {
                        sections.addView(Ui.divider(c));
                    }
                }
                sectionsBox.addView(sections);
                col.addView(sectionsBox);

                LinearLayout src = Ui.card(c);
                src.addView(Ui.text(c, "المصدر", 13, Ui.MUTED, 600));
                src.addView(Ui.text(c, "الأذكار من حصن المسلم للشيخ سعيد بن علي بن وهف القحطاني، المصدر: IslamHouse.com، بدون تعديل.",
                        12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                col.addView(src);

                return MainActivity.scroll(a, col);
            }
        };
    }

    /** أبواب قسم واحد. */
    public static MainActivity.Builder section(final MainActivity a, final int index) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                if (!load(a, col)) {
                    return MainActivity.scroll(a, col);
                }
                final HashMap<String, Integer> counts = App.get(c).db().dhikrDay(Days.today());
                final int[] chapters = Adhkar.sectionChapters(index);
                int items = Adhkar.sectionItemCount(index);
                int secDone = doneInChapters(counts, chapters);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, Adhkar.sectionName(index), 21, Ui.INK, 700));
                head.addView(Ui.text(c, ar(items) + " ذكر في " + ar(chapters.length) + " باب · خلّصت "
                        + ar(secDone), 13, secDone > 0 ? Ui.GREEN : Ui.MUTED, 600), Ui.margins(c, 0, 6, 0, 0));
                col.addView(head);

                LinearLayout list = Ui.card(c);
                for (int i = 0; i < chapters.length; i++) {
                    final int chIndex = chapters[i];
                    Adhkar.Chapter ch = Adhkar.chapter(chIndex);
                    int chDone = doneIn(counts, ch.first, ch.count);
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 2, 11, 2, 11);
                    row.setClickable(true);
                    LinearLayout mid = Ui.v(c);
                    mid.addView(Ui.text(c, ch.title, 15, Ui.INK, 600));
                    String sub = ar(ch.count) + " ذكر";
                    if (chDone > 0) {
                        sub = sub + " · خلّصت " + ar(chDone);
                    }
                    mid.addView(Ui.text(c, sub, 12, chDone > 0 ? Ui.GREEN : Ui.MUTED, 400),
                            Ui.margins(c, 0, 4, 0, 0));
                    row.addView(mid, Ui.weight(1));
                    row.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.push(Adhkar.chapter(chIndex).title, chapter(a, chIndex));
                        }
                    });
                    list.addView(row);
                    if (i < chapters.length - 1) {
                        list.addView(Ui.divider(c));
                    }
                }
                col.addView(list);

                return MainActivity.scroll(a, col);
            }
        };
    }

    /** المفضلة: الأذكار اللي علّمها بنجمة. */
    public static MainActivity.Builder favorites(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                if (!load(a, col)) {
                    return MainActivity.scroll(a, col);
                }
                final Prefs p = App.get(c).prefs();
                final java.util.ArrayList<Integer> favs = p.adhkarFavList();
                final HashMap<String, Integer> counts = App.get(c).db().dhikrDay(Days.today());

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "المفضلة", 22, Ui.INK, 700));
                head.addView(Ui.text(c, ar(favs.size()) + " ذكر محفوظ", 13, Ui.MUTED, 400),
                        Ui.margins(c, 0, 5, 0, 0));
                col.addView(head);

                if (favs.isEmpty()) {
                    col.addView(note(c, "لسه فاضية", "افتح أي باب ودوس ★ جنب الذكر اللي تحبه.", Ui.MUTED));
                    return MainActivity.scroll(a, col);
                }

                for (int i = 0; i < favs.size(); i++) {
                    final int item = favs.get(i).intValue();
                    if (item < 0 || item >= Adhkar.itemCount()) {
                        continue;
                    }
                    final String k = key(item);
                    final int target = Adhkar.target(item);
                    final int start = countOf(counts, k);
                    LinearLayout card = Ui.card(c);
                    LinearLayout top = Ui.h(c);
                    top.addView(Ui.text(c, Adhkar.chapter(Adhkar.chapterOf(item)).title, 11.5f, Ui.MUTED, 600),
                            Ui.weight(1));
                    final TextView star = Ui.text(c, "★", 17, Ui.GOLD, 700);
                    star.setClickable(true);
                    star.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.toggleAdhkarFav(item);
                            a.refresh();
                        }
                    });
                    top.addView(star);
                    card.addView(top);

                    TextView body = Ui.text(c, Adhkar.text(item), 18, Ui.INK, 400);
                    body.setLineSpacing(Ui.dp(c, 6), 1.1f);
                    card.addView(body, Ui.margins(c, 0, 8, 0, 0));

                    LinearLayout row = Ui.h(c);
                    final TextView counter = Ui.text(c, ar(start) + " / " + ar(target), 15,
                            start >= target ? Ui.GREEN : Ui.GOLD_DARK, 700);
                    row.addView(counter, Ui.weight(1));
                    final TextView add = Ui.chipSoft(c, start >= target ? "تم ✓" : "سبّح", Ui.GOLD_DARK);
                    add.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int n = countOf(counts, k) + 1;
                            App.get(c).db().setDhikr(Days.today(), k, n);
                            counts.put(k, Integer.valueOf(n));
                            counter.setText(ar(n) + " / " + ar(target));
                            if (n >= target) {
                                counter.setTextColor(Ui.GREEN);
                                add.setText("تم ✓");
                            }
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

    // ---------------------------------------------------------------- الباب

    public static MainActivity.Builder chapter(final MainActivity a, final int index) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                if (!load(a, col)) {
                    return MainActivity.scroll(a, col);
                }

                final Prefs p = App.get(c).prefs();
                final Db db = App.get(c).db();
                final HashMap<String, Integer> counts = db.dhikrDay(Days.today());
                final Adhkar.Chapter ch = Adhkar.chapter(index);
                int chDone = doneIn(counts, ch.first, ch.count);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, ch.title, 19, Ui.INK, 700));
                head.addView(Ui.text(c, ar(ch.count) + " ذكر · خلّصت " + ar(chDone), 13,
                        chDone > 0 ? Ui.GREEN : Ui.MUTED, 600), Ui.margins(c, 0, 6, 0, 0));
                col.addView(head);

                for (int i = ch.first; i < ch.first + ch.count; i++) {
                    final int item = i;
                    final String k = key(i);
                    final int target = Adhkar.target(i);
                    final int start = countOf(counts, k);

                    LinearLayout card = Ui.card(c);
                    LinearLayout top = Ui.h(c);
                    top.addView(Ui.text(c, ar(i - ch.first + 1) + " من " + ar(ch.count), 11.5f, Ui.MUTED, 600),
                            Ui.weight(1));
                    final TextView star = Ui.text(c, p.isAdhkarFav(i) ? "★" : "☆", 18,
                            p.isAdhkarFav(i) ? Ui.GOLD : Ui.MUTED, 700);
                    star.setClickable(true);
                    star.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.toggleAdhkarFav(item);
                            star.setText(p.isAdhkarFav(item) ? "★" : "☆");
                            star.setTextColor(p.isAdhkarFav(item) ? Ui.GOLD : Ui.MUTED);
                            a.toast(p.isAdhkarFav(item) ? "اتحفظ في المفضلة" : "اتشال من المفضلة");
                        }
                    });
                    top.addView(star);
                    card.addView(top);

                    TextView body = Ui.text(c, Adhkar.text(i), 18, Ui.INK, 400);
                    body.setLineSpacing(Ui.dp(c, 6), 1.1f);
                    card.addView(body, Ui.margins(c, 0, 8, 0, 0));

                    String label = Adhkar.countLabel(i);
                    if (label.length() > 0) {
                        LinearLayout tagRow = Ui.h(c);
                        tagRow.addView(Ui.chipSoft(c, "التكرار: " + label, Ui.GOLD_DARK));
                        card.addView(tagRow, Ui.margins(c, 0, 10, 0, 0));
                    }

                    LinearLayout row = Ui.h(c);
                    final TextView counter = Ui.text(c, ar(start) + " / " + ar(target), 15,
                            start >= target ? Ui.GREEN : Ui.GOLD_DARK, 700);
                    row.addView(counter, Ui.weight(1));

                    final TextView add = Ui.chipSoft(c, start >= target ? "تم ✓" : "سبّح", Ui.GOLD_DARK);
                    add.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            int n = countOf(counts, k) + 1;
                            App.get(c).db().setDhikr(Days.today(), k, n);
                            counts.put(k, Integer.valueOf(n));
                            counter.setText(ar(n) + " / " + ar(target));
                            if (n >= target) {
                                counter.setTextColor(Ui.GREEN);
                                add.setText("تم ✓");
                            }
                        }
                    });
                    row.addView(add);
                    row.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));

                    TextView copy = Ui.chipSoft(c, "نسخ", Ui.MUTED);
                    copy.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String ref = Adhkar.ref(item);
                            copyText(c, Adhkar.text(item) + (ref.length() > 0 ? "\n" + ref : ""));
                            a.toast("اتنسخ");
                        }
                    });
                    row.addView(copy);
                    card.addView(row, Ui.margins(c, 0, 12, 0, 0));

                    String ref = Adhkar.ref(i);
                    if (ref.length() > 0) {
                        card.addView(Ui.text(c, ref, 12, Ui.MUTED, 400), Ui.margins(c, 0, 10, 0, 0));
                    }
                    col.addView(card);
                }

                return MainActivity.scroll(a, col);
            }
        };
    }
}
