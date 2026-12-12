package com.atharfragrances.yawmi;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small view helpers so every screen can be built in code with one consistent look. */
public final class Ui {

    public static int BG = 0xFFFBF6EC;
    public static int CARD = 0xFFFFFDF8;
    public static int PAPER = 0xFFFFFCF3;
    public static int GOLD = 0xFFB8912F;
    public static int GOLD_DARK = 0xFF8F6F1E;
    public static int GOLD_SOFT = 0xFFF3E9D2;
    public static int INK = 0xFF3B3226;
    public static int MUTED = 0xFF8B806B;
    public static int LINE = 0xFFEEE4CF;
    public static int GREEN = 0xFF5F7F5A;
    public static int RED_SOFT = 0xFF9C6B5A;
    public static float scale = 1f;

    /** Applies the saved theme and text size. Called before any screen is built. */
    public static void apply(Context c) {
        Prefs p = App.get(c).prefs();
        scale = p.fontScale() / 100f;
        Days.hijriOffset = p.hijriOffset();
        if (p.darkMode()) {
            BG = 0xFF14120E;
            CARD = 0xFF1F1C16;
            PAPER = 0xFF26221A;
            GOLD = 0xFFD8AE55;
            GOLD_DARK = 0xFFC9A24E;
            GOLD_SOFT = 0xFF2E2718;
            INK = 0xFFF3ECDC;
            MUTED = 0xFFA79C86;
            LINE = 0xFF332E24;
            GREEN = 0xFF8FB98A;
            RED_SOFT = 0xFFD39A88;
        } else {
            BG = 0xFFFBF6EC;
            CARD = 0xFFFFFDF8;
            PAPER = 0xFFFFFCF3;
            GOLD = 0xFFB8912F;
            GOLD_DARK = 0xFF8F6F1E;
            GOLD_SOFT = 0xFFF3E9D2;
            INK = 0xFF3B3226;
            MUTED = 0xFF8B806B;
            LINE = 0xFFEEE4CF;
            GREEN = 0xFF5F7F5A;
            RED_SOFT = 0xFF9C6B5A;
        }
    }

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable shape(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable shapeStroke(int color, int strokeColor, float radiusDp, Context c) {
        GradientDrawable d = shape(color, radiusDp, c);
        d.setStroke(dp(c, 1), strokeColor);
        return d;
    }

    public static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp * scale);
        t.setTextColor(color);
        t.setTypeface(App.get(c).font(weight));
        t.setIncludeFontPadding(false);
        return t;
    }

    public static LinearLayout v(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout h(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams margins(Context c, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams weight(float w) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.weight = w;
        return p;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = v(c);
        l.setBackground(shape(CARD, 20, c));
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        l.setLayoutParams(margins(c, 14, 6, 14, 6));
        return l;
    }

    public static LinearLayout cardClickable(final Context c, LinearLayout card, final Runnable onClick) {
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onClick.run();
            }
        });
        return card;
    }

    public static void gap(LinearLayout parent, float dp) {
        View v = new View(parent.getContext());
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(parent.getContext(), dp)));
        parent.addView(v);
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        p.setMargins(0, dp(c, 10), 0, dp(c, 10));
        v.setLayoutParams(p);
        return v;
    }

    /** A pill button. primary = filled gold, otherwise soft outline. */
    public static TextView button(Context c, String label, boolean primary) {
        TextView t = text(c, label, 15, primary ? 0xFFFFFDF8 : INK, 600);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, 18);
        int py = dp(c, 11);
        t.setPadding(px, py, px, py);
        GradientDrawable bg = primary ? shape(GOLD, 999, c) : shapeStroke(GOLD_SOFT, LINE, 999, c);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(primary ? 0x33FFFFFF : 0x22000000), bg, null));
        t.setClickable(true);
        return t;
    }

    public static TextView chip(Context c, String label, int color) {
        TextView t = text(c, label, 12.5f, color, 600);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, 10);
        int py = dp(c, 5);
        t.setPadding(px, py, px, py);
        t.setBackground(shape(0x14FFFFFF, 999, c));
        return t;
    }

    public static TextView chipSoft(Context c, String label, int color) {
        TextView t = text(c, label, 12.5f, color, 600);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, 11);
        int py = dp(c, 6);
        t.setPadding(px, py, px, py);
        t.setBackground(shape(GOLD_SOFT, 999, c));
        return t;
    }

    public static LinearLayout bar(Context c, int percent, int color, int heightDp) {
        LinearLayout track = h(c);
        track.setBackground(shape(LINE, 999, c));
        View fill = new View(c);
        fill.setBackground(shape(color, 999, c));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, dp(c, heightDp));
        flp.weight = Math.max(0.0001f, Math.min(100, percent) / 100f);
        track.addView(fill, flp);
        View rest = new View(c);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(c, heightDp));
        rlp.weight = Math.max(0.0001f, (100 - Math.min(100, percent)) / 100f);
        track.addView(rest, rlp);
        track.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return track;
    }

    public static void pad(View v, Context c, float l, float t, float r, float b) {
        v.setPadding(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
    }

    public static int statusColor(int status) {
        switch (status) {
            case Db.JAMAA:
                return GOLD;
            case Db.ONTIME:
                return GREEN;
            case Db.LATE:
                return 0xFFB08A4F;
            case Db.QADA:
                return MUTED;
            default:
                return 0xFFD9CFB8;
        }
    }
}
