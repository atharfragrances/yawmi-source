package com.atharfragrances.yawmi;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

public class MainActivity extends Activity {

    public interface Builder {
        View build();
    }

    /** Scroll position kept across a rebuild of the same page, so a tap never jumps to the top. */
    private int savedScrollX;
    private int savedScrollY;
    private boolean keepScroll;
    private boolean hadInputFocus;

    private static class Page {
        final String title;
        final Builder builder;

        Page(String title, Builder builder) {
            this.title = title;
            this.builder = builder;
        }
    }

    private static final String[] NAV_LABELS = {"الصلوات", "القرآن", "الأذكار", "المنبهات", "الإعدادات"};
    private static final int[] NAV_ICONS = {
            R.drawable.ic_prayer, R.drawable.ic_quran, R.drawable.ic_well,
            R.drawable.ic_notif, R.drawable.ic_report
    };

    private final ArrayList<Page> stack = new ArrayList<Page>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout host;
    private LinearLayout navBar;
    private TextView titleView;
    private ImageView backView;
    private int section = 0;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        Ui.apply(this);
        LinearLayout root = Ui.v(this);
        root.setBackgroundColor(Ui.BG);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ui.BG));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = Ui.h(this);
        header.setBackgroundColor(Ui.BG);
        Ui.pad(header, this, 8, 10, 12, 6);

        backView = new ImageView(this);
        backView.setImageResource(R.drawable.ic_back);
        backView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        backView.setColorFilter(Ui.INK);
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        backView.setLayoutParams(backLp);
        backView.setClickable(true);
        backView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pop();
            }
        });
        header.addView(backView);

        titleView = Ui.text(this, "", 20, Ui.INK, 700);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.weight = 1;
        titleLp.setMargins(Ui.dp(this, 6), 0, 0, 0);
        header.addView(titleView, titleLp);

        root.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        host = new FrameLayout(this);
        LinearLayout.LayoutParams hostLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0);
        hostLp.weight = 1;
        root.addView(host, hostLp);

        navBar = Ui.h(this);
        navBar.setBackgroundColor(Ui.CARD);
        navBar.setElevation(Ui.dp(this, 8));
        Ui.pad(navBar, this, 4, 6, 4, 8);
        root.addView(navBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int left, top, right, bottom;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    left = bars.left;
                    top = bars.top;
                    right = bars.right;
                    bottom = bars.bottom;
                } else {
                    left = insets.getSystemWindowInsetLeft();
                    top = insets.getSystemWindowInsetTop();
                    right = insets.getSystemWindowInsetRight();
                    bottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(left, top, right, bottom);
                return insets;
            }
        });

        buildNav();
        setSection(0);
        openRingingAlarm();
        try {
            Alarms.reschedule(this);
        } catch (Exception ignored) {
            // alarms are re-scheduled on every resume anyway
        }
        if (App.get(this).prefs().introSeen()) {
            maybeAskNotifications();
        } else {
            startActivity(new android.content.Intent(this, WelcomeActivity.class));
        }
        handleOpen(getIntent());
    }

    public static final int REQ_CAMERA = 41;
    private static final int REQ_PHOTO_REF = 42;
    private Runnable photoRefCallback;

    /** بيفتح الكاميرا لصورة المرجع بتاعة تحدي الصورة. */
    public void startPhotoReference() {
        if (!Photo.hasCamera(this)) {
            toast("مفيش كاميرا متاحة على الجهاز");
            return;
        }
        try {
            startActivityForResult(Photo.capture(this, "reference.jpg"), REQ_PHOTO_REF);
        } catch (Exception e) {
            toast("مش قادر أفتح الكاميرا");
        }
    }

    private void handleOpen(android.content.Intent intent) {
        if (intent == null) {
            return;
        }
        String open = intent.getStringExtra("open");
        if (open == null) {
            return;
        }
        intent.removeExtra("open");
        if ("prayer".equals(open)) {
            setSection(0);
        } else if ("wird".equals(open)) {
            setSection(2);
        } else if ("adhkar".equals(open)) {
            setSection(2);
            push("الأذكار", ScreensAdhkar.root(this));
        }
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpen(intent);
    }

    private void buildNav() {
        navBar.removeAllViews();
        for (int i = 0; i < NAV_LABELS.length; i++) {
            final int index = i;
            LinearLayout item = Ui.v(this);
            item.setGravity(Gravity.CENTER);
            Ui.pad(item, this, 2, 6, 2, 4);
            item.setClickable(true);

            ImageView icon = new ImageView(this);
            icon.setImageResource(NAV_ICONS[i]);
            int size = Ui.dp(this, 23);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(size, size);
            iconLp.gravity = Gravity.CENTER;
            icon.setLayoutParams(iconLp);
            item.addView(icon);

            TextView label = Ui.text(this, NAV_LABELS[i], 11.5f, Ui.MUTED, 600);
            label.setGravity(Gravity.CENTER);
            label.setLayoutParams(Ui.margins(this, 0, 3, 0, 0));
            item.addView(label);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setSection(index);
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.weight = 1;
            navBar.addView(item, lp);
        }
        updateNav();
    }

    private void updateNav() {
        for (int i = 0; i < navBar.getChildCount(); i++) {
            LinearLayout item = (LinearLayout) navBar.getChildAt(i);
            ImageView icon = (ImageView) item.getChildAt(0);
            TextView label = (TextView) item.getChildAt(1);
            boolean active = i == section;
            icon.setColorFilter(active ? Ui.GOLD : 0xFFB3A992);
            label.setTextColor(active ? Ui.GOLD : Ui.MUTED);
            label.setTypeface(App.get(this).font(active ? 700 : 600));
        }
    }

    /** If an alarm is ringing, opening the app must land on the challenge, not the home screen. */
    private void openRingingAlarm() {
        int id = AlarmService.activeAlarm();
        if (id <= 0) {
            return;
        }
        try {
            android.content.Intent i = new android.content.Intent(this, FajrAlarmActivity.class);
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    | android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
            i.putExtra("alarm", true);
            i.putExtra("id", id);
            startActivity(i);
        } catch (Exception ignored) {
            // the notification is still there
        }
    }

    public void setSection(int index) {
        section = index;
        stack.clear();
        stack.add(new Page(NAV_LABELS[index], sectionBuilder(index)));
        keepScroll = false;
        render();
        updateNav();
    }

    private Builder sectionBuilder(final int index) {
        return new Builder() {
            @Override
            public View build() {
                switch (index) {
                    case 1:
                        return ScreensQuran.root(MainActivity.this);
                    case 2:
                        return ScreensAdhkar.root(MainActivity.this).build();
                    case 3:
                        return ScreensAlarm.settings(MainActivity.this).build();
                    case 4:
                        return ScreensExtra.settings(MainActivity.this).build();
                    case 0:
                    default:
                        return ScreensToday.root(MainActivity.this);
                }
            }
        };
    }

    public void push(String title, Builder builder) {
        stack.add(new Page(title, builder));
        keepScroll = false;
        render();
    }

    /** Swaps the current page for another one (used when flipping Quran pages). */
    public void replace(String title, Builder builder) {
        if (!stack.isEmpty()) {
            stack.remove(stack.size() - 1);
        }
        stack.add(new Page(title, builder));
        keepScroll = false;
        render();
    }

    public void pop() {
        if (stack.size() > 1) {
            stack.remove(stack.size() - 1);
            keepScroll = false;
            render();
        }
    }

    /** Rebuilds the current page so it shows fresh data. */
    public void refresh() {
        // same page, rebuilt in place: the scroll position and the keyboard stay put
        keepScroll = true;
        render();
    }

    private void render() {
        if (stack.isEmpty()) {
            return;
        }
        Page page = stack.get(stack.size() - 1);
        captureScroll();
        host.removeAllViews();
        try {
            View v = page.builder.build();
            host.addView(v, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        } catch (Exception e) {
            TextView t = Ui.text(this, "حصلت مشكلة في الشاشة", 16, Ui.INK, 600);
            host.addView(t);
        }
        titleView.setText(page.title);
        backView.setVisibility(stack.size() > 1 ? View.VISIBLE : View.INVISIBLE);
        restoreScroll();
    }

    private void captureScroll() {
        savedScrollX = 0;
        savedScrollY = 0;
        hadInputFocus = getCurrentFocus() instanceof android.widget.EditText;
        if (!keepScroll) {
            return;
        }
        View child = host.getChildAt(0);
        if (child instanceof ScrollView) {
            savedScrollX = ((ScrollView) child).getScrollX();
            savedScrollY = ((ScrollView) child).getScrollY();
        }
    }

    private void restoreScroll() {
        final boolean restore = keepScroll;
        final boolean focus = hadInputFocus;
        keepScroll = false;
        hadInputFocus = false;
        View child = host.getChildAt(0);
        if (!(child instanceof ScrollView)) {
            return;
        }
        final ScrollView view = (ScrollView) child;
        if (restore && (savedScrollX != 0 || savedScrollY != 0)) {
            view.post(new Runnable() {
                @Override
                public void run() {
                    view.scrollTo(savedScrollX, savedScrollY);
                }
            });
        }
        if (focus) {
            final View input = findInput(view);
            if (input != null) {
                input.post(new Runnable() {
                    @Override
                    public void run() {
                        input.requestFocus();
                    }
                });
            }
        }
    }

    private View findInput(View root) {
        if (root instanceof android.widget.EditText) {
            return root;
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findInput(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    public static ScrollView scroll(Activity a, View content) {
        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.setClipToPadding(false);
        s.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        return s;
    }

    public void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PHOTO_REF) {
            if (resultCode == RESULT_OK) {
                toast("اتسجلت الصورة المرجعية");
            }
            refresh();
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        android.net.Uri uri = data.getData();
        try {
            if (requestCode == Backup.REQ_EXPORT) {
                Backup.write(this, uri);
                toast("اتعملت نسخة احتياطية");
            } else if (requestCode == Backup.REQ_ICS) {
                Backup.writeIcs(this, uri);
                toast("اتصدّر ملف المواقيت — افتحه في تقويم جوجل");
            } else if (requestCode == Backup.REQ_IMPORT) {
                int count = Backup.read(this, uri);
                toast("اترجعت " + count + " سجل");
                Alarms.reschedule(this);
                refresh();
            }
        } catch (Exception e) {
            toast("ما نجحتش: " + (e.getMessage() == null ? "خطأ في الملف" : e.getMessage()));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 21 && Gps.hasPermission(this)) {
            final Prefs p = App.get(this).prefs();
            Gps.fetch(this, new Gps.Callback() {
                @Override
                public void onResult(double lat, double lng) {
                    p.setLocation("موقعك الحالي", lat, lng, true);
                    Alarms.reschedule(MainActivity.this);
                    refresh();
                    toast("اتظبطت المواقيت على موقعك");
                }
            });
        }
    }

    @Override
    public void onBackPressed() {
        if (stack.size() > 1) {
            pop();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.apply(this);
        refresh();
        openRingingAlarm();
        try {
            Prefs p = App.get(this).prefs();
            if (p.pendingConfirm() > 0) {
                p.setPendingConfirm(0);
                Alarms.cancelConfirmCheck(this);
            }
            Alarms.reschedule(this);
            Notifier.showOngoing(this);
        } catch (Exception ignored) {
        }
    }

    private void maybeAskNotifications() {
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }
        Prefs p = App.get(this).prefs();
        if (p.notifiedAsked()) {
            return;
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        p.setNotifiedAsked(true);
        new AlertDialog.Builder(this)
                .setTitle("إشعارات الصلاة")
                .setMessage("يومي محتاج إذن الإشعارات عشان ينبهك بالأذان في وقته. تقدر تقفلها في أي وقت من الإعدادات.")
                .setPositiveButton("تمام", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 12);
                    }
                })
                .setNegativeButton("بعدين", null)
                .show();
    }
}
