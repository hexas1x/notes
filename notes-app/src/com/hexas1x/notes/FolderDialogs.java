package com.hexas1x.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

public final class FolderDialogs {
    public interface NameCallback {
        void onName(String name);
    }

    private FolderDialogs() {
    }

    public static void showCreate(Activity activity, NotesDb db, NameCallback callback) {
        showNameDialog(activity, db, 0,
                activity.getString(R.string.new_folder), "", callback);
    }

    public static void showRename(Activity activity, NotesDb db, Folder folder,
                                  NameCallback callback) {
        showNameDialog(activity, db, folder.id,
                activity.getString(R.string.rename_folder), folder.name, callback);
    }

    private static void showNameDialog(Activity activity, NotesDb db, long excludeId,
                                       String title, String initial, NameCallback callback) {
        EditText input = new AccentEditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setHint(R.string.folder_name_hint);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        input.setText(initial);
        if (initial.isEmpty()) {
            input.setSelection(0);
        } else {
            input.setSelection(0, initial.length());
        }

        int horizontal = Ui.dp(activity, 24);
        FrameLayout container = new FrameLayout(activity);
        container.setPadding(horizontal, Ui.dp(activity, 8), horizontal, 0);
        container.addView(input, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(container)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(activity, R.string.folder_name_empty,
                                Toast.LENGTH_SHORT).show();
                        input.requestFocus();
                        return;
                    }
                    if (isReservedName(activity, name)) {
                        Toast.makeText(activity, R.string.folder_reserved,
                                Toast.LENGTH_SHORT).show();
                        input.requestFocus();
                        return;
                    }
                    if (db.folderNameExists(name, excludeId)) {
                        Toast.makeText(activity, R.string.folder_exists,
                                Toast.LENGTH_SHORT).show();
                        input.requestFocus();
                        return;
                    }
                    callback.onName(name);
                    dialog.dismiss();
                }));

        dialog.show();
        ThemeManager.applyAccent(dialog);
        input.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }

    private static boolean isReservedName(Activity activity, String name) {
        return name.equalsIgnoreCase(activity.getString(R.string.all_notes))
                || name.equalsIgnoreCase(activity.getString(R.string.no_folder))
                || name.equalsIgnoreCase(activity.getString(R.string.new_folder_chip));
    }
}
