package com.atharfragrances.yawmi;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class Db extends SQLiteOpenHelper {

    public static final int NONE = 0, ONTIME = 1, JAMAA = 2, LATE = 3, QADA = 4;
    public static final String[] STATUS_NAMES = {"لم يُسجّل", "في وقتها", "جماعة", "متأخرة", "قضاء"};
    public static final String[] PAUSE_NAMES = {"حيض", "نفاس", "مرض", "سفر"};

    public static class Pause {
        public long id;
        public String from;
        public String to;
        public int reason;

        public Pause(long id, String from, String to, int reason) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.reason = reason;
        }
    }

    public Db(Context c) {
        super(c, "yawmi.db", null, 3);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE log (day TEXT NOT NULL, prayer INTEGER NOT NULL, status INTEGER NOT NULL, ts INTEGER NOT NULL, PRIMARY KEY (day, prayer))");
        db.execSQL("CREATE TABLE pause (id INTEGER PRIMARY KEY AUTOINCREMENT, from_day TEXT NOT NULL, to_day TEXT NOT NULL, reason INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE ward (day TEXT PRIMARY KEY, page INTEGER NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE mark (id INTEGER PRIMARY KEY AUTOINCREMENT, page INTEGER NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE dhikr (day TEXT NOT NULL, key TEXT NOT NULL, count INTEGER NOT NULL, PRIMARY KEY (day, key))");
        createPhase2Tables(db);
        createWakeTable(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createPhase2Tables(db);
        }
        if (oldVersion < 3) {
            createWakeTable(db);
        }
    }

    private static void createWakeTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS wake (day TEXT PRIMARY KEY, state INTEGER NOT NULL, ts INTEGER NOT NULL)");
    }

    /** 1 = woke up on time, 2 = missed. */
    public void setWake(String day, int state) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("state", state);
        v.put("ts", System.currentTimeMillis());
        db.insertWithOnConflict("wake", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int wakeState(String day) {
        Cursor cu = getReadableDatabase().rawQuery("SELECT state FROM wake WHERE day = ?", new String[]{day});
        int out = 0;
        if (cu.moveToFirst()) {
            out = cu.getInt(0);
        }
        cu.close();
        return out;
    }

    /** {woke up, missed} */
    public int[] wakeStats() {
        Cursor cu = getReadableDatabase().rawQuery("SELECT state, COUNT(*) FROM wake GROUP BY state", null);
        int[] out = new int[2];
        while (cu.moveToNext()) {
            int state = cu.getInt(0);
            int count = cu.getInt(1);
            if (state == 1) {
                out[0] += count;
            } else if (state == 2) {
                out[1] += count;
            }
        }
        cu.close();
        return out;
    }

    public int wakeStreak() {
        int streak = 0;
        String day = Days.today();
        if (wakeState(day) != 1) {
            day = Days.add(day, -1);
        }
        for (int i = 0; i < 400; i++) {
            if (wakeState(day) != 1) {
                break;
            }
            streak++;
            day = Days.add(day, -1);
        }
        return streak;
    }

    private static void createPhase2Tables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS fast (day TEXT PRIMARY KEY, kind INTEGER NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS weight (day TEXT PRIMARY KEY, kg REAL NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS exercise (day TEXT PRIMARY KEY, minutes INTEGER NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS reading (day TEXT PRIMARY KEY, minutes INTEGER NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS task (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, day TEXT NOT NULL, done INTEGER NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS family (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, last_visit TEXT NOT NULL, cadence INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS ayahmark (sura INTEGER NOT NULL, aya INTEGER NOT NULL, ts INTEGER NOT NULL, PRIMARY KEY (sura, aya))");
    }

    public void setStatus(String day, int prayer, int status) {
        SQLiteDatabase db = getWritableDatabase();
        if (status == NONE) {
            db.delete("log", "day = ? AND prayer = ?", new String[]{day, String.valueOf(prayer)});
            return;
        }
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("prayer", prayer);
        v.put("status", status);
        v.put("ts", System.currentTimeMillis());
        db.insertWithOnConflict("log", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int status(String day, int prayer) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT status FROM log WHERE day = ? AND prayer = ?", new String[]{day, String.valueOf(prayer)});
        int out = NONE;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public int[] statuses(String day) {
        int[] out = new int[5];
        Cursor c = getReadableDatabase().rawQuery("SELECT prayer, status FROM log WHERE day = ?", new String[]{day});
        while (c.moveToNext()) {
            int p = c.getInt(0);
            if (p >= 0 && p < 5) {
                out[p] = c.getInt(1);
            }
        }
        c.close();
        return out;
    }

    public int loggedCount(String day) {
        int[] s = statuses(day);
        int n = 0;
        for (int v : s) {
            if (v != NONE) {
                n++;
            }
        }
        return n;
    }

    public void addPause(String from, String to, int reason) {
        ContentValues v = new ContentValues();
        v.put("from_day", from);
        v.put("to_day", to);
        v.put("reason", reason);
        getWritableDatabase().insert("pause", null, v);
    }

    public void deletePause(long id) {
        getWritableDatabase().delete("pause", "id = ?", new String[]{String.valueOf(id)});
    }

    public boolean inPause(String day) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM pause WHERE from_day <= ? AND to_day >= ? LIMIT 1", new String[]{day, day});
        boolean out = c.moveToFirst();
        c.close();
        return out;
    }

    public List<Pause> pauses() {
        List<Pause> out = new ArrayList<Pause>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id, from_day, to_day, reason FROM pause ORDER BY from_day DESC", null);
        while (c.moveToNext()) {
            out.add(new Pause(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3)));
        }
        c.close();
        return out;
    }

    public void setWard(String day, int page) {
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("page", page);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("ward", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int wardPage(String day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT page FROM ward WHERE day = ?", new String[]{day});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public int[] wardHistory(int days) {
        int[] out = new int[days];
        String from = Days.add(Days.today(), -(days - 1));
        long fromEpoch = epochOf(from);
        Cursor c = getReadableDatabase().rawQuery("SELECT day, page FROM ward WHERE day >= ?", new String[]{from});
        while (c.moveToNext()) {
            int idx = (int) (epochOf(c.getString(0)) - fromEpoch);
            if (idx >= 0 && idx < days) {
                out[idx] = c.getInt(1);
            }
        }
        c.close();
        return out;
    }

    private static long epochOf(String key) {
        java.util.Calendar cal = Days.parse(key);
        return HijriDate.epochDay(cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH));
    }

    public void addMark(int page) {
        ContentValues v = new ContentValues();
        v.put("page", page);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insert("mark", null, v);
    }

    public void addAyahMark(int sura, int aya) {
        ContentValues v = new ContentValues();
        v.put("sura", sura);
        v.put("aya", aya);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("ayahmark", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void removeAyahMark(int sura, int aya) {
        getWritableDatabase().delete("ayahmark", "sura = ? AND aya = ?",
                new String[]{String.valueOf(sura), String.valueOf(aya)});
    }

    public boolean hasAyahMark(int sura, int aya) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM ayahmark WHERE sura = ? AND aya = ?",
                new String[]{String.valueOf(sura), String.valueOf(aya)});
        boolean out = c.moveToFirst();
        c.close();
        return out;
    }

    public java.util.List<int[]> ayahMarks() {
        java.util.List<int[]> out = new java.util.ArrayList<int[]>();
        Cursor c = getReadableDatabase().rawQuery("SELECT sura, aya, ts FROM ayahmark ORDER BY ts DESC", null);
        while (c.moveToNext()) {
            out.add(new int[]{c.getInt(0), c.getInt(1), c.getInt(2)});
        }
        c.close();
        return out;
    }

    public int dhikr(String day, String key) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT count FROM dhikr WHERE day = ? AND key = ?", new String[]{day, key});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public void setDhikr(String day, String key, int count) {
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("key", key);
        v.put("count", count);
        getWritableDatabase().insertWithOnConflict("dhikr", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Every dhikr counter for one day, read in a single query. */
    public java.util.HashMap<String, Integer> dhikrDay(String day) {
        java.util.HashMap<String, Integer> out = new java.util.HashMap<String, Integer>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT key, count FROM dhikr WHERE day = ?", new String[]{day});
        while (c.moveToNext()) {
            out.put(c.getString(0), c.getInt(1));
        }
        c.close();
        return out;
    }

    public int totalDhikr(String day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT SUM(count) FROM dhikr WHERE day = ?", new String[]{day});
        int out = 0;
        if (c.moveToFirst() && !c.isNull(0)) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public void wipe() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("log", null, null);
        db.delete("pause", null, null);
        db.delete("ward", null, null);
        db.delete("mark", null, null);
        db.delete("dhikr", null, null);
    }

    // ---------------------------------------------------------------- backup

    public String exportJson(Prefs p) throws Exception {
        org.json.JSONObject root = new org.json.JSONObject();
        root.put("app", "yawmi");
        root.put("version", 2);
        root.put("exported", System.currentTimeMillis());

        org.json.JSONObject st = new org.json.JSONObject();
        st.put("city", p.city());
        st.put("lat", p.lat());
        st.put("lng", p.lng());
        st.put("method", p.method());
        st.put("hanafi", p.hanafi());
        org.json.JSONArray adj = new org.json.JSONArray();
        int[] a = p.adjustments();
        for (int i = 0; i < a.length; i++) {
            adj.put(a[i]);
        }
        st.put("adj", adj);
        st.put("notifyMask", p.notifyMask());
        st.put("sound", p.sound());
        st.put("fajrAlarm", p.fajrAlarm());
        st.put("quranPage", p.quranPage());
        st.put("quranGoal", p.quranGoal());
        root.put("settings", st);

        org.json.JSONArray log = new org.json.JSONArray();
        Cursor c1 = getReadableDatabase().rawQuery("SELECT day, prayer, status FROM log ORDER BY day", null);
        while (c1.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c1.getString(0));
            o.put("p", c1.getInt(1));
            o.put("s", c1.getInt(2));
            log.put(o);
        }
        c1.close();
        root.put("log", log);

        org.json.JSONArray pauses = new org.json.JSONArray();
        Cursor c2 = getReadableDatabase().rawQuery("SELECT from_day, to_day, reason FROM pause ORDER BY from_day", null);
        while (c2.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("f", c2.getString(0));
            o.put("t", c2.getString(1));
            o.put("r", c2.getInt(2));
            pauses.put(o);
        }
        c2.close();
        root.put("pause", pauses);

        org.json.JSONArray ward = new org.json.JSONArray();
        Cursor c3 = getReadableDatabase().rawQuery("SELECT day, page FROM ward ORDER BY day", null);
        while (c3.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c3.getString(0));
            o.put("p", c3.getInt(1));
            ward.put(o);
        }
        c3.close();
        root.put("ward", ward);

        org.json.JSONArray dhikr = new org.json.JSONArray();
        Cursor c4 = getReadableDatabase().rawQuery("SELECT day, key, count FROM dhikr ORDER BY day", null);
        while (c4.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c4.getString(0));
            o.put("k", c4.getString(1));
            o.put("c", c4.getInt(2));
            dhikr.put(o);
        }
        c4.close();
        root.put("dhikr", dhikr);

        org.json.JSONArray fast = new org.json.JSONArray();
        Cursor c5 = getReadableDatabase().rawQuery("SELECT day, kind FROM fast ORDER BY day", null);
        while (c5.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c5.getString(0));
            o.put("k", c5.getInt(1));
            fast.put(o);
        }
        c5.close();
        root.put("fast", fast);

        org.json.JSONArray weight = new org.json.JSONArray();
        Cursor c6 = getReadableDatabase().rawQuery("SELECT day, kg FROM weight ORDER BY day", null);
        while (c6.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c6.getString(0));
            o.put("kg", c6.getDouble(1));
            weight.put(o);
        }
        c6.close();
        root.put("weight", weight);

        org.json.JSONArray exercise = new org.json.JSONArray();
        Cursor c7 = getReadableDatabase().rawQuery("SELECT day, minutes FROM exercise ORDER BY day", null);
        while (c7.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c7.getString(0));
            o.put("m", c7.getInt(1));
            exercise.put(o);
        }
        c7.close();
        root.put("exercise", exercise);

        org.json.JSONArray reading = new org.json.JSONArray();
        Cursor c8 = getReadableDatabase().rawQuery("SELECT day, minutes FROM reading ORDER BY day", null);
        while (c8.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("d", c8.getString(0));
            o.put("m", c8.getInt(1));
            reading.put(o);
        }
        c8.close();
        root.put("reading", reading);

        org.json.JSONArray tasks = new org.json.JSONArray();
        Cursor c9 = getReadableDatabase().rawQuery("SELECT title, day, done FROM task ORDER BY day", null);
        while (c9.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("t", c9.getString(0));
            o.put("d", c9.getString(1));
            o.put("x", c9.getInt(2));
            tasks.put(o);
        }
        c9.close();
        root.put("tasks", tasks);

        org.json.JSONArray family = new org.json.JSONArray();
        Cursor c10 = getReadableDatabase().rawQuery("SELECT name, last_visit, cadence FROM family ORDER BY id", null);
        while (c10.moveToNext()) {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("n", c10.getString(0));
            o.put("v", c10.getString(1));
            o.put("c", c10.getInt(2));
            family.put(o);
        }
        c10.close();
        root.put("family", family);

        return root.toString();
    }

    public int importJson(String json, Prefs p) throws Exception {
        org.json.JSONObject root = new org.json.JSONObject(json);
        if (!"yawmi".equals(root.optString("app"))) {
            throw new Exception("الملف مش نسخة احتياطية من يومي");
        }
        SQLiteDatabase db = getWritableDatabase();
        int count = 0;
        db.beginTransaction();
        try {
            db.delete("log", null, null);
            db.delete("pause", null, null);
            db.delete("ward", null, null);
            db.delete("dhikr", null, null);
            db.delete("mark", null, null);
            db.delete("fast", null, null);
            db.delete("weight", null, null);
            db.delete("exercise", null, null);
            db.delete("reading", null, null);
            db.delete("task", null, null);
            db.delete("family", null, null);

            org.json.JSONArray log = root.optJSONArray("log");
            if (log != null) {
                for (int i = 0; i < log.length(); i++) {
                    org.json.JSONObject o = log.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("prayer", o.getInt("p"));
                    v.put("status", o.getInt("s"));
                    v.put("ts", System.currentTimeMillis());
                    db.insertWithOnConflict("log", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                    count++;
                }
            }
            org.json.JSONArray pauses = root.optJSONArray("pause");
            if (pauses != null) {
                for (int i = 0; i < pauses.length(); i++) {
                    org.json.JSONObject o = pauses.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("from_day", o.getString("f"));
                    v.put("to_day", o.getString("t"));
                    v.put("reason", o.getInt("r"));
                    db.insert("pause", null, v);
                }
            }
            org.json.JSONArray ward = root.optJSONArray("ward");
            if (ward != null) {
                for (int i = 0; i < ward.length(); i++) {
                    org.json.JSONObject o = ward.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("page", o.getInt("p"));
                    v.put("ts", System.currentTimeMillis());
                    db.insertWithOnConflict("ward", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            org.json.JSONArray dhikr = root.optJSONArray("dhikr");
            if (dhikr != null) {
                for (int i = 0; i < dhikr.length(); i++) {
                    org.json.JSONObject o = dhikr.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("key", o.getString("k"));
                    v.put("count", o.getInt("c"));
                    db.insertWithOnConflict("dhikr", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            org.json.JSONArray fastIn = root.optJSONArray("fast");
            if (fastIn != null) {
                for (int i = 0; i < fastIn.length(); i++) {
                    org.json.JSONObject o = fastIn.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("kind", o.getInt("k"));
                    v.put("ts", System.currentTimeMillis());
                    db.insertWithOnConflict("fast", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            org.json.JSONArray weightIn = root.optJSONArray("weight");
            if (weightIn != null) {
                for (int i = 0; i < weightIn.length(); i++) {
                    org.json.JSONObject o = weightIn.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("kg", o.getDouble("kg"));
                    v.put("ts", System.currentTimeMillis());
                    db.insertWithOnConflict("weight", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            org.json.JSONArray exerciseIn = root.optJSONArray("exercise");
            if (exerciseIn != null) {
                for (int i = 0; i < exerciseIn.length(); i++) {
                    org.json.JSONObject o = exerciseIn.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("minutes", o.getInt("m"));
                    v.put("ts", System.currentTimeMillis());
                    db.insertWithOnConflict("exercise", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            org.json.JSONArray readingIn = root.optJSONArray("reading");
            if (readingIn != null) {
                for (int i = 0; i < readingIn.length(); i++) {
                    org.json.JSONObject o = readingIn.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("day", o.getString("d"));
                    v.put("minutes", o.getInt("m"));
                    v.put("ts", System.currentTimeMillis());
                    db.insertWithOnConflict("reading", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            org.json.JSONArray tasksIn = root.optJSONArray("tasks");
            if (tasksIn != null) {
                for (int i = 0; i < tasksIn.length(); i++) {
                    org.json.JSONObject o = tasksIn.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("title", o.getString("t"));
                    v.put("day", o.getString("d"));
                    v.put("done", o.optInt("x", 0));
                    v.put("ts", System.currentTimeMillis());
                    db.insert("task", null, v);
                }
            }
            org.json.JSONArray familyIn = root.optJSONArray("family");
            if (familyIn != null) {
                for (int i = 0; i < familyIn.length(); i++) {
                    org.json.JSONObject o = familyIn.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    v.put("name", o.getString("n"));
                    v.put("last_visit", o.optString("v", ""));
                    v.put("cadence", o.optInt("c", 14));
                    db.insert("family", null, v);
                }
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }

        org.json.JSONObject st = root.optJSONObject("settings");
        if (st != null) {
            p.setLocation(st.optString("city", p.city()), st.optDouble("lat", p.lat()),
                    st.optDouble("lng", p.lng()), false);
            p.setMethod(st.optInt("method", p.method()));
            p.setHanafi(st.optBoolean("hanafi", p.hanafi()));
            org.json.JSONArray adj = st.optJSONArray("adj");
            if (adj != null) {
                for (int i = 0; i < 6 && i < adj.length(); i++) {
                    p.setAdjustment(i, adj.optInt(i, 0));
                }
            }
            p.setSound(st.optInt("sound", p.sound()));
            p.setFajrAlarm(st.optBoolean("fajrAlarm", p.fajrAlarm()));
            p.setQuranPage(st.optInt("quranPage", p.quranPage()));
            p.setQuranGoal(st.optInt("quranGoal", p.quranGoal()));
        }
        return count;
    }

    // ---------------------------------------------------------------- phase 2: fast, weight, exercise, reading, tasks, family

    public static final String[] FAST_NAMES = {"تطوّع", "قضاء", "رمضان"};

    public void setFast(String day, int kind) {
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("kind", kind);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("fast", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void clearFast(String day) {
        getWritableDatabase().delete("fast", "day = ?", new String[]{day});
    }

    public int fastKind(String day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT kind FROM fast WHERE day = ?", new String[]{day});
        int out = -1;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public int fastCount(int days) {
        String from = Days.add(Days.today(), -(days - 1));
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM fast WHERE day >= ?", new String[]{from});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public boolean[] fastHistory(int days) {
        boolean[] out = new boolean[days];
        String from = Days.add(Days.today(), -(days - 1));
        long fromEpoch = epochOf(from);
        Cursor c = getReadableDatabase().rawQuery("SELECT day FROM fast WHERE day >= ?", new String[]{from});
        while (c.moveToNext()) {
            int idx = (int) (epochOf(c.getString(0)) - fromEpoch);
            if (idx >= 0 && idx < days) {
                out[idx] = true;
            }
        }
        c.close();
        return out;
    }

    public void setWeight(String day, double kg) {
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("kg", kg);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("weight", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public double weight(String day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT kg FROM weight WHERE day = ?", new String[]{day});
        double out = -1;
        if (c.moveToFirst()) {
            out = c.getDouble(0);
        }
        c.close();
        return out;
    }

    /** Newest first: {day, kg}. */
    public java.util.List<String[]> weights(int limit) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery("SELECT day, kg FROM weight ORDER BY day DESC LIMIT " + limit, null);
        while (c.moveToNext()) {
            out.add(new String[]{c.getString(0), String.valueOf(c.getDouble(1))});
        }
        c.close();
        return out;
    }

    public double lastWeight() {
        Cursor c = getReadableDatabase().rawQuery("SELECT kg FROM weight ORDER BY day DESC LIMIT 1", null);
        double out = -1;
        if (c.moveToFirst()) {
            out = c.getDouble(0);
        }
        c.close();
        return out;
    }

    public double firstWeight() {
        Cursor c = getReadableDatabase().rawQuery("SELECT kg FROM weight ORDER BY day ASC LIMIT 1", null);
        double out = -1;
        if (c.moveToFirst()) {
            out = c.getDouble(0);
        }
        c.close();
        return out;
    }

    public void addExercise(String day, int minutes) {
        int current = exercise(day);
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("minutes", current + minutes);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("exercise", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int exercise(String day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT minutes FROM exercise WHERE day = ?", new String[]{day});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public int[] exerciseHistory(int days) {
        return history("exercise", "minutes", days);
    }

    public void addReading(String day, int minutes) {
        int current = reading(day);
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("minutes", current + minutes);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("reading", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int reading(String day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT minutes FROM reading WHERE day = ?", new String[]{day});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public int[] readingHistory(int days) {
        return history("reading", "minutes", days);
    }

    private int[] history(String table, String column, int days) {
        int[] out = new int[days];
        String from = Days.add(Days.today(), -(days - 1));
        long fromEpoch = epochOf(from);
        Cursor c = getReadableDatabase().rawQuery("SELECT day, " + column + " FROM " + table + " WHERE day >= ?", new String[]{from});
        while (c.moveToNext()) {
            int idx = (int) (epochOf(c.getString(0)) - fromEpoch);
            if (idx >= 0 && idx < days) {
                out[idx] = c.getInt(1);
            }
        }
        c.close();
        return out;
    }

    public long addTask(String title, String day) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("day", day);
        v.put("done", 0);
        v.put("ts", System.currentTimeMillis());
        return getWritableDatabase().insert("task", null, v);
    }

    /** {id, title, done} for one day, unfinished first. */
    public java.util.List<String[]> tasks(String day) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, title, done FROM task WHERE day = ? ORDER BY done ASC, id ASC", new String[]{day});
        while (c.moveToNext()) {
            out.add(new String[]{String.valueOf(c.getLong(0)), c.getString(1), String.valueOf(c.getInt(2))});
        }
        c.close();
        return out;
    }

    /** Unfinished tasks from previous days. */
    public java.util.List<String[]> carriedTasks() {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, title, day FROM task WHERE done = 0 AND day < ? ORDER BY day DESC LIMIT 30",
                new String[]{Days.today()});
        while (c.moveToNext()) {
            out.add(new String[]{String.valueOf(c.getLong(0)), c.getString(1), c.getString(2)});
        }
        c.close();
        return out;
    }

    public void setTaskDone(long id, boolean done) {
        ContentValues v = new ContentValues();
        v.put("done", done ? 1 : 0);
        getWritableDatabase().update("task", v, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteTask(long id) {
        getWritableDatabase().delete("task", "id = ?", new String[]{String.valueOf(id)});
    }

    public int tasksDone(int days) {
        String from = Days.add(Days.today(), -(days - 1));
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM task WHERE done = 1 AND day >= ?", new String[]{from});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public int tasksTotal(int days) {
        String from = Days.add(Days.today(), -(days - 1));
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM task WHERE day >= ?", new String[]{from});
        int out = 0;
        if (c.moveToFirst()) {
            out = c.getInt(0);
        }
        c.close();
        return out;
    }

    public long addFamily(String name, int cadence) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("last_visit", "");
        v.put("cadence", cadence);
        return getWritableDatabase().insert("family", null, v);
    }

    /** {id, name, last_visit, cadence} */
    public java.util.List<String[]> families() {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id, name, last_visit, cadence FROM family ORDER BY id", null);
        while (c.moveToNext()) {
            out.add(new String[]{String.valueOf(c.getLong(0)), c.getString(1), c.getString(2), String.valueOf(c.getInt(3))});
        }
        c.close();
        return out;
    }

    public void familyVisit(long id, String day) {
        ContentValues v = new ContentValues();
        v.put("last_visit", day);
        getWritableDatabase().update("family", v, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteFamily(long id) {
        getWritableDatabase().delete("family", "id = ?", new String[]{String.valueOf(id)});
    }
}
