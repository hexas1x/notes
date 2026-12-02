package com.hexas1x.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Диалог выбора произвольного RGB-цвета: холст + HEX + RGB(r,g,b). */
public final class ColorPickerDialog {
    public interface OnColorPicked {
        void onColorPicked(int color);
    }

    private static final Pattern RGB_PATTERN = Pattern.compile(
            "^\\s*(?:rgba?\\s*\\()?\\s*\\(?\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*(?:,\\s*[^)]+)?\\)?\\s*$",
            Pattern.CASE_INSENSITIVE);

    private ColorPickerDialog() {
    }

    public static void show(Activity activity, int initialColor, OnColorPicked callback) {
        int padding = Ui.dp(activity, 20);
        int gap = Ui.dp(activity, 12);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);

        ColorPickerView picker = new ColorPickerView(activity);
        picker.setColor(initialColor);
        root.addView(picker, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 220)));

        // Превью выбранного цвета.
        View preview = new View(activity);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 34));
        previewParams.topMargin = gap;
        root.addView(preview, previewParams);

        EditText hexInput = new AccentEditText(activity);
        hexInput.setHint(activity.getString(R.string.color_hex_hint));
        hexInput.setSingleLine(true);
        hexInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        hexInput.setText(colorHex(initialColor));
        LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hexParams.topMargin = gap;
        root.addView(hexInput, hexParams);

        EditText rgbInput = new AccentEditText(activity);
        rgbInput.setHint(activity.getString(R.string.color_rgb_hint));
        rgbInput.setSingleLine(true);
        rgbInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        rgbInput.setText(colorRgb(initialColor));
        LinearLayout.LayoutParams rgbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rgbParams.topMargin = Ui.dp(activity, 8);
        root.addView(rgbInput, rgbParams);

        TextView hint = new TextView(activity);
        hint.setText(activity.getString(R.string.color_input_hint));
        hint.setTextColor(ThemeManager.color(activity, R.attr.notesOnSurfaceVariant));
        hint.setTextSize(12f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = Ui.dp(activity, 8);
        root.addView(hint, hintParams);

        final boolean[] updating = new boolean[]{false};

        picker.setOnColorChangedListener((color, committed) -> {
            if (updating[0]) return;
            updating[0] = true;
            preview.setBackgroundColor(color);
            hexInput.setText(colorHex(color));
            rgbInput.setText(colorRgb(color));
            updating[0] = false;
        });
        preview.setBackgroundColor(picker.getColor());

        hexInput.addTextChangedListener(new SimpleWatcher(() -> {
            if (updating[0]) return;
            Integer parsed = parseHex(hexInput.getText().toString());
            if (parsed != null) {
                updating[0] = true;
                picker.setColor(parsed);
                preview.setBackgroundColor(parsed);
                updating[0] = false;
            }
        }));

        rgbInput.addTextChangedListener(new SimpleWatcher(() -> {
            if (updating[0]) return;
            Integer parsed = parseRgb(rgbInput.getText().toString());
            if (parsed != null) {
                updating[0] = true;
                picker.setColor(parsed);
                preview.setBackgroundColor(parsed);
                updating[0] = false;
            }
        }));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.color_picker_title)
                .setView(root)
                .setPositiveButton(R.string.apply, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> Ui.tap(dialog.getButton(AlertDialog.BUTTON_POSITIVE), v -> {
            Integer color = resolveTypedColor(picker, hexInput, rgbInput);
            if (color == null) {
                Toast.makeText(activity, R.string.invalid_color, Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            callback.onColorPicked(color | 0xFF000000);
        }));

        dialog.show();
        ThemeManager.applyAccent(dialog);
    }

    /** Приоритет текстового ввода, если он валиден; иначе цвет с холста. */
    private static Integer resolveTypedColor(ColorPickerView picker, EditText hexInput, EditText rgbInput) {
        Integer rgb = parseRgb(rgbInput.getText().toString());
        if (rgb != null && !rgbInput.getText().toString().trim().equals(colorRgb(picker.getColor()))) return rgb;
        Integer hex = parseHex(hexInput.getText().toString());
        if (hex != null && !hexInput.getText().toString().trim().equals(colorHex(picker.getColor()))) return hex;
        if (rgb != null) return rgb;
        if (hex != null) return hex;
        return picker.getColor();
    }

    public static Integer parseHex(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        if (s.isEmpty()) return null;
        // Допускаем #RGB, #ARGB, #RRGGBB, #AARRGGBB.
        if (s.length() == 3 || s.length() == 4 || s.length() == 6 || s.length() == 8) {
            try {
                return Color.parseColor("#" + s) | 0xFF000000;
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    public static Integer parseRgb(String raw) {
        if (raw == null) return null;
        Matcher m = RGB_PATTERN.matcher(raw.trim());
        if (!m.matches()) return null;
        int r = Integer.parseInt(m.group(1));
        int g = Integer.parseInt(m.group(2));
        int b = Integer.parseInt(m.group(3));
        if (r > 255 || g > 255 || b > 255) return null;
        return Color.argb(255, r, g, b);
    }

    public static String colorHex(int color) {
        return String.format(Locale.ROOT, "#%06X", color & 0x00FFFFFF);
    }

    public static String colorRgb(int color) {
        return "(" + Color.red(color) + ", " + Color.green(color) + ", " + Color.blue(color) + ")";
    }

    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable runnable;

        SimpleWatcher(Runnable runnable) {
            this.runnable = runnable;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

        @Override public void afterTextChanged(Editable s) { runnable.run(); }
    }
}
