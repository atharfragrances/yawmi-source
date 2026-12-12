package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** أوقات الآيات من mp3quran (للقرّاء اللي عندهم timings) عشان نظلل الآية اللي بتتقرا. */
public final class Timings {

    public interface Callback {
        void onTimings(int[] starts);
    }

    private static final java.util.HashMap<String, int[]> memory = new java.util.HashMap<String, int[]>();

    private Timings() {
    }

    private static String key(int moshaf, int surah) {
        return moshaf + "-" + surah;
    }

    private static File file(Context c, int moshaf, int surah) {
        File dir = new File(c.getCacheDir(), "timings");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, key(moshaf, surah) + ".txt");
    }

    /** أوقات بداية كل آية بالمللي ثانية، أو null لو مش متاحة. */
    public static int[] cached(Context c, int moshaf, int surah) {
        if (moshaf <= 0) {
            return null;
        }
        int[] mem = memory.get(key(moshaf, surah));
        if (mem != null) {
            return mem;
        }
        File f = file(c, moshaf, surah);
        if (!f.exists() || f.length() < 8) {
            return null;
        }
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line);
            }
            r.close();
            int[] starts = parse(sb.toString());
            if (starts != null) {
                memory.put(key(moshaf, surah), starts);
            }
            return starts;
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] parse(String json) {
        try {
            JSONArray arr = new JSONArray(json);
            int[] starts = new int[arr.length()];
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                starts[i] = o.optInt("start_time", 0);
            }
            return starts.length > 0 ? starts : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static void load(final Context c, final int moshaf, final int surah, final Callback cb) {
        if (moshaf <= 0) {
            cb.onTimings(null);
            return;
        }
        int[] have = cached(c, moshaf, surah);
        if (have != null) {
            cb.onTimings(have);
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                int[] starts = null;
                try {
                    URL url = new URL("https://mp3quran.net/api/v3/ayat_timing?read=" + moshaf + "&surah=" + surah);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("User-Agent", "YawmiApp/10.0");
                    if (conn.getResponseCode() == 200) {
                        InputStream in = conn.getInputStream();
                        java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                        byte[] chunk = new byte[8192];
                        int read;
                        while ((read = in.read(chunk)) > 0) {
                            buf.write(chunk, 0, read);
                        }
                        in.close();
                        String body = new String(buf.toByteArray(), "UTF-8");
                        starts = parse(body);
                        if (starts != null) {
                            FileOutputStream out = new FileOutputStream(file(c, moshaf, surah));
                            out.write(body.getBytes("UTF-8"));
                            out.close();
                            memory.put(key(moshaf, surah), starts);
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
                final int[] result = starts;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        cb.onTimings(result);
                    }
                });
            }
        }).start();
    }

    /** رقم الآية (١-based) في وقت معيّن، أو ٠ لو مش معروف. */
    public static int ayahAt(int[] starts, int positionMs) {
        if (starts == null || starts.length == 0 || positionMs < 0) {
            return 0;
        }
        int aya = 0;
        for (int i = 0; i < starts.length; i++) {
            if (positionMs >= starts[i]) {
                aya = i + 1;
            } else {
                break;
            }
        }
        return aya;
    }
}
