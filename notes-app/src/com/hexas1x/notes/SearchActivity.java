package com.hexas1x.notes;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchActivity extends Activity implements SearchAdapter.Listener {
    public static final String EXTRA_FOLDER_ID = "folder_id";

    private static final String STATE_QUERY = "query";
    private static final String STATE_FOLDERS_FIRST = "folders_first";

    private NotesDb db;
    private SearchAdapter adapter;
    private ListView list;
    private EditText input;
    private ImageButton filterButton;
    private View emptyView;
    private TextView emptyTitle;
    private TextView emptySubtitle;

    private final List<Folder> folders = new ArrayList<>();
    private final List<Note> notes = new ArrayList<>();
    private final Map<Long, String> noteText = new HashMap<>();
    private final Map<Long, String> folderNames = new HashMap<>();
    private final Map<Long, Integer> folderCounts = new HashMap<>();

    private boolean foldersFirst = true;
    private boolean emptyVisible;
    private String appliedTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        appliedTheme = ThemeManager.themeSignature(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);
        Ui.applyInsets(findViewById(R.id.root));

        if (savedInstanceState != null) {
            foldersFirst = savedInstanceState.getBoolean(STATE_FOLDERS_FIRST, true);
        }

        db = new NotesDb(this);
        adapter = new SearchAdapter(this, this);
        list = findViewById(R.id.search_list);
        input = findViewById(R.id.search_input);
        filterButton = findViewById(R.id.btn_filter);
        emptyView = findViewById(R.id.search_empty);
        emptyTitle = findViewById(R.id.search_empty_title);
        emptySubtitle = findViewById(R.id.search_empty_subtitle);
        list.setAdapter(adapter);
        list.setEmptyView(emptyView);

        if (savedInstanceState != null) {
            input.setText(savedInstanceState.getString(STATE_QUERY, ""));
            input.setSelection(input.length());
        }

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter(s.toString());
            }
        });

        Ui.tap(findViewById(R.id.btn_back), v -> finish());
        Ui.tap(filterButton, v -> toggleOrder());
        findViewById(R.id.search_field).setOnClickListener(v -> {
            input.requestFocus();
            showKeyboard();
        });

        updateFilterButton(false);
        playEntrance();
        input.requestFocus();
        showKeyboard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!ThemeManager.themeSignature(this).equals(appliedTheme)) {
            recreate();
            return;
        }
        BackgroundManager.apply(findViewById(R.id.root));
        loadData();
        filter(input.getText().toString());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_QUERY, input.getText().toString());
        outState.putBoolean(STATE_FOLDERS_FIRST, foldersFirst);
        super.onSaveInstanceState(outState);
    }

    private void loadData() {
        folders.clear();
        folders.addAll(db.getFolders());
        notes.clear();
        notes.addAll(db.getAll());

        noteText.clear();
        folderNames.clear();
        folderCounts.clear();
        for (Folder folder : folders) {
            folderNames.put(folder.id, folder.name);
            folderCounts.put(folder.id, 0);
        }
        for (Note note : notes) {
            noteText.put(note.id, ImageUtils.plainText(note.content));
            if (note.folderId != 0) {
                Integer count = folderCounts.get(note.folderId);
                if (count != null) {
                    folderCounts.put(note.folderId, count + 1);
                }
            }
        }
    }

    private void filter(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim();

        List<Folder> matchedFolders = new ArrayList<>();
        for (Folder folder : folders) {
            if (query.isEmpty() || SearchUtils.containsIgnoreCase(folder.name, query)) {
                matchedFolders.add(folder);
            }
        }

        List<Note> matchedNotes = new ArrayList<>();
        for (Note note : notes) {
            String text = noteText.get(note.id);
            if (query.isEmpty()
                    || SearchUtils.containsIgnoreCase(note.title, query)
                    || SearchUtils.containsIgnoreCase(text, query)) {
                matchedNotes.add(note);
            }
        }

        List<Object> items = new ArrayList<>();
        if (foldersFirst) {
            addFolderSection(items, matchedFolders);
            addNoteSection(items, matchedNotes);
        } else {
            addNoteSection(items, matchedNotes);
            addFolderSection(items, matchedFolders);
        }

        adapter.setData(items, noteText, folderNames, folderCounts, query);
        updateEmptyState(query, items.isEmpty());
    }

    private void addFolderSection(List<Object> items, List<Folder> matched) {
        if (matched.isEmpty()) return;
        items.add(getString(R.string.search_section_count,
                getString(R.string.search_folders), matched.size()));
        items.addAll(matched);
    }

    private void addNoteSection(List<Object> items, List<Note> matched) {
        if (matched.isEmpty()) return;
        items.add(getString(R.string.search_section_count,
                getString(R.string.search_notes), matched.size()));
        items.addAll(matched);
    }

    private void updateEmptyState(String query, boolean empty) {
        if (!empty) {
            emptyVisible = false;
            return;
        }

        if (query.isEmpty()) {
            emptyTitle.setText(R.string.search_empty_title);
            emptySubtitle.setText(R.string.search_empty_subtitle);
        } else {
            emptyTitle.setText(R.string.search_nothing_title);
            emptySubtitle.setText(R.string.search_nothing_subtitle);
        }

        if (emptyVisible) return;
        emptyVisible = true;
        emptyView.post(() -> {
            if (emptyView.getVisibility() != View.VISIBLE) return;
            emptyView.setAlpha(0f);
            emptyView.setTranslationY(Ui.dp(this, 12));
            emptyView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(260)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        });
    }

    private void toggleOrder() {
        foldersFirst = !foldersFirst;
        updateFilterButton(true);
        filter(input.getText().toString());
        list.setSelection(0);
    }

    private void updateFilterButton(boolean animate) {
        filterButton.setBackgroundResource(foldersFirst
                ? R.drawable.bg_icon_button
                : R.drawable.bg_icon_button_active);
        filterButton.setImageTintList(ColorStateList.valueOf(ThemeManager.color(this,
                foldersFirst ? R.attr.notesOnSurfaceVariant : R.attr.notesPrimary)));
        ThemeManager.applyAccent(filterButton);
        filterButton.setContentDescription(getString(foldersFirst
                ? R.string.search_sort_folders_first
                : R.string.search_sort_notes_first));

        float rotation = foldersFirst ? 0f : 180f;
        if (animate) {
            filterButton.animate()
                    .rotation(rotation)
                    .setDuration(220)
                    .start();
        } else {
            filterButton.setRotation(rotation);
        }
    }

    private void playEntrance() {
        View bar = findViewById(R.id.search_bar);
        bar.setAlpha(0f);
        bar.setTranslationY(-Ui.dp(this, 8));
        bar.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        View content = findViewById(R.id.search_content);
        content.setAlpha(0f);
        content.animate()
                .alpha(1f)
                .setStartDelay(70)
                .setDuration(260)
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

    private void showKeyboard() {
        input.post(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    @Override
    public void onFolderClick(Folder folder) {
        Intent result = new Intent();
        result.putExtra(EXTRA_FOLDER_ID, folder.id);
        setResult(RESULT_OK, result);
        finish();
    }

    @Override
    public void onNoteClick(Note note) {
        Intent intent = new Intent(this, NoteEditorActivity.class);
        intent.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, note.id);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
