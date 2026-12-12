package com.atharfragrances.yawmi;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

import java.io.File;

/** One shared audio player so playback survives screen rebuilds. */
public final class Audio {

    public interface Listener {
        void onAudio(boolean playing, int positionMs, int durationMs, String error);
    }

    private static MediaPlayer player;
    private static String key;
    private static Listener listener;
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static boolean looping;

    private static final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (player == null) {
                return;
            }
            try {
                if (listener != null) {
                    listener.onAudio(player.isPlaying(), player.getCurrentPosition(), player.getDuration(), null);
                }
            } catch (Exception ignored) {
            }
            handler.postDelayed(this, 500);
        }
    };

    private Audio() {
    }

    public static void setListener(Listener l) {
        listener = l;
        if (player != null) {
            handler.removeCallbacks(ticker);
            handler.post(ticker);
        }
    }

    public static String currentKey() {
        return player == null ? null : key;
    }

    public static boolean isPlaying() {
        try {
            return player != null && player.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public static void setLooping(boolean loop) {
        looping = loop;
        try {
            if (player != null) {
                player.setLooping(loop);
            }
        } catch (Exception ignored) {
        }
    }

    public static void toggle(Context c, String url, String newKey) {
        if (player != null && newKey.equals(key)) {
            try {
                if (player.isPlaying()) {
                    player.pause();
                    if (listener != null) {
                        listener.onAudio(false, player.getCurrentPosition(), player.getDuration(), null);
                    }
                    return;
                } else {
                    player.start();
                    if (listener != null) {
                        listener.onAudio(true, player.getCurrentPosition(), player.getDuration(), null);
                    }
                    return;
                }
            } catch (Exception e) {
                release();
            }
        }
        play(c, url, newKey);
    }

    public static void play(Context c, String url, String newKey) {
        release();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setDataSource(url);
            player.setLooping(looping);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mp) {
                    mp.start();
                    handler.removeCallbacks(ticker);
                    handler.post(ticker);
                    if (listener != null) {
                        listener.onAudio(true, 0, mp.getDuration(), null);
                    }
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    if (listener != null) {
                        listener.onAudio(false, mp.getDuration(), mp.getDuration(), null);
                    }
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    if (listener != null) {
                        listener.onAudio(false, 0, 0, "مش قادر أشغّل التلاوة — اتأكد من النت");
                    }
                    release();
                    return true;
                }
            });
            key = newKey;
            player.prepareAsync();
            if (listener != null) {
                listener.onAudio(false, 0, 0, null);
            }
        } catch (Exception e) {
            if (listener != null) {
                listener.onAudio(false, 0, 0, "مش قادر أشغّل التلاوة");
            }
            release();
        }
    }

    public static int position() {
        try {
            return player == null ? -1 : player.getCurrentPosition();
        } catch (Exception e) {
            return -1;
        }
    }

    public static void setSpeed(float speed) {
        try {
            if (player != null) {
                android.media.PlaybackParams params = new android.media.PlaybackParams();
                params.setSpeed(Math.max(0.5f, Math.min(2f, speed)));
                player.setPlaybackParams(params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void seek(int ms) {
        try {
            if (player != null) {
                player.seekTo(ms);
            }
        } catch (Exception ignored) {
        }
    }

    public static void stop() {
        release();
        if (listener != null) {
            listener.onAudio(false, 0, 0, null);
        }
    }

    private static void release() {
        handler.removeCallbacks(ticker);
        try {
            if (player != null) {
                player.stop();
                player.release();
            }
        } catch (Exception ignored) {
        }
        player = null;
        key = null;
    }

    public static String time(int ms) {
        if (ms <= 0) {
            return "0:00";
        }
        int total = ms / 1000;
        int m = total / 60;
        int s = total % 60;
        return m + ":" + (s < 10 ? "0" + s : String.valueOf(s));
    }

    public static File offlineFile(Context c, int reciter, int surah) {
        File dir = new File(c.getExternalFilesDir(null), "audio/" + reciter);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, (surah < 10 ? "00" : surah < 100 ? "0" : "") + surah + ".mp3");
    }
}
