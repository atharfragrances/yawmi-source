package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Hisn al-Muslim adhkar, read from assets/adhkar/adhkar.json.
 * The JSON is generated verbatim from the IslamHouse DOCX edition (no rewording),
 * only decorative placeholder glyphs were normalised during generation.
 */
public final class Adhkar {

    public static final class Chapter {
        public final String title;
        public final int first;
        public final int count;

        Chapter(String title, int first, int count) {
            this.title = title;
            this.first = first;
            this.count = count;
        }
    }

    private static Chapter[] chapters;
    private static String[] texts;
    private static String[] refs;
    private static String[] countLabels;
    private static String[] flat;
    private static int[] targets;
    private static int[] chapterOf;

    private Adhkar() {
    }

    public static synchronized void load(Context c) throws Exception {
        if (chapters != null) {
            return;
        }
        InputStream in = c.getAssets().open("adhkar/adhkar.json");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = in.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        in.close();
        JSONObject root = new JSONObject(new String(buffer.toByteArray(), "UTF-8"));
        JSONArray list = root.getJSONArray("chapters");

        int total = 0;
        for (int i = 0; i < list.length(); i++) {
            total += list.getJSONObject(i).getJSONArray("items").length();
        }
        Chapter[] chs = new Chapter[list.length()];
        texts = new String[total];
        refs = new String[total];
        countLabels = new String[total];
        flat = new String[total];
        targets = new int[total];
        chapterOf = new int[total];

        int k = 0;
        for (int i = 0; i < list.length(); i++) {
            JSONObject ch = list.getJSONObject(i);
            JSONArray items = ch.getJSONArray("items");
            chs[i] = new Chapter(ch.getString("title"), k, items.length());
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.getJSONObject(j);
                texts[k] = it.getString("text");
                refs[k] = it.optString("ref", "");
                countLabels[k] = it.optString("ct", "");
                targets[k] = Math.max(1, it.optInt("count", 1));
                chapterOf[k] = i;
                flat[k] = flatten(texts[k]);
                k++;
            }
        }
        chapters = chs;
    }

    /** Lowercase, diacritics and tatweel removed, so search ignores the tashkeel. */
    static String flatten(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\u0640') {
                continue;
            }
            if ((ch >= '\u0610' && ch <= '\u061A') || (ch >= '\u064B' && ch <= '\u065F')
                    || ch == '\u0670' || (ch >= '\u06D6' && ch <= '\u06ED')) {
                continue;
            }
            if (ch == '\u0623' || ch == '\u0625' || ch == '\u0622' || ch == '\u0671') {
                ch = '\u0627';
            } else if (ch == '\u0649') {
                ch = '\u064A';
            } else if (ch == '\u0629') {
                ch = '\u0647';
            }
            sb.append(ch);
        }
        return sb.toString().toLowerCase();
    }

    public static boolean ready() {
        return chapters != null;
    }

    public static int chapterCount() {
        return chapters == null ? 0 : chapters.length;
    }

    public static Chapter chapter(int i) {
        return chapters[Math.max(0, Math.min(chapters.length - 1, i))];
    }

    public static int itemCount() {
        return texts == null ? 0 : texts.length;
    }

    public static String text(int i) {
        return texts[i];
    }

    public static String ref(int i) {
        return refs[i];
    }

    public static String countLabel(int i) {
        return countLabels[i];
    }

    public static int target(int i) {
        return targets[i];
    }

    public static int chapterOf(int i) {
        return chapterOf[i];
    }

    /** Item indices whose text contains the query, capped at limit. */
    public static int[] search(String query, int limit) {
        String q = flatten(query == null ? "" : query.trim());
        if (q.length() == 0) {
            return new int[0];
        }
        int[] hits = new int[Math.min(limit, texts.length)];
        int n = 0;
        for (int i = 0; i < texts.length && n < hits.length; i++) {
            if (flat[i].indexOf(q) >= 0) {
                hits[n++] = i;
            }
        }
        int[] out = new int[n];
        System.arraycopy(hits, 0, out, 0, n);
        return out;
    }

    /** ١٣ قسم: كل باب من أبواب حصن المسلم جوّه القسم اللي يناسبه. */
    private static final String[] SECTION_NAMES = {
            "أذكار الصباح والمساء", "الاستيقاظ والنوم", "اللباس والطهارة", "البيت والمسجد", "الصلاة والقرآن", "الهم والكرب والخوف", "المرض والموت", "الطعام والصيام والطبيعة", "الأسرة والزواج", "المجالس والآداب", "السفر والحج", "الذكر والاستغفار", "الوتر وأدعية جامعة"
    };

    /** فهارس الأبواب (٠ لـ١٣١) اللي في كل قسم. */
    private static final int[][] SECTION_CHAPTERS = {
            {26},
            {0, 27, 28, 29, 30},
            {1, 2, 3, 4, 5, 6, 7, 8},
            {9, 10, 11, 12, 13, 14},
            {15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 41},
            {33, 34, 35, 36, 37, 38, 39, 40, 42, 43, 44, 45, 91, 105, 125},
            {46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 123, 124},
            {60, 61, 62, 63, 64, 65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77},
            {78, 79, 80, 81, 82},
            {83, 84, 85, 86, 87, 88, 89, 90, 92, 93, 107, 108, 109, 110, 111, 112, 113},
            {94, 95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 114, 115, 116, 117, 118, 119, 120},
            {106, 121, 122, 126, 127, 128, 129, 130, 131},
            {31, 32},
    };

    public static int sectionCount() {
        return SECTION_NAMES.length;
    }

    public static String sectionName(int s) {
        return SECTION_NAMES[Math.max(0, Math.min(SECTION_NAMES.length - 1, s))];
    }

    /** فهارس الأبواب اللي في القسم. */
    public static int[] sectionChapters(int s) {
        return SECTION_CHAPTERS[Math.max(0, Math.min(SECTION_CHAPTERS.length - 1, s))];
    }

    public static int sectionItemCount(int s) {
        int[] list = sectionChapters(s);
        int n = 0;
        for (int i = 0; i < list.length; i++) {
            n += chapter(list[i]).count;
        }
        return n;
    }

    /** القسم اللي فيه باب معيّن، أو ٠ لو مفيش. */
    public static int sectionOfChapter(int chapterIndex) {
        for (int s = 0; s < SECTION_CHAPTERS.length; s++) {
            int[] list = SECTION_CHAPTERS[s];
            for (int i = 0; i < list.length; i++) {
                if (list[i] == chapterIndex) {
                    return s;
                }
            }
        }
        return 0;
    }
}
