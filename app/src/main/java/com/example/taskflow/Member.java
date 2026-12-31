package com.example.taskflow;

import java.io.Serializable;

/**
 * Modèle représentant un membre associé localement à un projet.
 */
public class Member implements Serializable {

    private int id;
    private int projectId;
    private String name;

    public Member(int id, int projectId, String name) {
        this.id = id;
        this.projectId = projectId;
        this.name = name;
    }

    public Member(int projectId, String name) {
        this(0, projectId, name);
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
