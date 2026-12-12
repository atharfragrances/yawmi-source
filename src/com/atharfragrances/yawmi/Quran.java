package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Offline Quran text (Tanzil Project, verbatim) with the page, juz and sura index.
 * Everything is read from assets/quran on the device.
 */
public final class Quran {

    public static final int VERSES = 6236;
    public static final int PAGES = 604;
    public static final int SURAS = 114;

    private static String[] verses;
    private static String[] suraNames;
    private static int[] suraAyas;
    private static String[] suraType;
    private static int[] suraStart;
    private static int[] pageStart;
    private static int[] juzStart;

    private Quran() {
    }

    public static synchronized void load(Context c) throws Exception {
        if (verses != null) {
            return;
        }
        InputStream indexIn = c.getAssets().open("quran/index.json");
        byte[] indexBytes = readAll(indexIn);
        JSONObject index = new JSONObject(new String(indexBytes, "UTF-8"));

        JSONArray sura = index.getJSONArray("sura");
        suraNames = new String[SURAS];
        suraAyas = new int[SURAS];
        suraType = new String[SURAS];
        suraStart = new int[SURAS];
        int running = 0;
        for (int i = 0; i < SURAS; i++) {
            JSONArray row = sura.getJSONArray(i);
            suraNames[i] = row.getString(0);
            suraAyas[i] = row.getInt(1);
            suraType[i] = row.getString(2);
            suraStart[i] = running;
            running += suraAyas[i];
        }

        JSONArray pages = index.getJSONArray("page");
        pageStart = new int[PAGES];
        for (int i = 0; i < PAGES; i++) {
            JSONArray row = pages.getJSONArray(i);
            pageStart[i] = verseIndex(row.getInt(0), row.getInt(1));
        }

        JSONArray juz = index.getJSONArray("juz");
        juzStart = new int[30];
        for (int i = 0; i < 30; i++) {
            JSONArray row = juz.getJSONArray(i);
            juzStart[i] = verseIndex(row.getInt(0), row.getInt(1));
        }

        InputStream textIn = c.getAssets().open("quran/uthmani.txt");
        BufferedReader reader = new BufferedReader(new InputStreamReader(textIn, "UTF-8"));
        String[] tmp = new String[VERSES];
        int count = 0;
        String line;
        while ((line = reader.readLine()) != null) {
            if (count < VERSES) {
                tmp[count++] = line;
            }
        }
        reader.close();
        if (count != VERSES) {
            throw new Exception("Quran text has " + count + " verses");
        }
        verses = tmp;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = in.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        in.close();
        return buffer.toByteArray();
    }

    public static boolean ready() {
        return verses != null;
    }

    /** 1-based sura and ayah to a 0-based verse index. */
    public static int verseIndex(int sura, int ayah) {
        int s = Math.max(1, Math.min(SURAS, sura)) - 1;
        int a = Math.max(1, Math.min(suraAyas[s], ayah)) - 1;
        return suraStart[s] + a;
    }

    public static String text(int verse) {
        if (verses == null || verse < 0 || verse >= verses.length) {
            return "";
        }
        return verses[verse];
    }

    public static int suraOf(int verse) {
        int lo = 0;
        int hi = SURAS - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (suraStart[mid] <= verse) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo + 1;
    }

    public static int ayahOf(int verse) {
        int sura = suraOf(verse);
        return verse - suraStart[sura - 1] + 1;
    }

    public static int pageOf(int verse) {
        int lo = 0;
        int hi = PAGES - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (pageStart[mid] <= verse) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo + 1;
    }

    public static int juzOf(int verse) {
        int lo = 0;
        int hi = 29;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (juzStart[mid] <= verse) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo + 1;
    }

    public static int pageStartVerse(int page) {
        int p = Math.max(1, Math.min(PAGES, page));
        return pageStart[p - 1];
    }

    public static int pageEndVerse(int page) {
        int p = Math.max(1, Math.min(PAGES, page));
        return p >= PAGES ? VERSES : pageStart[p];
    }

    public static int juzStartVerse(int juz) {
        int j = Math.max(1, Math.min(30, juz));
        return juzStart[j - 1];
    }

    public static int pageOfSura(int sura) {
        return pageOf(verseIndex(sura, 1));
    }

    public static String suraName(int sura) {
        int s = Math.max(1, Math.min(SURAS, sura));
        return suraNames[s - 1];
    }

    public static int suraAyas(int sura) {
        int s = Math.max(1, Math.min(SURAS, sura));
        return suraAyas[s - 1];
    }

    public static String suraType(int sura) {
        int s = Math.max(1, Math.min(SURAS, sura));
        return "Meccan".equals(suraType[s - 1]) ? "مكية" : "مدنية";
    }

    public static String arabicNumber(int n) {
        String digits = "٠١٢٣٤٥٦٧٨٩";
        StringBuilder sb = new StringBuilder();
        String s = String.valueOf(n);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            sb.append(ch >= '0' && ch <= '9' ? digits.charAt(ch - '0') : ch);
        }
        return sb.toString();
    }
}
