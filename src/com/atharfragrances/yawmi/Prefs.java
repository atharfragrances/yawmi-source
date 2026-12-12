package com.atharfragrances.yawmi;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("yawmi", Context.MODE_PRIVATE);
    }

    public double lat() {
        return Double.parseDouble(sp.getString("lat", "30.0444"));
    }

    public double lng() {
        return Double.parseDouble(sp.getString("lng", "31.2357"));
    }

    public String city() {
        return sp.getString("city", "القاهرة");
    }

    public void setLocation(String city, double lat, double lng, boolean gps) {
        sp.edit().putString("city", city).putString("lat", String.valueOf(lat))
                .putString("lng", String.valueOf(lng)).putBoolean("gps", gps).apply();
    }

    public boolean gps() {
        return sp.getBoolean("gps", false);
    }

    public int warshPage() {
        return sp.getInt("warsh_page", 1);
    }

    public void setWarshPage(int page) {
        sp.edit().putInt("warsh_page", page).apply();
    }

    public int douriPage() {
        return sp.getInt("douri_page", 1);
    }

    public void setDouriPage(int page) {
        sp.edit().putInt("douri_page", page).apply();
    }

    public int hafsPage() {
        return sp.getInt("hafs_page", 1);
    }

    public void setHafsPage(int page) {
        sp.edit().putInt("hafs_page", page).apply();
    }

    public int method() {
        return sp.getInt("method", PrayerCalc.METHOD_EGYPT);
    }

    public void setMethod(int m) {
        sp.edit().putInt("method", m).apply();
    }

    public boolean hanafi() {
        return sp.getBoolean("hanafi", false);
    }

    public void setHanafi(boolean h) {
        sp.edit().putBoolean("hanafi", h).apply();
    }

    /** Six minute offsets: fajr, sunrise, dhuhr, asr, maghrib, isha. */
    public int[] adjustments() {
        String s = sp.getString("adj", "0,0,0,0,0,0");
        int[] out = new int[6];
        String[] parts = s.split(",");
        for (int i = 0; i < 6 && i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].trim());
            } catch (Exception ignored) {
                out[i] = 0;
            }
        }
        return out;
    }

    public void setAdjustment(int index, int minutes) {
        int[] a = adjustments();
        if (index >= 0 && index < 6) {
            a[index] = minutes;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(a[i]);
        }
        sp.edit().putString("adj", sb.toString()).apply();
    }

    /** Bit mask of the five prayers that should notify (bit 0 = fajr ... bit 4 = isha). */
    public int notifyMask() {
        return sp.getInt("notifyMask", 31);
    }

    public boolean notifyFor(int prayer) {
        return (notifyMask() & (1 << prayer)) != 0;
    }

    public void setNotifyFor(int prayer, boolean on) {
        int mask = notifyMask();
        if (on) {
            mask |= (1 << prayer);
        } else {
            mask &= ~(1 << prayer);
        }
        sp.edit().putInt("notifyMask", mask).apply();
    }

    /** 0 = full adhan, 1 = short chime. */
    public int sound() {
        return sp.getInt("sound", 0);
    }

    public void setSound(int s) {
        sp.edit().putInt("sound", s).apply();
    }

    public boolean fajrAlarm() {
        return sp.getBoolean("fajrAlarm", true);
    }

    public void setFajrAlarm(boolean b) {
        sp.edit().putBoolean("fajrAlarm", b).apply();
    }

    public boolean vibrate() {
        return sp.getBoolean("vibrate", true);
    }

    public void setVibrate(boolean b) {
        sp.edit().putBoolean("vibrate", b).apply();
    }

    public int quranGoal() {
        return sp.getInt("quranGoal", 1);
    }

    public void setQuranGoal(int pages) {
        sp.edit().putInt("quranGoal", pages).apply();
    }

    public int quranPage() {
        return sp.getInt("quranPage", 1);
    }

    public void setQuranPage(int page) {
        int p = Math.max(1, Math.min(604, page));
        sp.edit().putInt("quranPage", p).apply();
    }

    public boolean notifiedAsked() {
        return sp.getBoolean("notifiedAsked", false);
    }

    public void setNotifiedAsked(boolean b) {
        sp.edit().putBoolean("notifiedAsked", b).apply();
    }

    public boolean introSeen() {
        return sp.getBoolean("introSeen", false);
    }

    public void setIntroSeen(boolean b) {
        sp.edit().putBoolean("introSeen", b).apply();
    }


    public String reciterId() {
        return sp.getString("reciterId", "husary");
    }

    public void setReciterId(String id) {
        sp.edit().putString("reciterId", id).apply();
    }

    public int reciter() {
        return sp.getInt("reciter", 0);
    }

    public void setReciter(int index) {
        sp.edit().putInt("reciter", index).apply();
    }

    /** true = the smaller 64 kbps files (default), false = original quality. */
    public boolean smallAudio() {
        return sp.getBoolean("smallAudio", true);
    }

    public void setSmallAudio(boolean b) {
        sp.edit().putBoolean("smallAudio", b).apply();
    }

    public boolean adhkarReminders() {
        return sp.getBoolean("adhkarReminders", false);
    }

    public void setAdhkarReminders(boolean b) {
        sp.edit().putBoolean("adhkarReminders", b).apply();
    }

    public int adhkarMorning() {
        return sp.getInt("adhkarMorning", 7 * 60);
    }

    public void setAdhkarMorning(int m) {
        sp.edit().putInt("adhkarMorning", m).apply();
    }

    public int adhkarEvening() {
        return sp.getInt("adhkarEvening", 18 * 60 + 30);
    }

    public void setAdhkarEvening(int m) {
        sp.edit().putInt("adhkarEvening", m).apply();
    }

    public boolean darkMode() {
        return sp.getBoolean("darkMode", false);
    }

    public void setDarkMode(boolean b) {
        sp.edit().putBoolean("darkMode", b).apply();
    }

    /** 100, 115 or 130. */
    public int fontScale() {
        return sp.getInt("fontScale", 100);
    }

    public void setFontScale(int scale) {
        sp.edit().putInt("fontScale", scale).apply();
    }

    public int soundFor(int logical) {
        int def = logical == 0 ? 0 : (logical <= 2 ? 1 : 2);
        return sp.getInt("snd" + logical, def);
    }

    public void setSoundFor(int logical, int value) {
        sp.edit().putInt("snd" + logical, value).apply();
    }

    public boolean challengeMode() {
        return sp.getBoolean("challenge", true);
    }

    public void setChallengeMode(boolean b) {
        sp.edit().putBoolean("challenge", b).apply();
    }

    public int difficulty() {
        return sp.getInt("difficulty", 1);
    }

    public void setDifficulty(int d) {
        sp.edit().putInt("difficulty", Math.max(0, Math.min(2, d))).apply();
    }

    public java.util.List<Integer> challenges() {
        String s = sp.getString("challenges", "0");
        java.util.ArrayList<Integer> out = new java.util.ArrayList<Integer>();
        for (String part : s.split(",")) {
            try {
                int v = Integer.parseInt(part.trim());
                if (v >= 0 && v <= 3) {
                    out.add(v);
                }
            } catch (Exception ignored) {
            }
        }
        if (out.isEmpty()) {
            out.add(0);
        }
        return out;
    }

    public void setChallenges(String csv) {
        sp.edit().putString("challenges", csv).apply();
    }

    public int confirmMinutes() {
        return sp.getInt("confirmMinutes", 10);
    }

    public void setConfirmMinutes(int m) {
        sp.edit().putInt("confirmMinutes", Math.max(0, Math.min(60, m))).apply();
    }

    public boolean gradual() {
        return sp.getBoolean("gradual", true);
    }

    public void setGradual(boolean b) {
        sp.edit().putBoolean("gradual", b).apply();
    }

    public int preAlarmMinutes() {
        return sp.getInt("preAlarm", 0);
    }

    public void setPreAlarmMinutes(int m) {
        sp.edit().putInt("preAlarm", Math.max(0, Math.min(60, m))).apply();
    }

    public int postAlarmMinutes() {
        return sp.getInt("postAlarm", 0);
    }

    public void setPostAlarmMinutes(int m) {
        sp.edit().putInt("postAlarm", Math.max(0, Math.min(60, m))).apply();
    }

    public boolean suhoor() {
        return sp.getBoolean("suhoor", false);
    }

    public void setSuhoor(boolean b) {
        sp.edit().putBoolean("suhoor", b).apply();
    }

    public int suhoorMinutes() {
        return sp.getInt("suhoorMin", 90);
    }

    public void setSuhoorMinutes(int m) {
        sp.edit().putInt("suhoorMin", Math.max(30, Math.min(180, m))).apply();
    }

    public String skipFajrDay() {
        return sp.getString("skipFajr", "");
    }

    public void setSkipFajrDay(String day) {
        sp.edit().putString("skipFajr", day).apply();
    }

    public long pendingConfirm() {
        return sp.getLong("pendingConfirm", 0L);
    }

    public void setPendingConfirm(long t) {
        sp.edit().putLong("pendingConfirm", t).apply();
    }

    public int wakeHoldSeconds() {
        return sp.getInt("holdSeconds", 5);
    }

    public boolean alarmEnabled() {
        return sp.getBoolean("alarmOn", false);
    }

    public void setAlarmEnabled(boolean b) {
        sp.edit().putBoolean("alarmOn", b).apply();
    }

    public int alarmMinute() {
        return sp.getInt("alarmMin", 300);
    }

    public void setAlarmMinute(int m) {
        sp.edit().putInt("alarmMin", ((m % 1440) + 1440) % 1440).apply();
    }

    public int alarmDays() {
        return sp.getInt("alarmDays", 127);
    }

    public void setAlarmDays(int mask) {
        sp.edit().putInt("alarmDays", mask & 127).apply();
    }

    public int alarmGrace() {
        return sp.getInt("alarmGrace", 0);
    }

    public void setAlarmGrace(int m) {
        sp.edit().putInt("alarmGrace", Math.max(0, Math.min(10, m))).apply();
    }

    public int alarmDone(int id) {
        return sp.getInt("alarmDone_" + id, 0);
    }

    public void setAlarmDone(int id, int done) {
        sp.edit().putInt("alarmDone_" + id, Math.max(0, done)).apply();
    }

    public int tafsirId() {
        return sp.getInt("tafsirId", 16);
    }

    public void setTafsirId(int id) {
        sp.edit().putInt("tafsirId", id).apply();
    }

    public String undoState() {
        return sp.getString("undo", "");
    }

    public void setUndoState(String state) {
        sp.edit().putString("undo", state == null ? "" : state).apply();
    }

    public String alarmsJson() {
        return sp.getString("alarms", "");
    }

    public void setAlarmsJson(String json) {
        sp.edit().putString("alarms", json).apply();
    }

    public int alarmChallenge() {
        return sp.getInt("alarmChallenge", 0);
    }

    public void setAlarmChallenge(int type) {
        sp.edit().putInt("alarmChallenge", type).apply();
    }

    // ---------------------------------------------------------------- تصحيح هجري
    public int hijriOffset() {
        return sp.getInt("hijriOffset", 0);
    }

    public void setHijriOffset(int days) {
        sp.edit().putInt("hijriOffset", Math.max(-2, Math.min(2, days))).apply();
    }

    // ---------------------------------------------------------------- الإقامة
    /** دقايق الإقامة بعد الأذان لكل صلاة (٠ = مقفولة). */
    public int iqama(int prayer) {
        int def = prayer == 0 ? 20 : (prayer == 4 ? 10 : 15);
        return sp.getInt("iqama" + prayer, def);
    }

    public void setIqama(int prayer, int minutes) {
        sp.edit().putInt("iqama" + prayer, Math.max(0, Math.min(60, minutes))).apply();
    }

    public boolean iqamaNotify() {
        return sp.getBoolean("iqamaNotify", true);
    }

    public void setIqamaNotify(boolean b) {
        sp.edit().putBoolean("iqamaNotify", b).apply();
    }

    // ---------------------------------------------------------------- التجويد
    public boolean tajweed() {
        return sp.getBoolean("tajweed", true);
    }

    public void setTajweed(boolean b) {
        sp.edit().putBoolean("tajweed", b).apply();
    }

    // ---------------------------------------------------------------- مفضلة الأذكار
    public String adhkarFavs() {
        return sp.getString("adhkarFavs", "");
    }

    public void setAdhkarFavs(String csv) {
        sp.edit().putString("adhkarFavs", csv == null ? "" : csv).apply();
    }

    public boolean isAdhkarFav(int item) {
        String raw = adhkarFavs();
        if (raw.length() == 0) {
            return false;
        }
        String key = String.valueOf(item);
        String[] parts = raw.split(",");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].trim().equals(key)) {
                return true;
            }
        }
        return false;
    }

    public void toggleAdhkarFav(int item) {
        java.util.ArrayList<Integer> list = adhkarFavList();
        Integer boxed = Integer.valueOf(item);
        if (list.contains(boxed)) {
            list.remove(boxed);
        } else {
            list.add(boxed);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(list.get(i));
        }
        setAdhkarFavs(sb.toString());
    }

    public java.util.ArrayList<Integer> adhkarFavList() {
        java.util.ArrayList<Integer> out = new java.util.ArrayList<Integer>();
        String raw = adhkarFavs();
        if (raw.length() == 0) {
            return out;
        }
        String[] parts = raw.split(",");
        for (int i = 0; i < parts.length; i++) {
            try {
                int v = Integer.parseInt(parts[i].trim());
                if (v >= 0 && !out.contains(Integer.valueOf(v))) {
                    out.add(Integer.valueOf(v));
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- مشغل الآيات
    /** مجلد everyayah للقارئ المختار في التشغيل آية آية. */
    public String verseReciter() {
        return sp.getString("verseReciter", "Alafasy_128kbps");
    }

    public void setVerseReciter(String folder) {
        sp.edit().putString("verseReciter", folder).apply();
    }

    /** سرعة التشغيل بالنسبة المئوية: ٧٥ / ١٠٠ / ١٢٥ / ١٥٠. */
    public int verseSpeed() {
        return sp.getInt("verseSpeed", 100);
    }

    public void setVerseSpeed(int percent) {
        sp.edit().putInt("verseSpeed", Math.max(75, Math.min(150, percent))).apply();
    }

    /** ٠ = مرة واحدة، ١ = كرر الآية، ٢ = كرر النطاق، ٣ = بلا توقف. */
    public int verseRepeat() {
        return sp.getInt("verseRepeat", 0);
    }

    public void setVerseRepeat(int mode) {
        sp.edit().putInt("verseRepeat", Math.max(0, Math.min(3, mode))).apply();
    }

    public int verseFrom() {
        return sp.getInt("verseFrom", 0);
    }

    public void setVerseFrom(int aya) {
        sp.edit().putInt("verseFrom", Math.max(0, aya)).apply();
    }

    public int verseTo() {
        return sp.getInt("verseTo", 0);
    }

    public void setVerseTo(int aya) {
        sp.edit().putInt("verseTo", Math.max(0, aya)).apply();
    }

    /** ترتيب الكتب المحفوظ (معرّفات بفاصلة). */
    public String booksState() {
        return sp.getString("booksOrder", "muyassar,gharib,mean,irab,sarf");
    }

    /** الكتب المفعّلة (معرّفات بفاصلة). */
    public String booksEnabled() {
        return sp.getString("booksOn", "muyassar,gharib,mean,irab,sarf");
    }

    public void setBooksState(String order, String enabled) {
        sp.edit().putString("booksOrder", order).putString("booksOn", enabled).apply();
    }

    /** كتاب التفسير المختار في شيت الآية. */
    public String tafsirBook() {
        return sp.getString("tafsirBook", "muyassar");
    }

    public void setTafsirBook(String id) {
        sp.edit().putString("tafsirBook", id).apply();
    }

    /** ملاحظات المستخدم على الآيات: "سورة:آية|نص" مفصولة بـ \n. */
    public String ayahNotes() {
        return sp.getString("ayahNotes", "");
    }

    public void setAyahNotes(String s) {
        sp.edit().putString("ayahNotes", s).apply();
    }
}
