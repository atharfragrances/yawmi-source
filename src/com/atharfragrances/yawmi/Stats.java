package com.atharfragrances.yawmi;

public final class Stats {

    private Stats() {
    }

    /** Consecutive complete days, counting back from today (an unfinished today does not break it). */
    public static int streak(Db db) {
        int n = 0;
        String d = Days.today();
        boolean today = true;
        for (int guard = 0; guard < 500; guard++) {
            if (db.inPause(d)) {
                d = Days.add(d, -1);
                today = false;
                continue;
            }
            int[] s = db.statuses(d);
            boolean all = true;
            for (int v : s) {
                if (v == Db.NONE) {
                    all = false;
                }
            }
            if (all) {
                n++;
            } else if (!today) {
                break;
            }
            today = false;
            d = Days.add(d, -1);
        }
        return n;
    }

    /** {logged prayers, possible prayers} over the last `days` days, pause days excluded. */
    public static int[] window(Db db, int days) {
        int logged = 0;
        int total = 0;
        for (int i = 0; i < days; i++) {
            String d = Days.add(Days.today(), -i);
            if (db.inPause(d)) {
                continue;
            }
            total += 5;
            logged += db.loggedCount(d);
        }
        return new int[]{logged, total};
    }

    public static int percent(Db db, int days) {
        int[] w = window(db, days);
        return w[1] == 0 ? 0 : Math.round(100f * w[0] / w[1]);
    }

    /** Percentage per prayer (5 entries) over the last `days` days. */
    public static int[] prayerPercents(Db db, int days) {
        int[] done = new int[5];
        int total = 0;
        for (int i = 0; i < days; i++) {
            String d = Days.add(Days.today(), -i);
            if (db.inPause(d)) {
                continue;
            }
            total++;
            int[] s = db.statuses(d);
            for (int p = 0; p < 5; p++) {
                if (s[p] != Db.NONE) {
                    done[p]++;
                }
            }
        }
        int[] out = new int[5];
        for (int p = 0; p < 5; p++) {
            out[p] = total == 0 ? 0 : Math.round(100f * done[p] / total);
        }
        return out;
    }

    /** How many of the last `days` days were fully logged (pause days excluded). */
    public static int completeDays(Db db, int days) {
        int n = 0;
        for (int i = 0; i < days; i++) {
            String d = Days.add(Days.today(), -i);
            if (db.inPause(d)) {
                continue;
            }
            if (db.loggedCount(d) == 5) {
                n++;
            }
        }
        return n;
    }

    /** Best day in the window: {dayKey, loggedCount}. */
    public static String[] bestDay(Db db, int days) {
        String best = null;
        int bestCount = -1;
        for (int i = 0; i < days; i++) {
            String d = Days.add(Days.today(), -i);
            if (db.inPause(d)) {
                continue;
            }
            int c = db.loggedCount(d);
            if (c > bestCount) {
                bestCount = c;
                best = d;
            }
        }
        return new String[]{best == null ? Days.today() : best, String.valueOf(Math.max(0, bestCount))};
    }

    public static int fastDays(Db db, int days) {
        return db.fastCount(days);
    }

    public static int exerciseMinutes(Db db, int days) {
        int total = 0;
        for (int v : db.exerciseHistory(days)) {
            total += v;
        }
        return total;
    }

    public static int readingMinutes(Db db, int days) {
        int total = 0;
        for (int v : db.readingHistory(days)) {
            total += v;
        }
        return total;
    }

    public static int tasksPercent(Db db, int days) {
        int total = db.tasksTotal(days);
        return total == 0 ? 0 : Math.round(100f * db.tasksDone(days) / total);
    }

    public static int familyVisits(Db db, int days) {
        String from = Days.add(Days.today(), -(days - 1));
        int n = 0;
        for (String[] f : db.families()) {
            if (f[2] != null && f[2].length() >= 10 && f[2].compareTo(from) >= 0) {
                n++;
            }
        }
        return n;
    }

    public static double weightDelta(Db db) {
        double first = db.firstWeight();
        double last = db.lastWeight();
        if (first < 0 || last < 0) {
            return 0;
        }
        return last - first;
    }
}
