package com.atharfragrances.yawmi;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public final class Gps {

    public interface Callback {
        void onResult(double lat, double lng);
    }

    private Gps() {
    }

    public static boolean hasPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static void fetch(final Context c, final Callback cb) {
        if (!hasPermission(c)) {
            return;
        }
        final LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            return;
        }
        Location best = null;
        try {
            Location gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            best = newer(gps, net);
        } catch (Exception ignored) {
        }
        if (best != null && System.currentTimeMillis() - best.getTime() < 1000L * 60 * 60 * 24 * 3) {
            cb.onResult(best.getLatitude(), best.getLongitude());
            return;
        }
        final Handler handler = new Handler(Looper.getMainLooper());
        final LocationListener[] listener = new LocationListener[1];
        listener[0] = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                handler.removeCallbacksAndMessages(null);
                try {
                    lm.removeUpdates(listener[0]);
                } catch (Exception ignored) {
                }
                cb.onResult(location.getLatitude(), location.getLongitude());
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }
        };
        try {
            lm.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener[0], Looper.getMainLooper());
            lm.requestSingleUpdate(LocationManager.GPS_PROVIDER, listener[0], Looper.getMainLooper());
        } catch (Exception e) {
            if (best != null) {
                cb.onResult(best.getLatitude(), best.getLongitude());
            }
            return;
        }
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    lm.removeUpdates(listener[0]);
                } catch (Exception ignored) {
                }
            }
        }, 15000);
    }

    private static Location newer(Location a, Location b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.getTime() >= b.getTime() ? a : b;
    }
}
