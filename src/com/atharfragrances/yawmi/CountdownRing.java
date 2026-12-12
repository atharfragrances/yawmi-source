package com.atharfragrances.yawmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** The progress ring behind the next-prayer countdown. */
public class CountdownRing extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float progress = 0f;

    public CountdownRing(Context c) {
        super(c);
        float width = Ui.dp(c, 9);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(width);
        track.setColor(Ui.GOLD_SOFT);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(width);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(Ui.GOLD);
    }

    public void setProgress(float value) {
        float p = value < 0f ? 0f : (value > 1f ? 1f : value);
        if (Math.abs(p - progress) < 0.0005f) {
            return;
        }
        progress = p;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        float pad = Ui.dp(getContext(), 9);
        float size = Math.min(w, h) - pad;
        float cx = w / 2f;
        float cy = h / 2f;
        box.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
        canvas.drawCircle(cx, cy, size / 2f, track);
        if (progress > 0f) {
            canvas.drawArc(box, -90f, 360f * progress, false, arc);
        }
    }
}
