package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * تاب الإعدادات: مرتّب على أقسام — المظهر، الصلاة والهجري، الإشعارات، القرآن،
 * المنبهات، البيانات، وعن التطبيق.
 */
public final class ScreensExtra {

    public static final String SHARE_URL = "https://atharfragrances.github.io/yawmi/";

    private ScreensExtra() {
    }

    private static String time(int minutes) {
        int h = Math.max(0, Math.min(23, minutes / 60));
        int m = Math.max(0, Math.min(59, minutes % 60));
        return Quran.arabicNumber(h) + ":" + (m < 10 ? "٠" + Quran.arabicNumber(m) : Quran.arabicNumber(m));
    }

    private static String ar(int n) {
        return Quran.arabicNumber(n);
    }

    private static LinearLayout card(Context c, String title, String sub) {
        LinearLayout card = Ui.card(c);
        card.addView(Ui.text(c, title, 12.5f, Ui.MUTED, 600));
        if (sub != null && sub.length() > 0) {
            card.addView(Ui.text(c, sub, 12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 8));
        }
        return card;
    }

    private static LinearLayout toggleRow(final Context c, final MainActivity a, String label,
                                          boolean on, final Runnable action) {
        LinearLayout row = Ui.h(c);
        row.setClickable(true);
        Ui.pad(row, c, 2, 11, 2, 11);
        row.addView(Ui.text(c, label, 14.5f, Ui.INK, 600), Ui.weight(1));
        row.addView(Ui.chipSoft(c, on ? "مفعّل" : "مقفول", on ? Ui.GREEN : Ui.MUTED));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
                a.refresh();
            }
        });
        return row;
    }

    private static LinearLayout linkRow(final Context c, String label, String sub, final Runnable action) {
        LinearLayout row = Ui.h(c);
        row.setClickable(true);
        Ui.pad(row, c, 2, 11, 2, 11);
        LinearLayout txt = Ui.v(c);
        txt.addView(Ui.text(c, label, 14.5f, Ui.INK, 600));
        if (sub != null && sub.length() > 0) {
            txt.addView(Ui.text(c, sub, 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
        }
        row.addView(txt, Ui.weight(1));
        row.addView(Ui.text(c, "‹", 16, Ui.GOLD, 600));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return row;
    }

    private static TextView chip(Context c, String label, boolean active) {
        TextView chip = Ui.chipSoft(c, label, active ? 0xFFFFFDF8 : Ui.INK);
        chip.setBackground(Ui.shape(active ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
        return chip;
    }

    public static MainActivity.Builder settings(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "الإعدادات", 23, Ui.INK, 700));
                head.addView(Ui.text(c, "كل حاجة في مكانها: الشكل، الصلاة، الإشعارات، القرآن، والبيانات.",
                        13, Ui.MUTED, 400), Ui.margins(c, 0, 5, 0, 0));
                col.addView(head);

                // ------------------------------------------------ المظهر
                LinearLayout look = card(c, "المظهر", "");
                look.addView(toggleRow(c, a, "الوضع الداكن", p.darkMode(), new Runnable() {
                    @Override
                    public void run() {
                        p.setDarkMode(!p.darkMode());
                    }
                }));
                look.addView(Ui.divider(c));
                LinearLayout fontRow = Ui.h(c);
                Ui.pad(fontRow, c, 2, 6, 2, 6);
                fontRow.addView(Ui.text(c, "حجم الخط", 14.5f, Ui.INK, 600), Ui.weight(1));
                int[] scales = {100, 115, 130};
                String[] labels = {"عادي", "كبير", "أكبر"};
                for (int i = 0; i < scales.length; i++) {
                    final int value = scales[i];
                    TextView chip = chip(c, labels[i], p.fontScale() == value);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setFontScale(value);
                            Ui.apply(c);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                    fontRow.addView(chip, lp);
                }
                look.addView(fontRow);
                look.addView(Ui.text(c, "التطبيق عربي بالكامل (RTL) — مفيش لغة تانية عشان المصحف والأذكار يفضلوا زي ما هم.",
                        11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 0));
                col.addView(look);

                // ------------------------------------------------ الصلاة والهجري
                LinearLayout prayerCard = card(c, "الصلاة والتاريخ الهجري", "");
                LinearLayout methodRow = Ui.h(c);
                Ui.pad(methodRow, c, 2, 6, 2, 6);
                methodRow.addView(Ui.text(c, "طريقة الحساب", 14.5f, Ui.INK, 600), Ui.weight(1));
                methodRow.addView(Ui.chipSoft(c, PrayerCalc.METHOD_NAMES[
                        Math.max(0, Math.min(PrayerCalc.METHOD_NAMES.length - 1, p.method()))], Ui.GOLD_DARK));
                methodRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        new AlertDialog.Builder(a).setTitle("طريقة الحساب")
                                .setItems(PrayerCalc.METHOD_NAMES, new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface d, int which) {
                                        p.setMethod(which);
                                        Alarms.reschedule(c);
                                        a.refresh();
                                    }
                                }).show();
                    }
                });
                prayerCard.addView(methodRow);
                prayerCard.addView(Ui.divider(c));

                LinearLayout madhabRow = Ui.h(c);
                Ui.pad(madhabRow, c, 2, 6, 2, 6);
                madhabRow.addView(Ui.text(c, "مذهب العصر", 14.5f, Ui.INK, 600), Ui.weight(1));
                TextView shafi = chip(c, "شافعي", !p.hanafi());
                shafi.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setHanafi(false);
                        Alarms.reschedule(c);
                        a.refresh();
                    }
                });
                TextView hanafi = chip(c, "حنفي", p.hanafi());
                hanafi.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setHanafi(true);
                        Alarms.reschedule(c);
                        a.refresh();
                    }
                });
                LinearLayout.LayoutParams mlp = Ui.wrap();
                mlp.setMargins(0, 0, Ui.dp(c, 6), 0);
                madhabRow.addView(shafi, mlp);
                madhabRow.addView(hanafi);
                prayerCard.addView(madhabRow);
                prayerCard.addView(Ui.divider(c));

                LinearLayout hijriRow = Ui.h(c);
                Ui.pad(hijriRow, c, 2, 6, 2, 6);
                LinearLayout hijriText = Ui.v(c);
                hijriText.addView(Ui.text(c, "تصحيح التاريخ الهجري", 14.5f, Ui.INK, 600));
                hijriText.addView(Ui.text(c, "التاريخ النهاردة: " + Days.hijriText(Days.today())
                        + (p.hijriOffset() == 0 ? "" : " (" + (p.hijriOffset() > 0 ? "+" : "") + ar(p.hijriOffset()) + " يوم)"),
                        11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
                hijriRow.addView(hijriText, Ui.weight(1));
                TextView minus = Ui.chipSoft(c, "−", Ui.GOLD_DARK);
                TextView plus = Ui.chipSoft(c, "+", Ui.GOLD_DARK);
                minus.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setHijriOffset(p.hijriOffset() - 1);
                        Ui.apply(c);
                        a.refresh();
                    }
                });
                plus.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setHijriOffset(p.hijriOffset() + 1);
                        Ui.apply(c);
                        a.refresh();
                    }
                });
                hijriRow.addView(minus);
                LinearLayout.LayoutParams hlp = Ui.wrap();
                hlp.setMargins(Ui.dp(c, 6), 0, 0, 0);
                hijriRow.addView(plus, hlp);
                prayerCard.addView(hijriRow);
                prayerCard.addView(Ui.divider(c));

                prayerCard.addView(linkRow(c, "المكان والتعديلات الدقيقة", p.city() + " · تعديل كل صلاة بالدقايق",
                        new Runnable() {
                            @Override
                            public void run() {
                                a.push("المواقيت والإعدادات", ScreensPrayer.settings(a));
                            }
                        }));
                col.addView(prayerCard);

                // ------------------------------------------------ الإشعارات
                LinearLayout notif = card(c, "الإشعارات", "");
                for (int i = 0; i < 5; i++) {
                    final int prayer = i;
                    notif.addView(toggleRow(c, a, "أذان " + PrayerCalc.LOG_NAMES[i], p.notifyFor(i),
                            new Runnable() {
                                @Override
                                public void run() {
                                    p.setNotifyFor(prayer, !p.notifyFor(prayer));
                                    Alarms.reschedule(c);
                                }
                            }));
                    if (i < 4) {
                        notif.addView(Ui.divider(c));
                    }
                }
                notif.addView(Ui.divider(c));
                notif.addView(toggleRow(c, a, "تذكير أذكار الصباح والمساء", p.adhkarReminders(), new Runnable() {
                    @Override
                    public void run() {
                        p.setAdhkarReminders(!p.adhkarReminders());
                        Alarms.reschedule(c);
                    }
                }));
                if (p.adhkarReminders()) {
                    notif.addView(Ui.divider(c));
                    notif.addView(timeRow(c, a, "تذكير الصباح", p.adhkarMorning(), true));
                    notif.addView(Ui.divider(c));
                    notif.addView(timeRow(c, a, "تذكير المساء", p.adhkarEvening(), false));
                }
                col.addView(notif);

                // ------------------------------------------------ القرآن
                LinearLayout quran = card(c, "القرآن", "");
                LinearLayout goalRow = Ui.h(c);
                Ui.pad(goalRow, c, 2, 6, 2, 6);
                goalRow.addView(Ui.text(c, "هدف الورد اليومي", 14.5f, Ui.INK, 600), Ui.weight(1));
                int[] goals = {1, 2, 4, 8};
                for (int i = 0; i < goals.length; i++) {
                    final int value = goals[i];
                    TextView chip = chip(c, ar(value) + " صفحة", p.quranGoal() == value);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setQuranGoal(value);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                    goalRow.addView(chip, lp);
                }
                quran.addView(goalRow);
                quran.addView(Ui.divider(c));
                quran.addView(toggleRow(c, a, "تلوين التجويد في صفحة النص", p.tajweed(), new Runnable() {
                    @Override
                    public void run() {
                        p.setTajweed(!p.tajweed());
                    }
                }));
                quran.addView(Ui.divider(c));
                quran.addView(linkRow(c, "قارئ التشغيل آية آية",
                        VersePlayer.reciter(p.verseReciter()).name, new Runnable() {
                            @Override
                            public void run() {
                                ScreensText.showReciter(a, new Runnable() {
                                    @Override
                                    public void run() {
                                        a.refresh();
                                    }
                                });
                            }
                        }));
                quran.addView(Ui.divider(c));
                quran.addView(linkRow(c, "قواعد التجويد وألوانها", "١٧ قاعدة بشرح عربي", new Runnable() {
                    @Override
                    public void run() {
                        a.push("قواعد التجويد", new MainActivity.Builder() {
                            @Override
                            public View build() {
                                return ScreensText.guide(a);
                            }
                        });
                    }
                }));
                quran.addView(Ui.divider(c));
                quran.addView(linkRow(c, "التلاوة والتحميل", "قرّاء السور كاملة وتحميل أوفلاين", new Runnable() {
                    @Override
                    public void run() {
                        a.push("القرّاء والتحميل", ScreensAudio.library(a));
                    }
                }));
                col.addView(quran);

                // ------------------------------------------------ المنبهات
                LinearLayout alarms = card(c, "المنبهات والإيقاظ", "");
                alarms.addView(linkRow(c, "المنبه والإيقاظ", "التحديات، الصوت، الإقامة", new Runnable() {
                    @Override
                    public void run() {
                        a.push("المنبه والإيقاظ", ScreensAlarm.settings(a));
                    }
                }));
                alarms.addView(Ui.divider(c));
                alarms.addView(photoChallenge(c, a));
                col.addView(alarms);

                // ------------------------------------------------ البيانات
                LinearLayout data = card(c, "البيانات", "كل حاجة محفوظة على الموبايل");
                data.addView(linkRow(c, "نسخة احتياطية", "ملف واحد فيه كل سجلاتك", new Runnable() {
                    @Override
                    public void run() {
                        Backup.startExport(a);
                    }
                }));
                data.addView(Ui.divider(c));
                data.addView(linkRow(c, "استرجاع نسخة", "بيضيف السجلات من ملف", new Runnable() {
                    @Override
                    public void run() {
                        Backup.startImport(a);
                    }
                }));
                data.addView(Ui.divider(c));
                data.addView(linkRow(c, "تصدير المواقيت لتقويم جوجل", "ملف ICS", new Runnable() {
                    @Override
                    public void run() {
                        Backup.startIcs(a);
                    }
                }));
                col.addView(data);

                // ------------------------------------------------ عن التطبيق
                LinearLayout about = card(c, "عن التطبيق", "");
                about.addView(Ui.text(c, "يومي · إصدار " + ar(44), 15, Ui.INK, 700));
                about.addView(Ui.text(c, "نص المصحف: مشروع تنزيل القرآن (Tanzil) · صفحات المصاحف: الموسوعة القرآنية quranpedia.net · "
                        + "التجويد: Quran Tajweed Engine (MIT) · المعاني والإعراب: الموسوعة القرآنية · الصرف: Quranic Arabic Corpus · "
                        + "الأذكار: حصن المسلم (IslamHouse) · التلاوات: mp3quran و everyayah.com · التفاسير: quran.com",
                        11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 10));
                TextView shareBtn = Ui.button(c, "شارك التطبيق", false);
                shareBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        share(c);
                    }
                });
                about.addView(shareBtn);
                col.addView(about);

                return MainActivity.scroll(a, col);
            }
        };
    }

    private static View photoChallenge(final Context c, final MainActivity a) {
        LinearLayout box = Ui.v(c);
        box.addView(Ui.text(c, "تحدي الصورة", 14.5f, Ui.INK, 600));
        box.addView(Ui.text(c, "صوّر حاجة معيّنة وقت الإعداد، والمنبه مش هيقف غير لما تصوّرها تاني وهو شبهها.",
                12, Ui.MUTED, 400), Ui.margins(c, 0, 5, 0, 8));

        boolean hasCamera = Photo.hasCamera(c);
        boolean hasRef = Photo.hasReference(c);
        box.addView(Ui.text(c, hasCamera ? (hasRef ? "المرجع متسجل ✓" : "لسه مفيش صورة مرجعية")
                        : "الجهاز مفيش فيه كاميرا متاحة",
                13, hasRef ? Ui.GREEN : Ui.MUTED, 700), Ui.margins(c, 0, 0, 0, 8));
        if (hasCamera) {
            final TextView shoot = Ui.button(c, hasRef ? "بدّل الصورة المرجعية" : "صوّر الصورة المرجعية", !hasRef);
            shoot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (android.os.Build.VERSION.SDK_INT >= 23
                            && c.checkSelfPermission(android.Manifest.permission.CAMERA)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        a.requestPermissions(new String[]{android.Manifest.permission.CAMERA},
                                MainActivity.REQ_CAMERA);
                        return;
                    }
                    a.startPhotoReference();
                }
            });
            box.addView(shoot);
        }
        box.addView(Ui.text(c, "لو مفيش كاميرا أو الإذن مرفوض، التطبيق بيستخدم تحدي كتابة أطول بدل الصورة.",
                11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 0));
        return box;
    }

    private static View timeRow(final Context c, final MainActivity a, String label, final int minutes,
                                final boolean morning) {
        final Prefs p = App.get(c).prefs();
        LinearLayout row = Ui.h(c);
        Ui.pad(row, c, 2, 10, 2, 10);
        row.setClickable(true);
        row.addView(Ui.text(c, label, 14.5f, Ui.INK, 600), Ui.weight(1));
        row.addView(Ui.text(c, time(minutes), 14, Ui.GOLD_DARK, 700));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new TimePickerDialog(c, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(android.widget.TimePicker view, int hour, int minute) {
                        if (morning) {
                            p.setAdhkarMorning(hour * 60 + minute);
                        } else {
                            p.setAdhkarEvening(hour * 60 + minute);
                        }
                        Alarms.reschedule(c);
                        a.refresh();
                    }
                }, minutes / 60, minutes % 60, true).show();
            }
        });
        return row;
    }

    public static void share(Context c) {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(android.content.Intent.EXTRA_TEXT,
                    "يومي: مواقيت الصلاة والأذان وورد القرآن والأذكار في تطبيق واحد.\n" + SHARE_URL);
            c.startActivity(android.content.Intent.createChooser(i, "شارك يومي"));
        } catch (Exception ignored) {
        }
    }

    static void info(Context c, String title, String body) {
        new AlertDialog.Builder(c)
                .setTitle(title)
                .setMessage(body)
                .setPositiveButton("تمام", null)
                .show();
    }
}
