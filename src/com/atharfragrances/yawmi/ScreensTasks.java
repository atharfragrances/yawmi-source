package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Daily tasks ("مهام أثر") and family visits ("العيلة"). */
public final class ScreensTasks {

    private ScreensTasks() {
    }

    public static MainActivity.Builder tasks(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                final String today = Days.today();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                List<String[]> todayTasks = db.tasks(today);
                int done = 0;
                for (String[] t : todayTasks) {
                    if ("1".equals(t[2])) {
                        done++;
                    }
                }

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "مهام النهاردة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, done + " من " + todayTasks.size() + " خلصت", 22, Ui.INK, 700),
                        Ui.margins(c, 0, 5, 0, 10));
                if (!todayTasks.isEmpty()) {
                    head.addView(Ui.bar(c, Math.round(done * 100f / todayTasks.size()), Ui.GOLD, 7),
                            Ui.margins(c, 0, 0, 0, 12));
                }
                TextView add = Ui.button(c, "أضف مهمة", true);
                add.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final EditText input = new EditText(c);
                        input.setHint("أهم حاجة النهاردة");
                        new AlertDialog.Builder(c)
                                .setTitle("مهمة جديدة")
                                .setView(input)
                                .setPositiveButton("أضف", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        String title = input.getText().toString().trim();
                                        if (title.length() > 0) {
                                            App.get(c).db().addTask(title, Days.today());
                                        }
                                        a.refresh();
                                    }
                                })
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                });
                head.addView(add);
                col.addView(head);

                LinearLayout list = Ui.card(c);
                list.addView(Ui.text(c, "قايمة النهاردة", 12.5f, Ui.MUTED, 600));
                if (todayTasks.isEmpty()) {
                    list.addView(Ui.text(c, "مفيش مهام لسه. ابدأ بحاجة واحدة صغيرة.", 13, Ui.MUTED, 400),
                            Ui.margins(c, 0, 8, 0, 0));
                }
                for (final String[] task : todayTasks) {
                    final boolean isDone = "1".equals(task[2]);
                    LinearLayout row = Ui.h(c);
                    Ui.pad(row, c, 2, 9, 2, 9);
                    TextView mark = Ui.text(c, isDone ? "✓" : "○", 17, isDone ? Ui.GOLD : Ui.MUTED, 700);
                    LinearLayout.LayoutParams mlp = Ui.wrap();
                    mlp.setMargins(0, 0, Ui.dp(c, 10), 0);
                    row.addView(mark, mlp);
                    TextView title = Ui.text(c, task[1], 15, isDone ? Ui.MUTED : Ui.INK, isDone ? 400 : 600);
                    if (isDone) {
                        title.setPaintFlags(title.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                    }
                    row.addView(title, Ui.weight(1));
                    TextView del = Ui.text(c, "حذف", 12, Ui.RED_SOFT, 600);
                    row.addView(del);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().setTaskDone(Long.parseLong(task[0]), !isDone);
                            a.refresh();
                        }
                    });
                    del.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().deleteTask(Long.parseLong(task[0]));
                            a.refresh();
                        }
                    });
                    list.addView(row);
                    list.addView(Ui.divider(c));
                }
                col.addView(list);

                List<String[]> carried = db.carriedTasks();
                if (!carried.isEmpty()) {
                    LinearLayout old = Ui.card(c);
                    old.addView(Ui.text(c, "مهام لسه مفتوحة من أيام فاتت", 12.5f, Ui.MUTED, 600));
                    for (final String[] task : carried) {
                        LinearLayout row = Ui.h(c);
                        Ui.pad(row, c, 2, 9, 2, 9);
                        row.addView(Ui.text(c, task[1], 14.5f, Ui.INK, 500), Ui.weight(1));
                        row.addView(Ui.chipSoft(c, Days.shortDay(task[2]), Ui.MUTED));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                App.get(c).db().setTaskDone(Long.parseLong(task[0]), true);
                                a.refresh();
                            }
                        });
                        old.addView(row);
                        old.addView(Ui.divider(c));
                    }
                    old.addView(Ui.text(c, "اضغط على أي مهمة عشان تعلّمها خلصت.", 12, Ui.MUTED, 400),
                            Ui.margins(c, 0, 6, 0, 0));
                    col.addView(old);
                }

                return MainActivity.scroll(a, col);
            }
        };
    }

    public static MainActivity.Builder family(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                final Db db = App.get(c).db();
                final String today = Days.today();

                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout head = Ui.card(c);
                head.addView(Ui.text(c, "العيلة", 12.5f, Ui.MUTED, 600));
                head.addView(Ui.text(c, "صلة الرحم: زيارات وسؤال بسيط", 19, Ui.INK, 700), Ui.margins(c, 0, 5, 0, 12));
                TextView add = Ui.button(c, "أضف حد من العيلة", true);
                add.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final EditText input = new EditText(c);
                        input.setHint("الاسم (مثلًا: تيتة، خالي، ابن عمي)");
                        new AlertDialog.Builder(c)
                                .setTitle("مين تحب تتابع زيارته؟")
                                .setView(input)
                                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        String name = input.getText().toString().trim();
                                        if (name.length() > 0) {
                                            App.get(c).db().addFamily(name, 14);
                                        }
                                        a.refresh();
                                    }
                                })
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                });
                head.addView(add);
                col.addView(head);

                List<String[]> families = db.families();
                if (families.isEmpty()) {
                    LinearLayout empty = Ui.card(c);
                    empty.addView(Ui.text(c, "ضيف اسم واحد بس، والزيارة الجاية هتظهر هنا مع عدّاد.",
                            13.5f, Ui.MUTED, 400));
                    col.addView(empty);
                }

                for (final String[] member : families) {
                    final long id = Long.parseLong(member[0]);
                    String last = member[2] == null ? "" : member[2];
                    int cadence = Integer.parseInt(member[3]);
                    int daysSince = 999;
                    if (last.length() >= 10) {
                        daysSince = (int) (HijriDate.epochDay(
                                Days.parse(today).get(java.util.Calendar.YEAR),
                                Days.parse(today).get(java.util.Calendar.MONTH) + 1,
                                Days.parse(today).get(java.util.Calendar.DAY_OF_MONTH))
                                - HijriDate.epochDay(
                                Days.parse(last).get(java.util.Calendar.YEAR),
                                Days.parse(last).get(java.util.Calendar.MONTH) + 1,
                                Days.parse(last).get(java.util.Calendar.DAY_OF_MONTH)));
                    }
                    boolean due = daysSince >= cadence;

                    LinearLayout card = Ui.card(c);
                    LinearLayout row = Ui.h(c);
                    LinearLayout texts = Ui.v(c);
                    texts.addView(Ui.text(c, member[1], 17, Ui.INK, 700));
                    String sub;
                    if (last.length() < 10) {
                        sub = "لسه ما سجلتش زيارة";
                    } else if (daysSince == 0) {
                        sub = "زرت النهاردة";
                    } else {
                        sub = "آخر زيارة قبل " + daysSince + " يوم";
                    }
                    texts.addView(Ui.text(c, sub, 12.5f, Ui.MUTED, 600), Ui.margins(c, 0, 4, 0, 0));
                    row.addView(texts, Ui.weight(1));
                    if (due) {
                        row.addView(Ui.chipSoft(c, "وقتها", Ui.GOLD_DARK));
                    }
                    card.addView(row);
                    LinearLayout actions = Ui.h(c);
                    TextView visit = Ui.chipSoft(c, "زرت النهاردة", Ui.GOLD_DARK);
                    visit.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().familyVisit(id, Days.today());
                            a.refresh();
                        }
                    });
                    TextView remove = Ui.chipSoft(c, "حذف", Ui.RED_SOFT);
                    remove.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            App.get(c).db().deleteFamily(id);
                            a.refresh();
                        }
                    });
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(0, 0, Ui.dp(c, 8), 0);
                    actions.addView(visit, lp);
                    actions.addView(remove);
                    card.addView(actions, Ui.margins(c, 0, 12, 0, 0));
                    col.addView(card);
                }

                return MainActivity.scroll(a, col);
            }
        };
    }
}
