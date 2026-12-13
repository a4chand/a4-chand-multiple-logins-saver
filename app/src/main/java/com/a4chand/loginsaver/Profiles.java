package com.a4chand.loginsaver;

import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.webkit.WebView;

import androidx.webkit.Profile;
import androidx.webkit.ProfileStore;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

/**
 * Per-entry WebView profile isolation.
 *
 * Each saved entry owns a named WebView profile (AndroidX WebKit
 * MULTI_PROFILE). A profile holds its own cookies, localStorage, cache and
 * service workers, so the same website added 4 times with 4 different Gmail
 * logins keeps 4 completely separate, persistent sessions.
 */
public final class Profiles {

    private Profiles() {
    }

    public static boolean isSupported() {
        try {
            return WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Binds a freshly created WebView to the entry's profile.
     * MUST be called before any loadUrl() on that WebView.
     *
     * @return the profile's CookieManager, or the global one if unsupported.
     */
    public static CookieManager bind(WebView webView, String profileName) {
        if (isSupported()) {
            Profile profile = ProfileStore.getInstance().getOrCreateProfile(profileName);
            WebViewCompat.setProfile(webView, profile.getName());
            return profile.getCookieManager();
        }
        return CookieManager.getInstance();
    }

    /** Clears cookies + web storage for ONE entry only. */
    public static void clearSession(String profileName) {
        if (isSupported()) {
            Profile profile = ProfileStore.getInstance().getProfile(profileName);
            if (profile != null) {
                profile.getCookieManager().removeAllCookies(null);
                profile.getCookieManager().flush();
                profile.getWebStorage().deleteAllData();
            }
        } else {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
            WebStorage.getInstance().deleteAllData();
        }
    }

    /** Deletes the entry's whole profile (its saved login). */
    public static void deleteProfile(String profileName) {
        if (isSupported()) {
            try {
                ProfileStore.getInstance().deleteProfile(profileName);
            } catch (Throwable ignored) {
                // IllegalStateException if a WebView using it is still alive;
                // fall back to clearing its data.
                clearSession(profileName);
            }
        } else {
            clearSession(profileName);
        }
    }
}
