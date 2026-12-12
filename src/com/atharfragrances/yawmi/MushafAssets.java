package com.atharfragrances.yawmi;

import android.content.Context;

/**
 * صفحات المصاحف التلاتة محفوظة جوّه التطبيق (assets/mushaf) — مفيش أي تنزيل.
 * كل صفحة صورة PNG مضغوطة (أبيض وأسود، عرض ١٢٠٠ بكسل) عشان تبقى واضحة على الموبايل
 * وحجمها صغير، والتطبيق بيعرضها بعرض الشاشة.
 */
public final class MushafAssets {

    public static final String[] NAMES = {
            "حفص عن عاصم — المدينة",
            "ورش عن نافع — المدينة",
            "الدوري عن أبي عمرو — المدينة"
    };
    public static final String[] SHORT = {"حفص", "ورش", "الدوري"};
    public static final String[] HINTS = {"٦٠٤ صفحة · جوّه التطبيق", "٦٠٤ صفحة · جوّه التطبيق",
            "٦٠٤ صفحة · جوّه التطبيق"};
    private static final String[] DIRS = {"hafs", "warsh", "douri"};

    private MushafAssets() {
    }

    public static String dir(int which) {
        return DIRS[Math.max(0, Math.min(DIRS.length - 1, which))];
    }

    public static String pagePath(int which, int page) {
        int p = Math.max(1, Math.min(604, page));
        return "mushaf/" + dir(which) + "/" + String.format(java.util.Locale.US, "%03d", p) + ".png";
    }

    public static String pageUrl(int which, int page) {
        return "file:///android_asset/" + pagePath(which, page);
    }

    /** HTML بسيط: الصفحة بعرض الشاشة على خلفية ورقية. */
    public static String html(Context c, int which, int page) {
        boolean dark = App.get(c).prefs().darkMode();
        String bg = dark ? "#14120E" : "#FBF6EC";
        String paper = dark ? "#1F1C16" : "#FFFCF3";
        return "<!doctype html><html dir=\"rtl\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no\">"
                + "<style>*{margin:0;padding:0;box-sizing:border-box}html,body{height:100%;background:" + bg + "}"
                + ".wrap{height:100%;padding:4px}"
                + "img{width:100%;display:block;background:" + paper + ";border-radius:8px}"
                + "</style></head><body><div class=\"wrap\">"
                + "<img src=\"" + pageUrl(which, page) + "\"></div></body></html>";
    }
}
