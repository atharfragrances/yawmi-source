package com.atharfragrances.yawmi;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * سجل الكتب/المصادر اللي التطبيق بيعرض منها: التفسير الميسر، غريب القرآن،
 * معاني الكلمات، الإعراب، الصرف. الترتيب والتفعيل بيتحفظوا في الإعدادات،
 * والكتب المفعّلة بس هي اللي بتظهر في شيت الكلمة وشيت الآية.
 */
public final class Books {

    public static final class Book {
        public String id = "";
        public String name = "";
        public String author = "";
        public String kind = "";     // tafsir · mean · irab · sarf
        public String source = "";
        public String license = "";
        public boolean enabled = true;
        public int order = 0;

        public String kindLabel() {
            if ("tafsir".equals(kind)) {
                return "تفسير";
            }
            if ("mean".equals(kind)) {
                return "معاني";
            }
            if ("irab".equals(kind)) {
                return "إعراب";
            }
            if ("sarf".equals(kind)) {
                return "صرف";
            }
            return kind;
        }
    }

    private static List<Book> cache;

    private Books() {
    }

    /** كل الكتب بترتيبها المحفوظ. */
    public static synchronized List<Book> all(Context c) {
        if (cache == null) {
            cache = load(c);
        }
        String state = App.get(c).prefs().booksState();
        if (state != null && state.length() > 0) {
            String[] ids = state.split(",");
            List<Book> ordered = new ArrayList<Book>();
            for (int i = 0; i < ids.length; i++) {
                Book b = find(cache, ids[i].trim());
                if (b != null && !ordered.contains(b)) {
                    ordered.add(b);
                }
            }
            for (int i = 0; i < cache.size(); i++) {
                if (!ordered.contains(cache.get(i))) {
                    ordered.add(cache.get(i));
                }
            }
            String[] on = App.get(c).prefs().booksEnabled().split(",");
            for (int i = 0; i < ordered.size(); i++) {
                Book b = ordered.get(i);
                b.enabled = false;
                for (int j = 0; j < on.length; j++) {
                    if (on[j].trim().equals(b.id)) {
                        b.enabled = true;
                    }
                }
            }
            return ordered;
        }
        return cache;
    }

    private static Book find(List<Book> list, String id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) {
                return list.get(i);
            }
        }
        return null;
    }

    /** الكتب المفعّلة من نوع معين، بترتيب المستخدم. */
    public static List<Book> enabled(Context c, String kind) {
        List<Book> out = new ArrayList<Book>();
        List<Book> all = all(c);
        for (int i = 0; i < all.size(); i++) {
            Book b = all.get(i);
            if (b.enabled && (kind == null || kind.equals(b.kind))) {
                out.add(b);
            }
        }
        return out;
    }

    public static Book byId(Context c, String id) {
        return find(all(c), id);
    }

    /** ترتيب الكتب بعد تحريك كتاب لفوق/لتحت. */
    public static void move(Context c, int from, int to) {
        List<Book> all = all(c);
        if (from < 0 || from >= all.size() || to < 0 || to >= all.size()) {
            return;
        }
        Book b = all.remove(from);
        all.add(to, b);
        save(c, all);
    }

    /** «حذف» الكتاب = إخفاؤه من الشيتات (البيانات نفسها جوّه التطبيق). */
    public static void setEnabled(Context c, String id, boolean on) {
        List<Book> all = all(c);
        Book b = find(all, id);
        if (b == null) {
            return;
        }
        b.enabled = on;
        save(c, all);
    }

    private static void save(Context c, List<Book> all) {
        StringBuilder ids = new StringBuilder();
        StringBuilder on = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            Book b = all.get(i);
            if (ids.length() > 0) {
                ids.append(',');
            }
            ids.append(b.id);
            if (b.enabled) {
                if (on.length() > 0) {
                    on.append(',');
                }
                on.append(b.id);
            }
        }
        App.get(c).prefs().setBooksState(ids.toString(), on.toString());
    }

    private static List<Book> load(Context c) {
        List<Book> out = new ArrayList<Book>();
        try {
            InputStream in = c.getAssets().open("quran/books.json");
            java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) > 0) {
                buf.write(chunk, 0, read);
            }
            in.close();
            JSONArray arr = new JSONArray(new String(buf.toByteArray(), "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Book b = new Book();
                b.id = o.optString("id");
                b.name = o.optString("name");
                b.author = o.optString("author");
                b.kind = o.optString("kind");
                b.source = o.optString("source");
                b.license = o.optString("license");
                b.enabled = o.optBoolean("enabled", true);
                b.order = o.optInt("order", i);
                out.add(b);
            }
        } catch (Exception ignored) {
        }
        return out;
    }
}
