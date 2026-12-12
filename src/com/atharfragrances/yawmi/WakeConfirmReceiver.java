package com.atharfragrances.yawmi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * The wake check. After the Fajr alarm is dismissed the user has a few minutes to
 * confirm they are actually up; otherwise the alarm rings again.
 */
public class WakeConfirmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs p = App.get(context).prefs();
        String action = intent.getAction();
        if ("confirm".equals(action)) {
            p.setPendingConfirm(0);
            Alarms.cancelConfirmCheck(context);
            Notifier.showOngoing(context);
            return;
        }

        long pending = p.pendingConfirm();
        if (pending > System.currentTimeMillis()) {
            // still not confirmed: ring again
            int[] t = Times.today(p);
            Notifier.prayer(context, PrayerCalc.FAJR, Days.today(), t[PrayerCalc.FAJR]);
            try {
                Intent full = new Intent(context, FajrAlarmActivity.class);
                full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                full.putExtra("minutes", t[PrayerCalc.FAJR]);
                full.putExtra("day", Days.today());
                context.startActivity(full);
            } catch (Exception ignored) {
            }
            Alarms.scheduleConfirmCheck(context, 10);
        } else {
            Notifier.showOngoing(context);
        }
    }
}
