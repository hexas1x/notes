package com.hexas1x.notes;

import android.content.Context;
import android.view.HapticFeedbackConstants;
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

public class NotesAdapter extends BaseAdapter {
    public interface Listener {
        void onNoteClick(Note note);

        void onNoteLongClick(Note note);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final Listener listener;
    private final List<Note> notes = new ArrayList<>();
    private final Map<Long, String> folderNames = new HashMap<>();
    private boolean showFolders;

    public NotesAdapter(Context context, Listener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    public void setNotes(List<Note> newNotes) {
        notes.clear();
        if (newNotes != null) notes.addAll(newNotes);
        notifyDataSetChanged();
    }

    public void setFolders(List<Folder> folders, boolean show) {
        folderNames.clear();
        if (folders != null) {
            for (Folder folder : folders) {
                folderNames.put(folder.id, folder.name);
            }
        }
        showFolders = show;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return notes.size();
    }

    @Override
    public Note getItem(int position) {
        return notes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return notes.get(position).id;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        ViewHolder holder;
        if (view == null) {
            view = inflater.inflate(R.layout.item_note, parent, false);
            holder = new ViewHolder(view);
            view.setTag(holder);
        } else {
            holder = (ViewHolder) view.getTag();
        }

        Note note = getItem(position);

        String titleText = note.title == null ? "" : note.title.trim();
        if (titleText.isEmpty()) {
            holder.title.setText(R.string.untitled);
            holder.title.setTextColor(ThemeManager.color(context, R.attr.notesOnSurfaceVariant));
        } else {
            holder.title.setText(titleText);
            holder.title.setTextColor(ThemeManager.color(context, R.attr.notesOnSurface));
        }

        String previewText = ImageUtils.plainText(note.content);
        if (previewText.isEmpty()) {
            holder.preview.setText(R.string.no_text);
            holder.preview.setTextColor(ThemeManager.color(context, R.attr.notesOnSurfaceVariant));
        } else {
            holder.preview.setText(previewText);
            holder.preview.setTextColor(ThemeManager.color(context, R.attr.notesOnSurfaceVariant));
        }

        holder.date.setText(Ui.formatDate(note.updatedAt));
        holder.photo.setVisibility(hasPhoto(note) ? View.VISIBLE : View.GONE);
        holder.pin.setVisibility(note.pinned ? View.VISIBLE : View.GONE);

        String folderName = note.folderId == 0 ? null : folderNames.get(note.folderId);
        if (showFolders && folderName != null && !folderName.isEmpty()) {
            holder.folder.setText(folderName);
            holder.folder.setVisibility(View.VISIBLE);
        } else {
            holder.folder.setVisibility(View.GONE);
        }

        holder.root.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            listener.onNoteClick(note);
        });
        holder.root.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            listener.onNoteLongClick(note);
            return true;
        });
        ThemeManager.applyAccent(view);
        return view;
    }

    private static boolean hasPhoto(Note note) {
        return note.content != null
                && note.content.toLowerCase(Locale.ROOT).contains("<img");
    }

    private static final class ViewHolder {
        final View root;
        final TextView title;
        final TextView preview;
        final TextView date;
        final TextView photo;
        final TextView folder;
        final View pin;

        ViewHolder(View view) {
            root = view;
            title = view.findViewById(R.id.note_title);
            preview = view.findViewById(R.id.note_preview);
            date = view.findViewById(R.id.note_date);
            photo = view.findViewById(R.id.photo_chip);
            folder = view.findViewById(R.id.note_folder);
            pin = view.findViewById(R.id.pin_badge);
            Ui.setStartIcon(folder, R.drawable.ic_folder, 12);
        }
    }
}
