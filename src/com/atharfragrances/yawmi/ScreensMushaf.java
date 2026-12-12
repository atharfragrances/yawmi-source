package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** صفحات المصحف (٦٠٤ صفحة) مرسومة في WebView محلي من assets. */
public final class ScreensMushaf {

    public static final int PAGES = 604;

    private ScreensMushaf() {
    }


    /** بيحوّل ألوان الصفحة لهوية يومي، فاتح أو غامق. */
    static String themeScript(boolean dark) {
        String vars = dark
                ? "r.setProperty('--bg','#14120E');r.setProperty('--paper','#1F1C16');r.setProperty('--gold','#D8AE55');"
                  + "r.setProperty('--gold-soft','#3A3327');r.setProperty('--ink','#F3ECDC');r.setProperty('--muted','#A79C86');"
                  + "r.setProperty('--hl','#2E2718');r.setProperty('--hl-line','#4A4130');"
                : "r.setProperty('--bg','#FBF6EC');r.setProperty('--paper','#FFFCF3');r.setProperty('--gold','#B8912F');"
                  + "r.setProperty('--gold-soft','#E7D8B4');r.setProperty('--ink','#3B3226');r.setProperty('--muted','#8B806B');"
                  + "r.setProperty('--hl','#F6EDD8');r.setProperty('--hl-line','#E7D8B4');";
        return "(function(){var r=document.documentElement.style;" + vars + "})()";
    }

    /** شيت الكلمة: معنى / إعراب / صرف. */
    static void showWord(final MainActivity a, final int sura, final int aya, final int n) {
        QuranWords.open(a);
        WordSheet.showShort(a, sura, aya, n);
    }

    private static void legacyShowWord(final MainActivity a, final int sura, final int aya, final int n) {
        final Context c = a;
        QuranWords.open(c);
        String[] w = QuranWords.word(sura, aya, n);
        String form = w != null && w[0] != null ? w[0] : "";
        String meaning = QuranWords.meaning(sura, aya, form);
        String e3rab = QuranWords.e3rab(sura, aya);
        String sarf = "";
        if (w != null) {
            StringBuilder sb = new StringBuilder();
            if (w[1] != null && w[1].length() > 0) {
                sb.append("الجذر: ").append(w[1]).append("\n");
            }
            if (w[2] != null && w[2].length() > 0) {
                sb.append("نوع الكلمة: ").append(w[2]).append("\n");
            }
            if (w[3] != null && w[3].length() > 0) {
                sb.append(w[3]);
            }
            sarf = sb.toString().trim();
        }
        if (form.length() == 0 && sarf.length() == 0 && e3rab.length() == 0 && meaning.length() == 0) {
            a.toast("مفيش بيانات للكلمة دي");
            return;
        }

        LinearLayout outer = Ui.v(c);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(outer, c, 12, 12, 12, 12);
        LinearLayout box = Ui.v(c);
        box.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 20, c));
        Ui.pad(box, c, 18, 16, 18, 14);

        box.addView(Ui.text(c, form.length() > 0 ? form : "الكلمة", 22, Ui.INK, 700));
        box.addView(Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + Quran.arabicNumber(aya)
                + " · كلمة " + Quran.arabicNumber(n), 12, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 12));

        final TextView bodyText = Ui.text(c, "", 15, Ui.INK, 400);
        bodyText.setLineSpacing(Ui.dp(c, 5), 1.15f);
        final android.widget.ScrollView sc = new android.widget.ScrollView(c);
        sc.addView(bodyText);
        box.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 260)));

        final String[] bodies = {
                meaning.length() > 0 ? meaning : "مفيش معنى مسجّل للكلمة دي في كتب غريب القرآن.",
                e3rab.length() > 0 ? e3rab : "مفيش إعراب مسجّل للآية دي.",
                sarf.length() > 0 ? sarf : "مفيش تحليل صرفي للكلمة دي."
        };
        bodyText.setText(bodies[0]);

        LinearLayout tabs = Ui.h(c);
        final String[] names = {"المعنى", "الإعراب", "الصرف"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView chip = Ui.chipSoft(c, names[i], i == 0 ? Ui.GOLD_DARK : Ui.MUTED);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    bodyText.setText(bodies[index]);
                    sc.scrollTo(0, 0);
                }
            });
            tabs.addView(chip);
            tabs.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
        }
        box.addView(tabs, Ui.margins(c, 0, 10, 0, 8));
        box.addView(Ui.text(c, "المعنى: الموسوعة القرآنية · الإعراب: إعراب القرآن لابن النحاس · الصرف: Quranic Arabic Corpus",
                10.5f, Ui.MUTED, 400));

        final TextView tafsirView = Ui.text(c, "بينزّل التفسير…", 13.5f, Ui.MUTED, 400);
        tafsirView.setLineSpacing(Ui.dp(c, 4), 1.1f);
        box.addView(Ui.divider(c));
        box.addView(Ui.text(c, "تفسير الآية · " + tafsirName(App.get(c).prefs().tafsirId()), 12.5f, Ui.MUTED, 600));
        box.addView(tafsirView, Ui.margins(c, 0, 4, 0, 0));
        outer.addView(box);
        new AlertDialog.Builder(a).setView(outer).setPositiveButton("تمام", null).show();
        final int ts = sura;
        final int ta = aya;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String body = TafsirStore.get(c, App.get(c).prefs().tafsirId(), ts, ta);
                java.net.HttpURLConnection conn = null;
                try {
                    if (body != null) {
                        throw new IllegalStateException("local");
                    }
                    java.net.URL url = new java.net.URL("https://api.quran.com/api/v4/tafsirs/"
                            + App.get(c).prefs().tafsirId() + "/by_ayah/" + ts + ":" + ta);
                    conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("User-Agent", "Yawmi/1.0");
                    java.io.InputStream in = conn.getInputStream();
                    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int read;
                    while ((read = in.read(chunk)) > 0) {
                        buf.write(chunk, 0, read);
                    }
                    in.close();
                    org.json.JSONObject o = new org.json.JSONObject(new String(buf.toByteArray(), "UTF-8"));
                    org.json.JSONObject tf = o.optJSONObject("tafsir");
                    body = tf == null ? null : tf.optString("text", null);
                } catch (Exception e) {
                    body = null;
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
                final String text = body == null ? null : body.replaceAll("<[^>]*>", " ").replace("&nbsp;", " ").trim();
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        tafsirView.setText(text == null ? "التفسير محتاج نت — مش قادر أوصله دلوقتي" : text);
                    }
                });
            }
        }).start();
    }

    private static void showReciterPicker(final MainActivity a) {
        a.push("اختار القارئ", ScreensAudio.library(a));
    }

    static String asset(int page) {
        return "file:///android_asset/mushaf/p" + String.format(Locale.US, "%03d", Math.max(1, Math.min(PAGES, page))) + ".html";
    }

    /** Tap on an ayah plays it from its start with the chosen reciter. */
    static void playAyah(final MainActivity a, final android.webkit.WebView web, final int sura, final int aya) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        try {
            Reciters.load(c);
        } catch (Exception ignored) {
        }
        final int reciter = Reciters.indexOf(p.reciterId());
        final Reciters.Item it = Reciters.get(reciter);
        final boolean offline = Downloads.isDownloaded(c, it.id, sura);
        final String url = offline
                ? "file://" + Downloads.file(c, it.id, sura).getAbsolutePath()
                : Reciters.url(reciter, sura, p.smallAudio());
        final String key = it.id + ":" + sura;
        web.evaluateJavascript("window.hl(" + sura + "," + aya + ")", null);
        if (!key.equals(Audio.currentKey()) || !Audio.isPlaying()) {
            Audio.play(c, url, key);
        }
        final int moshaf = it.moshaf;
        int[] starts = Timings.cached(c, moshaf, sura);
        if (starts != null && aya - 1 >= 0 && aya - 1 < starts.length) {
            Audio.seek(starts[aya - 1]);
            return;
        }
        Timings.load(c, moshaf, sura, new Timings.Callback() {
            @Override
            public void onTimings(int[] loaded) {
                if (loaded != null && aya - 1 >= 0 && aya - 1 < loaded.length) {
                    Audio.seek(loaded[aya - 1]);
                }
            }
        });
    }

    static String tafsirName(int id) {
        if (id == 14) return "تفسير ابن كثير";
        if (id == 15) return "تفسير الطبري";
        if (id == 90) return "تفسير القرطبي";
        if (id == 91) return "تفسير السعدي";
        return "التفسير الميسر";
    }

    /** يعرض نص التفسير في شيت. */
    static void showTafsirText(final MainActivity a, final int sura, final int aya,
                               String plain, boolean offline) {
        final Context c = a;
        LinearLayout box = Ui.v(c);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(box, c, 14, 12, 14, 12);
        box.addView(Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + Quran.arabicNumber(aya),
                13, Ui.MUTED, 600));
        TextView bodyView = Ui.text(c, plain, 15, Ui.INK, 400);
        bodyView.setLineSpacing(Ui.dp(c, 5), 1.15f);
        android.widget.ScrollView sc = new android.widget.ScrollView(c);
        sc.addView(bodyView);
        box.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 340)));
        box.addView(Ui.text(c, tafsirName(App.get(c).prefs().tafsirId())
                        + (offline ? " — من الجهاز · أوفلاين" : " — من Quran.com · محتاج نت"),
                10.5f, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 0));
        new AlertDialog.Builder(a).setView(box).setPositiveButton("تمام", null).show();
    }

    /** تفسير الآية: من الجهاز لو محمّل، وإلا من النت وقت الطلب. */
    static void tafsir(final MainActivity a, final int sura, final int aya) {
        AyahSheet.show(a, sura, aya);
    }

    private static void legacyTafsir(final MainActivity a, final int sura, final int aya) {
        final Context c = a;
        final int tafsirId = App.get(c).prefs().tafsirId();
        String local = TafsirStore.get(c, tafsirId, sura, aya);
        if (local != null) {
            showTafsirText(a, sura, aya, local, true);
            return;
        }
        a.toast("بينزّل التفسير… محتاج نت");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String body = null;
                java.net.HttpURLConnection conn = null;
                try {
                    java.net.URL url = new java.net.URL("https://api.quran.com/api/v4/tafsirs/" + App.get(c).prefs().tafsirId() + "/by_ayah/"
                            + sura + ":" + aya);
                    conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("User-Agent", "Yawmi/1.0");
                    java.io.InputStream in = conn.getInputStream();
                    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int read;
                    while ((read = in.read(chunk)) > 0) {
                        buf.write(chunk, 0, read);
                    }
                    in.close();
                    org.json.JSONObject o = new org.json.JSONObject(new String(buf.toByteArray(), "UTF-8"));
                    org.json.JSONObject t = o.optJSONObject("tafsir");
                    body = t == null ? null : t.optString("text", null);
                } catch (Exception e) {
                    body = null;
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
                final String text = body;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (text == null) {
                            a.toast("التفسير محتاج نت — مش قادر أوصله دلوقتي");
                            return;
                        }
                        String plain = text.replaceAll("<[^>]*>", " ").replace("&nbsp;", " ").trim();
                        showTafsirText(a, sura, aya, plain, false);
                    }
                });
            }
        }).start();
    }

    /** شريط أدوات الآية: تشغيل، تفسير، حفظ، نسخ، مشاركة، اختيار الشيخ. */
    static void ayahActions(final MainActivity a, final android.webkit.WebView web, final int sura, final int aya) {
        final Context c = a;
        String verseText = "";
        try {
            Quran.load(c);
            verseText = Quran.text(Quran.verseIndex(sura, aya));
        } catch (Exception ignored) {
            verseText = "";
        }
        final String ayahText = verseText;
        final String text = ayahText + "\n﴿سورة " + Quran.suraName(sura) + " · آية " + Quran.arabicNumber(aya) + "﴾ — تطبيق يومي";
        final boolean marked = App.get(c).db().hasAyahMark(sura, aya);
        final String[] items = {"تشغيل الآية", "تفسير (محتاج نت)", "اختار التفسير", "نسخ نص الآية",
                "مشاركة", marked ? "شيل العلامة" : "حفظ علامة", "اختار الشيخ"};
        new AlertDialog.Builder(a).setTitle("سورة " + Quran.suraName(sura) + " · آية " + Quran.arabicNumber(aya))
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            playAyah(a, web, sura, aya);
                        } else if (which == 1) {
                            tafsir(a, sura, aya);
                        } else if (which == 2) {
                            final int[] ids = {16, 14, 15, 90, 91};
                            final String[] names = new String[ids.length];
                            for (int i = 0; i < ids.length; i++) {
                                names[i] = tafsirName(ids[i]);
                            }
                            final String[] withDownload = new String[names.length + 1];
                            for (int i = 0; i < names.length; i++) {
                                withDownload[i] = names[i];
                            }
                            withDownload[names.length] = "التفاسير — تحميل أوفلاين";
                            new AlertDialog.Builder(a).setTitle("اختار التفسير")
                                    .setItems(withDownload, new android.content.DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(android.content.DialogInterface dd, int w) {
                                            if (w >= names.length) {
                                                a.push("التفاسير", ScreensTafsir.screen(a));
                                                return;
                                            }
                                            App.get(c).prefs().setTafsirId(ids[w]);
                                            a.toast("التفسير: " + names[w]);
                                        }
                                    }).show();
                        } else if (which == 3) {
                            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                    c.getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("ayah", text));
                            a.toast(ayahText.length() == 0 ? "اتنسخ اسم الآية" : "اتنسخ نص الآية");
                        } else if (which == 4) {
                            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
                            share.setType("text/plain");
                            share.putExtra(android.content.Intent.EXTRA_TEXT, text);
                            c.startActivity(android.content.Intent.createChooser(share, "شارك الآية"));
                        } else if (which == 5) {
                            if (App.get(c).db().hasAyahMark(sura, aya)) {
                                App.get(c).db().removeAyahMark(sura, aya);
                                a.toast("اتشالت العلامة");
                            } else {
                                App.get(c).db().addAyahMark(sura, aya);
                                a.toast("اتحفظت العلامة");
                            }
                        } else {
                            showReciterQuick(a, new Runnable() {
                                @Override
                                public void run() {
                                    a.refresh();
                                }
                            });
                        }
                    }
                }).show();
    }

    /** Quick reciter picker with search, opened from the floating bar. */
    static void showReciterQuick(final MainActivity a, final Runnable after) {
        final Context c = a;
        try {
            Reciters.load(c);
        } catch (Exception ignored) {
        }
        final Prefs p = App.get(c).prefs();
        LinearLayout box = Ui.v(c);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(box, c, 14, 12, 14, 10);

        final android.widget.EditText search = new android.widget.EditText(c);
        search.setHint("دوّر على اسم الشيخ");
        search.setTextSize(15);
        search.setTextColor(Ui.INK);
        search.setHintTextColor(Ui.MUTED);
        search.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 14, c));
        search.setPadding(Ui.dp(c, 12), Ui.dp(c, 9), Ui.dp(c, 12), Ui.dp(c, 9));
        box.addView(search);

        final LinearLayout list = Ui.v(c);
        final android.widget.ScrollView sc = new android.widget.ScrollView(c);
        sc.addView(list);
        box.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 330)));

        final AlertDialog[] holder = new AlertDialog[1];
        final String[][] normalizedRef = new String[1][];
        final Runnable fill = new Runnable() {
            @Override
            public void run() {
                list.removeAllViews();
                String q = Challenges.normalize(search.getText().toString());
                int shown = 0;
                if (normalizedRef[0] == null) {
                    normalizedRef[0] = new String[Reciters.count()];
                    for (int n = 0; n < normalizedRef[0].length; n++) {
                        normalizedRef[0][n] = Challenges.normalize(Reciters.get(n).name);
                    }
                }
                for (int i = 0; i < Reciters.count() && shown < 60; i++) {
                    final int index = i;
                    Reciters.Item it = Reciters.get(i);
                    if (q.length() > 0 && (normalizedRef[0][i] == null || !normalizedRef[0][i].contains(q))) {
                        continue;
                    }
                    shown++;
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 10, 2, 10);
                    LinearLayout names = Ui.v(c);
                    names.addView(Ui.text(c, it.name, 14.5f, it.id.equals(p.reciterId()) ? Ui.GOLD : Ui.INK,
                            it.id.equals(p.reciterId()) ? 700 : 600));
                    names.addView(Ui.text(c, it.rewaya, 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 1, 0, 0));
                    row.addView(names, Ui.weight(1));
                    if (it.id.equals(p.reciterId())) {
                        row.addView(Ui.text(c, "\u2713", 15, Ui.GOLD, 700));
                    }
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setReciterId(Reciters.get(index).id);
                            if (holder[0] != null) {
                                holder[0].dismiss();
                            }
                            if (after != null) {
                                after.run();
                            }
                        }
                    });
                    list.addView(row);
                    list.addView(Ui.divider(c));
                }
                if (shown == 0) {
                    list.addView(Ui.text(c, "مفيش شيخ بالاسم ده", 13, Ui.MUTED, 400), Ui.margins(c, 0, 10, 0, 0));
                }
            }
        };
        fill.run();
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int cnt, int aft) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int cnt) {
                fill.run();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        holder[0] = new AlertDialog.Builder(a).setTitle("اختار الشيخ").setView(box)
                .setNegativeButton("إلغاء", null).show();
    }

    public static MainActivity.Builder page(final MainActivity a, final int startPage) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final int page = Math.max(1, Math.min(PAGES, startPage));
                final Prefs p = App.get(c).prefs();
                p.setQuranPage(page);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 0, 0, 0);

                WebView web = new WebView(c);
                web.setBackgroundColor(0xFFFBF6EC);
                web.setVerticalScrollBarEnabled(false);
                web.setHorizontalScrollBarEnabled(false);
                WebSettings s = web.getSettings();
                s.setJavaScriptEnabled(true);
                s.setAllowFileAccess(true);
                s.setAllowContentAccess(false);
                s.setBuiltInZoomControls(false);
                s.setDisplayZoomControls(false);
                s.setSupportZoom(false);
                s.setTextZoom(100);
                QuranWords.open(c);
                web.getSettings().setJavaScriptEnabled(true);
                web.addJavascriptInterface(new Object() {
                    @android.webkit.JavascriptInterface
                    public void onWord(final int s, final int aya, final int n) {
                        a.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                showWord(a, s, aya, n);
                            }
                        });
                    }
                    @android.webkit.JavascriptInterface
                    public void onAyah(final int s, final int aya) {
                        a.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                AyahSheet.show(a, s, aya);
                            }
                        });
                    }
                }, "AndroidWords");
                web.setWebViewClient(new android.webkit.WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        view.evaluateJavascript(themeScript(App.get(c).prefs().darkMode()), null);
                    }
                });
                web.loadUrl(asset(page));

                LinearLayout.LayoutParams webLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0);
                webLp.weight = 1;
                // صفحة واحدة بتقلب، مفيش سكرول رأسي
                final android.widget.FrameLayout stack = new android.widget.FrameLayout(c);
                col.addView(stack, webLp);
                stack.addView(web, new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT));

                final android.widget.ImageView ghost = new android.widget.ImageView(c);
                ghost.setVisibility(View.GONE);
                stack.addView(ghost, new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT));

                final TextView[] titleRef = new TextView[1];
                final int[] currentPage = {page};
                final int[] turning = {0};

                final Runnable[] flip = new Runnable[1];
                final int[] target = {0};
                final int[] direction = {1};
                flip[0] = new Runnable() {
                    @Override
                    public void run() {
                        final int next = target[0];
                        if (next < 1 || next > PAGES || next == currentPage[0] || turning[0] != 0) {
                            return;
                        }
                        turning[0] = 1;
                        // صورة الصفحة الحالية تتزحلق زي قلب الورق، والصفحة الجديدة تظهر تحتها
                        try {
                            android.graphics.Bitmap shot = android.graphics.Bitmap.createBitmap(
                                    Math.max(1, web.getWidth()), Math.max(1, web.getHeight()),
                                    android.graphics.Bitmap.Config.ARGB_8888);
                            web.draw(new android.graphics.Canvas(shot));
                            ghost.setImageBitmap(shot);
                            ghost.setVisibility(View.VISIBLE);
                            ghost.setTranslationX(0f);
                            ghost.setAlpha(1f);
                        } catch (Exception ignored) {
                            ghost.setVisibility(View.GONE);
                        }
                        currentPage[0] = next;
                        p.setQuranPage(next);
                        web.loadUrl(asset(next));
                        if (titleRef[0] != null) {
                            titleRef[0].setText("صفحة " + Quran.arabicNumber(next) + " من ٦٠٤");
                        }
                        final int width = Math.max(1, stack.getWidth());
                        ghost.animate().translationX(direction[0] * width).alpha(0.45f)
                                .setDuration(260).withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        ghost.setVisibility(View.GONE);
                                        ghost.setImageDrawable(null);
                                        turning[0] = 0;
                                        // rebuild once so the player bar (sura name, audio, reciter) follows the page
                                        a.refresh();
                                    }
                                }).start();
                    }
                };

                android.view.GestureDetector flingDetector = new android.view.GestureDetector(c, new android.view.GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                        if (e1 == null || e2 == null) {
                            return false;
                        }
                        float dx = e2.getX() - e1.getX();
                        float dy = e2.getY() - e1.getY();
                        if (Math.abs(dx) < Ui.dp(c, 45) || Math.abs(dx) < Math.abs(dy) * 1.2f) {
                            return false;
                        }
                        // RTL: السحب لليسار = الصفحة اللي بعدها
                        direction[0] = dx < 0 ? -1 : 1;
                        target[0] = dx < 0 ? currentPage[0] + 1 : currentPage[0] - 1;
                        flip[0].run();
                        return true;
                    }

                    @Override
                    public boolean onSingleTapConfirmed(MotionEvent e) {
                        return false;
                    }
                });
                web.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        flingDetector.onTouchEvent(event);
                        return false;
                    }
                });

                Ui.gap(col, 6);


                // ---- شريط المشغل السفلي
                try {
                    Quran.load(c);
                    Reciters.load(c);
                } catch (Exception ignored) {
                }
                int sura = 1;
                try {
                    sura = Quran.suraOf(Quran.pageStartVerse(page));
                } catch (Exception ignored) {
                }
                final int playingSura = sura;
                final int reciter = Reciters.indexOf(p.reciterId());
                final Reciters.Item it = Reciters.get(reciter);
                final String key = it.id + ":" + playingSura;
                final boolean offline = Downloads.isDownloaded(c, it.id, playingSura);
                final String url = offline
                        ? "file://" + Downloads.file(c, it.id, playingSura).getAbsolutePath()
                        : Reciters.url(reciter, playingSura, p.smallAudio());

                LinearLayout player = Ui.h(c);
                player.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 14, c));
                Ui.pad(player, c, 10, 4, 10, 4);

                LinearLayout names = Ui.v(c);
                names.addView(Ui.text(c, "سورة " + Quran.suraName(playingSura), 12, Ui.INK, 700));
                TextView who = Ui.text(c, it.name, 10.5f, Ui.MUTED, 400);
                who.setClickable(true);
                who.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showReciterQuick(a, new Runnable() {
                            @Override
                            public void run() {
                                a.refresh();
                            }
                        });
                    }
                });
                names.addView(who, Ui.margins(c, 0, 2, 0, 0));
                player.addView(names, Ui.weight(1));

                TextView net = Ui.chipSoft(c, offline ? "\u0645\u062d\u0645\u0651\u0644" : "\u0646\u062a",
                        offline ? Ui.GREEN : Ui.RED_SOFT);
                player.addView(net);
                player.addView(Ui.text(c, " ", 5, Ui.MUTED, 400));

                final float[] speed = {1f};
                final TextView speedChip = Ui.chipSoft(c, "١×", Ui.GOLD_DARK);
                speedChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        float nextSpeed = speed[0] >= 1.5f ? 0.75f : speed[0] + 0.25f;
                        speed[0] = nextSpeed;
                        String[] labels = {"٠٫٧٥×", "١×", "١٫٢٥×", "١٫٥×"};
                        int idx = nextSpeed <= 0.75f ? 0 : nextSpeed < 1.25f ? 1 : nextSpeed < 1.5f ? 2 : 3;
                        speedChip.setText(labels[idx]);
                        Audio.setSpeed(nextSpeed);
                    }
                });
                player.addView(speedChip);
                player.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));

                final int moshaf = it.moshaf;
                final int[][] startsRef = {Timings.cached(c, moshaf, playingSura)};
                final int[] shown = {0};
                final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                final Runnable tick = new Runnable() {
                    @Override
                    public void run() {
                        if (!key.equals(Audio.currentKey())) {
                            return;
                        }
                        int aya = Timings.ayahAt(startsRef[0], Audio.position());
                        if (aya > 0 && aya != shown[0]) {
                            shown[0] = aya;
                            web.evaluateJavascript("window.hl(" + playingSura + "," + aya + ")", null);
                        }
                        handler.postDelayed(this, 700);
                    }
                };

                final TextView play = Ui.chipSoft(c, Audio.isPlaying() && key.equals(Audio.currentKey()) ? "إيقاف" : "تشغيل", Ui.GOLD_DARK);
                play.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // resume whatever is already loaded for this reciter instead of restarting the page's sura
                        String live = Audio.currentKey();
                        String reciterId = it.id;
                        boolean sameReciter = live != null && live.startsWith(reciterId + ":");
                        boolean wasPlaying = Audio.isPlaying() && (key.equals(live) || sameReciter);
                        Audio.toggle(c, sameReciter ? null : url, sameReciter ? live : key);
                        if (!wasPlaying) {
                            if (startsRef[0] == null) {
                                Timings.load(c, moshaf, playingSura, new Timings.Callback() {
                                    @Override
                                    public void onTimings(int[] loaded) {
                                        if (loaded != null) {
                                            startsRef[0] = loaded;
                                            shown[0] = 0;
                                        }
                                    }
                                });
                            }
                            handler.removeCallbacks(tick);
                            handler.postDelayed(tick, 900);
                        } else {
                            handler.removeCallbacks(tick);
                        }
                        a.refresh();
                    }
                });
                player.addView(play);
                player.setElevation(Ui.dp(c, 6));
                android.widget.FrameLayout.LayoutParams floatLp = new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.WRAP_CONTENT);
                floatLp.gravity = Gravity.BOTTOM;
                floatLp.setMargins(Ui.dp(c, 4), 0, Ui.dp(c, 4), Ui.dp(c, 4));
                stack.addView(player, floatLp);

                return col;
            }
        };
    }
}
