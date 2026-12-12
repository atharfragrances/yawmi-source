package com.atharfragrances.yawmi;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.File;

/** صور تحدي الاستيقاظ: مرجع + صورة جديدة + مقارنة بسيطة بالكود. */
public final class Photo {

    public static final int REQ_REFERENCE = 9101;
    public static final int REQ_CHALLENGE = 9102;

    private Photo() {
    }

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "photos");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File reference(Context c) {
        return new File(dir(c), "reference.jpg");
    }

    public static File challenge(Context c) {
        return new File(dir(c), "challenge.jpg");
    }

    public static boolean hasReference(Context c) {
        File f = reference(c);
        return f.exists() && f.length() > 2000;
    }

    public static boolean hasCamera(Context c) {
        PackageManager pm = c.getPackageManager();
        return pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
                && new Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(pm) != null;
    }

    /** intent للكاميرا بيكتب في ملف التطبيق عن طريق PhotoProvider. */
    public static Intent capture(Context c, String name) {
        Uri target = PhotoProvider.uriFor(name);
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(MediaStore.EXTRA_OUTPUT, target);
        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return i;
    }

    /** بصمة ٦٤ بت للصورة (average hash) على ٨×٨ تدرج رمادي. */
    public static long hash(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            int sample = 1;
            int big = Math.max(bounds.outWidth, bounds.outHeight);
            while (big / sample > 128) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            if (bmp == null) {
                return -1L;
            }
            Bitmap small = Bitmap.createScaledBitmap(bmp, 8, 8, true);
            int[] px = new int[64];
            small.getPixels(px, 0, 8, 0, 0, 8, 8);
            int sum = 0;
            int[] gray = new int[64];
            for (int i = 0; i < 64; i++) {
                int p = px[i];
                int g = (int) (0.299 * ((p >> 16) & 0xFF) + 0.587 * ((p >> 8) & 0xFF) + 0.114 * (p & 0xFF));
                gray[i] = g;
                sum += g;
            }
            int mean = sum / 64;
            long bits = 0L;
            for (int i = 0; i < 64; i++) {
                if (gray[i] >= mean) {
                    bits |= (1L << i);
                }
            }
            if (small != bmp) {
                small.recycle();
            }
            bmp.recycle();
            return bits;
        } catch (Exception e) {
            return -1L;
        }
    }

    public static int distance(long a, long b) {
        return Long.bitCount(a ^ b);
    }

    /** بيقارن الصورة الجديدة بالمرجع. ١٦ من ٦٤ يعني تشابه معقول. */
    public static boolean matches(Context c) {
        File ref = reference(c);
        File shot = challenge(c);
        if (!ref.exists() || !shot.exists()) {
            return false;
        }
        long a = hash(ref);
        long b = hash(shot);
        if (a < 0 || b < 0) {
            return false;
        }
        return distance(a, b) <= 16;
    }

    public static void clearChallenge(Context c) {
        File f = challenge(c);
        if (f.exists()) {
            f.delete();
        }
    }
}
