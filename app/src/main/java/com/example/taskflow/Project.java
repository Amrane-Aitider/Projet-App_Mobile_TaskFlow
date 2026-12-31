package com.example.taskflow;

import java.io.Serializable;

/**
 * Modèle représentant un projet appartenant à un utilisateur.
 */
public class Project implements Serializable {

    private int id;
    private int userId;
    private String name;
    private String description;

    public Project(int id, int userId, String name, String description) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.description = description;
    }

    public Project(int userId, String name, String description) {
        this(0, userId, name, description);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        if (description != null && !description.trim().isEmpty()) {
            return name + "\n" + description;
        }
        return name;
    }
}
