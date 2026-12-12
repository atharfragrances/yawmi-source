package com.atharfragrances.yawmi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * تحميل التلاوات في الخلفية كـ foreground service:
 * بيكمّل والتطبيق مقفول، بيوقف ويكمّل من نفس المكان، وبيشتغل سورة ورا سورة.
 */
public class DownloadService extends Service {

    public static final String ACTION_START = "com.atharfragrances.yawmi.DL_START";
    public static final String ACTION_PAUSE = "com.atharfragrances.yawmi.DL_PAUSE";
    public static final String ACTION_RESUME = "com.atharfragrances.yawmi.DL_RESUME";
    public static final String ACTION_CANCEL = "com.atharfragrances.yawmi.DL_CANCEL";

    public static final String EXTRA_RECITER = "reciter_id";
    public static final String EXTRA_SURAHS = "surahs";
    public static final String EXTRA_SMALL = "small";

    private static final String CHANNEL = "downloads";
    private static final int NOTIF_ID = 7710;

    private volatile boolean pauseRequested;
    private volatile boolean cancelRequested;
    private Thread worker;
    /** بايتات السور اللي خلصت في الطابور الحالي (اللي بتتبني عليها نسبة التقدم). */
    private long fetchBase;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel(this);
        Notification n = build("بنزّل التلاوة", "بيبدأ…", 0, 0, true);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) {
            // رجع بعد ما النظام قتله: نكمّل الطابور المحفوظ
            String[] saved = savedQueue(this);
            if (saved != null && worker == null) {
                startWorker(saved[0], parse(saved[1]), "1".equals(saved[2]));
            }
            return START_STICKY;
        }
        if (ACTION_PAUSE.equals(action)) {
            pauseRequested = true;
            Downloads.paused = true;
            updateNotification("التنزيل اتوقف", "اضغط «كمّل» عشان يكمّل");
            return START_STICKY;
        }
        if (ACTION_RESUME.equals(action)) {
            pauseRequested = false;
            Downloads.paused = false;
            return START_STICKY;
        }
        if (ACTION_CANCEL.equals(action)) {
            cancelRequested = true;
            pauseRequested = false;
            clearQueue(this);
            Downloads.resetState();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_START.equals(action)) {
            String reciterId = intent.getStringExtra(EXTRA_RECITER);
            int[] surahs = intent.getIntArrayExtra(EXTRA_SURAHS);
            boolean small = intent.getBooleanExtra(EXTRA_SMALL, true);
            if (reciterId != null && surahs != null && surahs.length > 0) {
                if (worker != null && worker.isAlive()) {
                    cancelRequested = true;
                    try {
                        worker.join(3000);
                    } catch (Exception ignored) {
                    }
                }
                cancelRequested = false;
                pauseRequested = false;
                saveQueue(this, reciterId, surahs, small);
                startWorker(reciterId, surahs, small);
            }
        }
        return START_STICKY;
    }

    private void startWorker(final String reciterId, final int[] surahs, final boolean small) {
        Downloads.running = true;
        Downloads.paused = false;
        Downloads.activeId = reciterId;
        Downloads.activeSmall = small;
        Downloads.done = 0;
        Downloads.total = surahs.length;
        Downloads.bytesTotal = 0;
        Downloads.bytesDone = 0;
        Downloads.error = null;
        int reciterIndex = Reciters.indexOf(reciterId);
        for (int i = 0; i < surahs.length; i++) {
            Downloads.bytesTotal += Reciters.bytes(reciterIndex, surahs[i], small);
        }

        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                int failed = 0;
                fetchBase = 0;
                int i = 0;
                while (i < surahs.length) {
                    if (cancelRequested) {
                        break;
                    }
                    while (pauseRequested && !cancelRequested) {
                        SystemClock.sleep(300);
                    }
                    if (cancelRequested) {
                        break;
                    }
                    int surah = surahs[i];
                    if (Downloads.isDownloaded(DownloadService.this, reciterId, surah)) {
                        Downloads.done++;
                        fetchBase += Downloads.file(DownloadService.this, reciterId, surah).length();
                        Downloads.bytesDone = fetchBase;
                        i++;
                        continue;
                    }
                    String err = fetch(reciterId, surah, small);
                    File part = new File(Downloads.file(DownloadService.this, reciterId, surah).getAbsolutePath() + ".part");
                    if ("PAUSED".equals(err)) {
                        fetchBase += part.exists() ? part.length() : 0;
                        Downloads.bytesDone = fetchBase;
                        continue;
                    }
                    if ("CANCELLED".equals(err)) {
                        break;
                    }
                    if (err != null) {
                        failed++;
                        Downloads.error = err;
                        fetchBase += part.exists() ? part.length() : 0;
                    } else {
                        Downloads.done++;
                        fetchBase += Downloads.file(DownloadService.this, reciterId, surah).length();
                    }
                    Downloads.bytesDone = fetchBase;
                    updateProgress();
                    i++;
                }
                Downloads.running = false;
                if (cancelRequested) {
                    Downloads.paused = false;
                    clearQueue(DownloadService.this);
                    stopSelf();
                    return;
                }
                if (pauseRequested) {
                    Downloads.paused = true;
                    updateNotification("التنزيل اتوقف", "هيكمّل من نفس المكان لما ترجع");
                    return;
                }
                clearQueue(DownloadService.this);
                if (failed > 0) {
                    updateNotification("خلص التنزيل مع مشاكل",
                            "فشلت " + Quran.arabicNumber(failed) + " سورة، جرّب تاني");
                } else {
                    updateNotification("خلص التنزيل", "كل السور بقت على الموبايل وتشتغل أوفلاين");
                }
                stopForeground(false);
                stopSelf();
            }
        });
        worker.start();
        updateNotification("بنزّل التلاوة", "سورة " + surahs[0] + " من " + surahs.length);
    }

    /** بيحمّل سورة واحدة. بيرجع رسالة خطأ أو null. */
    private String fetch(String reciterId, int surah, boolean small) {
        int reciterIndex = Reciters.indexOf(reciterId);
        File target = Downloads.file(this, reciterId, surah);
        File part = new File(target.getAbsolutePath() + ".part");
        HttpURLConnection conn = null;
        try {
            long have = part.exists() ? part.length() : 0;
            URL url = new URL(Reciters.url(reciterIndex, surah, small));
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(60000);
            conn.setRequestProperty("User-Agent", "YawmiApp/7.0");
            if (have > 0) {
                conn.setRequestProperty("Range", "bytes=" + have + "-");
            }
            conn.connect();
            int code = conn.getResponseCode();
            if (code != 200 && code != 206) {
                return "السيرفر رد " + code;
            }
            boolean append = code == 206 && have > 0;
            if (!append) {
                have = 0;
            }
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(part, append);
            byte[] buffer = new byte[32768];
            long lastNotif = 0;
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                have += read;
                Downloads.bytesDone = fetchBase + have;
                if (cancelRequested) {
                    out.flush();
                    out.close();
                    in.close();
                    part.delete();
                    return "CANCELLED";
                }
                if (pauseRequested) {
                    out.flush();
                    out.close();
                    in.close();
                    return "PAUSED";
                }
                long now = SystemClock.elapsedRealtime();
                if (now - lastNotif > 1200) {
                    lastNotif = now;
                    updateProgress();
                }
            }
            out.flush();
            out.close();
            in.close();
            if (part.length() < 50000) {
                part.delete();
                return "الملف ناقص";
            }
            if (target.exists()) {
                target.delete();
            }
            if (!part.renameTo(target)) {
                return "مش قادر أحفظ الملف";
            }
            return null;
        } catch (Exception e) {
            return e.getMessage() == null ? "التحميل فشل" : e.getMessage();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void updateProgress() {
        int percent = 0;
        if (Downloads.bytesTotal > 0) {
            percent = (int) Math.min(100, Downloads.bytesDone * 100 / Downloads.bytesTotal);
        } else if (Downloads.total > 0) {
            percent = Downloads.done * 100 / Downloads.total;
        }
        String text = Quran.arabicNumber(Downloads.done) + " من " + Quran.arabicNumber(Downloads.total)
                + " سورة · " + Downloads.size(Downloads.bytesDone)
                + (Downloads.bytesTotal > 0 ? " من " + Downloads.size(Downloads.bytesTotal) : "");
        updateNotification("بنزّل التلاوة", text, percent);
    }

    // ------------------------------------------------------------ notification

    private void updateNotification(String title, String text) {
        updateNotification(title, text, -1);
    }

    private void updateNotification(String title, String text, int percent) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_ID, build(title, text, percent, 0, false));
        }
    }

    private Notification build(String title, String text, int percent, int unused, boolean idle) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
            b.setPriority(Notification.PRIORITY_LOW);
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle(title);
        b.setContentText(text);
        b.setOngoing(Downloads.running);
        b.setOnlyAlertOnce(true);
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        b.setContentIntent(PendingIntent.getActivity(this, 500, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        if (percent >= 0) {
            b.setProgress(100, percent, Downloads.bytesTotal <= 0);
        }
        if (Downloads.running) {
            Intent pauseIntent = new Intent(this, DownloadService.class);
            pauseIntent.setAction(Downloads.paused ? ACTION_RESUME : ACTION_PAUSE);
            b.addAction(new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif),
                    Downloads.paused ? "كمّل" : "وقف", PendingIntent.getService(this, 501, pauseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
            Intent cancelIntent = new Intent(this, DownloadService.class);
            cancelIntent.setAction(ACTION_CANCEL);
            b.addAction(new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif),
                    "إلغاء", PendingIntent.getService(this, 502, cancelIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
        }
        return b.build();
    }

    private static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL, "تنزيل التلاوات",
                NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    // ------------------------------------------------------------ queue persist

    private static void saveQueue(Context c, String reciterId, int[] surahs, boolean small) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < surahs.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(surahs[i]);
        }
        c.getSharedPreferences(Downloads.PREFS, MODE_PRIVATE).edit()
                .putString(Downloads.KEY_QUEUE, reciterId + "|" + sb.toString() + "|" + (small ? "1" : "0"))
                .apply();
    }

    private static String[] savedQueue(Context c) {
        SharedPreferences sp = c.getSharedPreferences(Downloads.PREFS, MODE_PRIVATE);
        String raw = sp.getString(Downloads.KEY_QUEUE, "");
        if (raw == null || raw.length() == 0) {
            return null;
        }
        String[] parts = raw.split("\\|");
        if (parts.length != 3) {
            return null;
        }
        return parts;
    }

    private static void clearQueue(Context c) {
        c.getSharedPreferences(Downloads.PREFS, MODE_PRIVATE).edit().remove(Downloads.KEY_QUEUE).apply();
    }

    private static int[] parse(String csv) {
        if (csv == null || csv.length() == 0) {
            return new int[0];
        }
        String[] parts = csv.split(",");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].trim());
            } catch (Exception e) {
                out[i] = 0;
            }
        }
        return out;
    }
}
