package com.atharfragrances.yawmi;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.zip.Inflater;

/**
 * تنزيل صفحة واحدة من مصحف SVG من غير تنزيل الملف كله.
 *
 * المصدر ملف zip واحد (~٩٥ ميجا)، فبنقرا فهرسه (central directory) بـHTTP Range مرة واحدة
 * (~٩٤ كيلو)، وبعد كده كل صفحة بتتنزّل لوحدها بطلب Range على موضعها جوه الملف
 * (متوسط ~١٤٥ كيلو مضغوط للصفحة) وبنفك ضغطها في الموبايل.
 * الفهر بيتخزن على الجهاز فمش بيتطلب تاني.
 */
final class MushafZip {

    static final String[] URLS = {
            "https://api.quranpedia.net/api-quran-svg/hafs.zip",
            "https://api.quranpedia.net/api-quran-svg/warsh.zip",
            "https://api.quranpedia.net/api-quran-svg/douri.zip"
    };

    static final class Entry {
        String name;
        int method;
        long csize;
        long usize;
        long offset;
    }

    private static final HashMap<String, HashMap<String, Entry>> CACHE =
            new HashMap<String, HashMap<String, Entry>>();

    private MushafZip() {
    }

    private static String key(int which) {
        return "zipindex_" + which + ".txt";
    }

    private static File cacheFile(Context c, int which) {
        return new File(c.getFilesDir(), key(which));
    }

    /** فهرس الصفحات: من الذاكرة، أو من ملف محفوظ، أو من السيرفر. */
    static synchronized HashMap<String, Entry> index(Context c, int which) throws Exception {
        HashMap<String, Entry> cached = CACHE.get(key(which));
        if (cached != null && cached.size() > 0) {
            return cached;
        }
        HashMap<String, Entry> fromDisk = readIndex(c, which);
        if (fromDisk != null && fromDisk.size() > 0) {
            CACHE.put(key(which), fromDisk);
            return fromDisk;
        }
        HashMap<String, Entry> fresh = downloadIndex(which);
        if (fresh.size() == 0) {
            throw new Exception("فهرس المصحف فاضي");
        }
        CACHE.put(key(which), fresh);
        writeIndex(c, which, fresh);
        return fresh;
    }

    static void clearIndex(Context c, int which) {
        CACHE.remove(key(which));
        cacheFile(c, which).delete();
    }

    private static HashMap<String, Entry> readIndex(Context c, int which) {
        File f = cacheFile(c, which);
        if (!f.exists() || f.length() < 100) {
            return null;
        }
        HashMap<String, Entry> map = new HashMap<String, Entry>();
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(new FileInputStream(f), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t");
                if (p.length < 5) {
                    continue;
                }
                Entry e = new Entry();
                e.name = p[0];
                e.method = Integer.parseInt(p[1]);
                e.csize = Long.parseLong(p[2]);
                e.usize = Long.parseLong(p[3]);
                e.offset = Long.parseLong(p[4]);
                map.put(e.name, e);
            }
            r.close();
        } catch (Exception e) {
            return null;
        }
        return map;
    }

    private static void writeIndex(Context c, int which, HashMap<String, Entry> map) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Entry e : map.values()) {
                if (!e.name.toLowerCase().endsWith(".svg")) {
                    continue;
                }
                sb.append(e.name).append('\t').append(e.method).append('\t').append(e.csize)
                        .append('\t').append(e.usize).append('\t').append(e.offset).append('\n');
            }
            FileOutputStream out = new FileOutputStream(cacheFile(c, which));
            out.write(sb.toString().getBytes("UTF-8"));
            out.close();
        } catch (Exception ignored) {
            // الفهر في الذاكرة كفاية للجلسة دي
        }
    }

    private static HashMap<String, Entry> downloadIndex(int which) throws Exception {
        String url = URLS[which];
        long size = remoteSize(url);
        if (size <= 0) {
            throw new Exception("مش عارف حجم الملف على السيرفر");
        }
        int tailLen = (int) Math.min(131072, size);
        byte[] tail = range(url, size - tailLen, size - 1);
        int eocd = lastIndexOf(tail, new byte[]{0x50, 0x4b, 0x05, 0x06});
        if (eocd < 0) {
            throw new Exception("مفيش فهرس في آخر الملف");
        }
        long cdSize = u32(tail, eocd + 12);
        long cdOff = u32(tail, eocd + 16);
        if (cdSize <= 0 || cdSize > 4 * 1024 * 1024) {
            throw new Exception("حجم الفهرس غير متوقع");
        }
        byte[] cd = range(url, cdOff, cdOff + cdSize - 1);
        HashMap<String, Entry> map = new HashMap<String, Entry>();
        int p = 0;
        while (p + 46 <= cd.length && cd[p] == 0x50 && cd[p + 1] == 0x4b && cd[p + 2] == 0x01 && cd[p + 3] == 0x02) {
            int method = u16(cd, p + 10);
            long csize = u32(cd, p + 20);
            long usize = u32(cd, p + 24);
            int nlen = u16(cd, p + 28);
            int elen = u16(cd, p + 30);
            int clen = u16(cd, p + 32);
            long off = u32(cd, p + 42);
            if (p + 46 + nlen > cd.length) {
                break;
            }
            Entry e = new Entry();
            e.name = new String(cd, p + 46, nlen, "UTF-8");
            e.method = method;
            e.csize = csize;
            e.usize = usize;
            e.offset = off;
            map.put(e.name, e);
            p += 46 + nlen + elen + clen;
        }
        return map;
    }

    /** صفحة واحدة كـSVG (بايتات) — بتتنزّل لوحدها من مكانها في الملف. */
    static byte[] page(Context c, int which, int page) throws Exception {
        String name = String.format(java.util.Locale.US, "%03d.svg", page);
        HashMap<String, Entry> map = index(c, which);
        Entry e = map.get(name);
        if (e == null) {
            throw new Exception("الصفحة " + page + " مش في فهرس المصحف");
        }
        if (e.method != 0 && e.method != 8) {
            throw new Exception("طريقة ضغط غير مدعومة");
        }
        long end = e.offset + 30 + 512 + e.csize;
        byte[] chunk = range(URLS[which], e.offset, end);
        if (chunk.length < 30 || chunk[0] != 0x50 || chunk[1] != 0x4b || chunk[2] != 0x03 || chunk[3] != 0x04) {
            throw new Exception("رد غير متوقع من السيرفر");
        }
        int nlen = u16(chunk, 26);
        int elen = u16(chunk, 28);
        long csize = u32(chunk, 18);
        int start = 30 + nlen + elen;
        if (csize <= 0 || start + csize > chunk.length) {
            throw new Exception("بيانات الصفحة ناقصة");
        }
        if (e.method == 0) {
            byte[] out = new byte[(int) csize];
            System.arraycopy(chunk, start, out, 0, (int) csize);
            return out;
        }
        Inflater inf = new Inflater(true);
        try {
            inf.setInput(chunk, start, (int) csize);
            ByteArrayOutputStream out = new ByteArrayOutputStream(e.usize > 0 ? (int) e.usize : 65536);
            byte[] buf = new byte[16384];
            while (!inf.finished()) {
                int n = inf.inflate(buf);
                if (n == 0) {
                    if (inf.needsInput() || inf.needsDictionary()) {
                        break;
                    }
                } else {
                    out.write(buf, 0, n);
                }
            }
            byte[] result = out.toByteArray();
            if (result.length == 0) {
                throw new Exception("فك الضغط رجّع صفحة فاضية");
            }
            return result;
        } finally {
            inf.end();
        }
    }

    // ---------------------------------------------------------------- HTTP

    private static long remoteSize(String url) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("HEAD");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent", "Yawmi/1.0");
            conn.setRequestProperty("Accept-Encoding", "identity");
            conn.connect();
            long len = conn.getContentLengthLong();
            if (len <= 0) {
                // بعض السيرفرات مش بتدعم HEAD — بنجيب أول بايت ونقرا Content-Range
                conn.disconnect();
                conn = null;
                byte[] one = range(url, 0, 0);
                return one.length;
            }
            return len;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static byte[] range(String url, long from, long to) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(45000);
            conn.setRequestProperty("User-Agent", "Yawmi/1.0");
            conn.setRequestProperty("Accept-Encoding", "identity");
            conn.setRequestProperty("Range", "bytes=" + from + "-" + to);
            int code = conn.getResponseCode();
            if (code != 200 && code != 206) {
                throw new Exception("السيرفر رد " + code);
            }
            String contentRange = conn.getHeaderField("Content-Range");
            if (code == 200 && contentRange == null && from > 0) {
                throw new Exception("السيرفر مش بيدعم التنزيل الجزئي");
            }
            InputStream in = new BufferedInputStream(conn.getInputStream(), 32768);
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int r;
            while ((r = in.read(b)) > 0) {
                buf.write(b, 0, r);
            }
            in.close();
            return buf.toByteArray();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ---------------------------------------------------------------- bytes

    private static int u16(byte[] b, int i) {
        return (b[i] & 0xFF) | ((b[i + 1] & 0xFF) << 8);
    }

    private static long u32(byte[] b, int i) {
        return (b[i] & 0xFFL) | ((b[i + 1] & 0xFFL) << 8) | ((b[i + 2] & 0xFFL) << 16) | ((b[i + 3] & 0xFFL) << 24);
    }

    private static int lastIndexOf(byte[] data, byte[] pattern) {
        outer:
        for (int i = data.length - pattern.length; i >= 0; i--) {
            for (int j = 0; j < pattern.length; j++) {
                if (data[i + j] != pattern[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }
}
