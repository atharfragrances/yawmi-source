package com.atharfragrances.yawmi;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.RemoteViews;

public class Widget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            update(context, manager, id);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle newOptions) {
        update(context, manager, id);
    }

    public static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, Widget.class));
        for (int id : ids) {
            update(context, manager, id);
        }
    }

    private static void update(Context context, AppWidgetManager manager, int id) {
        try {
            Prefs p = App.get(context).prefs();
            int[] today = Times.today(p);
            int[] next = PrayerCalc.next(today, Days.minutesNow());
            int prayer = next[0];
            int remaining = next[1];

            Bundle options = manager.getAppWidgetOptions(id);
            int minHeight = options == null ? 0 : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);

            int layout;
            if (minHeight > 0 && minHeight < 70) {
                layout = R.layout.widget_small;
            } else if (minHeight >= 160) {
                layout = R.layout.widget_large;
            } else {
                layout = R.layout.widget;
            }

            RemoteViews views = new RemoteViews(context.getPackageName(), layout);
            views.setTextViewText(R.id.w_prayer, PrayerCalc.NAMES[prayer]);
            views.setTextViewText(R.id.w_time, PrayerCalc.format(today[prayer]));

            if (layout != R.layout.widget_small) {
                views.setTextViewText(R.id.w_title, "يومي · " + p.city());
                views.setChronometerCountDown(R.id.w_chrono, true);
                views.setChronometer(R.id.w_chrono, SystemClock.elapsedRealtime() + remaining * 60000L, null, true);
            }

            if (layout == R.layout.widget_large) {
                views.removeAllViews(R.id.w_list);
                for (int i = 0; i < PrayerCalc.LOG.length; i++) {
                    int timeIndex = PrayerCalc.LOG[i];
                    RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_row);
                    row.setTextViewText(R.id.wr_name, PrayerCalc.NAMES[timeIndex]);
                    row.setTextViewText(R.id.wr_time, PrayerCalc.format(today[timeIndex]));
                    views.addView(R.id.w_list, row);
                }
            }

            Intent open = new Intent(context, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(context, 77, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.w_prayer, pi);
            views.setOnClickPendingIntent(R.id.w_time, pi);
            if (layout != R.layout.widget_small) {
                views.setOnClickPendingIntent(R.id.w_title, pi);
                views.setOnClickPendingIntent(R.id.w_chrono, pi);
            }

            manager.updateAppWidget(id, views);
        } catch (Exception ignored) {
            // never let the widget crash the app
        }
    }
}
