package com.atharfragrances.yawmi;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.util.List;

/** التفاسير المحمّلة على الجهاز: ملف SQLite لكل تفسير. */
public final class TafsirStore {

    public static final int VERSES = 6236;

    private TafsirStore() {
    }

    static File dir(Context c) {
        File d = new File(c.getFilesDir(), "tafsir");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File file(Context c, int id) {
        return new File(dir(c), "tafsir_" + id + ".db");
    }

    private static SQLiteDatabase open(Context c, int id) {
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(file(c, id), null);
        db.execSQL("CREATE TABLE IF NOT EXISTS t (sura INTEGER NOT NULL, aya INTEGER NOT NULL, text TEXT NOT NULL, PRIMARY KEY (sura, aya))");
        return db;
    }

    public static long bytes(Context c, int id) {
        File f = file(c, id);
        return f.exists() ? f.length() : 0;
    }

    public static int count(Context c, int id) {
        if (!file(c, id).exists()) {
            return 0;
        }
        SQLiteDatabase db = null;
        try {
            db = open(c, id);
            Cursor cur = db.rawQuery("SELECT COUNT(*) FROM t", null);
            int n = cur.moveToFirst() ? cur.getInt(0) : 0;
            cur.close();
            return n;
        } catch (Exception e) {
            return 0;
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }

    public static int countSura(Context c, int id, int sura) {
        if (!file(c, id).exists()) {
            return 0;
        }
        SQLiteDatabase db = null;
        try {
            db = open(c, id);
            Cursor cur = db.rawQuery("SELECT COUNT(*) FROM t WHERE sura = ?",
                    new String[]{String.valueOf(sura)});
            int n = cur.moveToFirst() ? cur.getInt(0) : 0;
            cur.close();
            return n;
        } catch (Exception e) {
            return 0;
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }

    /** النص المحلي لو موجود، وإلا null. */
    public static String get(Context c, int id, int sura, int aya) {
        if (!file(c, id).exists()) {
            return null;
        }
        SQLiteDatabase db = null;
        try {
            db = open(c, id);
            Cursor cur = db.rawQuery("SELECT text FROM t WHERE sura = ? AND aya = ?",
                    new String[]{String.valueOf(sura), String.valueOf(aya)});
            String out = cur.moveToFirst() ? cur.getString(0) : null;
            cur.close();
            return out;
        } catch (Exception e) {
            return null;
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }

    /** rows: كل صف {sura, aya, text}. */
    public static void put(Context c, int id, List<String[]> rows) {
        SQLiteDatabase db = null;
        try {
            db = open(c, id);
            db.beginTransaction();
            for (int i = 0; i < rows.size(); i++) {
                String[] row = rows.get(i);
                ContentValues v = new ContentValues();
                v.put("sura", Integer.parseInt(row[0]));
                v.put("aya", Integer.parseInt(row[1]));
                v.put("text", row[2]);
                db.insertWithOnConflict("t", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } catch (Exception ignored) {
            // a broken write leaves the file partially filled; the next run fills the rest
        } finally {
            if (db != null) {
                try {
                    db.endTransaction();
                } catch (Exception ignored) {
                }
                db.close();
            }
        }
    }

    public static void delete(Context c, int id) {
        File f = file(c, id);
        if (f.exists()) {
            f.delete();
        }
        File wal = new File(f.getPath() + "-wal");
        if (wal.exists()) {
            wal.delete();
        }
        File shm = new File(f.getPath() + "-shm");
        if (shm.exists()) {
            shm.delete();
        }
    }
}
