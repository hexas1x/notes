package com.hexas1x.notes;

import android.content.Context;
import android.content.SharedPreferences;

public final class AppSettings {
    private static final String PREFS = "notes_settings";
    private static final String KEY_SEARCH = "search_enabled";

    private AppSettings() {
    }

    public static boolean isSearchEnabled(Context context) {
        return prefs(context).getBoolean(KEY_SEARCH, true);
    }

    public static void setSearchEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_SEARCH, enabled).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
