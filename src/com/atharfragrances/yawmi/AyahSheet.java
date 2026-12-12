package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * شيت الآية — نفس ترتيب «المصحف الذهبي»:
 * شريط أدوات (استماع · ملاحظة · فاصل · علامة · نسخ · مشاركة)، وتحته الآية بخط المصحف،
 * وتحته شيت التفسير: هيدر السورة والآية + تعديل + قايمة الكتب + نص التفسير + السابق/التالي.
 */
final class AyahSheet {

    private AyahSheet() {
    }

    private static String ar(int n) {
        return Quran.arabicNumber(n);
    }

    private static String ayahText(int sura, int aya) {
        String t = Quran.text(Quran.verseIndex(sura, aya));
        return t == null ? "" : t;
    }

    private static View toolButton(final Context c, String glyph, String label, final Runnable action) {
        LinearLayout col = Ui.v(c);
        col.setGravity(Gravity.CENTER);
        TextView g = Ui.text(c, glyph, 17, Ui.GOLD_DARK, 700);
        g.setGravity(Gravity.CENTER);
        TextView l = Ui.text(c, label, 10.5f, Ui.INK, 600);
        l.setGravity(Gravity.CENTER);
        col.addView(g);
        col.addView(l, Ui.margins(c, 0, 4, 0, 0));
        col.setClickable(true);
        Ui.pad(col, c, 2, 9, 2, 9);
        col.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return col;
    }

    static void show(final MainActivity a, final int sura, final int aya) {
        final Context c = a;
        QuranWords.open(c);
        try {
            Quran.load(c);
        } catch (Exception ignored) {
        }

        LinearLayout outer = Ui.v(c);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Ui.pad(outer, c, 10, 10, 10, 0);

        // ---- شريط الأدوات
        LinearLayout bar = Ui.h(c);
        bar.setBackground(Ui.shape(Ui.CARD, 20, c));
        Ui.pad(bar, c, 6, 2, 6, 2);

        final boolean marked = App.get(c).db().hasAyahMark(sura, aya);
        final String text = ayahText(sura, aya);
        final String shareText = text + "\n﴿سورة " + Quran.suraName(sura) + " · آية " + ar(aya)
                + "﴾ — تطبيق يومي";

        addTool(bar, c, "▶", "استماع", new Runnable() {
            @Override
            public void run() {
                Prefs p = App.get(c).prefs();
                VersePlayer.start(c, p.verseReciter(), sura, aya, aya, 0, p.verseSpeed() / 100f);
                a.toast("بيشغّل آية " + ar(aya));
            }
        });
        addTool(bar, c, "✎", "ملاحظة", new Runnable() {
            @Override
            public void run() {
                note(a, sura, aya);
            }
        });
        addTool(bar, c, "│", "فاصل", new Runnable() {
            @Override
            public void run() {
                addNote(c, sura, aya, "— فاصل —");
                a.toast("اتحط فاصل عند الآية");
            }
        });
        addTool(bar, c, marked ? "⚑" : "⚐", marked ? "شيل العلامة" : "علامة", new Runnable() {
            @Override
            public void run() {
                if (App.get(c).db().hasAyahMark(sura, aya)) {
                    App.get(c).db().removeAyahMark(sura, aya);
                    a.toast("اتشالت العلامة");
                } else {
                    App.get(c).db().addAyahMark(sura, aya);
                    a.toast("اتحفظت علامة");
                }
            }
        });
        addTool(bar, c, "⧉", "نسخ", new Runnable() {
            @Override
            public void run() {
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("ayah", shareText));
                }
                a.toast("اتنسخت الآية");
            }
        });
        addTool(bar, c, "↗", "مشاركة", new Runnable() {
            @Override
            public void run() {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, shareText);
                c.startActivity(Intent.createChooser(i, "شارك الآية"));
            }
        });
        outer.addView(bar, Ui.margins(c, 0, 0, 0, 8));

        // ---- شريط الآية
        LinearLayout ayahCard = Ui.v(c);
        ayahCard.setBackground(Ui.shape(Ui.PAPER, 16, c));
        Ui.pad(ayahCard, c, 14, 12, 14, 12);
        TextView ayah = Ui.text(c, text, 18, Ui.INK, 400);
        ayah.setTypeface(App.get(c).quran());
        ayah.setGravity(Gravity.CENTER);
        ayah.setLineSpacing(Ui.dp(c, 8), 1.1f);
        ayahCard.addView(ayah);
        outer.addView(ayahCard, Ui.margins(c, 0, 0, 0, 8));

        // ---- شيت التفسير
        LinearLayout sheet = Ui.v(c);
        sheet.setBackground(Ui.shape(Ui.CARD, 24, c));
        Ui.pad(sheet, c, 12, 8, 12, 12);

        View handle = new View(c);
        handle.setBackground(Ui.shape(Ui.LINE, 999, c));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.setMargins(0, Ui.dp(c, 2), 0, Ui.dp(c, 8));
        sheet.addView(handle, hlp);

        final LinearLayout header = Ui.h(c);
        TextView title = Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + ar(aya), 15, Ui.INK, 700);
        header.addView(title, Ui.weight(1));

        TextView edit = Ui.chipSoft(c, "✎ تعديل", Ui.GOLD_DARK);
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.push("إدارة الكتب", ScreensBooks.screen(a));
            }
        });
        header.addView(edit);

        final Books.Book current = book(c);
        final TextView bookChip = Ui.chipSoft(c, current.name + " ▾", Ui.GOLD_DARK);
        LinearLayout.LayoutParams blp = Ui.wrap();
        blp.setMargins(Ui.dp(c, 6), 0, 0, 0);
        header.addView(bookChip, blp);
        sheet.addView(header, Ui.margins(c, 2, 0, 2, 8));

        final ScrollView sc = new ScrollView(c);
        sc.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        final LinearLayout body = Ui.v(c);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sc.addView(body);
        fillTafsir(c, body, sura, aya);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 260));
        sheet.addView(sc, slp);

        bookChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final List<Books.Book> books = Books.enabled(c, "tafsir");
                final String[] names = new String[books.size()];
                for (int i = 0; i < books.size(); i++) {
                    names[i] = books.get(i).name + " — " + books.get(i).author;
                }
                new AlertDialog.Builder(c).setTitle("اختار الكتاب")
                        .setItems(names, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                App.get(c).prefs().setTafsirBook(books.get(which).id);
                                bookChip.setText(books.get(which).name + " ▾");
                                body.removeAllViews();
                                fillTafsir(c, body, sura, aya);
                            }
                        }).show();
            }
        });

        // ---- السابق / التالي
        LinearLayout nav = Ui.h(c);
        final int total = Quran.suraAyas(sura);
        final AlertDialog[] holder = new AlertDialog[1];
        TextView prev = Ui.button(c, "‹ السابق", false);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (aya > 1) {
                    if (holder[0] != null) {
                        holder[0].dismiss();
                    }
                    show(a, sura, aya - 1);
                } else {
                    a.toast("دي أول آية في السورة");
                }
            }
        });
        TextView next = Ui.button(c, "التالي ›", false);
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (aya < total) {
                    if (holder[0] != null) {
                        holder[0].dismiss();
                    }
                    show(a, sura, aya + 1);
                } else {
                    a.toast("دي آخر آية في السورة");
                }
            }
        });
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        p1.weight = 1;
        p1.setMargins(0, 0, Ui.dp(c, 6), 0);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        p2.weight = 1;
        p2.setMargins(Ui.dp(c, 6), 0, 0, 0);
        nav.addView(prev, p1);
        nav.addView(next, p2);
        sheet.addView(nav, Ui.margins(c, 2, 10, 2, 0));

        TextView src = Ui.text(c, "المصدر: " + current.source + " · " + current.license, 9.5f, Ui.MUTED, 400);
        sheet.addView(src, Ui.margins(c, 2, 8, 2, 0));

        outer.addView(sheet);

        final AlertDialog dialog = new AlertDialog.Builder(a).setView(outer).create();
        holder[0] = dialog;
        dialog.show();
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawableResource(android.R.color.transparent);
            win.setGravity(Gravity.BOTTOM);
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private static void addTool(LinearLayout bar, Context c, String glyph, String label, final Runnable action) {
        View v = toolButton(c, glyph, label, action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.weight = 1;
        bar.addView(v, lp);
    }

    private static Books.Book book(Context c) {
        String id = App.get(c).prefs().tafsirBook();
        Books.Book b = Books.byId(c, id);
        if (b == null) {
            List<Books.Book> list = Books.enabled(c, "tafsir");
            b = list.isEmpty() ? new Books.Book() : list.get(0);
        }
        return b;
    }

    private static void fillTafsir(Context c, LinearLayout body, int sura, int aya) {
        String txt = QuranWords.tafsir(sura, aya);
        if (txt.length() == 0) {
            body.addView(Ui.text(c, "مفيش نص تفسير للآية دي في الكتاب المختار.", 14, Ui.MUTED, 400),
                    Ui.margins(c, 4, 10, 4, 0));
            return;
        }
        TextView t = Ui.text(c, txt, 16, Ui.INK, 400);
        t.setLineSpacing(Ui.dp(c, 8), 1.2f);
        body.addView(t, Ui.margins(c, 4, 4, 4, 10));
    }

    // ---------------------------------------------------------------- الملاحظات

    static String noteOf(Context c, int sura, int aya) {
        String all = App.get(c).prefs().ayahNotes();
        if (all.length() == 0) {
            return "";
        }
        String[] rows = all.split("\n");
        for (int i = 0; i < rows.length; i++) {
            int bar = rows[i].indexOf('|');
            if (bar < 0) {
                continue;
            }
            if (rows[i].substring(0, bar).equals(sura + ":" + aya)) {
                return rows[i].substring(bar + 1);
            }
        }
        return "";
    }

    static void addNote(Context c, int sura, int aya, String text) {
        String all = App.get(c).prefs().ayahNotes();
        StringBuilder sb = new StringBuilder();
        String key = sura + ":" + aya;
        if (all.length() > 0) {
            String[] rows = all.split("\n");
            for (int i = 0; i < rows.length; i++) {
                int bar = rows[i].indexOf('|');
                if (bar > 0 && rows[i].substring(0, bar).equals(key)) {
                    continue;
                }
                if (rows[i].length() == 0) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(rows[i]);
            }
        }
        if (text != null && text.trim().length() > 0) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(key).append('|').append(text.replace('\n', ' ').trim());
        }
        App.get(c).prefs().setAyahNotes(sb.toString());
    }

    private static void note(final MainActivity a, final int sura, final int aya) {
        final Context c = a;
        final EditText input = new EditText(c);
        input.setText(noteOf(c, sura, aya));
        input.setHint("اكتب ملاحظتك على الآية");
        input.setTextSize(15);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout box = Ui.v(c);
        Ui.pad(box, c, 16, 12, 16, 4);
        box.addView(Ui.text(c, "سورة " + Quran.suraName(sura) + " · آية " + ar(aya), 13, Ui.MUTED, 600));
        box.addView(input, Ui.margins(c, 0, 8, 0, 0));
        new AlertDialog.Builder(c).setView(box)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        addNote(c, sura, aya, input.getText().toString());
                        a.toast("اتحفظت الملاحظة");
                    }
                })
                .setNeutralButton("مسح", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        addNote(c, sura, aya, "");
                        a.toast("اتمسحت الملاحظة");
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }
}
