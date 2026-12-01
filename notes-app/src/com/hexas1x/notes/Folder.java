package com.hexas1x.notes;

public class Folder {
    public long id;
    public String name = "";
    public long createdAt;

    public Folder() {
    }

    public Folder(long id, String name, long createdAt) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.createdAt = createdAt;
    }
}
