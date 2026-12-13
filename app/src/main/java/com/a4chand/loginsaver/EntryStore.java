package com.a4chand.loginsaver;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Local-only storage for the saved entries (name + URL + profile name).
 * No passwords are stored by this app: each entry's login session (cookies,
 * localStorage, etc.) lives inside that entry's own WebView profile.
 */
public class EntryStore {

    public static class Entry {
        public String id;
        public String name;
        public String url;
        public String profileName;
        public String category;

        public Entry(String id, String name, String url, String profileName) {
            this(id, name, url, profileName, null);
        }

        public Entry(String id, String name, String url, String profileName, String category) {
            this.id = id;
            this.name = name;
            this.url = url;
            this.profileName = profileName;
            this.category = (category == null || category.isEmpty())
                    ? categoryForUrl(url) : category;
        }
    }

    private static final String PREFS = "entries";
    private static final String KEY = "entries_json";

    private final SharedPreferences prefs;

    public EntryStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Entry> load() {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Entry(
                        o.getString("id"),
                        o.optString("name", "Login"),
                        o.optString("url", ""),
                        o.optString("profile", "entry_" + o.getString("id")),
                        o.optString("category", null)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public Entry find(String id) {
        for (Entry e : load()) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public Entry add(String name, String url) {
        return add(name, url, null);
    }

    public Entry add(String name, String url, String category) {
        String id = UUID.randomUUID().toString().replace("-", "");
        Entry e = new Entry(id, name, url, "entry_" + id, category);
        List<Entry> all = load();
        all.add(e);
        save(all);
        return e;
    }

    public void update(Entry entry) {
        List<Entry> all = load();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(entry.id)) {
                all.set(i, entry);
                break;
            }
        }
        save(all);
    }

    public void delete(String id) {
        List<Entry> all = load();
        all.removeIf(e -> e.id.equals(id));
        save(all);
    }

    private void save(List<Entry> all) {
        try {
            JSONArray arr = new JSONArray();
            for (Entry e : all) {
                JSONObject o = new JSONObject();
                o.put("id", e.id);
                o.put("name", e.name);
                o.put("url", e.url);
                o.put("profile", e.profileName);
                o.put("category", e.category);
                arr.put(o);
            }
            prefs.edit().putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    /** Section for a URL: existing entries land in their section by domain. */
    public static String categoryForUrl(String url) {
        try {
            String host = new java.net.URL(url).getHost().toLowerCase();
            if (host.equals("contentrewards.com") || host.endsWith(".contentrewards.com")) return "content-rewards";
            if (host.equals("instagram.com") || host.endsWith(".instagram.com")) return "instagram";
            if (host.equals("whop.com") || host.endsWith(".whop.com")) return "whop";
        } catch (Exception ignored) {
        }
        return "others";
    }

    /** Adds https:// when the pasted text has no scheme. Returns null if unusable. */
    public static String normalizeUrl(String raw) {
        if (raw == null) return null;
        String u = raw.trim();
        if (u.isEmpty()) return null;
        // If the user pasted surrounding text, take the first http(s) token.
        if (u.contains(" ") || u.contains("\n")) {
            for (String token : u.split("\\s+")) {
                if (token.startsWith("http://") || token.startsWith("https://")) {
                    u = token;
                    break;
                }
            }
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "https://" + u;
        }
        // Basic sanity: must contain a dot in the host part.
        String host = u.replaceFirst("^https?://", "").split("/")[0];
        if (!host.contains(".")) return null;
        return u;
    }
}
