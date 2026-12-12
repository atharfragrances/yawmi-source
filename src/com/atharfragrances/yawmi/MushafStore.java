package com.atharfragrances.yawmi;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * مصاحف الروايات (٦٠٤ صفحة SVG لكل رواية).
 *
 * التنزيل بقى **عند الطلب**: أول ما تفتح صفحة بننزّل هي والصفحات اللي حواليها بس
 * (Range على ملف الـzip من غير ما ننزّله كله — شوف MushafZip)، والتنزيل الكامل اختياري
 * من تاب المصاحف. الصفحة النصية بتفتح فوراً في كل الأحوال.
 */
public final class MushafStore {

    public static final int HAFS = 0;
    public static final int WARSH = 1;
    public static final int DOURI = 2;

    public static final String[] NAMES = {
            "حفص عن عاصم — المدينة",
            "ورش عن نافع — المدينة",
            "الدوري عن أبي عمرو — المدينة"
    };
    public static final String[] HINTS = {"~٩٥ ميجا · ٦٠٤ صفحة", "~١٠٧ ميجا · ٦٠٤ صفحة", "~٩٢ ميجا · ٦٠٤ صفحة"};
    private static final String[] DIRS = {"mushaf_hafs", "mushaf_warsh", "mushaf_douri"};

    /** التنزيل الكامل (اختياري). */
    public static volatile boolean running;
    public static volatile int current;
    public static volatile int done;
    public static volatile int total = 604;
    public static volatile long bytesDone;
    public static volatile long bytesTotal;
    public static volatile String error;
    public static volatile boolean failed;

    /** تنزيل صفحة واحدة. */
    public static volatile int errorPage = -1;
    public static volatile String pageError;
    private static final HashSet<String> FETCHING = new HashSet<String>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private MushafStore() {
    }

    public static File dir(Context c, int which) {
        File d = new File(c.getFilesDir(), DIRS[which]);
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static int pages(Context c, int which) {
        File d = dir(c, which);
        String[] list = d.list();
        if (list == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < list.length; i++) {
            if (list[i].toLowerCase().endsWith(".svg")) {
                n++;
            }
        }
        return n;
    }

    public static boolean ready(Context c, int which) {
        return pages(c, which) >= 604;
    }

    public static long bytes(Context c, int which) {
        long sum = 0;
        File[] files = dir(c, which).listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                sum += files[i].length();
            }
        }
        return sum;
    }

    public static void delete(Context c, int which) {
        File[] files = dir(c, which).listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                files[i].delete();
            }
        }
        MushafZip.clearIndex(c, which);
        error = null;
        failed = false;
        pageError = null;
        errorPage = -1;
        done = 0;
        bytesDone = 0;
    }

    public static File page(Context c, int which, int page) {
        return new File(dir(c, which), String.format(java.util.Locale.US, "%03d.svg", page));
    }

    public static boolean has(Context c, int which, int page) {
        File f = page(c, which, page);
        return f.exists() && f.length() > 500;
    }

    public static int percent() {
        if (bytesTotal > 0) {
            return (int) Math.min(100, bytesDone * 100 / bytesTotal);
        }
        return total > 0 ? Math.min(100, done * 100 / total) : 0;
    }

    // ---------------------------------------------------------------- صفحة عند الطلب

    /** بينزّل صفحة واحدة لو مش موجودة، وينادي onDone على الـUI thread (نجح أو فشل). */
    public static void request(final Context ctx, final int which, final int page, final Runnable onDone) {
        final Context c = ctx.getApplicationContext();
        if (has(c, which, page)) {
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        final String key = which + ":" + page;
        synchronized (FETCHING) {
            if (FETCHING.contains(key)) {
                return;
            }
            FETCHING.add(key);
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                try {
                    byte[] svg = MushafZip.page(c, which, page);
                    File target = page(c, which, page);
                    File part = new File(target.getAbsolutePath() + ".part");
                    FileOutputStream out = new FileOutputStream(part);
                    out.write(svg);
                    out.close();
                    if (target.exists()) {
                        target.delete();
                    }
                    ok = part.renameTo(target);
                    if (!ok) {
                        part.delete();
                    }
                    pageError = null;
                    errorPage = -1;
                } catch (Exception e) {
                    ok = false;
                    errorPage = page;
                    pageError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                } finally {
                    synchronized (FETCHING) {
                        FETCHING.remove(key);
                    }
                }
                final boolean success = ok;
                if (onDone != null) {
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            onDone.run();
                        }
                    });
                }
                if (success) {
                    prefetch(c, which, page, 2);
                }
            }
        });
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** بينزّل الصفحات حوالين صفحة معيّنة (اللي قبلها واللي بعدها) للتقليب السلس. */
    public static void prefetch(Context c, int which, int center, int radius) {
        for (int d = 1; d <= radius; d++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                final int p = center + sign * d;
                if (p < 1 || p > 604) {
                    continue;
                }
                if (!has(c, which, p)) {
                    request(c, which, p, null);
                }
            }
        }
    }

    // ---------------------------------------------------------------- التنزيل الكامل (اختياري)

    public static synchronized void startFull(final Context ctx, final int which) {
        if (running) {
            return;
        }
        final Context c = ctx.getApplicationContext();
        running = true;
        current = which;
        error = null;
        failed = false;
        bytesDone = 0;
        bytesTotal = 0;
        done = pages(c, which);
        total = 604;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    downloadAll(c, which);
                    int got = pages(c, which);
                    if (got < 604) {
                        error = "وصل " + got + " صفحة من ٦٠٤ — اضغط إعادة المحاولة عشان نكمّل";
                        failed = true;
                    }
                } catch (Exception e) {
                    String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    error = "التنزيل وقف: " + msg + " — اضغط إعادة المحاولة";
                    failed = true;
                } finally {
                    running = false;
                }
            }
        });
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static void downloadAll(Context c, int which) throws Exception {
        File out = dir(c, which);
        File[] old = out.listFiles();
        if (old != null) {
            for (int i = 0; i < old.length; i++) {
                if (old[i].getName().endsWith(".part")) {
                    old[i].delete();
                }
            }
        }
        HttpURLConnection conn = null;
        ZipInputStream zin = null;
        try {
            conn = (HttpURLConnection) new URL(MushafZip.URLS[which]).openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(90000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Yawmi/1.0");
            conn.setRequestProperty("Accept-Encoding", "identity");
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("السيرفر رد " + code);
            }
            bytesTotal = conn.getContentLengthLong();
            Counting counter = new Counting(new BufferedInputStream(conn.getInputStream(), 131072));
            zin = new ZipInputStream(counter);
            ZipEntry e;
            byte[] buf = new byte[32768];
            while ((e = zin.getNextEntry()) != null) {
                String name = e.getName();
                if (!name.toLowerCase().endsWith(".svg")) {
                    continue;
                }
                String base = name.substring(name.lastIndexOf('/') + 1);
                File target = new File(out, base);
                if (target.exists() && target.length() > 500) {
                    // الصفحة موجودة من تنزيل عند الطلب
                    while (zin.read(buf) > 0) {
                        // بنقرا للآخر بس من غير ما نكتب
                    }
                    bytesDone = counter.count;
                    continue;
                }
                File part = new File(out, base + ".part");
                FileOutputStream fos = new FileOutputStream(part);
                int read;
                while ((read = zin.read(buf)) > 0) {
                    fos.write(buf, 0, read);
                }
                fos.close();
                if (part.length() < 500) {
                    part.delete();
                    continue;
                }
                if (target.exists()) {
                    target.delete();
                }
                if (part.renameTo(target)) {
                    done = pages(c, which);
                } else {
                    part.delete();
                }
                bytesDone = counter.count;
            }
            bytesDone = counter.count;
        } finally {
            if (zin != null) {
                try {
                    zin.close();
                } catch (Exception ignored) {
                }
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static final class Counting extends FilterInputStream {
        long count;

        Counting(InputStream in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0) {
                count++;
            }
            return b;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int n = super.read(b, off, len);
            if (n > 0) {
                count += n;
            }
            return n;
        }
    }

    /** صفحة من أي رواية كـHTML جاهز للعرض في WebView. */
    public static String svgHtml(Context c, int which, int page) {
        String svg;
        try {
            File f = page(c, which, page);
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            InputStream in = new java.io.FileInputStream(f);
            byte[] b = new byte[16384];
            int r;
            while ((r = in.read(b)) > 0) {
                buf.write(b, 0, r);
            }
            in.close();
            svg = new String(buf.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        }
        int start = svg.indexOf("<svg");
        int end = svg.lastIndexOf("</svg>");
        if (start < 0 || end < 0) {
            return null;
        }
        svg = svg.substring(start, end + 6);
        return "<!doctype html><html dir=\"rtl\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no\">"
                + "<style>*{margin:0;padding:0;box-sizing:border-box}html,body{height:100%;background:#FBF6EC}"
                + ".frame{height:100%;padding:6px;border:3px double #B8912F;border-radius:10px;"
                + "display:flex;align-items:center;justify-content:center;background:#FFFCF3}"
                + "svg{width:100%;height:100%;display:block}"
                + ".ayahPolygon{fill:transparent!important;stroke:none!important;opacity:0!important}"
                + "path{fill:#3B3226}</style></head><body><div class=\"frame\">" + svg + "</div></body></html>";
    }
}
