package com.hexas1x.notes;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.Random;

/** Экран рисования; результат возвращается путём к PNG в files/images. */
public class DrawingActivity extends Activity {

    public static final String EXTRA_DRAWING_PATH = "drawing_path";

    private static final float[] WIDTHS_DP = {3f, 6f, 12f, 24f};

    private DrawingView drawingView;
    private ImageButton penButton;
    private ImageButton eraserButton;
    private TextView widthIndicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drawing);
        Ui.applyInsets(findViewById(R.id.root));

        drawingView = findViewById(R.id.drawing_view);
        penButton = findViewById(R.id.btn_pen);
        eraserButton = findViewById(R.id.btn_eraser);
        widthIndicator = findViewById(R.id.width_indicator);

        drawingView.setStrokeWidth(Ui.dp(this, 4));
        drawingView.setStrokeColor(ThemeManager.color(this, R.attr.notesOnSurface));
        updateWidthIndicator();

        Ui.tap(findViewById(R.id.btn_back), v -> finish());
        Ui.tap(findViewById(R.id.btn_undo), v -> drawingView.undo());
        Ui.tap(findViewById(R.id.btn_redo), v -> drawingView.redo());
        Ui.tap(findViewById(R.id.btn_clear), v -> drawingView.clearCanvas());
        Ui.tap(findViewById(R.id.btn_save), v -> save());

        Ui.tap(penButton, v -> setEraser(false));
        Ui.tap(eraserButton, v -> setEraser(true));
        Ui.tap(findViewById(R.id.btn_width), v -> cycleWidth());
        setupColors();
        updateToolButtons();
    }

    private void setupColors() {
        int[] ids = {
                R.id.color_0, R.id.color_1, R.id.color_2, R.id.color_3, R.id.color_4,
                R.id.color_5, R.id.color_6, R.id.color_7, R.id.color_8, R.id.color_9
        };
        // Оранжевый по умолчанию больше не зашит: его место занимает акцент.
        int[] colors = {
                Color.BLACK, Color.WHITE,
                ThemeManager.color(this, R.attr.notesError),
                ThemeManager.color(this, R.attr.notesPrimary),
                ThemeManager.color(this, R.attr.notesPrimaryContainer),
                0xFF006D3B, 0xFF0061A4, 0xFF6750A4, 0xFFB3261E, 0xFF006A6A
        };
        for (int i = 0; i < ids.length && i < colors.length; i++) {
            final int color = colors[i];
            View swatch = findViewById(ids[i]);
            swatch.setBackgroundTintList(ColorStateList.valueOf(color));
            swatch.setOnClickListener(v -> {
                Ui.haptic(v);
                drawingView.setStrokeColor(color);
                drawingView.setEraser(false);
                updateToolButtons();
            });
        }
    }

    private void cycleWidth() {
        float current = drawingView.getStrokeWidth();
        int index = 0;
        for (int i = 0; i < WIDTHS_DP.length; i++) {
            if (Math.abs(Ui.dp(this, WIDTHS_DP[i]) - current) < 0.5f) index = i;
        }
        drawingView.setStrokeWidth(Ui.dp(this, WIDTHS_DP[(index + 1) % WIDTHS_DP.length]));
        updateWidthIndicator();
    }

    private void updateWidthIndicator() {
        if (widthIndicator != null) {
            widthIndicator.setText(Math.round(drawingView.getStrokeWidth()) + " px");
        }
    }

    private void setEraser(boolean eraser) {
        drawingView.setEraser(eraser);
        updateToolButtons();
    }

    private void updateToolButtons() {
        int active = ThemeManager.color(this, R.attr.notesPrimaryContainer);
        int inactive = ThemeManager.color(this, R.attr.notesSurfaceVariant);
        penButton.setBackgroundTintList(ColorStateList.valueOf(
                drawingView.isEraser() ? inactive : active));
        eraserButton.setBackgroundTintList(ColorStateList.valueOf(
                drawingView.isEraser() ? active : inactive));
    }

    private void save() {
        File dir = new File(getFilesDir(), "images");
        if (!dir.exists() && !dir.mkdirs()) {
            Toast.makeText(this, R.string.draw_save_error, Toast.LENGTH_SHORT).show();
            return;
        }
        File out = new File(dir, "img_draw_" + System.currentTimeMillis() + "_"
                + (Math.abs(new Random().nextInt(9000)) + 1000) + ".png");
        if (!drawingView.savePng(out)) {
            Toast.makeText(this, R.string.draw_save_error, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent result = new Intent();
        result.putExtra(EXTRA_DRAWING_PATH, out.getAbsolutePath());
        setResult(RESULT_OK, result);
        finish();
    }
}
