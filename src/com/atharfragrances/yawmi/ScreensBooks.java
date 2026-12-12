package com.atharfragrances.yawmi;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * «إدارة الكتب» — قايمة المصادر اللي شيت الكلمة وشيت الآية بيقروا منها.
 * كل كتاب: تفعيل/تعطيل، ترتيب (⋮)، وحذف من العرض.
 */
public final class ScreensBooks {

    private ScreensBooks() {
    }

    public static MainActivity.Builder screen(final MainActivity a) {
        return new MainActivity.Builder() {
            @Override
            public View build() {
                final Context c = a;
                LinearLayout col = Ui.v(c);
                col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                Ui.pad(col, c, 0, 8, 0, 26);

                LinearLayout intro = Ui.card(c);
                intro.addView(Ui.text(c, "إدارة الكتب", 18, Ui.INK, 700));
                intro.addView(Ui.text(c, "الكتب المفعّلة هي اللي بتظهر في تابات شيت الكلمة وشيت التفسير. "
                        + "تقدر تقفل أي كتاب أو ترتّبه بـ ⋮ — والبيانات جوّه التطبيق، مفيش نت.", 13, Ui.MUTED, 400),
                        Ui.margins(c, 0, 8, 0, 0));
                col.addView(intro);

                List<Books.Book> books = Books.all(c);
                for (int i = 0; i < books.size(); i++) {
                    final Books.Book b = books.get(i);
                    final int index = i;
                    LinearLayout card = Ui.card(c);

                    LinearLayout top = Ui.h(c);
                    LinearLayout texts = Ui.v(c);
                    texts.addView(Ui.text(c, b.name, 15.5f, Ui.INK, 700));
                    texts.addView(Ui.text(c, b.author, 11.5f, Ui.MUTED, 400), Ui.margins(c, 0, 3, 0, 0));
                    top.addView(texts, Ui.weight(1));

                    final TextView toggle = Ui.chipSoft(c, b.enabled ? "مفعّل" : "مقفول",
                            b.enabled ? 0xFFFFFDF8 : Ui.MUTED);
                    toggle.setBackground(Ui.shape(b.enabled ? Ui.GOLD : Ui.LINE, 999, c));
                    toggle.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Books.setEnabled(c, b.id, !b.enabled);
                            a.refresh();
                        }
                    });
                    top.addView(toggle);

                    TextView menu = Ui.text(c, "⋮", 20, Ui.MUTED, 700);
                    menu.setGravity(Gravity.CENTER);
                    Ui.pad(menu, c, 12, 2, 4, 2);
                    menu.setClickable(true);
                    menu.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            menu(a, index, b);
                        }
                    });
                    top.addView(menu);
                    card.addView(top);

                    LinearLayout chips = Ui.h(c);
                    chips.addView(Ui.chipSoft(c, b.kindLabel(), Ui.GOLD_DARK));
                    LinearLayout.LayoutParams lp = Ui.wrap();
                    lp.setMargins(Ui.dp(c, 6), 0, 0, 0);
                    TextView src = Ui.chipSoft(c, b.source, Ui.MUTED);
                    src.setTextSize(10.5f);
                    chips.addView(src, lp);
                    card.addView(chips, Ui.margins(c, 0, 10, 0, 0));
                    card.addView(Ui.text(c, b.license, 10.5f, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));

                    col.addView(card);
                }

                LinearLayout foot = Ui.card(c);
                foot.addView(Ui.text(c, "الكتب اللي مش موجودة", 13, Ui.INK, 700));
                foot.addView(Ui.text(c, "أسباب النزول (خالد العك) · البلاغة (محيي الدين درويش) · "
                                + "المتشابهات اللفظية · ترجمة Noor International — مفيش نسخة نصية منها بترخيص واضح، "
                                + "فمتضمّناش.", 12, Ui.MUTED, 400), Ui.margins(c, 0, 6, 0, 0));
                TextView lic = Ui.button(c, "المصادر والتراخيص", false);
                lic.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        a.push("المصادر والتراخيص", ScreensLicenses.screen(a));
                    }
                });
                foot.addView(lic, Ui.margins(c, 0, 12, 0, 0));
                col.addView(foot);

                return MainActivity.scroll(a, col);
            }
        };
    }

    private static void menu(final MainActivity a, final int index, final Books.Book b) {
        final Context c = a;
        final String[] items = {"نقل لأعلى", "نقل لأسفل", b.enabled ? "إخفاء من الشيتات" : "تفعيل"};
        new AlertDialog.Builder(c).setTitle(b.name)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            Books.move(c, index, Math.max(0, index - 1));
                        } else if (which == 1) {
                            Books.move(c, index, index + 1);
                        } else {
                            Books.setEnabled(c, b.id, !b.enabled);
                        }
                        a.refresh();
                    }
                }).show();
    }
}
