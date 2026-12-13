package com.a4chand.loginsaver;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class WebActivity extends Activity {

    public static final String EXTRA_ENTRY_ID = "entry_id";
    private static final int FILE_CHOOSER_REQUEST = 1001;
    private static final int PERMISSION_REQUEST = 1002;

    private EntryStore.Entry entry;
    private WebView webView;
    private ProgressBar progress;
    private TextView titleView;
    private CookieManager cookieManager;
    private ValueCallback<Uri[]> fileCallback;
    private PermissionRequest pendingPermission;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EntryStore store = new EntryStore(this);
        entry = store.find(getIntent().getStringExtra(EXTRA_ENTRY_ID));
        if (entry == null) {
            Toast.makeText(this, "Entry nahi mili", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(MainActivity.BG);

        // Top bar: home | entry name | reload | menu
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        bar.setBackgroundColor(Color.parseColor("#0D140E"));

        bar.addView(barButton("⌂", v -> finish()));

        titleView = new TextView(this);
        titleView.setText(entry.name);
        titleView.setTextColor(MainActivity.GREEN);
        titleView.setTextSize(17);
        titleView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        titleView.setSingleLine(true);
        titleView.setPadding(dp(6), 0, dp(6), 0);
        bar.addView(titleView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        bar.addView(barButton("⟳", v -> {
            if (webView != null) webView.reload();
        }));
        bar.addView(barButton("⋮", v -> showMenu()));
        root.addView(bar);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        // Create the WebView and bind it to THIS entry's own profile BEFORE
        // loading anything — this is what isolates its login session.
        webView = new WebView(this);
        cookieManager = Profiles.bind(webView, entry.profileName);
        configureWebView(webView);
        root.addView(webView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        if (!Profiles.isSupported()) {
            new AlertDialog.Builder(this)
                    .setTitle("WebView purana hai")
                    .setMessage("Is phone ka Android System WebView alag-alag login sessions "
                            + "support nahi karta, is liye sab entries ek hi login share karengi. "
                            + "Play Store se \"Android System WebView\" aur Chrome update karke "
                            + "app dobara kholo — phir har entry ka login alag save hoga.")
                    .setPositiveButton("Samajh gaya", null)
                    .show();
        }

        webView.loadUrl(entry.url);
    }

    private TextView barButton(String text, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextColor(MainActivity.TEXT);
        b.setTextSize(22);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        b.setOnClickListener(click);
        return b;
    }

    private void configureWebView(WebView wv) {
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        // Remove the "; wv" WebView marker from the user agent so sites treat
        // this like a normal Chrome browser.
        String ua = s.getUserAgentString();
        if (ua != null) {
            s.setUserAgentString(ua.replace("; wv", ""));
        }

        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(wv, true);

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request.getUrl().toString());
            }

            @Override
            @Deprecated
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                cookieManager.flush();
            }

            @Override
            public void onReceivedError(WebView view,
                    android.webkit.WebResourceRequest request,
                    android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) {
                    Toast.makeText(WebActivity.this,
                            "Page load nahi hua (" + error.getDescription()
                                    + "). Internet check karke Reload dabao.",
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                new AlertDialog.Builder(WebActivity.this)
                        .setTitle("Security warning")
                        .setMessage("Is website ka SSL certificate theek nahi hai.\n"
                                + error.getUrl() + "\n\nPhir bhi kholna hai?")
                        .setPositiveButton("Phir bhi kholo", (d, w) -> handler.proceed())
                        .setNegativeButton("Cancel", (d, w) -> handler.cancel())
                        .setOnCancelListener(d -> handler.cancel())
                        .show();
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    Intent intent = params.createIntent();
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(intent, FILE_CHOOSER_REQUEST);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, Message resultMsg) {
                // Popups (e.g. login windows) open in a temporary WebView bound
                // to the SAME entry profile, then hand the URL to the main view.
                WebView popup = new WebView(WebActivity.this);
                Profiles.bind(popup, entry.profileName);
                popup.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                        String url = req.getUrl().toString();
                        if (!handleUrl(url)) {
                            webView.loadUrl(url);
                        }
                        return true;
                    }
                });
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popup);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin,
                                                           GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                List<String> needed = new ArrayList<>();
                for (String r : request.getResources()) {
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)
                            && checkSelfPermission(Manifest.permission.CAMERA)
                            != PackageManager.PERMISSION_GRANTED) {
                        needed.add(Manifest.permission.CAMERA);
                    }
                    if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)
                            && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            != PackageManager.PERMISSION_GRANTED) {
                        needed.add(Manifest.permission.RECORD_AUDIO);
                    }
                }
                if (needed.isEmpty()) {
                    request.grant(request.getResources());
                } else {
                    pendingPermission = request;
                    requestPermissions(needed.toArray(new String[0]), PERMISSION_REQUEST);
                }
            }
        });

        wv.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            try {
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                String cookies = cookieManager.getCookie(url);
                if (cookies != null) req.addRequestHeader("Cookie", cookies);
                if (userAgent != null) req.addRequestHeader("User-Agent", userAgent);
                String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
                req.setTitle(fileName);
                req.setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                dm.enqueue(req);
                Toast.makeText(this, "Download shuru: " + fileName, Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                openExternal(url);
            }
        });
    }

    /** @return true if the URL was handled outside the WebView. */
    private boolean handleUrl(String url) {
        if (url == null) return true;
        if (url.startsWith("http://") || url.startsWith("https://")
                || url.startsWith("about:") || url.startsWith("data:")
                || url.startsWith("blob:") || url.startsWith("javascript:")) {
            return false; // load inside, keeping this entry's session
        }
        if (url.startsWith("intent://")) {
            // Sites like Instagram deep-link to their native app. Launching
            // it would leave this entry (and its saved login) behind, so
            // always prefer the web fallback INSIDE this entry's WebView.
            try {
                Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                String fallback = intent.getStringExtra("browser_fallback_url");
                if (fallback != null && (fallback.startsWith("http://")
                        || fallback.startsWith("https://"))) {
                    webView.loadUrl(fallback);
                } else {
                    try {
                        startActivity(intent);
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception ignored) {
            }
            return true;
        }
        // tel:, mailto:, sms:, whatsapp:, market:, etc.
        openExternal(url);
        return true;
    }

    private void openExternal(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Ye link khul nahi saka: " + url, Toast.LENGTH_LONG).show();
        }
    }

    private void showMenu() {
        String[] items = {
                "Reload",
                "Home (entry ki pehli URL)",
                "URL copy karo",
                "Chrome / browser mein kholo",
                "Clear login session (sirf ye entry)",
                "Back to home"
        };
        new AlertDialog.Builder(this)
                .setTitle(entry.name)
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            webView.reload();
                            break;
                        case 1:
                            webView.loadUrl(entry.url);
                            break;
                        case 2: {
                            ClipboardManager cm = (ClipboardManager)
                                    getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("url",
                                    webView.getUrl() != null ? webView.getUrl() : entry.url));
                            Toast.makeText(this, "URL copy ho gaya", Toast.LENGTH_SHORT).show();
                            break;
                        }
                        case 3:
                            openExternal(webView.getUrl() != null ? webView.getUrl() : entry.url);
                            break;
                        case 4:
                            new AlertDialog.Builder(this)
                                    .setTitle("Clear login session?")
                                    .setMessage("\"" + entry.name + "\" ka save login clear ho jayega "
                                            + "aur page dobara login par jayega. Baaki entries safe rahengi.")
                                    .setPositiveButton("Yes", (d, w) -> {
                                        Profiles.clearSession(entry.profileName);
                                        webView.clearCache(true);
                                        webView.loadUrl(entry.url);
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            break;
                        case 5:
                            finish();
                            break;
                    }
                })
                .show();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (cookieManager != null) cookieManager.flush();
        if (webView != null) webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (cookieManager != null) cookieManager.flush();
        if (webView != null) {
            ViewGroup parent = (ViewGroup) webView.getParent();
            if (parent != null) parent.removeView(webView);
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && fileCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    results = new Uri[count];
                    for (int i = 0; i < count; i++) {
                        results[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    results = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == PERMISSION_REQUEST && pendingPermission != null) {
            boolean granted = results.length > 0;
            for (int r : results) {
                if (r != PackageManager.PERMISSION_GRANTED) granted = false;
            }
            if (granted) {
                pendingPermission.grant(pendingPermission.getResources());
            } else {
                pendingPermission.deny();
            }
            pendingPermission = null;
        }
        if (Build.VERSION.SDK_INT < 23) {
            // minSdk is 26, unreachable; keeps lint quiet about permission APIs.
        }
    }
}
