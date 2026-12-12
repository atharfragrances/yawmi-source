package com.atharfragrances.yawmi;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;
import android.os.Build;

/** Alarm and wake up settings: challenges, sounds, extra reminders. */
public final class ScreensAlarm {

    private ScreensAlarm() {
    }

    private static View row(Context c, String label, String value) {
        LinearLayout row = Ui.h(c);
        Ui.pad(row, c, 2, 9, 2, 9);
        row.addView(Ui.text(c, label, 14.5f, Ui.INK, 600), Ui.weight(1));
        row.addView(Ui.text(c, value, 13, Ui.GOLD_DARK, 700));
        return row;
    }

    private static TextView chip(Context c, String label, boolean active) {
        TextView chip = Ui.chipSoft(c, label, active ? 0xFFFFFDF8 : Ui.INK);
        chip.setBackground(Ui.shape(active ? Ui.GOLD : Ui.GOLD_SOFT, 999, c));
        return chip;
    }


    // ---------------------------------------------------------------- الإقامة والفجر

    /** حالة الإقامة: {فهرس الصلاة, وقت الأذان, وقت الإقامة, الحالة} — ١ = بين الأذان والإقامة. */
    static int[] iqamaState(Prefs p) {
        int[] times = Times.today(p);
        int now = Days.minutesNow();
        for (int i = 0; i < 5; i++) {
            int ti = PrayerCalc.LOG[i];
            int adhan = times[ti];
            int iqama = adhan + p.iqama(i);
            if (p.iqama(i) > 0 && now >= adhan && now < iqama) {
                return new int[]{i, adhan, iqama, 1};
            }
        }
        int[] next = PrayerCalc.next(times, now);
        int logical = PrayerCalc.logIndex(next[0]);
        if (logical < 0 || logical > 4) {
            logical = 0;
        }
        int adhan = times[PrayerCalc.LOG[logical]];
        return new int[]{logical, adhan, adhan + p.iqama(logical), 0};
    }

    static String iqamaLine(Prefs p) {
        int[] st = iqamaState(p);
        int minutes = p.iqama(st[0]);
        if (minutes <= 0) {
            return "الإقامة مقفولة";
        }
        if (st[3] == 1) {
            return "الإقامة بعد " + Quran.arabicNumber(Math.max(1, st[2] - Days.minutesNow())) + " دقيقة";
        }
        return "إقامة " + PrayerCalc.LOG_NAMES[st[0]] + " " + PrayerCalc.format(st[2]);
    }

    /** بطاقة «فجر»: أقرب منبه وعدّاد الإقامة. */
    private static View fajrHero(final MainActivity a) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();

        LinearLayout hero = Ui.v(c);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF241E33, 0xFF4A3A45, 0xFF8A6A3A, 0xFFC9A24E});
        bg.setCornerRadius(Ui.dp(c, 22));
        hero.setBackground(bg);
        Ui.pad(hero, c, 18, 16, 18, 16);
        hero.setLayoutParams(Ui.margins(c, 14, 6, 14, 6));

        LinearLayout top = Ui.h(c);
        top.addView(Ui.text(c, "فَجْر", 15, 0xFFFFF3D6, 700), Ui.weight(1));
        top.addView(Ui.text(c, Days.hijriText(Days.today()), 11.5f, 0xFFE7D8B4, 600));
        hero.addView(top);

        java.util.List<Alarm.Item> items = Alarm.load(p);
        long now = System.currentTimeMillis();
        Alarm.Item nearest = null;
        long nearestAt = 0;
        for (int i = 0; i < items.size(); i++) {
            Alarm.Item it = items.get(i);
            long at = Alarm.nextAt(it, now);
            if (at > 0 && (nearestAt == 0 || at < nearestAt)) {
                nearestAt = at;
                nearest = it;
            }
        }

        final TextView alarmTime = Ui.text(c, nearest == null ? "مفيش منبه مفعّل"
                        : PrayerCalc.format(nearest.minute), 34, 0xFFFFFDF8, 700);
        hero.addView(alarmTime, Ui.margins(c, 0, 10, 0, 0));
        hero.addView(Ui.text(c, nearest == null ? "دوس «+ منبه جديد» تحت واعمل واحد"
                        : "المنبه الجاي · " + nearest.daysText(),
                12, 0xFFE7D8B4, 600), Ui.margins(c, 0, 2, 0, 12));

        final TextView countdown = Ui.text(c, "", 14, 0xFFFFF3D6, 700);
        hero.addView(countdown, Ui.margins(c, 0, 0, 0, 10));

        LinearLayout iqamaRow = Ui.h(c);
        iqamaRow.setBackground(Ui.shape(0x33000000, 999, c));
        Ui.pad(iqamaRow, c, 12, 8, 12, 8);
        final TextView iqama = Ui.text(c, iqamaLine(p), 13.5f, 0xFFFFFDF8, 700);
        iqamaRow.addView(iqama, Ui.weight(1));
        iqamaRow.addView(Ui.text(c, "‹", 14, 0xFFFFF3D6, 600));
        hero.addView(iqamaRow);

        final long at = nearestAt;
        final int alarmMinute = nearest == null ? -1 : nearest.minute;
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                long left = at - System.currentTimeMillis();
                if (at > 0 && left > 0) {
                    long totalMinutes = left / 60000L;
                    long h = totalMinutes / 60;
                    long m = totalMinutes % 60;
                    long s = (left / 1000L) % 60;
                    String text = "باقي ";
                    if (h > 0) {
                        text = text + Quran.arabicNumber((int) h) + " ساعة و";
                    }
                    text = text + Quran.arabicNumber((int) m) + " دقيقة و" + Quran.arabicNumber((int) s) + " ثانية";
                    countdown.setText(text);
                } else if (alarmMinute >= 0) {
                    countdown.setText("المنبه رنّ — صح النوم");
                } else {
                    countdown.setText("");
                }
                iqama.setText(iqamaLine(p));
                handler.postDelayed(this, 1000);
            }
        };
        hero.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                handler.removeCallbacks(tick);
                handler.post(tick);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                handler.removeCallbacks(tick);
            }
        });
        return hero;
    }

    /** إعداد دقايق الإقامة لكل صلاة. */
    private static View iqamaCard(final MainActivity a) {
        final Context c = a;
        final Prefs p = App.get(c).prefs();
        LinearLayout card = Ui.card(c);
        card.addView(Ui.text(c, "الإقامة", 12.5f, Ui.MUTED, 600));
        card.addView(Ui.text(c, "بعد الأذان بكام دقيقة تقام الصلاة؟ بيظهر عدّاد الإقامة في بطاقة فجر فوق.",
                12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 8));
        int[] options = {0, 5, 10, 15, 20, 25, 30};
        for (int i = 0; i < 5; i++) {
            final int prayer = i;
            LinearLayout row = Ui.h(c);
            Ui.pad(row, c, 2, 8, 2, 8);
            row.addView(Ui.text(c, PrayerCalc.LOG_NAMES[i], 14, Ui.INK, 600), Ui.weight(1));
            android.widget.HorizontalScrollView scroller = new android.widget.HorizontalScrollView(c);
            scroller.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = Ui.h(c);
            for (int k = 0; k < options.length; k++) {
                final int value = options[k];
                TextView chip = chip(c, value == 0 ? "مقفول" : Quran.arabicNumber(value),
                        p.iqama(prayer) == value);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setIqama(prayer, value);
                        a.refresh();
                    }
                });
                LinearLayout.LayoutParams lp = Ui.wrap();
                lp.setMargins(0, 0, Ui.dp(c, 4), 0);
                chips.addView(chip, lp);
            }
            scroller.addView(chips);
            row.addView(scroller, Ui.weight(1));
            card.addView(row);
            if (i < 4) {
                card.addView(Ui.divider(c));
            }
        }
        return card;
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

                col.addView(fajrHero(a));
                col.addView(iqamaCard(a));

                // alarms: a list, each one independent
                LinearLayout alarmsCard = Ui.card(c);
                LinearLayout alarmsHead = Ui.h(c);
                alarmsHead.addView(Ui.text(c, "المنبهات", 12.5f, Ui.MUTED, 600), Ui.weight(1));
                int onCount = Alarm.enabledCount(p);
                alarmsHead.addView(Ui.chipSoft(c, onCount + " مفعّل", onCount > 0 ? Ui.GREEN : Ui.MUTED));
                alarmsCard.addView(alarmsHead);

                java.util.List<Alarm.Item> alarms = Alarm.load(p);
                if (alarms.isEmpty()) {
                    alarmsCard.addView(Ui.text(c, "مفيش منبهات لسه. دوس «+ منبه جديد» واعمل واحد.",
                            13, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 4));
                }
                for (int i = 0; i < alarms.size(); i++) {
                    final Alarm.Item item = alarms.get(i);
                    LinearLayout row = Ui.h(c);
                    row.setClickable(true);
                    Ui.pad(row, c, 2, 11, 2, 11);
                    LinearLayout txt = Ui.v(c);
                    txt.addView(Ui.text(c, PrayerCalc.format(item.minute), 25, item.enabled ? Ui.INK : Ui.MUTED, 700));
                    txt.addView(Ui.text(c, item.daysText() + " · " + item.challengeName(), 12, Ui.MUTED, 600),
                            Ui.margins(c, 0, 2, 0, 0));
                    row.addView(txt, Ui.weight(1));
                    final TextView sw = chip(c, item.enabled ? "مفعّل" : "مقفول", item.enabled);
                    sw.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            item.enabled = !item.enabled;
                            Alarm.update(p, item);
                            Alarm.schedule(a);
                            a.refresh();
                        }
                    });
                    row.addView(sw);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            a.push("تعديل منبه", alarmEditor(a, item.id));
                        }
                    });
                    alarmsCard.addView(row);
                    if (i < alarms.size() - 1) {
                        alarmsCard.addView(Ui.divider(c));
                    }
                }

                TextView addAlarm = Ui.button(c, "+ منبه جديد", true);
                addAlarm.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("منبه جديد", alarmEditor(a, 0));
                    }
                });
                alarmsCard.addView(addAlarm, Ui.margins(c, 0, 12, 0, 0));

                if (onCount > 0) {
                    java.util.List<String[]> alarmIssues = Alarm.issues(c);
                    for (int i = 0; i < alarmIssues.size(); i++) {
                        final String key = alarmIssues.get(i)[1];
                        LinearLayout r = Ui.h(c);
                        r.setClickable(true);
                        Ui.pad(r, c, 2, 9, 2, 9);
                        r.addView(Ui.text(c, alarmIssues.get(i)[0], 12.5f, Ui.RED_SOFT, 600), Ui.weight(1));
                        LinearLayout.LayoutParams fixLp = Ui.wrap();
                        fixLp.setMargins(Ui.dp(c, 10), 0, 0, 0);
                        r.addView(Ui.text(c, "اضبط", 13, Ui.GOLD, 700), fixLp);
                        r.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Alarm.fix(a, key);
                            }
                        });
                        alarmsCard.addView(r);
                        alarmsCard.addView(Ui.divider(c));
                    }
                }
                col.addView(alarmsCard);

                // mode
                LinearLayout mode = Ui.card(c);
                mode.addView(Ui.text(c, "طريقة الإيقاظ", 12.5f, Ui.MUTED, 600));
                LinearLayout modeRow = Ui.h(c);
                TextView challenge = chip(c, "تحدي", p.challengeMode());
                challenge.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setChallengeMode(true);
                        a.refresh();
                    }
                });
                TextView hold = chip(c, "فضل دايس ٥ ثواني", !p.challengeMode());
                hold.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setChallengeMode(false);
                        a.refresh();
                    }
                });
                LinearLayout.LayoutParams modeLp = Ui.wrap();
                modeLp.setMargins(0, 0, Ui.dp(c, 8), 0);
                modeRow.addView(challenge, modeLp);
                modeRow.addView(hold);
                mode.addView(modeRow, Ui.margins(c, 0, 10, 0, 6));
                mode.addView(Ui.text(c, "التحدي بيخليك تصحى فعلاً؛ «فضل دايس» أسهل وانت نص نايم.", 12.5f, Ui.MUTED, 400));
                col.addView(mode);

                // difficulty
                LinearLayout diff = Ui.card(c);
                diff.addView(Ui.text(c, "الصعوبة", 12.5f, Ui.MUTED, 600));
                LinearLayout diffRow = Ui.h(c);
                String[] levels = {"سهل", "متوسط", "صعب"};
                for (int i = 0; i < 3; i++) {
                    final int level = i;
                    TextView chip = chip(c, levels[i], p.difficulty() == i);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setDifficulty(level);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 8), 0);
                    diffRow.addView(chip, lp);
                }
                diff.addView(diffRow, Ui.margins(c, 0, 10, 0, 0));
                col.addView(diff);

                // challenges
                LinearLayout ch = Ui.card(c);
                ch.addView(Ui.text(c, "التحديات", 12.5f, Ui.MUTED, 600));
                ch.addView(Ui.text(c, "اختار تحدي أو أكتر — هيتعملوا ورا بعض.", 12.5f, Ui.MUTED, 400),
                        Ui.margins(c, 0, 4, 0, 8));
                java.util.List<Integer> selected = p.challenges();
                for (int i = 0; i < Challenges.NAMES.length; i++) {
                    final int type = i;
                    boolean on = selected.contains(type);
                    LinearLayout r = Ui.h(c);
                    r.setClickable(true);
                    Ui.pad(r, c, 2, 9, 2, 9);
                    r.addView(Ui.text(c, Challenges.NAMES[i], 14.5f, on ? Ui.GOLD : Ui.INK, on ? 700 : 500), Ui.weight(1));
                    r.addView(Ui.text(c, on ? "✓" : "", 15, Ui.GOLD, 700));
                    r.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            java.util.List<Integer> list = p.challenges();
                            if (list.contains(type)) {
                                if (list.size() == 1) {
                                    return;
                                }
                                list.remove(Integer.valueOf(type));
                            } else {
                                list.add(type);
                            }
                            StringBuilder sb = new StringBuilder();
                            for (int k = 0; k < list.size(); k++) {
                                if (k > 0) {
                                    sb.append(',');
                                }
                                sb.append(list.get(k));
                            }
                            p.setChallenges(sb.toString());
                            a.refresh();
                        }
                    });
                    ch.addView(r);
                    if (i < Challenges.NAMES.length - 1) {
                        ch.addView(Ui.divider(c));
                    }
                }
                col.addView(ch);

                // confirmation
                LinearLayout conf = Ui.card(c);
                conf.addView(Ui.text(c, "تأكيد الاستيقاظ", 12.5f, Ui.MUTED, 600));
                conf.addView(Ui.text(c, "لو ما أكدتش إنك قمت، المنبه يرجع يرن.", 12.5f, Ui.MUTED, 400),
                        Ui.margins(c, 0, 4, 0, 10));
                LinearLayout confRow = Ui.h(c);
                int[] options = {0, 5, 10, 15};
                String[] labels = {"مقفول", "٥ دقايق", "١٠ دقايق", "١٥ دقيقة"};
                for (int i = 0; i < options.length; i++) {
                    final int minutes = options[i];
                    TextView chip = chip(c, labels[i], p.confirmMinutes() == minutes);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setConfirmMinutes(minutes);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                    confRow.addView(chip, lp);
                }
                conf.addView(confRow);
                col.addView(conf);

                // sound
                LinearLayout sound = Ui.card(c);
                sound.addView(Ui.text(c, "الصوت والاهتزاز", 12.5f, Ui.MUTED, 600));
                LinearLayout gradualRow = Ui.h(c);
                gradualRow.setClickable(true);
                Ui.pad(gradualRow, c, 2, 10, 2, 10);
                gradualRow.addView(Ui.text(c, "صوت تدريجي (يبدأ هادي ويعلى)", 14, Ui.INK, 600), Ui.weight(1));
                gradualRow.addView(Ui.chipSoft(c, p.gradual() ? "مفعّل" : "مقفول", p.gradual() ? Ui.GREEN : Ui.MUTED));
                gradualRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setGradual(!p.gradual());
                        a.refresh();
                    }
                });
                sound.addView(gradualRow);
                sound.addView(Ui.divider(c));
                LinearLayout vibrateRow = Ui.h(c);
                vibrateRow.setClickable(true);
                Ui.pad(vibrateRow, c, 2, 10, 2, 10);
                vibrateRow.addView(Ui.text(c, "اهتزاز مع المنبه", 14, Ui.INK, 600), Ui.weight(1));
                vibrateRow.addView(Ui.chipSoft(c, p.vibrate() ? "مفعّل" : "مقفول", p.vibrate() ? Ui.GREEN : Ui.MUTED));
                vibrateRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setVibrate(!p.vibrate());
                        a.refresh();
                    }
                });
                sound.addView(vibrateRow);
                col.addView(sound);

                // per prayer sounds
                LinearLayout sounds = Ui.card(c);
                sounds.addView(Ui.text(c, "صوت كل صلاة", 12.5f, Ui.MUTED, 600));
                sounds.addView(Ui.text(c, "اضغط لتغيير الصوت.", 12.5f, Ui.MUTED, 400), Ui.margins(c, 0, 4, 0, 8));
                for (int i = 0; i < 5; i++) {
                    final int logical = i;
                    LinearLayout r = Ui.h(c);
                    r.setClickable(true);
                    Ui.pad(r, c, 2, 9, 2, 9);
                    r.addView(Ui.text(c, PrayerCalc.LOG_NAMES[i], 14.5f, Ui.INK, 600), Ui.weight(1));
                    r.addView(Ui.chipSoft(c, Notifier.soundTitle(p.soundFor(i)), Ui.GOLD_DARK));
                    r.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setSoundFor(logical, (p.soundFor(logical) + 1) % 4);
                            a.refresh();
                        }
                    });
                    sounds.addView(r);
                    if (i < 4) {
                        sounds.addView(Ui.divider(c));
                    }
                }
                col.addView(sounds);

                // extra reminders
                LinearLayout extra = Ui.card(c);
                extra.addView(Ui.text(c, "تنبيهات إضافية", 12.5f, Ui.MUTED, 600));
                extra.addView(Ui.text(c, "تنبيه قبل كل صلاة", 14, Ui.INK, 600), Ui.margins(c, 0, 10, 0, 8));
                LinearLayout preRow = Ui.h(c);
                int[] preOptions = {0, 5, 10, 15, 30};
                String[] preLabels = {"مقفول", "٥ د", "١٠ د", "١٥ د", "٣٠ د"};
                for (int i = 0; i < preOptions.length; i++) {
                    final int minutes = preOptions[i];
                    TextView chip = chip(c, preLabels[i], p.preAlarmMinutes() == minutes);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setPreAlarmMinutes(minutes);
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                    preRow.addView(chip, lp);
                }
                extra.addView(preRow);

                extra.addView(Ui.text(c, "تنبيه بعد الصلاة (أذكار)", 14, Ui.INK, 600), Ui.margins(c, 0, 14, 0, 8));
                LinearLayout postRow = Ui.h(c);
                int[] postOptions = {0, 5, 10};
                String[] postLabels = {"مقفول", "٥ د", "١٠ د"};
                for (int i = 0; i < postOptions.length; i++) {
                    final int minutes = postOptions[i];
                    TextView chip = chip(c, postLabels[i], p.postAlarmMinutes() == minutes);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            p.setPostAlarmMinutes(minutes);
                            Alarms.reschedule(a);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                    postRow.addView(chip, lp);
                }
                extra.addView(postRow);

                extra.addView(Ui.divider(c));
                LinearLayout suhoorRow = Ui.h(c);
                suhoorRow.setClickable(true);
                Ui.pad(suhoorRow, c, 2, 10, 2, 10);
                suhoorRow.addView(Ui.text(c, "منبه السحور في رمضان", 14, Ui.INK, 600), Ui.weight(1));
                suhoorRow.addView(Ui.chipSoft(c, p.suhoor() ? "مفعّل" : "مقفول", p.suhoor() ? Ui.GREEN : Ui.MUTED));
                suhoorRow.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.setSuhoor(!p.suhoor());
                        Alarms.reschedule(a);
                        a.refresh();
                    }
                });
                extra.addView(suhoorRow);
                if (p.suhoor()) {
                    LinearLayout suhoorMin = Ui.h(c);
                    Ui.pad(suhoorMin, c, 2, 4, 2, 8);
                    int[] mins = {60, 90, 120};
                    for (int i = 0; i < mins.length; i++) {
                        final int m = mins[i];
                        TextView chip = chip(c, "قبل الفجر " + m + " د", p.suhoorMinutes() == m);
                        chip.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                p.setSuhoorMinutes(m);
                                Alarms.reschedule(a);
                                a.refresh();
                            }
                        });
                        LinearLayout.LayoutParams lp = Ui.wrap();
                        lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                        suhoorMin.addView(chip, lp);
                    }
                    extra.addView(suhoorMin);
                }
                col.addView(extra);

                // test + ics
                LinearLayout testCard = Ui.card(c);
                TextView test = Ui.button(c, "جرّب المنبه دلوقتي", true);
                test.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(c, FajrAlarmActivity.class);
                        i.putExtra("minutes", Times.today(p)[PrayerCalc.FAJR]);
                        c.startActivity(i);
                    }
                });
                testCard.addView(test, Ui.margins(c, 0, 0, 0, 10));
                TextView ics = Ui.button(c, "صدّر المواقيت لتقويم جوجل (ICS)", false);
                ics.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Backup.startIcs(a);
                    }
                });
                testCard.addView(ics);
                col.addView(testCard);

                return MainActivity.scroll(a, col);
            }
        };
    }

    /** Full add/edit screen for one alarm. id = 0 means a brand new alarm. */
    public static MainActivity.Builder alarmEditor(final MainActivity a, final int id) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Prefs p = App.get(c).prefs();
                Alarm.Item stored = id > 0 ? Alarm.byId(p, id) : null;
                if (id > 0 && stored == null) {
                    LinearLayout gone = Ui.v(c);
                    Ui.pad(gone, c, 16, 20, 16, 20);
                    gone.addView(Ui.text(c, "المنبه ده اتمسح", 15, Ui.MUTED, 600));
                    return MainActivity.scroll(a, gone);
                }
                final Alarm.Item draft = stored == null
                        ? new Alarm.Item(0, 360, 127, true, Challenges.MATH5, 0)
                        : new Alarm.Item(stored.id, stored.minute, stored.days, stored.enabled, stored.challenge, stored.grace);
                final Runnable[] redraw = new Runnable[1];

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                // time
                LinearLayout timeCard = Ui.card(c);
                timeCard.addView(Ui.text(c, "الوقت", 12.5f, Ui.MUTED, 600));
                final TextView timeText = Ui.text(c, PrayerCalc.format(draft.minute), 34, Ui.INK, 700);
                timeCard.addView(timeText, Ui.margins(c, 0, 4, 0, 10));
                TextView pick = Ui.button(c, "اختار الوقت من ساعة أندرويد", false);
                pick.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        new TimePickerDialog(c, new TimePickerDialog.OnTimeSetListener() {
                            @Override
                            public void onTimeSet(TimePicker view, int hour, int minute) {
                                draft.minute = hour * 60 + minute;
                                timeText.setText(PrayerCalc.format(draft.minute));
                            }
                        }, draft.minute / 60, draft.minute % 60, true).show();
                    }
                });
                timeCard.addView(pick);
                col.addView(timeCard);

                // days
                LinearLayout daysCard = Ui.card(c);
                daysCard.addView(Ui.text(c, "أيام التكرار", 12.5f, Ui.MUTED, 600));
                final LinearLayout daysHost = Ui.h(c);
                final Runnable drawDays = new Runnable() {
                    @Override
                    public void run() {
                        daysHost.removeAllViews();
                        for (int i = 0; i < 7; i++) {
                            final int bit = i;
                            TextView day = chip(c, Alarm.DAY_SHORT[i], (draft.days & (1 << i)) != 0);
                            day.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if ((draft.days & (1 << bit)) != 0) {
                                        if (draft.days == (1 << bit)) {
                                            return;
                                        }
                                        draft.days &= ~(1 << bit);
                                    } else {
                                        draft.days |= (1 << bit);
                                    }
                                    redraw[0].run();
                                }
                            });
                            LinearLayout.LayoutParams lp = Ui.wrap();
                            lp.setMargins(0, 0, Ui.dp(c, 6), 0);
                            daysHost.addView(day, lp);
                        }
                    }
                };
                drawDays.run();
                daysCard.addView(daysHost, Ui.margins(c, 0, 8, 0, 0));
                daysCard.addView(Ui.text(c, "الحروف: ح ن ث ر خ ج س = الأحد للسبت", 12, Ui.MUTED, 400),
                        Ui.margins(c, 0, 6, 0, 0));
                col.addView(daysCard);

                // challenge type
                LinearLayout typeCard = Ui.card(c);
                typeCard.addView(Ui.text(c, "نوع التحدي", 12.5f, Ui.MUTED, 600));
                typeCard.addView(Ui.text(c, "اللي بيتحل قبل ما المنبه يقف.", 12.5f, Ui.MUTED, 400),
                        Ui.margins(c, 0, 4, 0, 8));
                final LinearLayout typesHost = Ui.v(c);
                final int[] types = {Challenges.MATH5, Challenges.PHOTO, Challenges.MEMORY,
                        Challenges.TYPING, Challenges.SHAKE, Challenges.MATH};
                final Runnable drawTypes = new Runnable() {
                    @Override
                    public void run() {
                        typesHost.removeAllViews();
                        for (int i = 0; i < types.length; i++) {
                            final int type = types[i];
                            boolean on = draft.challenge == type;
                            LinearLayout r = Ui.h(c);
                            r.setClickable(true);
                            Ui.pad(r, c, 2, 10, 2, 10);
                            r.addView(Ui.text(c, Challenges.NAMES[type], 14.5f, on ? Ui.GOLD : Ui.INK, on ? 700 : 500), Ui.weight(1));
                            r.addView(Ui.text(c, on ? "✓" : "", 15, Ui.GOLD, 700));
                            r.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    draft.challenge = type;
                                    redraw[0].run();
                                }
                            });
                            typesHost.addView(r);
                            if (i < types.length - 1) {
                                typesHost.addView(Ui.divider(c));
                            }
                        }
                    }
                };
                drawTypes.run();
                typeCard.addView(typesHost);
                col.addView(typeCard);

                // the photo challenge needs a reference picture taken from this screen
                if (draft.challenge == Challenges.PHOTO) {
                    LinearLayout photoCard = Ui.card(c);
                    photoCard.addView(Ui.text(c, "تحدي الصورة", 12.5f, Ui.MUTED, 600));
                    boolean hasCamera = Photo.hasCamera(c);
                    boolean hasRef = Photo.hasReference(c);
                    photoCard.addView(Ui.text(c, hasCamera
                                    ? (hasRef ? "المرجع متسجل ✓" : "لسه مفيش صورة مرجعية")
                                    : "الجهاز مفيش فيه كاميرا متاحة",
                            13.5f, hasRef ? Ui.GREEN : Ui.MUTED, 700), Ui.margins(c, 0, 6, 0, 8));
                    if (hasCamera) {
                        TextView shoot = Ui.button(c, hasRef ? "بدّل الصورة المرجعية" : "صوّر الصورة المرجعية", !hasRef);
                        shoot.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (Build.VERSION.SDK_INT >= 23
                                        && c.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                                    a.requestPermissions(new String[]{Manifest.permission.CAMERA}, MainActivity.REQ_CAMERA);
                                    return;
                                }
                                a.startPhotoReference();
                            }
                        });
                        photoCard.addView(shoot);
                    }
                    photoCard.addView(Ui.text(c, "لو مفيش كاميرا أو صورة مرجعية، المنبه بيستخدم تحدي «اكتب عبارة» بدل الصورة عشان يفضل ينفع يتقفل.",
                            12, Ui.MUTED, 400), Ui.margins(c, 0, 8, 0, 0));
                    col.addView(photoCard);
                }

                redraw[0] = new Runnable() {
                    @Override
                    public void run() {
                        drawDays.run();
                        drawTypes.run();
                    }
                };

                // actions
                LinearLayout actions = Ui.card(c);
                TextView save = Ui.button(c, "حفظ", true);
                save.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (draft.id == 0) {
                            Alarm.Item created = Alarm.add(p);
                            created.minute = draft.minute;
                            created.days = draft.days;
                            created.enabled = draft.enabled;
                            created.challenge = draft.challenge;
                            created.grace = draft.grace;
                            Alarm.update(p, created);
                        } else {
                            Alarm.update(p, draft);
                        }
                        Alarm.schedule(a);
                        a.pop();
                    }
                });
                actions.addView(save);

                if (draft.id > 0) {
                    TextView test = Ui.button(c, "جرّب المنبه بعد ١٠ ثواني", false);
                    test.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Alarm.test(c, draft.id);
                            android.widget.Toast.makeText(c, "المنبه هيرن بعد ١٠ ثواني — اقفل الشاشة وجرّب",
                                    android.widget.Toast.LENGTH_LONG).show();
                        }
                    });
                    actions.addView(test, Ui.margins(c, 0, 10, 0, 0));

                    TextView remove = Ui.button(c, "امسح المنبه", false);
                    remove.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Alarm.delete(p, draft.id);
                            Notifier.cancelAlarm(c, draft.id);
                            Alarm.schedule(a);
                            a.pop();
                        }
                    });
                    actions.addView(remove, Ui.margins(c, 0, 10, 0, 0));
                }
                col.addView(actions);

                return MainActivity.scroll(a, col);
            }
        };
    }
}
