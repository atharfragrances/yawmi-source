package com.atharfragrances.yawmi;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Keeps the alarm ringing until the challenge is solved: the sound, the vibration
 * and the ongoing notification live here, not in the screen, so leaving the app,
 * locking the phone or the system killing the screen never silences the alarm.
 */
public class AlarmService extends Service {

    public static final String ACTION_START = "com.atharfragrances.yawmi.ALARM_START";
    public static final String ACTION_STOP = "com.atharfragrances.yawmi.ALARM_STOP";
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_MINUTE = "minute";

    private static int activeId;

    private MediaPlayer player;
    private Vibrator vibrator;
    private AudioManager audio;
    private AudioFocusRequest focusRequest;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int alarmId;

    /** The alarm that is ringing right now, or 0. */
    public static int activeAlarm() {
        return activeId;
    }

    public static void start(Context c, int id, int minute) {
        Intent i = new Intent(c, AlarmService.class);
        i.setAction(ACTION_START);
        i.putExtra(EXTRA_ID, id);
        i.putExtra(EXTRA_MINUTE, minute);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                c.startForegroundService(i);
            } else {
                c.startService(i);
            }
        } catch (Exception ignored) {
            // the notification posted by the receiver still brings the screen back
        }
    }

    public static void stop(Context c) {
        activeId = 0;
        try {
            c.startService(new Intent(c, AlarmService.class).setAction(ACTION_STOP));
        } catch (Exception ignored) {
            // nothing to stop
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        int id = intent == null ? activeId : intent.getIntExtra(EXTRA_ID, activeId);
        int minute = intent == null ? 0 : intent.getIntExtra(EXTRA_MINUTE, 0);
        alarmId = id > 0 ? id : 1;
        activeId = alarmId;
        Notification notification = Notifier.alarmNotification(this, minute, alarmId);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(Notifier.ALARM_ID + alarmId, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(Notifier.ALARM_ID + alarmId, notification);
            }
        } catch (Exception ignored) {
            // without the foreground flag the notification still exists
        }
        // a second start (for example the screen asking again) must not double the sound
        if (player == null) {
            play();
        }
        if (vibrator == null) {
            vibrate();
        }
        handler.removeCallbacks(volumeGuard);
        handler.post(volumeGuard);
        return START_STICKY;
    }

    /** Volume keys pressed outside the app must not be able to hush the alarm. */
    private final Runnable volumeGuard = new Runnable() {
        @Override
        public void run() {
            try {
                if (audio != null) {
                    int max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                    if (audio.getStreamVolume(AudioManager.STREAM_ALARM) < max) {
                        audio.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
                    }
                }
                if (player != null) {
                    player.setVolume(1f, 1f);
                }
            } catch (Exception ignored) {
                // keep trying on the next tick
            }
            handler.postDelayed(this, 2000);
        }
    };

    private void play() {
        try {
            audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();
            if (audio != null) {
                int max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                audio.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
                if (Build.VERSION.SDK_INT >= 26) {
                    focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                            .setAudioAttributes(attributes)
                            .setWillPauseWhenDucked(false)
                            .setOnAudioFocusChangeListener(new AudioManager.OnAudioFocusChangeListener() {
                                @Override
                                public void onAudioFocusChange(int change) {
                                    if (player != null) {
                                        player.setVolume(1f, 1f);
                                    }
                                }
                            })
                            .build();
                    audio.requestAudioFocus(focusRequest);
                } else {
                    audio.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN);
                }
            }
            player = new MediaPlayer();
            AssetFileDescriptor afd = getResources().openRawResourceFd(R.raw.adhan);
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.setAudioAttributes(attributes);
            player.setLooping(true);
            player.prepare();
            player.setVolume(1f, 1f);
            player.start();
        } catch (Exception e) {
            player = null;
        }
    }

    private void vibrate() {
        try {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) {
                return;
            }
            long[] pattern = {0, 700, 500, 700, 900};
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        } catch (Exception ignored) {
            // a phone without a vibrator still rings
        }
    }

    private void silence() {
        handler.removeCallbacks(volumeGuard);
        try {
            if (vibrator != null) {
                vibrator.cancel();
            }
        } catch (Exception ignored) {
            // nothing to cancel
        }
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
                // already stopped
            }
            player.release();
            player = null;
        }
        try {
            if (audio != null && Build.VERSION.SDK_INT >= 26 && focusRequest != null) {
                audio.abandonAudioFocusRequest(focusRequest);
            }
        } catch (Exception ignored) {
            // focus is released with the process anyway
        }
        activeId = 0;
    }

    @Override
    public void onDestroy() {
        silence();
        super.onDestroy();
    }
}
