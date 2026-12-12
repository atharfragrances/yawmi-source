package com.atharfragrances.yawmi;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * معاني الكلمات والصرف والإعراب.
 *
 * المصادر: «الموسوعة القرآنية» quranpedia.net (إصدار ٢٠٢٦-١٢-٠١) —
 * التحليل الصرفي أصله Quranic Arabic Corpus، ومعاني الكلمات من كتب غريب القرآن،
 * والإعراب من «إعراب القرآن» لابن النحاس. قاعدة البيانات في assets/quran/words.db
 * وبتتنسخ لمساحة التطبيق أول مرة.
 */
public final class QuranWords {

    private static SQLiteDatabase db;
    private static boolean opening;

    public static final class Word {
        public int n;
        public int start = -1;
        public int end = -1;
        public String form = "";
        public String root = "";
        public String pos = "";
        public String descr = "";
        public String tr = "";
        public String lemma = "";
        public String infl = "";
    }

    private QuranWords() {
    }

    public static synchronized void open(Context c) {
        if (db != null) {
            return;
        }
        try {
            File target = new File(c.getFilesDir(), "quran-words.db");
            long assetSize = assetLength(c);
            if (!target.exists() || target.length() != assetSize) {
                InputStream in = c.getAssets().open("quran/words.db");
                OutputStream out = new FileOutputStream(target);
                byte[] buf = new byte[65536];
                int read;
                while ((read = in.read(buf)) > 0) {
                    out.write(buf, 0, read);
                }
                out.close();
                in.close();
            }
            db = SQLiteDatabase.openDatabase(target.getPath(), null, SQLiteDatabase.OPEN_READONLY);
        } catch (Exception e) {
            db = null;
        }
    }

    /** يفتح قاعدة الكلمات في الخلفية من غير ما يجمّد الشاشة، وينادي whenReady لما تبقى جاهزة. */
    public static void openAsync(final Context c, final Runnable whenReady) {
        if (db != null) {
            if (whenReady != null) {
                whenReady.run();
            }
            return;
        }
        if (opening) {
            return;
        }
        opening = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                open(c);
                opening = false;
                if (whenReady != null) {
                    whenReady.run();
                }
            }
        });
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static long assetLength(Context c) {
        try {
            return c.getAssets().openFd("quran/words.db").getLength();
        } catch (Exception e) {
            return -1;
        }
    }

    public static boolean ready() {
        return db != null;
    }

    /** كل كلمات آية واحدة بمواضعها في نص المصحف (نفس ترتيب فهرس المصحف). */
    public static Word[] words(int sura, int aya) {
        if (db == null) {
            return new Word[0];
        }
        Cursor c = null;
        java.util.ArrayList<Word> out = new java.util.ArrayList<Word>();
        try {
            c = db.rawQuery("SELECT n, form, root, pos, descr, tr, lemma, infl, st, en FROM word"
                            + " WHERE sura=? AND aya=? ORDER BY n",
                    new String[]{String.valueOf(sura), String.valueOf(aya)});
            while (c.moveToNext()) {
                Word w = new Word();
                w.n = c.getInt(0);
                w.form = c.getString(1) == null ? "" : c.getString(1);
                w.root = c.getString(2) == null ? "" : c.getString(2);
                w.pos = c.getString(3) == null ? "" : c.getString(3);
                w.descr = c.getString(4) == null ? "" : c.getString(4);
                w.tr = c.getString(5) == null ? "" : c.getString(5);
                w.lemma = c.getString(6) == null ? "" : c.getString(6);
                w.infl = c.getString(7) == null ? "" : c.getString(7);
                w.start = c.getInt(8);
                w.end = c.getInt(9);
                out.add(w);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return out.toArray(new Word[0]);
    }

    /** {form, root, pos, descr} أو null. */
    public static String[] word(int sura, int aya, int n) {
        if (db == null) {
            return null;
        }
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT form, root, pos, descr FROM word WHERE sura=? AND aya=? AND n=?",
                    new String[]{String.valueOf(sura), String.valueOf(aya), String.valueOf(n)});
            if (c.moveToFirst()) {
                return new String[]{c.getString(0), c.getString(1), c.getString(2), c.getString(3)};
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return null;
    }

    public static String e3rab(int sura, int aya) {
        if (db == null) {
            return "";
        }
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT e3rab FROM ayah WHERE sura=? AND aya=?",
                    new String[]{String.valueOf(sura), String.valueOf(aya)});
            if (c.moveToFirst()) {
                return c.getString(0);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return "";
    }

    /** معنى الكلمة من كتب غريب القرآن، وإلا نص فاضي. */
    public static String meaning(int sura, int aya, String form) {
        if (db == null || form == null) {
            return "";
        }
        String target = Adhkar.flatten(form);
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT txt, mean FROM mean WHERE sura=? AND aya=?",
                    new String[]{String.valueOf(sura), String.valueOf(aya)});
            String loose = "";
            while (c.moveToNext()) {
                String txt = c.getString(0);
                String mean = c.getString(1);
                if (Adhkar.flatten(txt).equals(target)) {
                    return mean;
                }
                if (loose.length() == 0 && Adhkar.flatten(txt).contains(target)) {
                    loose = mean;
                }
            }
            return loose;
        } catch (Exception ignored) {
            return "";
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    /** تفسير الآية (التفسير الميسر) من قاعدة البيانات، وإلا نص فاضي. */
    public static String tafsir(int sura, int aya) {
        return one("SELECT txt FROM tafsir WHERE sura=? AND aya=?",
                new String[]{String.valueOf(sura), String.valueOf(aya)});
    }

    /** إعراب الكلمة الواحدة (Quranic Treebank) — لكل جزء من الكلمة نوعه وموقعه. */
    public static String irab(int sura, int aya, int n) {
        return one("SELECT txt FROM irab WHERE sura=? AND aya=? AND n=?",
                new String[]{String.valueOf(sura), String.valueOf(aya), String.valueOf(n)});
    }

    private static String one(String sql, String[] args) {
        if (db == null) {
            return "";
        }
        Cursor c = null;
        try {
            c = db.rawQuery(sql, args);
            if (c.moveToFirst()) {
                String v = c.getString(0);
                return v == null ? "" : v;
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return "";
    }
}
