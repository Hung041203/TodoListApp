package com.example.todoapp.models;

public class Category {
    private int id;
    private String name;
    private int iconResId;
    private String iconUri; // For external icons
    private boolean isHeader;

    public Category(String name, int iconResId, boolean isHeader) {
        this.name = name;
        this.iconResId = iconResId;
        this.isHeader = isHeader;
    }

    public Category(int id, String name, int iconResId, boolean isHeader) {
        this.id = id;
        this.name = name;
        this.iconResId = iconResId;
        this.isHeader = isHeader;
    }

    public Category(int id, String name, int iconResId, String iconUri, boolean isHeader) {
        this.id = id;
        this.name = name;
        this.iconResId = iconResId;
        this.iconUri = iconUri;
        this.isHeader = isHeader;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getIconResId() { return iconResId; }
    public void setIconResId(int iconResId) { this.iconResId = iconResId; }
    public String getIconUri() { return iconUri; }
    public void setIconUri(String iconUri) { this.iconUri = iconUri; }
    public boolean isHeader() { return isHeader; }
    public void setHeader(boolean header) { isHeader = header; }
}
