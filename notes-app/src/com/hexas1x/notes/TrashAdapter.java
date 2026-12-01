package com.hexas1x.notes;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class TrashAdapter extends BaseAdapter {
    public interface Listener {
        void onTrashNoteClick(Note note);

        void onRestore(Note note);

        void onDeleteForever(Note note);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final Listener listener;
    private final List<Note> notes = new ArrayList<>();

    public TrashAdapter(Context context, Listener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    public void setNotes(List<Note> newNotes) {
        notes.clear();
        if (newNotes != null) notes.addAll(newNotes);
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
            view = inflater.inflate(R.layout.item_trash_note, parent, false);
            holder = new ViewHolder(view);
            view.setTag(holder);
        } else {
            holder = (ViewHolder) view.getTag();
        }

        Note note = getItem(position);
        String title = note.title == null ? "" : note.title.trim();
        if (title.isEmpty()) {
            holder.title.setText(R.string.untitled);
            holder.title.setTextColor(
                    ThemeManager.color(context, R.attr.notesOnSurfaceVariant));
        } else {
            holder.title.setText(title);
            holder.title.setTextColor(
                    ThemeManager.color(context, R.attr.notesOnSurface));
        }

        String preview = ImageUtils.plainText(note.content);
        if (preview.isEmpty()) {
            holder.preview.setText(R.string.no_text);
        } else {
            holder.preview.setText(preview);
        }
        holder.preview.setTextColor(
                ThemeManager.color(context, R.attr.notesOnSurfaceVariant));

        holder.deletedAt.setText(context.getString(
                R.string.trash_deleted_at, Ui.formatDate(note.deletedAt)));
        holder.deletedAt.setTextColor(
                ThemeManager.color(context, R.attr.notesOnSurfaceVariant));

        holder.root.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            listener.onTrashNoteClick(note);
        });
        holder.root.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            listener.onTrashNoteClick(note);
            return true;
        });
        holder.restore.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            listener.onRestore(note);
        });
        holder.deleteForever.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            listener.onDeleteForever(note);
        });
        ThemeManager.applyAccent(view);
        return view;
    }

    private static final class ViewHolder {
        final View root;
        final TextView title;
        final TextView preview;
        final TextView deletedAt;
        final ImageButton restore;
        final ImageButton deleteForever;

        ViewHolder(View view) {
            root = view;
            title = view.findViewById(R.id.note_title);
            preview = view.findViewById(R.id.note_preview);
            deletedAt = view.findViewById(R.id.note_deleted_at);
            restore = view.findViewById(R.id.btn_restore);
            deleteForever = view.findViewById(R.id.btn_delete_forever);
        }
    }
}
