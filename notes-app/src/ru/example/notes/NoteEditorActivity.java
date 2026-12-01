package ru.example.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Html;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ImageSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class NoteEditorActivity extends Activity {
    public static final String EXTRA_NOTE_ID = "note_id";
    public static final String EXTRA_INITIAL_FOLDER_ID = "initial_folder_id";

    private static final int REQUEST_PICK_IMAGE = 1001;
    private static final int REQUEST_DRAWING = 1002;
    private static final long SAVE_DELAY_MS = 600L;
    private static final int NEW_NOTE_WARNING_LENGTH = 100;

    private static final String STATE_NOTE_ID = "state_note_id";
    private static final String STATE_CREATED = "state_created";
    private static final String STATE_IS_NEW = "state_is_new";
    private static final String STATE_FOLDER_ID = "state_folder_id";

    private static final int STATUS_NONE = 0;
    private static final int STATUS_SAVING = 1;
    private static final int STATUS_SAVED = 2;

    private NotesDb db;
    private EditText titleEdit;
    private EditText bodyEdit;
    private TextView status;
    private TextView folderNameView;

    private long noteId;
    private long folderId;
    private boolean isNew;
    private boolean created;
    private boolean loading;
    private boolean deleted;
    private boolean dirty;
    private int statusState = STATUS_NONE;
    private int formatStart = -1;
    private int formatEnd = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable saveRunnable = this::saveNow;
    private ValueAnimator scrollAnimator;

    private final TextWatcher watcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            if (!loading && !deleted) {
                scheduleSave();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);
        Ui.applyInsets(findViewById(R.id.root));

        db = new NotesDb(this);
        titleEdit = findViewById(R.id.title);
        bodyEdit = findViewById(R.id.body);
        status = findViewById(R.id.status);
        folderNameView = findViewById(R.id.folder_name);

        long intentNoteId = getIntent().getLongExtra(EXTRA_NOTE_ID, 0);
        long intentFolderId = getIntent().getLongExtra(EXTRA_INITIAL_FOLDER_ID, 0);
        if (savedInstanceState != null) {
            noteId = savedInstanceState.getLong(STATE_NOTE_ID, intentNoteId);
            isNew = savedInstanceState.getBoolean(STATE_IS_NEW, intentNoteId == 0);
            created = savedInstanceState.getBoolean(STATE_CREATED, noteId != 0);
            folderId = savedInstanceState.getLong(STATE_FOLDER_ID, intentFolderId);
            if (noteId != 0) created = true;
        } else {
            noteId = intentNoteId;
            isNew = noteId == 0;
            created = noteId != 0;
            folderId = intentFolderId;
        }

        if (noteId != 0) {
            Note note = db.get(noteId);
            if (note == null) {
                finish();
                return;
            }
            loadNote(note);
        }

        titleEdit.addTextChangedListener(watcher);
        bodyEdit.addTextChangedListener(watcher);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_image).setOnClickListener(v -> pickImage());
        findViewById(R.id.btn_draw).setOnClickListener(v ->
                startActivityForResult(new Intent(this, DrawingActivity.class), REQUEST_DRAWING));
        findViewById(R.id.btn_format).setOnClickListener(this::showFormatMenu);
        findViewById(R.id.btn_delete).setOnClickListener(v -> handleDeleteClick());
        findViewById(R.id.btn_delete).setContentDescription(getString(
                isNew ? R.string.delete_forever : R.string.delete_note));
        findViewById(R.id.folder_chip).setOnClickListener(v -> showFolderPicker());
        updateFolderChip();

        if (isNew) {
            titleEdit.requestFocus();
            titleEdit.postDelayed(() -> {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(titleEdit, InputMethodManager.SHOW_IMPLICIT);
                }
            }, 250);
        }

        playEntrance();
    }

    private void playEntrance() {
        View content = findViewById(R.id.content);
        content.setAlpha(0f);
        content.setTranslationY(Ui.dp(this, 18));
        content.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(70)
                .setDuration(320)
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

        animateAction(findViewById(R.id.btn_format), 30);
        animateAction(findViewById(R.id.btn_image), 50);
        animateAction(findViewById(R.id.btn_delete), 80);
    }

    private void animateAction(View view, long delay) {
        view.setAlpha(0f);
        view.setTranslationX(Ui.dp(this, 10));
        view.animate()
                .alpha(1f)
                .translationX(0f)
                .setStartDelay(delay)
                .setDuration(240)
                .start();
    }

    @SuppressWarnings("deprecation")
    private void loadNote(Note note) {
        loading = true;
        folderId = note.folderId;
        titleEdit.setText(note.title);
        int maxWidth = maxImageWidth();
        Spanned content = Html.fromHtml(note.content == null ? "" : note.content, source -> {
            Drawable drawable = ImageUtils.loadDrawable(this, source, maxWidth);
            if (drawable != null) {
                drawable.setBounds(0, 0,
                        drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
            }
            return drawable;
        }, null);
        bodyEdit.setText(content);
        bodyEdit.setSelection(0);
        loading = false;
        showStatus(STATUS_SAVED);
    }

    private void updateFolderChip() {
        Folder folder = folderId == 0 ? null : db.getFolder(folderId);
        if (folderId != 0 && folder == null) {
            folderId = 0;
        }
        folderNameView.setText(folder == null
                ? getString(R.string.no_folder)
                : folder.name);
    }

    private void showFolderPicker() {
        final List<Folder> folders = db.getFolders();
        String[] names = new String[folders.size() + 1];
        names[0] = getString(R.string.no_folder);
        int checked = 0;
        for (int i = 0; i < folders.size(); i++) {
            names[i + 1] = folders.get(i).name;
            if (folders.get(i).id == folderId) {
                checked = i + 1;
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.choose_folder)
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    long id = which == 0 ? 0 : folders.get(which - 1).id;
                    d.dismiss();
                    if (id != folderId) {
                        setFolder(id);
                    }
                })
                .setNeutralButton(R.string.new_folder, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            dialog.dismiss();
            FolderDialogs.showCreate(this, db, name -> setFolder(db.insertFolder(name)));
        });
    }

    private void setFolder(long id) {
        folderId = id;
        updateFolderChip();
        scheduleSave();
    }

    private void scheduleSave() {
        dirty = true;
        showStatus(STATUS_SAVING);
        handler.removeCallbacks(saveRunnable);
        handler.postDelayed(saveRunnable, SAVE_DELAY_MS);
    }

    private void showStatus(int state) {
        if (state == STATUS_NONE) {
            statusState = STATUS_NONE;
            status.animate().cancel();
            if (status.getVisibility() == View.VISIBLE) {
                status.animate()
                        .alpha(0f)
                        .scaleX(0.9f)
                        .scaleY(0.9f)
                        .setDuration(140)
                        .withEndAction(() -> {
                            if (statusState == STATUS_NONE) {
                                status.setVisibility(View.INVISIBLE);
                            }
                        })
                        .start();
            }
            return;
        }

        boolean changed = state != statusState;
        statusState = state;
        status.animate().cancel();
        status.setVisibility(View.VISIBLE);

        if (state == STATUS_SAVING) {
            status.setText(R.string.saving);
            status.setTextColor(ThemeManager.color(this, R.attr.notesOnSurfaceVariant));
            status.setBackgroundTintList(
                    ColorStateList.valueOf(ThemeManager.color(this, R.attr.notesSurfaceVariant)));
        } else {
            status.setText(R.string.saved);
            status.setTextColor(ThemeManager.color(this, R.attr.notesOnPrimaryContainer));
            status.setBackgroundTintList(
                    ColorStateList.valueOf(ThemeManager.color(this, R.attr.notesPrimaryContainer)));
        }

        if (changed) {
            status.setAlpha(0f);
            status.setScaleX(0.85f);
            status.setScaleY(0.85f);
            status.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(state == STATUS_SAVED ? 240 : 170)
                    .setInterpolator(state == STATUS_SAVED
                            ? new OvershootInterpolator(1.6f)
                            : new DecelerateInterpolator())
                    .start();
        } else {
            status.setAlpha(1f);
            status.setScaleX(1f);
            status.setScaleY(1f);
        }
    }

    private void saveNow() {
        if (loading || deleted) return;
        handler.removeCallbacks(saveRunnable);
        if (!dirty) return;

        String title = titleEdit.getText().toString().trim();
        String html = currentHtml();

        boolean empty = title.isEmpty() && ImageUtils.isEmptyHtml(html);
        if (!created) {
            if (empty) {
                dirty = false;
                showStatus(STATUS_NONE);
                return;
            }
            Note note = new Note();
            note.title = title;
            note.content = html;
            note.updatedAt = System.currentTimeMillis();
            note.folderId = folderId;
            noteId = db.insert(note);
            created = true;
        } else {
            Note note = new Note(noteId, title, html, System.currentTimeMillis(), folderId);
            db.update(note);
        }
        dirty = false;
        showStatus(STATUS_SAVED);
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(
                    Intent.createChooser(intent, getString(R.string.add_image)),
                    REQUEST_PICK_IMAGE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.image_error, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_DRAWING) {
            if (resultCode == RESULT_OK && data != null) {
                String path = data.getStringExtra(DrawingActivity.EXTRA_DRAWING_PATH);
                if (path != null) insertImage(path);
            }
            return;
        }
        if (requestCode != REQUEST_PICK_IMAGE || resultCode != RESULT_OK || data == null) {
            return;
        }

        List<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            int count = data.getClipData().getItemCount();
            for (int i = 0; i < count; i++) {
                uris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }

        int added = 0;
        for (Uri uri : uris) {
            String path = ImageUtils.importImage(this, uri);
            if (path != null) {
                insertImage(path);
                added++;
            }
        }
        if (added == 0) {
            Toast.makeText(this, R.string.image_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void insertImage(String path) {
        Drawable drawable = ImageUtils.loadDrawable(this, path, maxImageWidth());
        if (drawable == null) return;

        Editable editable = bodyEdit.getText();
        int start = bodyEdit.getSelectionStart();
        if (start < 0 || start > editable.length()) {
            start = editable.length();
        }

        String prefix = (start > 0 && editable.charAt(start - 1) != '\n') ? "\n" : "";
        SpannableStringBuilder insert = new SpannableStringBuilder(prefix + "\uFFFC" + "\n");
        int imageIndex = prefix.length();
        insert.setSpan(new ImageSpan(drawable, path, ImageSpan.ALIGN_BOTTOM),
                imageIndex, imageIndex + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        editable.insert(start, insert);
        bodyEdit.setSelection(start + insert.length());
        bodyEdit.requestFocus();
        bodyEdit.setAlpha(0.75f);
        bodyEdit.animate().alpha(1f).setDuration(200).start();
        bodyEdit.postDelayed(this::scrollToCursor, 60);
        scheduleSave();
    }

    private void scrollToCursor() {
        Layout layout = bodyEdit.getLayout();
        if (layout == null) return;
        int end = Math.min(bodyEdit.getSelectionEnd(), layout.getText().length());
        int line = layout.getLineForOffset(Math.max(0, end));
        int y = layout.getLineTop(line);
        int target = Math.max(0, y - Ui.dp(this, 72));

        if (scrollAnimator != null) scrollAnimator.cancel();
        scrollAnimator = ValueAnimator.ofInt(bodyEdit.getScrollY(), target);
        scrollAnimator.setDuration(280);
        scrollAnimator.setInterpolator(new DecelerateInterpolator());
        scrollAnimator.addUpdateListener(
                animation -> bodyEdit.scrollTo(0, (int) animation.getAnimatedValue()));
        scrollAnimator.start();
    }

    private int maxImageWidth() {
        int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 48);
        return Math.max(Ui.dp(this, 120), width);
    }

    private String currentHtml() {
        try {
            String html = Html.toHtml(bodyEdit.getText());
            return html == null ? "" : html;
        } catch (Exception e) {
            return TextUtils.htmlEncode(bodyEdit.getText().toString()).replace("\n", "<br>");
        }
    }

    private void showFormatMenu(View anchor) {
        Editable text = bodyEdit.getText();
        int len = text.length();
        int start = bodyEdit.getSelectionStart();
        int end = bodyEdit.getSelectionEnd();
        if (start < 0) start = 0;
        if (end < 0) end = 0;
        if (start > end) {
            int tmp = start;
            start = end;
            end = tmp;
        }
        start = Math.min(start, len);
        end = Math.min(end, len);
        if (start == end) {
            int[] word = expandToWord(text, start);
            start = word[0];
            end = word[1];
        }
        formatStart = start;
        formatEnd = end;

        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_format, null);
        PopupWindow popup = new PopupWindow(
                popupView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(Ui.dp(this, 8));
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);

        popupView.findViewById(R.id.fmt_bold).setOnClickListener(v -> toggleStyle(Typeface.BOLD));
        popupView.findViewById(R.id.fmt_italic).setOnClickListener(v -> toggleStyle(Typeface.ITALIC));
        popupView.findViewById(R.id.fmt_underline).setOnClickListener(v -> toggleSimple(UnderlineSpan.class, new UnderlineSpan()));
        popupView.findViewById(R.id.fmt_strike).setOnClickListener(v -> toggleSimple(StrikethroughSpan.class, new StrikethroughSpan()));

        popupView.findViewById(R.id.size_small).setOnClickListener(v -> setTextSize(0.85f));
        popupView.findViewById(R.id.size_normal).setOnClickListener(v -> setTextSize(1.0f));
        popupView.findViewById(R.id.size_large).setOnClickListener(v -> setTextSize(1.2f));
        popupView.findViewById(R.id.size_xlarge).setOnClickListener(v -> setTextSize(1.4f));

        popupView.findViewById(R.id.font_sans).setOnClickListener(v -> setFont("sans-serif"));
        popupView.findViewById(R.id.font_serif).setOnClickListener(v -> setFont("serif"));
        popupView.findViewById(R.id.font_mono).setOnClickListener(v -> setFont("monospace"));
        popupView.findViewById(R.id.font_condensed).setOnClickListener(v -> setFont("sans-serif-condensed"));

        popupView.findViewById(R.id.fmt_clear).setOnClickListener(v -> clearFormatting());

        popup.showAsDropDown(anchor, 0, Ui.dp(this, 8), Gravity.END);
    }

    private int[] expandToWord(CharSequence text, int pos) {
        int len = text.length();
        int s = Math.max(0, Math.min(pos, len));
        int e = s;
        while (s > 0 && isWordChar(text.charAt(s - 1))) s--;
        while (e < len && isWordChar(text.charAt(e))) e++;
        return new int[]{s, e};
    }

    private boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '-';
    }

    private void toggleStyle(int style) {
        Editable text = bodyEdit.getText();
        if (!hasFormatSelection(text)) return;
        int start = formatStart;
        int end = formatEnd;

        boolean active = false;
        StyleSpan[] spans = text.getSpans(start, end, StyleSpan.class);
        for (StyleSpan span : spans) {
            if (span.getStyle() == style
                    && text.getSpanStart(span) <= start
                    && text.getSpanEnd(span) >= end) {
                active = true;
            }
        }
        for (StyleSpan span : spans) {
            if (span.getStyle() == style) {
                text.removeSpan(span);
            }
        }
        if (!active) {
            text.setSpan(new StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        afterFormatChanged();
    }

    private void toggleSimple(Class<?> spanClass, Object span) {
        Editable text = bodyEdit.getText();
        if (!hasFormatSelection(text)) return;
        int start = formatStart;
        int end = formatEnd;

        boolean active = false;
        Object[] spans = text.getSpans(start, end, spanClass);
        for (Object existing : spans) {
            if (text.getSpanStart(existing) <= start && text.getSpanEnd(existing) >= end) {
                active = true;
            }
        }
        for (Object existing : spans) {
            text.removeSpan(existing);
        }
        if (!active) {
            text.setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        afterFormatChanged();
    }

    private void setTextSize(float proportion) {
        Editable text = bodyEdit.getText();
        if (!hasFormatSelection(text)) return;
        int start = formatStart;
        int end = formatEnd;

        RelativeSizeSpan[] spans = text.getSpans(start, end, RelativeSizeSpan.class);
        for (RelativeSizeSpan span : spans) {
            text.removeSpan(span);
        }
        if (Math.abs(proportion - 1.0f) > 0.001f) {
            text.setSpan(new RelativeSizeSpan(proportion), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        afterFormatChanged();
    }

    private void setFont(String family) {
        Editable text = bodyEdit.getText();
        if (!hasFormatSelection(text)) return;
        int start = formatStart;
        int end = formatEnd;

        TypefaceSpan[] spans = text.getSpans(start, end, TypefaceSpan.class);
        for (TypefaceSpan span : spans) {
            text.removeSpan(span);
        }
        if (family != null && !family.isEmpty()) {
            text.setSpan(new TypefaceSpan(family), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        afterFormatChanged();
    }

    private void clearFormatting() {
        Editable text = bodyEdit.getText();
        if (!hasFormatSelection(text)) return;
        int start = formatStart;
        int end = formatEnd;

        Object[] spans = text.getSpans(start, end, Object.class);
        for (Object span : spans) {
            if (span instanceof StyleSpan
                    || span instanceof UnderlineSpan
                    || span instanceof StrikethroughSpan
                    || span instanceof RelativeSizeSpan
                    || span instanceof TypefaceSpan) {
                text.removeSpan(span);
            }
        }
        afterFormatChanged();
    }

    private boolean hasFormatSelection(Editable text) {
        int len = text.length();
        int start = Math.max(0, Math.min(formatStart, len));
        int end = Math.max(0, Math.min(formatEnd, len));
        if (start == end || start >= len) {
            Toast.makeText(this, R.string.format_select_text, Toast.LENGTH_SHORT).show();
            return false;
        }
        formatStart = start;
        formatEnd = end;
        return true;
    }

    private void afterFormatChanged() {
        Editable text = bodyEdit.getText();
        int len = text.length();
        int start = Math.max(0, Math.min(formatStart, len));
        int end = Math.max(0, Math.min(formatEnd, len));
        bodyEdit.setSelection(start, end);
        scheduleSave();
    }

    private int currentTextLength() {
        String title = titleEdit.getText().toString().trim();
        String body = bodyEdit.getText().toString().replace("\uFFFC", "").trim();
        return title.length() + body.length();
    }

    private boolean currentHasMedia() {
        return bodyEdit.getText().toString().indexOf('\uFFFC') >= 0;
    }

    private void handleDeleteClick() {
        if (isNew) {
            deleteAutoCreatedNote();
        } else {
            confirmMoveToTrash();
        }
    }

    private void deleteAutoCreatedNote() {
        if (currentTextLength() <= NEW_NOTE_WARNING_LENGTH && !currentHasMedia()) {
            deletePermanently();
            return;
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.delete_new_note_title)
                .setMessage(R.string.delete_new_note_message)
                .setPositiveButton(R.string.delete,
                        (d, which) -> deletePermanently())
                .setNegativeButton(R.string.cancel, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                ThemeManager.color(this, R.attr.notesError));
    }

    private void deletePermanently() {
        deleted = true;
        handler.removeCallbacksAndMessages(null);

        String html = currentHtml();
        if (created) {
            Note note = db.get(noteId);
            if (note != null) {
                ImageUtils.deleteImages(this, note.content);
            }
            db.delete(noteId);
        }
        ImageUtils.deleteImages(this, html);

        Toast.makeText(this, R.string.note_deleted_forever, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmMoveToTrash() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.trash_note_title)
                .setMessage(R.string.trash_note_message)
                .setPositiveButton(R.string.move_to_trash, (dialog, which) -> {
                    deleted = true;
                    handler.removeCallbacksAndMessages(null);
                    if (created) {
                        db.moveToTrash(noteId);
                        Toast.makeText(this, R.string.note_moved_to_trash,
                                Toast.LENGTH_SHORT).show();
                    }
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        saveNow();
        outState.putLong(STATE_NOTE_ID, noteId);
        outState.putBoolean(STATE_CREATED, created);
        outState.putBoolean(STATE_IS_NEW, isNew);
        outState.putLong(STATE_FOLDER_ID, folderId);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        saveNow();
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null && folderNameView != null) {
            updateFolderChip();
        }
        BackgroundManager.apply(findViewById(R.id.root));
    }

    @Override
    protected void onPause() {
        saveNow();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (scrollAnimator != null) {
            scrollAnimator.cancel();
        }
        if (isFinishing() && !deleted && isNew && created) {
            Note note = db.get(noteId);
            if (note != null
                    && note.title.trim().isEmpty()
                    && ImageUtils.isEmptyHtml(note.content)) {
                ImageUtils.deleteImages(this, note.content);
                db.delete(noteId);
            }
        }
        db.close();
        super.onDestroy();
    }
}
