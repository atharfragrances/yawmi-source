package com.atharfragrances.yawmi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.widget.LinearLayout;

/** رسوم بيانية بسيطة مرسومة بالكود، من غير أي مكتبة خارجية. */
public final class Charts {

    private Charts() {
    }

    private static LinearLayout.LayoutParams lp(Context c, int heightDp) {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, heightDp));
    }

    private static int mix(int color, float alpha) {
        return Color.argb((int) (255 * alpha), Color.red(color), Color.green(color), Color.blue(color));
    }

    /** أعمدة: قيمة لكل يوم، الأحدث على الشمال (RTL). */
    public static View bars(Context c, final int[] values, final int color, int heightDp) {
        View v = new View(c) {
            @Override
            protected void onDraw(Canvas cv) {
                int n = values.length;
                if (n == 0) {
                    return;
                }
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
                base.setColor(mix(Ui.LINE, 1f));
                cv.drawRect(0, getHeight() - 1, getWidth(), getHeight(), base);
                int max = 1;
                for (int i = 0; i < n; i++) {
                    max = Math.max(max, values[i]);
                }
                float gap = Math.max(1f, getWidth() * 0.012f);
                float w = (getWidth() - gap * (n + 1)) / n;
                for (int i = 0; i < n; i++) {
                    float bh = (getHeight() - 3) * values[i] / (float) max;
                    if (values[i] > 0 && bh < 3) {
                        bh = 3;
                    }
                    int slot = n - 1 - i;
                    float left = gap + slot * (w + gap);
                    Paint paint = new Paint(p);
                    if (values[i] == 0) {
                        paint.setColor(mix(Ui.LINE, 1f));
                    }
                    cv.drawRoundRect(left, getHeight() - bh - 1, left + w, getHeight() - 1, 4, 4, paint);
                }
            }
        };
        v.setLayoutParams(lp(c, heightDp));
        return v;
    }

    /** خط بيتراكم: كل نقطة = مجموع اللي قبلها. */
    public static View line(Context c, final int[] values, final int color, int heightDp) {
        View v = new View(c) {
            @Override
            protected void onDraw(Canvas cv) {
                int n = values.length;
                if (n < 2) {
                    return;
                }
                long max = 1;
                for (int i = 0; i < n; i++) {
                    max = Math.max(max, values[i]);
                }
                float stepX = getWidth() / (float) (n - 1);
                Path line = new Path();
                Path fill = new Path();
                for (int i = 0; i < n; i++) {
                    float x = getWidth() - i * stepX;
                    float y = getHeight() - 3 - (getHeight() - 8) * values[i] / (float) max;
                    if (i == 0) {
                        line.moveTo(x, y);
                        fill.moveTo(x, getHeight());
                        fill.lineTo(x, y);
                    } else {
                        line.lineTo(x, y);
                        fill.lineTo(x, y);
                    }
                }
                fill.lineTo(0, getHeight());
                fill.close();
                Paint area = new Paint(Paint.ANTI_ALIAS_FLAG);
                area.setColor(mix(color, 0.16f));
                cv.drawPath(fill, area);
                Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
                stroke.setColor(color);
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeWidth(Math.max(2f, Ui.dp(getContext(), 1.6f)));
                stroke.setStrokeJoin(Paint.Join.ROUND);
                stroke.setStrokeCap(Paint.Cap.ROUND);
                cv.drawPath(line, stroke);
            }
        };
        v.setLayoutParams(lp(c, heightDp));
        return v;
    }

    /** شبكة الشهر: خلية لكل يوم، الأخضر = كامل، الذهبي = ناقص، الفاتح = مفيش. */
    public static View monthGrid(Context c, final int[] levels, int heightDp) {
        View v = new View(c) {
            @Override
            protected void onDraw(Canvas cv) {
                int n = levels.length;
                if (n == 0) {
                    return;
                }
                int cols = 7;
                int rows = (int) Math.ceil(n / (double) cols);
                float gap = Math.max(1f, getWidth() * 0.012f);
                float cell = Math.min((getWidth() - gap * (cols + 1)) / cols,
                        (getHeight() - gap * (rows + 1)) / rows);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (int i = 0; i < n; i++) {
                    int col = i % cols;
                    int row = i / cols;
                    float left = getWidth() - gap - (col + 1) * cell - col * gap;
                    float top = gap + row * (cell + gap);
                    if (levels[i] <= 0) {
                        p.setColor(mix(Ui.LINE, 1f));
                    } else if (levels[i] >= 5) {
                        p.setColor(Ui.GREEN);
                    } else if (levels[i] >= 3) {
                        p.setColor(Ui.GOLD);
                    } else {
                        p.setColor(mix(Ui.GOLD, 0.45f));
                    }
                    cv.drawRoundRect(left, top, left + cell, top + cell, cell * 0.22f, cell * 0.22f, p);
                }
            }
        };
        v.setLayoutParams(lp(c, heightDp));
        return v;
    }
}
