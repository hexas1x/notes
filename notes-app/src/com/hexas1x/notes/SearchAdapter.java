package com.hexas1x.notes;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SearchAdapter extends BaseAdapter {
    public interface Listener {
        void onFolderClick(Folder folder);

        void onNoteClick(Note note);
    }

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_FOLDER = 1;
    private static final int TYPE_NOTE = 2;

    private final Context context;
    private final LayoutInflater inflater;
    private final Listener listener;
    private final List<Object> items = new ArrayList<>();

    private Map<Long, String> noteText = new HashMap<>();
    private Map<Long, String> folderNames = new HashMap<>();
    private Map<Long, Integer> folderCounts = new HashMap<>();
    private String query = "";

    public SearchAdapter(Context context, Listener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    public void setData(List<Object> newItems, Map<Long, String> noteText,
                        Map<Long, String> folderNames, Map<Long, Integer> folderCounts,
                        String query) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        this.noteText = noteText;
        this.folderNames = folderNames;
        this.folderCounts = folderCounts;
        this.query = query == null ? "" : query;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Object getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 3;
    }

    @Override
    public int getItemViewType(int position) {
        Object item = items.get(position);
        if (item instanceof String) return TYPE_HEADER;
        if (item instanceof Folder) return TYPE_FOLDER;
        return TYPE_NOTE;
    }

    @Override
    public boolean areAllItemsEnabled() {
        return false;
    }

    @Override
    public boolean isEnabled(int position) {
        return getItemViewType(position) != TYPE_HEADER;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        int type = getItemViewType(position);
        if (type == TYPE_HEADER) {
            TextView header = convertView instanceof TextView
                    ? (TextView) convertView
                    : (TextView) inflater.inflate(R.layout.item_search_header, parent, false);
            header.setText((String) items.get(position));
            ThemeManager.applyAccent(header);
            return header;
        }
        if (type == TYPE_FOLDER) {
            View view = convertView != null
                    ? convertView
                    : inflater.inflate(R.layout.item_search_folder, parent, false);
            bindFolder(view, (Folder) items.get(position));
            ThemeManager.applyAccent(view);
            return view;
        }

        View view = convertView != null
                ? convertView
                : inflater.inflate(R.layout.item_note, parent, false);
        if (convertView == null) {
            Ui.setStartIcon(view.findViewById(R.id.note_folder), R.drawable.ic_folder, 12);
        }
        bindNote(view, (Note) items.get(position));
        return view;
    }

    private void bindFolder(View view, Folder folder) {
        TextView name = view.findViewById(R.id.search_folder_name);
        name.setText(SearchUtils.highlight(context, folder.name, query));

        TextView count = view.findViewById(R.id.search_folder_count);
        Integer value = folderCounts.get(folder.id);
        int notes = value == null ? 0 : value;
        count.setText(context.getResources().getQuantityString(
                R.plurals.notes_count, notes, notes));

        view.setOnClickListener(v -> {
            Ui.haptic(v);
            listener.onFolderClick(folder);
        });
    }

    private void bindNote(View view, Note note) {
        TextView title = view.findViewById(R.id.note_title);
        String titleText = note.title == null ? "" : note.title.trim();
        if (titleText.isEmpty()) {
            title.setText(R.string.untitled);
            title.setTextColor(ThemeManager.color(context, R.attr.notesOnSurfaceVariant));
        } else {
            title.setText(SearchUtils.highlight(context, titleText, query));
            title.setTextColor(ThemeManager.color(context, R.attr.notesOnSurface));
        }

        String text = noteText.get(note.id);
        String preview = SearchUtils.preview(text == null ? "" : text, query);
        TextView previewView = view.findViewById(R.id.note_preview);
        if (preview.isEmpty()) {
            previewView.setText(R.string.no_text);
            previewView.setTextColor(ThemeManager.color(
                    context, R.attr.notesOnSurfaceVariant));
        } else {
            previewView.setText(SearchUtils.highlight(context, preview, query));
            previewView.setTextColor(ThemeManager.color(
                    context, R.attr.notesOnSurfaceVariant));
        }

        TextView date = view.findViewById(R.id.note_date);
        date.setText(Ui.formatDate(note.updatedAt));

        TextView photo = view.findViewById(R.id.photo_chip);
        photo.setVisibility(hasPhoto(note) ? View.VISIBLE : View.GONE);

        TextView folder = view.findViewById(R.id.note_folder);
        String folderName = note.folderId == 0 ? null : folderNames.get(note.folderId);
        if (folderName != null && !folderName.isEmpty()) {
            folder.setText(folderName);
            folder.setVisibility(View.VISIBLE);
        } else {
            folder.setVisibility(View.GONE);
        }

        view.setOnClickListener(v -> {
            Ui.haptic(v);
            listener.onNoteClick(note);
        });
        ThemeManager.applyAccent(view);
    }

    private static boolean hasPhoto(Note note) {
        return note.content != null
                && note.content.toLowerCase(Locale.ROOT).contains("<img");
    }
}
