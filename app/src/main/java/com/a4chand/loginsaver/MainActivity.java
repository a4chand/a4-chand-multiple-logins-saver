package com.a4chand.loginsaver;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {

    static final int BG = Color.parseColor("#070B08");
    static final int CARD = Color.parseColor("#121A13");
    static final int GREEN = Color.parseColor("#39FF14");
    static final int TEXT = Color.parseColor("#F2FFF0");
    static final int MUTED = Color.parseColor("#9DB8A0");

    private EntryStore store;
    private LinearLayout listBox;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new EntryStore(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(28));
        scroll.addView(root);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAdjustViewBounds(true);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(190), dp(190));
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(logo, logoLp);

        TextView title = new TextView(this);
        title.setText("A4 Chand Multiple Logins Saver");
        title.setTextColor(GREEN);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(4));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Har entry ka apna alag login save rahega.\nEk hi website 4 baar add karo — 4 alag Gmail, 4 alag login.");
        sub.setTextColor(MUTED);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, dp(14));
        root.addView(sub);

        if (!Profiles.isSupported()) {
            TextView warn = new TextView(this);
            warn.setText("⚠ Is phone ka Android System WebView purana hai, is liye alag-alag "
                    + "login sessions save nahi ho sakenge — sab entries ek hi login share karengi. "
                    + "Play Store se \"Android System WebView\" aur Chrome update karo, phir app dobara kholo.");
            warn.setTextColor(Color.parseColor("#FFD54F"));
            warn.setTextSize(14);
            warn.setPadding(dp(12), dp(12), dp(12), dp(12));
            warn.setBackground(rounded(Color.parseColor("#2A2107"), dp(12)));
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wlp.bottomMargin = dp(14);
            root.addView(warn, wlp);
        }

        Button add = new Button(this);
        add.setText("＋  Add Login");
        add.setTextSize(18);
        add.setTypeface(Typeface.DEFAULT_BOLD);
        add.setTextColor(Color.BLACK);
        add.setBackground(rounded(GREEN, dp(14)));
        add.setPadding(0, dp(14), 0, dp(14));
        add.setOnClickListener(v -> showAddEditDialog(null));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.bottomMargin = dp(16);
        root.addView(add, alp);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private void refreshList() {
        if (listBox == null) return;
        listBox.removeAllViews();
        List<EntryStore.Entry> entries = store.load();

        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Abhi koi login save nahi hai.\n\nUpar \"＋ Add Login\" dabao, koi bhi name likho, "
                    + "Chrome se website ka URL copy karke paste karo, phir Save & Open karke "
                    + "ek baar login kar do. Uske baad har baar yehi entry tap karne se "
                    + "wahi account khula milega.");
            empty.setTextColor(MUTED);
            empty.setTextSize(15);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(10), dp(24), dp(10), dp(10));
            listBox.addView(empty);
            return;
        }

        int n = 1;
        for (EntryStore.Entry e : entries) {
            listBox.addView(entryCard(e, n++));
        }
    }

    private View entryCard(EntryStore.Entry e, int number) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(8), dp(14));
        card.setBackground(rounded(CARD, dp(14)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(10);
        card.setLayoutParams(clp);

        TextView badge = new TextView(this);
        badge.setText(String.valueOf(number));
        badge.setTextColor(Color.BLACK);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rounded(GREEN, dp(20)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(40), dp(40));
        blp.rightMargin = dp(12);
        card.addView(badge, blp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(e.name);
        name.setTextColor(TEXT);
        name.setTextSize(18);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setSingleLine(true);
        texts.addView(name);
        TextView url = new TextView(this);
        url.setText(e.url);
        url.setTextColor(MUTED);
        url.setTextSize(13);
        url.setSingleLine(true);
        texts.addView(url);
        card.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView dots = new TextView(this);
        dots.setText("⋮");
        dots.setTextColor(GREEN);
        dots.setTextSize(26);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(dp(10), dp(6), dp(10), dp(6));
        dots.setOnClickListener(v -> showEntryMenu(e));
        card.addView(dots);

        card.setOnClickListener(v -> openEntry(e));
        card.setOnLongClickListener(v -> {
            showEntryMenu(e);
            return true;
        });
        return card;
    }

    private void openEntry(EntryStore.Entry e) {
        Intent i = new Intent(this, WebActivity.class);
        i.putExtra(WebActivity.EXTRA_ENTRY_ID, e.id);
        startActivity(i);
    }

    private void showEntryMenu(EntryStore.Entry e) {
        String[] items = {"Open", "Edit name / URL", "Clear login session (sirf ye entry)", "Delete entry"};
        new AlertDialog.Builder(this)
                .setTitle(e.name)
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            openEntry(e);
                            break;
                        case 1:
                            showAddEditDialog(e);
                            break;
                        case 2:
                            confirm("Clear login session?",
                                    "\"" + e.name + "\" ka save login clear ho jayega. "
                                            + "Agli baar is entry par dobara login karna hoga. "
                                            + "Baaki entries par koi asar nahi hoga.",
                                    () -> {
                                        Profiles.clearSession(e.profileName);
                                        toast("Login session clear ho gaya: " + e.name);
                                    });
                            break;
                        case 3:
                            confirm("Delete entry?",
                                    "\"" + e.name + "\" aur iska save login hamesha ke liye delete ho jayega.",
                                    () -> {
                                        Profiles.deleteProfile(e.profileName);
                                        store.delete(e.id);
                                        refreshList();
                                        toast("Delete ho gaya: " + e.name);
                                    });
                            break;
                    }
                })
                .show();
    }

    private void confirm(String title, String msg, Runnable action) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("Yes", (d, w) -> action.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddEditDialog(EntryStore.Entry existing) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), 0);

        TextView nameLabel = label("Name (koi bhi name likho, e.g. Account 1)");
        EditText nameInput = new EditText(this);
        nameInput.setHint("Account 1");
        nameInput.setSingleLine(true);
        if (existing != null) nameInput.setText(existing.name);
        box.addView(nameLabel);
        box.addView(nameInput);

        TextView urlLabel = label("Website URL (Chrome se copy karke paste karo)");
        EditText urlInput = new EditText(this);
        urlInput.setHint("https://example.com/login");
        urlInput.setSingleLine(true);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        if (existing != null) urlInput.setText(existing.url);
        box.addView(urlLabel);
        box.addView(urlInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Add Login" : "Edit Login")
                .setView(box)
                .setPositiveButton("Save & Open", null)
                .setNeutralButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                EntryStore.Entry saved = saveFromInputs(existing, nameInput, urlInput);
                if (saved != null) {
                    dialog.dismiss();
                    refreshList();
                    openEntry(saved);
                }
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                EntryStore.Entry saved = saveFromInputs(existing, nameInput, urlInput);
                if (saved != null) {
                    dialog.dismiss();
                    refreshList();
                    toast("Save ho gaya: " + saved.name);
                }
            });
        });
        dialog.show();
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(MUTED);
        t.setTextSize(13);
        t.setPadding(0, dp(12), 0, dp(4));
        return t;
    }

    private EntryStore.Entry saveFromInputs(EntryStore.Entry existing,
                                            EditText nameInput, EditText urlInput) {
        String name = nameInput.getText().toString().trim();
        String url = EntryStore.normalizeUrl(urlInput.getText().toString());
        if (name.isEmpty()) {
            nameInput.setError("Name likho");
            nameInput.requestFocus();
            return null;
        }
        if (url == null) {
            urlInput.setError("Sahi URL paste karo (e.g. https://website.com)");
            urlInput.requestFocus();
            return null;
        }
        if (existing == null) {
            return store.add(name, url);
        }
        existing.name = name;
        existing.url = url;
        store.update(existing);
        return existing;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
