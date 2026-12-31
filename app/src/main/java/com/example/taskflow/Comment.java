package com.example.taskflow;

import java.io.Serializable;

/**
 * Modèle représentant un commentaire associé à une tâche.
 */
public class Comment implements Serializable {

    private int id;
    private int taskId;
    private String content;
    private String createdAt;

    public Comment(int id, int taskId, String content, String createdAt) {
        this.id = id;
        this.taskId = taskId;
        this.content = content;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTaskId() {
        return taskId;
    }

    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        if (createdAt != null && !createdAt.trim().isEmpty()) {
            return content + "\n" + createdAt;
        }
        return content;
    }
}
