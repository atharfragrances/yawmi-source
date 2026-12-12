package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** تنزيل تفسير كامل من quran.com API سورة سورة، ويكمّل من حيث وقف. */
public final class TafsirDownload {

    public static volatile boolean running;
    public static volatile int id;
    public static volatile int done;
    public static volatile int total = TafsirStore.VERSES;
    public static volatile String error;

    private TafsirDownload() {
    }

    public static void start(final Context ctx, final int tafsirId) {
        if (running) {
            return;
        }
        final Context c = ctx.getApplicationContext();
        try {
            Quran.load(c);
        } catch (Exception e) {
            error = "تعذّر تحميل فهرس القرآن";
            return;
        }
        running = true;
        id = tafsirId;
        error = null;
        total = TafsirStore.VERSES;
        done = TafsirStore.count(c, tafsirId);
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    for (int sura = 1; sura <= 114; sura++) {
                        if (!running) {
                            return;
                        }
                        int have = TafsirStore.countSura(c, tafsirId, sura);
                        if (have >= Quran.suraAyas(sura)) {
                            continue;
                        }
                        fetchSura(c, tafsirId, sura);
                    }
                    error = null;
                } catch (Exception e) {
                    error = "النت قطع — التنزيل وقف، وتقدر تكمّل من نفس المكان";
                } finally {
                    running = false;
                }
            }
        });
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    public static void stop() {
        running = false;
    }

    private static void fetchSura(Context c, int tafsirId, int sura) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://api.quran.com/api/v4/tafsirs/" + tafsirId
                    + "/by_chapter/" + sura + "?per_page=300");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(40000);
            conn.setRequestProperty("User-Agent", "Yawmi/1.0");
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[16384];
            int read;
            while ((read = in.read(chunk)) > 0) {
                buf.write(chunk, 0, read);
            }
            in.close();
            JSONObject o = new JSONObject(new String(buf.toByteArray(), "UTF-8"));
            JSONArray arr = o.optJSONArray("tafsirs");
            if (arr == null) {
                throw new Exception("empty");
            }
            List<String[]> rows = new ArrayList<String[]>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject t = arr.getJSONObject(i);
                String key = t.optString("verse_key", "");
                int colon = key.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                String s = key.substring(0, colon);
                String a = key.substring(colon + 1);
                String text = t.optString("text", "").replaceAll("<[^>]*>", " ").replace("&nbsp;", " ").trim();
                if (text.length() == 0) {
                    continue;
                }
                rows.add(new String[]{s, a, text});
            }
            TafsirStore.put(c, tafsirId, rows);
            done = TafsirStore.count(c, tafsirId);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
