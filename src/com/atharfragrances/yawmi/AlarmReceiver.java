package com.atharfragrances.yawmi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int kind = intent.getIntExtra("kind", 0);
        int offset = intent.getIntExtra("offset", 0);
        String day = Days.add(Days.today(), offset);
        Prefs p = App.get(context).prefs();

        if (kind == 2) {
            int[] t = Times.forDay(p, day);
            Notifier.suhoor(context, t[PrayerCalc.FAJR]);
            Alarms.reschedule(context);
            return;
        }

        if (kind == Alarm.KIND) {
            int id = intent.getIntExtra("id", 0);
            Alarm.Item item = Alarm.byId(p, id);
            if (item == null) {
                return;
            }
            // a missed night unless the challenge is solved
            App.get(context).db().setWake(Days.today(), 2);
            Notifier.alarm(context, item.minute, item.id);
            AlarmService.start(context, item.id, item.minute);
            Alarm.schedule(context);
            if (FajrAlarmActivity.isBusy()) {
                // another alarm is on screen: this one waits for its turn
                FajrAlarmActivity.enqueue(item.id);
            } else {
                try {
                    Intent full = new Intent(context, FajrAlarmActivity.class);
                    full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    full.putExtra("alarm", true);
                    full.putExtra("minutes", item.minute);
                    full.putExtra("id", item.id);
                    context.startActivity(full);
                } catch (Exception ignored) {
                    // the full screen notification is the fallback
                }
            }
            return;
        }

        if (kind == 6) {
            Notifier.showOngoing(context);
            Alarms.reschedule(context);
            return;
        }

        if (kind == 4 || kind == 5) {
            Notifier.adhkar(context, kind == 4);
            Alarms.reschedule(context);
            return;
        }

        int prayer = intent.getIntExtra("prayer", PrayerCalc.FAJR);
        int[] t = Times.forDay(p, day);

        if (kind == 1) {
            Notifier.preAlarm(context, prayer, t[prayer]);
            Alarms.reschedule(context);
            return;
        }

        if (kind == 3) {
            Notifier.postPrayer(context, prayer);
            Alarms.reschedule(context);
            return;
        }

        Notifier.prayer(context, prayer, day, t[prayer]);
        if (prayer == PrayerCalc.FAJR && p.fajrAlarm()) {
            try {
                Intent full = new Intent(context, FajrAlarmActivity.class);
                full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                full.putExtra("minutes", t[prayer]);
                full.putExtra("day", day);
                context.startActivity(full);
            } catch (Exception ignored) {
                // the full screen notification is the fallback
            }
        }
        Alarms.reschedule(context);
    }
}
