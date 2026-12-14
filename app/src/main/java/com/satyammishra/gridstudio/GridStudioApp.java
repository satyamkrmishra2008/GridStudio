package com.satyammishra.gridstudio;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Application entry point. Applies the saved theme before any activity is
 * created, and intentionally initialises no third-party SDKs.
 */
public class GridStudioApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        int mode = Prefs.themeMode(this);
        if (mode == Prefs.THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == Prefs.THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }
}
