package com.hexas1x.notes;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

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
    /** Пользовательский акцентный цвет из всего RGB-диапазона. */
    public static final String ACCENT_CUSTOM = "custom";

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
    private static final String KEY_CUSTOM_COLOR = "custom_accent_color";
    private static final String DYNAMIC_STYLE = "NotesCustomAccent";
    private static final int DEFAULT_CUSTOM_COLOR = 0xFF9A4500;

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

    /** Цвет пользовательского акцента как непрозрачный ARGB. */
    public static int customColor(Context context) {
        return prefs(context).getInt(KEY_CUSTOM_COLOR, DEFAULT_CUSTOM_COLOR) | 0xFF000000;
    }

    /** Сохранить пользовательский акцентный цвет и сделать его активным. */
    public static void setCustomColor(Context context, int color) {
        int opaque = color | 0xFF000000;
        prefs(context).edit()
                .putInt(KEY_CUSTOM_COLOR, opaque)
                .putString(KEY_ACCENT, ACCENT_CUSTOM)
                .apply();
    }

    /** Подпись темы для определения необходимости recreate. */
    public static String themeSignature(Context context) {
        return (isDark(context) ? "dark" : "light")
                + "|" + accent(context)
                + "|" + (ACCENT_CUSTOM.equals(accent(context)) ? customColor(context) : 0);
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
        if (ACCENT_CUSTOM.equals(accent(activity))) {
            applyCustomAccent(activity, customColor(activity), isDark(activity));
        }
    }

    public static int color(Context context, int attr) {
        if (ACCENT_CUSTOM.equals(accent(context))) {
            Integer custom = customAttr(context, attr);
            if (custom != null) return custom;
        }
        TypedValue value = new TypedValue();
        if (!context.getTheme().resolveAttribute(attr, value, true)) {
            return Color.TRANSPARENT;
        }
        if (value.resourceId != 0) {
            return context.getColor(value.resourceId);
        }
        return value.data;
    }

    /** Пользовательский акцент для программного чтения цветов. */
    private static Integer customAttr(Context context, int attr) {
        boolean dark = isDark(context);
        int primary = customColor(context);
        int container = makeContainer(primary, dark);
        if (attr == R.attr.notesPrimary
                || attr == android.R.attr.colorAccent
                || attr == android.R.attr.colorControlActivated) {
            return primary;
        }
        if (attr == R.attr.notesOnPrimary) return contrastOn(primary);
        if (attr == R.attr.notesPrimaryContainer) return container;
        if (attr == R.attr.notesOnPrimaryContainer) return contrastOn(container);
        if (attr == R.attr.notesRipple || attr == android.R.attr.colorControlHighlight) {
            return (dark ? 0x33000000 : 0x1F000000) | (primary & 0x00FFFFFF);
        }
        return null;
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
            case ACCENT_CUSTOM:
                return customColor(context);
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

    /**
     * Динамический стиль с произвольным RGB. Android не даёт напрямую
     * проставить кастомный attr, поэтому генерируем маленький resource-пакет
     * со стилем и добавляем его в AssetManager перед inflate.
     */
    private static void applyCustomAccent(Activity activity, int color, boolean dark) {
        try {
            int primary = opaque(color);
            int onPrimary = contrastOn(primary);
            int container = makeContainer(primary, dark);
            int onContainer = contrastOn(container);
            int ripple = (dark ? 0x33000000 : 0x1F000000) | (primary & 0x00FFFFFF);

            String style = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                    + "<resources><style name=\"" + DYNAMIC_STYLE + "\">"
                    + item("android:colorAccent", primary)
                    + item("android:colorControlActivated", primary)
                    + item("android:colorControlHighlight", ripple)
                    + item("notesPrimary", primary)
                    + item("notesOnPrimary", onPrimary)
                    + item("notesPrimaryContainer", container)
                    + item("notesOnPrimaryContainer", onContainer)
                    + item("notesRipple", ripple)
                    + "</style></resources>\n";

            File root = new File(activity.getCacheDir(), "accent-theme");
            File values = new File(root, "res/values");
            if (!values.exists() && !values.mkdirs()) return;
            File out = new File(values, "notes_accent.xml");
            FileOutputStream stream = new FileOutputStream(out);
            try {
                stream.write(style.getBytes(StandardCharsets.UTF_8));
            } finally {
                stream.close();
            }

            AssetManager assets = activity.getAssets();
            invokeAddAssetPath(assets, root.getAbsolutePath());
            Resources resources = activity.getResources();
            resources.flushLayoutCache();
            int styleId = resources.getIdentifier(DYNAMIC_STYLE, "style", activity.getPackageName());
            if (styleId != 0) {
                activity.getTheme().applyStyle(styleId, true);
            }
        } catch (IOException | RuntimeException ignored) {
            // Если runtime-resource не сработал, остаёмся на базовой теме.
        }
    }

    /**
     * AssetManager.addAssetPath в android.jar не публичен. Пробуем аккуратно;
     * если платформа запретит hidden API, остаёмся на базовой теме.
     */
    private static void invokeAddAssetPath(AssetManager assets, String path) {
        try {
            java.lang.reflect.Method method =
                    AssetManager.class.getDeclaredMethod("addAssetPath", String.class);
            method.setAccessible(true);
            method.invoke(assets, path);
        } catch (Throwable ignored) {
        }
    }

    private static String item(String name, int color) {
        return "<item name=\"" + name + "\">" + colorHex(color) + "</item>";
    }

    private static int opaque(int color) {
        return color | 0xFF000000;
    }

    private static int makeContainer(int color, boolean dark) {
        return dark ? blend(color, Color.BLACK, 0.62f) : blend(color, Color.WHITE, 0.84f);
    }

    private static int blend(int a, int b, float t) {
        int ar = Color.red(a), ag = Color.green(a), ab = Color.blue(a);
        int br = Color.red(b), bg = Color.green(b), bb = Color.blue(b);
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static String colorHex(int color) {
        return String.format(Locale.ROOT, "#%08X", color);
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
            case ACCENT_CUSTOM:
                return true;
            default:
                return false;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Перекрасить акцентные элементы пользовательским цветом. Нужен как fallback,
     * если платформа не применила runtime-стиль. Белые/тёмные базовые цвета,
     * карточки и фон не трогаем: только акцентные цвета/тона.
     */
    public static void applyAccent(View root) {
        if (root == null || !ACCENT_CUSTOM.equals(accent(root.getContext()))) return;
        Context context = root.getContext();
        AccentPalette palette = new AccentPalette(context);
        recolorView(root, palette);
    }

    private static void recolorView(View view, AccentPalette palette) {
        if (view == null) return;

        recolorDrawable(view.getBackground(), palette);
        if (view.getBackgroundTintList() != null) {
            view.setBackgroundTintList(remap(view.getBackgroundTintList(), palette));
        }

        if (view instanceof android.widget.TextView) {
            android.widget.TextView text = (android.widget.TextView) view;
            android.content.res.ColorStateList colors = text.getTextColors();
            if (colors != null) {
                // Не трогаем белые/тёмные базовые тексты: ремапим только акцентные.
                android.content.res.ColorStateList remapped = remap(colors, palette);
                if (remapped != colors) text.setTextColor(remapped);
            }
        }

        if (view instanceof android.widget.ImageView) {
            android.widget.ImageView image = (android.widget.ImageView) view;
            if (image.getImageTintList() != null) {
                image.setImageTintList(remap(image.getImageTintList(), palette));
            }
        }

        if (view instanceof android.widget.CompoundButton) {
            android.widget.CompoundButton button = (android.widget.CompoundButton) view;
            if (button.getButtonTintList() != null) {
                button.setButtonTintList(remap(button.getButtonTintList(), palette));
            }
        }

        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                recolorView(group.getChildAt(i), palette);
            }
        }
    }

    private static void recolorDrawable(android.graphics.drawable.Drawable drawable, AccentPalette palette) {
        if (drawable == null) return;
        drawable = drawable.mutate();

        if (drawable instanceof android.graphics.drawable.ColorDrawable) {
            android.graphics.drawable.ColorDrawable color =
                    (android.graphics.drawable.ColorDrawable) drawable;
            color.setColor(remapColor(color.getColor(), palette));
        }

        if (drawable instanceof android.graphics.drawable.GradientDrawable) {
            android.graphics.drawable.GradientDrawable gradient =
                    (android.graphics.drawable.GradientDrawable) drawable;
            android.content.res.ColorStateList solid = gradient.getColor();
            if (solid != null) gradient.setColor(remap(solid, palette));
        }

        if (drawable instanceof android.graphics.drawable.RippleDrawable) {
            android.graphics.drawable.RippleDrawable ripple =
                    (android.graphics.drawable.RippleDrawable) drawable;
            ripple.setColor(android.content.res.ColorStateList.valueOf(palette.ripple));
        }

        if (drawable instanceof android.graphics.drawable.LayerDrawable) {
            android.graphics.drawable.LayerDrawable layers =
                    (android.graphics.drawable.LayerDrawable) drawable;
            for (int i = 0; i < layers.getNumberOfLayers(); i++) {
                recolorDrawable(layers.getDrawable(i), palette);
            }
        }

        if (drawable instanceof android.graphics.drawable.DrawableWrapper) {
            recolorDrawable(((android.graphics.drawable.DrawableWrapper) drawable).getDrawable(), palette);
        }
    }

    private static android.content.res.ColorStateList remap(
            android.content.res.ColorStateList colors, AccentPalette palette) {
        if (colors == null) return null;
        // Не разбираем состояния вручную: stateful-списки строятся приложением
        // уже с учётом темы; ремапим простые акцентные цвета.
        if (colors.isStateful()) return colors;
        int current = colors.getDefaultColor();
        int mapped = remapColor(current, palette);
        if (mapped == current) return colors;
        return android.content.res.ColorStateList.valueOf(mapped);
    }

    private static int remapColor(int color, AccentPalette palette) {
        if (color == palette.oldPrimary) return palette.primary;
        if (color == palette.oldOnPrimary) return palette.onPrimary;
        if (color == palette.oldContainer) return palette.container;
        if (color == palette.oldOnContainer) return palette.onContainer;
        if (color == palette.oldRipple) return palette.ripple;
        return color;
    }

    private static final class AccentPalette {
        final int oldPrimary;
        final int oldOnPrimary;
        final int oldContainer;
        final int oldOnContainer;
        final int oldRipple;

        final int primary;
        final int onPrimary;
        final int container;
        final int onContainer;
        final int ripple;

        AccentPalette(Context context) {
            boolean dark = isDark(context);
            oldPrimary = context.getColor(dark ? R.color.orange_dark_primary : R.color.orange_light_primary);
            oldOnPrimary = context.getColor(dark ? R.color.orange_dark_on_primary : R.color.orange_light_on_primary);
            oldContainer = context.getColor(dark ? R.color.orange_dark_container : R.color.orange_light_container);
            oldOnContainer = context.getColor(dark ? R.color.orange_dark_on_container : R.color.orange_light_on_container);
            oldRipple = context.getColor(dark ? R.color.orange_dark_ripple : R.color.orange_light_ripple);

            primary = customColor(context);
            onPrimary = contrastOn(primary);
            container = makeContainer(primary, dark);
            onContainer = contrastOn(container);
            ripple = (dark ? 0x33000000 : 0x1F000000) | (primary & 0x00FFFFFF);
        }
    }
}
