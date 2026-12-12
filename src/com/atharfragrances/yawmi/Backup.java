package com.atharfragrances.yawmi;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public final class Backup {

    public static final int REQ_EXPORT = 101;
    public static final int REQ_IMPORT = 102;
    public static final int REQ_ICS = 103;

    private Backup() {
    }

    public static void startExport(Activity a) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, "yawmi-backup-" + Days.today() + ".json");
        a.startActivityForResult(i, REQ_EXPORT);
    }

    public static void startImport(Activity a) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        a.startActivityForResult(i, REQ_IMPORT);
    }

    public static void startIcs(Activity a) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/calendar");
        i.putExtra(Intent.EXTRA_TITLE, "yawmi-prayer-times.ics");
        a.startActivityForResult(i, REQ_ICS);
    }

    public static void write(Context c, Uri uri) throws Exception {
        String json = App.get(c).db().exportJson(App.get(c).prefs());
        writeText(c, uri, json);
    }

    public static void writeIcs(Context c, Uri uri) throws Exception {
        writeText(c, uri, Ics.build(App.get(c).prefs(), 60));
    }

    private static void writeText(Context c, Uri uri, String text) throws Exception {
        OutputStream out = c.getContentResolver().openOutputStream(uri);
        if (out == null) {
            throw new Exception("مش قادر أكتب الملف");
        }
        out.write(text.getBytes("UTF-8"));
        out.flush();
        out.close();
    }

    public static int read(Context c, Uri uri) throws Exception {
        InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new Exception("مش قادر أقرا الملف");
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = in.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        in.close();
        return App.get(c).db().importJson(new String(buffer.toByteArray(), "UTF-8"), App.get(c).prefs());
    }
}
