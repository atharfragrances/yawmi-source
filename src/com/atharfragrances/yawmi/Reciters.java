package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * جدول القرّاء من assets/audio/reciters.json.
 * مفيش أي تسجيل جوه التطبيق: كل حاجة بتتقرا من المصدر وقت التشغيل،
 * والقارئ اللي downloadable=false بيتسمع بث بس (شروط المصدر).
 */
public final class Reciters {

    public static final class Item {
        public String id = "";
        public String name = "";
        public String nameEn = "";
        public String rewaya = "";
        public String source = "";
        public String sourceUrl = "";
        public String credit = "";
        public String link = "";
        public String base = "";
        public String template = "";
        public String template64 = "";
        public boolean downloadable = true;
        public int moshaf;
        public int[] surahs = new int[0];
        public long[] full;
        public long[] k64;
        public int[] trackSurah;
        public String[] trackFile;

        public boolean partial() {
            return surahs.length < 114;
        }
    }

    private static Item[] items;

    private Reciters() {
    }

    public static synchronized void load(Context c) throws Exception {
        if (items != null) {
            return;
        }
        InputStream in = c.getAssets().open("audio/reciters.json");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = in.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        in.close();
        JSONObject root = new JSONObject(new String(buffer.toByteArray(), "UTF-8"));
        JSONArray list = root.getJSONArray("reciters");
        Item[] out = new Item[list.length()];
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.getJSONObject(i);
            Item it = new Item();
            it.id = o.optString("id", "");
            it.name = o.optString("name", "");
            it.nameEn = o.optString("name_en", "");
            it.rewaya = o.optString("rewaya", "");
            it.source = o.optString("source", "");
            it.sourceUrl = o.optString("source_url", "");
            it.credit = o.optString("credit", "");
            it.link = o.optString("link", "");
            it.base = o.optString("base", "");
            it.template = o.optString("template", "");
            it.template64 = o.optString("template_64k", "");
            it.downloadable = o.optBoolean("downloadable", true);
            it.moshaf = o.optInt("moshaf", 0);

            JSONArray surahs = o.optJSONArray("surahs");
            if (surahs != null) {
                it.surahs = new int[surahs.length()];
                for (int j = 0; j < surahs.length(); j++) {
                    it.surahs[j] = surahs.getInt(j);
                }
            }
            JSONArray tracks = o.optJSONArray("tracks");
            if (tracks != null) {
                it.trackSurah = new int[tracks.length()];
                it.trackFile = new String[tracks.length()];
                for (int j = 0; j < tracks.length(); j++) {
                    JSONObject t = tracks.getJSONObject(j);
                    it.trackSurah[j] = t.getInt("surah");
                    it.trackFile[j] = t.getString("file");
                }
                if (it.surahs.length == 0) {
                    it.surahs = new int[it.trackSurah.length];
                    System.arraycopy(it.trackSurah, 0, it.surahs, 0, it.trackSurah.length);
                }
            }
            JSONObject bytes = o.optJSONObject("bytes");
            if (bytes != null) {
                it.full = longs(bytes.optJSONArray("full"));
                it.k64 = longs(bytes.optJSONArray("k64"));
            }
            out[i] = it;
        }
        items = out;
    }

    private static long[] longs(JSONArray a) {
        if (a == null) {
            return null;
        }
        long[] v = new long[a.length()];
        for (int i = 0; i < a.length(); i++) {
            v[i] = a.optLong(i, 0);
        }
        return v;
    }

    public static boolean ready() {
        return items != null;
    }

    public static int count() {
        return items == null ? 0 : items.length;
    }

    public static Item get(int i) {
        if (items == null || items.length == 0) {
            return new Item();
        }
        return items[Math.max(0, Math.min(items.length - 1, i))];
    }

    public static int indexOf(String id) {
        if (items == null || id == null) {
            return 0;
        }
        for (int i = 0; i < items.length; i++) {
            if (id.equals(items[i].id)) {
                return i;
            }
        }
        return 0;
    }

    public static boolean has(int reciter, int surah) {
        Item it = get(reciter);
        for (int i = 0; i < it.surahs.length; i++) {
            if (it.surahs[i] == surah) {
                return true;
            }
        }
        return false;
    }

    private static String pad(int n, int width) {
        String s = String.valueOf(n);
        while (s.length() < width) {
            s = "0" + s;
        }
        return s;
    }

    public static String url(int reciter, int surah, boolean small) {
        Item it = get(reciter);
        int s = Math.max(1, Math.min(114, surah));
        if (it.trackSurah != null) {
            for (int i = 0; i < it.trackSurah.length; i++) {
                if (it.trackSurah[i] == s) {
                    return it.base + it.trackFile[i];
                }
            }
            return it.base + pad(s, 3) + ".mp3";
        }
        String t = it.template;
        if (small && it.template64.length() > 0) {
            t = it.template64;
        }
        if (t.length() == 0) {
            t = "{surah3}.mp3";
        }
        String u = it.base + t;
        u = u.replace("{surah3}", pad(s, 3));
        u = u.replace("{surah2}", pad(s, 2));
        u = u.replace("{surah}", String.valueOf(s));
        return u;
    }

    /** Bytes for one surah, 0 when the table has no size for it. */
    public static long bytes(int reciter, int surah, boolean small) {
        Item it = get(reciter);
        long[] arr = small ? it.k64 : it.full;
        if (arr == null) {
            arr = small ? it.full : it.k64;
        }
        if (arr == null) {
            return 0;
        }
        for (int i = 0; i < it.surahs.length && i < arr.length; i++) {
            if (it.surahs[i] == surah) {
                return Math.max(0, arr[i]);
            }
        }
        return 0;
    }

    public static long totalBytes(int reciter, boolean small) {
        Item it = get(reciter);
        long[] arr = small ? it.k64 : it.full;
        if (arr == null) {
            arr = small ? it.full : it.k64;
        }
        if (arr == null) {
            return 0;
        }
        long total = 0;
        for (int i = 0; i < arr.length; i++) {
            total += Math.max(0, arr[i]);
        }
        return total;
    }

    public static int[] surahs(int reciter) {
        return get(reciter).surahs;
    }

    public static List<Integer> surahList(int reciter) {
        List<Integer> out = new ArrayList<Integer>();
        int[] arr = get(reciter).surahs;
        for (int i = 0; i < arr.length; i++) {
            out.add(Integer.valueOf(arr[i]));
        }
        return out;
    }
}
