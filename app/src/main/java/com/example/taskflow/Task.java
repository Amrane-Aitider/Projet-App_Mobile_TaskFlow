package com.example.taskflow;

import java.io.Serializable;

public class Task implements Serializable {
    private String title;
    private String status;   // "TODO", "DOING", "DONE"
    private String priority; // "HIGH", "MEDIUM", "LOW"
    private String dueDate;

    public Task(String title, String status, String priority, String dueDate) {
        this.title = title;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
    }

    public String getTitle() { return title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPriority() { return priority; }
    public String getDueDate() { return dueDate; }

    @Override
    public String toString() {
        return "[" + status + "] " + title + "\nPriorité: " + priority + " | Échéance: " + dueDate;
    }
}