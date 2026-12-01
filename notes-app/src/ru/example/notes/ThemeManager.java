package ru.example.notes;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.TypedValue;

public final class ThemeManager {
    public static final String ACCENT_ORANGE = "orange";
    public static final String ACCENT_BLUE = "blue";
    public static final String ACCENT_GREEN = "green";
    public static final String ACCENT_PURPLE = "purple";
    public static final String ACCENT_PINK = "pink";
    public static final String ACCENT_TEAL = "teal";
    public static final String ACCENT_AMBER = "amber";
    public static final String ACCENT_INDIGO = "indigo";
    public static final String ACCENT_CYAN = "cyan";
    public static final String ACCENT_LIME = "lime";

    public static final String[] ACCENTS = {
            ACCENT_ORANGE,
            ACCENT_BLUE,
            ACCENT_GREEN,
            ACCENT_PURPLE,
            ACCENT_PINK,
            ACCENT_TEAL,
            ACCENT_AMBER,
            ACCENT_INDIGO,
            ACCENT_CYAN,
            ACCENT_LIME
    };

    private static final String PREFS = "notes_settings";
    private static final String KEY_DARK = "dark";
    private static final String KEY_ACCENT = "accent";

    private ThemeManager() {
    }

    public static boolean isDark(Context context) {
        return prefs(context).getBoolean(KEY_DARK, false);
    }

    public static void setDark(Context context, boolean dark) {
        prefs(context).edit().putBoolean(KEY_DARK, dark).apply();
    }

    public static String accent(Context context) {
        String value = prefs(context).getString(KEY_ACCENT, ACCENT_ORANGE);
        return isValidAccent(value) ? value : ACCENT_ORANGE;
    }

    public static void setAccent(Context context, String accent) {
        if (!isValidAccent(accent)) return;
        prefs(context).edit().putString(KEY_ACCENT, accent).apply();
    }

    public static int themeRes(Context context) {
        boolean dark = isDark(context);
        switch (accent(context)) {
            case ACCENT_BLUE:
                return dark ? R.style.Theme_Notes_Dark_Blue : R.style.Theme_Notes_Light_Blue;
            case ACCENT_GREEN:
                return dark ? R.style.Theme_Notes_Dark_Green : R.style.Theme_Notes_Light_Green;
            case ACCENT_PURPLE:
                return dark ? R.style.Theme_Notes_Dark_Purple : R.style.Theme_Notes_Light_Purple;
            case ACCENT_PINK:
                return dark ? R.style.Theme_Notes_Dark_Pink : R.style.Theme_Notes_Light_Pink;
            case ACCENT_TEAL:
                return dark ? R.style.Theme_Notes_Dark_Teal : R.style.Theme_Notes_Light_Teal;
            case ACCENT_AMBER:
                return dark ? R.style.Theme_Notes_Dark_Amber : R.style.Theme_Notes_Light_Amber;
            case ACCENT_INDIGO:
                return dark ? R.style.Theme_Notes_Dark_Indigo : R.style.Theme_Notes_Light_Indigo;
            case ACCENT_CYAN:
                return dark ? R.style.Theme_Notes_Dark_Cyan : R.style.Theme_Notes_Light_Cyan;
            case ACCENT_LIME:
                return dark ? R.style.Theme_Notes_Dark_Lime : R.style.Theme_Notes_Light_Lime;
            default:
                return dark ? R.style.Theme_Notes_Dark : R.style.Theme_Notes_Light;
        }
    }

    public static void apply(Activity activity) {
        activity.setTheme(themeRes(activity));
    }

    public static int color(Context context, int attr) {
        TypedValue value = new TypedValue();
        if (!context.getTheme().resolveAttribute(attr, value, true)) {
            return Color.TRANSPARENT;
        }
        if (value.resourceId != 0) {
            return context.getColor(value.resourceId);
        }
        return value.data;
    }

    public static int accentPreviewColor(Context context, String accent) {
        boolean dark = isDark(context);
        switch (accent) {
            case ACCENT_BLUE:
                return context.getColor(dark ? R.color.blue_dark_primary : R.color.blue_light_primary);
            case ACCENT_GREEN:
                return context.getColor(dark ? R.color.green_dark_primary : R.color.green_light_primary);
            case ACCENT_PURPLE:
                return context.getColor(dark ? R.color.purple_dark_primary : R.color.purple_light_primary);
            case ACCENT_PINK:
                return context.getColor(dark ? R.color.pink_dark_primary : R.color.pink_light_primary);
            case ACCENT_TEAL:
                return context.getColor(dark ? R.color.teal_dark_primary : R.color.teal_light_primary);
            case ACCENT_AMBER:
                return context.getColor(dark ? R.color.amber_dark_primary : R.color.amber_light_primary);
            case ACCENT_INDIGO:
                return context.getColor(dark ? R.color.indigo_dark_primary : R.color.indigo_light_primary);
            case ACCENT_CYAN:
                return context.getColor(dark ? R.color.cyan_dark_primary : R.color.cyan_light_primary);
            case ACCENT_LIME:
                return context.getColor(dark ? R.color.lime_dark_primary : R.color.lime_light_primary);
            default:
                return context.getColor(dark ? R.color.orange_dark_primary : R.color.orange_light_primary);
        }
    }

    public static int contrastOn(int color) {
        double luminance = 0.299 * Color.red(color)
                + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color);
        return luminance > 160 ? 0xFF1A120D : 0xFFFFFFFF;
    }

    public static boolean isValidAccent(String accent) {
        if (accent == null) return false;
        switch (accent) {
            case ACCENT_ORANGE:
            case ACCENT_BLUE:
            case ACCENT_GREEN:
            case ACCENT_PURPLE:
            case ACCENT_PINK:
            case ACCENT_TEAL:
            case ACCENT_AMBER:
            case ACCENT_INDIGO:
            case ACCENT_CYAN:
            case ACCENT_LIME:
                return true;
            default:
                return false;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
