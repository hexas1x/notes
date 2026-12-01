package com.hexas1x.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity implements NotesAdapter.Listener {
    private static final long FOLDER_ALL = -1L;
    private static final String STATE_FOLDER = "selected_folder";
    private static final String STATE_TAB = "selected_tab";
    private static final int REQUEST_SEARCH = 2001;

    private static final int TAB_NOTES = 0;
    private static final int TAB_TRASH = 1;

    private NotesDb db;
    private NotesAdapter adapter;
    private TrashAdapter trashAdapter;
    private ListView list;
    private TextView countView;
    private TextView headerTitle;
    private View emptyView;
    private TextView emptyTitle;
    private TextView emptySubtitle;
    private ImageView emptyIcon;
    private LinearLayout folderChips;
    private View folderScroll;
    private View btnAdd;
    private View btnEmptyTrash;
    private ViewGroup bottomNav;
    private View navNotes;
    private View navTrash;
    private View navNotesIconBox;
    private View navTrashIconBox;
    private ImageView navNotesIcon;
    private ImageView navTrashIcon;
    private TextView navNotesLabel;
    private TextView navTrashLabel;
    private TextView trashBadge;
    private String appliedTheme;
    private View selectedChipView;

    private final List<Folder> folders = new ArrayList<>();
    private long selectedFolder = FOLDER_ALL;
    private int currentTab = TAB_NOTES;
    private int trashCount;

    private final TrashAdapter.Listener trashListener = new TrashAdapter.Listener() {
        @Override
        public void onTrashNoteClick(Note note) {
            showTrashNoteDialog(note);
        }

        @Override
        public void onRestore(Note note) {
            restoreNote(note);
        }

        @Override
        public void onDeleteForever(Note note) {
            confirmDeleteForever(note);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.apply(this);
        appliedTheme = ThemeManager.themeSignature(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Ui.applyInsets(findViewById(R.id.root));

        if (savedInstanceState != null) {
            selectedFolder = savedInstanceState.getLong(STATE_FOLDER, FOLDER_ALL);
            currentTab = savedInstanceState.getInt(STATE_TAB, TAB_NOTES);
        }

        db = new NotesDb(this);
        adapter = new NotesAdapter(this, this);
        trashAdapter = new TrashAdapter(this, trashListener);

        countView = findViewById(R.id.note_count);
        headerTitle = findViewById(R.id.header_title);
        emptyView = findViewById(R.id.empty_view);
        emptyTitle = findViewById(R.id.empty_title);
        emptySubtitle = findViewById(R.id.empty_subtitle);
        emptyIcon = findViewById(R.id.empty_icon);
        folderChips = findViewById(R.id.folder_chips);
        folderScroll = findViewById(R.id.folder_scroll);
        list = findViewById(R.id.notes_list);
        btnAdd = findViewById(R.id.btn_add);
        btnEmptyTrash = findViewById(R.id.btn_empty_trash);
        bottomNav = findViewById(R.id.bottom_nav);
        navNotes = findViewById(R.id.nav_notes);
        navTrash = findViewById(R.id.nav_trash);
        View navSettings = findViewById(R.id.nav_settings);
        navNotesIconBox = findViewById(R.id.nav_notes_icon_box);
        navTrashIconBox = findViewById(R.id.nav_trash_icon_box);
        navNotesIcon = findViewById(R.id.nav_notes_icon);
        navTrashIcon = findViewById(R.id.nav_trash_icon);
        navNotesLabel = findViewById(R.id.nav_notes_label);
        navTrashLabel = findViewById(R.id.nav_trash_label);
        trashBadge = findViewById(R.id.trash_badge);

        list.setAdapter(adapter);
        list.setEmptyView(emptyView);

        Ui.tap(btnAdd, v -> openEditor(0));
        Ui.tap(findViewById(R.id.btn_search), v ->
                startActivityForResult(new Intent(this, SearchActivity.class), REQUEST_SEARCH));
        Ui.tap(btnEmptyTrash, v -> confirmEmptyTrash());
        Ui.tap(navNotes, v -> selectTab(TAB_NOTES));
        Ui.tap(navTrash, v -> selectTab(TAB_TRASH));
        Ui.tap(navSettings, v -> startActivity(new Intent(this, SettingsActivity.class)));
        navNotes.setContentDescription(getString(R.string.app_name));
        navSettings.setContentDescription(getString(R.string.settings));

        updateSearchVisibility();
        playEntrance();
    }

    private void playEntrance() {
        View title = findViewById(R.id.header_title);
        title.setAlpha(0f);
        title.setTranslationY(Ui.dp(this, 10));
        title.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(280)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        countView.setAlpha(0f);
        countView.animate()
                .alpha(1f)
                .setStartDelay(60)
                .setDuration(260)
                .start();

        View search = findViewById(R.id.btn_search);
        if (search.getVisibility() == View.VISIBLE) {
            search.setAlpha(0f);
            search.animate()
                    .alpha(1f)
                    .setStartDelay(60)
                    .setDuration(240)
                    .start();
        }

        View chips = findViewById(R.id.folder_scroll);
        chips.setAlpha(0f);
        chips.setTranslationY(Ui.dp(this, 8));
        chips.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(100)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        btnAdd.setAlpha(0f);
        btnAdd.setScaleX(0.82f);
        btnAdd.setScaleY(0.82f);
        btnAdd.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(140)
                .setDuration(320)
                .setInterpolator(new OvershootInterpolator(1.1f))
                .start();

        // Нижняя панель всегда на месте — просто выезжает снизу при старте.
        bottomNav.post(() -> {
            bottomNav.setVisibility(View.VISIBLE);
            bottomNav.setAlpha(0f);
            bottomNav.setTranslationY(Ui.dp(this, 96));
            bottomNav.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(100)
                    .setDuration(420)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!ThemeManager.themeSignature(this).equals(appliedTheme)) {
            recreate();
            return;
        }
        updateSearchVisibility();
        View root = findViewById(R.id.root);
        BackgroundManager.apply(root);
        reload();
        ThemeManager.applyAccent(root);
    }

    private void updateSearchVisibility() {
        findViewById(R.id.btn_search).setVisibility(
                currentTab == TAB_NOTES && AppSettings.isSearchEnabled(this)
                        ? View.VISIBLE
                        : View.GONE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SEARCH && resultCode == RESULT_OK && data != null) {
            long folderId = data.getLongExtra(SearchActivity.EXTRA_FOLDER_ID, FOLDER_ALL);
            if (folderId >= 0) {
                currentTab = TAB_NOTES;
                selectedFolder = folderId;
                reload();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong(STATE_FOLDER, selectedFolder);
        outState.putInt(STATE_TAB, currentTab);
        super.onSaveInstanceState(outState);
    }

    private void selectTab(int tab) {
        if (currentTab == tab) return;
        int direction = tab > currentTab ? 1 : -1;
        currentTab = tab;
        reload();
        list.setSelection(0);
        animateTabSwitch(direction);
    }

    /** Плавная смена контента при переключении вкладок. */
    private void animateTabSwitch(int direction) {
        list.animate().cancel();
        list.setAlpha(0f);
        list.setTranslationX(direction * Ui.dp(this, 28));
        list.post(() -> list.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(300)
                .setInterpolator(new DecelerateInterpolator())
                .start());
    }

    private void reload() {
        trashCount = db.getTrashCount();

        if (currentTab == TAB_TRASH) {
            showTrash();
        } else {
            showNotes();
        }
        updateBottomNav();
        // Переигрываем анимацию появления элементов списка.
        list.scheduleLayoutAnimation();
    }

    private void showNotes() {
        folders.clear();
        folders.addAll(db.getFolders());

        if (selectedFolder > 0 && findFolder(selectedFolder) == null) {
            selectedFolder = FOLDER_ALL;
        }
        if (folders.isEmpty() && selectedFolder == 0) {
            selectedFolder = FOLDER_ALL;
        }

        rebuildFolderChips();
        scrollToSelectedChip();

        List<Note> notes = selectedFolder == FOLDER_ALL
                ? db.getAll()
                : db.getByFolder(selectedFolder);
        list.setAdapter(adapter);
        adapter.setFolders(folders, selectedFolder == FOLDER_ALL);
        adapter.setNotes(notes);

        headerTitle.setText(R.string.app_name);
        folderScroll.setVisibility(View.VISIBLE);
        btnEmptyTrash.setVisibility(View.GONE);
        btnAdd.setVisibility(View.VISIBLE);
        updateSearchVisibility();
        updateCount(notes.size());
        updateEmptyState(notes.size());
    }

    private void showTrash() {
        List<Note> notes = db.getTrash();
        list.setAdapter(trashAdapter);
        trashAdapter.setNotes(notes);

        headerTitle.setText(R.string.trash);
        folderScroll.setVisibility(View.GONE);
        btnEmptyTrash.setVisibility(trashCount > 0 ? View.VISIBLE : View.GONE);
        btnAdd.setVisibility(View.GONE);
        updateSearchVisibility();
        updateTrashCount(notes.size());
        updateTrashEmptyState(notes.size());
    }

    private Folder findFolder(long id) {
        for (Folder folder : folders) {
            if (folder.id == id) return folder;
        }
        return null;
    }

    private void rebuildFolderChips() {
        folderChips.removeAllViews();
        selectedChipView = null;
        addFolderChip(getString(R.string.all_notes), FOLDER_ALL, null);
        if (!folders.isEmpty()) {
            addFolderChip(getString(R.string.no_folder), 0, null);
        }
        for (Folder folder : folders) {
            addFolderChip(folder.name, folder.id, folder);
        }
        addNewFolderChip();
    }

    private void scrollToSelectedChip() {
        if (selectedChipView == null) return;
        HorizontalScrollView scroll = findViewById(R.id.folder_scroll);
        View target = selectedChipView;
        scroll.post(() -> scroll.smoothScrollTo(
                Math.max(0, target.getLeft() - Ui.dp(this, 16)), 0));
    }

    private void addFolderChip(String name, long id, Folder folder) {
        boolean active = selectedFolder == id;

        TextView chip = new TextView(this);
        chip.setText(name);
        chip.setTextSize(14);
        chip.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.NORMAL));
        chip.setGravity(Gravity.CENTER);
        int horizontal = Ui.dp(this, 14);
        int vertical = Ui.dp(this, 8);
        chip.setPadding(horizontal, vertical, horizontal, vertical);
        chip.setSingleLine(true);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setMaxWidth(Ui.dp(this, 220));
        chip.setBackgroundResource(active
                ? R.drawable.bg_filter_chip_selected
                : R.drawable.bg_filter_chip);
        chip.setTextColor(ThemeManager.color(this, active
                ? R.attr.notesOnPrimaryContainer
                : R.attr.notesOnSurfaceVariant));
        chip.setClickable(true);
        chip.setFocusable(true);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(Ui.dp(this, 8));
        chip.setLayoutParams(params);

        chip.setOnClickListener(v -> {
            Ui.haptic(v);
            if (folder != null && selectedFolder == folder.id) {
                showFolderActions(folder);
            } else {
                selectFolder(id);
            }
        });
        if (folder != null) {
            chip.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                showFolderActions(folder);
                return true;
            });
        }
        if (active) {
            selectedChipView = chip;
        }
        folderChips.addView(chip);
        ThemeManager.applyAccent(chip);
    }

    private void addNewFolderChip() {
        TextView chip = new TextView(this);
        chip.setText(R.string.new_folder_chip);
        chip.setTextSize(14);
        chip.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.NORMAL));
        chip.setGravity(Gravity.CENTER);
        int horizontal = Ui.dp(this, 14);
        int vertical = Ui.dp(this, 8);
        chip.setPadding(horizontal, vertical, horizontal, vertical);
        chip.setBackgroundResource(R.drawable.bg_filter_chip);
        chip.setTextColor(ThemeManager.color(this, R.attr.notesPrimary));
        chip.setClickable(true);
        chip.setFocusable(true);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(Ui.dp(this, 8));
        chip.setLayoutParams(params);
        chip.setOnClickListener(v -> {
            Ui.haptic(v);
            showCreateFolderDialog();
        });
        folderChips.addView(chip);
        ThemeManager.applyAccent(chip);
    }

    private void selectFolder(long id) {
        if (selectedFolder == id) return;
        selectedFolder = id;
        reload();
    }

    private void showCreateFolderDialog() {
        FolderDialogs.showCreate(this, db, name -> {
            selectedFolder = db.insertFolder(name);
            reload();
        });
    }

    private void showFolderActions(Folder folder) {
        AlertDialog sheet = new AlertDialog.Builder(this)
                .setTitle(folder.name)
                .setItems(new CharSequence[]{
                        getString(R.string.rename_folder),
                        getString(R.string.delete_folder)
                }, (dialog, which) -> {
                    if (which == 0) {
                        FolderDialogs.showRename(this, db, folder, name -> {
                            db.renameFolder(folder.id, name);
                            reload();
                        });
                    } else {
                        confirmDeleteFolder(folder);
                    }
                })
                .show();
        ThemeManager.applyAccent(sheet);
    }

    private void confirmDeleteFolder(Folder folder) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.delete_folder_title)
                .setMessage(getString(R.string.delete_folder_message, folder.name))
                .setPositiveButton(R.string.delete, (d, which) -> {
                    db.deleteFolder(folder.id);
                    if (selectedFolder == folder.id) {
                        selectedFolder = FOLDER_ALL;
                    }
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(dialog);
    }

    private void updateCount(int count) {
        String text;
        if (selectedFolder == FOLDER_ALL) {
            text = getResources().getQuantityString(
                    R.plurals.notes_count, count, count);
        } else {
            String label = selectedFolder == 0
                    ? getString(R.string.no_folder)
                    : folderName(selectedFolder);
            text = getResources().getQuantityString(
                    R.plurals.notes_count_folder, count, count, label);
        }
        setCountText(text);
    }

    private void updateTrashCount(int count) {
        setCountText(getResources().getQuantityString(
                R.plurals.notes_count, count, count));
    }

    private void setCountText(String text) {
        if (!text.contentEquals(countView.getText())) {
            countView.setText(text);
            countView.setAlpha(0.35f);
            countView.animate().alpha(1f).setDuration(220).start();
        }
    }

    private String folderName(long id) {
        Folder folder = findFolder(id);
        return folder == null ? getString(R.string.no_folder) : folder.name;
    }

    private void updateEmptyState(int count) {
        if (count != 0) return;

        if (selectedFolder == FOLDER_ALL) {
            emptyTitle.setText(R.string.empty_title);
            emptySubtitle.setText(R.string.empty_subtitle);
        } else if (selectedFolder == 0) {
            emptyTitle.setText(R.string.empty_unfiled_title);
            emptySubtitle.setText(R.string.empty_unfiled_subtitle);
        } else {
            emptyTitle.setText(getString(
                    R.string.empty_folder_title, folderName(selectedFolder)));
            emptySubtitle.setText(R.string.empty_folder_subtitle);
        }
        emptyIcon.setImageResource(selectedFolder > 0
                ? R.drawable.ic_folder
                : R.drawable.ic_note);
        animateEmptyView();
    }

    private void updateTrashEmptyState(int count) {
        if (count != 0) return;
        emptyTitle.setText(R.string.trash_empty_title);
        emptySubtitle.setText(R.string.trash_empty_subtitle);
        emptyIcon.setImageResource(R.drawable.ic_delete);
        animateEmptyView();
    }

    private void animateEmptyView() {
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

    /**
     * Нижняя панель всегда видна. Здесь только обновляем содержимое:
     * бейдж корзины, выбранную вкладку, отступы списка и позицию FAB.
     */
    private void updateBottomNav() {
        if (bottomNav == null) return;
        bottomNav.setVisibility(View.VISIBLE);
        ((ImageView) btnAdd).setColorFilter(
                ThemeManager.color(this, R.attr.notesOnPrimary));
        updateTrashBadge(trashCount);
        navTrash.setContentDescription(getString(
                R.string.trash_nav_content_description, trashCount));
        updateNavSelection();
        updateListBottomPadding();
        updateFabPosition();
    }

    /** Бейдж корзины «выпрыгивает» при изменении числа. */
    private void updateTrashBadge(int count) {
        String text = count > 99 ? "99+" : String.valueOf(count);
        if (text.contentEquals(trashBadge.getText())) return;
        trashBadge.setText(text);
        trashBadge.animate().cancel();
        trashBadge.setScaleX(0.5f);
        trashBadge.setScaleY(0.5f);
        trashBadge.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(320)
                .setInterpolator(new OvershootInterpolator(2.2f))
                .start();
    }

    private void updateListBottomPadding() {
        list.setPadding(
                list.getPaddingLeft(),
                list.getPaddingTop(),
                list.getPaddingRight(),
                Ui.dp(this, 176));
    }

    private void updateFabPosition() {
        btnAdd.setTranslationY(-Ui.dp(this, 92));
    }

    private void updateNavSelection() {
        boolean notes = currentTab == TAB_NOTES;
        int active = ThemeManager.color(this, R.attr.notesPrimary);
        int inactive = ThemeManager.color(this, R.attr.notesOnSurfaceVariant);

        // Плавно перемещаем индикатор и перекрашиваем выбранную вкладку.
        TransitionManager.beginDelayedTransition(bottomNav);

        navNotesIconBox.setBackgroundResource(
                notes ? R.drawable.bg_nav_indicator : 0);
        navTrashIconBox.setBackgroundResource(
                notes ? 0 : R.drawable.bg_nav_indicator);

        navNotesIcon.setColorFilter(notes ? active : inactive);
        navTrashIcon.setColorFilter(notes ? inactive : active);
        navNotesLabel.setTextColor(notes ? active : inactive);
        navTrashLabel.setTextColor(notes ? inactive : active);

        // setBackgroundResource только что заново развернул drawable из XML,
        // где цвет ещё старый (оранжевый). Перекрашиваем индикатор снова.
        ThemeManager.applyAccent(navNotesIconBox);
        ThemeManager.applyAccent(navTrashIconBox);
    }

    @Override
    public void onNoteClick(Note note) {
        openEditor(note.id);
    }

    @Override
    public void onNoteLongClick(Note note) {
        showNoteActions(note);
    }

    private void showNoteActions(Note note) {
        String title = note.title == null ? "" : note.title.trim();
        if (title.isEmpty()) title = getString(R.string.untitled);

        AlertDialog sheet = new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(new CharSequence[]{
                        getString(note.pinned ? R.string.unpin_note : R.string.pin_note),
                        getString(R.string.move_note),
                        getString(R.string.duplicate_note),
                        getString(R.string.delete)
                }, (dialog, which) -> {
                    if (which == 0) {
                        togglePin(note);
                    } else if (which == 1) {
                        showMoveNoteDialog(note);
                    } else if (which == 2) {
                        duplicateNote(note);
                    } else {
                        confirmMoveToTrash(note);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(sheet);
    }

    private void togglePin(Note note) {
        boolean pinned = !note.pinned;
        db.setPinned(note.id, pinned);
        Toast.makeText(this,
                pinned ? R.string.note_pinned : R.string.note_unpinned,
                Toast.LENGTH_SHORT).show();
        reload();
    }

    private void showMoveNoteDialog(Note note) {
        final List<Folder> folders = db.getFolders();
        String[] names = new String[folders.size() + 1];
        names[0] = getString(R.string.no_folder);
        int checked = 0;
        for (int i = 0; i < folders.size(); i++) {
            names[i + 1] = folders.get(i).name;
            if (folders.get(i).id == note.folderId) {
                checked = i + 1;
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.move_note_title)
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    long id = which == 0 ? 0 : folders.get(which - 1).id;
                    d.dismiss();
                    if (id != note.folderId) {
                        db.setFolder(note.id, id);
                        Toast.makeText(this, R.string.note_moved,
                                Toast.LENGTH_SHORT).show();
                        reload();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(dialog);
    }

    private void duplicateNote(Note note) {
        Note copy = new Note();
        String title = note.title == null ? "" : note.title;
        copy.title = title.trim().isEmpty()
                ? title
                : title + getString(R.string.copy_suffix);
        copy.content = ImageUtils.duplicateImages(this, note.content);
        copy.updatedAt = System.currentTimeMillis();
        copy.folderId = note.folderId;
        db.insert(copy);
        Toast.makeText(this, R.string.note_duplicated, Toast.LENGTH_SHORT).show();
        reload();
    }

    private void openEditor(long id) {
        Intent intent = new Intent(this, NoteEditorActivity.class);
        intent.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, id);
        if (id == 0) {
            intent.putExtra(NoteEditorActivity.EXTRA_INITIAL_FOLDER_ID,
                    selectedFolder > 0 ? selectedFolder : 0);
        }
        startActivity(intent);
    }

    private void confirmMoveToTrash(Note note) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.trash_note_title)
                .setMessage(R.string.trash_note_message)
                .setPositiveButton(R.string.move_to_trash, (d, which) -> {
                    db.moveToTrash(note.id);
                    Toast.makeText(this, R.string.note_moved_to_trash,
                            Toast.LENGTH_SHORT).show();
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(dialog);
    }

    private void showTrashNoteDialog(Note note) {
        String title = note.title == null ? "" : note.title.trim();
        if (title.isEmpty()) title = getString(R.string.untitled);

        String preview = ImageUtils.plainText(note.content);
        if (preview.isEmpty()) preview = getString(R.string.no_text);
        String message = preview + "\n\n" + getString(
                R.string.trash_deleted_at, Ui.formatDate(note.deletedAt));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.restore,
                        (d, which) -> restoreNote(note))
                .setNeutralButton(R.string.delete_forever,
                        (d, which) -> confirmDeleteForever(note))
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(dialog);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(
                ThemeManager.color(this, R.attr.notesError));
    }

    private void restoreNote(Note note) {
        db.restore(note.id);
        selectedFolder = note.folderId;
        Toast.makeText(this, R.string.note_restored, Toast.LENGTH_SHORT).show();
        reload();
    }

    private void confirmDeleteForever(Note note) {
        String title = note.title == null ? "" : note.title.trim();
        if (title.isEmpty()) title = getString(R.string.untitled);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.delete_forever_title)
                .setMessage(getString(R.string.delete_forever_message, title))
                .setPositiveButton(R.string.delete, (d, which) -> {
                    ImageUtils.deleteImages(this, note.content);
                    db.deleteForever(note.id);
                    Toast.makeText(this, R.string.note_deleted_forever,
                            Toast.LENGTH_SHORT).show();
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                ThemeManager.color(this, R.attr.notesError));
    }

    private void confirmEmptyTrash() {
        if (trashCount == 0) return;
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.empty_trash_title)
                .setMessage(getString(R.string.empty_trash_message, trashCount))
                .setPositiveButton(R.string.empty_trash, (d, which) -> emptyTrash())
                .setNegativeButton(R.string.cancel, null)
                .show();
        ThemeManager.applyAccent(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                ThemeManager.color(this, R.attr.notesError));
    }

    private void emptyTrash() {
        List<Note> notes = db.getTrash();
        for (Note note : notes) {
            ImageUtils.deleteImages(this, note.content);
        }
        db.emptyTrash();
        currentTab = TAB_NOTES;
        Toast.makeText(this, R.string.trash_emptied, Toast.LENGTH_SHORT).show();
        reload();
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
