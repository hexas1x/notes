package com.hexas1x.notes;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;

import java.io.InputStream;
import java.util.Locale;

/**
 * Custom app background. Only ever replaces the root view background; child
 * panels, cards, notes, controls and Material 3 surfaces stay untouched.
 * No separate background-color system: accent color drives the app background,
 * image wallpaper replaces only the root background and is dimmed slightly.
 */
public final class BackgroundManager {
    public static final String PREFS = "notes_settings";
    public static final String KEY_ENABLED = "custom_wallpaper";
    public static final String KEY_URI = "wallpaper_uri";
    public static final String KEY_SOURCE = "wallpaper_source";
    public static final String KEY_SCRIM = "wallpaper_scrim";

    // Android's built-in BitmapFactory already decodes these; no extra libs.
    public static final String[] SUPPORTED_MIME_TYPES = {
            "image/png", "image/jpeg", "image/webp"
    };
    private static final String[] SUPPORTED_EXTENSIONS = {
            ".png", ".jpg", ".jpeg", ".webp"
    };

    /** Semi-transparent scrim over image wallpaper so panels don't become soup. */
    private static final int WALLPAPER_SCRIM_ALPHA = 150;

    private BackgroundManager() {
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static boolean isScrimEnabled(Context context) {
        return prefs(context).getBoolean(KEY_SCRIM, true);
    }

    public static void setScrimEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_SCRIM, enabled).apply();
    }

    public static Uri wallpaperUri(Context context) {
        String value = prefs(context).getString(KEY_URI, null);
        return value == null || value.isEmpty() ? null : Uri.parse(value);
    }

    public static String wallpaperSource(Context context) {
        return prefs(context).getString(KEY_SOURCE, "");
    }

    public static boolean setWallpaperImage(Context context, Uri uri, String source) {
        if (!isSupportedImage(context, uri)) return false;
        prefs(context).edit()
                .putString(KEY_URI, uri.toString())
                .putString(KEY_SOURCE, source == null ? uri.toString() : source)
                .apply();
        return true;
    }

    public static void clearWallpaperImage(Context context) {
        prefs(context).edit().remove(KEY_URI).remove(KEY_SOURCE).apply();
    }

    public static boolean isSupportedImage(Context context, Uri uri) {
        if (uri == null) return false;
        ContentResolver resolver = context.getContentResolver();
        String mime = resolver.getType(uri);
        String text = uri.toString().toLowerCase(Locale.ROOT);

        boolean extensionOk = false;
        for (String extension : SUPPORTED_EXTENSIONS) {
            if (text.endsWith(extension)) {
                extensionOk = true;
                break;
            }
        }
        boolean mimeOk = mime != null && isSupportedMime(mime.toLowerCase(Locale.ROOT));
        if (!mimeOk && !extensionOk) return false;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        InputStream in = null;
        try {
            in = resolver.openInputStream(uri);
            if (in == null) return false;
            BitmapFactory.decodeStream(in, null, bounds);
        } catch (Exception e) {
            return false;
        } finally {
            close(in);
        }
        return bounds.outWidth > 0 && bounds.outHeight > 0;
    }

    public static boolean isSupportedMime(String mime) {
        if (mime == null) return false;
        for (String supported : SUPPORTED_MIME_TYPES) {
            if (supported.equals(mime)) return true;
        }
        return false;
    }

    /** Apply custom background only to this root view. */
    public static void apply(View root) {
        if (root == null) return;
        Context context = root.getContext();
        Drawable background = currentBackground(context);
        if (background != null) {
            root.setBackground(background);
        } else {
            root.setBackgroundColor(appBackgroundColor(context));
        }
    }

    /** Accent-derived app background, but a softer shade than buttons. */
    public static int appBackgroundColor(Context context) {
        return ThemeManager.color(context, R.attr.notesPrimaryContainer);
    }

    private static Drawable currentBackground(Context context) {
        if (!isEnabled(context)) return null;
        Uri uri = wallpaperUri(context);
        if (uri == null) return null;

        Bitmap bitmap = decode(context, uri);
        if (bitmap == null) return null;

        BitmapDrawable image = new BitmapDrawable(context.getResources(), bitmap);
        image.setGravity(Gravity.FILL);
        image.setTileModeX(null);
        image.setTileModeY(null);
        image.setFilterBitmap(true);
        image.mutate();

        if (!isScrimEnabled(context)) return image;

        int scrimColor = withAlpha(appBackgroundColor(context), WALLPAPER_SCRIM_ALPHA);
        Drawable scrim = new ColorDrawable(scrimColor);
        LayerDrawable layered = new LayerDrawable(new Drawable[]{image, scrim});
        layered.setLayerInset(1, 0, 0, 0, 0);
        return layered;
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static Bitmap decode(Context context, Uri uri) {
        InputStream in = null;
        try {
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        } finally {
            close(in);
        }
    }

    private static void close(InputStream in) {
        if (in == null) return;
        try {
            in.close();
        } catch (Exception ignored) {
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
