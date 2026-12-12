package com.atharfragrances.yawmi;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.Handler;
import android.os.Looper;

/**
 * مشغل آية آية: يقرا نطاق آيات بالترتيب، ويكرر الآية أو النطاق أو يفضل شغال،
 * بسرعة تختارها. الملفات من everyayah.com (تسجيلات آية آية) وبتتقرا من النت وقت التشغيل.
 */
public final class VersePlayer {

    public static final class Reciter {
        public final String folder;
        public final String name;
        public final String rewaya;

        Reciter(String folder, String name, String rewaya) {
            this.folder = folder;
            this.name = name;
            this.rewaya = rewaya;
        }
    }

    /** القرّاء المتاحين للتشغيل آية آية (كل مجلد متأكد منه على everyayah.com). */
    public static final Reciter[] RECITERS = {
            new Reciter("Alafasy_128kbps", "مشاري العفاسي", "حفص · ١٢٨"),
            new Reciter("Husary_128kbps", "محمود خليل الحصري", "حفص · ١٢٨"),
            new Reciter("Husary_Muallim_128kbps", "الحصري — المصحف المعلّم", "حفص · ١٢٨"),
            new Reciter("Abdul_Basit_Murattal_192kbps", "عبد الباسط عبد الصمد — مرتل", "حفص · ١٩٢"),
            new Reciter("Minshawy_Murattal_128kbps", "محمد صديق المنشاوي — مرتل", "حفص · ١٢٨"),
            new Reciter("Minshawy_Teacher_128kbps", "المنشاوي — المعلّم", "حفص · ١٢٨"),
            new Reciter("MaherAlMuaiqly128kbps", "ماهر المعيقلي", "حفص · ١٢٨"),
            new Reciter("Abdurrahmaan_As-Sudais_192kbps", "عبد الرحمن السديس", "حفص · ١٩٢"),
            new Reciter("Yasser_Ad-Dussary_128kbps", "ياسر الدوسري", "حفص · ١٢٨"),
            new Reciter("Ghamadi_40kbps", "سعد الغامدي", "حفص · ٤٠"),
            new Reciter("Hani_Rifai_192kbps", "هاني الرفاعي", "حفص · ١٩٢"),
            new Reciter("Muhammad_Ayyoub_128kbps", "محمد أيوب", "حفص · ١٢٨"),
            new Reciter("Ali_Jaber_64kbps", "علي جابر", "حفص · ٦٤"),
            new Reciter("Nasser_Alqatami_128kbps", "ناصر القطامي", "حفص · ١٢٨"),
            new Reciter("Muhsin_Al_Qasim_192kbps", "محسن القاسم", "حفص · ١٩٢"),
    };

    public interface Listener {
        void onVerse(int sura, int aya, boolean playing, String error);
    }

    /** ٠ = مرة، ١ = كرر الآية، ٢ = كرر النطاق، ٣ = بلا توقف. */
    public static final String[] REPEAT_NAMES = {"مرة واحدة", "كرر الآية", "كرر النطاق", "بلا توقف"};

    private static MediaPlayer player;
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Listener listener;

    private static String folder = "Alafasy_128kbps";
    private static int sura = 1;
    private static int from = 1;
    private static int to = 1;
    private static int current = 0;
    private static int repeat = 0;
    private static float speed = 1f;
    private static boolean active;
    private static String lastError;

    private VersePlayer() {
    }

    public static int indexOf(String reciterFolder) {
        for (int i = 0; i < RECITERS.length; i++) {
            if (RECITERS[i].folder.equals(reciterFolder)) {
                return i;
            }
        }
        return 0;
    }

    public static Reciter reciter(String reciterFolder) {
        return RECITERS[indexOf(reciterFolder)];
    }

    public static String url(String reciterFolder, int suraNumber, int aya) {
        return "https://everyayah.com/data/" + reciterFolder + "/"
                + pad(suraNumber) + pad(aya) + ".mp3";
    }

    private static String pad(int n) {
        if (n < 10) {
            return "00" + n;
        }
        if (n < 100) {
            return "0" + n;
        }
        return String.valueOf(n);
    }

    public static void setListener(Listener l) {
        listener = l;
    }

    public static boolean active() {
        return active;
    }

    public static int currentAya() {
        return current;
    }

    public static int currentSura() {
        return sura;
    }

    public static String currentFolder() {
        return folder;
    }

    public static String error() {
        return lastError;
    }

    public static void start(Context c, String reciterFolder, int suraNumber, int fromAya, int toAya,
                             int repeatMode, float playbackSpeed) {
        stop(c);
        folder = reciterFolder == null || reciterFolder.length() == 0 ? "Alafasy_128kbps" : reciterFolder;
        sura = Math.max(1, Math.min(114, suraNumber));
        from = Math.max(1, Math.min(Quran.suraAyas(sura), fromAya));
        to = Math.max(from, Math.min(Quran.suraAyas(sura), toAya));
        repeat = Math.max(0, Math.min(3, repeatMode));
        speed = playbackSpeed <= 0 ? 1f : playbackSpeed;
        current = from;
        active = true;
        lastError = null;
        playCurrent(c);
    }

    private static void playCurrent(final Context c) {
        release();
        try {
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            mp.setDataSource(url(folder, sura, current));
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer p) {
                    try {
                        if (speed != 1f) {
                            PlaybackParams params = new PlaybackParams();
                            params.setSpeed(speed);
                            p.setPlaybackParams(params);
                        }
                    } catch (Exception ignored) {
                    }
                    p.start();
                    notifyState(true, null);
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer p) {
                    advance(c);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer p, int what, int extra) {
                    lastError = "مش قادر أجيب تلاوة الآية — اتأكد من النت";
                    active = false;
                    notifyState(false, lastError);
                    release();
                    return true;
                }
            });
            mp.prepareAsync();
            notifyState(false, null);
        } catch (Exception e) {
            lastError = "مش قادر أشغّل التلاوة";
            active = false;
            notifyState(false, lastError);
            release();
        }
    }

    private static void advance(Context c) {
        if (!active) {
            return;
        }
        if (repeat == 1) {
            playCurrent(c);
            return;
        }
        if (current < to) {
            current++;
            playCurrent(c);
            return;
        }
        if (repeat == 3 || repeat == 2) {
            current = from;
            playCurrent(c);
            return;
        }
        active = false;
        notifyState(false, null);
        release();
    }

    private static void notifyState(boolean playing, String err) {
        if (listener != null) {
            try {
                listener.onVerse(sura, current, playing, err);
            } catch (Exception ignored) {
            }
        }
    }

    public static void setSpeed(float playbackSpeed) {
        speed = playbackSpeed <= 0 ? 1f : playbackSpeed;
        try {
            if (player != null) {
                PlaybackParams params = new PlaybackParams();
                params.setSpeed(speed);
                player.setPlaybackParams(params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void stop(Context c) {
        active = false;
        release();
        notifyState(false, null);
    }

    private static void release() {
        final MediaPlayer old = player;
        player = null;
        if (old != null) {
            try {
                old.reset();
                old.release();
            } catch (Exception ignored) {
            }
        }
    }
}
