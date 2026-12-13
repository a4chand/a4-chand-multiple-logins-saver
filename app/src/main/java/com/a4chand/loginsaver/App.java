package com.a4chand.loginsaver;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Nothing to initialise here. WebView multi-profile isolation is set up
        // per-entry in WebActivity, before any page is loaded.
    }
}
