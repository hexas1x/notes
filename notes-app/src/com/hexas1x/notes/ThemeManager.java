package com.hexas1x.notes;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.Window;
import android.widget.CheckedTextView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;

import java.lang.reflect.Field;

/**
 * Тема и акцентные цвета.
 *
 * Главный принцип: акцент пользователя — это единственный источник цвета.
 * Светлая/тёмная тема лишь меняет его светлоту и насыщенность, а поверхности,
 * текст и границы получают слабый оттенок того же акцента. Так интерфейс
 * остаётся цельным, но соседние элементы не сливаются в одно пятно.
 */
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
    private static final int DEFAULT_CUSTOM_COLOR = 0xFF9A4500;
    private static final int DARK_INK = 0xFF141210;

    private static Field stateSpecsField;
    private static Field stateColorsField;
    private static boolean stateFieldsLoaded;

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
        String accent = accent(context);
        return (isDark(context) ? "dark" : "light")
                + "|" + accent
                + "|" + (ACCENT_CUSTOM.equals(accent) ? customColor(context) : 0);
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
        // Базовый стиль даёт правильные системные флаги (светлые/тёмные иконки,
        // фон окна). Все цвета акцента и поверхностей накладываются ниже,
        // программно, поэтому произвольный RGB работает без скрытых API.
        activity.setTheme(themeRes(activity));
    }

    /**
     * Перекрасить все дочерние элементы под текущую палитру.
     * Вызывается после inflate, а также для диалогов, popup и элементов списков.
     */
    public static void applyAccent(View root) {
        if (root == null) return;
        Context context = root.getContext();
        Palette target = palette(context);
        Palette old = staticPalette(context);
        recolorView(root, old, target);
        recolorWindow(root, target);
    }

    /** То же для диалога: его decor не входит в дерево Activity. */
    public static void applyAccent(Dialog dialog) {
        if (dialog == null) return;
        Window window = dialog.getWindow();
        if (window == null) return;
        View decor = window.getDecorView();
        decor.post(() -> {
            applyAccent(decor);
            applyDialogFields(decor);
            watchListChildren(decor);
            // Строки single-choice ListView создаются уже после первого
            // layout, поэтому одного прохода недостаточно.
            decor.postDelayed(() -> {
                applyAccent(decor);
                applyDialogFields(decor);
            }, 120);
        });
    }

    /**
     * Поля ввода и строки выбора в диалогах: стандартные drawables
     * окрашены через colorControlActivated и тинтом не перекрашиваются,
     * поэтому для них рисуются свои.
     */
    private static void applyDialogFields(View view) {
        if (view == null) return;
        Context context = view.getContext();
        Palette palette = palette(context);
        if (view instanceof EditText) {
            EditText edit = (EditText) view;
            edit.setBackground(underlineDrawable(context, palette));
            keepCursorAccent(edit);
        }
        if (view instanceof CheckedTextView) {
            // В разных прошивках радиокнопка строки — либо checkMark,
            // либо compound drawable слева. Убираем оба и рисуем один свой.
            CheckedTextView check = (CheckedTextView) view;
            check.setCheckMarkDrawable(null);
            check.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    radioIndicator(context, palette), null, null, null);
            check.setCompoundDrawablePadding(Ui.dp(context, 16));
        } else if (view instanceof RadioButton) {
            ((RadioButton) view).setButtonDrawable(
                    radioIndicator(context, palette));
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyDialogFields(group.getChildAt(i));
            }
        }
    }

    /** Курсор: свой drawable, если прошивка успела подменить его темой. */
    public static void keepCursorAccent(EditText edit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        if (edit.getTextCursorDrawable() instanceof FillDrawable) return;
        Context context = edit.getContext();
        edit.setTextCursorDrawable(new FillDrawable(palette(context).primary,
                Ui.dp(context, 2), 1));
    }

    private static Drawable underlineDrawable(Context context, Palette palette) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},
                new LineDrawable(palette.primary, Ui.dp(context, 2)));
        states.addState(new int[]{},
                new LineDrawable(palette.outlineVariant, Math.max(1, Ui.dp(context, 1))));
        return states;
    }

    /** Радиокнопка для строк single-choice и обычных RadioButton. */
    private static Drawable radioIndicator(Context context, Palette palette) {
        int size = Ui.dp(context, 22);
        int stroke = Math.max(1, Ui.dp(context, 2));
        int inset = Ui.dp(context, 6);

        GradientDrawable off = new GradientDrawable();
        off.setShape(GradientDrawable.OVAL);
        off.setColor(Color.TRANSPARENT);
        off.setStroke(stroke, palette.outline);
        off.setSize(size, size);

        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.TRANSPARENT);
        ring.setStroke(stroke, palette.primary);
        ring.setSize(size, size);

        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(palette.primary);
        dot.setSize(size - inset * 2, size - inset * 2);

        LayerDrawable on = new LayerDrawable(new Drawable[]{ring, dot});
        on.setLayerInset(1, inset, inset, inset, inset);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_checked}, on);
        states.addState(new int[]{}, off);
        return states;
    }

    /** Подчёркивание снизу: цвет и толщина зависят от фокуса. */
    private static final class LineDrawable extends Drawable {
        private final Paint paint = new Paint();
        private final int thickness;

        LineDrawable(int color, int thickness) {
            paint.setColor(color);
            this.thickness = thickness;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            canvas.drawRect(bounds.left, bounds.bottom - thickness,
                    bounds.right, bounds.bottom, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * Заливка без реакции на тинт: нужна для курсора, который прошивка
     * иначе перекрашивает в colorControlActivated.
     */
    private static final class FillDrawable extends Drawable {
        private final Paint paint = new Paint();
        private final int width;
        private final int height;

        FillDrawable(int color, int width, int height) {
            paint.setColor(color);
            this.width = width;
            this.height = height;
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRect(getBounds(), paint);
        }

        @Override
        public int getIntrinsicWidth() {
            return width;
        }

        @Override
        public int getIntrinsicHeight() {
            return height;
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    /**
     * Диалоговые списки (setItems/setSingleChoiceItems) наполняются лениво.
     * Слушаем добавление строк и красим их сразу, без мигания.
     */
    private static void watchListChildren(View view) {
        if (view instanceof android.widget.ListView) {
            android.widget.ListView list = (android.widget.ListView) view;
            list.setOnHierarchyChangeListener(new android.view.ViewGroup.OnHierarchyChangeListener() {
                @Override
                public void onChildViewAdded(View parent, View child) {
                    applyAccent(child);
                    applyDialogFields(child);
                }

                @Override
                public void onChildViewRemoved(View parent, View child) {
                }
            });
            for (int i = 0; i < list.getChildCount(); i++) {
                applyAccent(list.getChildAt(i));
                applyDialogFields(list.getChildAt(i));
            }
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                watchListChildren(group.getChildAt(i));
            }
        }
    }

    public static int color(Context context, int attr) {
        Palette palette = palette(context);
        Integer value = palette.attr(attr);
        if (value != null) return value;

        TypedValue typed = new TypedValue();
        if (!context.getTheme().resolveAttribute(attr, typed, true)) {
            return Color.TRANSPARENT;
        }
        if (typed.resourceId != 0) {
            return context.getColor(typed.resourceId);
        }
        return typed.data;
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

    /** Наиболее контрастный цвет для текста/иконки на указанном фоне. */
    public static int contrastOn(int color) {
        return contrastRatio(Color.WHITE, color) >= contrastRatio(DARK_INK, color)
                ? Color.WHITE
                : DARK_INK;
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

    private static Palette palette(Context context) {
        boolean dark = isDark(context);
        int seed = ACCENT_CUSTOM.equals(accent(context))
                ? customColor(context)
                : accentPreviewColor(context, accent(context));
        int error = context.getColor(dark ? R.color.dark_error : R.color.light_error);
        int onError = context.getColor(dark ? R.color.dark_on_error : R.color.light_on_error);
        return Palette.generate(seed, dark, error, onError);
    }

    /**
     * Старая палитра из XML-темы. Нужна, чтобы программно заменить цвета,
     * которые уже были разрешены при inflate.
     */
    private static Palette staticPalette(Context context) {
        ContextThemeWrapper wrapper = new ContextThemeWrapper(context, themeRes(context));
        return new Palette(
                rawColor(wrapper, R.attr.notesPrimary),
                rawColor(wrapper, R.attr.notesOnPrimary),
                rawColor(wrapper, R.attr.notesPrimaryContainer),
                rawColor(wrapper, R.attr.notesOnPrimaryContainer),
                rawColor(wrapper, R.attr.notesBackground),
                rawColor(wrapper, R.attr.notesSurfaceCard),
                rawColor(wrapper, R.attr.notesSurfaceVariant),
                rawColor(wrapper, R.attr.notesOnSurface),
                rawColor(wrapper, R.attr.notesOnSurfaceVariant),
                rawColor(wrapper, R.attr.notesOutline),
                rawColor(wrapper, R.attr.notesOutlineVariant),
                rawColor(wrapper, R.attr.notesDivider),
                rawColor(wrapper, R.attr.notesRipple),
                rawColor(wrapper, R.attr.notesError),
                rawColor(wrapper, R.attr.notesOnError));
    }

    private static int rawColor(Context context, int attr) {
        TypedValue value = new TypedValue();
        if (!context.getTheme().resolveAttribute(attr, value, true)) return 0;
        if (value.resourceId != 0) return context.getColor(value.resourceId);
        return value.data;
    }

    private static void recolorWindow(View root, Palette palette) {
        if (!(root.getContext() instanceof Activity)) return;
        Window window = ((Activity) root.getContext()).getWindow();
        if (window == null) return;
        // Корень сам закрывает окно, но фон окна нужен для краёв и анимаций.
        window.setBackgroundDrawable(new ColorDrawable(palette.background));
    }

    private static void recolorView(View view, Palette old, Palette target) {
        if (view == null) return;

        recolorDrawable(view.getBackground(), old, target);

        ColorStateList backgroundTint = view.getBackgroundTintList();
        if (backgroundTint != null) {
            view.setBackgroundTintList(remap(backgroundTint, old, target));
        }

        if (view instanceof TextView) {
            TextView text = (TextView) view;
            ColorStateList colors = text.getTextColors();
            if (colors != null) {
                ColorStateList mapped = remap(colors, old, target);
                if (mapped != colors) text.setTextColor(mapped);
            }
            ColorStateList hint = text.getHintTextColors();
            if (hint != null) {
                ColorStateList mapped = remap(hint, old, target);
                if (mapped != hint) text.setHintTextColor(mapped);
            }
        }

        if (view instanceof ImageView) {
            ImageView image = (ImageView) view;
            ColorStateList tint = image.getImageTintList();
            if (tint != null) {
                ColorStateList mapped = remap(tint, old, target);
                if (mapped != tint) image.setImageTintList(mapped);
            }
        }

        if (view instanceof EditText) {
            EditText edit = (EditText) view;
            // Курсор, выделение и «ручки» рисует сам TextView, их цвет
            // берётся из статической темы. Для своего RGB её нужно
            // перекрасить вручную, иначе остаётся оранжевый курсор.
            edit.setHighlightColor(withAlpha(target.primary, 0x33));
            keepCursorAccent(edit);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tintHandle(edit, android.R.attr.textSelectHandle, target.primary);
                tintHandle(edit, android.R.attr.textSelectHandleLeft, target.primary);
                tintHandle(edit, android.R.attr.textSelectHandleRight, target.primary);
            }
        }

        if (view instanceof Switch) {
            Switch toggle = (Switch) view;
            int[][] states = new int[][]{
                    new int[]{android.R.attr.state_checked},
                    new int[]{}
            };
            toggle.setThumbTintList(new ColorStateList(
                    states, new int[]{target.onPrimary, target.outline}));
            toggle.setTrackTintList(new ColorStateList(
                    states, new int[]{target.primary, target.surfaceVariant}));
        } else if (view instanceof CompoundButton) {
            // RadioButton/CheckBox: цвет по умолчанию мог быть orange primary.
            ((CompoundButton) view).setButtonTintList(
                    ColorStateList.valueOf(target.primary));
        }

        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                recolorView(group.getChildAt(i), old, target);
            }
        }
    }

    private static void recolorDrawable(Drawable drawable, Palette old, Palette target) {
        if (drawable == null) return;
        drawable = drawable.mutate();

        if (drawable instanceof ColorDrawable) {
            ColorDrawable color = (ColorDrawable) drawable;
            int current = color.getColor();
            int mapped = remapColor(current, old, target);
            if (mapped != current) color.setColor(mapped);
        }

        if (drawable instanceof GradientDrawable) {
            GradientDrawable gradient = (GradientDrawable) drawable;
            ColorStateList solid = gradient.getColor();
            if (solid != null) gradient.setColor(remap(solid, old, target));
        }

        if (drawable instanceof RippleDrawable) {
            ((RippleDrawable) drawable).setColor(
                    ColorStateList.valueOf(target.ripple));
        }

        if (drawable instanceof LayerDrawable) {
            LayerDrawable layers = (LayerDrawable) drawable;
            for (int i = 0; i < layers.getNumberOfLayers(); i++) {
                recolorDrawable(layers.getDrawable(i), old, target);
            }
        }

        if (drawable instanceof DrawableWrapper) {
            recolorDrawable(((DrawableWrapper) drawable).getDrawable(), old, target);
        }
    }

    /** Ручки выделения в системной теме тоже окрашены в старый акцент. */
    private static void tintHandle(EditText edit, int attr, int color) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        TypedValue value = new TypedValue();
        if (!edit.getContext().getTheme().resolveAttribute(attr, value, true)) return;
        if (value.resourceId == 0) return;
        Drawable handle = edit.getContext().getDrawable(value.resourceId);
        if (handle == null) return;
        handle = handle.mutate();
        handle.setTint(color);
        if (attr == android.R.attr.textSelectHandle) {
            edit.setTextSelectHandle(handle);
        } else if (attr == android.R.attr.textSelectHandleLeft) {
            edit.setTextSelectHandleLeft(handle);
        } else {
            edit.setTextSelectHandleRight(handle);
        }
    }

    private static ColorStateList remap(ColorStateList colors, Palette old, Palette target) {
        if (colors == null) return null;

        if (!colors.isStateful()) {
            int current = colors.getDefaultColor();
            int mapped = remapColor(current, old, target);
            return mapped == current ? colors : ColorStateList.valueOf(mapped);
        }

        int[][] states;
        int[] values;
        try {
            loadStateFields();
            if (stateSpecsField == null || stateColorsField == null) return colors;
            states = (int[][]) stateSpecsField.get(colors);
            values = (int[]) stateColorsField.get(colors);
        } catch (Throwable ignored) {
            return colors;
        }
        if (states == null || values == null || states.length != values.length) return colors;

        int[] mapped = new int[values.length];
        boolean changed = false;
        for (int i = 0; i < values.length; i++) {
            mapped[i] = remapColor(values[i], old, target);
            if (mapped[i] != values[i]) changed = true;
        }
        if (!changed) return colors;
        try {
            return new ColorStateList(states, mapped);
        } catch (Throwable ignored) {
            return colors;
        }
    }

    private static void loadStateFields() {
        if (stateFieldsLoaded) return;
        stateFieldsLoaded = true;
        try {
            stateSpecsField = ColorStateList.class.getDeclaredField("mStateSpecs");
            stateSpecsField.setAccessible(true);
            stateColorsField = ColorStateList.class.getDeclaredField("mColors");
            stateColorsField.setAccessible(true);
        } catch (Throwable ignored) {
            stateSpecsField = null;
            stateColorsField = null;
        }
    }

    private static int remapColor(int color, Palette old, Palette target) {
        if (color == old.primary) return target.primary;
        // old.onPrimary часто белый: глобально его не трогаем, иначе побелеет
        // весь обычный текст. Иконку FAB красим отдельно в MainActivity.
        if (color == old.primaryContainer) return target.primaryContainer;
        if (color == old.onPrimaryContainer) return target.onPrimaryContainer;
        if (color == old.background) return target.background;
        if (color == old.surfaceCard) return target.surfaceCard;
        if (color == old.surfaceVariant) return target.surfaceVariant;
        if (color == old.onSurface) return target.onSurface;
        if (color == old.onSurfaceVariant) return target.onSurfaceVariant;
        if (color == old.outline) return target.outline;
        if (color == old.outlineVariant) return target.outlineVariant;
        if (color == old.divider) return target.divider;
        if (color == old.ripple) return target.ripple;
        if (color == old.error) return target.error;
        if (color == old.onError) return target.onError;
        return color;
    }

    private static double contrastRatio(int first, int second) {
        double a = relativeLuminance(first);
        double b = relativeLuminance(second);
        double lighter = Math.max(a, b);
        double darker = Math.min(a, b);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double relativeLuminance(int color) {
        double r = channel(Color.red(color));
        double g = channel(Color.green(color));
        double b = channel(Color.blue(color));
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double channel(int value) {
        double v = value / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

    private static int hsl(float hue, float saturation, float lightness) {
        float h = ((hue % 360f) + 360f) % 360f;
        float s = clamp(saturation, 0f, 1f);
        float l = clamp(lightness, 0f, 1f);
        float c = (1f - Math.abs(2f * l - 1f)) * s;
        float x = c * (1f - Math.abs((h / 60f) % 2f - 1f));
        float m = l - c / 2f;
        float r;
        float g;
        float b;
        if (h < 60f) {
            r = c; g = x; b = 0f;
        } else if (h < 120f) {
            r = x; g = c; b = 0f;
        } else if (h < 180f) {
            r = 0f; g = c; b = x;
        } else if (h < 240f) {
            r = 0f; g = x; b = c;
        } else if (h < 300f) {
            r = x; g = 0f; b = c;
        } else {
            r = c; g = 0f; b = x;
        }
        return Color.rgb(
                Math.round((r + m) * 255f),
                Math.round((g + m) * 255f),
                Math.round((b + m) * 255f));
    }

    private static float[] hslOf(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color | 0xFF000000, hsv);
        float lightness = hsv[2] * (1f - hsv[1] / 2f);
        float saturation = (lightness <= 0f || lightness >= 1f)
                ? 0f
                : (hsv[2] - lightness) / Math.min(lightness, 1f - lightness);
        return new float[]{hsv[0], clamp(saturation, 0f, 1f), lightness};
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    /** Полная палитра приложения, выведенная из одного акцентного цвета. */
    private static final class Palette {
        final int primary;
        final int onPrimary;
        final int primaryContainer;
        final int onPrimaryContainer;
        final int background;
        final int surfaceCard;
        final int surfaceVariant;
        final int onSurface;
        final int onSurfaceVariant;
        final int outline;
        final int outlineVariant;
        final int divider;
        final int ripple;
        final int error;
        final int onError;

        Palette(int primary, int onPrimary, int primaryContainer, int onPrimaryContainer,
                int background, int surfaceCard, int surfaceVariant,
                int onSurface, int onSurfaceVariant, int outline, int outlineVariant,
                int divider, int ripple, int error, int onError) {
            this.primary = primary;
            this.onPrimary = onPrimary;
            this.primaryContainer = primaryContainer;
            this.onPrimaryContainer = onPrimaryContainer;
            this.background = background;
            this.surfaceCard = surfaceCard;
            this.surfaceVariant = surfaceVariant;
            this.onSurface = onSurface;
            this.onSurfaceVariant = onSurfaceVariant;
            this.outline = outline;
            this.outlineVariant = outlineVariant;
            this.divider = divider;
            this.ripple = ripple;
            this.error = error;
            this.onError = onError;
        }

        static Palette generate(int seed, boolean dark, int error, int onError) {
            float[] seedHsl = hslOf(seed);
            float hue = seedHsl[0];
            float saturation = seedHsl[1];
            float lightness = seedHsl[2];
            boolean gray = saturation < 0.08f;

            float primaryL = dark
                    ? clamp(lightness, 0.74f, 0.88f)
                    : clamp(lightness, 0.30f, 0.40f);
            float primaryS = gray ? 0f : clamp(saturation, 0.32f, 0.90f);
            int primary = hsl(hue, primaryS, primaryL);

            // Контейнер заметно отличается от поверхности и от primary.
            float containerL = dark ? 0.30f : 0.84f;
            float containerS = gray ? 0f : clamp(saturation, 0.34f, 0.66f);
            int container = hsl(hue, containerS, containerL);

            float bgS = gray ? 0f : clamp(saturation * 0.30f, 0.08f, 0.20f);
            int background = hsl(hue, bgS, dark ? 0.075f : 0.972f);

            // Небольшой сдвиг оттенка не даёт поверхностям слиться.
            float cardHue = hue + (dark ? 8f : 4f);
            float cardS = gray ? 0f : clamp(saturation * 0.28f, 0.07f, 0.18f);
            int surfaceCard = hsl(cardHue, cardS, dark ? 0.135f : 0.995f);

            float variantHue = hue - (dark ? 8f : 6f);
            float variantS = gray ? 0f : clamp(saturation * 0.36f, 0.09f, 0.22f);
            int surfaceVariant = hsl(variantHue, variantS, dark ? 0.215f : 0.925f);

            float onS = gray ? 0f : clamp(saturation * 0.15f, 0.02f, 0.10f);
            int onSurface = hsl(hue, onS, dark ? 0.945f : 0.125f);

            float onVariantS = gray ? 0f : clamp(saturation * 0.22f, 0.03f, 0.14f);
            int onSurfaceVariant = hsl(hue, onVariantS, dark ? 0.74f : 0.40f);

            float outlineS = gray ? 0f : clamp(saturation * 0.24f, 0.04f, 0.16f);
            int outline = hsl(hue + 4f, outlineS, dark ? 0.56f : 0.52f);

            float outlineVariantS = gray ? 0f : clamp(saturation * 0.26f, 0.05f, 0.18f);
            int outlineVariant = hsl(variantHue, outlineVariantS, dark ? 0.36f : 0.80f);

            int divider = withAlpha(outlineVariant, dark ? 0x33 : 0x1F);
            int ripple = withAlpha(primary, dark ? 0x33 : 0x1F);

            return new Palette(
                    primary, contrastOn(primary), container, contrastOn(container),
                    background, surfaceCard, surfaceVariant,
                    onSurface, onSurfaceVariant, outline, outlineVariant,
                    divider, ripple, error, onError);
        }

        Integer attr(int attr) {
            if (attr == R.attr.notesPrimary
                    || attr == android.R.attr.colorAccent
                    || attr == android.R.attr.colorControlActivated) {
                return primary;
            }
            if (attr == R.attr.notesOnPrimary) return onPrimary;
            if (attr == R.attr.notesPrimaryContainer) return primaryContainer;
            if (attr == R.attr.notesOnPrimaryContainer) return onPrimaryContainer;
            if (attr == R.attr.notesBackground || attr == android.R.attr.colorBackground) {
                return background;
            }
            if (attr == R.attr.notesSurfaceCard) return surfaceCard;
            if (attr == R.attr.notesSurfaceVariant) return surfaceVariant;
            if (attr == R.attr.notesOnSurface
                    || attr == android.R.attr.textColorPrimary) {
                return onSurface;
            }
            if (attr == R.attr.notesOnSurfaceVariant
                    || attr == android.R.attr.textColorSecondary
                    || attr == android.R.attr.textColorHint
                    || attr == android.R.attr.colorControlNormal) {
                return onSurfaceVariant;
            }
            if (attr == R.attr.notesOutline) return outline;
            if (attr == R.attr.notesOutlineVariant) return outlineVariant;
            if (attr == R.attr.notesDivider) return divider;
            if (attr == R.attr.notesRipple
                    || attr == android.R.attr.colorControlHighlight) {
                return ripple;
            }
            if (attr == R.attr.notesError) return error;
            if (attr == R.attr.notesOnError) return onError;
            return null;
        }
    }
}
