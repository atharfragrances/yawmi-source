package com.atharfragrances.yawmi;

import java.util.ArrayList;
import java.util.List;

/**
 * The undo history for the day's records. Pure logic with no Android types so it can
 * be tested on a plain JVM: entries are pushed when something is recorded and taken
 * back when the person presses undo, and an entry only ever applies to its own day.
 */
public final class Undo {

    public static final String WARD = "ward";
    public static final String PRAYER = "prayer";
    public static final String WEIGHT = "weight";
    public static final String FAST = "fast";

    public static final int MAX = 30;

    public static final class Entry {
        public final String type;
        public final String day;
        public final long previous;
        public final long next;
        public final long at;

        public Entry(String type, String day, long previous, long next, long at) {
            this.type = type;
            this.day = day;
            this.previous = previous;
            this.next = next;
            this.at = at;
        }
    }

    private Undo() {
    }

    /** Adds an entry, dropping anything older than the cap. */
    public static List<Entry> push(List<Entry> stack, Entry entry) {
        List<Entry> out = new ArrayList<Entry>();
        if (stack != null) {
            out.addAll(stack);
        }
        out.add(entry);
        while (out.size() > MAX) {
            out.remove(0);
        }
        return out;
    }

    public static boolean canUndo(List<Entry> stack, String day) {
        return lastIndex(stack, day, null) >= 0;
    }

    public static boolean canUndo(List<Entry> stack, String day, String type) {
        return lastIndex(stack, day, type) >= 0;
    }

    public static Entry peek(List<Entry> stack, String day) {
        int index = lastIndex(stack, day, null);
        return index < 0 ? null : stack.get(index);
    }

    /** Removes and returns the newest entry for that day (and type when given). */
    public static Entry take(List<Entry> stack, String day, String type) {
        int index = lastIndex(stack, day, type);
        if (index < 0) {
            return null;
        }
        return stack.remove(index);
    }

    private static int lastIndex(List<Entry> stack, String day, String type) {
        if (stack == null || day == null) {
            return -1;
        }
        for (int i = stack.size() - 1; i >= 0; i--) {
            Entry e = stack.get(i);
            if (!day.equals(e.day)) {
                continue;
            }
            if (type != null && !type.equals(e.type)) {
                continue;
            }
            return i;
        }
        return -1;
    }

    /** Drops everything that is not from the given day, so yesterday can never be undone today. */
    public static List<Entry> keepOnly(List<Entry> stack, String day) {
        List<Entry> out = new ArrayList<Entry>();
        if (stack == null) {
            return out;
        }
        for (int i = 0; i < stack.size(); i++) {
            if (day != null && day.equals(stack.get(i).day)) {
                out.add(stack.get(i));
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- storage

    public static String encode(List<Entry> stack) {
        StringBuilder sb = new StringBuilder();
        if (stack == null) {
            return "";
        }
        for (int i = 0; i < stack.size(); i++) {
            Entry e = stack.get(i);
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(e.type).append('|').append(e.day).append('|')
              .append(e.previous).append('|').append(e.next).append('|').append(e.at);
        }
        return sb.toString();
    }

    public static List<Entry> decode(String raw) {
        List<Entry> out = new ArrayList<Entry>();
        if (raw == null || raw.length() == 0) {
            return out;
        }
        String[] lines = raw.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String[] parts = lines[i].split("\\|");
            if (parts.length != 5) {
                continue;
            }
            try {
                out.add(new Entry(parts[0], parts[1], Long.parseLong(parts[2]),
                        Long.parseLong(parts[3]), Long.parseLong(parts[4])));
            } catch (Exception ignored) {
                // a corrupt line is skipped, never fatal
            }
        }
        return out;
    }
}
