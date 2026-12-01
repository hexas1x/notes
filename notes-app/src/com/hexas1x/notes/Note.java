package com.hexas1x.notes;

public class Note {
    public long id;
    public String title = "";
    public String content = "";
    public long updatedAt;
    public long folderId;
    public long deletedAt;
    public boolean pinned;

    public Note() {
    }

    public Note(long id, String title, String content, long updatedAt) {
        this(id, title, content, updatedAt, 0);
    }

    public Note(long id, String title, String content, long updatedAt, long folderId) {
        this(id, title, content, updatedAt, folderId, 0);
    }

    public Note(long id, String title, String content,
                long updatedAt, long folderId, long deletedAt) {
        this(id, title, content, updatedAt, folderId, deletedAt, false);
    }

    public Note(long id, String title, String content,
                long updatedAt, long folderId, long deletedAt, boolean pinned) {
        this.id = id;
        this.title = title == null ? "" : title;
        this.content = content == null ? "" : content;
        this.updatedAt = updatedAt;
        this.folderId = folderId;
        this.deletedAt = deletedAt;
        this.pinned = pinned;
    }
}
