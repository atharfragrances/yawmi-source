package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * التجويد: تلوين نص المصحف بقواعد التجويد.
 *
 * البيانات محسوبة مسبقاً: ١١٣٬٦١١ تعليق على ٦٢٣٦ آية من مشروع
 * «Quran Tajweed Engine» (TheAbubakrAbu، رخصة MIT)، وكتالوج القواعد وألوانها
 * وشرحها من نفس المشروع. الملفان المولّدان في assets/quran:
 * tajweed.json (القواعد + مواضع التلوين لكل آية) و tajweed_text.txt (نفس النص
 * اللي المواضع محسوبة عليه، فالإزاحة بتطابق من غير أي تخمين).
 */
public final class Tajweed {

    public static final class Rule {
        public final String id;
        public final String ar;
        public final String en;
        public final String color;
        public final String desc;
        public final String section;
        public final int colorInt;

        Rule(String id, String ar, String en, String color, String desc, String section) {
            this.id = id;
            this.ar = ar;
            this.en = en;
            this.color = color;
            this.desc = desc;
            this.section = section;
            this.colorInt = parseColor(color);
        }

        private static int parseColor(String hex) {
            try {
                String h = hex.startsWith("#") ? hex.substring(1) : hex;
                if (h.length() == 6) {
                    return 0xFF000000 | Integer.parseInt(h, 16);
                }
            } catch (Exception ignored) {
            }
            return 0xFF8B806B;
        }
    }

    private static Rule[] rules;
    private static String[] verses;
    private static String[] texts;
    private static int cacheVerse = -1;
    private static int[] cacheSpans = new int[0];

    private Tajweed() {
    }

    public static synchronized void load(Context c) throws Exception {
        if (verses != null) {
            return;
        }
        InputStream in = c.getAssets().open("quran/tajweed.json");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[16384];
        int read;
        while ((read = in.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        in.close();
        JSONObject root = new JSONObject(new String(buffer.toByteArray(), "UTF-8"));

        JSONArray rs = root.getJSONArray("rules");
        Rule[] list = new Rule[rs.length()];
        for (int i = 0; i < rs.length(); i++) {
            JSONObject o = rs.getJSONObject(i);
            list[i] = new Rule(o.optString("id", ""), o.optString("ar", ""), o.optString("en", ""),
                    o.optString("color", "#B4B4B4"), o.optString("desc", ""), o.optString("section", ""));
        }
        rules = list;

        JSONArray vs = root.getJSONArray("verses");
        verses = new String[vs.length()];
        for (int i = 0; i < vs.length(); i++) {
            verses[i] = vs.optString(i, "");
        }

        String[] tmp = new String[verses.length];
        InputStream tin = c.getAssets().open("quran/tajweed_text.txt");
        BufferedReader reader = new BufferedReader(new InputStreamReader(tin, "UTF-8"));
        int n = 0;
        String line;
        while ((line = reader.readLine()) != null && n < tmp.length) {
            tmp[n++] = line;
        }
        reader.close();
        if (n != tmp.length) {
            throw new Exception("tajweed text has " + n + " verses");
        }
        texts = tmp;
    }

    public static boolean ready() {
        return verses != null && texts != null;
    }

    public static int ruleCount() {
        return rules == null ? 0 : rules.length;
    }

    public static Rule rule(int index) {
        if (rules == null || rules.length == 0) {
            return null;
        }
        return rules[Math.max(0, Math.min(rules.length - 1, index))];
    }

    /** نص الآية اللي التلوين متحسوب عليه (نفس ترتيب فهرس المصحف). */
    public static String text(int verse) {
        if (texts == null || verse < 0 || verse >= texts.length) {
            return "";
        }
        return texts[verse];
    }

    /** {start, end, ruleIndex} لكل مقطع ملوّن في الآية. */
    public static int[] spans(int verse) {
        if (verses == null || verse < 0 || verse >= verses.length) {
            return new int[0];
        }
        if (verse == cacheVerse) {
            return cacheSpans;
        }
        String raw = verses[verse];
        if (raw == null || raw.length() == 0) {
            cacheVerse = verse;
            cacheSpans = new int[0];
            return cacheSpans;
        }
        String[] parts = raw.split(";");
        int[] out = new int[parts.length * 3];
        int k = 0;
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            int c1 = part.indexOf(',');
            if (c1 <= 0) {
                continue;
            }
            int c2 = part.indexOf(',', c1 + 1);
            if (c2 <= c1) {
                continue;
            }
            try {
                out[k++] = Integer.parseInt(part.substring(0, c1));
                out[k++] = Integer.parseInt(part.substring(c1 + 1, c2));
                out[k++] = Integer.parseInt(part.substring(c2 + 1));
            } catch (Exception ignored) {
            }
        }
        int[] trimmed = new int[k];
        System.arraycopy(out, 0, trimmed, 0, k);
        cacheVerse = verse;
        cacheSpans = trimmed;
        return cacheSpans;
    }

    /** الألوان اللي ظاهرة في الآية، من غير تكرار. */
    public static int[] rulesIn(int from, int to) {
        boolean[] seen = new boolean[ruleCount()];
        for (int v = from; v < to; v++) {
            int[] s = spans(v);
            for (int i = 2; i < s.length; i += 3) {
                if (s[i] >= 0 && s[i] < seen.length) {
                    seen[s[i]] = true;
                }
            }
        }
        int n = 0;
        for (int i = 0; i < seen.length; i++) {
            if (seen[i]) {
                n++;
            }
        }
        int[] out = new int[n];
        int k = 0;
        for (int i = 0; i < seen.length; i++) {
            if (seen[i]) {
                out[k++] = i;
            }
        }
        return out;
    }
}
