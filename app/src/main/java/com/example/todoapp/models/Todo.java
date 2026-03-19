package com.example.todoapp.models;

import java.io.Serializable;

public class Todo implements Serializable {
    private int id;
    private String title;
    private String deadline;   // stored as "yyyy-MM-dd HH:mm"
    private boolean completed;
    private String category;
    private String notes;      // Added field for task description
    private String contactInfo; // Name/Phone from system contacts

    public Todo() {}

    public Todo(String title, String deadline, String category) {
        this.title = title;
        this.deadline = deadline;
        this.category = category;
        this.completed = false;
        this.notes = "";
    }

    public Todo(String title, String deadline, String category, String notes) {
        this.title = title;
        this.deadline = deadline;
        this.category = category;
        this.notes = notes;
        this.completed = false;
    }

    // Getters & Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
}
