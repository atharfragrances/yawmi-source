package com.atharfragrances.yawmi;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Qibla direction from the device sensors. */
public final class ScreensQibla {

    private static final double KAABA_LAT = 21.4224779;
    private static final double KAABA_LNG = 39.8251832;

    private ScreensQibla() {
    }

    public static double bearing(double lat, double lng) {
        double lat1 = Math.toRadians(lat);
        double lat2 = Math.toRadians(KAABA_LAT);
        double dLng = Math.toRadians(KAABA_LNG - lng);
        double y = Math.sin(dLng);
        double x = Math.cos(lat1) * Math.tan(lat2) - Math.sin(lat1) * Math.cos(dLng);
        double deg = Math.toDegrees(Math.atan2(y, x));
        return (deg + 360) % 360;
    }

    public static MainActivity.Builder screen(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                final double qibla = bearing(p.lat(), p.lng());

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "القبلة من " + p.city(), 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, "اتجاه القبلة " + Math.round(qibla) + "° من الشمال", 17, Ui.INK, 700),
                        Ui.margins(c, 0, 5, 0, 6));
                head.addView(Ui.text(c, "حرّك الموبايل في الهوا على شكل ٨ مرة لو الحساس مش مظبوط، وخلّي الموبايل بعيد عن المعادن.",
                        12.5f, Ui.MUTED, 400));
                col.addView(head);

                final CompassView compass = new CompassView(c);
                LinearLayout holder = Ui.card(c);
                holder.setGravity(Gravity.CENTER);
                holder.addView(compass);
                col.addView(holder);

                final TextView status = Ui.text(c, "", 12.5f, Ui.MUTED, 600);
                status.setGravity(Gravity.CENTER);
                col.addView(status);

                final SensorManager manager = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
                final Sensor rotation = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
                if (rotation == null) {
                    status.setText("الموبايل مش فيه حساس اتجاه، استخدم بوصلة عادية");
                } else {
                    final float[] rotationMatrix = new float[9];
                    final float[] orientation = new float[3];
                    final SensorEventListener listener = new SensorEventListener() {
                        @Override
                        public void onSensorChanged(SensorEvent event) {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
                            SensorManager.getOrientation(rotationMatrix, orientation);
                            float azimuth = (float) ((Math.toDegrees(orientation[0]) + 360) % 360);
                            compass.setAngles(azimuth, (float) qibla);
                            float diff = (float) Math.abs(((qibla - azimuth + 540) % 360) - 180);
                            if (diff > 10) {
                                status.setText("لف الموبايل لحد ما السهم الذهبي يبقى لفوق");
                            } else {
                                status.setText("إنت في اتجاه القبلة تقريبًا");
                            }
                        }

                        @Override
                        public void onAccuracyChanged(Sensor sensor, int accuracy) {
                            if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
                                status.setText("دقة الحساس ضعيفة — حرّك الموبايل على شكل ٨");
                            }
                        }
                    };
                    compass.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                        @Override
                        public void onViewAttachedToWindow(View v) {
                            manager.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI);
                        }

                        @Override
                        public void onViewDetachedFromWindow(View v) {
                            manager.unregisterListener(listener);
                        }
                    });
                }

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "البوصلة معتمدة على حساسات الموبايل، فممكن تفرق كام درجة. لو محتاج دقة عالية استخدم بوصلة أو تطبيق مخصص، والتقريب ده كافي لمعرفة الاتجاه.",
                        12.5f, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
            }
        };
    }
}
