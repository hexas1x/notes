package com.hexas1x.notes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class NotesDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 4;
    private static final String TABLE = "notes";
    private static final String FOLDERS = "folders";

    public NotesDb(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createNotesTable(db);
        createFoldersTable(db);
        createIndexes(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE
                    + " ADD COLUMN folder_id INTEGER NOT NULL DEFAULT 0");
            createFoldersTable(db);
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE
                    + " ADD COLUMN deleted_at INTEGER NOT NULL DEFAULT 0");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + TABLE
                    + " ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0");
        }
        createIndexes(db);
    }

    private static void createNotesTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT NOT NULL DEFAULT '',"
                + "content TEXT NOT NULL DEFAULT '',"
                + "updated_at INTEGER NOT NULL DEFAULT 0,"
                + "folder_id INTEGER NOT NULL DEFAULT 0,"
                + "deleted_at INTEGER NOT NULL DEFAULT 0,"
                + "pinned INTEGER NOT NULL DEFAULT 0)");
    }

    private static void createFoldersTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + FOLDERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "created_at INTEGER NOT NULL DEFAULT 0)");
    }

    private static void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_folder"
                + " ON " + TABLE + " (folder_id, updated_at)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_deleted"
                + " ON " + TABLE + " (deleted_at, updated_at)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_pinned"
                + " ON " + TABLE + " (pinned, updated_at)");
    }

    public List<Note> getAll() {
        return queryNotes("deleted_at=0", null);
    }

    public List<Note> getByFolder(long folderId) {
        return queryNotes("folder_id=? AND deleted_at=0",
                new String[]{String.valueOf(folderId)});
    }

    public List<Note> getTrash() {
        return queryNotes("deleted_at>0", null, "deleted_at DESC");
    }

    public int getTrashCount() {
        long count = DatabaseUtils.queryNumEntries(
                getReadableDatabase(), TABLE, "deleted_at>0");
        return (int) count;
    }

    private List<Note> queryNotes(String selection, String[] args) {
        return queryNotes(selection, args, "pinned DESC, updated_at DESC");
    }

    private List<Note> queryNotes(String selection, String[] args, String orderBy) {
        List<Note> result = new ArrayList<>();
        Cursor cursor = getReadableDatabase().query(
                TABLE, null, selection, args, null, null, orderBy);
        try {
            while (cursor.moveToNext()) {
                result.add(readNote(cursor));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public Note get(long id) {
        Cursor cursor = getReadableDatabase().query(
                TABLE, null, "id=?", new String[]{String.valueOf(id)},
                null, null, null);
        try {
            if (cursor.moveToFirst()) {
                return readNote(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    public long insert(Note note) {
        note.id = getWritableDatabase().insert(TABLE, null, noteValues(note, true));
        return note.id;
    }

    public void update(Note note) {
        getWritableDatabase().update(
                TABLE, noteValues(note, false), "id=?",
                new String[]{String.valueOf(note.id)});
    }

    public void setPinned(long id, boolean pinned) {
        ContentValues values = new ContentValues();
        values.put("pinned", pinned ? 1 : 0);
        getWritableDatabase().update(
                TABLE, values, "id=?", new String[]{String.valueOf(id)});
    }

    public void setFolder(long id, long folderId) {
        ContentValues values = new ContentValues();
        values.put("folder_id", folderId);
        getWritableDatabase().update(
                TABLE, values, "id=?", new String[]{String.valueOf(id)});
    }

    public void delete(long id) {
        getWritableDatabase().delete(TABLE, "id=?", new String[]{String.valueOf(id)});
    }

    public void moveToTrash(long id) {
        ContentValues values = new ContentValues();
        values.put("deleted_at", System.currentTimeMillis());
        getWritableDatabase().update(
                TABLE, values, "id=?", new String[]{String.valueOf(id)});
    }

    public void restore(long id) {
        ContentValues values = new ContentValues();
        values.put("deleted_at", 0);
        values.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().update(
                TABLE, values, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteForever(long id) {
        delete(id);
    }

    public int emptyTrash() {
        return getWritableDatabase().delete(TABLE, "deleted_at>0", null);
    }

    public List<Folder> getFolders() {
        List<Folder> result = new ArrayList<>();
        Cursor cursor = getReadableDatabase().query(
                FOLDERS, null, null, null, null, null, "created_at ASC, id ASC");
        try {
            while (cursor.moveToNext()) {
                result.add(readFolder(cursor));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public Folder getFolder(long id) {
        Cursor cursor = getReadableDatabase().query(
                FOLDERS, null, "id=?", new String[]{String.valueOf(id)},
                null, null, null);
        try {
            if (cursor.moveToFirst()) {
                return readFolder(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    public long insertFolder(String name) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert(FOLDERS, null, values);
    }

    public void renameFolder(long id, String name) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        getWritableDatabase().update(
                FOLDERS, values, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteFolder(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("folder_id", 0);
            db.update(TABLE, values, "folder_id=?", new String[]{String.valueOf(id)});
            db.delete(FOLDERS, "id=?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public boolean folderNameExists(String name, long excludeId) {
        for (Folder folder : getFolders()) {
            if (folder.id != excludeId && folder.name.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static ContentValues noteValues(Note note, boolean includePinned) {
        ContentValues values = new ContentValues();
        values.put("title", note.title == null ? "" : note.title);
        values.put("content", note.content == null ? "" : note.content);
        values.put("updated_at", note.updatedAt);
        values.put("folder_id", note.folderId);
        if (includePinned) {
            values.put("pinned", note.pinned ? 1 : 0);
        }
        return values;
    }

    private static Note readNote(Cursor cursor) {
        Note note = new Note();
        note.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
        note.title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
        note.content = cursor.getString(cursor.getColumnIndexOrThrow("content"));
        note.updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"));
        note.folderId = cursor.getLong(cursor.getColumnIndexOrThrow("folder_id"));
        note.deletedAt = cursor.getLong(cursor.getColumnIndexOrThrow("deleted_at"));
        note.pinned = cursor.getInt(cursor.getColumnIndexOrThrow("pinned")) != 0;
        return note;
    }

    private static Folder readFolder(Cursor cursor) {
        Folder folder = new Folder();
        folder.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
        folder.name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
        folder.createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"));
        return folder;
    }
}
