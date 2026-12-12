package com.atharfragrances.yawmi;

import java.util.Random;

/**
 * The pure logic behind the six wake up challenges, with no Android types at all,
 * so it can be compiled and tested on a plain JVM.
 */
public final class ChallengeLogic {

    public static final String[] PHRASES = {
            "الحمد لله",
            "أستغفر الله وأتوب إليه",
            "اللهم أعني على ذكرك وشكرك وحسن عبادتك"
    };

    public static final int TOTAL_MATH5 = 5;
    public static final float SHAKE_THRESHOLD = 13f;
    public static final long SHAKE_DEBOUNCE_MS = 220L;

    private ChallengeLogic() {
    }

    // ---------------------------------------------------------------- arithmetic

    public static final class Problem {
        public final String text;
        public final int answer;

        Problem(String text, int answer) {
            this.text = text;
            this.answer = answer;
        }
    }

    public static int range(int difficulty) {
        if (difficulty <= 0) {
            return 9;
        }
        if (difficulty == 1) {
            return 30;
        }
        return 99;
    }

    public static Problem newProblem(int difficulty, Random random) {
        int max = range(difficulty);
        int x = 1 + random.nextInt(max);
        int y = 1 + random.nextInt(max);
        if (difficulty >= 2) {
            if (random.nextInt(2) == 0) {
                return new Problem(x + " × " + y + " = ؟", x * y);
            }
            int product = x * y;
            return new Problem(product + " ÷ " + x + " = ؟", y);
        }
        if (random.nextInt(2) == 0 || x < y) {
            return new Problem(x + " + " + y + " = ؟", x + y);
        }
        return new Problem(x + " − " + y + " = ؟", x - y);
    }

    /** True when what the person typed is exactly the right number. */
    public static boolean answerMatches(int expected, String typed) {
        if (typed == null) {
            return false;
        }
        try {
            return Integer.parseInt(typed.trim()) == expected;
        } catch (Exception e) {
            return false;
        }
    }

    /** The running count for the five-in-a-row challenge: a wrong answer starts over. */
    public static int afterAnswer(int done, boolean right) {
        return right ? done + 1 : 0;
    }

    public static boolean allDone(int done, int total) {
        return done >= total;
    }

    // ---------------------------------------------------------------- memory

    public static int memoryLength(int difficulty) {
        if (difficulty <= 0) {
            return 4;
        }
        return difficulty == 1 ? 6 : 8;
    }

    public static int memoryShowSeconds(int difficulty) {
        return memoryLength(difficulty) / 2;
    }

    public static String newCode(int length, Random random) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    public static boolean codeMatches(String expected, String typed) {
        return expected != null && typed != null && expected.equals(typed.trim());
    }

    // ---------------------------------------------------------------- typing

    /** Ignores diacritics, alef/hamza shapes and extra spaces so a correct answer always passes. */
    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        String out = s.replaceAll("[\\u064B-\\u065F\\u0670]", "");
        out = out.replace('\u0623', '\u0627').replace('\u0625', '\u0627').replace('\u0622', '\u0627');
        out = out.replace('\u0649', '\u064A').replace('\u0629', '\u0647');
        out = out.replaceAll("\\s+", " ").trim();
        return out;
    }

    public static String phrase(int difficulty) {
        return PHRASES[Math.max(0, Math.min(PHRASES.length - 1, difficulty))];
    }

    public static boolean phraseMatches(String expected, String typed) {
        return normalize(expected).equals(normalize(typed));
    }

    // ---------------------------------------------------------------- shake

    public static int shakeTarget(int difficulty) {
        if (difficulty <= 0) {
            return 10;
        }
        return difficulty == 1 ? 25 : 50;
    }

    public static float magnitude(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    /** A shake counts only when it is strong enough and far enough from the last one. */
    public static boolean shakeCounts(float x, float y, float z, long now, long lastCountedAt) {
        return magnitude(x, y, z) > SHAKE_THRESHOLD && (now - lastCountedAt) > SHAKE_DEBOUNCE_MS;
    }

    public static boolean shakeDone(int count, int target) {
        return count >= target;
    }

    // ---------------------------------------------------------------- alarm screen

    /** Volume up, volume down and mute are swallowed while the alarm is on screen. */
    public static final int KEY_VOLUME_UP = 24;
    public static final int KEY_VOLUME_DOWN = 25;
    public static final int KEY_VOLUME_MUTE = 164;

    public static boolean isVolumeKey(int keyCode) {
        return keyCode == KEY_VOLUME_UP || keyCode == KEY_VOLUME_DOWN || keyCode == KEY_VOLUME_MUTE;
    }

    /** The alarm stream always goes to the top when the alarm rings. */
    public static int alarmVolume(int current, int max) {
        return max > 0 ? max : current;
    }

    // ---------------------------------------------------------------- photo

    /** The photo challenge is only usable with a camera, a saved reference and the permission. */
    public static boolean photoUsable(boolean hasCamera, boolean hasReference, boolean permissionGranted) {
        return hasCamera && hasReference && permissionGranted;
    }
}
