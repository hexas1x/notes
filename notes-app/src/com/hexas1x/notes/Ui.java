package com.hexas1x.notes;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowInsets;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class Ui {
    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Лёгкий тактильный отклик (короткая вибрация) для нажимаемых элементов. */
    public static void haptic(View view) {
        haptic(view, HapticFeedbackConstants.VIRTUAL_KEY);
    }

    /** Тактильный отклик заданного типа; тихо игнорирует недоступные устройства. */
    public static void haptic(View view, int type) {
        if (view == null) return;
        try {
            view.performHapticFeedback(type);
        } catch (Exception ignored) {
        }
    }

    /**
     * Навесить клик-обработчик с тактильным откликом.
     * Анимация нажатия берётся из stateListAnimator элемента, здесь только вибрация.
     */
    public static void tap(View view, View.OnClickListener listener) {
        if (view == null) return;
        view.setHapticFeedbackEnabled(true);
        view.setOnClickListener(v -> {
            haptic(v);
            listener.onClick(v);
        });
    }

    @SuppressWarnings("deprecation")
    public static void applyInsets(View root) {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                top = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.ime()).top;
                bottom = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.ime()).bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(0, top, 0, bottom);
            return insets;
        });
        BackgroundManager.apply(root);
        // Сразу перекрашиваем статические элементы, чтобы не было вспышки
        // базовой (оранжевой) темы до первого кадра.
        ThemeManager.applyAccent(root);
        root.post(() -> ThemeManager.applyAccent(root));
        root.requestApplyInsets();
    }

    public static void setStartIcon(TextView view, int drawableRes, int sizeDp) {
        Drawable drawable = view.getContext().getDrawable(drawableRes);
        if (drawable != null) {
            int size = dp(view.getContext(), sizeDp);
            drawable.setBounds(0, 0, size, size);
        }
        view.setCompoundDrawablesRelative(drawable, null, null, null);
    }

    public static String formatDate(long millis) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);

        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
        if (sameDay(now, then)) {
            return "Сегодня, " + time;
        }

        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(yesterday, then)) {
            return "Вчера, " + time;
        }

        Locale ru = new Locale("ru", "RU");
        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) {
            return new SimpleDateFormat("d MMM, HH:mm", ru).format(new Date(millis));
        }
        return new SimpleDateFormat("d MMM yyyy", ru).format(new Date(millis));
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
