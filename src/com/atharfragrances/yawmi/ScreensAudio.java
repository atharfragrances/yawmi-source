package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;

/** التلاوة: مشغّل سورة، مكتبة القرّاء، وتحميل السور والمصحف كامل. */
public final class ScreensAudio {

    private ScreensAudio() {
    }

    private static void openLink(Context c, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    private static void load(Context c) {
        try {
            Quran.load(c);
        } catch (Exception ignored) {
        }
        try {
            Reciters.load(c);
        } catch (Exception ignored) {
        }
    }

    private static String reciterTitle(Reciters.Item it) {
        return it.name;
    }

    private static void poll(final View anchor, final Runnable update) {
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                update.run();
                h.postDelayed(this, 800);
            }
        };
        anchor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                h.postDelayed(tick, 300);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                h.removeCallbacks(tick);
            }
        });
    }

    // ---------------------------------------------------------------- player

    public static MainActivity.Builder screen(final MainActivity a, final int startSurah) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                final int surah = Math.max(1, Math.min(114, startSurah));
                load(c);
                final int reciter = Reciters.indexOf(p.reciterId());
                final Reciters.Item it = Reciters.get(reciter);

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "التلاوة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, "سورة " + Quran.suraName(surah), 22, Ui.INK, 700),
                        Ui.margins(c, 0, 5, 0, 10));

                LinearLayout reciterRow = Ui.h(c);
                reciterRow.setClickable(true);
                LinearLayout names = Ui.v(c);
                names.addView(Ui.text(c, reciterTitle(it), 14.5f, Ui.GOLD_DARK, 700));
                names.addView(Ui.text(c, it.rewaya + (it.partial() ? " · جزئي" : ""), 12, Ui.MUTED, 400),
                        Ui.margins(c, 0, 3, 0, 0));
                reciterRow.addView(names, Ui.weight(1));
                reciterRow.addView(Ui.text(c, "تغيير القارئ ‹", 12.5f, Ui.GOLD, 600));
                reciterRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showReciterPicker(a, reciter);
                    }
                });
                head.addView(reciterRow);

                if (it.credit.length() > 0) {
                    LinearLayout creditRow = Ui.h(c);
                    creditRow.addView(Ui.chipSoft(c, it.credit, Ui.GOLD_DARK));
                    if (it.link.length() > 0) {
                        TextView link = Ui.text(c, "صفحة القارئ ‹", 12, Ui.GOLD, 600);
                        link.setClickable(true);
                        link.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                openLink(c, it.link);
                            }
                        });
                        creditRow.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                        creditRow.addView(link);
                    }
                    head.addView(creditRow, Ui.margins(c, 0, 10, 0, 0));
                }
                col.addView(head);

                col.addView(playerCard(a, surah, reciter));

                LinearLayout actions = Ui.card(c);
                actions.addView(Ui.text(c, "التحميل", 12.5f, Ui.MUTED, 600));
                if (Downloads.isDownloaded(c, it.id, surah)) {
                    final File f = Downloads.file(c, it.id, surah);
                    actions.addView(Ui.text(c, "السورة متاحة أوفلاين (" + Downloads.size(f.length()) + ")",
                            14.5f, Ui.GREEN, 700), Ui.margins(c, 0, 6, 0, 10));
                    TextView remove = Ui.button(c, "احذف الملف المحفوظ", false);
                    remove.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Downloads.deleteSurah(c, it.id, surah);
                            a.refresh();
                        }
                    });
                    actions.addView(remove);
                } else {
                    long size = Reciters.bytes(reciter, surah, p.smallAudio());
                    actions.addView(Ui.text(c, "نزّلها مرة واحدة (" + (size > 0 ? "حوالي " + Downloads.size(size) : "حجم صغير")
                            + ") واسمعها بعدين من غير نت.", 13, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 10));
                    TextView download = Ui.button(c, "نزّل السورة", true);
                    download.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Downloads.startSurahs(c, reciter, new int[]{surah}, App.get(c).prefs().smallAudio());
                            a.toast("بدأ التنزيل في الخلفية");
                            a.refresh();
                        }
                    });
                    actions.addView(download);
                }

                final int juz = Quran.juzOf(Quran.verseIndex(surah, 1));
                LinearLayout juzRow = Ui.h(c);
                juzRow.setClickable(true);
                Ui.pad(juzRow, c, 2, 12, 2, 4);
                juzRow.addView(Ui.text(c, "نزّل " + Downloads.juzLabel(juz) + " (سور الجزء اللي فيه السورة)",
                        13.5f, Ui.INK, 600), Ui.weight(1));
                juzRow.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
                juzRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Downloads.startJuz(c, reciter, juz, App.get(c).prefs().smallAudio());
                        a.toast("بدأ تنزيل " + Downloads.juzLabel(juz));
                        a.refresh();
                    }
                });
                actions.addView(Ui.divider(c));
                actions.addView(juzRow);
                col.addView(actions);

                LinearLayout library = Ui.card(c);
                LinearLayout libRow = Ui.h(c);
                libRow.setClickable(true);
                Ui.pad(libRow, c, 2, 10, 2, 10);
                libRow.addView(Ui.text(c, "كل القرّاء وتحميل المصحف كامل", 15, Ui.INK, 600), Ui.weight(1));
                libRow.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
                libRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("القرّاء والتحميل", library(a));
                    }
                });
                library.addView(libRow);
                col.addView(library);

                LinearLayout note = Ui.card(c);
                note.addView(Ui.text(c, "كل التسجيلات بتتقرا من مصدرها وقت التشغيل، مفيش صوت قرآن جوه التطبيق. اللي بتنزّله بيتخزن على موبايلك في مساحة التطبيق وبيشتغل من غير نت. باقي التطبيق أوفلاين بالكامل.",
                        12.5f, Ui.MUTED, 400));
                col.addView(note);

                return MainActivity.scroll(a, col);
            }
        };
    }

    private static View playerCard(final MainActivity a, final int surah, final int reciter) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        final Reciters.Item it = Reciters.get(reciter);
        final String key = it.id + ":" + surah;
        final boolean downloaded = Downloads.isDownloaded(c, it.id, surah);
        final String source = downloaded
                ? "file://" + Downloads.file(c, it.id, surah).getAbsolutePath()
                : Reciters.url(reciter, surah, p.smallAudio());

        LinearLayout player = Ui.card(c);
        final TextView state = Ui.text(c, Audio.isPlaying() && key.equals(Audio.currentKey())
                ? "شغّالة دلوقتي" : "جاهزة للتشغيل", 12.5f, Ui.MUTED, 600);
        player.addView(state);
        if (downloaded) {
            player.addView(Ui.text(c, "بتتقرا من الموبايل، من غير نت", 12, Ui.GREEN, 600),
                    Ui.margins(c, 0, 4, 0, 0));
        }

        final SeekBar seek = new SeekBar(c);
        seek.setMax(1000);
        seek.setProgress(0);
        player.addView(seek, Ui.margins(c, 0, 10, 0, 4));

        final LinearLayout times = Ui.h(c);
        final TextView position = Ui.text(c, "0:00", 12, Ui.MUTED, 600);
        final TextView duration = Ui.text(c, "0:00", 12, Ui.MUTED, 600);
        times.addView(position, Ui.weight(1));
        times.addView(duration);
        player.addView(times);

        final TextView play = Ui.button(c, Audio.isPlaying() && key.equals(Audio.currentKey())
                ? "إيقاف مؤقت" : "شغّل التلاوة", true);
        player.addView(play, Ui.margins(c, 0, 12, 0, 0));

        final boolean[] seeking = {false};
        final int[] totalDuration = {0};
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                seeking[0] = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                seeking[0] = false;
                if (totalDuration[0] > 0) {
                    Audio.seek((int) (totalDuration[0] * (bar.getProgress() / 1000.0)));
                }
            }
        });

        play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Audio.toggle(c, source, key);
                a.refresh();
            }
        });

        Audio.setListener(new Audio.Listener() {
            @Override
            public void onAudio(boolean playing, int positionMs, int durationMs, String error) {
                if (error != null) {
                    state.setText(error);
                    state.setTextColor(Ui.RED_SOFT);
                    return;
                }
                if (!key.equals(Audio.currentKey())) {
                    return;
                }
                totalDuration[0] = durationMs;
                state.setText(playing ? "بتتقرا دلوقتي" : "متوقفة");
                state.setTextColor(Ui.MUTED);
                position.setText(Audio.time(positionMs));
                duration.setText(Audio.time(durationMs));
                play.setText(playing ? "إيقاف مؤقت" : "كمّل التلاوة");
                if (durationMs > 0 && !seeking[0]) {
                    seek.setProgress((int) (1000L * positionMs / durationMs));
                }
            }
        });
        return player;
    }

    private static void showReciterPicker(final MainActivity a, int current) {
        final Context c = a;
        LinearLayout outer = Ui.v(c);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(outer, c, 10, 10, 10, 6);
        LinearLayout box = Ui.v(c);
        box.setBackground(Ui.shapeStroke(Ui.CARD, Ui.LINE, 20, c));
        Ui.pad(box, c, 16, 14, 16, 10);

        final EditText q = new EditText(c);
        q.setHint("دوّر على قارئ…");
        q.setSingleLine(true);
        q.setTextSize(15 * Ui.scale);
        q.setTypeface(App.get(c).font(400));
        q.setTextColor(Ui.INK);
        q.setHintTextColor(Ui.MUTED);
        q.setTextDirection(View.TEXT_DIRECTION_RTL);
        q.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        q.setBackground(Ui.shapeStroke(Ui.PAPER, Ui.LINE, 14, c));
        q.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
        box.addView(q);

        final LinearLayout list = Ui.v(c);
        ScrollView sc = new ScrollView(c);
        sc.addView(list);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 400));
        box.addView(sc, scLp);

        outer.addView(box);
        final AlertDialog dialog = new AlertDialog.Builder(a).setView(outer).create();
        final Runnable fill = new Runnable() {
            @Override
            public void run() {
                list.removeAllViews();
                String query = Adhkar.flatten(q.getText().toString()).trim();
                int shown = 0;
                for (int i = 0; i < Reciters.count(); i++) {
                    final int index = i;
        Reciters.Item it = Reciters.get(i);
        String hay = Adhkar.flatten(it.name + " " + it.nameEn + " " + it.rewaya);
        if (query.length() > 0 && hay.indexOf(query) < 0) {
            continue;
        }
        shown++;
        LinearLayout row = Ui.v(c);
        Ui.pad(row, c, 2, 10, 2, 10);
        row.setClickable(true);
        row.addView(Ui.text(c, it.name, 15, Ui.INK, 600));
        row.addView(Ui.text(c, it.rewaya + (it.partial() ? " · جزئي" : "") + " · " + it.source,
                11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                App.get(c).prefs().setReciterId(Reciters.get(index).id);
                dialog.dismiss();
                a.refresh();
            }
        });
        list.addView(row);
        list.addView(Ui.divider(c));
                }
    if (shown == 0) {
        list.addView(Ui.text(c, "مفيش قارئ بالاسم ده", 13, Ui.MUTED, 400),
                Ui.margins(c, 0, 10, 0, 0));
    }
}
        };
        q.addTextChangedListener(new TextWatcher() {
@Override
public void beforeTextChanged(CharSequence s, int start, int count, int after) {
}

@Override
public void onTextChanged(CharSequence s, int start, int before, int count) {
}

@Override
public void afterTextChanged(Editable s) {
    fill.run();
}
        });
        fill.run();
        dialog.show();
    }

    // --------------------------------------------------------------- library

    public static MainActivity.Builder library(final MainActivity a) {
        return new MainActivity.Builder() {
@Override
public View build() {
    final Context c = a;
    load(c);
    final Prefs p = App.get(c).prefs();

    LinearLayout col = Ui.v(c);
    col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    Ui.pad(col, c, 0, 8, 0, 26);

    if (Reciters.count() == 0) {
        LinearLayout bad = Ui.card(c);
        bad.addView(Ui.text(c, "تعذّر تحميل جدول القرّاء", 15, Ui.RED_SOFT, 700));
        bad.addView(Ui.text(c, "ملف القرّاء مش مقروء على الجهاز.", 13, Ui.MUTED, 400),
                Ui.margins(c, 0, 6, 0, 0));
        col.addView(bad);
        return MainActivity.scroll(a, col);
    }

    final TextView storage = Ui.text(c, "", 14, Ui.INK, 700);
    final TextView runningLine = Ui.text(c, "", 12.5f, Ui.GOLD_DARK, 600);
    final LinearLayout progressBox = Ui.v(c);
    final TextView pauseBtn = Ui.button(c, "وقف التنزيل", false);
    final TextView cancelBtn = Ui.button(c, "إلغاء", false);

    LinearLayout storeCard = Ui.card(c);
    storeCard.addView(Ui.text(c, "مساحة التحميل", 12.5f, Ui.MUTED, 600));
    storeCard.addView(storage, Ui.margins(c, 0, 6, 0, 8));
    storeCard.addView(runningLine, Ui.margins(c, 0, 0, 0, 8));
    storeCard.addView(progressBox);
    LinearLayout storeBtns = Ui.h(c);
    pauseBtn.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            if (Downloads.paused) {
                Downloads.resume(c);
            } else {
                Downloads.pause(c);
            }
            a.refresh();
        }
    });
    cancelBtn.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            Downloads.cancel(c);
            a.refresh();
        }
    });
    storeBtns.addView(pauseBtn, Ui.weight(1));
    storeBtns.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
    storeBtns.addView(cancelBtn, Ui.weight(1));
    storeCard.addView(storeBtns, Ui.margins(c, 0, 6, 0, 0));

    final TextView clearAll = Ui.button(c, "امسح كل التحميلات", false);
    clearAll.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            new AlertDialog.Builder(a)
                    .setMessage("هيتمسح كل التحميلات من الموبايل. متأكد؟")
                    .setPositiveButton("امسح", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            Downloads.deleteAll(c);
                            a.refresh();
                        }
                    })
                    .setNegativeButton("رجوع", null)
                    .show();
        }
    });
    storeCard.addView(clearAll, Ui.margins(c, 0, 10, 0, 0));
    col.addView(storeCard);

    LinearLayout quality = Ui.card(c);
    quality.addView(Ui.text(c, "جودة التنزيل", 12.5f, Ui.MUTED, 600));
    final LinearLayout qRow = Ui.h(c);
    qRow.setPadding(0, Ui.dp(c, 8), 0, 0);
    final TextView q64 = Ui.chipSoft(c, "٦٤ كيلو (أصغر)", p.smallAudio() ? Ui.GOLD_DARK : Ui.MUTED);
    final TextView qFull = Ui.chipSoft(c, "جودة كاملة (أكبر)", p.smallAudio() ? Ui.MUTED : Ui.GOLD_DARK);
    q64.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            p.setSmallAudio(true);
            a.refresh();
        }
    });
    qFull.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            p.setSmallAudio(false);
            a.refresh();
        }
    });
    qRow.addView(q64);
    qRow.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
    qRow.addView(qFull);
    quality.addView(qRow);
    quality.addView(Ui.text(c, "الحجم بيتحسب قبل التنزيل، والتحميل بيكمّل في الخلفية ولو قفلت التطبيق.",
            12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 10, 0, 0));
    col.addView(quality);

    final boolean small = p.smallAudio();

    final int[] shown = new int[]{0};
    final Runnable more = new Runnable() {
        @Override
        public void run() {
            int from = shown[0];
            int to = Math.min(Reciters.count(), from + 20);
            for (int i = from; i < to; i++) {
                final int index = i;
        final Reciters.Item it = Reciters.get(i);
        int got = Downloads.downloadedCount(c, i);
        long gotBytes = Downloads.downloadedBytes(c, i);

        LinearLayout card = Ui.card(c);
        LinearLayout titleRow = Ui.h(c);
        titleRow.addView(Ui.text(c, it.name, 16, Ui.INK, 700), Ui.weight(1));
        titleRow.addView(Ui.chipSoft(c, "تحميل", Ui.GREEN));
        card.addView(titleRow);
        card.addView(Ui.text(c, it.rewaya + (it.partial() ? " · جزئي (" + Quran.arabicNumber(it.surahs.length) + " سور)" : ""),
                12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 5, 0, 0));
        card.addView(Ui.text(c, it.source + (it.credit.length() > 0 ? " · " + it.credit : ""),
                11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));

        {
            long est = Reciters.totalBytes(i, small);
            String line = Quran.arabicNumber(got) + " من " + Quran.arabicNumber(it.surahs.length)
                    + " سورة · " + Downloads.size(gotBytes);
            if (est > 0) {
                line = line + " من حوالي " + Downloads.size(est);
            }
            card.addView(Ui.text(c, line, 13, got > 0 ? Ui.GREEN : Ui.MUTED, 600),
                    Ui.margins(c, 0, 10, 0, 6));
            card.addView(Ui.bar(c, it.surahs.length == 0 ? 0 : got * 100 / it.surahs.length,
                    got == it.surahs.length && got > 0 ? Ui.GREEN : Ui.GOLD, 6),
                    Ui.margins(c, 0, 0, 0, 10));

            LinearLayout btns = Ui.h(c);
            final TextView dl = Ui.button(c, got == 0 ? "نزّل المصحف كامل" : "كمّل التنزيل", true);
            dl.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Downloads.startAll(c, index, App.get(c).prefs().smallAudio());
                    a.toast("بدأ التنزيل في الخلفية");
                    a.refresh();
                }
            });
            btns.addView(dl, Ui.weight(1));
            if (got > 0) {
                btns.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                TextView del = Ui.button(c, "امسح", false);
                del.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Downloads.deleteReciter(c, index);
                        a.refresh();
                    }
                });
                btns.addView(del);
            }
            card.addView(btns, Ui.margins(c, 0, 4, 0, 0));
        }

        LinearLayout openRow = Ui.h(c);
        openRow.setClickable(true);
        Ui.pad(openRow, c, 2, 10, 2, 2);
        openRow.addView(Ui.text(c, "سور القارئ", 13, Ui.GOLD_DARK, 600), Ui.weight(1));
        openRow.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        openRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                App.get(c).prefs().setReciterId(it.id);
                a.push(it.name, surahs(a, index));
            }
        });
        card.addView(Ui.divider(c));
        card.addView(openRow);
        col.addView(card);
            }
            shown[0] = to;
        }
    };
    more.run();

                final Runnable update = new Runnable() {
                    @Override
                    public void run() {
                        storage.setText("المحمّل على الموبايل: " + Downloads.size(Downloads.allBytes(c)));
                        progressBox.removeAllViews();
                        if (Downloads.running || Downloads.paused) {
                            String text = (Downloads.paused ? "متوقف · " : "بيتنزّل · ")
                                    + Quran.arabicNumber(Downloads.done) + " من " + Quran.arabicNumber(Downloads.total)
                                    + " · " + Downloads.size(Downloads.bytesDone);
                            if (Downloads.bytesTotal > 0) {
                                text = text + " من " + Downloads.size(Downloads.bytesTotal);
                            }
                            runningLine.setText(text);
                            int percent = Downloads.bytesTotal > 0
                                    ? (int) Math.min(100, Downloads.bytesDone * 100 / Downloads.bytesTotal)
                                    : (Downloads.total > 0 ? Downloads.done * 100 / Downloads.total : 0);
                            progressBox.addView(Ui.bar(c, percent, Ui.GOLD, 6));
                            pauseBtn.setVisibility(View.VISIBLE);
                            cancelBtn.setVisibility(View.VISIBLE);
                            pauseBtn.setText(Downloads.paused ? "كمّل التنزيل" : "وقف التنزيل");
                        } else {
                            runningLine.setText(Downloads.error != null
                                    ? "آخر تنزيل وقف: " + Downloads.error
                                    : "مفيش تنزيل شغال دلوقتي");
                            pauseBtn.setVisibility(View.GONE);
                            cancelBtn.setVisibility(View.GONE);
                        }
                    }
                };
                update.run();
                poll(col, update);

                ScrollView listScroll = MainActivity.scroll(a, col);
                listScroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
                    @Override
                    public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
                        if (shown[0] >= Reciters.count()) {
                            return;
                        }
                        View child = ((ScrollView) v).getChildAt(0);
                        if (child != null && y + v.getHeight() >= child.getHeight() - Ui.dp(c, 900)) {
                            more.run();
                        }
                    }
                });
                return listScroll;
            }
        };
    }

    // ---------------------------------------------------------------- surahs

    public static MainActivity.Builder surahs(final MainActivity a, final int reciterIndex) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                load(c);
                final Reciters.Item it = Reciters.get(reciterIndex);
                final Prefs p = App.get(c).prefs();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                final TextView status = Ui.text(c, "", 13, Ui.MUTED, 600);
                final LinearLayout progressBox = Ui.v(c);
                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, it.name, 19, Ui.INK, 700));
                head.addView(Ui.text(c, it.rewaya, 12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 0));
                head.addView(status, Ui.margins(c, 0, 10, 0, 6));
                head.addView(progressBox);
                {
                    LinearLayout btns = Ui.h(c);
                    TextView dl = Ui.button(c, "نزّل الكل", true);
                    dl.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Downloads.startAll(c, reciterIndex, App.get(c).prefs().smallAudio());
                            a.refresh();
                        }
                    });
                    btns.addView(dl, Ui.weight(1));
                    btns.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                    final TextView pause = Ui.button(c, "وقف", false);
                    pause.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (Downloads.paused) {
                                Downloads.resume(c);
                            } else {
                                Downloads.pause(c);
                            }
                            a.refresh();
                        }
                    });
                    btns.addView(pause);
                    head.addView(btns, Ui.margins(c, 0, 8, 0, 0));
                }
                col.addView(head);

                final LinearLayout list = Ui.v(c);
                for (int i = 0; i < it.surahs.length; i++) {
                    final int surah = it.surahs[i];
                    boolean got = Downloads.isDownloaded(c, it.id, surah);
                    LinearLayout card = Ui.card(c);
                    LinearLayout row = Ui.h(c);
                    LinearLayout names = Ui.v(c);
                    names.addView(Ui.text(c, "سورة " + Quran.suraName(surah), 15, Ui.INK, 600));
                    String sub = Quran.arabicNumber(surah);
                    long size = Reciters.bytes(reciterIndex, surah, p.smallAudio());
                    if (size > 0) {
                        sub = sub + " · " + Downloads.size(size);
                    }
                    if (got) {
                        sub = sub + " · متاحة أوفلاين";
                    }
                    names.addView(Ui.text(c, sub, 12, got ? Ui.GREEN : Ui.MUTED, 400),
                            Ui.margins(c, 0, 4, 0, 0));
                    row.addView(names, Ui.weight(1));

                    TextView play = Ui.chipSoft(c, "شغّل", Ui.GOLD_DARK);
                    play.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).prefs().setReciterId(it.id);
                            a.push("سورة " + Quran.suraName(surah), screen(a, surah));
                        }
                    });
                    row.addView(play);

                    {
                        row.addView(Ui.text(c, "  ", 6, Ui.MUTED, 400));
                        TextView act = Ui.chipSoft(c, got ? "مسح" : "نزّل", got ? Ui.MUTED : Ui.GREEN);
                        act.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (Downloads.isDownloaded(c, it.id, surah)) {
                                    Downloads.deleteSurah(c, it.id, surah);
                                } else {
                                    Downloads.startSurahs(c, reciterIndex, new int[]{surah},
                                            App.get(c).prefs().smallAudio());
                                }
                                a.refresh();
                            }
                        });
                        row.addView(act);
                    }
                    card.addView(row);
                    list.addView(card);
                }
                col.addView(list);

                final Runnable update = new Runnable() {
                    @Override
                    public void run() {
                        int got = Downloads.downloadedCount(c, reciterIndex);
                        status.setText(Quran.arabicNumber(got) + " من " + Quran.arabicNumber(it.surahs.length)
                                + " سورة متاحة أوفلاين · " + Downloads.size(Downloads.downloadedBytes(c, reciterIndex)));
                        progressBox.removeAllViews();
                        if ((Downloads.running || Downloads.paused) && it.id.equals(Downloads.activeId)) {
                            int percent = Downloads.bytesTotal > 0
                                    ? (int) Math.min(100, Downloads.bytesDone * 100 / Downloads.bytesTotal)
                                    : 0;
                            progressBox.addView(Ui.bar(c, percent, Ui.GOLD, 6));
                        }
                    }
                };
                update.run();
                poll(col, update);

                return MainActivity.scroll(a, col);
            }
        };
    }
}
