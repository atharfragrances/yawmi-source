package com.atharfragrances.yawmi;

import android.app.Activity;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.content.Intent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Full screen wake up alarm. By default it asks for a challenge before it stops,
 * and it keeps the volume low while the challenge is being solved.
 */
public class FajrAlarmActivity extends Activity {

    private MediaPlayer player;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ProgressBar holdBar;
    private TextView holdHint;
    private LinearLayout host;
    private FrameLayout challengeHost;
    private TextView stepLabel;
    private float held;
    private boolean dismissed;
    private int holdSeconds = 5;
    private int volumeStep;
    private boolean challengeActive;
    private Vibrator vibrator;
    private final ArrayList<Integer> queue = new ArrayList<Integer>();
    private int totalChallenges = 1;
    private int solvedCount;
    private boolean alarmMode;
    private int alarmId;
    private int alarmChallengeType = Challenges.MATH5;

    private static boolean busy;
    private static final ArrayList<Integer> waiting = new ArrayList<Integer>();

    /** True while one alarm screen is open, so a second alarm can wait its turn. */
    public static boolean isBusy() {
        return busy;
    }

    public static void enqueue(int id) {
        if (!waiting.contains(id)) {
            waiting.add(id);
        }
    }

    private final Runnable volumeLoop = new Runnable() {
        @Override
        public void run() {
            if (dismissed || player == null) {
                return;
            }
            float target = challengeActive ? 0.35f : 1.0f;
            float step = challengeActive ? 0.35f : 0.06f;
            if (volumeStep < target * 100) {
                volumeStep = Math.min((int) (target * 100), volumeStep + (int) (step * 100));
                try {
                    player.setVolume(volumeStep / 100f, volumeStep / 100f);
                } catch (Exception ignored) {
                }
            }
            handler.postDelayed(this, 700);
        }
    };

    private final Runnable holdTick = new Runnable() {
        @Override
        public void run() {
            held += 0.05f;
            if (held >= holdSeconds) {
                finishAlarm();
                return;
            }
            if (holdBar != null) {
                holdBar.setProgress((int) (held * 100 / holdSeconds));
            }
            if (holdHint != null) {
                holdHint.setText("كمّل... باقي " + String.format(java.util.Locale.US, "%.1f", Math.max(0, holdSeconds - held)) + " ثانية");
            }
            handler.postDelayed(this, 50);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        setVolumeControlStream(AudioManager.STREAM_ALARM);

        final Prefs prefs = App.get(this).prefs();
        holdSeconds = prefs.wakeHoldSeconds();
        alarmId = getIntent().getIntExtra("id", 0);
        alarmMode = alarmId > 0 || getIntent().getBooleanExtra("alarm", false);
        busy = true;

        int minutes = getIntent().getIntExtra("minutes", -1);
        String timeText = minutes > 0 ? PrayerCalc.format(minutes) : Days.clock(System.currentTimeMillis());

        LinearLayout root = Ui.v(this);
        root.setBackgroundColor(Ui.BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(root, this, 22, 26, 22, 22);

        TextView label = Ui.text(this, alarmMode ? "منبه الفجر" : "حان وقت صلاة الفجر", 19, Ui.GOLD, 700);
        label.setGravity(Gravity.CENTER);
        root.addView(label, Ui.margins(this, 0, 0, 0, 6));

        TextView clock = Ui.text(this, timeText, 34, Ui.INK, 700);
        clock.setGravity(Gravity.CENTER);
        root.addView(clock, Ui.margins(this, 0, 0, 0, 4));

        stepLabel = Ui.text(this, "", 12.5f, Ui.MUTED, 600);
        stepLabel.setGravity(Gravity.CENTER);
        root.addView(stepLabel, Ui.margins(this, 0, 0, 0, 10));

        challengeHost = new FrameLayout(this);
        LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        chLp.weight = 1;
        root.addView(challengeHost, chLp);

        host = Ui.v(this);
        host.setGravity(Gravity.CENTER);
        challengeHost.addView(host, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        TextView dua = Ui.text(this, "«الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور»", 14, Ui.MUTED, 400);
        dua.setGravity(Gravity.CENTER);
        root.addView(dua, Ui.margins(this, 0, 10, 0, 10));

        TextView stop;
        if (alarmMode) {
            stop = Ui.button(this, "إيقاف", true);
            stop.setTextSize(19);
            Ui.pad(stop, this, 26, 18, 26, 18);
            stop.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onStopPressed();
                }
            });
        } else {
            stop = Ui.button(this, "اقفل منبه النهاردة بس", false);
            stop.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs p = App.get(FajrAlarmActivity.this).prefs();
                    p.setSkipFajrDay(Days.today());
                    Alarms.reschedule(FajrAlarmActivity.this);
                    finishAlarm();
                }
            });
        }
        root.addView(stop, Ui.margins(this, 0, 0, 0, 0));

        setContentView(root);
        if (alarmMode) {
            // the sound, the vibration and the notification live in the service so that
            // locking the phone or leaving the app cannot silence the alarm
            AlarmService.start(this, alarmId, minutes > 0 ? minutes : 0);
        } else {
            playSound();
            handler.postDelayed(volumeLoop, 500);
            if (prefs.vibrate()) {
                startVibration();
            }
        }
        if (alarmMode) {
            startAlarmMode(prefs);
        } else if (prefs.challengeMode()) {
            startChallenges(prefs);
        } else {
            showHold();
        }
    }

    // ---------------------------------------------------------------- alarm mode

    private void startAlarmMode(Prefs prefs) {
        Alarm.Item item = alarmId > 0 ? Alarm.byId(prefs, alarmId) : null;
        if (item != null) {
            alarmChallengeType = item.challenge;
        }
        // no grace window: the challenge starts the moment the alarm rings
        startAlarmChallenge(prefs);
    }

    private void startAlarmChallenge(Prefs prefs) {
        challengeActive = true;
        stepLabel.setText("");
        host.removeAllViews();
        int type = alarmChallengeType;
        if (type < 0 || type >= Challenges.NAMES.length) {
            type = Challenges.MATH5;
        }
        if (type == Challenges.MATH5) {
            // carry on from the same count if the app was killed in the middle
            Challenges.math5Start = prefs.alarmDone(alarmId);
            Challenges.math5Progress = new Challenges.OnProgress() {
                @Override
                public void changed(int done) {
                    App.get(FajrAlarmActivity.this).prefs().setAlarmDone(alarmId, done);
                }
            };
        } else {
            Challenges.math5Progress = null;
        }
        View view = Challenges.build(this, type, prefs.difficulty(), new Challenges.OnSolved() {
            @Override
            public void solved() {
                challengeActive = false;
                Challenges.math5Progress = null;
                App.get(FajrAlarmActivity.this).prefs().setAlarmDone(alarmId, 0);
                App.get(FajrAlarmActivity.this).db().setWake(Days.today(), 1);
                stopVibration();
                showDone();
            }
        });
        host.addView(view);
    }

    /** The only way out is solving the challenge; this button never closes the alarm. */
    private void onStopPressed() {
        if (challengeActive) {
            toastSafe("لازم تحل التحدي عشان المنبه يقف");
            return;
        }
        startAlarmChallenge(App.get(FajrAlarmActivity.this).prefs());
    }

    // ---------------------------------------------------------------- challenges

    private Runnable photoCallback;

    /** بتتنادى من تحدي الصورة: بيفتح الكاميرا وبيرجع بالنتيجة. */
    public void startPhotoCapture(Runnable onDone) {
        photoCallback = onDone;
        if (!Photo.hasCamera(this)) {
            photoCallback = null;
            toastSafe("مفيش كاميرا متاحة على الجهاز");
            return;
        }
        try {
            startActivityForResult(Photo.capture(this, "challenge.jpg"), Photo.REQ_CHALLENGE);
        } catch (Exception e) {
            photoCallback = null;
            toastSafe("مش قادر أفتح الكاميرا");
        }
    }

    private void toastSafe(String message) {
        try {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != Photo.REQ_CHALLENGE) {
            return;
        }
        Runnable cb = photoCallback;
        photoCallback = null;
        if (cb != null) {
            cb.run();
        }
    }

    private void startChallenges(Prefs prefs) {
        List<Integer> types = prefs.challenges();
        queue.clear();
        queue.addAll(types);
        totalChallenges = Math.max(1, queue.size());
        solvedCount = 0;
        challengeActive = true;
        nextChallenge(prefs);
    }

    private void nextChallenge(final Prefs prefs) {
        if (queue.isEmpty()) {
            challengeActive = false;
            showDone();
            return;
        }
        int type = queue.remove(0);
        if (type == Challenges.PHOTO && (!Photo.hasCamera(this) || !Photo.hasReference(this))) {
            type = Challenges.TYPING;
        }
        stepLabel.setText("تحدي " + (solvedCount + 1) + " من " + totalChallenges);
        host.removeAllViews();
        final int builtType = type;
        View challenge = Challenges.build(this, builtType, prefs.difficulty(), new Challenges.OnSolved() {
            @Override
            public void solved() {
                solvedCount++;
                nextChallenge(prefs);
            }
        });
        host.addView(challenge, Ui.margins(this, 0, 0, 0, 0));
    }

    private void showDone() {
        host.removeAllViews();
        LinearLayout box = Ui.v(this);
        box.setGravity(Gravity.CENTER);
        TextView title = Ui.text(this, "صباح الخير", 26, Ui.GOLD, 700);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView sub = Ui.text(this, "ربنا يجعله يوم خير عليك", 15, Ui.MUTED, 600);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub, Ui.margins(this, 0, 8, 0, 22));
        TextView done = Ui.button(this, "أنا صاحي", true);
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishAlarm();
            }
        });
        box.addView(done);
        host.addView(box);
        stopVibration();
    }

    private void showHold() {
        stepLabel.setText("");
        host.removeAllViews();
        LinearLayout box = Ui.v(this);
        box.setGravity(Gravity.CENTER);

        holdBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        holdBar.setMax(100);
        holdBar.setProgress(0);
        box.addView(holdBar, Ui.margins(this, 20, 0, 20, 12));

        holdHint = Ui.text(this, "فضل دايس على الزرار ٥ ثواني عشان تقوم", 15, Ui.MUTED, 600);
        holdHint.setGravity(Gravity.CENTER);
        box.addView(holdHint, Ui.margins(this, 0, 0, 0, 16));

        final TextView hold = Ui.button(this, "فضل دايس ٥ ثواني", true);
        hold.setTextSize(17);
        Ui.pad(hold, this, 26, 16, 26, 16);
        hold.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    held = 0;
                    handler.removeCallbacks(holdTick);
                    handler.postDelayed(holdTick, 50);
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    handler.removeCallbacks(holdTick);
                    held = 0;
                    if (holdBar != null) {
                        holdBar.setProgress(0);
                    }
                    if (holdHint != null) {
                        holdHint.setText("فضل دايس على الزرار ٥ ثواني عشان تقوم");
                    }
                    return true;
                }
                return false;
            }
        });
        box.addView(hold);
        host.addView(box);
    }

    // ---------------------------------------------------------------- sound + vibration

    private void playSound() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                int target = (int) (max * 0.8f);
                if (am.getStreamVolume(AudioManager.STREAM_ALARM) < target) {
                    am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0);
                }
            }
            player = new MediaPlayer();
            android.content.res.AssetFileDescriptor afd = getResources().openRawResourceFd(R.raw.adhan);
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setLooping(true);
            player.prepare();
            volumeStep = App.get(this).prefs().gradual() ? 12 : 100;
            player.setVolume(volumeStep / 100f, volumeStep / 100f);
            player.start();
        } catch (Exception e) {
            player = null;
        }
    }

    private void startVibration() {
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
        }
    }

    private void stopVibration() {
        try {
            if (vibrator != null) {
                vibrator.cancel();
            }
        } catch (Exception ignored) {
        }
    }

    // ---------------------------------------------------------------- finish

    private void finishAlarm() {
        if (dismissed) {
            return;
        }
        dismissed = true;
        handler.removeCallbacks(volumeLoop);
        handler.removeCallbacks(holdTick);
        stopVibration();
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
        Prefs prefs = App.get(this).prefs();
        if (alarmMode) {
            App.get(this).db().setWake(Days.today(), 1);
            prefs.setAlarmDone(alarmId, 0);
            Challenges.math5Progress = null;
            AlarmService.stop(this);
            Notifier.cancelAlarm(this, alarmId);
            Alarm.schedule(this);
        } else {
            Notifier.cancelPrayer(this, PrayerCalc.FAJR);
        }
        int confirm = prefs.confirmMinutes();
        if (confirm > 0) {
            prefs.setPendingConfirm(System.currentTimeMillis() + confirm * 60000L);
            Alarms.scheduleConfirmCheck(this, confirm);
        }
        Notifier.showOngoing(this);
        finish();
    }

    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if (alarmMode && ChallengeLogic.isVolumeKey(keyCode)) {
            // the volume keys are not a way out of the alarm
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, android.view.KeyEvent event) {
        if (alarmMode && ChallengeLogic.isVolumeKey(keyCode)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        // Back never dismisses the alarm.
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(volumeLoop);
        handler.removeCallbacks(holdTick);
        stopVibration();
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
        busy = false;
        if (!waiting.isEmpty()) {
            int next = waiting.remove(0);
            try {
                Intent nextAlarm = new Intent(this, FajrAlarmActivity.class);
                nextAlarm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                nextAlarm.putExtra("alarm", true);
                nextAlarm.putExtra("id", next);
                startActivity(nextAlarm);
            } catch (Exception ignored) {
                // its notification is still there to tap
            }
        }
        super.onDestroy();
    }
}
