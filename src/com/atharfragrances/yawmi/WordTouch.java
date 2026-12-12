package com.atharfragrances.yawmi;

import android.text.Layout;
import android.text.Spannable;
import android.text.Spanned;
import android.text.style.ClickableSpan;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

/**
 * لمس الكلمات في صفحة النص: دوسة قصيرة = شيت الكلمة المختصر،
 * ودوسة طويلة = الشيت الكامل. (نفس فكرة «المصحف الذهبي».)
 */
final class WordTouch extends android.text.method.BaseMovementMethod {

    interface OnWord {
        void shortTap(int sura, int aya, int word);

        void longPress(int sura, int aya, int word);
    }

    private static final long LONG_MS = 420;

    private final OnWord callback;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean longFired;
    private float downX;
    private float downY;
    private int downOffset = -1;
    private TextView downWidget;

    WordTouch(OnWord callback) {
        this.callback = callback;
    }

    private final Runnable longTask = new Runnable() {
        @Override
        public void run() {
            if (downWidget == null || downOffset < 0) {
                return;
            }
            Spannable buffer = text(downWidget);
            if (buffer == null) {
                return;
            }
            WordSheet.WordSpan[] spans = buffer.getSpans(downOffset, downOffset, WordSheet.WordSpan.class);
            if (spans.length == 0) {
                return;
            }
            longFired = true;
            downWidget.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            callback.longPress(spans[0].sura, spans[0].aya, spans[0].word);
        }
    };

    private static Spannable text(TextView widget) {
        CharSequence t = widget.getText();
        if (t instanceof Spannable) {
            return (Spannable) t;
        }
        return null;
    }

    @Override
    public boolean onTouchEvent(TextView widget, Spannable buffer, MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downWidget = widget;
            downX = event.getX();
            downY = event.getY();
            downOffset = offsetOf(widget, buffer, downX, downY);
            longFired = false;
            handler.removeCallbacks(longTask);
            if (downOffset >= 0) {
                handler.postDelayed(longTask, LONG_MS);
            }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (Math.abs(event.getX() - downX) > Ui.dp(widget.getContext(), 12)
                    || Math.abs(event.getY() - downY) > Ui.dp(widget.getContext(), 12)) {
                handler.removeCallbacks(longTask);
                downOffset = -1;
            }
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            handler.removeCallbacks(longTask);
            downOffset = -1;
            downWidget = null;
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            handler.removeCallbacks(longTask);
            if (longFired) {
                longFired = false;
                downOffset = -1;
                downWidget = null;
                return true;
            }
            int offset = offsetOf(widget, buffer, event.getX(), event.getY());
            if (offset >= 0) {
                WordSheet.WordSpan[] words = buffer.getSpans(offset, offset, WordSheet.WordSpan.class);
                if (words.length > 0) {
                    callback.shortTap(words[0].sura, words[0].aya, words[0].word);
                } else {
                    ClickableSpan[] others = buffer.getSpans(offset, offset, ClickableSpan.class);
                    if (others.length > 0) {
                        others[0].onClick(widget);
                    }
                }
            }
            downOffset = -1;
            downWidget = null;
            return true;
        }
        return true;
    }

    private static int offsetOf(TextView widget, Spannable buffer, float x, float y) {
        x -= widget.getTotalPaddingLeft();
        y -= widget.getTotalPaddingTop();
        x += widget.getScrollX();
        y += widget.getScrollY();
        Layout layout = widget.getLayout();
        if (layout == null) {
            return -1;
        }
        int line = layout.getLineForVertical((int) y);
        int offset = layout.getOffsetForHorizontal(line, x);
        if (offset < 0 || offset >= buffer.length()) {
            return -1;
        }
        return offset;
    }

}
