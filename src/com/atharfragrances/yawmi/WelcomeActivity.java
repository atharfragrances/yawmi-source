package com.atharfragrances.yawmi;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** أول تشغيل: ٣ خطوات بس، وكل إذن ليه زرار «اسمح» وشرح سطر واحد. */
public class WelcomeActivity extends Activity {

    private static final int REQ_LOCATION = 31;
    private static final int REQ_NOTIFY = 32;

    private LinearLayout body;
    private LinearLayout footer;
    private TextView stepLabel;
    private int step;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.apply(this);
        Prefs p = App.get(this).prefs();
        if (p.introSeen()) {
            finish();
            return;
        }
        LinearLayout root = Ui.v(this);
        root.setBackgroundColor(Ui.BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(root, this, 22, 26, 22, 22);

        LinearLayout top = Ui.h(this);
        stepLabel = Ui.text(this, "", 12.5f, Ui.MUTED, 600);
        top.addView(stepLabel, Ui.weight(1));
        TextView skip = Ui.text(this, "تخطي", 13, Ui.GOLD, 600);
        skip.setClickable(true);
        skip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                done();
            }
        });
        top.addView(skip);
        root.addView(top, Ui.margins(this, 0, 0, 0, 18));

        body = Ui.v(this);
        root.addView(body, Ui.weight(1));

        footer = Ui.v(this);
        root.addView(footer, Ui.margins(this, 0, 16, 0, 0));

        setContentView(root);
        showStep(0);
    }

    private void showStep(int index) {
        step = index;
        body.removeAllViews();
        footer.removeAllViews();
        stepLabel.setText("خطوة " + Quran.arabicNumber(index + 1) + " من ٣");
        if (index == 0) {
            stepIntro();
        } else if (index == 1) {
            stepCity();
        } else {
            stepPermissions();
        }
    }

    private void title(String text) {
        body.addView(Ui.text(this, text, 26, Ui.INK, 700));
    }

    private void line(String text) {
        body.addView(Ui.text(this, text, 14.5f, Ui.MUTED, 400), Ui.margins(this, 0, 12, 0, 0));
    }

    private void next(String label) {
        TextView b = Ui.button(this, label, true);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showStep(step + 1);
            }
        });
        footer.addView(b);
    }

    private void stepIntro() {
        title("يومي");
        line("كل يومك في شاشة واحدة: مواقيت الصلاة والأذان، تسجيل صلواتك، ورد القرآن والأذكار، ومتابعة عافيتك.");
        line("كل حاجة شغالة على موبايلك من غير حساب ولا إعلانات، والمواقيت والمصحف والأذكار أوفلاين.");
        line("الخطوة الجاية: تحديد مكانك عشان المواقيت تطلع صح.");
        next("يلا بينا");
    }

    private void stepCity() {
        final Prefs p = App.get(this).prefs();
        title("مكانك");
        line("المواقيت بتتحسب على إحداثيات مكانك. اختار مدينتك أو خلي التطبيق يحددها من الـGPS.");
        body.addView(Ui.text(this, "المكان الحالي: " + p.city(), 15, Ui.GOLD_DARK, 700),
                Ui.margins(this, 0, 18, 0, 0));

        LinearLayout row = Ui.h(this);
        TextView gps = Ui.button(this, "استخدم موقعي", false);
        gps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Gps.hasPermission(WelcomeActivity.this)) {
                    useGps();
                } else {
                    requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOCATION);
                }
            }
        });
        row.addView(gps, Ui.weight(1));
        row.addView(Ui.text(this, "  ", 8, Ui.MUTED, 400));
        TextView pick = Ui.button(this, "اختار مدينة", false);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(WelcomeActivity.this)
                        .setTitle("اختار المدينة")
                        .setItems(Cities.NAMES, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                p.setLocation(Cities.NAMES[which], Cities.COORDS[which][0], Cities.COORDS[which][1], false);
                                showStep(1);
                            }
                        })
                        .show();
            }
        });
        row.addView(pick, Ui.weight(1));
        body.addView(row, Ui.margins(this, 0, 16, 0, 0));
        body.addView(Ui.text(this, "الإذن بيتطلب بس لما تدوس «استخدم موقعي»، ولو رفضت مفيش مشكلة: اختار مدينتك من القايمة.",
                12.5f, Ui.MUTED, 400), Ui.margins(this, 0, 12, 0, 0));
        next("التالي");
    }

    private void useGps() {
        final Prefs p = App.get(this).prefs();
        body.addView(Ui.text(this, "بندوّر على موقعك…", 13, Ui.GOLD_DARK, 600), Ui.margins(this, 0, 14, 0, 0));
        Gps.fetch(this, new Gps.Callback() {
            @Override
            public void onResult(double lat, double lng) {
                p.setLocation("موقعي", lat, lng, true);
                Alarms.reschedule(WelcomeActivity.this);
                showStep(1);
            }
        });
    }

    private void stepPermissions() {
        title("الإشعارات والمنبه");
        line("يومي بينبهك بالأذان في وقته. الإذنين دول اختياريين، وتقدر تقفلهم في أي وقت من الإعدادات.");

        body.addView(permRow("إشعارات الصلاة",
                "عشان يوصلك الأذان في وقته.",
                hasNotify(), REQ_NOTIFY), Ui.margins(this, 0, 18, 0, 0));
        body.addView(permRow("منبه دقيق",
                "عشان المنبه يضرب في نفس الدقيقة، مش متأخر.",
                hasExact(), 0), Ui.margins(this, 0, 12, 0, 0));

        TextView go = Ui.button(this, "ابدأ", true);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                done();
            }
        });
        footer.addView(go);
    }

    private View permRow(String title, String why, boolean granted, final int code) {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, title, 15.5f, Ui.INK, 700));
        card.addView(Ui.text(this, why, 12.5f, Ui.MUTED, 400), Ui.margins(this, 0, 4, 0, 0));
        if (granted) {
            card.addView(Ui.text(this, "مفعّل ✓", 13, Ui.GREEN, 700), Ui.margins(this, 0, 8, 0, 0));
            return card;
        }
        TextView allow = Ui.chipSoft(this, "اسمح", Ui.GOLD_DARK);
        allow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (code == REQ_NOTIFY) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
                    }
                } else {
                    askExact();
                }
            }
        });
        LinearLayout row = Ui.h(this);
        row.addView(allow);
        card.addView(row, Ui.margins(this, 0, 10, 0, 0));
        return card;
    }

    private boolean hasNotify() {
        if (Build.VERSION.SDK_INT < 33) {
            return true;
        }
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasExact() {
        return Alarms.canExact(this);
    }

    private void askExact() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
                return;
            } catch (Exception ignored) {
            }
        }
        showStep(2);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (code == REQ_LOCATION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                useGps();
            }
            return;
        }
        if (code == REQ_NOTIFY) {
            showStep(2);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (step == 2) {
            showStep(2);
        }
    }

    private void done() {
        Prefs p = App.get(this).prefs();
        p.setIntroSeen(true);
        p.setNotifiedAsked(true);
        try {
            Alarms.reschedule(this);
        } catch (Exception ignored) {
        }
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
