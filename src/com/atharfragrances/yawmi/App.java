package com.atharfragrances.yawmi;

import android.app.Application;
import android.content.Context;
import android.graphics.Typeface;

public class App extends Application {

    private static App instance;
    private Prefs prefs;
    private Db db;
    private Typeface regular;
    private Typeface medium;
    private Typeface bold;
    private Typeface quranFont;

    public static App get(Context c) {
        if (instance == null) {
            instance = (App) c.getApplicationContext();
        }
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        prefs = new Prefs(this);
        db = new Db(this);
        try {
            Notifier.createChannels(this);
        } catch (Exception ignored) {
            // never block startup because of notification channels
        }
    }

    public Prefs prefs() {
        if (prefs == null) {
            prefs = new Prefs(this);
        }
        return prefs;
    }

    public Db db() {
        if (db == null) {
            db = new Db(this);
        }
        return db;
    }

    public Typeface quran() {
        try {
            if (quranFont == null) {
                quranFont = Typeface.createFromAsset(getAssets(), "fonts/quran.ttf");
            }
            return quranFont;
        } catch (Exception e) {
            return font(400);
        }
    }

    public Typeface font(int weight) {
        try {
            if (weight >= 700) {
                if (bold == null) {
                    bold = Typeface.createFromAsset(getAssets(), "fonts/cairo-700.ttf");
                }
                return bold;
            }
            if (weight >= 500) {
                if (medium == null) {
                    medium = Typeface.createFromAsset(getAssets(), "fonts/cairo-600.ttf");
                }
                return medium;
            }
            if (regular == null) {
                regular = Typeface.createFromAsset(getAssets(), "fonts/cairo-400.ttf");
            }
            return regular;
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }
}
