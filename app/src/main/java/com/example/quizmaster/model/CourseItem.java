package com.example.quizmaster.model;

import java.io.Serializable;

/**
 * Modèle UI représentant un cours importé par l'utilisateur.
 */
public class CourseItem implements Serializable {

    private final String id;
    private final String title;
    private final String fileType;
    private final String createdAt;

    public CourseItem(String id, String title, String fileType, String createdAt) {
        this.id = id;
        this.title = title;
        this.fileType = fileType;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getFileType() {
        return fileType;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
