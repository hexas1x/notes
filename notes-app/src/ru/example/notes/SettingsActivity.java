package ru.example.notes;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private static final int REQUEST_WALLPAPER = 3001;

    private static final int[] ITEM_IDS = {
            R.id.accent_orange,
            R.id.accent_blue,
            R.id.accent_green,
            R.id.accent_purple,
            R.id.accent_pink,
            R.id.accent_teal,
            R.id.accent_amber,
            R.id.accent_indigo,
            R.id.accent_cyan,
            R.id.accent_lime
    };

    private static final int[] RING_IDS = {
            R.id.ring_orange,
            R.id.ring_blue,
            R.id.ring_green,
            R.id.ring_purple,
            R.id.ring_pink,
            R.id.ring_teal,
            R.id.ring_amber,
            R.id.ring_indigo,
            R.id.ring_cyan,
            R.id.ring_lime
    };

    private static final int[] DOT_IDS = {
            R.id.dot_orange,
            R.id.dot_blue,
            R.id.dot_green,
            R.id.dot_purple,
            R.id.dot_pink,
            R.id.dot_teal,
            R.id.dot_amber,
            R.id.dot_indigo,
            R.id.dot_cyan,
            R.id.dot_lime
    };

    private static final int[] CHECK_IDS = {
            R.id.check_orange,
            R.id.check_blue,
            R.id.check_green,
            R.id.check_purple,
            R.id.check_pink,
            R.id.check_teal,
            R.id.check_amber,
            R.id.check_indigo,
            R.id.check_cyan,
            R.id.check_lime
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        Ui.applyInsets(findViewById(R.id.root));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        setupThemeRows();
        setupAccents();
        setupSearchRow();
        setupWallpaperRows();
        playEntrance();
    }

    private void setupThemeRows() {
        boolean dark = ThemeManager.isDark(this);
        ((RadioButton) findViewById(R.id.radio_light)).setChecked(!dark);
        ((RadioButton) findViewById(R.id.radio_dark)).setChecked(dark);

        findViewById(R.id.row_light).setOnClickListener(v -> selectTheme(false));
        findViewById(R.id.row_dark).setOnClickListener(v -> selectTheme(true));
    }

    private void selectTheme(boolean dark) {
        if (ThemeManager.isDark(this) == dark) return;
        ThemeManager.setDark(this, dark);
        recreate();
    }

    private void setupAccents() {
        String selected = ThemeManager.accent(this);

        for (int i = 0; i < ThemeManager.ACCENTS.length; i++) {
            final String accent = ThemeManager.ACCENTS[i];
            int color = ThemeManager.accentPreviewColor(this, accent);

            View dot = findViewById(DOT_IDS[i]);
            dot.setBackgroundTintList(ColorStateList.valueOf(color));

            ImageView check = findViewById(CHECK_IDS[i]);
            check.setColorFilter(ThemeManager.contrastOn(color));

            boolean active = accent.equals(selected);
            check.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            findViewById(RING_IDS[i]).setVisibility(active ? View.VISIBLE : View.GONE);
            findViewById(ITEM_IDS[i]).setOnClickListener(v -> selectAccent(accent));
        }
    }

    private void selectAccent(String accent) {
        if (accent.equals(ThemeManager.accent(this))) return;
        ThemeManager.setAccent(this, accent);
        recreate();
    }

    private void setupSearchRow() {
        Switch toggle = findViewById(R.id.switch_search);
        View row = findViewById(R.id.row_search);
        toggle.setChecked(AppSettings.isSearchEnabled(this));
        applySwitchTints(toggle);

        View.OnClickListener listener = v -> {
            boolean enabled = !AppSettings.isSearchEnabled(this);
            AppSettings.setSearchEnabled(this, enabled);
            toggle.setChecked(enabled);
        };
        row.setOnClickListener(listener);
        toggle.setOnClickListener(listener);
    }

    private void setupWallpaperRows() {
        Switch toggle = findViewById(R.id.switch_wallpaper);
        View row = findViewById(R.id.row_wallpaper);
        toggle.setChecked(BackgroundManager.isEnabled(this));
        applySwitchTints(toggle);

        View.OnClickListener listener = v -> {
            boolean enabled = !BackgroundManager.isEnabled(this);
            BackgroundManager.setEnabled(this, enabled);
            toggle.setChecked(enabled);
            updateWallpaperRows();
            applyWallpaper();
        };
        row.setOnClickListener(listener);
        toggle.setOnClickListener(listener);

        findViewById(R.id.btn_pick_wallpaper).setOnClickListener(v -> pickWallpaper());

        Switch scrimToggle = findViewById(R.id.switch_wallpaper_scrim);
        scrimToggle.setChecked(BackgroundManager.isScrimEnabled(this));
        applySwitchTints(scrimToggle);
        View.OnClickListener scrimListener = v -> {
            boolean scrim = !BackgroundManager.isScrimEnabled(this);
            BackgroundManager.setScrimEnabled(this, scrim);
            scrimToggle.setChecked(scrim);
            applyWallpaper();
        };
        findViewById(R.id.row_wallpaper_scrim).setOnClickListener(scrimListener);
        scrimToggle.setOnClickListener(scrimListener);

        updateWallpaperRows();
    }

    private void updateWallpaperRows() {
        boolean enabled = BackgroundManager.isEnabled(this);
        findViewById(R.id.row_wallpaper_source).setVisibility(enabled ? View.VISIBLE : View.GONE);
        findViewById(R.id.row_wallpaper_scrim).setVisibility(enabled ? View.VISIBLE : View.GONE);

        String source = BackgroundManager.wallpaperSource(this);
        ((android.widget.TextView) findViewById(R.id.wallpaper_source)).setText(
                source.isEmpty() ? getString(R.string.wallpaper_no_source) : source);
    }

    private void pickWallpaper() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("image/*");
        pick.putExtra(Intent.EXTRA_MIME_TYPES, BackgroundManager.SUPPORTED_MIME_TYPES);
        pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(pick, REQUEST_WALLPAPER);
        } catch (Exception e) {
            Toast.makeText(this, R.string.wallpaper_invalid, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_WALLPAPER || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) {
            Toast.makeText(this, R.string.wallpaper_invalid, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
        String source = displayPath(uri);
        if (!BackgroundManager.setWallpaperImage(this, uri, source)) {
            Toast.makeText(this, R.string.wallpaper_invalid, Toast.LENGTH_SHORT).show();
            return;
        }
        BackgroundManager.setEnabled(this, true);
        updateWallpaperRows();
        applyWallpaper();
    }

    private String displayPath(Uri uri) {
        return uri.toString();
    }

    private void applyWallpaper() {
        BackgroundManager.apply(findViewById(R.id.root));
    }

    private void applySwitchTints(Switch toggle) {
        int primary = ThemeManager.color(this, R.attr.notesPrimary);
        int onPrimary = ThemeManager.color(this, R.attr.notesOnPrimary);
        int surfaceVariant = ThemeManager.color(this, R.attr.notesSurfaceVariant);
        int outline = ThemeManager.color(this, R.attr.notesOutline);

        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        toggle.setThumbTintList(new ColorStateList(
                states, new int[]{onPrimary, outline}));
        toggle.setTrackTintList(new ColorStateList(
                states, new int[]{primary, surfaceVariant}));
    }

    private void playEntrance() {
        View content = findViewById(R.id.settings_content);
        content.setAlpha(0f);
        content.setTranslationY(Ui.dp(this, 16));
        content.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(60)
                .setDuration(300)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        View back = findViewById(R.id.btn_back);
        back.setAlpha(0f);
        back.setTranslationX(-Ui.dp(this, 10));
        back.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(240)
                .start();
    }
}
