package com.atharfragrances.yawmi;

import android.content.Context;
import android.content.Intent;

import java.io.File;

/**
 * تحميل التلاوات على الموبايل: كل قارئ في فولدر باسم الـid بتاعه،
 * والتحميل نفسه شغال في DownloadService عشان يكمّل والتطبيق مقفول.
 */
public final class Downloads {

    /** حالة التحميل اللي الشاشات بتقراها (بتتكتب من الـservice). */
    public static volatile boolean running;
    public static volatile boolean paused;
    public static volatile String activeId = "";
    public static volatile boolean activeSmall = true;
    public static volatile int done;
    public static volatile int total;
    public static volatile long bytesDone;
    public static volatile long bytesTotal;
    public static volatile String error;

    public static final String PREFS = "downloads";
    public static final String KEY_QUEUE = "queue";

    private Downloads() {
    }

    public static void resetState() {
        running = false;
        paused = false;
        activeId = "";
        done = 0;
        total = 0;
        bytesDone = 0;
        bytesTotal = 0;
        error = null;
    }

    public static File dir(Context c, String reciterId) {
        File base = c.getExternalFilesDir(null);
        if (base == null) {
            base = c.getFilesDir();
        }
        File dir = new File(base, "audio/" + reciterId);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File file(Context c, String reciterId, int surah) {
        return new File(dir(c, reciterId), (surah < 10 ? "00" : surah < 100 ? "0" : "") + surah + ".mp3");
    }

    public static boolean isDownloaded(Context c, String reciterId, int surah) {
        File f = file(c, reciterId, surah);
        return f.exists() && f.length() > 50000;
    }

    public static int downloadedCount(Context c, int reciterIndex) {
        Reciters.Item it = Reciters.get(reciterIndex);
        int n = 0;
        for (int i = 0; i < it.surahs.length; i++) {
            if (isDownloaded(c, it.id, it.surahs[i])) {
                n++;
            }
        }
        return n;
    }

    public static long downloadedBytes(Context c, int reciterIndex) {
        Reciters.Item it = Reciters.get(reciterIndex);
        long total = 0;
        for (int i = 0; i < it.surahs.length; i++) {
            File f = file(c, it.id, it.surahs[i]);
            if (f.exists()) {
                total += f.length();
            }
        }
        return total;
    }

    public static long allBytes(Context c) {
        long total = 0;
        for (int i = 0; i < Reciters.count(); i++) {
            total += downloadedBytes(c, i);
        }
        return total;
    }

    public static void deleteReciter(Context c, int reciterIndex) {
        File dir = dir(c, Reciters.get(reciterIndex).id);
        File[] files = dir.listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                files[i].delete();
            }
        }
    }

    public static void deleteSurah(Context c, String reciterId, int surah) {
        file(c, reciterId, surah).delete();
        new File(file(c, reciterId, surah).getAbsolutePath() + ".part").delete();
    }

    public static void deleteAll(Context c) {
        File base = c.getExternalFilesDir(null);
        if (base == null) {
            base = c.getFilesDir();
        }
        File root = new File(base, "audio");
        File[] dirs = root.listFiles();
        if (dirs == null) {
            return;
        }
        for (int i = 0; i < dirs.length; i++) {
            File[] files = dirs[i].listFiles();
            if (files != null) {
                for (int j = 0; j < files.length; j++) {
                    files[j].delete();
                }
            }
            dirs[i].delete();
        }
    }

    /** السور اللي لسه ما اتحمّلتش عند قارئ معيّن. */
    public static int[] missing(Context c, int reciterIndex) {
        Reciters.Item it = Reciters.get(reciterIndex);
        int[] tmp = new int[it.surahs.length];
        int n = 0;
        for (int i = 0; i < it.surahs.length; i++) {
            if (!isDownloaded(c, it.id, it.surahs[i])) {
                tmp[n++] = it.surahs[i];
            }
        }
        int[] out = new int[n];
        System.arraycopy(tmp, 0, out, 0, n);
        return out;
    }

    /** سور جزء معيّن (من ١ لـ٣٠). */
    public static int[] juzSurahs(int juz) {
        int j = Math.max(1, Math.min(30, juz));
        int startVerse = Quran.juzStartVerse(j);
        int endVerse = j >= 30 ? Quran.VERSES - 1 : Quran.juzStartVerse(j + 1) - 1;
        int from = Quran.suraOf(startVerse);
        int to = Quran.suraOf(endVerse);
        int[] out = new int[to - from + 1];
        for (int i = 0; i < out.length; i++) {
            out[i] = from + i;
        }
        return out;
    }

    public static String juzLabel(int juz) {
        return "الجزء " + Quran.arabicNumber(juz);
    }

    // ------------------------------------------------------------- controls

    private static void send(Context c, String action, int reciterIndex, int[] surahs, boolean small) {
        Intent i = new Intent(c, DownloadService.class);
        i.setAction(action);
        if (surahs != null) {
            i.putExtra(DownloadService.EXTRA_RECITER, Reciters.get(reciterIndex).id);
            i.putExtra(DownloadService.EXTRA_SURAHS, surahs);
            i.putExtra(DownloadService.EXTRA_SMALL, small);
        }
        c.startService(i);
    }

    public static void startAll(Context c, int reciterIndex, boolean small) {
        int[] all = missing(c, reciterIndex);
        if (all.length == 0) {
            return;
        }
        send(c, DownloadService.ACTION_START, reciterIndex, all, small);
    }

    public static void startSurahs(Context c, int reciterIndex, int[] surahs, boolean small) {
        if (surahs == null || surahs.length == 0) {
            return;
        }
        send(c, DownloadService.ACTION_START, reciterIndex, surahs, small);
    }

    public static void startJuz(Context c, int reciterIndex, int juz, boolean small) {
        startSurahs(c, reciterIndex, juzSurahs(juz), small);
    }

    public static void pause(Context c) {
        send(c, DownloadService.ACTION_PAUSE, 0, null, true);
    }

    public static void resume(Context c) {
        send(c, DownloadService.ACTION_RESUME, 0, null, true);
    }

    public static void cancel(Context c) {
        send(c, DownloadService.ACTION_CANCEL, 0, null, true);
    }

    public static String size(long bytes) {
        if (bytes <= 0) {
            return "٠ ميجا";
        }
        double mb = bytes / 1048576.0;
        if (mb >= 1024) {
            return Quran.arabicNumber((int) Math.round(mb / 1024.0)) + " جيجا";
        }
        return Quran.arabicNumber((int) Math.round(mb)) + " ميجا";
    }
}
