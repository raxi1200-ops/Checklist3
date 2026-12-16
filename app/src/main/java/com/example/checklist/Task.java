package com.example.checklist;

import java.util.UUID;

public class Task {

    private String id;
    private String title;
    private String description;
    private int priorityColor;
    private String date; // Formato dd/MM/yyyy
    private String time; // Hora opcional, ej. "2:00 pm"
    private boolean completed;
    private long createdAt;
    private String photoUri;

    public Task(String title, String description, int priorityColor) {
        this(UUID.randomUUID().toString(), title, description, priorityColor,
                TaskStorage.getTodayFormatted(), "", false, System.currentTimeMillis(), "");
    }

    public Task(String title, String description, int priorityColor, String date) {
        this(UUID.randomUUID().toString(), title, description, priorityColor,
                date, "", false, System.currentTimeMillis(), "");
    }

    public Task(String title, String description, int priorityColor, String date, String time) {
        this(UUID.randomUUID().toString(), title, description, priorityColor,
                date, time, false, System.currentTimeMillis(), "");
    }

    public Task(String title, String description, int priorityColor, String date, String time, String photoUri) {
        this(UUID.randomUUID().toString(), title, description, priorityColor,
                date, time, false, System.currentTimeMillis(), photoUri);
    }

    public Task(String id, String title, String description, int priorityColor,
                String date, String time, boolean completed, long createdAt, String photoUri) {
        this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
        this.title = title;
        this.description = description != null ? description : "";
        this.priorityColor = priorityColor;
        this.date = (date == null || date.isEmpty()) ? TaskStorage.getTodayFormatted() : date;
        this.time = time != null ? time : "";
        this.completed = completed;
        this.createdAt = createdAt;
        this.photoUri = photoUri != null ? photoUri : "";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getPriorityColor() {
        return priorityColor;
    }

    public void setPriorityColor(int priorityColor) {
        this.priorityColor = priorityColor;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time != null ? time : "";
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getPhotoUri() {
        return photoUri;
    }

    public void setPhotoUri(String photoUri) {
        this.photoUri = photoUri != null ? photoUri : "";
    }
}
