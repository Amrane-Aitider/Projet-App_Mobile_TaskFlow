package com.example.taskflow;

import java.io.Serializable;

/**
 * Modèle représentant une tâche associée à un projet.
 */
public class Task implements Serializable {

    private int id;
    private int projectId;
    private String title;
    private String description;
    private String status;   // "TODO", "DOING", "DONE"
    private String priority; // "HIGH", "MEDIUM", "LOW"
    private String dueDate;
    private String notes;

    // Constructeur complet utilisé avec SQLite
    public Task(int id, int projectId, String title, String description,
                String status, String priority, String dueDate, String notes) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.notes = notes;
    }

    // Constructeur à 4 paramètres conservé pour ApiService et la création rapide
    public Task(String title, String status, String priority, String dueDate) {
        this(0, 0, title, "", status, priority, dueDate, "");
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getProjectId() {
        return projectId;
    }

    public void setProjectId(int projectId) {
        this.projectId = projectId;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        return "[" + status + "] " + title
                + "\nPriorité : " + priority
                + " | Échéance : " + dueDate;
    }
}
