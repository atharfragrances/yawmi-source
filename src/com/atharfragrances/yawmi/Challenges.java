package com.atharfragrances.yawmi;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

/**
 * The wake up challenges. They are meant to be hard to do while half asleep,
 * so the alarm actually wakes the person up instead of being swiped away.
 */
public final class Challenges {

    public static final int MATH = 0, MEMORY = 1, TYPING = 2, SHAKE = 3, PHOTO = 4, MATH5 = 5;
    public static final String[] NAMES = {"مسألة حساب", "لعبة ذاكرة", "اكتب عبارة", "رجّ الموبايل", "صوّر حاجة", "٥ مسائل حساب"};

    public interface OnSolved {
        void solved();
    }

    public interface OnProgress {
        void changed(int done);
    }

    /** Set by the alarm screen so a killed app can carry on from the same count. */
    public static int math5Start;
    public static OnProgress math5Progress;

    private Challenges() {
    }

    public static View build(Activity a, int type, int difficulty, final OnSolved callback) {
        switch (type) {
            case MATH5:
                return mathFive(a, difficulty, callback);
            case PHOTO:
                return photo(a, callback);
            case MEMORY:
                return memory(a, difficulty, callback);
            case TYPING:
                return typing(a, difficulty, callback);
            case SHAKE:
                return shake(a, difficulty, callback);
            case MATH:
            default:
                return math(a, difficulty, callback);
        }
    }

    private static LinearLayout shell(Context c, String title, String hint) {
        LinearLayout box = Ui.v(c);
        box.setGravity(Gravity.CENTER);
        TextView t = Ui.text(c, title, 20, Ui.INK, 700);
        t.setGravity(Gravity.CENTER);
        box.addView(t, Ui.margins(c, 0, 0, 0, 6));
        if (hint != null) {
            TextView h = Ui.text(c, hint, 13.5f, Ui.MUTED, 400);
            h.setGravity(Gravity.CENTER);
            box.addView(h, Ui.margins(c, 0, 0, 0, 16));
        }
        return box;
    }

    /** تحدي الصورة: بيصوّر الحاجة المرجعية ويقارنها. لو مفيش كاميرا/مرجع بيرجع لتحدي الكتابة. */
    private static View photo(final Activity a, final OnSolved callback) {
        final Context c = a;
        boolean cameraOk = Photo.hasCamera(c);
        boolean referenceOk = Photo.hasReference(c);
        boolean permissionOk = c.checkSelfPermission(android.Manifest.permission.CAMERA)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (!ChallengeLogic.photoUsable(cameraOk, referenceOk, permissionOk)) {
            return typing(a, 1, callback);
        }
        LinearLayout box = shell(c, "صوّر الحاجة اللي اتفقنا عليها",
                "المنبه مش هيقف غير لما الصورة تشبه الصورة المرجعية.");
        final TextView status = Ui.text(c, "", 13, Ui.MUTED, 400);
        status.setGravity(Gravity.CENTER);
        TextView btn = Ui.button(c, "افتح الكاميرا", true);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!(a instanceof FajrAlarmActivity)) {
                    callback.solved();
                    return;
                }
                Photo.clearChallenge(c);
                status.setText("بيفتح الكاميرا…");
                ((FajrAlarmActivity) a).startPhotoCapture(new Runnable() {
                    @Override
                    public void run() {
                        if (Photo.matches(c)) {
                            callback.solved();
                        } else {
                            status.setText("الصورة مش قريبة من المرجع. جرّب تقرّب وتصوّر تاني.");
                        }
                    }
                });
            }
        });
        box.addView(btn);
        box.addView(status, Ui.margins(c, 0, 12, 0, 0));
        return box;
    }

    private static EditText numberInput(Context c) {
        EditText input = new EditText(c);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setTextSize(20);
        input.setGravity(Gravity.CENTER);
        input.setTextColor(Ui.INK);
        input.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 14, c));
        input.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
        return input;
    }

    // ---------------------------------------------------------------- math

    private static View math(Activity a, int difficulty, final OnSolved callback) {
        final Context c = a;
        final Random random = new Random();
        final int[] answer = new int[1];
        final LinearLayout box = shell(c, "فك المسألة عشان تقوم",
                difficulty == 0 ? "سهل" : (difficulty == 1 ? "متوسط" : "صعب"));

        final TextView problem = Ui.text(c, "", 34, Ui.GOLD, 700);
        problem.setGravity(Gravity.CENTER);
        box.addView(problem, Ui.margins(c, 0, 10, 0, 18));

        final EditText input = numberInput(c);
        input.setHint("الإجابة");
        box.addView(input, Ui.margins(c, 30, 0, 30, 14));

        final TextView error = Ui.text(c, "", 13, Ui.RED_SOFT, 600);
        error.setGravity(Gravity.CENTER);
        box.addView(error, Ui.margins(c, 0, 0, 0, 10));

        final Runnable newProblem = new Runnable() {
            @Override
            public void run() {
                ChallengeLogic.Problem next = ChallengeLogic.newProblem(difficulty, random);
                problem.setText(next.text);
                answer[0] = next.answer;
                input.setText("");
                error.setText("");
            }
        };
        newProblem.run();

        TextView check = Ui.button(c, "تأكيد", true);
        check.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ChallengeLogic.answerMatches(answer[0], input.getText().toString())) {
                    callback.solved();
                    return;
                }
                error.setText("الإجابة مش صح، جرّب تاني");
                newProblem.run();
            }
        });
        box.addView(check, Ui.margins(c, 30, 0, 30, 0));
        return box;
    }

    /** خمس مسائل ورا بعض: لازم كلهم صح، وأي غلطة بترجّع العدد من الأول. */
    private static View mathFive(Activity a, int difficulty, final OnSolved callback) {
        final Context c = a;
        final Random random = new Random();
        final int total = ChallengeLogic.TOTAL_MATH5;
        final int[] done = new int[]{Math.max(0, Math.min(total - 1, math5Start))};
        math5Start = 0;
        final int[] answer = new int[1];

        final LinearLayout box = shell(c, "٥ مسائل عشان تقوم",
                "لازم ٥ إجابات صح ورا بعض. أي غلطة بترجّعك من الأول.");

        final TextView counter = Ui.text(c, "0 / " + total, 15, Ui.MUTED, 700);
        counter.setGravity(Gravity.CENTER);
        box.addView(counter, Ui.margins(c, 0, 4, 0, 6));

        final LinearLayout bar = Ui.bar(c, 0, Ui.GOLD, 8);
        box.addView(bar, Ui.margins(c, 30, 0, 30, 14));

        final TextView problem = Ui.text(c, "", 34, Ui.GOLD, 700);
        problem.setGravity(Gravity.CENTER);
        box.addView(problem, Ui.margins(c, 0, 0, 0, 16));

        final EditText input = numberInput(c);
        input.setHint("الإجابة");
        box.addView(input, Ui.margins(c, 30, 0, 30, 12));

        final TextView error = Ui.text(c, "", 13, Ui.RED_SOFT, 600);
        error.setGravity(Gravity.CENTER);
        box.addView(error, Ui.margins(c, 0, 0, 0, 10));

        final Runnable newProblem = new Runnable() {
            @Override
            public void run() {
                ChallengeLogic.Problem next = ChallengeLogic.newProblem(difficulty, random);
                problem.setText(next.text);
                answer[0] = next.answer;
                counter.setText(done[0] + " / " + total);
                bar.removeAllViews();
                int percent = Math.round(done[0] * 100f / total);
                View fill = new View(c);
                fill.setBackground(Ui.shape(Ui.GOLD, 999, c));
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, Ui.dp(c, 8));
                flp.weight = Math.max(0.0001f, percent / 100f);
                bar.addView(fill, flp);
                View rest = new View(c);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, Ui.dp(c, 8));
                rlp.weight = Math.max(0.0001f, (100 - percent) / 100f);
                bar.addView(rest, rlp);
                input.setText("");
            }
        };
        newProblem.run();

        TextView check = Ui.button(c, "تأكيد", true);
        check.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean right = ChallengeLogic.answerMatches(answer[0], input.getText().toString());
                done[0] = ChallengeLogic.afterAnswer(done[0], right);
                if (math5Progress != null) {
                    math5Progress.changed(done[0]);
                }
                if (!right) {
                    error.setText("غلط — نبدأ من الأول");
                    newProblem.run();
                    return;
                }
                if (ChallengeLogic.allDone(done[0], total)) {
                    callback.solved();
                    return;
                }
                error.setText("");
                newProblem.run();
            }
        });
        box.addView(check, Ui.margins(c, 30, 0, 30, 0));
        return box;
    }

    // ---------------------------------------------------------------- memory

    private static View memory(Activity a, final int difficulty, final OnSolved callback) {
        final Context c = a;
        final Random random = new Random();
        final int length = ChallengeLogic.memoryLength(difficulty);
        final String[] code = new String[1];

        final LinearLayout box = shell(c, "احفظ الأرقام دي", "هتختفي بعد " + ChallengeLogic.memoryShowSeconds(difficulty) + " ثواني");
        final TextView digits = Ui.text(c, "", 40, Ui.GOLD, 700);
        digits.setGravity(Gravity.CENTER);
        box.addView(digits, Ui.margins(c, 0, 10, 0, 18));

        final EditText input = numberInput(c);
        input.setHint("اكتب الأرقام");
        input.setVisibility(View.INVISIBLE);
        box.addView(input, Ui.margins(c, 30, 0, 30, 14));

        final TextView error = Ui.text(c, "", 13, Ui.RED_SOFT, 600);
        error.setGravity(Gravity.CENTER);
        box.addView(error, Ui.margins(c, 0, 0, 0, 10));

        final TextView check = Ui.button(c, "تأكيد", true);
        check.setVisibility(View.INVISIBLE);
        box.addView(check, Ui.margins(c, 30, 0, 30, 0));

        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable[] show = new Runnable[1];
        show[0] = new Runnable() {
            @Override
            public void run() {
                code[0] = ChallengeLogic.newCode(length, random);
                digits.setTextSize(40);
                digits.setText(code[0]);
                input.setText("");
                input.setVisibility(View.INVISIBLE);
                check.setVisibility(View.INVISIBLE);
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        digits.setText("• • • •");
                        digits.setTextSize(30);
                        input.setVisibility(View.VISIBLE);
                        check.setVisibility(View.VISIBLE);
                        input.requestFocus();
                    }
                }, ChallengeLogic.memoryShowSeconds(difficulty) * 1000L);
            }
        };
        show[0].run();

        check.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ChallengeLogic.codeMatches(code[0], input.getText().toString())) {
                    callback.solved();
                    return;
                }
                // a fresh code is shown again, otherwise a wrong try would leave the alarm unclosable
                error.setText("الأرقام مش زي ما هي — أرقام جديدة جاية");
                show[0].run();
            }
        });
        return box;
    }

    // ---------------------------------------------------------------- typing

    private static final String[] PHRASES = {
            "الحمد لله",
            "أستغفر الله وأتوب إليه",
            "اللهم أعني على ذكرك وشكرك وحسن عبادتك"
    };

    private static View typing(Activity a, final int difficulty, final OnSolved callback) {
        final Context c = a;
        final String phrase = ChallengeLogic.phrase(difficulty);
        final LinearLayout box = shell(c, "اكتب العبارة زي ما هي", "بالظبط، من غير زيادة ولا نقصان");

        final TextView target = Ui.text(c, phrase, 19, Ui.GOLD, 700);
        target.setGravity(Gravity.CENTER);
        target.setLineSpacing(Ui.dp(c, 5), 1f);
        box.addView(target, Ui.margins(c, 0, 8, 0, 18));

        final EditText input = new EditText(c);
        input.setTextSize(17);
        input.setGravity(Gravity.CENTER);
        input.setTextColor(Ui.INK);
        input.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 14, c));
        input.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
        box.addView(input, Ui.margins(c, 20, 0, 20, 12));

        final TextView error = Ui.text(c, "", 13, Ui.RED_SOFT, 600);
        error.setGravity(Gravity.CENTER);
        box.addView(error, Ui.margins(c, 0, 0, 0, 10));

        TextView check = Ui.button(c, "تأكيد", true);
        check.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ChallengeLogic.phraseMatches(phrase, input.getText().toString())) {
                    callback.solved();
                } else {
                    error.setText("لسه مش مطابقة، جرّب تاني");
                }
            }
        });
        box.addView(check, Ui.margins(c, 20, 0, 20, 0));
        return box;
    }

    static String normalize(String s) {
        return ChallengeLogic.normalize(s);
    }

    // ---------------------------------------------------------------- shake

    private static View shake(Activity a, final int difficulty, final OnSolved callback) {
        final Context c = a;
        final int target = ChallengeLogic.shakeTarget(difficulty);
        final LinearLayout box = shell(c, "رجّ الموبايل", "رجّه " + target + " مرة عشان تقوم");

        final TextView counter = Ui.text(c, "0 / " + target, 40, Ui.GOLD, 700);
        counter.setGravity(Gravity.CENTER);
        box.addView(counter, Ui.margins(c, 0, 16, 0, 16));

        final LinearLayout bar = Ui.bar(c, 0, Ui.GOLD, 8);
        box.addView(bar, Ui.margins(c, 20, 0, 20, 16));

        final SensorManager manager = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        final Sensor sensor = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (sensor == null) {
            // no accelerometer: never leave the alarm without a way to be stopped
            return typing(a, difficulty, callback);
        }

        final int[] count = {0};
        final long[] last = {0};
        final SensorEventListener[] listener = new SensorEventListener[1];
        listener[0] = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                float x = event.values[0];
                float y = event.values[1];
                float z = event.values[2];
                long now = System.currentTimeMillis();
                if (ChallengeLogic.shakeCounts(x, y, z, now, last[0])) {
                    last[0] = now;
                    count[0]++;
                    counter.setText(count[0] + " / " + target);
                    int percent = Math.min(100, Math.round(count[0] * 100f / target));
                    bar.removeAllViews();
                    View fill = new View(c);
                    fill.setBackground(Ui.shape(Ui.GOLD, 999, c));
                    LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, Ui.dp(c, 8));
                    flp.weight = Math.max(0.0001f, percent / 100f);
                    bar.addView(fill, flp);
                    View rest = new View(c);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, Ui.dp(c, 8));
                    rlp.weight = Math.max(0.0001f, (100 - percent) / 100f);
                    bar.addView(rest, rlp);
                    if (ChallengeLogic.shakeDone(count[0], target)) {
                        manager.unregisterListener(listener[0]);
                        callback.solved();
                    }
                }
            }

            @Override
            public void onAccuracyChanged(Sensor s, int accuracy) {
            }
        };
        manager.registerListener(listener[0], sensor, SensorManager.SENSOR_DELAY_GAME);
        box.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                manager.unregisterListener(listener[0]);
            }
        });
        return box;
    }
}
