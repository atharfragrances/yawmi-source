package com.atharfragrances.yawmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Simple compass that points at the qibla. */
public class CompassView extends View {

    private float azimuth;
    private float qibla;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needle = new Path();

    public CompassView(Context c) {
        super(c);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setAngles(float azimuthDegrees, float qiblaDegrees) {
        this.azimuth = azimuthDegrees;
        this.qibla = qiblaDegrees;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float radius = Math.min(w, h) / 2f - dp(10);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.CARD);
        canvas.drawCircle(cx, cy, radius, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(Ui.LINE);
        canvas.drawCircle(cx, cy, radius, paint);

        canvas.save();
        canvas.rotate(-azimuth, cx, cy);

        // ticks
        for (int i = 0; i < 36; i++) {
            float angle = i * 10f;
            boolean major = i % 9 == 0;
            paint.setStrokeWidth(major ? dp(2) : dp(1));
            paint.setColor(major ? Ui.GOLD_DARK : Ui.LINE);
            double rad = Math.toRadians(angle);
            float outer = radius - dp(4);
            float inner = radius - dp(major ? 18 : 10);
            float x1 = cx + (float) (Math.sin(rad) * outer);
            float y1 = cy - (float) (Math.cos(rad) * outer);
            float x2 = cx + (float) (Math.sin(rad) * inner);
            float y2 = cy - (float) (Math.cos(rad) * inner);
            canvas.drawLine(x1, y1, x2, y2, paint);
        }

        // cardinal letters
        textPaint.setColor(Ui.MUTED);
        textPaint.setTextSize(dp(13));
        textPaint.setTypeface(App.get(getContext()).font(700));
        String[] letters = {"ش", "ق", "ج", "غ"};
        for (int i = 0; i < 4; i++) {
            double rad = Math.toRadians(i * 90);
            float r = radius - dp(34);
            float x = cx + (float) (Math.sin(rad) * r);
            float y = cy - (float) (Math.cos(rad) * r) + dp(5);
            canvas.drawText(letters[i], x, y, textPaint);
        }

        // qibla needle
        canvas.save();
        canvas.rotate(qibla, cx, cy);
        needle.reset();
        needle.moveTo(cx, cy - radius + dp(26));
        needle.lineTo(cx - dp(11), cy + dp(8));
        needle.lineTo(cx, cy);
        needle.lineTo(cx + dp(11), cy + dp(8));
        needle.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.GOLD);
        canvas.drawPath(needle, paint);
        canvas.restore();

        // centre
        paint.setColor(Ui.INK);
        canvas.drawCircle(cx, cy, dp(5), paint);

        canvas.restore();

        textPaint.setColor(Ui.GOLD_DARK);
        textPaint.setTextSize(dp(15));
        canvas.drawText("القبلة", cx, cy + radius + dp(20), textPaint);
    }

    private float dp(float v) {
        return Ui.dp(getContext(), v);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = (int) dp(240);
        setMeasuredDimension(size, size + (int) dp(26));
    }
}
